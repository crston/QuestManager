package com.gmail.bobason01.questmanager.core.quest;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class QuestDefinition {
    private final String id;
    private final String name;
    private final List<String> lore;
    private final Map<String, QuestStage> stages;
    private final int repeatable;
    public QuestDefinition(String id, FileConfiguration cfg) {
        this.id = id;
        this.name = cfg.getString("name", id);
        this.lore = cfg.getStringList("lore");
        this.repeatable = cfg.getInt("repeatable", -1);
        this.stages = new LinkedHashMap<>();
        ConfigurationSection stagesSec = cfg.getConfigurationSection("stages");
        if (stagesSec != null) for (String stageId : stagesSec.getKeys(false)) {
            ConfigurationSection stageSec = stagesSec.getConfigurationSection(stageId);
            if (stageSec == null) continue;
            QuestStage stage = QuestStage.fromSection(id, stageId, stageSec);
            stages.put(stageId, stage);
        }
    }
    public String getId() { return id; }
    public String getDisplayName() { return name; }
    public List<String> getLore() { return lore; }
    public QuestStage getStage(String stageId) { return stages.get(stageId); }
    public Collection<QuestStage> getAllStages() { return stages.values(); }
    public int getRepeatable() { return repeatable; }
    public void save(File file) throws IOException {
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("name", name);
        cfg.set("lore", lore);
        cfg.set("repeatable", repeatable);
        ConfigurationSection stagesSec = cfg.createSection("stages");
        for (QuestStage stage : stages.values()) {
            ConfigurationSection stageSec = stagesSec.createSection(stage.getId());
            stage.serialize(stageSec);
        }
        cfg.save(file);
    }
    @Override public String toString() { return "QuestDefinition{" + "id='" + id + '\'' + ", stages=" + stages.size() + '}'; }
}
