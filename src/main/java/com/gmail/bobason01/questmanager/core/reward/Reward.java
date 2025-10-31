package com.gmail.bobason01.questmanager.core.reward;

import java.util.Locale;
import java.util.Objects;

public final class Reward {
    private final String type;
    private final String data;
    public Reward(String type, String data) {
        this.type = type == null ? "" : type.trim().toLowerCase(Locale.ROOT);
        this.data = data == null ? "" : data.trim();
    }
    public String getType() { return type; }
    public String getData() { return data; }
    public static Reward parse(String line) {
        if (line == null || line.trim().isEmpty()) return new Reward("", "");
        String s = line.trim();
        int idx = s.indexOf('|');
        if (idx < 0) return new Reward(s, "");
        String left = s.substring(0, idx);
        String right = s.substring(idx + 1);
        return new Reward(left, right);
    }
    @Override public String toString() { return "Reward{" + type + "|" + data + "}"; }
    @Override public boolean equals(Object o) { if (this == o) return true; if (!(o instanceof Reward)) return false; Reward reward = (Reward) o; return type.equals(reward.type) && data.equals(reward.data); }
    @Override public int hashCode() { return Objects.hash(type, data); }
}
