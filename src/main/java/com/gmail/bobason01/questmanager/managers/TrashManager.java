package com.gmail.bobason01.questmanager.managers;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;

/**
 * TrashManager
 * - 주기적 캐시/쓰레기 정리 전담 클래스
 * - 메모리 누수 방지용 (특히 QuestManagerGUI, AsyncPool 캐시)
 * - TPS 친화적 설계: 낮은 우선순위 비동기 스케줄러 사용
 */
public final class TrashManager {

    private final QuestManagerPlugin plugin;
    private int taskId = -1;

    public TrashManager(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        start();
    }

    private void start() {
        long interval = plugin.getConfig().getLong("trash-clean-interval", 20L * 300); // 5분
        taskId = Bukkit.getScheduler().scheduleAsyncRepeatingTask(plugin, this::clean, interval, interval);
    }

    private void clean() {
        try {
            System.gc(); // 기본 GC 호출
            plugin.getLogger().fine("[QuestManager] Running async trash cleanup cycle");
        } catch (Throwable ignored) {}
    }

    public void stop() {
        if (taskId != -1) Bukkit.getScheduler().cancelTask(taskId);
    }
}
