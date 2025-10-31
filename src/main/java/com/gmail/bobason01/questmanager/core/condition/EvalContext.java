package com.gmail.bobason01.questmanager.core.condition;

import org.bukkit.entity.Player;
import java.util.HashMap;
import java.util.Map;

public final class EvalContext {
    private final Player player;
    private final Map<String, Object> cache = new HashMap<>();
    public EvalContext(Player player) { this.player = player; }
    public Player getPlayer() { return player; }
    public boolean has(String key) { return cache.containsKey(key); }
    public Object get(String key) { return cache.get(key); }
    public void set(String key, Object value) { cache.put(key, value); }
    public void clear() { cache.clear(); }
    @Override public String toString() { return "EvalContext{" + player.getName() + ", vars=" + cache.size() + "}"; }
}
