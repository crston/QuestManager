package com.gmail.bobason01.questmanager.core.quest;

import org.bukkit.configuration.ConfigurationSection;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class Quest {

    private final String id;
    private String name;
    private String lore;
    private final Map<String, QuestStage> stages = new ConcurrentHashMap<>();

    public Quest(String id, String name, String lore) {
        this.id = id;
        this.name = name;
        this.lore = lore;
    }

    public static Quest fromConfig(String id, ConfigurationSection section) {
        if (section == null) return null;
        String name = section.getString("name", id);
        String lore = String.join("\n", section.getStringList("lore"));
        Quest quest = new Quest(id, name, lore);

        if (section.isConfigurationSection("stages")) {
            ConfigurationSection stagesSec = section.getConfigurationSection("stages");
            for (String stageId : stagesSec.getKeys(false)) {
                ConfigurationSection s = stagesSec.getConfigurationSection(stageId);
                QuestStage stage = QuestStage.fromSection(id, stageId, s);

                if (stage != null) quest.stages.put(stageId.toLowerCase(Locale.ROOT), stage);
            }
        }
        return quest;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getLore() {
        return lore;
    }

    public Map<String, QuestStage> getStages() {
        return Collections.unmodifiableMap(stages);
    }

    public QuestStage getStage(String id) {
        return stages.get(id.toLowerCase(Locale.ROOT));
    }

    public void updateName(String newName) {
        if (newName != null) this.name = newName;
    }

    public void updateLore(String newLore) {
        if (newLore != null) this.lore = newLore;
    }

    @Override
    public String toString() {
        return "Quest{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", stages=" + stages.size() +
                '}';
    }
}
