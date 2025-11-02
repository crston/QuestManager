package com.gmail.bobason01.questmanager.core.condition;

import org.bukkit.entity.Player;

public final class ConditionLeaf implements ConditionNode {
    private final String left;
    private final String operator;
    private final String right;
    public ConditionLeaf(String left, String operator, String right) { this.left = left; this.operator = operator; this.right = right; }
    @Override
    public boolean evaluate(Player player, EvalContext context) {
        Object leftVal = resolve(left, context, player);
        Object rightVal = resolve(right, context, player);
        if (leftVal == null || rightVal == null) return false;
        String l = String.valueOf(leftVal);
        String r = String.valueOf(rightVal);
        return switch (operator) {
            case ">" -> parse(l) > parse(r);
            case "<" -> parse(l) < parse(r);
            case ">=" -> parse(l) >= parse(r);
            case "<=" -> parse(l) <= parse(r);
            case "=", "==" -> l.equalsIgnoreCase(r);
            case "!=", "not" -> !l.equalsIgnoreCase(r);
            case "contains" -> l.contains(r);
            case "!contains" -> !l.contains(r);
            case "startswith", "startwith" -> l.startsWith(r);
            case "!startswith", "notstartswith" -> !l.startsWith(r);
            case "endswith" -> l.endsWith(r);
            case "!endswith", "notendswith" -> !l.endsWith(r);
            default -> false;
        };
    }
    private Object resolve(String expr, EvalContext context, Player player) {
        if (expr == null) return null;
        if (context != null && context.has(expr)) return context.get(expr);
        return expr;
    }
    private double parse(String s) { try { return Double.parseDouble(s); } catch (Exception e) { return 0.0; } }
}
