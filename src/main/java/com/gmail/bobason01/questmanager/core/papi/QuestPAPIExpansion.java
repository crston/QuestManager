package com.gmail.bobason01.questmanager.core.papi;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import com.gmail.bobason01.questmanager.core.quest.StageProgress;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

public final class QuestPAPIExpansion extends PlaceholderExpansion {
    private final QuestManagerPlugin plugin;
    private static final SimpleDateFormat FMT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT);

    public QuestPAPIExpansion(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "questmanager";
    }

    @Override
    public @NotNull String getAuthor() {
        return "crston";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onPlaceholderRequest(Player player, @NotNull String params) {
        if (player == null) return "";
        try {
            String p = params.trim();
            String lower = p.toLowerCase(Locale.ROOT);

            if (lower.equals("tps")) return String.format(Locale.ROOT, "%.2f", plugin.getTPS());
            if (lower.equals("online")) return String.valueOf(Bukkit.getOnlinePlayers().size());
            if (lower.equals("quests_loaded") || lower.equals("quest_count")) return String.valueOf(plugin.core().all().size());
            if (lower.equals("now")) return FMT.format(new Date());

            if (lower.startsWith("quest_exists_")) {
                String id = p.substring("quest_exists_".length());
                return plugin.core().getQuest(id) != null ? "1" : "0";
            }

            if (lower.startsWith("quest_name_")) {
                String id = p.substring("quest_name_".length());
                QuestDefinition d = plugin.core().getQuest(id);
                return d != null ? safe(d.getName()) : "";
            }

            if (lower.startsWith("quest_lore_")) {
                String id = p.substring("quest_lore_".length());
                QuestDefinition d = plugin.core().getQuest(id);
                return d != null ? String.join("\n", d.getLore()) : "";
            }

            if (lower.startsWith("quest_icon_")) {
                String id = p.substring("quest_icon_".length());
                QuestDefinition d = plugin.core().getQuest(id);
                return d != null && d.getIcon() != null ? d.getIcon().name() : "BOOK";
            }

            if (lower.startsWith("quest_cooldown_")) {
                String id = p.substring("quest_cooldown_".length());
                QuestDefinition d = plugin.core().getQuest(id);
                return d != null ? String.valueOf(d.getCooldown()) : "0";
            }

            if (lower.startsWith("quest_stagecount_")) {
                String id = p.substring("quest_stagecount_".length());
                QuestDefinition d = plugin.core().getQuest(id);
                return d != null ? String.valueOf(d.getStages().size()) : "0";
            }

            if (lower.startsWith("quest_id_by_name_")) {
                String name = p.substring("quest_id_by_name_".length());
                String target = ChatColor.stripColor(name).toLowerCase(Locale.ROOT);
                QuestDefinition d = plugin.core().all().stream().filter(q -> {
                    String n = q.getName();
                    if (n == null) return false;
                    return ChatColor.stripColor(n).toLowerCase(Locale.ROOT).equals(target);
                }).findFirst().orElse(null);
                return d != null ? safe(d.getId()) : "";
            }

            if (lower.startsWith("quest_name_by_id_")) {
                String id = p.substring("quest_name_by_id_".length());
                QuestDefinition d = plugin.core().getQuest(id);
                return d != null ? safe(d.getName()) : "";
            }

            if (lower.startsWith("stage_current_")) {
                String[] sp = p.split("_", 3);
                if (sp.length >= 3) {
                    String[] pair = sp[2].split(":", 2);
                    if (pair.length == 2) {
                        StageProgress st = plugin.core().getStageProgress(player, pair[0], pair[1]);
                        if (st != null) return String.valueOf((long) st.getCurrent());
                    }
                }
                return "0";
            }

            if (lower.startsWith("stage_max_")) {
                String[] sp = p.split("_", 3);
                if (sp.length >= 3) {
                    String[] pair = sp[2].split(":", 2);
                    if (pair.length == 2) {
                        StageProgress st = plugin.core().getStageProgress(player, pair[0], pair[1]);
                        if (st != null) return String.valueOf((long) st.getMax());
                    }
                }
                return "0";
            }

            if (lower.startsWith("stage_percent_")) {
                String[] sp = p.split("_", 3);
                if (sp.length >= 3) {
                    String[] pair = sp[2].split(":", 2);
                    if (pair.length == 2) {
                        StageProgress st = plugin.core().getStageProgress(player, pair[0], pair[1]);
                        if (st != null) return String.format(Locale.ROOT, "%.0f", st.getProgressPercent());
                    }
                }
                return "0";
            }

            if (lower.startsWith("progressbar_")) {
                String[] sp = p.split("_", 3);
                if (sp.length >= 3) {
                    String[] pair = sp[2].split(":", 2);
                    if (pair.length == 2) {
                        StageProgress st = plugin.core().getStageProgress(player, pair[0], pair[1]);
                        if (st == null) return "";
                        double ratio = Math.max(0, Math.min(100.0, st.getProgressPercent())) / 100.0;
                        int length = plugin.getConfig().getInt("progressbar.length", 20);
                        String full = plugin.getConfig().getString("progressbar.full-char", "■");
                        String empty = plugin.getConfig().getString("progressbar.empty-char", "□");
                        String colorFull = plugin.getConfig().getString("progressbar.color-full", "&a").replace('&', '§');
                        String colorEmpty = plugin.getConfig().getString("progressbar.color-empty", "&7").replace('&', '§');
                        int filled = (int) Math.round(length * ratio);
                        StringBuilder bar = new StringBuilder(length * 4);
                        for (int i = 0; i < length; i++) {
                            bar.append(i < filled ? colorFull + full : colorEmpty + empty);
                        }
                        return bar.toString();
                    }
                }
                return "";
            }

            if (lower.equals("player_level")) return String.valueOf(player.getLevel());
            if (lower.equals("player_world")) return player.getWorld().getName();

            if (lower.startsWith("player_has_")) {
                String[] sp = p.split("_", 3);
                if (sp.length >= 3) {
                    String[] pair = sp[2].split(":", 2);
                    if (pair.length == 2) {
                        try {
                            Material m = Material.valueOf(pair[0].toUpperCase(Locale.ROOT));
                            int amt = Integer.parseInt(pair[1]);
                            int need = amt;
                            for (ItemStack is : player.getInventory().getStorageContents()) {
                                if (is == null) continue;
                                if (is.getType() == m) {
                                    need -= is.getAmount();
                                    if (need <= 0) return "1";
                                }
                            }
                            return "0";
                        } catch (Throwable ignored) {
                            return "0";
                        }
                    }
                }
                return "0";
            }

            if (lower.equals("quest_ids")) {
                List<String> ids = plugin.core().all().stream().map(QuestDefinition::getId).filter(Objects::nonNull).collect(Collectors.toList());
                return String.join(",", ids);
            }

            if (lower.startsWith("quest_has_stage_")) {
                String id = p.substring("quest_has_stage_".length());
                QuestDefinition d = plugin.core().getQuest(id);
                return d != null && !d.getStages().isEmpty() ? "1" : "0";
            }
        } catch (Throwable ignored) {}
        return "";
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}
