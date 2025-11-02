package com.gmail.bobason01.questmanager.gui;

import org.bukkit.inventory.Inventory;

public final class MenuSession {
    private final String menuId;
    private final Inventory inventory;
    public MenuSession(String menuId, Inventory inv) { this.menuId = menuId; this.inventory = inv; }
    public String getMenuId() { return menuId; }
    public Inventory getInventory() { return inventory; }
}
