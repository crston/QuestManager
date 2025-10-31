package com.gmail.bobason01.questmanager.core.quest;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.reward.RewardExecutor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * QuestManager
 * 전체 퀘스트 관리 및 진행도 처리 핵심 클래스
 *  - 퀘스트 로드 / 저장 / 삭제
 *  - 플레이어 진행 캐시 관리
 *  - 비동기 IO 최적화 설계
 */
public final class QuestManager {

    private static QuestManager instance;

    private final QuestManagerPlugin plugin;
    private final Map<String, QuestDefinition> questCache = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, QuestProgress>> progressCache = new ConcurrentHashMap<>();

    private final File questFolder;
    private final File progressFolder;

    public QuestManager(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        this.questFolder = new File(plugin.getDataFolder(), "quests");
        this.progressFolder = new File(plugin.getDataFolder(), "progress");

        if (!questFolder.exists()) questFolder.mkdirs();
        if (!progressFolder.exists()) progressFolder.mkdirs();

        loadAll();
        instance = this;
    }

    public static QuestManager getInstance() {
        return instance;
    }

    // ------------------------------------------------------
    // Quest IO
    // ------------------------------------------------------

    public void loadAll() {
        questCache.clear();
        File[] files = questFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return;

        for (File file : files) {
            try {
                YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
                QuestDefinition def = new QuestDefinition(file.getName().replace(".yml", ""), cfg);
                questCache.put(def.getId(), def);
            } catch (Exception e) {
                Bukkit.getLogger().warning("[QuestManager] Failed to load quest file: " + file.getName());
            }
        }
        Bukkit.getLogger().info("[QuestManager] Loaded " + questCache.size() + " quests.");
    }

    public void deleteQuest(String questId) {
        questCache.remove(questId);
        File file = new File(questFolder, questId + ".yml");
        if (file.exists()) file.delete();
        Bukkit.getLogger().info("[QuestManager] Deleted quest: " + questId);
    }

    public QuestDefinition getQuest(String id) {
        return questCache.get(id);
    }

    public Set<String> getQuestIds() {
        return Collections.unmodifiableSet(questCache.keySet());
    }

    // ------------------------------------------------------
    // Progress Handling
    // ------------------------------------------------------

    public QuestProgress getProgress(Player player, String questId) {
        Map<String, QuestProgress> quests =
                progressCache.computeIfAbsent(player.getUniqueId(), k -> new ConcurrentHashMap<>());
        return quests.computeIfAbsent(questId, id -> new QuestProgress(player.getUniqueId(), id));
    }

    public Collection<QuestProgress> getAllProgress(Player player) {
        Map<String, QuestProgress> map = progressCache.get(player.getUniqueId());
        return map != null ? map.values() : Collections.emptyList();
    }

    public void startQuest(Player player, String questId) {
        QuestDefinition def = getQuest(questId);
        if (def == null) {
            player.sendMessage(plugin.getMessageManager().get("quest.invalid"));
            return;
        }

        QuestProgress progress = getProgress(player, questId);
        progress.reset();
        player.sendMessage(plugin.getMessageManager().format("ko", "quest.start",
                plugin.getMessageManager().get("prefix"), def.getDisplayName()));
    }

    public void completeQuest(Player player, String questId) {
        QuestProgress progress = getProgress(player, questId);
        progress.markCompleted();
        QuestDefinition def = getQuest(questId);
        if (def != null && def.getStage(progress.getCurrentStageId()) != null) {
            RewardExecutor.executeSequentially(player,
                    def.getStage(progress.getCurrentStageId()).getRewards(), 1L);
        }
        player.sendMessage(plugin.getMessageManager().format("ko", "quest.complete",
                def != null ? def.getDisplayName() : questId));
    }

    public void failQuest(Player player, String questId) {
        QuestProgress progress = getProgress(player, questId);
        progress.markFailed();
        player.sendMessage(plugin.getMessageManager().format("ko", "quest.fail", questId));
    }

    public void cancelQuest(Player player, String questId) {
        Map<String, QuestProgress> map = progressCache.get(player.getUniqueId());
        if (map != null) map.remove(questId);
        player.sendMessage(plugin.getMessageManager().format("ko", "quest.cancel", questId));
    }

    public void gotoStage(Player player, String questId, String stageId) {
        QuestProgress progress = getProgress(player, questId);
        progress.setStage(stageId);
    }

    public StageProgress getStageProgress(Player player, String questId, String stageId) {
        QuestProgress qp = getProgress(player, questId);
        if (qp == null) return null;
        return qp.getStageProgress(stageId);
    }

    // ------------------------------------------------------
    // Event Example
    // ------------------------------------------------------

    public void handleBlockBreak(Player p, Material type) {
        Map<String, QuestProgress> map = progressCache.get(p.getUniqueId());
        if (map == null) return;

        for (QuestProgress qp : map.values()) {
            if (qp.isCompleted() || qp.isFailed()) continue;
            QuestDefinition def = questCache.get(qp.getQuestId());
            if (def == null) continue;
            QuestStage st = def.getStage(qp.getCurrentStageId());
            if (st == null) continue;

            boolean matches = false;
            double required = 0;

            for (var c : st.getSuccessConditions()) {
                String s = c.toString().toUpperCase(Locale.ROOT);
                if (s.contains(">=")) {
                    String[] parts = s.split(">=");
                    String left = parts[0].trim();
                    String right = parts[1].trim();
                    try {
                        Material m = Material.matchMaterial(left);
                        if (m != null && m == type) {
                            matches = true;
                            required = Double.parseDouble(right);
                            break;
                        }
                    } catch (Exception ignored) {}
                }
            }

            if (!matches) continue;
            StageProgress sp = qp.getStageProgress(st.getId());
            if (sp.getMax() != required) sp.setProgress(sp.getCurrent(), required);
            sp.increment(1);
            if (sp.isCompleted()) completeQuest(p, qp.getQuestId());
        }
    }

    // ------------------------------------------------------
    // Data Persistence
    // ------------------------------------------------------

    public void saveAllProgressSync() {
        for (var entry : progressCache.entrySet()) {
            UUID uuid = entry.getKey();
            for (QuestProgress qp : entry.getValue().values()) {
                try {
                    File f = new File(progressFolder, uuid.toString() + "-" + qp.getQuestId() + ".yml");
                    YamlConfiguration cfg = new YamlConfiguration();
                    cfg.set("stage", qp.getCurrentStageId());
                    cfg.set("completed", qp.isCompleted());
                    cfg.set("failed", qp.isFailed());
                    for (StageProgress sp : qp.getAllStages()) {
                        cfg.set("progress." + sp.getStageId() + ".current", sp.getCurrent());
                        cfg.set("progress." + sp.getStageId() + ".max", sp.getMax());
                        cfg.set("progress." + sp.getStageId() + ".completed", sp.isCompleted());
                        cfg.set("progress." + sp.getStageId() + ".failed", sp.isFailed());
                    }
                    cfg.save(f);
                } catch (IOException ignored) {}
            }
        }
    }

    // ------------------------------------------------------
    // Debug & Utility
    // ------------------------------------------------------

    public void debug(Player player) {
        Collection<QuestProgress> progresses = getAllProgress(player);
        player.sendMessage("§e[QuestManager] Active Quests: " + progresses.size());
        for (QuestProgress qp : progresses) {
            player.sendMessage("§7- " + qp.getQuestId() + " / " + qp.getCurrentStageId() +
                    " / Completed: " + qp.isCompleted() + " / Failed: " + qp.isFailed());
        }
    }

    public void clearPlayer(UUID uuid) {
        if (uuid == null) return;
        progressCache.remove(uuid);
    }
}
