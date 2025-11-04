package com.gmail.bobason01.questmanager.commands;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.assign.QuestAssignmentManager;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class QuestAssignCommand implements CommandExecutor, TabCompleter {

    private final QuestManagerPlugin plugin;
    private final QuestAssignmentManager assign;

    public QuestAssignCommand(QuestManagerPlugin plugin, QuestAssignmentManager assign) {
        this.plugin = plugin;
        this.assign = assign;
        PluginCommand cmd = plugin.getCommand("questassign");
        if (cmd != null) {
            cmd.setExecutor(this);
            cmd.setTabCompleter(this);
        }
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (args.length < 3) {
            sender.sendMessage("§e/questassign <player|entity> <name|uuid> <questId>");
            return true;
        }
        String type = args[0];
        String who = args[1];
        String questId = args[2];

        boolean ok = assign.assignConsole(type, who, questId);
        sender.sendMessage(ok ? "§a부여 완료" : "§c부여 실패");
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender s, @NotNull Command c, @NotNull String l, @NotNull String[] a) {
        if (a.length == 1) return List.of("player", "entity");
        if (a.length == 2 && "player".equalsIgnoreCase(a[0])) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        }
        if (a.length == 3) {
            return plugin.repo().ids(); // 퀘스트 ID 목록 반환 메서드가 있어야 함
        }
        return List.of();
    }
}
