package com.gmail.bobason01.questmanager.core.condition;

import java.util.Set;

public final class ConditionParser {
    private static final Set<String> OPS = Set.of("==", "!=", ">=", "<=", ">", "<", "=", "contains", "!contains");
    private ConditionParser() {}
    public static ConditionNode parse(String expr) {
        if (expr == null || expr.isEmpty()) return new ConditionLeaf("false","==","true");
        String cleaned = expr.trim();
        int idx = indexOfLogical(cleaned);
        if (idx != -1) {
            String left = cleaned.substring(0, idx).trim();
            String right = cleaned.substring(idx + 2).trim();
            char c = cleaned.charAt(idx);
            ConditionNode leftNode = parse(left);
            ConditionNode rightNode = parse(right);
            ConditionGroup g = new ConditionGroup(c != '&');
            g.add(leftNode);
            g.add(rightNode);
            return g;
        }
        for (String op : OPS) {
            int pos = cleaned.indexOf(op);
            if (pos != -1) {
                String left = cleaned.substring(0, pos).trim();
                String right = cleaned.substring(pos + op.length()).trim();
                return new ConditionLeaf(left, op, right);
            }
        }
        return new ConditionLeaf(cleaned, "==", "true");
    }
    private static int indexOfLogical(String expr) {
        int depth = 0;
        for (int i = 0; i < expr.length() - 1; i++) {
            char c = expr.charAt(i);
            if (c == '(') depth++;
            else if (c == ')') depth--;
            else if (depth == 0) {
                if (expr.startsWith("&&", i)) return i;
                if (expr.startsWith("||", i)) return i;
            }
        }
        return -1;
    }
}
