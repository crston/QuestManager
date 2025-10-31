package com.gmail.bobason01.questmanager.core.condition;

import org.bukkit.entity.Player;

public interface ConditionNode {
    boolean evaluate(Player player, EvalContext context);
}
