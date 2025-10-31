package com.gmail.bobason01.questmanager.core.quest;

import com.gmail.bobason01.questmanager.core.condition.ConditionNode;
import com.gmail.bobason01.questmanager.core.condition.ConditionParser;
import com.gmail.bobason01.questmanager.core.reward.Reward;
import org.bukkit.configuration.ConfigurationSection;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class QuestStage {
    private final String questId;
    private final String id;
    private final String name;
    private final String event;
    private final List<String> lore;
    private final List<ConditionNode> startConditions;
    private final List<ConditionNode> successConditions;
    private final List<ConditionNode> failConditions;
    private final List<Reward> rewards;
    public QuestStage(String questId, String id, String name, String event, List<String> lore, List<ConditionNode> start, List<ConditionNode> success, List<ConditionNode> fail, List<Reward> rewards) {
        this.questId = questId; this.id = id; this.name = name; this.event = event; this.lore = lore; this.startConditions = start; this.successConditions = success; this.failConditions = fail; this.rewards = rewards;
    }
    public static QuestStage fromSection(String questId, String id, ConfigurationSection section) {
        String name = section.getString("name", id);
        String event = section.getString("event", "CUSTOM");
        List<String> lore = section.getStringList("lore");
        List<ConditionNode> start = new ArrayList<>();
        List<ConditionNode> success = new ArrayList<>();
        List<ConditionNode> fail = new ArrayList<>();
        if (section.isConfigurationSection("conditions")) {
            ConfigurationSection conds = section.getConfigurationSection("conditions");
            if (conds.isList("start")) for (String s : conds.getStringList("start")) start.add(ConditionParser.parse(s));
            else if (conds.isString("start")) start.add(ConditionParser.parse(conds.getString("start")));
            if (conds.isList("success")) for (String s : conds.getStringList("success")) success.add(ConditionParser.parse(s));
            else if (conds.isString("success")) success.add(ConditionParser.parse(conds.getString("success")));
            if (conds.isList("fail")) for (String s : conds.getStringList("fail")) fail.add(ConditionParser.parse(s));
            else if (conds.isString("fail")) fail.add(ConditionParser.parse(conds.getString("fail")));
        }
        List<Reward> rewards = new ArrayList<>();
        if (section.isList("rewards")) for (String r : section.getStringList("rewards")) rewards.add(Reward.parse(r));
        else if (section.isConfigurationSection("rewards")) {
            ConfigurationSection rw = section.getConfigurationSection("rewards");
            for (String k : rw.getKeys(false)) {
                if (rw.isList(k)) for (String r : rw.getStringList(k)) rewards.add(Reward.parse(r));
                else if (rw.isConfigurationSection(k)) {
                    ConfigurationSection nested = rw.getConfigurationSection(k);
                    if (nested.isList("rewards")) for (String r : nested.getStringList("rewards")) rewards.add(Reward.parse(r));
                }
            }
        }
        return new QuestStage(questId, id, name, event, lore, start, success, fail, rewards);
    }
    public void serialize(ConfigurationSection out) {
        out.set("name", name);
        out.set("event", event);
        out.set("lore", lore);
        ConfigurationSection conds = out.createSection("conditions");
        List<String> s = new ArrayList<>(); for (ConditionNode n : startConditions) s.add(n.toString()); conds.set("start", s);
        List<String> sc = new ArrayList<>(); for (ConditionNode n : successConditions) sc.add(n.toString()); conds.set("success", sc);
        List<String> f = new ArrayList<>(); for (ConditionNode n : failConditions) f.add(n.toString()); conds.set("fail", f);
        List<String> rw = new ArrayList<>(); for (Reward r : rewards) rw.add(r.getType() + "|" + r.getData()); out.set("rewards", rw);
    }
    public String getQuestId() { return questId; }
    public String getId() { return id; }
    public String getEvent() { return event; }
    public String getName() { return name; }
    public List<String> getLore() { return Collections.unmodifiableList(lore); }
    public List<ConditionNode> getStartConditions() { return Collections.unmodifiableList(startConditions); }
    public List<ConditionNode> getSuccessConditions() { return Collections.unmodifiableList(successConditions); }
    public List<ConditionNode> getFailConditions() { return Collections.unmodifiableList(failConditions); }
    public List<Reward> getRewards() { return Collections.unmodifiableList(rewards); }
    @Override public String toString() { return questId + ":" + id + " (" + event + ")"; }
}
