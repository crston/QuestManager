package com.gmail.bobason01.questmanager.core.quest;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class QuestDefinition {

    private String id;
    private String name;
    private List<String> lore = new ArrayList<>();
    private Material icon = Material.BOOK;
    private int modelData = 0;
    private int cooldown = 0;
    private final List<QuestStage> stages = new ArrayList<>();

    public String getId() { return id; }
    public void setId(String id) { this.id = id == null ? null : id.toLowerCase(Locale.ROOT); }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDisplayName() {
        return name != null ? name : (id != null ? id : "Unknown Quest");
    }

    public List<String> getLore() { return Collections.unmodifiableList(lore); }
    public void setLore(List<String> lore) { this.lore = lore == null ? new ArrayList<>() : new ArrayList<>(lore); }

    public Material getIcon() { return icon; }
    public void setIcon(Material icon) { this.icon = icon == null ? Material.BOOK : icon; }

    public int getModelData() { return modelData; }
    public void setModelData(int modelData) { this.modelData = modelData; }

    public int getCooldown() { return cooldown; }
    public void setCooldown(int cooldown) { this.cooldown = cooldown; }

    public List<QuestStage> getStages() { return Collections.unmodifiableList(stages); }
    public void setStages(List<QuestStage> list) {
        stages.clear();
        if (list != null) stages.addAll(list);
    }

    public void addStage(QuestStage s) { if (s != null) stages.add(s); }
    public QuestStage getStage(int index) { return (index >= 0 && index < stages.size()) ? stages.get(index) : null; }

    public static QuestDefinition fromConfig(String id, YamlConfiguration y) {
        QuestDefinition d = new QuestDefinition();
        d.setId(id);
        d.setName(y.getString("name", id));
        d.setLore(y.getStringList("lore"));
        String iconStr = y.getString("icon", "BOOK");
        try { d.setIcon(Material.valueOf(iconStr.toUpperCase(Locale.ROOT))); } catch (Exception ignored) { d.setIcon(Material.BOOK); }
        d.setModelData(y.getInt("model", 0));
        d.setCooldown(y.getInt("cooldown", 0));
        List<QuestStage> list = new ArrayList<>();
        if (y.isList("stages")) {
            List<Map<?, ?>> raw = y.getMapList("stages");
            int i = 0;
            for (Map<?, ?> m : raw) {
                QuestStage s = new QuestStage();
                Object idx = m.get("index");
                s.setIndex(idx instanceof Number ? ((Number) idx).intValue() : i);
                s.setName(String.valueOf(m.containsKey("name") ? m.get("name") : "Stage " + s.getIndex()));
                s.setEvent(String.valueOf(m.containsKey("event") ? m.get("event") : "NONE"));
                s.setStartConditions(toList(m.get("start")));
                s.setSuccessConditions(toList(m.get("success")));
                s.setFailConditions(toList(m.get("fail")));
                s.setRewards(toList(m.get("rewards")));
                s.setActions(toList(m.get("actions")));
                list.add(s);
                i++;
            }
        } else if (y.isConfigurationSection("stages")) {
            ConfigurationSection sec = y.getConfigurationSection("stages");
            if (sec != null) {
                for (String key : sec.getKeys(false)) {
                    QuestStage s = QuestStage.fromSection(key, sec.getConfigurationSection(key));
                    list.add(s);
                }
            }
        }
        d.setStages(list);
        return d;
    }

    public void saveToFile(File f) throws IOException {
        YamlConfiguration y = new YamlConfiguration();
        y.set("id", id);
        y.set("name", name == null ? id : name);
        y.set("lore", lore == null ? Collections.emptyList() : lore);
        y.set("icon", icon == null ? "BOOK" : icon.name());
        y.set("model", modelData);
        y.set("cooldown", cooldown);
        List<Map<String, Object>> stageList = new ArrayList<>();
        for (QuestStage s : stages) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("index", s.getIndex());
            m.put("name", s.getName());
            m.put("event", s.getEvent());
            m.put("start", s.getStartConditions());
            m.put("success", s.getSuccessConditions());
            m.put("fail", s.getFailConditions());
            m.put("rewards", s.getRewards());
            m.put("actions", s.getActions());
            stageList.add(m);
        }
        y.set("stages", stageList);
        y.save(f);
    }

    private static List<String> toList(Object o) {
        if (o == null) return new ArrayList<>();
        if (o instanceof List<?> l) {
            List<String> r = new ArrayList<>();
            for (Object e : l) r.add(String.valueOf(e));
            return r;
        }
        return new ArrayList<>();
    }

    public int getRewardPoints() {
        if (stages.isEmpty()) return 0;
        int total = 0;

        for (QuestStage stage : stages) {
            List<String> rewards = stage.getRewards();
            if (rewards == null || rewards.isEmpty()) continue;

            for (String raw : rewards) {
                if (raw == null) continue;
                String val = raw.trim().toUpperCase(Locale.ROOT);
                if (val.startsWith("POINTS") || val.startsWith("POINT")) {
                    try {
                        // 예: POINTS:50 → 50
                        String[] split = val.split("[:|]");
                        if (split.length > 1) {
                            total += Integer.parseInt(split[1].replaceAll("[^0-9-]", ""));
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        }

        return total;
    }
}
