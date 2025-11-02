package com.gmail.bobason01.questmanager.commands;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * QuestManagerCommand
 * /questmanager 명령어 메인 진입점
 * - 모든 서브 명령어 통합 처리
 * - GUI 안전 호출 및 TPS 친화적 구조
 */
public final class QuestManagerCommand implements TabExecutor {

    private final QuestManagerPlugin plugin;
    private final Map<UUID, String> pendingDelete = new HashMap<>();

    public QuestManagerCommand(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, @NotNull String[] args) {
        if (sender == null) return true;

        if (args.length == 0) {
            if (sender instanceof Player p) openMainSafe(p);
            else plugin.msgs().send(sender, "error.player-only");
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "reload" -> doReload(sender);
            case "create" -> doCreate(sender, args);
            case "edit" -> doEdit(sender, args);
            case "delete" -> doDelete(sender, args);
            case "confirm" -> doConfirm(sender);
            case "debug" -> doDebug(sender);
            case "leaderboard" -> {
                if (sender instanceof Player p) openLeaderboardSafe(p);
                else plugin.msgs().send(sender, "error.player-only");
            }
            default -> {
                if (sender instanceof Player p) openMainSafe(p);
                else plugin.msgs().send(sender, "error.player-only");
            }
        }
        return true;
    }

    private void openMainSafe(Player p) {
        if (plugin.gui() == null) {
            plugin.msgs().send(p, "error.gui-not-ready");
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().openMain(p));
    }

    private void openLeaderboardSafe(Player p) {
        if (plugin.gui() == null) {
            plugin.msgs().send(p, "error.gui-not-ready");
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().openLeaderboard(p, 0, null, true));
    }

    private void doReload(CommandSender s) {
        if (!s.hasPermission("questmanager.admin")) {
            plugin.msgs().send(s, "error.no-perm");
            return;
        }
        plugin.reloadAll();
        plugin.msgs().send(s, "system.reloaded");
    }

    private void doCreate(CommandSender s, String[] args) {
        if (!(s instanceof Player p)) {
            plugin.msgs().send(s, "error.player-only");
            return;
        }
        if (!p.hasPermission("questmanager.admin.create")) {
            plugin.msgs().send(p, "error.no-perm");
            return;
        }
        if (args.length < 2) {
            plugin.msgs().send(p, "usage.create");
            return;
        }
        String id = args[1].toLowerCase(Locale.ROOT);
        if (plugin.repo().get(id) != null) {
            plugin.msgs().send(p, "error.quest-exists", id);
            return;
        }
        QuestDefinition def = new QuestDefinition();
        def.setId(id);
        def.setName(id);
        plugin.repo().save(def);
        plugin.msgs().send(p, "quest.created", id);
        Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().edit().open(p, id));
    }

    private void doEdit(CommandSender s, String[] args) {
        if (!(s instanceof Player p)) {
            plugin.msgs().send(s, "error.player-only");
            return;
        }
        if (!p.hasPermission("questmanager.admin.edit")) {
            plugin.msgs().send(p, "error.no-perm");
            return;
        }
        if (args.length < 2) {
            plugin.msgs().send(p, "usage.edit");
            return;
        }
        String id = args[1].toLowerCase(Locale.ROOT);
        QuestDefinition def = plugin.repo().get(id);
        if (def == null) {
            plugin.msgs().send(p, "error.quest-not-found", id);
            return;
        }
        plugin.msgs().send(p, "quest.edited", id);
        Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().edit().open(p, id));
    }

    private void doDelete(CommandSender s, String[] args) {
        if (!s.hasPermission("questmanager.admin")) {
            plugin.msgs().send(s, "error.no-perm");
            return;
        }
        if (args.length < 2) {
            plugin.msgs().send(s, "usage.delete");
            return;
        }
        String id = args[1].toLowerCase(Locale.ROOT);
        if (plugin.core().getQuest(id) == null) {
            plugin.msgs().send(s, "error.quest-not-found", id);
            return;
        }
        UUID key = s instanceof Player p ? p.getUniqueId() : UUID.nameUUIDFromBytes(("console:" + s.getName()).getBytes());
        pendingDelete.put(key, id);
        plugin.msgs().send(s, "confirm.delete", id);
    }

    private void doConfirm(CommandSender s) {
        if (!s.hasPermission("questmanager.admin")) {
            plugin.msgs().send(s, "error.no-perm");
            return;
        }
        UUID key = s instanceof Player p ? p.getUniqueId() : UUID.nameUUIDFromBytes(("console:" + s.getName()).getBytes());
        String id = pendingDelete.remove(key);
        if (id == null) {
            plugin.msgs().send(s, "error.not-exists");
            return;
        }
        boolean ok = plugin.core().deleteQuest(id);
        if (ok) plugin.msgs().send(s, "quest.deleted", id);
        else plugin.msgs().send(s, "error.quest-not-found", id);
    }

    private void doDebug(CommandSender s) {
        if (!(s instanceof Player p)) {
            plugin.msgs().send(s, "error.player-only");
            return;
        }
        CompletableFuture.runAsync(() -> {
            var all = plugin.core().getAllProgress(p);
            s.sendMessage("§b§lQuestManager Debug Info");
            s.sendMessage("§7TPS: §f" + String.format(Locale.ROOT, "%.2f", plugin.getTPS()));
            s.sendMessage("§7Players: §f" + Bukkit.getOnlinePlayers().size());
            s.sendMessage("§7Quests: §f" + plugin.core().all().size());
            s.sendMessage("§7Cached Progress: §f" + all.size());
        }, plugin.io());
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1)
            return Arrays.asList("reload", "create", "edit", "delete", "confirm", "debug", "leaderboard");
        if (args.length == 2 && (args[0].equalsIgnoreCase("delete") || args[0].equalsIgnoreCase("edit")))
            return plugin.repo().all().stream()
                    .map(QuestDefinition::getId)
                    .filter(Objects::nonNull)
                    .sorted()
                    .collect(Collectors.toList());
        return Collections.emptyList();
    }
}
