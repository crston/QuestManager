package com.gmail.bobason01.questmanager.commands;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class SubCommandVariables {

    public static void handle(QuestManagerPlugin plugin, CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("/questmanager variables get <key> [player]");
            sender.sendMessage("/questmanager variables set <key> <value> [player]");
            sender.sendMessage("/questmanager variables del <key> [player]");
            sender.sendMessage("/questmanager variables list [player]");
            return;
        }

        String sub = args[1].toLowerCase(Locale.ROOT);
        File f = new File(plugin.getDataFolder(), "variables.yml");

        // I/O 전용 비동기 처리
        CompletableFuture.runAsync(() -> {
            YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
            switch (sub) {
                case "get" -> {
                    if (args.length < 3) throw new IllegalArgumentException("get");
                    String key = args[2];
                    String path = args.length >= 4
                            ? "player." + getUuid(args[3]) + "." + key
                            : "global." + key;
                    Object val = y.get(path);
                    if (val == null) throw new IllegalStateException("notfound");
                }
                case "set" -> {
                    if (args.length < 4) throw new IllegalArgumentException("set");
                    String key = args[2];
                    String val = args[3];
                    if (args.length >= 5)
                        y.set("player." + getUuid(args[4]) + "." + key, val);
                    else y.set("global." + key, val);
                }
                case "del" -> {
                    if (args.length < 3) throw new IllegalArgumentException("del");
                    String key = args[2];
                    if (args.length >= 4)
                        y.set("player." + getUuid(args[3]) + "." + key, null);
                    else y.set("global." + key, null);
                }
                case "list" -> {
                    if (args.length >= 3) {
                        var sec = y.getConfigurationSection("player." + getUuid(args[2]));
                        if (sec == null) throw new IllegalStateException("empty");
                    } else {
                        var sec = y.getConfigurationSection("global");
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
                sender.sendMessage("/questmanager variables get|set|del|list ...");
            } else if (ex instanceof IllegalStateException) {
                sender.sendMessage("§7No data");
            } else if (ex != null) {
                // 예외 메시지 단순화
                sender.sendMessage("§cI/O error: " + ex.getMessage());
            } else {
                sender.sendMessage("§aOK");
            }
        }, r -> Bukkit.getScheduler().runTask(plugin, r));
    }

    private static UUID getUuid(String name) {
        OfflinePlayer p = Bukkit.getOfflinePlayer(name);
        return p.getUniqueId();
    }
}
