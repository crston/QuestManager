package com.gmail.bobason01.questmanager.core.condition;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import me.clip.placeholderapi.PlaceholderAPI;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.time.LocalTime;
import java.util.Locale;

public final class ConditionContext {
    private final QuestManagerPlugin plugin;
    private final Player player;

    public ConditionContext(QuestManagerPlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
    }

    public QuestManagerPlugin plugin() {
        return plugin;
    }

    public Player player() {
        return player;
    }

    public boolean hasPermission(String perm) {
        return player.hasPermission(perm);
    }

    public int level() {
        return player.getLevel();
    }

    public double health() {
        return player.getHealth();
    }

    public String world() {
        return player.getWorld().getName();
    }

    public boolean hasItem(Material type, int amount) {
        int need = amount;
        ItemStack[] contents = player.getInventory().getStorageContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack is = contents[i];
            if (is == null) continue;
            if (is.getType() == type) {
                need -= is.getAmount();
                if (need <= 0) return true;
            }
        }
        return false;
    }

    public boolean placeholderEquals(String placeholder, String expected) {
        if (!plugin.papi()) return false;
        String val = PlaceholderAPI.setPlaceholders(player, placeholder);
        return val.equalsIgnoreCase(expected);
    }

    public boolean placeholderContains(String placeholder, String needle) {
        if (!plugin.papi()) return false;
        String val = PlaceholderAPI.setPlaceholders(player, placeholder);
        return val.toLowerCase(Locale.ROOT).contains(needle.toLowerCase(Locale.ROOT));
    }

    public double balance() {
        if (!plugin.vault()) return 0.0;
        Economy eco = plugin.eco();
        if (eco == null) return 0.0;
        return eco.getBalance(player);
    }

    public double tps() {
        return plugin.getTPS();
    }

    public boolean timeBetween(String startHHmm, String endHHmm) {
        LocalTime now = LocalTime.now();
        LocalTime s = LocalTime.parse(fixTime(startHHmm));
        LocalTime e = LocalTime.parse(fixTime(endHHmm));
        if (s.equals(e)) return true;
        if (s.isBefore(e)) return !now.isBefore(s) && !now.isAfter(e);
        return !now.isBefore(s) || !now.isAfter(e);
    }

    private String fixTime(String t) {
        String s = t.trim();
        if (s.length() == 5 && s.charAt(2) == ':') return s;
        if (s.contains(":")) return s.length() >= 5 ? s.substring(0,5) : "00:00";
        if (s.length() == 4) return s.substring(0,2)+":"+s.substring(2);
        if (s.length() == 3) return "0"+s.charAt(0)+":"+s.substring(1);
        if (s.length() == 2) return s + ":00";
        if (s.length() == 1) return "0"+s+":00";
        if (s.length() >= 6) return s.substring(0,2)+":"+s.substring(2,4);
        return "00:00";
    }

    public boolean inWorld(String name) {
        return player.getWorld().getName().equalsIgnoreCase(name);
    }

    public boolean compareNumber(double left, String op, double right) {
        switch (op) {
            case "==": case "=": return left == right;
            case "!=": return left != right;
            case ">=": return left >= right;
            case "<=": return left <= right;
            case ">": return left > right;
            case "<": return left < right;
            default: return false;
        }
    }

    public boolean compareText(String left, String op, String right) {
        String l = left == null ? "" : left;
        String r = right == null ? "" : right;
        switch (op) {
            case "==": case "=": return l.equalsIgnoreCase(r);
            case "!=": return !l.equalsIgnoreCase(r);
            case "contains": return l.toLowerCase(Locale.ROOT).contains(r.toLowerCase(Locale.ROOT));
        }
        return !l.toLowerCase(Locale.ROOT).contains(r.toLowerCase(Locale.ROOT));
    }

    public boolean hasOnlinePlayersAtLeast(int count) {
        return Bukkit.getOnlinePlayers().size() >= count;
    }
}
