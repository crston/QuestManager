package com.gmail.bobason01.questmanager.core.quest;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Material;

import java.io.File;
import java.sql.*;
import java.util.*;

/**
 * SQLiteStorageAdapter
 * SQLite 기반 퀘스트 저장소
 * - 대규모 서버에서도 빠른 쿼리 처리 및 동시성 보장
 * - 비동기 저장을 지원하도록 synchronized 보호
 */
public final class SQLiteStorageAdapter implements QuestStorageAdapter {

    private final QuestManagerPlugin plugin;
    private final Connection conn;

    public SQLiteStorageAdapter(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        try {
            File db = new File(plugin.getDataFolder(), "quests.db");
            conn = DriverManager.getConnection("jdbc:sqlite:" + db.getAbsolutePath());
            init();
        } catch (Exception e) {
            throw new RuntimeException("Failed to init SQLite storage", e);
        }
    }

    private void init() throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS quests (
                    id TEXT PRIMARY KEY,
                    name TEXT,
                    lore TEXT,
                    icon TEXT,
                    model INTEGER,
                    cooldown INTEGER,
                    data TEXT
                )
            """);
        }
    }

    @Override
    public synchronized void save(QuestDefinition def) {
        if (def == null || def.getId() == null) return;
        try (PreparedStatement ps = conn.prepareStatement("""
            INSERT OR REPLACE INTO quests (id,name,lore,icon,model,cooldown,data)
            VALUES (?,?,?,?,?,?,?)
        """)) {
            ps.setString(1, def.getId());
            ps.setString(2, def.getName());
            ps.setString(3, String.join(";", def.getLore()));
            ps.setString(4, def.getIcon() == null ? "BOOK" : def.getIcon().name());
            ps.setInt(5, def.getModelData());
            ps.setInt(6, def.getCooldown());
            ps.setString(7, serializeStages(def.getStages()));
            ps.executeUpdate();
        } catch (SQLException e) {
            Bukkit.getLogger().severe("[QuestManager] Failed to save quest " + def.getId());
            e.printStackTrace();
        }
    }

    @Override
    public synchronized QuestDefinition load(String id) {
        if (id == null || id.isEmpty()) return null;
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM quests WHERE id=?")) {
            ps.setString(1, id.toLowerCase(Locale.ROOT));
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;

                QuestDefinition def = new QuestDefinition();
                def.setId(rs.getString("id"));
                def.setName(rs.getString("name"));
                String loreStr = rs.getString("lore");
                if (loreStr != null && !loreStr.isEmpty())
                    def.setLore(Arrays.asList(loreStr.split(";")));
                else
                    def.setLore(Collections.emptyList());

                String iconStr = rs.getString("icon");
                try {
                    def.setIcon(Material.valueOf(iconStr.toUpperCase(Locale.ROOT)));
                } catch (Exception ignored) {
                    def.setIcon(Material.BOOK);
                }

                def.setModelData(rs.getInt("model"));
                def.setCooldown(rs.getInt("cooldown"));
                def.setStages(deserializeStages(rs.getString("data")));
                return def;
            }
        } catch (SQLException e) {
            Bukkit.getLogger().severe("[QuestManager] Failed to load quest: " + id);
            e.printStackTrace();
            return null;
        }
    }

    @Override
    public synchronized Collection<QuestDefinition> loadAll() {
        List<QuestDefinition> list = new ArrayList<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM quests")) {
            while (rs.next()) {
                QuestDefinition def = new QuestDefinition();
                def.setId(rs.getString("id"));
                def.setName(rs.getString("name"));

                String loreStr = rs.getString("lore");
                if (loreStr != null && !loreStr.isEmpty())
                    def.setLore(Arrays.asList(loreStr.split(";")));
                else
                    def.setLore(Collections.emptyList());

                String iconStr = rs.getString("icon");
                try {
                    def.setIcon(Material.valueOf(iconStr.toUpperCase(Locale.ROOT)));
                } catch (Exception ignored) {
                    def.setIcon(Material.BOOK);
                }

                def.setModelData(rs.getInt("model"));
                def.setCooldown(rs.getInt("cooldown"));
                def.setStages(deserializeStages(rs.getString("data")));
                list.add(def);
            }
        } catch (SQLException e) {
            Bukkit.getLogger().severe("[QuestManager] Failed to load quests from SQLite");
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public synchronized void delete(String id) {
        if (id == null) return;
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM quests WHERE id=?")) {
            ps.setString(1, id.toLowerCase(Locale.ROOT));
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private String serializeStages(List<QuestStage> stages) {
        if (stages == null || stages.isEmpty()) return "";
        StringBuilder sb = new StringBuilder(stages.size() * 64);
        for (QuestStage s : stages) {
            sb.append(s.getIndex()).append('|')
                    .append(escape(s.getName())).append('|')
                    .append(escape(s.getEvent())).append('|')
                    .append(String.join(";", s.getStartConditions())).append('|')
                    .append(String.join(";", s.getSuccessConditions())).append('|')
                    .append(String.join(";", s.getFailConditions())).append('|')
                    .append(String.join(";", s.getRewards())).append('|')
                    .append(String.join(";", s.getActions())).append('\n');
        }
        return sb.toString();
    }

    private List<QuestStage> deserializeStages(String data) {
        List<QuestStage> list = new ArrayList<>();
        if (data == null || data.isEmpty()) return list;
        for (String line : data.split("\n")) {
            if (line.isBlank()) continue;
            String[] parts = line.split("\\|", -1);
            if (parts.length < 8) continue;

            QuestStage s = new QuestStage();
            try {
                s.setIndex(Integer.parseInt(parts[0]));
            } catch (NumberFormatException ignored) {
                s.setIndex(list.size());
            }

            s.setName(unescape(parts[1]));
            s.setEvent(unescape(parts[2]));
            s.setStartConditions(splitSafe(parts[3]));
            s.setSuccessConditions(splitSafe(parts[4]));
            s.setFailConditions(splitSafe(parts[5]));
            s.setRewards(splitSafe(parts[6]));
            s.setActions(splitSafe(parts[7]));
            list.add(s);
        }
        return list;
    }

    private static List<String> splitSafe(String str) {
        if (str == null || str.isEmpty()) return new ArrayList<>();
        return new ArrayList<>(Arrays.asList(str.split(";")));
    }

    private static String escape(String str) {
        return str == null ? "" : str.replace("|", "\\|").replace("\n", "");
    }

    private static String unescape(String str) {
        return str == null ? "" : str.replace("\\|", "|");
    }

    @Override
    public void close() {
        try {
            if (conn != null && !conn.isClosed()) conn.close();
        } catch (Exception ignored) {}
    }
}
