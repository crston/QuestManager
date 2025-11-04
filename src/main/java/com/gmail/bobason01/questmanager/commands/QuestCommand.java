package com.gmail.bobason01.questmanager.commands;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;

/**
 * QuestCommand
 * - Opens main GUI for /quest and /quests
 */
public final class QuestCommand implements TabExecutor {

    private final QuestManagerPlugin plugin;

    public QuestCommand(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        PluginCommand c1 = plugin.getCommand("quest");
        PluginCommand c2 = plugin.getCommand("quests");
        if (c1 != null) c1.setExecutor(this);
        if (c2 != null) c2.setExecutor(this);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Players only");
            return true;
        }
        // open main GUI
        plugin.gui().openMain(p);
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command cmd,
                                      @NotNull String alias, @NotNull String[] args) {
        return Collections.emptyList();
    }
}
