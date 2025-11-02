package com.gmail.bobason01.questmanager.core.quest;

import org.bukkit.configuration.ConfigurationSection;

import java.util.HashMap;
import java.util.Map;

public final class StageProgress {
    private final String stageId;
    private double current;
    private double max;

    public StageProgress(String stageId, double current, double max) {
        this.stageId = stageId;
        this.current = current;
        this.max = max;
    }

    public String getStageId() { return stageId; }
    public double getCurrent() { return current; }
    public double getMax() { return max; }

    public double getProgressPercent() {
        return max <= 0 ? 0 : (current / max) * 100.0;
    }

    public void increment(double amount) {
        current = Math.min(max, current + amount);
    }

    public static StageProgress fromConfig(ConfigurationSection sec) {
        String id = sec.getName();
        double cur = sec.getDouble("current", 0);
        double max = sec.getDouble("max", 0);
        return new StageProgress(id, cur, max);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new HashMap<>();
        m.put("current", current);
        m.put("max", max);
        return m;
    }
}
