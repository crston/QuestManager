package com.gmail.bobason01.questmanager.commands;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public final class SubCommandNPCMove {

    private static final Map<UUID, Recording> rec = new ConcurrentHashMap<>();

    public static void handle(QuestManagerPlugin plugin, CommandSender sender, String[] args) {
        if (!sender.hasPermission("questmanager.admin")) {
            sender.sendMessage(plugin.msgs().get("error.no-perm"));
            return;
        }

        if (args.length < 2) {
            sender.sendMessage("/questmanager npcmove record <id>");
            sender.sendMessage("/questmanager npcmove record <id> stop");
            sender.sendMessage("/questmanager npcmove delete <id>");
            sender.sendMessage("/questmanager npcmove list");
            return;
        }

        String sub = args[1].toLowerCase(Locale.ROOT);
        if (sub.equals("record")) {
            if (!(sender instanceof Player p)) {
                sender.sendMessage(plugin.msgs().get("error.player-only"));
                return;
            }
            if (args.length == 3) {
                String id = args[2];
                rec.put(p.getUniqueId(), new Recording(id, System.currentTimeMillis(), new ArrayList<>()));
                sender.sendMessage("§aRecording start: " + id);

                Bukkit.getScheduler().runTaskTimer(plugin, task -> {
                    Recording r = rec.get(p.getUniqueId());
                    if (r == null) {
                        task.cancel();
                        return;
                    }
                    Location l = p.getLocation();
                    r.points.add(Arrays.asList(
                            l.getWorld().getName(), l.getX(), l.getY(), l.getZ(),
                            l.getYaw(), l.getPitch(), System.currentTimeMillis()));
                }, 0L, 5L);
                return;
            }
            if (args.length == 4 && args[3].equalsIgnoreCase("stop")) {
                Recording r = rec.remove(((Player) sender).getUniqueId());
                if (r == null) {
                    sender.sendMessage("§cNo recording");
                    return;
                }
                save(plugin, r, sender);
                return;
            }
            sender.sendMessage("/questmanager npcmove record <id>");
            return;
        }

        if (sub.equals("delete")) {
            if (args.length < 3) {
                sender.sendMessage("/questmanager npcmove delete <id>");
                return;
            }
            String id = args[2];
            File f = new File(new File(plugin.getDataFolder(), "npcmove"), id + ".yml");
            if (!f.exists()) {
                sender.sendMessage("§cNot found");
                return;
            }
            CompletableFuture.runAsync(f::delete, plugin.io())
                    .whenCompleteAsync((v, ex) -> sender.sendMessage("§aDeleted: " + id),
                            r -> Bukkit.getScheduler().runTask(plugin, r));
            return;
        }

        if (sub.equals("list")) {
            File dir = new File(plugin.getDataFolder(), "npcmove");
            File[] arr = dir.exists() ? dir.listFiles((d, n) -> n.endsWith(".yml")) : new File[0];
            if (arr == null || arr.length == 0) {
                sender.sendMessage("§7Empty");
                return;
            }
            for (File f : arr) sender.sendMessage("§b" + f.getName().replace(".yml", ""));
            return;
        }

        sender.sendMessage("/questmanager npcmove record <id>");
    }

    private static void save(QuestManagerPlugin plugin, Recording r, CommandSender sender) {
        CompletableFuture.runAsync(() -> {
            File dir = new File(plugin.getDataFolder(), "npcmove");
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, r.id + ".yml");
            YamlConfiguration y = new YamlConfiguration();
            y.set("id", r.id);
            y.set("startedAt", r.startedAt);
            y.set("points", r.points);
            try {
                y.save(f);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }, plugin.io()).whenCompleteAsync((v, ex) -> {
            if (ex != null)
                sender.sendMessage("§cI/O error: " + ex.getMessage());
            else sender.sendMessage("§aSaved: " + r.id + " §7points=" + r.points.size());
        }, r2 -> Bukkit.getScheduler().runTask(plugin, r2));
    }

    private static final class Recording {
        final String id;
        final long startedAt;
        final List<List<Object>> points;
        Recording(String id, long startedAt, List<List<Object>> points) {
            this.id = id;
            this.startedAt = startedAt;
            this.points = points;
        }
    }
}
