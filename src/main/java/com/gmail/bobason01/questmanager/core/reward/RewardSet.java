package com.gmail.bobason01.questmanager.core.reward;

import java.util.ArrayList;
import java.util.List;

/**
 * RewardSet
 * - 보상 세트 정의 (default 혹은 조건부 보상)
 * - RewardCondition 과 연결되어 실행됨
 */
public final class RewardSet {

    private String id; // default 또는 cond_0 같은 이름
    private String condition; // 조건식 (null이면 default)
    private final List<RewardEntry> entries = new ArrayList<>();

    public RewardSet(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCondition() {
        return condition;
    }

    public void setCondition(String condition) {
        this.condition = condition;
    }

    public List<RewardEntry> getEntries() {
        return entries;
    }

    public void addEntry(RewardEntry entry) {
        entries.add(entry);
    }

    public void removeEntry(RewardEntry entry) {
        entries.remove(entry);
    }

    @Override
    public String toString() {
        return "RewardSet{" +
                "id='" + id + '\'' +
                ", condition='" + condition + '\'' +
                ", entries=" + entries +
                '}';
    }
}
