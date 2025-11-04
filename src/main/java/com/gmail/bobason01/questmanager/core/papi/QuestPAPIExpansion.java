package com.gmail.bobason01.questmanager.core.papi;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.progress.StageProgress;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * QuestPAPIExpansion (optimized modular version)
 * - Lightweight, TPS-safe, and modular placeholder expansion.
 * - Supports both "quest1:stage0" and "quest1_stage0" formats.
 */
public final class QuestPAPIExpansion extends PlaceholderExpansion {

    private final QuestManagerPlugin plugin;
    private static final SimpleDateFormat FMT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT);

    public QuestPAPIExpansion(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() { return "questmanager"; }

    @Override
    public @NotNull String getAuthor() { return "crston"; }

    @Override
    public @NotNull String getVersion() { return plugin.getDescription().getVersion(); }

    @Override
    public boolean persist() { return true; }

    @Override
    public boolean canRegister() { return true; }

    @Override
    public String onPlaceholderRequest(Player p, @NotNull String param) {
        if (p == null || param.isEmpty()) return "";

        try {
            String lower = param.toLowerCase(Locale.ROOT);

            if (lower.startsWith("quest_")) return handleQuest(p, param);
            if (lower.startsWith("stage_")) return handleStage(p, param);
            if (lower.startsWith("player_")) return handlePlayer(p, param);
            if (lower.startsWith("progressbar_")) return handleProgressBar(p, param);
            if (lower.startsWith("server_") || lower.equals("tps") || lower.equals("online") || lower.equals("now"))
                return handleServer(param);

        } catch (Throwable t) {
            plugin.getLogger().warning("[PAPI] Error parsing placeholder '" + param + "': " + t.getMessage());
        }

        return "";
    }

    // region QUEST placeholders
    private String handleQuest(Player p, String raw) {
        String lower = raw.toLowerCase(Locale.ROOT);

        if (lower.equals("quest_count") || lower.equals("quests_loaded"))
            return String.valueOf(plugin.core().all().size());

        if (lower.equals("quest_ids"))
            return String.join(",", plugin.core().all().stream()
                    .map(QuestDefinition::getId).filter(Objects::nonNull).toList());

        if (lower.startsWith("quest_exists_")) {
            String id = raw.substring("quest_exists_".length());
            return plugin.core().getQuest(id) != null ? "1" : "0";
        }

        if (lower.startsWith("quest_name_")) {
            String id = raw.substring("quest_name_".length());
            QuestDefinition q = plugin.core().getQuest(id);
            return q != null ? safe(q.getName()) : "";
        }

        if (lower.startsWith("quest_lore_")) {
            String id = raw.substring("quest_lore_".length());
            QuestDefinition q = plugin.core().getQuest(id);
            return q != null ? String.join("\n", q.getLore()) : "";
        }

        if (lower.startsWith("quest_icon_")) {
            String id = raw.substring("quest_icon_".length());
            QuestDefinition q = plugin.core().getQuest(id);
            return q != null && q.getIcon() != null ? q.getIcon().name() : "BOOK";
        }

        if (lower.startsWith("quest_cooldown_")) {
            String id = raw.substring("quest_cooldown_".length());
            QuestDefinition q = plugin.core().getQuest(id);
            return q != null ? String.valueOf(q.getCooldown()) : "0";
        }

        if (lower.startsWith("quest_stagecount_")) {
            String id = raw.substring("quest_stagecount_".length());
            QuestDefinition q = plugin.core().getQuest(id);
            return q != null ? String.valueOf(q.getStages().size()) : "0";
        }

        if (lower.startsWith("quest_has_stage_")) {
            String id = raw.substring("quest_has_stage_".length());
            QuestDefinition q = plugin.core().getQuest(id);
            return q != null && !q.getStages().isEmpty() ? "1" : "0";
        }

        return "";
    }
    // endregion

    // region STAGE placeholders
    private String handleStage(Player p, String raw) {
        String[] sp = raw.split("_", 3);
        if (sp.length < 3) return "0";

        String[] pair = sp[2].split("[:_]", 2);
        if (pair.length < 2) return "0";

        String questId = pair[0];
        String stageId = pair[1];

        StageProgress st = plugin.core().getStageProgress(p, questId, stageId);
        if (st == null) return "0";

        if (raw.startsWith("stage_current_")) return String.valueOf((long) st.getCurrent());
        if (raw.startsWith("stage_max_")) return String.valueOf((long) st.getMax());
        if (raw.startsWith("stage_percent_")) return String.format(Locale.ROOT, "%.0f", st.getProgressPercent());
        return "";
    }
    // endregion

    // region PLAYER placeholders
    private String handlePlayer(Player p, String raw) {
        String lower = raw.toLowerCase(Locale.ROOT);

        if (lower.equals("player_level")) return String.valueOf(p.getLevel());
        if (lower.equals("player_world")) return p.getWorld().getName();

        if (lower.startsWith("player_has_")) {
            String[] sp = raw.split("_", 3);
            if (sp.length < 3) return "0";

            String[] pair = sp[2].split("[:_]", 2);
            if (pair.length < 2) return "0";

            try {
                Material m = Material.valueOf(pair[0].toUpperCase(Locale.ROOT));
                int amt = Integer.parseInt(pair[1]);
                int need = amt;

                for (ItemStack is : p.getInventory().getStorageContents()) {
                    if (is == null) continue;
                    if (is.getType() == m) {
                        need -= is.getAmount();
                        if (need <= 0) return "1";
                    }
                }

                // include offhand + armor contents
                ItemStack off = p.getInventory().getItemInOffHand();
                if (off != null && off.getType() == m) need -= off.getAmount();

                for (ItemStack armor : p.getInventory().getArmorContents()) {
                    if (armor != null && armor.getType() == m) {
                        need -= armor.getAmount();
                    }
                }

                return need <= 0 ? "1" : "0";
            } catch (Throwable ignored) {
                return "0";
            }
        }

        return "";
    }
    // endregion

    // region SERVER placeholders
    private String handleServer(String raw) {
        String lower = raw.toLowerCase(Locale.ROOT);

        if (lower.equals("tps")) return String.format(Locale.ROOT, "%.2f", plugin.getTPS());
        if (lower.equals("online")) return String.valueOf(Bukkit.getOnlinePlayers().size());
        if (lower.equals("now")) return FMT.format(new Date());

        if (lower.startsWith("server_uptime")) {
            long up = (System.currentTimeMillis() - plugin.getServerStartTime()) / 1000;
            return up + "s";
        }

        return "";
    }
    // endregion

    // region PROGRESSBAR placeholders
    private String handleProgressBar(Player p, String raw) {
        String[] sp = raw.split("_", 3);
        if (sp.length < 3) return "";

        String[] pair = sp[2].split("[:_]", 2);
        if (pair.length < 2) return "";

        String questId = pair[0];
        String stageId = pair[1];

        StageProgress st = plugin.core().getStageProgress(p, questId, stageId);
        if (st == null) return "";

        double ratio = Math.max(0, Math.min(100.0, st.getProgressPercent())) / 100.0;
        int length = plugin.getConfig().getInt("progressbar.length", 20);
        String full = color(plugin.getConfig().getString("progressbar.full-char", "■"));
        String empty = color(plugin.getConfig().getString("progressbar.empty-char", "□"));
        String colorFull = color(plugin.getConfig().getString("progressbar.color-full", "&a"));
        String colorEmpty = color(plugin.getConfig().getString("progressbar.color-empty", "&7"));

        int filled = (int) Math.round(length * ratio);
        StringBuilder bar = new StringBuilder(length * 4);
        for (int i = 0; i < length; i++)
            bar.append(i < filled ? colorFull + full : colorEmpty + empty);

        return bar.toString();
    }
    // endregion

    private static String safe(String s) { return s == null ? "" : s; }

    private static String color(String s) {
        if (s == null) return "";
        return ChatColor.translateAlternateColorCodes('&', s);
    }
}
