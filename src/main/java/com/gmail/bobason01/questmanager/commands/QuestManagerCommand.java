package com.gmail.bobason01.questmanager.commands;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.stream.Collectors;

/**
 * QuestManagerCommand
 * - /questmanager 명령어의 모든 하위 기능을 담당
 * - editor, reload, list, create, edit, delete, variables 완전 통합
 */
public final class QuestManagerCommand implements TabExecutor {

    private final QuestManagerPlugin plugin;

    public QuestManagerCommand(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        PluginCommand cmd = plugin.getCommand("questmanager");
        if (cmd != null) cmd.setExecutor(this);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            help(sender);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        try {
            switch (sub) {
                case "editor" -> {
                    if (!(sender instanceof Player p)) {
                        sender.sendMessage("§c플레이어만 사용 가능합니다.");
                        return true;
                    }
                    plugin.gui().editor().open(p, 0);
                }

                case "reload" -> {
                    plugin.repo().loadAll();
                    sender.sendMessage("§a퀘스트 데이터를 다시 불러왔습니다.");
                }

                case "list" -> {
                    List<String> ids = plugin.repo().all().stream()
                            .map(QuestDefinition::getId)
                            .sorted()
                            .toList();
                    if (ids.isEmpty()) {
                        sender.sendMessage("§7등록된 퀘스트가 없습니다.");
                    } else {
                        sender.sendMessage("§b퀘스트 목록: §f" + String.join("§7, §f", ids));
                    }
                }

                case "create" -> {
                    // SubCommandCreate 호출
                    SubCommandCreate.handle(plugin, sender, args);
                }

                case "edit" -> {
                    // SubCommandEdit 호출
                    SubCommandEdit.handle(plugin, sender, args);
                }

                case "delete" -> {
                    if (args.length < 2) {
                        sender.sendMessage("§e/questmanager delete <id>");
                        return true;
                    }
                    String id = args[1];
                    if (!plugin.repo().exists(id)) {
                        sender.sendMessage("§c해당 ID의 퀘스트를 찾을 수 없습니다: " + id);
                        return true;
                    }
                    boolean ok = plugin.repo().delete(id);
                    sender.sendMessage(ok ? "§c퀘스트가 삭제되었습니다: " + id : "§c삭제 실패: " + id);
                }

                case "variables" -> {
                    // SubCommandVariables 호출
                    SubCommandVariables.handle(plugin, sender, args);
                }

                default -> help(sender);
            }
        } catch (Exception ex) {
            sender.sendMessage("§c명령어 실행 중 오류가 발생했습니다: " + ex.getMessage());
            ex.printStackTrace();
        }
        return true;
    }

    private void help(CommandSender s) {
        s.sendMessage("§b/questmanager editor §7- GUI 편집기 열기");
        s.sendMessage("§b/questmanager reload §7- 퀘스트 데이터 리로드");
        s.sendMessage("§b/questmanager list §7- 퀘스트 목록 보기");
        s.sendMessage("§b/questmanager create <id> [-name:이름] [-event:이벤트] ... §7- 퀘스트 생성");
        s.sendMessage("§b/questmanager edit <id> [-name:이름] [-target:타겟] ... §7- 퀘스트 수정");
        s.sendMessage("§b/questmanager delete <id> §7- 퀘스트 삭제");
        s.sendMessage("§b/questmanager variables get|set|del|list ... §7- 변수 관리");
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return Arrays.asList("editor", "reload", "list", "create", "edit", "delete", "variables")
                    .stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .collect(Collectors.toList());
        }

        if (args.length == 2) {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "delete", "edit" -> {
                    return plugin.repo().all().stream()
                            .map(QuestDefinition::getId)
                            .filter(id -> id.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT)))
                            .sorted()
                            .collect(Collectors.toList());
                }
                case "create" -> {
                    return List.of("<id>");
                }
                case "variables" -> {
                    return List.of("get", "set", "del", "list");
                }
            }
        }

        if (args.length == 3 && "variables".equalsIgnoreCase(args[0])) {
            return List.of("<key>");
        }

        if (args.length == 4 && "variables".equalsIgnoreCase(args[0]) && "set".equalsIgnoreCase(args[1])) {
            return List.of("<value>");
        }

        return Collections.emptyList();
    }
}
