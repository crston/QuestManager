package com.gmail.bobason01.questmanager.managers;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestManager;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

public final class AutoSaveManager {
    private final QuestManagerPlugin plugin;
    private final QuestManager core;
    private BukkitTask task;
    public AutoSaveManager(QuestManagerPlugin plugin, QuestManager core) {
        this.plugin = plugin; this.core = core;
        long interval = plugin.getConfig().getLong("autosave-interval", 6000L);
        task = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::saveAll, interval, interval);
    }
    private void saveAll() { try { core.saveAllProgressSync(); } catch (Throwable ignored) {} }
    public void shutdown() { if (task != null) task.cancel(); }
}
