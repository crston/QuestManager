package com.gmail.bobason01.questmanager.core.condition;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * DefaultTokenResolver
 * Provides common tokens and inventory material counters.
 */
public final class DefaultTokenResolver implements TokenResolver {

    @Override
    public Double resolve(Player player, String token) {
        if (token == null) return null;
        String t = token.trim();

        // placeholders
        if (t.equalsIgnoreCase("%player_level%")) return (double) player.getLevel();
        if (t.equalsIgnoreCase("%player_health%")) return player.getHealth();
        if (t.equalsIgnoreCase("%player_food%")) return (double) player.getFoodLevel();
        if (t.equalsIgnoreCase("%player_exp%")) return (double) player.getTotalExperience();
        if (t.equalsIgnoreCase("%player_y%")) return player.getLocation().getY();

        // material count in inventory: STONE, DIAMOND, etc
        try {
            Material m = Material.matchMaterial(t.toUpperCase());
            if (m != null) {
                int total = 0;
                for (ItemStack is : player.getInventory().getContents()) {
                    if (is != null && is.getType() == m) total += is.getAmount();
                }
                return (double) total;
            }
        } catch (Throwable ignored) {}

        return null;
    }
}
