package com.gmail.bobason01.questmanager.core.progress;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * QuestProgress
 * Per-player progress for a single quest
 * - Lightweight and thread-safe through volatile fields
 * - Exposes isActive, isFailed, getStageProgress
 */
public final class QuestProgress {

    public enum State {
        NONE,       // not started
        ACTIVE,     // in progress
        COMPLETED,  // finished successfully
        FAILED,     // failed
        CANCELED    // canceled by player or system
    }

    private final UUID playerId;
    private final String questId;

    // stageIndex is zero-based, -1 means no stage yet
    private volatile int stageIndex;

    // progress percent for current stage (0..100). Simple scalar to satisfy UI.
    private volatile int stageProgress;

    private volatile State state;
    private volatile long startedAt;
    private volatile long updatedAt;
    private volatile long completedAt;

    public QuestProgress(UUID playerId, String questId) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.questId = Objects.requireNonNull(questId, "questId");
        this.stageIndex = -1;
        this.stageProgress = 0;
        this.state = State.NONE;
        long now = Instant.now().toEpochMilli();
        this.startedAt = 0L;
        this.updatedAt = now;
        this.completedAt = 0L;
    }

    // region getters

    public UUID getPlayerId() {
        return playerId;
    }

    public String getQuestId() {
        return questId;
    }

    /** zero-based stage index, -1 when not started */
    public int getStageIndex() {
        return stageIndex;
    }

    /** 0..100 progress percent for current stage */
    public int getStageProgress() {
        return stageProgress;
    }

    public State getState() {
        return state;
    }

    public long getStartedAt() {
        return startedAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public long getCompletedAt() {
        return completedAt;
    }

    // endregion

    // region simple flags required by GUI code

    public boolean isActive() {
        return state == State.ACTIVE;
    }

    public boolean isFailed() {
        return state == State.FAILED;
    }

    public boolean isCompleted() {
        return state == State.COMPLETED;
    }

    // endregion

    // region state transitions

    public void start(int firstStageIndex) {
        if (firstStageIndex < 0) firstStageIndex = 0;
        this.state = State.ACTIVE;
        this.stageIndex = firstStageIndex;
        this.stageProgress = 0;
        long now = Instant.now().toEpochMilli();
        if (this.startedAt == 0L) this.startedAt = now;
        this.updatedAt = now;
        this.completedAt = 0L;
    }

    public void setStageProgress(int percent) {
        if (percent < 0) percent = 0;
        if (percent > 100) percent = 100;
        this.stageProgress = percent;
        this.updatedAt = Instant.now().toEpochMilli();
    }

    public void nextStage() {
        if (state != State.ACTIVE) return;
        this.stageIndex += 1;
        this.stageProgress = 0;
        this.updatedAt = Instant.now().toEpochMilli();
    }

    public void complete() {
        this.state = State.COMPLETED;
        this.stageProgress = 100;
        long now = Instant.now().toEpochMilli();
        this.updatedAt = now;
        this.completedAt = now;
    }

    public void fail() {
        this.state = State.FAILED;
        long now = Instant.now().toEpochMilli();
        this.updatedAt = now;
        this.completedAt = 0L;
    }

    public void cancel() {
        this.state = State.CANCELED;
        long now = Instant.now().toEpochMilli();
        this.updatedAt = now;
        this.completedAt = 0L;
    }

    public void reset() {
        this.state = State.NONE;
        this.stageIndex = -1;
        this.stageProgress = 0;
        long now = Instant.now().toEpochMilli();
        this.updatedAt = now;
        this.startedAt = 0L;
        this.completedAt = 0L;
    }

    // endregion

    // region serialization helpers

    public String serializeLine() {
        // Compact line format: questId|state|stageIndex|stageProgress|startedAt|updatedAt|completedAt
        StringBuilder sb = new StringBuilder();
        sb.append(questId).append('|')
                .append(state.name()).append('|')
                .append(stageIndex).append('|')
                .append(stageProgress).append('|')
                .append(startedAt).append('|')
                .append(updatedAt).append('|')
                .append(completedAt);
        return sb.toString();
    }

    public static QuestProgress deserializeLine(UUID playerId, String line) {
        if (line == null || line.isEmpty()) return null;
        String[] parts = line.split("\\|", -1);
        if (parts.length < 7) return null;
        String qid = parts[0];
        QuestProgress p = new QuestProgress(playerId, qid);
        try {
            p.state = State.valueOf(parts[1]);
        } catch (IllegalArgumentException e) {
            p.state = State.NONE;
        }
        try { p.stageIndex = Integer.parseInt(parts[2]); } catch (NumberFormatException ignored) {}
        try { p.stageProgress = Integer.parseInt(parts[3]); } catch (NumberFormatException ignored) {}
        try { p.startedAt = Long.parseLong(parts[4]); } catch (NumberFormatException ignored) {}
        try { p.updatedAt = Long.parseLong(parts[5]); } catch (NumberFormatException ignored) {}
        try { p.completedAt = Long.parseLong(parts[6]); } catch (NumberFormatException ignored) {}
        return p;
    }

    @Override
    public String toString() {
        return "QuestProgress{questId=" + questId + ", state=" + state +
                ", stageIndex=" + stageIndex + ", stageProgress=" + stageProgress + "}";
    }

    // endregion
}
