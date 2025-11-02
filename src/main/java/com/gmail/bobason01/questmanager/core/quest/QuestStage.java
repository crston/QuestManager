package com.gmail.bobason01.questmanager.core.quest;

import org.bukkit.configuration.ConfigurationSection;
import java.util.*;

/**
 * QuestStage
 * 퀘스트의 각 단계(Stage) 정의
 * - 조건, 보상, 액션, 이벤트 단위 관리
 * - YAML / SQLite 양쪽 호환
 */
public final class QuestStage {

    private int index;
    private String name;
    private String event;
    private List<String> startConditions = new ArrayList<>();
    private List<String> successConditions = new ArrayList<>();
    private List<String> failConditions = new ArrayList<>();
    private List<String> rewards = new ArrayList<>();
    private List<String> actions = new ArrayList<>();

    public int getIndex() { return index; }
    public void setIndex(int index) { this.index = index; }

    public String getName() { return name != null ? name : "Stage " + index; }
    public void setName(String name) { this.name = name; }

    public String getEvent() { return event != null ? event : "NONE"; }
    public void setEvent(String event) { this.event = event; }

    public List<String> getStartConditions() { return startConditions; }
    public void setStartConditions(List<String> list) {
        this.startConditions = list == null ? new ArrayList<>() : new ArrayList<>(list);
    }

    public List<String> getSuccessConditions() { return successConditions; }
    public void setSuccessConditions(List<String> list) {
        this.successConditions = list == null ? new ArrayList<>() : new ArrayList<>(list);
    }

    public List<String> getFailConditions() { return failConditions; }
    public void setFailConditions(List<String> list) {
        this.failConditions = list == null ? new ArrayList<>() : new ArrayList<>(list);
    }

    public List<String> getRewards() { return rewards; }
    public void setRewards(List<String> list) {
        this.rewards = list == null ? new ArrayList<>() : new ArrayList<>(list);
    }

    public List<String> getActions() { return actions; }
    public void setActions(List<String> list) {
        this.actions = list == null ? new ArrayList<>() : new ArrayList<>(list);
    }

    /**
     * YAML ConfigurationSection → QuestStage 변환
     */
    public static QuestStage fromSection(String key, ConfigurationSection sec) {
        QuestStage s = new QuestStage();
        s.index = sec.getInt("index", safeInt(key, 0));
        s.name = sec.getString("name", "Stage " + key);
        s.event = sec.getString("event", "NONE");
        s.startConditions = sec.getStringList("start");
        s.successConditions = sec.getStringList("success");
        s.failConditions = sec.getStringList("fail");
        s.rewards = sec.getStringList("rewards");
        s.actions = sec.getStringList("actions");
        return s;
    }

    private static int safeInt(String s, int def) {
        try { return Integer.parseInt(s); } catch (Exception e) { return def; }
    }

    @Override
    public String toString() {
        return "QuestStage{" + index + ":" + getName() + ",event=" + getEvent() + "}";
    }
}
