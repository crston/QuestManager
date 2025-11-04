package com.gmail.bobason01.questmanager.core.condition;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.variable.VariableManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/**
 * ConditionEvaluator
 * - 퀘스트 조건식을 평가하는 정적 유틸리티 클래스
 * - "%var%" 치환, 비교 연산, 퀘스트 완료 여부 등 지원
 */
public final class ConditionEvaluator {

    private ConditionEvaluator() {} // 인스턴스화 방지

    /** 모든 조건이 true여야 통과 */
    public static boolean all(QuestManagerPlugin plugin, Player player, List<String> conditions) {
        if (conditions == null || conditions.isEmpty()) return true;
        for (String expr : conditions) {
            if (!evaluate(plugin, player, expr)) return false;
        }
        return true;
    }

    /** 하나라도 true면 통과 */
    public static boolean any(QuestManagerPlugin plugin, Player player, List<String> conditions) {
        if (conditions == null || conditions.isEmpty()) return false;
        for (String expr : conditions) {
            if (evaluate(plugin, player, expr)) return true;
        }
        return false;
    }

    /** 단일 조건 평가 */
    public static boolean evaluate(QuestManagerPlugin plugin, Player player, String expression) {
        if (expression == null || expression.isBlank()) return false;
        try {
            String expr = expression.trim();

            // hasCompletedQuest:questId
            if (expr.toLowerCase(Locale.ROOT).startsWith("hascompletedquest:")) {
                String questId = expr.split(":", 2)[1].trim();
                return plugin.core().isCompleted(player.getUniqueId(), questId);
            }

            // 변수 치환
            VariableManager vm = plugin.variables();
            expr = vm.replaceVariables(player, expr);

            if (expr.contains(">=")) return compare(expr, ">=", ">=");
            if (expr.contains("<=")) return compare(expr, "<=", "<=");
            if (expr.contains("==")) return compare(expr, "==", "=");
            if (expr.contains(">")) return compare(expr, ">", ">");
            if (expr.contains("<")) return compare(expr, "<", "<");
            if (expr.contains("!=")) return compare(expr, "!=", "!=");
            return false;
        } catch (Exception e) {
            Bukkit.getLogger().warning("[QuestManager] Condition parse error: " + expression);
            return false;
        }
    }

    /** 내부 비교 로직 */
    private static boolean compare(String expr, String symbol, String type) {
        String[] parts = expr.split(symbol);
        if (parts.length != 2) return false;
        String left = parts[0].trim();
        String right = parts[1].trim();
        try {
            double l = Double.parseDouble(left);
            double r = Double.parseDouble(right);
            return switch (type) {
                case ">=" -> l >= r;
                case "<=" -> l <= r;
                case ">" -> l > r;
                case "<" -> l < r;
                case "!=" -> l != r;
                default -> l == r;
            };
        } catch (NumberFormatException e) {
            return switch (type) {
                case "!=" -> !left.equalsIgnoreCase(right);
                default -> left.equalsIgnoreCase(right);
            };
        }
    }
}
