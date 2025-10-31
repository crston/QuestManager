package com.gmail.bobason01.questmanager.core.quest;

import org.bukkit.configuration.ConfigurationSection;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * QuestProgress
 * 플레이어 1명당 특정 퀘스트의 전체 진행 상태를 관리.
 * - 현재 스테이지 ID
 * - 스테이지별 진행도 (StageProgress)
 * - 완료 여부, 실패 여부
 * - 시간 기록 (시작, 완료, 실패 시각)
 */
public final class QuestProgress {

    private final UUID playerId;
    private final String questId;
    private String currentStageId = "stage0";
    private final Map<String, StageProgress> stages = new ConcurrentHashMap<>();

    private boolean completed = false;
    private boolean failed = false;

    private long startTime = System.currentTimeMillis();
    private long completeTime = 0L;
    private long failTime = 0L;

    public QuestProgress(UUID playerId, String questId) {
        this.playerId = playerId;
        this.questId = questId;
        this.stages.put(currentStageId, new StageProgress(currentStageId));
    }

    // -------------------------------------
    // 기본 Getter/Setter
    // -------------------------------------

    public UUID getPlayerId() {
        return playerId;
    }

    public String getQuestId() {
        return questId;
    }

    public String getCurrentStageId() {
        return currentStageId;
    }

    public void setStage(String stageId) {
        if (stageId == null || stageId.isEmpty()) return;
        this.currentStageId = stageId.toLowerCase(Locale.ROOT);
        stages.computeIfAbsent(this.currentStageId, StageProgress::new);
    }

    public boolean isCompleted() {
        return completed;
    }

    public boolean isFailed() {
        return failed;
    }

    public long getStartTime() {
        return startTime;
    }

    public long getCompleteTime() {
        return completeTime;
    }

    public long getFailTime() {
        return failTime;
    }

    // -------------------------------------
    // Stage 관리
    // -------------------------------------

    public StageProgress getStageProgress(String stageId) {
        return stages.computeIfAbsent(stageId.toLowerCase(Locale.ROOT), StageProgress::new);
    }

    public Collection<StageProgress> getAllStages() {
        return Collections.unmodifiableCollection(stages.values());
    }

    public void markCompleted() {
        this.completed = true;
        this.failed = false;
        this.completeTime = System.currentTimeMillis();
    }

    public void markFailed() {
        this.failed = true;
        this.completed = false;
        this.failTime = System.currentTimeMillis();
    }

    public void reset() {
        this.completed = false;
        this.failed = false;
        this.startTime = System.currentTimeMillis();
        this.completeTime = 0L;
        this.failTime = 0L;
        this.stages.clear();
        this.stages.put("stage0", new StageProgress("stage0"));
        this.currentStageId = "stage0";
    }

    // -------------------------------------
    // 진행도 관련
    // -------------------------------------

    public boolean isActive() {
        return !completed && !failed;
    }

    public double getCompletionPercent() {
        double total = 0, done = 0;
        for (StageProgress sp : stages.values()) {
            total += sp.getMax();
            done += sp.getCurrent();
        }
        if (total <= 0) return 0.0;
        return (done / total) * 100.0;
    }

    public long getDuration() {
        if (completed) return completeTime - startTime;
        if (failed) return failTime - startTime;
        return System.currentTimeMillis() - startTime;
    }

    // -------------------------------------
    // YAML 직렬화 / 역직렬화
    // -------------------------------------

    public void serialize(ConfigurationSection section) {
        section.set("questId", questId);
        section.set("stage", currentStageId);
        section.set("completed", completed);
        section.set("failed", failed);
        section.set("startTime", startTime);
        section.set("completeTime", completeTime);
        section.set("failTime", failTime);

        for (StageProgress sp : stages.values()) {
            ConfigurationSection sub = section.createSection("progress." + sp.getStageId());
            sp.serialize(sub);
        }
    }

    public static QuestProgress deserialize(UUID uuid, ConfigurationSection section) {
        if (section == null) return new QuestProgress(uuid, "unknown");
        String questId = section.getString("questId", "unknown");
        QuestProgress qp = new QuestProgress(uuid, questId);
        qp.currentStageId = section.getString("stage", "stage0");
        qp.completed = section.getBoolean("completed", false);
        qp.failed = section.getBoolean("failed", false);
        qp.startTime = section.getLong("startTime", System.currentTimeMillis());
        qp.completeTime = section.getLong("completeTime", 0L);
        qp.failTime = section.getLong("failTime", 0L);

        if (section.isConfigurationSection("progress")) {
            ConfigurationSection ps = section.getConfigurationSection("progress");
            for (String key : ps.getKeys(false)) {
                ConfigurationSection sub = ps.getConfigurationSection(key);
                if (sub == null) continue;
                qp.stages.put(key.toLowerCase(Locale.ROOT), StageProgress.deserialize(key, sub));
            }
        }
        return qp;
    }

    @Override
    public String toString() {
        return "QuestProgress{" +
                "questId='" + questId + '\'' +
                ", currentStageId='" + currentStageId + '\'' +
                ", completed=" + completed +
                ", failed=" + failed +
                ", stages=" + stages.size() +
                '}';
    }
}
