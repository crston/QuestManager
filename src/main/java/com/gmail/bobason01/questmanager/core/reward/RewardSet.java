package com.gmail.bobason01.questmanager.core.reward;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * RewardSet
 * Simple container for rewards
 * Holds a list of RewardEntry with an optional condition
 * Provides helper add methods for common reward types
 */
public final class RewardSet {

    private String id; // example: default, cond_0
    private String condition; // null means always
    private final List<RewardEntry> entries = new ArrayList<>();

    public RewardSet(String id) {
        this.id = id;
    }

    // basic getters setters

    public String getId() {
        return id;
    }

    public RewardSet setId(String id) {
        this.id = id;
        return this;
    }

    public String getCondition() {
        return condition;
    }

    public RewardSet setCondition(String condition) {
        this.condition = condition;
        return this;
    }

    /**
     * Returns a live list. Modify with care.
     */
    public List<RewardEntry> getEntries() {
        return entries;
    }

    /**
     * Returns an unmodifiable snapshot of entries.
     */
    public List<RewardEntry> viewEntries() {
        return Collections.unmodifiableList(entries);
    }

    public RewardSet addEntry(RewardEntry entry) {
        if (entry != null) entries.add(entry);
        return this;
    }

    public RewardSet removeEntry(RewardEntry entry) {
        entries.remove(entry);
        return this;
    }

    public RewardSet clear() {
        entries.clear();
        return this;
    }

    // helper add methods

    public RewardSet addMoney(int amount) {
        if (amount <= 0) return this;
        entries.add(new RewardEntry(RewardType.MONEY, "money", amount));
        return this;
    }

    public RewardSet addExp(int amount) {
        if (amount <= 0) return this;
        entries.add(new RewardEntry(RewardType.EXP, "exp", amount));
        return this;
    }

    public RewardSet addCommand(String commandWithoutSlash) {
        if (commandWithoutSlash == null) return this;
        String cmd = commandWithoutSlash.trim();
        if (cmd.isEmpty()) return this;
        if (cmd.startsWith("/")) cmd = cmd.substring(1).trim();
        entries.add(new RewardEntry(RewardType.COMMAND, cmd, 1));
        return this;
    }

    public RewardSet addItem(String materialName, int amount) {
        if (materialName == null) return this;
        String mat = materialName.trim();
        if (mat.isEmpty() || amount <= 0) return this;
        entries.add(new RewardEntry(RewardType.ITEM, mat, amount));
        return this;
    }

    // copy utility

    public RewardSet copy() {
        RewardSet c = new RewardSet(this.id);
        c.condition = this.condition;
        for (RewardEntry e : this.entries) {
            c.entries.add(new RewardEntry(e.getType(), e.getValue(), e.getAmount()));
        }
        return c;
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
