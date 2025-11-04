package com.gmail.bobason01.questmanager.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class GuiHolder implements InventoryHolder {
    private final String type;
    private Inventory inventory;

    public GuiHolder(String type) {
        if (type == null || type.isEmpty()) throw new IllegalArgumentException("type");
        this.type = type;
    }

    public String id() {
        return type;
    }

    public String getType() {
        return type;
    }

    public boolean is(String s) {
        return s != null && type.equalsIgnoreCase(s);
    }

    public void setInventory(Inventory inv) {
        this.inventory = inv;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public static GuiHolder of(InventoryHolder holder) {
        return holder instanceof GuiHolder ? (GuiHolder) holder : null;
    }

    @Override
    public String toString() {
        return "GuiHolder{type='" + type + "'}";
    }
}
