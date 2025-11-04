package com.gmail.bobason01.questmanager.core.condition;

import org.bukkit.entity.Player;

public final class ComparisonCondition implements ConditionNode {
    private final String left;
    private final String operator;
    private final String right;

    public ComparisonCondition(String left, String operator, String right) {
        this.left = left;
        this.operator = operator.trim();
        this.right = right;
    }

    @Override
    public boolean evaluate(Player player, EvalContext ctx) {
        String leftVal = String.valueOf(ctx != null ? ctx.get(left) : left);
        String rightVal = right; // 오른쪽은 상수값으로 취급

        if (leftVal == null || leftVal.equals("null")) leftVal = "";
        if (rightVal == null || rightVal.equals("null")) rightVal = "";

        double leftNum = 0, rightNum = 0;
        boolean numeric = false;
        try {
            leftNum = Double.parseDouble(leftVal);
            rightNum = Double.parseDouble(rightVal);
            numeric = true;
        } catch (Exception ignored) {}

        String op = operator.toLowerCase();
        return switch (op) {
            case ">", "gt" -> numeric && leftNum > rightNum;
            case "<", "lt" -> numeric && leftNum < rightNum;
            case ">=", "ge", "gte" -> numeric && leftNum >= rightNum;
            case "<=", "le", "lte" -> numeric && leftNum <= rightNum;
            case "=", "==", "eq" -> numeric ? leftNum == rightNum : leftVal.equalsIgnoreCase(rightVal);
            case "!=", "<>", "ne" -> numeric ? leftNum != rightNum : !leftVal.equalsIgnoreCase(rightVal);
            case "contains" -> leftVal.contains(rightVal);
            case "!contains" -> !leftVal.contains(rightVal);
            case "exists" -> !leftVal.isEmpty();
            case "!exists" -> leftVal.isEmpty();
            default -> false;
        };
    }
}
