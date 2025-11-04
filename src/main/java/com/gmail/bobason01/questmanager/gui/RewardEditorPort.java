package com.gmail.bobason01.questmanager.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;

public interface RewardEditorPort {
    boolean allowGuard(Inventory inv, InventoryClickEvent e);
    void click(Player p,
               String questId,
               String stageId,
               int slot,
               ClickType type,
               Inventory inv,
               InventoryClickEvent raw);
}
