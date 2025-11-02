package com.gmail.bobason01.questmanager.core.quest;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class YamlStorageAdapter implements QuestStorageAdapter {

    private final QuestManagerPlugin plugin;
    private final File folder;
    private final Map<String, QuestDefinition> cache = new ConcurrentHashMap<>();

    public YamlStorageAdapter(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "quests");
        if (!folder.exists()) folder.mkdirs();
        loadAll();
    }

    @Override
    public Collection<QuestDefinition> loadAll() {
        File[] files = folder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return Collections.emptyList();
        cache.clear();
        for (File f : files) {
            String id = f.getName().substring(0, f.getName().length() - 4);
            try {
                YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
                QuestDefinition def = QuestDefinition.fromConfig(id, y);
                cache.put(id.toLowerCase(Locale.ROOT), def);
            } catch (Throwable t) {
                plugin.getLogger().warning("Failed to load quest: " + id + " (" + t.getMessage() + ")");
            }
        }
        return cache.values();
    }

    @Override
    public QuestDefinition load(String id) {
        if (id == null) return null;
        String key = id.toLowerCase(Locale.ROOT);
        if (cache.containsKey(key)) return cache.get(key);
        File f = new File(folder, key + ".yml");
        if (!f.exists()) return null;
        try {
            YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
            QuestDefinition def = QuestDefinition.fromConfig(key, y);
            cache.put(key, def);
            return def;
        } catch (Throwable t) {
            plugin.getLogger().warning("Failed to load quest: " + id + " (" + t.getMessage() + ")");
            return null;
        }
    }

    @Override
    public void save(QuestDefinition def) {
        if (def == null || def.getId() == null) return;
        String key = def.getId().toLowerCase(Locale.ROOT);
        File f = new File(folder, key + ".yml");
        try {
            def.saveToFile(f);
            cache.put(key, def);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save quest: " + key + " (" + e.getMessage() + ")");
        }
    }

    @Override
    public void delete(String id) {
        if (id == null) return;
        String key = id.toLowerCase(Locale.ROOT);
        cache.remove(key);
        File f = new File(folder, key + ".yml");
        if (f.exists()) f.delete();
    }

    @Override
    public void close() {
        cache.clear();
    }
}
