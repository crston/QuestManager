package com.gmail.bobason01.questmanager.core.quest;

import org.bukkit.configuration.ConfigurationSection;

/**
 * StageProgress
 * 개별 스테이지의 진행 상태를 관리하는 클래스.
 * - 진행도(current / max)
 * - 완료/실패 상태
 * - 시간 기록
 */
public final class StageProgress {

    private final String stageId;
    private double current;
    private double max;
    private boolean completed;
    private boolean failed;
    private long startedAt;
    private long completedAt;

    public StageProgress(String stageId) {
        this.stageId = stageId;
        this.current = 0.0;
        this.max = 1.0;
        this.completed = false;
        this.failed = false;
        this.startedAt = System.currentTimeMillis();
        this.completedAt = 0L;
    }

    public String getStageId() {
        return stageId;
    }

    public double getCurrent() {
        return current;
    }

    public double getMax() {
        return max;
    }

    public void setProgress(double current, double max) {
        this.current = Math.max(0.0, Math.min(current, max));
        this.max = Math.max(1.0, max);
    }

    public double getProgressPercent() {
        if (max <= 0.0) return 0.0;
        return Math.min(100.0, (current / max) * 100.0);
    }

    public void increment(double value) {
        current = Math.min(max, current + value);
        if (current >= max) {
            completed = true;
            completedAt = System.currentTimeMillis();
        }
    }

    public void reset() {
        current = 0.0;
        completed = false;
        failed = false;
        startedAt = System.currentTimeMillis();
        completedAt = 0L;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
        if (completed) completedAt = System.currentTimeMillis();
    }

    public boolean isFailed() {
        return failed;
    }

    public void setFailed(boolean failed) {
        this.failed = failed;
    }

    public long getStartedAt() {
        return startedAt;
    }

    public long getCompletedAt() {
        return completedAt;
    }

    // ------------------------------------------------------------
    // YAML 직렬화 / 역직렬화
    // ------------------------------------------------------------

    public void serialize(ConfigurationSection section) {
        if (section == null) return;
        section.set("current", current);
        section.set("max", max);
        section.set("completed", completed);
        section.set("failed", failed);
        section.set("startedAt", startedAt);
        section.set("completedAt", completedAt);
    }

    public static StageProgress deserialize(String stageId, ConfigurationSection section) {
        StageProgress sp = new StageProgress(stageId);
        if (section == null) return sp;
        sp.current = section.getDouble("current", 0.0);
        sp.max = section.getDouble("max", 1.0);
        sp.completed = section.getBoolean("completed", false);
        sp.failed = section.getBoolean("failed", false);
        sp.startedAt = section.getLong("startedAt", System.currentTimeMillis());
        sp.completedAt = section.getLong("completedAt", 0L);
        return sp;
    }

    @Override
    public String toString() {
        return "StageProgress{" +
                "stageId='" + stageId + '\'' +
                ", progress=" + current + "/" + max +
                ", completed=" + completed +
                ", failed=" + failed +
                '}';
    }
}
