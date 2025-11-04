package com.gmail.bobason01.questmanager.core.action;

import org.bukkit.entity.Player;

public abstract class Action {
    private final String id;
    public Action(String id) { this.id = id == null ? "" : id.toLowerCase(); }
    public String getId() { return id; }
    public abstract void execute(Player player);
}
