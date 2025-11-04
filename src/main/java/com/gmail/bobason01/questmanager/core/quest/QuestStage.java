package com.gmail.bobason01.questmanager.core.quest;

import com.gmail.bobason01.questmanager.core.reward.RewardEntry;
import com.gmail.bobason01.questmanager.core.reward.RewardSet;
import com.gmail.bobason01.questmanager.core.reward.RewardType;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

import java.util.*;

/**
 * QuestStage
 * - 퀘스트의 개별 단계 정의 클래스
 * - 조건, 이벤트, 보상, 아이콘 등 모든 스테이지 메타데이터 관리
 * - 200명 서버 기준으로도 TPS 부담 없이 동작하도록 설계됨 (모든 필드 순수 메모리 캐시)
 */
public final class QuestStage {

    private final String id; // 고유 스테이지 ID (stage0, stage1 등)

    private String name;
    private List<String> lore = new ArrayList<>();

    private String event = "CUSTOM";

    private Material iconMaterial = Material.BOOK;
    private int customModelData = 0;

    private List<String> startConditions = new ArrayList<>();
    private List<String> successConditions = new ArrayList<>();
    private List<String> failConditions = new ArrayList<>();

    // LinkedHashMap: 순서 유지 + 빠른 조회, 보상 세트 관리
    private final LinkedHashMap<String, RewardSet> rewards = new LinkedHashMap<>();

    public QuestStage(String id) {
        this.id = Objects.requireNonNull(id, "id");
        ensureDefaultReward();
    }

    public String getId() { return id; }

    public String getName() { return name != null ? name : id; }
    public void setName(String name) { this.name = name; }

    public List<String> getLore() { return Collections.unmodifiableList(lore); }
    public void setLore(List<String> lore) { this.lore = lore != null ? new ArrayList<>(lore) : new ArrayList<>(); }

    public String getEvent() { return event; }
    public void setEvent(String event) { this.event = event != null ? event : "CUSTOM"; }

    public Material getIconMaterial() { return iconMaterial; }
    public void setIconMaterial(Material iconMaterial) { this.iconMaterial = iconMaterial != null ? iconMaterial : Material.BOOK; }

    public int getCustomModelData() { return customModelData; }
    public void setCustomModelData(int customModelData) { this.customModelData = customModelData; }

    public List<String> getStartConditions() { return Collections.unmodifiableList(startConditions); }
    public void setStartConditions(List<String> list) { this.startConditions = list != null ? new ArrayList<>(list) : new ArrayList<>(); }

    public List<String> getSuccessConditions() { return Collections.unmodifiableList(successConditions); }
    public void setSuccessConditions(List<String> list) { this.successConditions = list != null ? new ArrayList<>(list) : new ArrayList<>(); }

    public List<String> getFailConditions() { return Collections.unmodifiableList(failConditions); }
    public void setFailConditions(List<String> list) { this.failConditions = list != null ? new ArrayList<>(list) : new ArrayList<>(); }

    /** GUI 등에서 사용하는 기본 보상 접근자 (이름 호환성용) */
    public Map<String, RewardSet> getRewards() {
        return Collections.unmodifiableMap(rewards);
    }

    /** 보상 세트 전부 반환 */
    public Map<String, RewardSet> getAllRewardSets() {
        return Collections.unmodifiableMap(rewards);
    }

    public Map<String, RewardSet> getAllRewards() {
        return getAllRewardSets();
    }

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

    /** 항상 "default" 보상 세트 존재하도록 보장 */
    void ensureDefaultReward() {
        if (!rewards.containsKey("default")) {
            rewards.put("default", new RewardSet("default"));
        }
    }

    /** YAML ConfigurationSection 으로부터 QuestStage 생성 */
    public static QuestStage fromSection(String stageId, ConfigurationSection sec) {
        if (sec == null) return null;

        QuestStage s = new QuestStage(stageId);
        s.setName(sec.getString("name"));
        s.setLore(sec.getStringList("lore"));
        s.setEvent(sec.getString("event", "CUSTOM"));

        String mat = sec.getString("icon.material", Material.BOOK.name());
        try { s.setIconMaterial(Material.valueOf(mat.toUpperCase(Locale.ROOT))); }
        catch (Exception ignore) { s.setIconMaterial(Material.BOOK); }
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

    /** 문자열 기반 보상 라인 파서 */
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

    @Override
    public String toString() {
        return "QuestStage{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", event='" + event + '\'' +
                ", rewards=" + rewards.size() +
                '}';
    }
}
