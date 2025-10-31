package com.gmail.bobason01.questmanager.commands;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestManager;
import com.gmail.bobason01.questmanager.managers.MessageManager;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class QuestManagerCommand implements TabExecutor {
    private final QuestManagerPlugin plugin;
    private final QuestManager core;
    private final MessageManager msg;
    private final Map<UUID, String> pendingDelete = new ConcurrentHashMap<>();

    public QuestManagerCommand(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        this.core = plugin.getCore();
        this.msg = plugin.getMessageManager();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender,
                             @NotNull Command command,
                             @NotNull String label,
                             @NotNull String[] args) {

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "reload" -> handleReload(sender);
            case "setlang" -> handleSetLang(sender, args);
            case "create" -> handleCreate(sender, args);
            case "edit" -> handleEdit(sender, args);
            case "delete" -> handleDelete(sender, args);
            case "confirm" -> handleConfirm(sender);
            case "debug" -> handleDebug(sender);
            default -> sendHelp(sender);
        }
        return true;
    }

    private void handleReload(CommandSender sender) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            core.loadAll();
            plugin.getMessageManager().loadAll();
            sender.sendMessage(msg.get("reload", msg.get("prefix")));
        });
    }

    private void handleSetLang(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(msg.get("usage.setlang"));
            return;
        }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(msg.get("error.player-not-found", args[1]));
            return;
        }

        String lang = args[2].toLowerCase(Locale.ROOT);
        if (!msg.getAvailableLocales().contains(lang)) {
            sender.sendMessage(msg.get("error.unknown-lang", lang));
            return;
        }

        msg.setLocale(target, lang);
        sender.sendMessage(msg.get("lang.changed-other", target.getName(), lang));
        target.sendMessage(msg.get(target, "lang.changed-self", msg.get(target, "prefix"), lang));
    }

    private void handleCreate(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(msg.get("error.player-only"));
            return;
        }
        if (args.length < 2) {
            player.sendMessage(msg.get(player, "usage.create"));
            return;
        }
        String questId = args[1].toLowerCase(Locale.ROOT);
        if (core.getQuest(questId) != null) {
            player.sendMessage(msg.get(player, "error.quest-exists", msg.get(player, "prefix"), questId));
            return;
        }

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                plugin.getCore().startQuest(player, questId);
                player.sendMessage(msg.get(player, "quest.start", msg.get(player, "prefix"), questId));
            } catch (Exception e) {
                player.sendMessage(msg.get(player, "error.quest-create-fail", e.getMessage()));
            }
        });
    }

    private void handleEdit(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(msg.get("error.player-only"));
            return;
        }
        if (args.length < 2) {
            player.sendMessage(msg.get(player, "usage.edit"));
            return;
        }

        String questId = args[1].toLowerCase(Locale.ROOT);
        if (core.getQuest(questId) == null) {
            player.sendMessage(msg.get(player, "error.quest-not-found", msg.get(player, "prefix"), questId));
            return;
        }

        // GUI / Editor 기능은 Addon으로 분리
        player.sendMessage(msg.get(player, "edit.not-implemented"));
    }

    private void handleDelete(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(msg.get("error.player-only"));
            return;
        }

        if (args.length < 2) {
            player.sendMessage(msg.get(player, "usage.delete"));
            return;
        }

        String questId = args[1].toLowerCase(Locale.ROOT);
        if (core.getQuest(questId) == null) {
            player.sendMessage(msg.get(player, "error.quest-not-found", msg.get(player, "prefix"), questId));
            return;
        }

        pendingDelete.put(player.getUniqueId(), questId);
        player.sendMessage(msg.get(player, "confirm.delete", msg.get(player, "prefix")));
    }

    private void handleConfirm(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(msg.get("error.player-only"));
            return;
        }

        String questId = pendingDelete.remove(player.getUniqueId());
        if (questId == null) {
            player.sendMessage(msg.get(player, "error.no-pending-delete"));
            return;
        }

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            core.deleteQuest(questId);
            player.sendMessage(msg.get(player, "quest.deleted", msg.get(player, "prefix"), questId));
        });
    }

    private void handleDebug(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(msg.get("error.player-only"));
            return;
        }
        core.debug(player);
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(msg.get("help.header"));
        sender.sendMessage(msg.get("help.reload"));
        sender.sendMessage(msg.get("help.setlang"));
        sender.sendMessage(msg.get("help.create"));
        sender.sendMessage(msg.get("help.edit"));
        sender.sendMessage(msg.get("help.delete"));
        sender.sendMessage(msg.get("help.confirm"));
        sender.sendMessage(msg.get("help.debug"));
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull CommandSender sender,
                                               @NotNull Command command,
                                               @NotNull String alias,
                                               @NotNull String[] args) {
        if (args.length == 1) {
            return Arrays.asList("reload", "setlang", "create", "edit", "delete", "confirm", "debug");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("setlang")) {
            return new ArrayList<>(msg.getAvailableLocales());
        }
        return Collections.emptyList();
    }
}
