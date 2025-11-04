package com.gmail.bobason01.questmanager.core.action;

import com.gmail.bobason01.questmanager.core.variable.VariableManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class VariableAction extends Action {
    private final String operation;
    private final String variable;
    private final String value;
    private final String type;

    public VariableAction(String id, String operation, String variable, String value, String type) {
        super(id);
        this.operation = operation.toUpperCase();
        this.variable = variable;
        this.value = value;
        this.type = type.toUpperCase();
    }

    @Override
    public void execute(Player player) {
        try {
            switch (operation) {
                case "SET" -> VariableManager.set(player, variable + "|" + value);
                case "ADD" -> VariableManager.add(player, variable + "|" + value);
                case "SUBTRACT" -> VariableManager.subtract(player, variable + "|-" + value);
                case "MATH" -> VariableManager.math(player, variable + "|" + value);
                default -> Bukkit.getLogger().warning("[QuestManager] Unknown variable op: " + operation);
            }
        } catch (Exception e) {
            Bukkit.getLogger().warning("[QuestManager] Variable action error: " + e.getMessage());
        }
    }

    @Override
    public String toString() {
        return "VariableAction{operation='" + operation + "', variable='" + variable + "', value='" + value + "', type='" + type + "'}";
    }
}
