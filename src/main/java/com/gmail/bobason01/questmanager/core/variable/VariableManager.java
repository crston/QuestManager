package com.gmail.bobason01.questmanager.core.variable;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class VariableManager {
    private static final Map<String, Object> globalVars = new ConcurrentHashMap<>();
    private static final Map<UUID, Map<String, Object>> playerVars = new ConcurrentHashMap<>();
    private VariableManager() {}

    public static void load() {
        File file = new File(QuestManagerPlugin.getInstance().getDataFolder(), "variables.yml");
        if (!file.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        if (cfg.isConfigurationSection("global")) for (String key : cfg.getConfigurationSection("global").getKeys(false)) globalVars.put(key, cfg.get("global." + key));
    }

    public static void saveAsync() {
        Bukkit.getScheduler().runTaskAsynchronously(QuestManagerPlugin.getInstance(), () -> {
            File file = new File(QuestManagerPlugin.getInstance().getDataFolder(), "variables.yml");
            YamlConfiguration cfg = new YamlConfiguration();
            for (Map.Entry<String, Object> e : globalVars.entrySet()) cfg.set("global." + e.getKey(), e.getValue());
            try { cfg.save(file); } catch (IOException ignored) {}
        });
    }

    public static Object get(Player player, String id) {
        if (id == null) return null;
        if (id.startsWith("global:")) return globalVars.getOrDefault(id.substring(7), 0);
        return playerVars.computeIfAbsent(player.getUniqueId(), u -> new ConcurrentHashMap<>()).getOrDefault(id, 0);
    }

    public static void set(Player player, String data) {
        String[] parts = data.split("\\|");
        if (parts.length < 2) return;
        String id = parts[0].trim();
        String value = parts[1].trim();
        Object parsed = parseValue(value, parts.length > 2 ? parts[2] : "STRING");
        if (id.startsWith("global:")) { globalVars.put(id.substring(7), parsed); saveAsync(); }
        else playerVars.computeIfAbsent(player.getUniqueId(), u -> new ConcurrentHashMap<>()).put(id, parsed);
    }

    public static void add(Player player, String data) {
        String[] parts = data.split("\\|");
        if (parts.length < 2) return;
        String id = parts[0].trim();
        double addVal = Double.parseDouble(parts[1]);
        Object current = get(player, id);
        double result = toDouble(current) + addVal;
        set(player, id + "|" + result + "|DOUBLE");
    }

    public static void subtract(Player player, String data) {
        String[] parts = data.split("\\|");
        if (parts.length < 2) return;
        String id = parts[0].trim();
        double subVal = Double.parseDouble(parts[1]);
        Object current = get(player, id);
        double result = toDouble(current) - subVal;
        set(player, id + "|" + result + "|DOUBLE");
    }

    public static void math(Player player, String data) {
        String[] parts = data.split("\\|");
        if (parts.length < 2) return;
        String id = parts[0].trim();
        String expr = parts[1].trim();
        Object current = get(player, id);
        double value = toDouble(current);
        try {
            double result = evalMath(expr.replace("{value}", String.valueOf(value)));
            set(player, id + "|" + result + "|DOUBLE");
        } catch (Exception ignored) {}
    }

    public static void clear(UUID id) { playerVars.remove(id); }

    public static TopEntry getTopPlayerByGlobalNumber(String key, int rank) {
        List<TopEntry> list = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            Object v = get(p, "global:" + key);
            int val = 0;
            if (v instanceof Number n) val = n.intValue();
            else { try { val = Integer.parseInt(String.valueOf(v)); } catch (Exception ignored) {} }
            list.add(new TopEntry(p.getName(), val));
        }
        list.sort((a, b) -> Integer.compare(b.value, a.value));
        if (rank <= 0 || rank > list.size()) return new TopEntry("", 0);
        return list.get(rank - 1);
    }

    public record TopEntry(String name, int value) {}

    private static Object parseValue(String s, String type) {
        type = type.toUpperCase();
        switch (type) {
            case "INTEGER": return Integer.parseInt(s);
            case "DOUBLE": return Double.parseDouble(s);
            case "BOOLEAN": return Boolean.parseBoolean(s);
            default: return s;
        }
    }

    private static double toDouble(Object o) {
        if (o instanceof Number n) return n.doubleValue();
        try { return Double.parseDouble(String.valueOf(o)); } catch (Exception e) { return 0.0; }
    }

    private static double evalMath(String expr) {
        return new Object() {
            int pos = -1, ch;
            void nextChar() { ch = (++pos < expr.length()) ? expr.charAt(pos) : -1; }
            boolean eat(int c) { while (ch == ' ') nextChar(); if (ch == c) { nextChar(); return true; } return false; }
            double parse() { nextChar(); double x = parseExpression(); if (pos < expr.length()) throw new RuntimeException(); return x; }
            double parseExpression() { double x = parseTerm(); for (;;) { if (eat('+')) x += parseTerm(); else if (eat('-')) x -= parseTerm(); else return x; } }
            double parseTerm() { double x = parseFactor(); for (;;) { if (eat('*')) x *= parseFactor(); else if (eat('/')) x /= parseFactor(); else return x; } }
            double parseFactor() { if (eat('+')) return parseFactor(); if (eat('-')) return -parseFactor(); double x; int startPos = this.pos; if (eat('(')) { x = parseExpression(); eat(')'); } else if ((ch >= '0' && ch <= '9') || ch == '.') { while ((ch >= '0' && ch <= '9') || ch == '.') nextChar(); x = Double.parseDouble(expr.substring(startPos, this.pos)); } else { throw new RuntimeException(); } return x; }
        }.parse();
    }
}
