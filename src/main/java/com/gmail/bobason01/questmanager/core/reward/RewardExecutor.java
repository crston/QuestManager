package com.gmail.bobason01.questmanager.core.reward;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

public final class RewardExecutor {
    private RewardExecutor() {}
    public static void executeSequentially(Player player, java.util.List<Reward> rewards, long delayTicks) {
        if (rewards == null || rewards.isEmpty()) return;
        new BukkitRunnable() {
            int index = 0;
            @Override public void run() {
                if (index >= rewards.size()) { cancel(); return; }
                execute(player, rewards.get(index++));
            }
        }.runTaskTimer(QuestManagerPlugin.getInstance(), 0L, Math.max(1, delayTicks));
    }
    public static void execute(Player player, Reward reward) {
        if (player == null || reward == null) return;
        String type = reward.getType().toLowerCase();
        String data = reward.getData();
        try {
            switch (type) {
                case "cmd", "command" -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), data.replace("%player%", player.getName()));
                case "message", "msg" -> player.sendMessage(apply(data, player));
                case "actionbar" -> player.spigot().sendMessage(ChatMessageType.ACTION_BAR,new TextComponent(apply(data, player)));
                case "title" -> player.sendTitle(apply(data, player), "", 10, 60, 10);
                case "sound" -> playSound(player, data);
                case "delay" -> { try { long d = Long.parseLong(data); Bukkit.getScheduler().runTaskLater(QuestManagerPlugin.getInstance(), () -> {}, Math.max(1, d)); } catch (Exception ignored) {} }
                case "give", "item" -> giveItem(player, data);
                default -> player.sendMessage("§c[QuestManager] Unknown reward: " + type);
            }
        } catch (Exception e) { player.sendMessage("§c[QuestManager] Reward error: " + e.getMessage()); }
    }
    private static void playSound(Player player, String soundData) {
        try {
            String[] parts = soundData.split(",");
            String soundName = parts[0].trim();
            float volume = parts.length > 1 ? Float.parseFloat(parts[1]) : 1f;
            float pitch = parts.length > 2 ? Float.parseFloat(parts[2]) : 1f;
            player.playSound(player.getLocation(), soundName, volume, pitch);
        } catch (Exception e) { player.sendMessage("§c[QuestManager] Sound fail: " + soundData); }
    }
    private static void giveItem(Player player, String data) {
        try {
            String[] parts = data.split(",");
            Material material = Material.matchMaterial(parts[0].trim().toUpperCase());
            int amount = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;
            if (material == null) { player.sendMessage("§c[QuestManager] Bad item: " + data); return; }
            player.getInventory().addItem(new ItemStack(material, amount));
        } catch (Exception e) { player.sendMessage("§c[QuestManager] Item fail: " + data); }
    }
    private static String apply(String msg, Player player) { return msg.replace("%player%", player.getName()); }
}
