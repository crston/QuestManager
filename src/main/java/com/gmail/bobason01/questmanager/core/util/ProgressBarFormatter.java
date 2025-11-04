package com.gmail.bobason01.questmanager.core.util;

/**
 * ProgressBarFormatter
 * Converts numeric progress (0–100) into a colored bar string.
 */
public final class ProgressBarFormatter {

    private final int segments;
    private final char symbol;
    private final String colorComplete;
    private final String colorRemain;

    public ProgressBarFormatter() {
        this(20, '■', "§a", "§7");
    }

    public ProgressBarFormatter(int segments, char symbol, String colorComplete, String colorRemain) {
        this.segments = Math.max(1, segments);
        this.symbol = symbol;
        this.colorComplete = colorComplete;
        this.colorRemain = colorRemain;
    }

    /**
     * Builds a progress bar string from percent (0–100).
     */
    public String format(double percent) {
        if (percent < 0) percent = 0;
        if (percent > 100) percent = 100;
        int filled = (int) Math.round((percent / 100.0) * segments);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < segments; i++) {
            sb.append(i < filled ? colorComplete : colorRemain).append(symbol);
        }
        sb.append(" §f").append((int) percent).append("%");
        return sb.toString();
    }
}
