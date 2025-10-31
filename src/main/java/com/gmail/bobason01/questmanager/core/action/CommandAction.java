package com.gmail.bobason01.questmanager.core.action;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class CommandAction extends Action {

    private final String command;
    private final String executor;

    public CommandAction(String id, String command, String executor) {
        super(id);
        this.command = command;
        this.executor = executor;
    }

    @Override
    public void execute(Player player) {
        String parsed = command.replace("%player_name%", player.getName());
        switch (executor.toUpperCase()) {
            case "CONSOLE":
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed);
                break;
            case "OP":
                boolean wasOp = player.isOp();
                player.setOp(true);
                player.performCommand(parsed);
                player.setOp(wasOp);
                break;
            case "PLAYER":
            default:
                player.performCommand(parsed);
                break;
        }
    }

    @Override
    public String toString() {
        return "CommandAction{" +
                "command='" + command + '\'' +
                ", executor='" + executor + '\'' +
                '}';
    }
}
