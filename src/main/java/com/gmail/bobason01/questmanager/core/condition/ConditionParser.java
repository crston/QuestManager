package com.gmail.bobason01.questmanager.core.condition;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ConditionParser {
    private static final Pattern OP_PATTERN = Pattern.compile("(>=|<=|==|!=|<>|>|<|=|contains|!contains|startswith|!startswith|endswith|!endswith|exists|!exists)", Pattern.CASE_INSENSITIVE);
    private ConditionParser() {}
    public static ConditionNode parse(String raw) {
        if (raw == null || raw.isEmpty()) return (p, c) -> true;
        raw = raw.trim();
        if (raw.contains("||")) {
            String[] parts = raw.split("\\|\\|");
            List<ConditionNode> nodes = new ArrayList<>();
            for (String s : parts) nodes.add(parse(s.trim()));
            return new OrNode(nodes);
        }
        if (raw.contains("&&")) {
            String[] parts = raw.split("&&");
            List<ConditionNode> nodes = new ArrayList<>();
            for (String s : parts) nodes.add(parse(s.trim()));
            return new AndNode(nodes);
        }
        Matcher m = OP_PATTERN.matcher(raw);
        if (m.find()) {
            String op = m.group();
            String[] sides = raw.split(Pattern.quote(op), 2);
            if (sides.length < 2) return (p, c) -> false;
            return new ComparisonCondition(sides[0].trim(), op.trim(), sides[1].trim());
        }
        if (raw.equalsIgnoreCase("true")) return (p, c) -> true;
        if (raw.equalsIgnoreCase("false")) return (p, c) -> false;
        return new ComparisonCondition(raw, "exists", "true");
    }
    private static final class AndNode implements ConditionNode {
        private final List<ConditionNode> nodes;
        AndNode(List<ConditionNode> nodes) { this.nodes = nodes; }
        @Override public boolean evaluate(org.bukkit.entity.Player p, EvalContext ctx) {
            for (ConditionNode n : nodes) if (!n.evaluate(p, ctx)) return false;
            return true;
        }
        @Override public String toString() { return "AND(" + nodes + ")"; }
    }
    private static final class OrNode implements ConditionNode {
        private final List<ConditionNode> nodes;
        OrNode(List<ConditionNode> nodes) { this.nodes = nodes; }
        @Override public boolean evaluate(org.bukkit.entity.Player p, EvalContext ctx) {
            for (ConditionNode n : nodes) if (n.evaluate(p, ctx)) return true;
            return false;
        }
        @Override public String toString() { return "OR(" + nodes + ")"; }
    }
}
