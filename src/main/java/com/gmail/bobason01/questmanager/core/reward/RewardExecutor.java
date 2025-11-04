package com.gmail.bobason01.questmanager.core.reward;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.condition.ConditionEvaluator;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

public final class RewardExecutor {

    private RewardExecutor() {} // 인스턴스화 방지

    public static void execute(Player player, Map<String, RewardSet> rewardSets) {
        if (rewardSets == null || rewardSets.isEmpty()) return;

        QuestManagerPlugin plugin = QuestManagerPlugin.getInstance();

        // 기본 보상
        RewardSet def = rewardSets.get("default");
        if (def != null) executeSet(plugin, player, def);

        // 조건부 보상
        rewardSets.values().stream()
                .filter(set -> !"default".equalsIgnoreCase(set.getId()))
                .forEach(set -> {
                    String cond = set.getCondition();
                    if (cond == null || cond.isBlank()) return;
                    if (ConditionEvaluator.evaluate(plugin, player, cond)) {
                        executeSet(plugin, player, set);
                    }
                });
    }

    private static void executeSet(QuestManagerPlugin plugin, Player player, RewardSet set) {
        for (RewardEntry e : set.getEntries()) {
            switch (e.getType()) {
                case ITEM -> giveItem(player, e);
                case MONEY -> giveMoney(plugin, player, e);
                case EXP -> player.giveExp(e.getAmount());
                case COMMAND -> runCommand(player, e.getValue());
                case CUSTOM -> runCustom(player, e);
            }
        }
    }

    private static void giveItem(Player player, RewardEntry e) {
        Material mat = Material.matchMaterial(e.getValue());
        if (mat == null) return;
        player.getInventory().addItem(new ItemStack(mat, e.getAmount()));
    }

    private static void giveMoney(QuestManagerPlugin plugin, Player player, RewardEntry e) {
        if (plugin.eco() == null) return;
        plugin.eco().depositPlayer(player, e.getAmount());
    }

    private static void runCommand(Player player, String cmd) {
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("%player%", player.getName()));
    }

    private static void runCustom(Player player, RewardEntry e) {
        Bukkit.getLogger().info("[QuestManager] Custom reward for " + player.getName() + ": " + e);
    }
}
