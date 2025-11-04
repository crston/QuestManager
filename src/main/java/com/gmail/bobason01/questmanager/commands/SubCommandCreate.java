package com.gmail.bobason01.questmanager.commands;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public final class SubCommandCreate {
    public static void handle(QuestManagerPlugin plugin, CommandSender sender, String[] args) {
        if (!sender.hasPermission("questmanager.admin")) { plugin.msgs().send(sender, "error.no-perm"); return; }
        if (args.length < 2) { plugin.msgs().send(sender, "usage.create"); return; }
        String id = args[1].toLowerCase(Locale.ROOT);
        File qDir = new File(plugin.getDataFolder(), "quests");
        File file = new File(qDir, id + ".yml");
        if (file.exists()) { plugin.msgs().send(sender, "error.quest-exists", id); return; }
        Map<String, String> flags = parseFlags(Arrays.copyOfRange(args, 2, args.length));
        CompletableFuture.runAsync(() -> {
            if (!qDir.exists()) qDir.mkdirs();
            YamlConfiguration y = new YamlConfiguration();
            y.set("id", id); // 추가
            y.set("name", flags.getOrDefault("name", id));
            y.set("lore", List.of());
            y.set("event", "BLOCK_BREAK");
            y.set("target", "STONE");
            y.set("count", 10);
            try { y.save(file); } catch (IOException ex) { throw new RuntimeException(ex); }
        }, plugin.io()).whenCompleteAsync((v, ex) -> {
            if (ex != null) plugin.msgs().send(sender, "error.io", ex.getMessage());
            else plugin.msgs().send(sender, "quest.created", id);
        }, r -> Bukkit.getScheduler().runTask(plugin, r)).whenComplete((v, ex) -> {
            if (ex == null) {
                plugin.repo().loadAll();
            }
        });
    }
    private static Map<String, String> parseFlags(String[] arr) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String a : arr) {
            if (!a.contains(":")) continue;
            int i = a.indexOf(':');
            String k = a.substring(0, i).replaceFirst("^-", "").toLowerCase(Locale.ROOT);
            String v = a.substring(i + 1);
            out.put(k, v);
        }
        return out;
    }
}
