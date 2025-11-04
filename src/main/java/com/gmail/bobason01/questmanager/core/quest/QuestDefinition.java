package com.gmail.bobason01.questmanager.core.quest;

import com.gmail.bobason01.questmanager.core.reward.RewardEntry;
import com.gmail.bobason01.questmanager.core.reward.RewardSet;
import com.gmail.bobason01.questmanager.core.reward.RewardType;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * QuestDefinition
 * - 퀘스트의 전체 정의 정보 (GUI/실행 시스템 모두 호환)
 * - stages, rewards, receiverScope, startConditions, 아이콘/모델데이터/쿨다운 포함
 * - 고성능 캐시 기반
 */
public final class QuestDefinition {

    private final String id;

    private String name;
    private List<String> lore = new ArrayList<>();

    private Material iconMaterial = Material.BOOK;
    private int customModelData = 0;

    private long cooldown = 0L;
    private ReceiverScope receiverScope = ReceiverScope.PLAYER;

    private List<String> startConditions = new ArrayList<>();
    private final LinkedHashMap<String, QuestStage> stages = new LinkedHashMap<>();
    private final LinkedHashMap<String, RewardSet> rewards = new LinkedHashMap<>();

    // 완료 가능 횟수, 시작 설정
    private int maxCompletions = 0; // 0 = 1회 수행 가능
    private String startModeType = "자동"; // 자동 / 수동 / NPC우클릭
    private boolean noCancel = false; // 취소불가
    private boolean noReaccept = false; // 재수령불가

    public QuestDefinition(String id) {
        this.id = Objects.requireNonNull(id, "id");
        ensureDefaultReward();
    }

    public String getId() { return id; }

    public String getName() { return name != null ? name : id; }

    public void setName(String name) { this.name = name; }

    public String getDisplayName() { return getName(); }

    public List<String> getLore() { return lore; }

    public void setLore(List<String> lore) {
        this.lore = lore != null ? new ArrayList<>(lore) : new ArrayList<>();
    }

    public Material getIcon() { return iconMaterial; }

    public void setIcon(Material icon) {
        this.iconMaterial = icon != null ? icon : Material.BOOK;
    }

    public int getModelData() { return customModelData; }

    public void setModelData(int data) { this.customModelData = data; }

    public long getCooldown() { return cooldown; }

    public void setCooldown(long cooldown) { this.cooldown = Math.max(0, cooldown); }

    public ReceiverScope getReceiverScope() { return receiverScope; }

    public void setReceiverScope(ReceiverScope scope) {
        this.receiverScope = scope != null ? scope : ReceiverScope.PLAYER;
    }

    public List<String> getStartConditions() { return startConditions; }

    public void setStartConditions(List<String> conds) {
        this.startConditions = conds != null ? new ArrayList<>(conds) : new ArrayList<>();
    }

    // ====== 완료 가능 횟수 ======
    public int getMaxCompletions() {
        return maxCompletions == 0 ? 1 : maxCompletions;
    }

    public void setMaxCompletions(int maxCompletions) {
        this.maxCompletions = Math.max(-1, maxCompletions);
    }

    // ====== 시작 설정 ======
    public String getStartMode() {
        StringBuilder sb = new StringBuilder(startModeType);
        if (noCancel) sb.append(" 취소불가");
        if (noReaccept) sb.append(" 재수령불가");
        return sb.toString().trim();
    }

    public void setStartMode(String s) {
        if (s == null || s.isBlank()) {
            startModeType = "자동";
            noCancel = false;
            noReaccept = false;
            return;
        }
        String t = s.trim();
        if (t.contains("수동")) startModeType = "수동";
        else if (t.contains("NPC우클릭")) startModeType = "NPC우클릭";
        else startModeType = "자동";
        noCancel = t.contains("취소불가");
        noReaccept = t.contains("재수령불가");
    }

    public String getStartModeType() { return startModeType; }

    public void setStartModeType(String t) { startModeType = t; }

    public boolean isNoCancel() { return noCancel; }

    public void setNoCancel(boolean v) { noCancel = v; }

    public boolean isNoReaccept() { return noReaccept; }

    public void setNoReaccept(boolean v) { noReaccept = v; }

    public void nextStartModeType() {
        switch (startModeType) {
            case "자동" -> startModeType = "수동";
            case "수동" -> startModeType = "NPC우클릭";
            default -> startModeType = "자동";
        }
    }

    // ====== 스테이지 관련 ======
    public Map<String, QuestStage> getStages() { return Collections.unmodifiableMap(stages); }

    public Set<String> stageIds() { return stages.keySet(); }

    public QuestStage getStage(String stageId) { return stages.get(stageId); }

    public void putStage(String stageId, QuestStage stage) { stages.put(stageId, stage); }

    public void removeStage(String stageId) { stages.remove(stageId); }

    public boolean hasStage(String stageId) { return stages.containsKey(stageId); }

    public int getStageCount() { return stages.size(); }

    public QuestStage getStageByIndex(int index) {
        if (index < 0 || index >= stages.size()) return null;
        return new ArrayList<>(stages.values()).get(index);
    }

    // ====== 보상 관련 ======
    public Map<String, RewardSet> getAllRewardSets() { return Collections.unmodifiableMap(rewards); }

    public RewardSet getRewardSet(String id) { return rewards.get(id); }

    public void putRewardSet(String id, RewardSet set) {
        if (set == null) return;
        rewards.put(id, set);
        ensureDefaultReward();
    }

    public void removeRewardSet(String id) {
        rewards.remove(id);
        ensureDefaultReward();
    }

    public List<RewardSet> getConditionalRewards() {
        return rewards.entrySet().stream()
                .filter(e -> !e.getKey().equalsIgnoreCase("default"))
                .map(Map.Entry::getValue)
                .sorted(Comparator.comparing(RewardSet::getId))
                .collect(Collectors.toList());
    }

    private void ensureDefaultReward() {
        if (!rewards.containsKey("default")) rewards.put("default", new RewardSet("default"));
    }

    // ====== YAML 저장 ======
    public YamlConfiguration toYaml() {
        YamlConfiguration yml = new YamlConfiguration();
        yml.set("id", id);
        yml.set("name", name);
        yml.set("lore", lore);
        yml.set("icon.material", iconMaterial.name());
        yml.set("icon.cmd", customModelData);
        yml.set("cooldown", cooldown);
        yml.set("receiverScope", receiverScope.name());
        yml.set("startConditions", startConditions);
        yml.set("maxCompletions", maxCompletions);
        yml.set("startModeType", startModeType);
        yml.set("noCancel", noCancel);
        yml.set("noReaccept", noReaccept);

        ConfigurationSection stagesSec = yml.createSection("stages");
        for (Map.Entry<String, QuestStage> e : stages.entrySet()) {
            ConfigurationSection s = stagesSec.createSection(e.getKey());
            stageSave(e.getValue(), s);
        }

        ConfigurationSection rewardsSec = yml.createSection("rewards");
        for (Map.Entry<String, RewardSet> e : rewards.entrySet()) {
            ConfigurationSection rs = rewardsSec.createSection(e.getKey());
            RewardSet set = e.getValue();
            if (set.getCondition() != null && !set.getCondition().isBlank()) rs.set("condition", set.getCondition());
            List<String> lines = new ArrayList<>();
            for (RewardEntry re : set.getEntries()) {
                String line;
                if (re.getType() == RewardType.COMMAND) line = "cmd|" + re.getValue();
                else if (re.getType() == RewardType.MONEY) line = "money|" + re.getAmount();
                else if (re.getType() == RewardType.EXP) line = "exp|" + re.getAmount();
                else if (re.getType() == RewardType.ITEM) line = "item|" + re.getValue() + "|" + re.getAmount();
                else line = "custom|" + re.getValue() + "|" + re.getAmount();
                lines.add(line);
            }
            rs.set("list", lines);
        }
        return yml;
    }

    // ====== YAML 로드 ======
    public static QuestDefinition fromYaml(YamlConfiguration yml) {
        String id = Objects.requireNonNull(yml.getString("id"), "id");
        QuestDefinition def = new QuestDefinition(id);
        def.name = yml.getString("name");
        def.lore = yml.getStringList("lore");

        String mat = yml.getString("icon.material", Material.BOOK.name());
        try { def.iconMaterial = Material.valueOf(mat); }
        catch (Exception ignore) { def.iconMaterial = Material.BOOK; }

        def.customModelData = yml.getInt("icon.cmd", 0);
        def.cooldown = Math.max(0L, yml.getLong("cooldown", 0L));

        try {
            def.receiverScope = ReceiverScope.valueOf(yml.getString("receiverScope", "PLAYER").toUpperCase(Locale.ROOT));
        } catch (Exception ignored) {
            def.receiverScope = ReceiverScope.PLAYER;
        }

        def.startConditions = yml.getStringList("startConditions");
        def.maxCompletions = yml.getInt("maxCompletions", 0);
        def.startModeType = yml.getString("startModeType", "자동");
        def.noCancel = yml.getBoolean("noCancel", false);
        def.noReaccept = yml.getBoolean("noReaccept", false);

        ConfigurationSection stagesSec = yml.getConfigurationSection("stages");
        if (stagesSec != null) {
            for (String sid : stagesSec.getKeys(false)) {
                ConfigurationSection s = stagesSec.getConfigurationSection(sid);
                if (s == null) continue;
                QuestStage stage = stageLoad(sid, s);
                def.stages.put(sid, stage);
            }
        }

        ConfigurationSection rewardsSec = yml.getConfigurationSection("rewards");
        if (rewardsSec != null) {
            for (String rid : rewardsSec.getKeys(false)) {
                ConfigurationSection rs = rewardsSec.getConfigurationSection(rid);
                if (rs == null) continue;
                RewardSet set = new RewardSet(rid);
                String cond = rs.getString("condition", null);
                if (cond != null && !cond.isBlank()) set.setCondition(cond);
                List<String> lines = rs.getStringList("list");
                for (String line : lines) {
                    RewardEntry parsed = parseRewardLine(line);
                    if (parsed != null) set.addEntry(parsed);
                }
                def.rewards.put(rid, set);
            }
        }
        def.ensureDefaultReward();
        return def;
    }

    public void saveToFile(File file) throws IOException { toYaml().save(file); }

    public static QuestDefinition loadFromFile(File file) throws IOException {
        return fromYaml(YamlConfiguration.loadConfiguration(file));
    }

    // ====== 내부 유틸 ======
    private static RewardEntry parseRewardLine(String line) {
        if (line == null) return null;
        String raw = line.trim();
        if (raw.isEmpty()) return null;

        String[] parts = raw.split("\\|");
        String head = parts[0].toLowerCase(Locale.ROOT);

        if (head.equals("cmd") || head.equals("command")) {
            String cmd = parts.length >= 2 ? parts[1] : "";
            return new RewardEntry(RewardType.COMMAND, cmd, 1);
        }
        if (head.equals("money")) {
            int amt = safeInt(parts, 1, 0);
            return new RewardEntry(RewardType.MONEY, "money", amt);
        }
        if (head.equals("exp") || head.equals("xp")) {
            int amt = safeInt(parts, 1, 0);
            return new RewardEntry(RewardType.EXP, "exp", amt);
        }
        if (head.equals("item")) {
            String mat = parts.length >= 2 ? parts[1] : Material.STONE.name();
            int amt = safeInt(parts, 2, 1);
            return new RewardEntry(RewardType.ITEM, mat, amt);
        }
        return new RewardEntry(RewardType.CUSTOM, raw, 1);
    }

    private static int safeInt(String[] parts, int idx, int def) {
        if (idx >= parts.length) return def;
        try { return Integer.parseInt(parts[idx]); } catch (Exception e) { return def; }
    }

    private static void stageSave(QuestStage stage, ConfigurationSection sec) {
        sec.set("name", stage.getName());
        sec.set("lore", stage.getLore());
        sec.set("event", stage.getEvent());
        if (stage.getIconMaterial() != null) sec.set("icon.material", stage.getIconMaterial().name());
        sec.set("icon.cmd", stage.getCustomModelData());

        ConfigurationSection cond = sec.createSection("conditions");
        cond.set("start", new ArrayList<>(stage.getStartConditions()));
        cond.set("success", new ArrayList<>(stage.getSuccessConditions()));
        cond.set("fail", new ArrayList<>(stage.getFailConditions()));

        ConfigurationSection rew = sec.createSection("rewards");
        Map<String, RewardSet> stageRewards = stage.getAllRewardSets();
        for (Map.Entry<String, RewardSet> e : stageRewards.entrySet()) {
            ConfigurationSection rs = rew.createSection(e.getKey());
            RewardSet set = e.getValue();
            if (set.getCondition() != null && !set.getCondition().isBlank()) rs.set("condition", set.getCondition());
            List<String> lines = new ArrayList<>();
            for (RewardEntry re : set.getEntries()) {
                String line;
                if (re.getType() == RewardType.COMMAND) line = "cmd|" + re.getValue();
                else if (re.getType() == RewardType.MONEY) line = "money|" + re.getAmount();
                else if (re.getType() == RewardType.EXP) line = "exp|" + re.getAmount();
                else if (re.getType() == RewardType.ITEM) line = "item|" + re.getValue() + "|" + re.getAmount();
                else line = "custom|" + re.getValue() + "|" + re.getAmount();
                lines.add(line);
            }
            rs.set("list", lines);
        }
    }

    private static QuestStage stageLoad(String stageId, ConfigurationSection sec) {
        QuestStage s = new QuestStage(stageId);
        s.setName(sec.getString("name"));
        s.setLore(sec.getStringList("lore"));
        s.setEvent(sec.getString("event", "CUSTOM"));
        String mat = sec.getString("icon.material", Material.BOOK.name());
        try { s.setIconMaterial(Material.valueOf(mat)); } catch (Exception ignore) { s.setIconMaterial(Material.BOOK); }
        s.setCustomModelData(sec.getInt("icon.cmd", 0));

        ConfigurationSection cond = sec.getConfigurationSection("conditions");
        if (cond != null) {
            s.setStartConditions(cond.getStringList("start"));
            s.setSuccessConditions(cond.getStringList("success"));
            s.setFailConditions(cond.getStringList("fail"));
        }

        ConfigurationSection rew = sec.getConfigurationSection("rewards");
        if (rew != null) {
            for (String rid : rew.getKeys(false)) {
                ConfigurationSection rs = rew.getConfigurationSection(rid);
                if (rs == null) continue;
                RewardSet set = new RewardSet(rid);
                String c = rs.getString("condition", null);
                if (c != null && !c.isBlank()) set.setCondition(c);
                List<String> lines = rs.getStringList("list");
                for (String line : lines) {
                    RewardEntry re = parseRewardLine(line);
                    if (re != null) set.addEntry(re);
                }
                s.putRewardSet(rid, set);
            }
        }
        s.ensureDefaultReward();
        return s;
    }

    public int getCustomModelData() {
        return getModelData();
    }

    @Override
    public String toString() {
        return "QuestDefinition{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", modeType='" + startModeType + '\'' +
                ", noCancel=" + noCancel +
                ", noReaccept=" + noReaccept +
                ", maxCompletions=" + maxCompletions +
                ", cooldown=" + cooldown +
                ", scope=" + receiverScope +
                ", stages=" + stages.size() +
                ", rewards=" + rewards.size() +
                '}';
    }
}
