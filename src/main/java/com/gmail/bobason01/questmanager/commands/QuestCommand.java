package com.gmail.bobason01.questmanager.commands;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;

public final class QuestCommand implements TabExecutor {

    private final QuestManagerPlugin plugin;

    public QuestCommand(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player p)) {
            plugin.msgs().send(sender, "error.player-only");
            return true;
        }
        if (p == null || !p.isOnline()) {
            plugin.getLogger().warning("[QuestManager] /quest called by invalid player: " + sender.getName());
            plugin.msgs().send(sender, "error.player-only");
            return true;
        }

        // 메인 GUI 열기
        plugin.gui().openMain(p);
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String alias, @NotNull String[] args) {
        // /quest 명령어는 인자가 없으므로 빈 리스트 반환
        return Collections.emptyList();
    }
}
