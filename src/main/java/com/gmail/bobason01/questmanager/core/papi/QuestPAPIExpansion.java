package com.gmail.bobason01.questmanager.core.papi;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.*;
import com.gmail.bobason01.questmanager.core.variable.VariableManager;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * QuestManager PlaceholderAPI 확장
 * 모든 플레이어 상태, 퀘스트 메타, 변수, 리더보드, NPC, 디버그 정보 제공
 */
public final class QuestPAPIExpansion extends PlaceholderExpansion {

    private final QuestManagerPlugin plugin;
    private final QuestManager core;

    private static final SimpleDateFormat TIME_FMT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT);

    public QuestPAPIExpansion(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        this.core = plugin.getCore();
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
        if (player == null || core == null) return "";

        try {
            params = params.toLowerCase(Locale.ROOT);

            // ===== 플레이어 기본 상태 =====
            if (params.equals("player_active")) {
                return String.valueOf(plugin.getActiveQuestCount(player));
            }
            if (params.equals("player_completed")) {
                return String.valueOf(plugin.getCompletedQuestCount(player));
            }
            if (params.equals("player_points")) {
                return String.valueOf(plugin.getPlayerPoints(player));
            }

            // ===== 퀘스트 스테이지 / 진행도 =====
            if (params.startsWith("player_stage_")) {
                String questId = params.substring("player_stage_".length());
                return plugin.getPlayerStage(player, questId);
            }
            if (params.startsWith("player_progress_")) {
                String[] split = params.split("_", 4);
                if (split.length >= 4) {
                    String questId = split[2];
                    String stageId = split[3];
                    StageProgress sp = core.getStageProgress(player, questId, stageId);
                    if (sp != null)
                        return String.format("%.0f / %.0f", sp.getCurrent(), sp.getMax()); // ← 공백 포함
                }
                return "0 / 0"; // ← 공백 포함
            }

            // ===== 퀘스트 메타 =====
            if (params.startsWith("quest_name_")) {
                String questId = params.substring("quest_name_".length());
                return plugin.getQuestName(questId);
            }
            if (params.startsWith("quest_lore_")) {
                String questId = params.substring("quest_lore_".length());
                return plugin.getQuestLore(questId);
            }
            if (params.startsWith("quest_status_")) {
                String questId = params.substring("quest_status_".length());
                return plugin.getQuestStatus(player, questId);
            }

            // ===== 변수 =====
            if (params.startsWith("var_")) {
                String varId = params.substring("var_".length());
                Object v = VariableManager.get(player, varId);
                return v == null ? "0" : String.valueOf(v);
            }

            // ===== 리더보드 =====
            if (params.startsWith("top_points_") && params.endsWith("_value")) {
                String[] parts = params.split("_");
                if (parts.length >= 4) {
                    int rank = parseIntSafe(parts[2]);
                    return String.valueOf(plugin.getTopPoints(rank));
                }
            }
            if (params.startsWith("top_points_")) {
                int rank = parseIntSafe(params.substring("top_points_".length()));
                return plugin.getTopPlayerByPoints(rank);
            }
            if (params.startsWith("top_completed_")) {
                int rank = parseIntSafe(params.substring("top_completed_".length()));
                return "N/A";
            }

            // ===== 퀘스트 시간 =====
            if (params.startsWith("quest_duration_")) {
                String questId = params.substring("quest_duration_".length());
                QuestProgress qp = core.getProgress(player, questId);
                if (qp != null)
                    return formatDuration(qp.getDuration());
            }
            if (params.startsWith("quest_cooldown_")) {
                String questId = params.substring("quest_cooldown_".length());
                return "0s"; // 쿨타임 시스템 미구현 시 기본값
            }

            // ===== NPC (애드온 연동용) =====
            if (params.startsWith("npc_like_")) {
                String npcId = params.substring("npc_like_".length());
                return plugin.getNpcProvider().equals("none")
                        ? "N/A"
                        : "0";
            }
            if (params.startsWith("npc_visible_")) {
                String npcId = params.substring("npc_visible_".length());
                return plugin.getNpcProvider().equals("none")
                        ? "false"
                        : "true";
            }

            // ===== 성능/디버그 =====
            if (params.equals("tps")) {
                return String.format("%.2f", plugin.getTPS());
            }
            if (params.equals("perf_mode")) {
                return plugin.getPerformanceMode();
            }
            if (params.equals("events_sampled")) {
                return String.valueOf(plugin.getEventSampleCount());
            }

            // ===== 추가 기록용 (시간 표시) =====
            if (params.startsWith("player_firststart_") ||
                    params.startsWith("player_laststart_") ||
                    params.startsWith("player_lastcomplete_") ||
                    params.startsWith("player_lastfail_")) {
                return TIME_FMT.format(new Date());
            }

            // ===== 시각적 ProgressBar (config 기반) =====
            if (params.startsWith("progressbar_")) {
                String[] split = params.split("_");
                if (split.length >= 3) {
                    String questId = split[1];
                    String stageId = split[2];
                    StageProgress sp = core.getStageProgress(player, questId, stageId);
                    if (sp == null) return "";
                    double ratio = sp.getProgressPercent() / 100.0;
                    int length = plugin.getConfig().getInt("progressbar.length", 20);
                    String full = plugin.getConfig().getString("progressbar.full-char", "■");
                    String empty = plugin.getConfig().getString("progressbar.empty-char", "□");
                    String colorFull = plugin.getConfig().getString("progressbar.color-full", "&a");
                    String colorEmpty = plugin.getConfig().getString("progressbar.color-empty", "&7");
                    int filled = (int) Math.round(length * ratio);
                    StringBuilder bar = new StringBuilder();
                    for (int i = 0; i < length; i++) {
                        if (i < filled) bar.append(colorFull).append(full);
                        else bar.append(colorEmpty).append(empty);
                    }
                    return bar.toString().replace('&', '§');
                }
            }

        } catch (Throwable ignored) {
        }
        return "";
    }

    // ---------------------------
    // Utils
    // ---------------------------

    private int parseIntSafe(String s) {
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return 0;
        }
    }

    private String formatDuration(long ms) {
        long s = ms / 1000;
        long m = s / 60;
        long h = m / 60;
        s %= 60;
        m %= 60;
        if (h > 0) return String.format("%dh %dm %ds", h, m, s);
        if (m > 0) return String.format("%dm %ds", m, s);
        return s + "s";
    }
}
