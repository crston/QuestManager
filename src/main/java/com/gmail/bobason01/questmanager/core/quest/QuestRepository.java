package com.gmail.bobason01.questmanager.core.quest;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * QuestRepository
 * - 모든 퀘스트 데이터의 메모리 캐시 및 스토리지 연동
 * - 200인 서버에서도 TPS 하락 없는 비동기 설계
 * - 퀘스트 로드, 저장, 삭제, 조회 담당
 */
public final class QuestRepository {

    private final QuestManagerPlugin plugin;
    private final QuestStorageAdapter storage;

    // 메모리 캐시
    private final Map<String, QuestDefinition> quests = new ConcurrentHashMap<>();
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock(true);

    private final File folder;

    public QuestRepository(QuestManagerPlugin plugin, QuestStorageAdapter storage) {
        this.plugin = plugin;
        this.storage = storage;
        this.folder = new File(plugin.getDataFolder(), "quests");
        if (!folder.exists()) folder.mkdirs();
        loadAll();
    }

    /**
     * 모든 퀘스트 파일 로드
     */
    public void loadAll() {
        lock.writeLock().lock();
        try {
            quests.clear();
            Collection<QuestDefinition> defs = storage.loadAll();
            for (QuestDefinition def : defs) {
                if (def != null && def.getId() != null)
                    quests.put(def.getId().toLowerCase(Locale.ROOT), def);
            }
            plugin.getLogger().info("[QuestManager] Loaded " + quests.size() + " quests.");
        } catch (Throwable t) {
            t.printStackTrace();
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * 특정 퀘스트 조회
     */
    public QuestDefinition get(String id) {
        if (id == null) return null;
        lock.readLock().lock();
        try {
            return quests.get(id.toLowerCase(Locale.ROOT));
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * 퀘스트 이름 기반 조회 (GUI용)
     */
    public QuestDefinition findByName(String name) {
        if (name == null) return null;
        lock.readLock().lock();
        try {
            for (QuestDefinition def : quests.values()) {
                if (def.getName() != null && def.getName().equalsIgnoreCase(name))
                    return def;
            }
            return null;
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * 퀘스트 저장 (비동기)
     */
    public void save(QuestDefinition def) {
        if (def == null || def.getId() == null) return;
        quests.put(def.getId().toLowerCase(Locale.ROOT), def);
        plugin.pool().execute(() -> {
            storage.save(def);
        });
    }

    /**
     * 퀘스트 삭제
     */
    public boolean delete(String id) {
        if (id == null) return false;
        lock.writeLock().lock();
        try {
            QuestDefinition removed = quests.remove(id.toLowerCase(Locale.ROOT));
            if (removed != null) {
                storage.delete(id);
                return true;
            }
            return false;
        } catch (Throwable t) {
            t.printStackTrace();
            return false;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * 모든 퀘스트 저장 (서버 종료 시 동기)
     */
    public void saveAllSync() {
        lock.readLock().lock();
        try {
            for (QuestDefinition def : quests.values()) {
                storage.save(def);
            }
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * 퀘스트 수
     */
    public int size() {
        return quests.size();
    }

    /**
     * 퀘스트 전체 목록 반환 (복사본)
     */
    public Collection<QuestDefinition> all() {
        lock.readLock().lock();
        try {
            return new ArrayList<>(quests.values());
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * 비동기 리로드 (TPS 안전)
     */
    public void reload() {
        plugin.pool().execute(this::loadAll);
    }

    /**
     * 퀘스트 존재 여부
     */
    public boolean exists(String id) {
        if (id == null) return false;
        return quests.containsKey(id.toLowerCase(Locale.ROOT));
    }
}
