package com.gmail.bobason01.questmanager.core.action;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.reward.Reward;
import com.gmail.bobason01.questmanager.core.reward.RewardExecutor;
import com.gmail.bobason01.questmanager.core.variable.VariableManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import java.util.List;
import java.util.Locale;

public final class ActionExecutor {
    private ActionExecutor() {}
    public static void execute(Player player, List<String> actions) {
        if (actions == null || actions.isEmpty()) return;
        new BukkitRunnable() {
            int index = 0;
            long wait = 0L;
            @Override public void run() {
                if (index >= actions.size()) { cancel(); return; }
                if (wait > 0) { wait--; return; }
                String raw = actions.get(index++).trim();
                if (raw.isEmpty()) return;
                String upper = raw.split("\\|", 2)[0].trim().toUpperCase(Locale.ROOT);
                if (upper.equals("DELAY")) {
                    String data = raw.contains("|") ? raw.substring(raw.indexOf('|')+1).trim() : "1";
                    try { wait = Math.max(1L, Long.parseLong(data)); } catch (Exception ignored) {}
                    return;
                }
                runAction(player, raw);
            }
        }.runTaskTimer(QuestManagerPlugin.getInstance(), 0L, 1L);
    }
    public static void runAction(Player player, String raw) {
        String[] parts = raw.split("\\|", 2);
        String type = parts[0].trim().toUpperCase();
        String data = parts.length > 1 ? parts[1].trim() : "";
        switch (type) {
            case "CMD", "COMMAND" -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), data.replace("%player%", player.getName()));
            case "MESSAGE", "MSG" -> player.sendMessage(data.replace("%player%", player.getName()));
            case "ACTIONBAR" -> player.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,new net.md_5.bungee.api.chat.TextComponent(data));
            case "TITLE" -> player.sendTitle(data, "", 10, 60, 10);
            case "SOUND" -> player.playSound(player.getLocation(), data, 1f, 1f);
            case "PARTICLE" -> { try { String[] p = data.split(","); org.bukkit.Particle pt = org.bukkit.Particle.valueOf(p[0].trim().toUpperCase()); player.getWorld().spawnParticle(pt, player.getLocation(), 20); } catch (Exception ignored) {} }
            case "REWARD" -> RewardExecutor.execute(player, Reward.parse(data));
            case "SETVARIABLE" -> VariableManager.set(player, data);
            case "ADDVARIABLE" -> VariableManager.add(player, data);
            case "SUBVARIABLE" -> VariableManager.subtract(player, data);
            case "MATHVARIABLE" -> VariableManager.math(player, data);
            default -> player.sendMessage("§c[QuestManager] Unknown action: " + raw);
        }
    }
}
