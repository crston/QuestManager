package com.gmail.bobason01.questmanager.core.condition;

import org.bukkit.entity.Player;

public class ConditionLeaf implements ConditionNode {

    private final String left;
    private final String operator;
    private final String right;

    public ConditionLeaf(String left, String operator, String right) {
        this.left = left;
        this.operator = operator;
        this.right = right;
    }

    @Override
    public boolean evaluate(Player player, EvalContext context) {
        Object leftVal = resolve(left, context, player);
        Object rightVal = resolve(right, context, player);

        if (leftVal == null || rightVal == null) return false;
        String l = String.valueOf(leftVal);
        String r = String.valueOf(rightVal);

        switch (operator) {
            case ">":
                return parseDouble(l) > parseDouble(r);
            case "<":
                return parseDouble(l) < parseDouble(r);
            case ">=":
                return parseDouble(l) >= parseDouble(r);
            case "<=":
                return parseDouble(l) <= parseDouble(r);
            case "=":
            case "==":
                return l.equalsIgnoreCase(r);
            case "!=":
            case "not":
                return !l.equalsIgnoreCase(r);
            case "contains":
                return l.contains(r);
            case "!contains":
                return !l.contains(r);
            case "startswith":
            case "startwith":
                return l.startsWith(r);
            case "!startswith":
            case "notstartswith":
                return !l.startsWith(r);
            case "endswith":
                return l.endsWith(r);
            case "!endswith":
            case "notendswith":
                return !l.endsWith(r);
            default:
                return false;
        }
    }

    private Object resolve(String expr, EvalContext context, Player player) {
        if (expr == null) return null;
        if (context.has(expr)) return context.get(expr);
        if (expr.startsWith("%") && expr.endsWith("%")) {
            return expr; // placeholder – 실제 PAPI 연동은 상위 계층에서 처리
        }
        return expr;
    }

    private double parseDouble(String s) {
        try {
            return Double.parseDouble(s);
        } catch (Exception e) {
            return 0.0;
        }
    }
}
