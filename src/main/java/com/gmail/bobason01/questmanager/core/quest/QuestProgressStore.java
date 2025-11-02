package com.gmail.bobason01.questmanager.core.quest;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * QuestProgressStore
 * 플레이어별 퀘스트 진행 상태 관리
 * - 메모리 캐시 기반
 * - 주기적 비동기 저장
 * - 저장소 어댑터와 연동
 */
public final class QuestProgressStore {

    private final QuestManagerPlugin plugin;
    private final QuestStorageAdapter storage;
    private final File folder;
    private final Map<UUID, Map<String, QuestProgress>> cache = new ConcurrentHashMap<>();

    public QuestProgressStore(QuestManagerPlugin plugin, QuestStorageAdapter storage) {
        this.plugin = plugin;
        this.storage = storage;
        this.folder = new File(plugin.getDataFolder(), "progress");
        if (!folder.exists()) folder.mkdirs();
    }

    /**
     * 퀘스트 진행 정보 가져오기 (없으면 생성)
     */
    public QuestProgress get(UUID player, String questId) {
        return cache
                .computeIfAbsent(player, k -> loadPlayer(k))
                .computeIfAbsent(questId.toLowerCase(Locale.ROOT), k -> new QuestProgress(questId));
    }

    /**
     * 진행도 저장
     */
    public void save(UUID player) {
        Map<String, QuestProgress> data = cache.get(player);
        if (data == null || data.isEmpty()) return;
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> saveFile(player, data));
    }

    /**
     * 캐시 전부 비우기 (플러그인 종료 시)
     */
    public void clear() {
        cache.clear();
    }

    private Map<String, QuestProgress> loadPlayer(UUID player) {
        File f = new File(folder, player.toString() + ".yml");
        Map<String, QuestProgress> map = new ConcurrentHashMap<>();
        if (!f.exists()) return map;

        try {
            YamlConfiguration cfg = YamlConfiguration.loadConfiguration(f);
            for (String id : cfg.getKeys(false)) {
                QuestProgress qp = new QuestProgress(id);
                qp.setStage(cfg.getString(id + ".stage", ""));
                qp.setProgress(cfg.getInt(id + ".progress", 0));
                qp.setCompleted(cfg.getBoolean(id + ".completed", false));
                qp.setLastUpdate(cfg.getLong(id + ".lastUpdate", System.currentTimeMillis()));
                map.put(id.toLowerCase(Locale.ROOT), qp);
            }
        } catch (Exception e) {
            Bukkit.getLogger().warning("[QuestManager] Failed to load progress for " + player);
            e.printStackTrace();
        }
        return map;
    }

    private void saveFile(UUID player, Map<String, QuestProgress> map) {
        File f = new File(folder, player.toString() + ".yml");
        YamlConfiguration cfg = new YamlConfiguration();
        for (QuestProgress qp : map.values()) {
            String id = qp.getQuestId();
            cfg.set(id + ".stage", qp.getStage());
            cfg.set(id + ".progress", qp.getProgress());
            cfg.set(id + ".completed", qp.isCompleted());
            cfg.set(id + ".lastUpdate", qp.getLastUpdate());
        }
        try {
            cfg.save(f);
        } catch (IOException e) {
            Bukkit.getLogger().severe("[QuestManager] Failed to save progress for " + player);
            e.printStackTrace();
        }
    }

    /**
     * 모든 플레이어의 진행도를 저장 (서버 종료 시)
     */
    public void saveAll() {
        for (UUID uuid : cache.keySet()) {
            save(uuid);
        }
    }

    /**
     * 진행 정보 초기화
     */
    public void reset(UUID player, String questId) {
        Map<String, QuestProgress> map = cache.get(player);
        if (map != null) map.remove(questId.toLowerCase(Locale.ROOT));
    }
}
