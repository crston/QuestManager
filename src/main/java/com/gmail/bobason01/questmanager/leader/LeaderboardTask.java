package com.gmail.bobason01.questmanager.leader;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * LeaderboardTask
 * - 리더보드 데이터 백그라운드 업데이트
 * - TPS 영향 최소화 (비동기)
 */
public final class LeaderboardTask {

    private final QuestManagerPlugin plugin;
    private final Map<UUID, Integer> cache = new ConcurrentHashMap<>();
    private int taskId = -1;

    public LeaderboardTask(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        taskId = Bukkit.getScheduler().scheduleAsyncRepeatingTask(plugin, this::update, 20L * 60, 20L * 60); // 1분마다
    }

    private void update() {
        try {
            for (OfflinePlayer p : Bukkit.getOfflinePlayers()) {
                // 실제 완료 퀘스트 수 가져오기 (지금은 임시)
                int completed = new Random(p.getUniqueId().hashCode()).nextInt(200);
                cache.put(p.getUniqueId(), completed);
            }
        } catch (Throwable t) {
            plugin.getLogger().warning("[QuestManager] Leaderboard update failed: " + t.getMessage());
        }
    }

    public Map<UUID, Integer> snapshot() {
        return Collections.unmodifiableMap(new HashMap<>(cache));
    }

    public void stop() {
        if (taskId != -1) Bukkit.getScheduler().cancelTask(taskId);
        taskId = -1;
    }
}
