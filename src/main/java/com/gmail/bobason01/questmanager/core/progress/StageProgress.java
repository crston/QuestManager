package com.gmail.bobason01.questmanager.core.progress;

import java.io.Serializable;

/**
 * StageProgress
 * 개별 스테이지의 진행 상태를 표현
 * - current: 현재 달성량
 * - max: 목표 달성량
 */
public final class StageProgress implements Serializable {

    private final String stageId;
    private double current;
    private double max;

    public StageProgress(String stageId, double max) {
        this.stageId = stageId;
        this.max = Math.max(1, max);
        this.current = 0;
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

    public void setCurrent(double current) {
        this.current = Math.min(current, max);
    }

    public void add(double value) {
        this.current = Math.min(this.current + value, max);
    }

    public double getProgressPercent() {
        return (current / max) * 100.0;
    }

    public boolean isComplete() {
        return current >= max;
    }

    public void reset() {
        this.current = 0;
    }
}
