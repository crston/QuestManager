package com.gmail.bobason01.questmanager.commands;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public final class SubCommandEdit {
    public static void handle(QuestManagerPlugin plugin, CommandSender sender, String[] args) {
        if (!sender.hasPermission("questmanager.admin")) { plugin.msgs().send(sender, "error.no-perm"); return; }
        if (args.length < 2) { plugin.msgs().send(sender, "usage.edit"); return; }
        String id = args[1].toLowerCase(Locale.ROOT);
        File qDir = new File(plugin.getDataFolder(), "quests");
        File file = new File(qDir, id + ".yml");
        if (!file.exists()) { plugin.msgs().send(sender, "error.quest-not-found", id); return; }
        Map<String, String> flags = parseFlags(Arrays.copyOfRange(args, 2, args.length));
        CompletableFuture.runAsync(() -> {
            YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
            if (flags.containsKey("name")) y.set("name", flags.get("name"));
            if (flags.containsKey("lore")) y.set("lore", Arrays.asList(flags.get("lore").split("\\|")));
            if (flags.containsKey("event")) y.set("event", flags.get("event"));
            if (flags.containsKey("target")) y.set("target", flags.get("target"));
            if (flags.containsKey("count")) y.set("count", Integer.parseInt(flags.get("count")));
            try { y.save(file); } catch (IOException ex) { throw new RuntimeException(ex); }
        }, plugin.io()).whenCompleteAsync((v, ex) -> {
            if (ex != null) plugin.msgs().send(sender, "error.io", ex.getMessage());
            else plugin.msgs().send(sender, "quest.edited", id);
        }, r -> Bukkit.getScheduler().runTask(plugin, r));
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
