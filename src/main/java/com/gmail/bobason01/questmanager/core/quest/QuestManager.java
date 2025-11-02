package com.gmail.bobason01.questmanager.core.quest;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

public final class QuestManager {

    private final QuestManagerPlugin plugin;
    private final QuestRepository repo;
    private final QuestProgressStore store;
    private final Map<UUID, Set<String>> playerIndex = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, Map<String, QuestProgress>> playerCache = new ConcurrentHashMap<>();

    public QuestManager(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        this.repo = plugin.repo();
        this.store = plugin.progress();
    }

    public QuestManager(QuestManagerPlugin plugin, QuestRepository repo) {
        this.plugin = plugin;
        this.repo = repo != null ? repo : plugin.repo();
        this.store = plugin.progress();
    }

    public Collection<QuestDefinition> all() {
        return repo.all();
    }

    public QuestDefinition getQuest(String id) {
        if (id == null) return null;
        return repo.get(id);
    }

    public boolean deleteQuest(String id) {
        if (id == null || repo.get(id) == null) return false;
        repo.delete(id);
        return true;
    }

    public Collection<QuestProgress> getAllProgress(Player p) {
        if (p == null) return Collections.emptyList();
        UUID u = p.getUniqueId();
        List<QuestDefinition> defs = new ArrayList<>(repo.all());
        if (defs.isEmpty()) return Collections.emptyList();
        Set<String> idx = playerIndex.computeIfAbsent(u, k -> ConcurrentHashMap.newKeySet());
        List<QuestProgress> list = new ArrayList<>(defs.size());
        for (QuestDefinition d : defs) {
            if (d == null || d.getId() == null) continue;
            QuestProgress qp = store.get(u, d.getId().toLowerCase(Locale.ROOT));
            idx.add(d.getId().toLowerCase(Locale.ROOT));
            list.add(qp);
        }
        return list;
    }

    public QuestProgress getProgress(Player p, String questId) {
        if (p == null || questId == null) return null;
        UUID u = p.getUniqueId();
        String q = questId.toLowerCase(Locale.ROOT);
        playerIndex.computeIfAbsent(u, k -> ConcurrentHashMap.newKeySet()).add(q);
        return store.get(u, q);
    }

    public StageProgress getStageProgress(Player p, String questId, String stageId) {
        QuestProgress qp = getProgress(p, questId);
        if (qp == null) return null;
        double cur = qp.getProgress();
        double max = 0;
        return new StageProgress(stageId, cur, max);
    }

    public void saveProgress(UUID player) {
        if (player == null) return;
        store.save(player);
    }

    public void saveAllProgressSync() {
        store.saveAll();
    }

    public void clearPlayer(UUID id) {
        if (id == null) return;
        playerIndex.remove(id);
    }

    public void shutdown() {
        try { store.saveAll(); } catch (Throwable ignored) {}
        playerIndex.clear();
    }

    public void handleBlockBreak(Player p, Material type) {
        if (p == null || !p.isOnline()) return;
        UUID u = p.getUniqueId();
        Set<String> ids = playerIndex.getOrDefault(u, Collections.emptySet());
        if (ids.isEmpty()) return;
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            boolean changed = false;
            for (String qid : ids) {
                QuestDefinition def = repo.get(qid);
                if (def == null) continue;
                boolean listens = false;
                List<QuestStage> stages = def.getStages();
                for (QuestStage s : stages) {
                    if (s == null) continue;
                    String ev = s.getEvent() == null ? "" : s.getEvent().toUpperCase(Locale.ROOT);
                    if (ev.equals("BLOCK_BREAK")) { listens = true; break; }
                }
                if (!listens) continue;
                QuestProgress qp = store.get(u, qid);
                qp.increment(1);
                changed = true;
            }
            if (changed) store.save(u);
        });
    }

    public List<String> questIds() {
        return repo.all().stream()
                .map(QuestDefinition::getId)
                .filter(Objects::nonNull)
                .map(s -> s.toLowerCase(Locale.ROOT))
                .collect(Collectors.toList());
    }

    public int getPoints(UUID uuid) {
        Map<String, QuestProgress> map = playerCache.get(uuid);
        if (map == null || map.isEmpty()) return 0;

        int total = 0;
        for (QuestProgress qp : map.values()) {
            try {
                if (qp.isCompleted()) {
                    QuestDefinition def = plugin.repo().get(qp.getQuestId());
                    if (def != null) total += def.getRewardPoints();
                }
            } catch (Exception ignored) {
            }
        }
        return total;
    }

    public int getCompletedCount(UUID uuid) {
        Map<String, QuestProgress> map = playerCache.get(uuid);
        if (map == null || map.isEmpty()) return 0;

        int count = 0;
        for (QuestProgress qp : map.values()) {
            try {
                if (qp.isCompleted()) count++;
            } catch (Exception ignored) {
            }
        }
        return count;
    }

    public Map<String, QuestProgress> getProgresses(UUID uuid) {
        return playerCache.computeIfAbsent(uuid, id -> new HashMap<>());
    }
}
