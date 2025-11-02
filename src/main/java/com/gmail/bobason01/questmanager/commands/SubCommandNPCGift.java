package com.gmail.bobason01.questmanager.commands;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

public final class SubCommandNPCGift {
    public static void handle(QuestManagerPlugin plugin, CommandSender sender, String[] args) {
        if (!sender.hasPermission("questmanager.admin")) {
            sender.sendMessage(plugin.msgs().get("error.no-perm"));
            return;
        }

        if (args.length < 2) {
            sender.sendMessage("/questmanager npcgift set <npcId> <player|*> <itemKey> <value>");
            sender.sendMessage("/questmanager npcgift get <npcId> <player|*>");
            return;
        }

        String sub = args[1].toLowerCase(Locale.ROOT);
        File f = new File(plugin.getDataFolder(), "npc-gift.yml");

        CompletableFuture.runAsync(() -> {
            YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
            switch (sub) {
                case "set" -> {
                    if (args.length < 6) throw new IllegalArgumentException("set");
                    String npc = args[2];
                    String who = args[3];
                    String item = args[4];
                    int val = Integer.parseInt(args[5]);
                    if (who.equals("*")) {
                        y.set("pref.global." + npc + "." + item, val);
                    } else {
                        OfflinePlayer p = Bukkit.getOfflinePlayer(who);
                        y.set("pref.player." + npc + "." + p.getUniqueId() + "." + item, val);
                    }
                }
                case "get" -> {
                    if (args.length < 4) throw new IllegalArgumentException("get");
                    String npc = args[2];
                    String who = args[3];
                    if (who.equals("*")) {
                        var sec = y.getConfigurationSection("pref.global." + npc);
                        if (sec == null) throw new IllegalStateException("empty");
                    } else {
                        OfflinePlayer p = Bukkit.getOfflinePlayer(who);
                        var sec = y.getConfigurationSection("pref.player." + npc + "." + p.getUniqueId());
                        if (sec == null) throw new IllegalStateException("empty");
                    }
                }
                default -> {}
            }
            try {
                y.save(f);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }, plugin.io()).whenCompleteAsync((v, ex) -> {
            if (ex instanceof IllegalArgumentException) {
                sender.sendMessage("/questmanager npcgift set <npcId> <player|*> <itemKey> <value>");
            } else if (ex instanceof IllegalStateException) {
                sender.sendMessage("§7No data");
            } else if (ex != null) {
                sender.sendMessage("§cI/O error: " + ex.getMessage());
            } else {
                sender.sendMessage("§aOK");
            }
        }, r -> Bukkit.getScheduler().runTask(plugin, r));
    }
}
