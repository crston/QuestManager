package com.gmail.bobason01.questmanager.commands;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

public final class SubCommandNPC {
    public static void handle(QuestManagerPlugin plugin, CommandSender sender, String[] args) {
        if (!sender.hasPermission("questmanager.admin")) {
            sender.sendMessage(plugin.msgs().get("error.no-perm"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage("/questmanager npc assign <questId> <npcId>");
            sender.sendMessage("/questmanager npc unassign <questId>");
            sender.sendMessage("/questmanager npc list");
            return;
        }

        String sub = args[1].toLowerCase(Locale.ROOT);
        File f = new File(plugin.getDataFolder(), "npc-binding.yml");

        CompletableFuture.runAsync(() -> {
            YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
            switch (sub) {
                case "assign" -> {
                    if (args.length < 4) throw new IllegalArgumentException("assign");
                    y.set("bindings." + args[2].toLowerCase(Locale.ROOT), args[3]);
                }
                case "unassign" -> {
                    if (args.length < 3) throw new IllegalArgumentException("unassign");
                    y.set("bindings." + args[2].toLowerCase(Locale.ROOT), null);
                }
                case "list" -> {}
                default -> throw new IllegalArgumentException("usage");
            }
            try {
                y.save(f);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }, plugin.io()).whenCompleteAsync((v, ex) -> {
            if (ex != null) {
                if (ex instanceof IllegalArgumentException) {
                    sender.sendMessage("/questmanager npc assign <questId> <npcId>");
                } else {
                    sender.sendMessage("§cI/O error: " + ex.getMessage());
                }
            } else {
                if (sub.equals("list")) {
                    YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
                    var sec = y.getConfigurationSection("bindings");
                    if (sec == null || sec.getKeys(false).isEmpty()) {
                        sender.sendMessage("§7No NPC bindings");
                    } else {
                        for (String k : sec.getKeys(false)) {
                            sender.sendMessage("§b" + k + "§7 -> §f" + y.getString("bindings." + k));
                        }
                    }
                } else {
                    sender.sendMessage("§aOK");
                }
            }
        }, r -> Bukkit.getScheduler().runTask(plugin, r));
    }
}
