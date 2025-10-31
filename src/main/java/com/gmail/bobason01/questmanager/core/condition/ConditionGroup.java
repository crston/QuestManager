package com.gmail.bobason01.questmanager.core.condition;

import org.bukkit.entity.Player;
import java.util.ArrayList;
import java.util.List;

/**
 * ConditionGroup
 * 여러 조건을 AND / OR 논리로 묶어 평가할 수 있음.
 */
public class ConditionGroup implements ConditionNode {

    private final List<ConditionNode> conditions = new ArrayList<>();
    private final boolean orMode;

    public ConditionGroup(boolean orMode) {
        this.orMode = orMode;
    }

    public void add(ConditionNode condition) {
        if (condition != null) conditions.add(condition);
    }

    @Override
    public boolean evaluate(Player player, EvalContext context) {
        if (conditions.isEmpty()) return true;

        for (ConditionNode c : conditions) {
            boolean result = c.evaluate(player, context);
            if (orMode && result) return true;
            if (!orMode && !result) return false;
        }
        return !orMode;
    }

    @Override
    public String toString() {
        return "ConditionGroup{" +
                (orMode ? "OR" : "AND") + ", size=" + conditions.size() +
                '}';
    }
}
