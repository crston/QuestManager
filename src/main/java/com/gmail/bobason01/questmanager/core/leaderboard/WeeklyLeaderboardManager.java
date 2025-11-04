package com.gmail.bobason01.questmanager.core.leaderboard;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.FileWriter;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WeeklyLeaderboardManager
 * - Tracks weekly quest completions
 * - Automatically rewards top players every week
 */
public final class WeeklyLeaderboardManager {

    private final QuestManagerPlugin plugin;
    private final Map<UUID, Integer> weeklyCompleted = new ConcurrentHashMap<>();
    private LocalDate lastResetDate;

    public WeeklyLeaderboardManager(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        this.lastResetDate = LocalDate.now();
        startWeeklyTask();
    }

    /**
     * Called when a player completes a quest
     */
    public void onQuestComplete(UUID uuid) {
        weeklyCompleted.merge(uuid, 1, Integer::sum);
    }

    /**
     * Returns sorted ranking snapshot
     */
    public List<Map.Entry<UUID, Integer>> getTop(int limit) {
        return weeklyCompleted.entrySet().stream()
                .sorted(Map.Entry.<UUID, Integer>comparingByValue().reversed())
                .limit(limit)
                .toList();
    }

    /**
     * Schedules automatic weekly reward distribution
     */
    private void startWeeklyTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                LocalDate now = LocalDate.now();
                if (!now.isAfter(lastResetDate.plusDays(6))) return;

                plugin.getLogger().info("[QuestManager] Weekly leaderboard evaluation starting...");
                lastResetDate = now;

                CompletableFuture
                        .supplyAsync(() -> new ArrayList<>(getTop(50))) // snapshot
                        .thenAccept(snapshot -> Bukkit.getScheduler().runTask(plugin, () -> {
                            rewardTop(snapshot);
                            saveSnapshot(snapshot);
                            weeklyCompleted.clear();
                            plugin.getLogger().info("[QuestManager] Weekly leaderboard reset completed.");
                        }));
            }
        }.runTaskTimerAsynchronously(plugin, 0L, 20L * 3600L); // check hourly
    }

    /**
     * Distribute rewards to top players based on config
     */
    private void rewardTop(List<Map.Entry<UUID, Integer>> snapshot) {
        ConfigurationSection rewards = plugin.getConfig().getConfigurationSection("weekly-rewards");
        if (rewards == null) {
            plugin.getLogger().warning("[QuestManager] weekly-rewards not configured!");
            return;
        }

        for (String rankKey : rewards.getKeys(false)) {
            try {
                int rank = Integer.parseInt(rankKey);
                if (rank - 1 >= snapshot.size()) continue;

                UUID uuid = snapshot.get(rank - 1).getKey();
                OfflinePlayer player = Bukkit.getOfflinePlayer(uuid);
                List<String> cmds = rewards.getStringList(rankKey);
                for (String cmd : cmds) {
                    String parsed = cmd.replace("%player%", player.getName() != null ? player.getName() : uuid.toString());
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed);
                }

                plugin.getLogger().info("[QuestManager] Weekly reward given to rank #" + rank + ": " + player.getName());
            } catch (NumberFormatException ignored) {}
        }
    }

    /**
     * Save leaderboard snapshot to file
     */
    private void saveSnapshot(List<Map.Entry<UUID, Integer>> snapshot) {
        File file = new File(plugin.getDataFolder(), "leaderboard-" + LocalDate.now() + ".csv");
        try (FileWriter fw = new FileWriter(file)) {
            fw.write("rank,player,uuid,completed\n");
            int rank = 1;
            for (Map.Entry<UUID, Integer> e : snapshot) {
                OfflinePlayer player = Bukkit.getOfflinePlayer(e.getKey());
                fw.write(rank++ + "," + (player.getName() == null ? "Unknown" : player.getName()) + "," + e.getKey() + "," + e.getValue() + "\n");
            }
        } catch (Exception ex) {
            plugin.getLogger().warning("[QuestManager] Failed to save leaderboard snapshot: " + ex.getMessage());
        }
    }
}
