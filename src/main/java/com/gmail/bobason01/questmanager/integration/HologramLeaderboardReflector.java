package com.gmail.bobason01.questmanager.integration;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;

import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * HologramLeaderboardReflector
 * - Reflection-based integration for HolographicDisplays / DecentHolograms
 * - Displays top 3 players above NPC or defined location
 */
public final class HologramLeaderboardReflector {

    private final QuestManagerPlugin plugin;
    private Object hologramAPI; // instance for DecentHolograms or HolographicDisplays
    private Method createHologramMethod;
    private Method deleteHologramMethod;
    private Method setLinesMethod;
    private boolean decent;
    private boolean active;
    private Location displayLocation;

    public HologramLeaderboardReflector(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        detectAPI();
    }

    private void detectAPI() {
        try {
            // DecentHolograms (preferred)
            Class<?> apiClass = Class.forName("eu.decentsoftware.holograms.api.DecentHologramsAPI");
            Method getMethod = apiClass.getMethod("get");
            hologramAPI = getMethod.invoke(null);
            createHologramMethod = hologramAPI.getClass().getMethod("createHologram", String.class, Location.class, List.class);
            deleteHologramMethod = hologramAPI.getClass().getMethod("deleteHologram", String.class);
            decent = true;
            active = true;
            plugin.getLogger().info("[QuestManager] Detected DecentHolograms (reflection mode).");
            return;
        } catch (Throwable ignored) {}

        try {
            // HolographicDisplays fallback
            Class<?> holoAPI = Class.forName("com.gmail.filoghost.holographicdisplays.api.HologramsAPI");
            hologramAPI = holoAPI;
            createHologramMethod = holoAPI.getMethod("createHologram", org.bukkit.plugin.Plugin.class, Location.class, String[].class);
            deleteHologramMethod = null; // uses hologram.delete()
            active = true;
            decent = false;
            plugin.getLogger().info("[QuestManager] Detected HolographicDisplays (reflection mode).");
        } catch (Throwable t) {
            plugin.getLogger().info("[QuestManager] No hologram plugin detected.");
        }
    }

    public void setLocation(Location loc) {
        this.displayLocation = loc;
        if (active) updateAsync();
    }

    /**
     * Updates hologram asynchronously with latest leaderboard snapshot.
     */
    public void updateAsync() {
        if (!active || displayLocation == null) return;

        CompletableFuture
                .supplyAsync(() -> plugin.weeklyLeaderboard().getTop(3), plugin.io())
                .thenAccept(snapshot ->
                        Bukkit.getScheduler().runTask(plugin, () -> update(snapshot))
                );
    }

    private void update(List<Map.Entry<UUID, Integer>> snapshot) {
        try {
            if (decent) updateDecent(snapshot);
            else updateHD(snapshot);
        } catch (Throwable t) {
            plugin.getLogger().warning("[QuestManager] Hologram update failed: " + t.getMessage());
        }
    }

    // region DecentHolograms
    @SuppressWarnings("unchecked")
    private void updateDecent(List<Map.Entry<UUID, Integer>> snapshot) throws Exception {
        deleteIfExists("quest_leaderboard");
        List<String> lines = new ArrayList<>();
        lines.add("§e§l[퀘스트 주간 랭킹]");
        int rank = 1;
        for (Map.Entry<UUID, Integer> e : snapshot) {
            OfflinePlayer p = Bukkit.getOfflinePlayer(e.getKey());
            lines.add("§f#" + rank++ + " §b" + (p.getName() == null ? "Unknown" : p.getName()) + " §7(" + e.getValue() + ")");
        }
        createHologramMethod.invoke(hologramAPI, "quest_leaderboard", displayLocation, lines);
    }

    private void deleteIfExists(String id) {
        try {
            if (deleteHologramMethod != null)
                deleteHologramMethod.invoke(hologramAPI, id);
        } catch (Throwable ignored) {}
    }
    // endregion

    // region HolographicDisplays
    private void updateHD(List<Map.Entry<UUID, Integer>> snapshot) throws Exception {
        Object holo = createHologramMethod.invoke(null, plugin, displayLocation, new String[0]);
        Method appendLine = holo.getClass().getMethod("appendTextLine", String.class);
        Method clear = holo.getClass().getMethod("clearLines");
        clear.invoke(holo);

        appendLine.invoke(holo, "§e§l[퀘스트 주간 랭킹]");
        int rank = 1;
        for (Map.Entry<UUID, Integer> e : snapshot) {
            OfflinePlayer p = Bukkit.getOfflinePlayer(e.getKey());
            appendLine.invoke(holo, "§f#" + rank++ + " §b" + (p.getName() == null ? "Unknown" : p.getName()) + " §7(" + e.getValue() + ")");
        }
    }
    // endregion
}
