package com.gmail.bobason01.questmanager.core.event;

import org.bukkit.event.Event;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEvent;

/**
 * ConditionEventMap
 * Maps Bukkit events to condition keywords.
 */
public final class ConditionEventMap {

    private ConditionEventMap() {}

    public static String from(Event e) {
        if (e instanceof BlockBreakEvent) return "BLOCK_BREAK";
        if (e instanceof EntityDeathEvent) return "ENTITY_KILL";
        if (e instanceof PlayerInteractEvent) return "INTERACT";
        if (e instanceof PlayerFishEvent) return "FISH";
        return null;
    }
}
