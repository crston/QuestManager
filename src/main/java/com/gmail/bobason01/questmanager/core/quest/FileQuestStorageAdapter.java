package com.gmail.bobason01.questmanager.core.quest;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * FileQuestStorageAdapter
 * - 현재 QuestDefinition 구조에 맞춘 버전
 * - 각 퀘스트를 <id>.yml 파일로 저장/로드
 * - 내부 YAML 구조는 QuestDefinition.toYaml() / fromYaml() 사용
 */
public final class FileQuestStorageAdapter implements QuestStorageAdapter {

    private final File folder;

    public FileQuestStorageAdapter(File folder) {
        this.folder = folder;
        if (!folder.exists()) folder.mkdirs();
    }

    /**
     * 모든 퀘스트 로드
     */
    @Override
    public List<QuestDefinition> loadAll() {
        List<QuestDefinition> list = new ArrayList<>();
        File[] files = folder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return list;

        for (File f : files) {
            try {
                QuestDefinition def = QuestDefinition.loadFromFile(f);
                if (def != null) list.add(def);
            } catch (Throwable t) {
                System.err.println("[QuestManager] Failed to load quest from " + f.getName() + ": " + t.getMessage());
            }
        }
        return list;
    }

    /**
     * 특정 퀘스트 로드
     */
    @Override
    public QuestDefinition load(String id) {
        File f = new File(folder, id + ".yml");
        if (!f.exists()) return null;
        try {
            return QuestDefinition.loadFromFile(f);
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 퀘스트 저장
     */
    @Override
    public boolean save(QuestDefinition def) {
        File f = new File(folder, def.getId() + ".yml");
        try {
            def.saveToFile(f);
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 퀘스트 삭제
     */
    @Override
    public boolean delete(String id) {
        File f = new File(folder, id + ".yml");
        return f.exists() && f.delete();
    }

    /**
     * 단일 파일에서 QuestDefinition 로드
     */
    private QuestDefinition loadFromFile(File f) {
        try {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(f);
            return QuestDefinition.fromYaml(yaml);
        } catch (Throwable t) {
            t.printStackTrace();
            return null;
        }
    }
}
