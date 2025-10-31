package com.gmail.bobason01.questmanager.core.action;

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
                case "SET":
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                            "questmanager variable set " + variable + " " + value + " " + type + " " + player.getName());
                    break;
                case "ADD":
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                            "questmanager variable add " + variable + " " + value + " " + player.getName());
                    break;
                case "SUBTRACT":
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                            "questmanager variable subtract " + variable + " " + value + " " + player.getName());
                    break;
                case "MATH":
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                            "questmanager variable math " + variable + " " + value + " " + player.getName());
                    break;
                default:
                    break;
            }
        } catch (Exception e) {
            Bukkit.getLogger().warning("[QuestManager] Variable action error: " + e.getMessage());
        }
    }

    @Override
    public String toString() {
        return "VariableAction{" +
                "operation='" + operation + '\'' +
                ", variable='" + variable + '\'' +
                ", value='" + value + '\'' +
                ", type='" + type + '\'' +
                '}';
    }
}
