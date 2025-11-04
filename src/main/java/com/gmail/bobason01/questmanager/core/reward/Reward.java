package com.gmail.bobason01.questmanager.core.reward;

import java.util.*;

/**
 * Reward
 * - 문자열 기반 보상 파서
 * - ex) "ITEM:DIAMOND|5", "MONEY|100", "EXP|10", "COMMAND|say %player% hi"
 */
public final class Reward {

    private final String raw;

    public Reward(String raw) {
        this.raw = raw == null ? "" : raw;
    }

    /** 원시 문자열 반환 */
    public String raw() {
        return raw;
    }

    @Override
    public String toString() {
        return raw;
    }

    /**
     * 문자열 기반 보상 파싱
     * ex)
     *   MONEY|100
     *   ITEM|DIAMOND|5
     *   EXP|10
     *   COMMAND|say %player% hello
     */
    public static Map<String, RewardSet> parse(String input) {
        if (input == null || input.isBlank()) return Collections.emptyMap();

        RewardSet set = new RewardSet("default");

        String[] entries = input.split(",");
        for (String entry : entries) {
            String[] parts = entry.trim().split("\\|");
            if (parts.length == 0) continue;

            RewardType type = RewardType.ITEM; // default
            String value = "";
            int amount = 1;

            try {
                // 타입 판별
                switch (parts[0].trim().toUpperCase(Locale.ROOT)) {
                    case "MONEY" -> {
                        type = RewardType.MONEY;
                        value = parts.length > 1 ? parts[1].trim() : "";
                        amount = (int) Double.parseDouble(value);
                        value = "MONEY";
                    }
                    case "EXP", "XP" -> {
                        type = RewardType.EXP;
                        value = parts.length > 1 ? parts[1].trim() : "";
                        amount = Integer.parseInt(value);
                    }
                    case "ITEM" -> {
                        type = RewardType.ITEM;
                        value = parts.length > 1 ? parts[1].trim() : "STONE";
                        amount = parts.length > 2 ? Integer.parseInt(parts[2].trim()) : 1;
                    }
                    case "COMMAND", "CMD" -> {
                        type = RewardType.COMMAND;
                        value = parts.length > 1 ? parts[1].trim() : "";
                        amount = 1;
                    }
                    default -> {
                        // 커스텀 or 기타 문자열 → CUSTOM 처리
                        type = RewardType.CUSTOM;
                        value = entry.trim();
                    }
                }
            } catch (Exception ignored) {}

            set.addEntry(new RewardEntry(type, value, amount));
        }

        Map<String, RewardSet> result = new HashMap<>();
        result.put("default", set);
        return result;
    }
}
