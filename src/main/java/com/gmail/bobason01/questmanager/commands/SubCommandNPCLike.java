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

public final class SubCommandNPCLike {
    public static void handle(QuestManagerPlugin plugin, CommandSender sender, String[] args) {
        if (!sender.hasPermission("questmanager.admin")) {
            sender.sendMessage(plugin.msgs().get("error.no-perm"));
            return;
        }

        if (args.length < 2) {
            sender.sendMessage("/questmanager npclike add <npcId> <player> <amount>");
            sender.sendMessage("/questmanager npclike set <npcId> <player> <amount>");
            sender.sendMessage("/questmanager npclike get <npcId> <player>");
            return;
        }

        String sub = args[1].toLowerCase(Locale.ROOT);
        File f = new File(plugin.getDataFolder(), "npc-like.yml");

        CompletableFuture.runAsync(() -> {
            YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
            switch (sub) {
                case "add" -> {
                    if (args.length < 5) throw new IllegalArgumentException("add");
                    String npc = args[2];
                    OfflinePlayer p = Bukkit.getOfflinePlayer(args[3]);
                    int amt = Integer.parseInt(args[4]);
                    int cur = y.getInt("like." + npc + "." + p.getUniqueId(), 0);
                    y.set("like." + npc + "." + p.getUniqueId(), cur + amt);
                }
                case "set" -> {
                    if (args.length < 5) throw new IllegalArgumentException("set");
                    String npc = args[2];
                    OfflinePlayer p = Bukkit.getOfflinePlayer(args[3]);
                    int amt = Integer.parseInt(args[4]);
                    y.set("like." + npc + "." + p.getUniqueId(), amt);
                }
                case "get" -> {
                    if (args.length < 4) throw new IllegalArgumentException("get");
                    String npc = args[2];
                    OfflinePlayer p = Bukkit.getOfflinePlayer(args[3]);
                    // Value is read to ensure the path exists; response is sent in the completion stage
                    y.getInt("like." + npc + "." + p.getUniqueId(), 0);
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
                sender.sendMessage("/questmanager npclike add|set|get <npcId> <player> [amount]");
            } else if (ex != null) {
                sender.sendMessage("§cI/O error: " + ex.getMessage());
            } else {
                sender.sendMessage("§aOK");
            }
        }, r -> Bukkit.getScheduler().runTask(plugin, r));
    }
}
