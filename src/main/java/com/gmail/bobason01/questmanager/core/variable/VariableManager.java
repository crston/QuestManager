package com.gmail.bobason01.questmanager.core.variable;

import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class VariableManager {
    private static final Map<String, String> global = new ConcurrentHashMap<>();
    private static final Map<UUID, Map<String, String>> player = new ConcurrentHashMap<>();
    public static void load() {}
    public static Object get(Player p, String key) {
        Map<String,String> m = player.get(p.getUniqueId());
        if (m != null && m.containsKey(key)) return m.get(key);
        return global.get(key);
    }
    public static void set(Player p, String data) {
        String[] a = data.split("\\s+", 2);
        if (a.length < 2) return;
        player.computeIfAbsent(p.getUniqueId(), k -> new ConcurrentHashMap<>()).put(a[0], a[1]);
    }
    public static void add(Player p, String data) {
        String[] a = data.split("\\s+", 2);
        if (a.length < 2) return;
        double v = parse(player.computeIfAbsent(p.getUniqueId(), k->new ConcurrentHashMap<>()).getOrDefault(a[0], "0")) + parse(a[1]);
        player.get(p.getUniqueId()).put(a[0], String.valueOf(v));
    }
    public static void subtract(Player p, String data) {
        String[] a = data.split("\\s+", 2);
        if (a.length < 2) return;
        double v = parse(player.computeIfAbsent(p.getUniqueId(), k->new ConcurrentHashMap<>()).getOrDefault(a[0], "0")) - parse(a[1]);
        player.get(p.getUniqueId()).put(a[0], String.valueOf(v));
    }
    public static void math(Player p, String data) { set(p, data); }
    public static void clear(UUID id) { player.remove(id); }
    private static double parse(String s){ try { return Double.parseDouble(s); } catch (Exception e){ return 0; } }
}
