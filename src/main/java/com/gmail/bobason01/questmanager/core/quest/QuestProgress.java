package com.gmail.bobason01.questmanager.core.quest;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class QuestProgress {

    private final UUID player;
    private final String questId;

    private boolean active = true;
    private boolean failed = false;
    private boolean completed = false;

    private double progress = 0.0;
    private int stageIndex = 0;
    private String stage = "";

    private long startTime = System.currentTimeMillis();
    private long lastUpdate = System.currentTimeMillis();

    private final Map<String, Double> stageProgress = new ConcurrentHashMap<>();

    public QuestProgress(UUID player, String questId) {
        this.player = player;
        this.questId = questId == null ? null : questId.toLowerCase(Locale.ROOT);
    }

    public QuestProgress(String questId) {
        this.player = null;
        this.questId = questId == null ? null : questId.toLowerCase(Locale.ROOT);
    }

    public UUID getPlayer() { return player; }
    public String getQuestId() { return questId; }

    public boolean isActive() { return active && !completed && !failed; }
    public void setActive(boolean active) { this.active = active; }

    public boolean isFailed() { return failed; }
    public void setFailed(boolean failed) { this.failed = failed; }

    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }

    public double getProgress() { return progress; }
    public void setProgress(double progress) { this.progress = Math.max(0.0, progress); touch(); }
    public void setProgress(int progress) { setProgress((double) progress); }
    public void increment(double delta) { this.progress += delta; touch(); }

    public int getStageIndex() { return stageIndex; }
    public void setStageIndex(int stageIndex) { this.stageIndex = Math.max(0, stageIndex); touch(); }

    public String getStage() { return stage == null ? "" : stage; }
    public void setStage(String stage) { this.stage = stage == null ? "" : stage; touch(); }

    public long getStartTime() { return startTime; }
    public long getLastUpdate() { return lastUpdate; }
    public void setLastUpdate(long ts) { this.lastUpdate = ts; }
    public long getDuration() { return startTime <= 0 ? 0L : System.currentTimeMillis() - startTime; }

    public double getStageProgress(String stageId) { return stageProgress.getOrDefault(key(stageId), 0.0); }
    public void setStageProgress(String stageId, double value) { stageProgress.put(key(stageId), value); touch(); }
    public Map<String, Double> getAllStageProgress() { return Collections.unmodifiableMap(stageProgress); }

    public void reset() {
        active = true;
        failed = false;
        completed = false;
        progress = 0.0;
        stageIndex = 0;
        stage = "";
        stageProgress.clear();
        startTime = System.currentTimeMillis();
        lastUpdate = startTime;
    }

    private void touch() { lastUpdate = System.currentTimeMillis(); }
    private static String key(String s) { return s == null ? "" : s.toLowerCase(Locale.ROOT); }

    @Override
    public String toString() {
        return "QuestProgress{" + questId + ",progress=" + progress + ",stage=" + stage + ",idx=" + stageIndex + "}";
    }
}
