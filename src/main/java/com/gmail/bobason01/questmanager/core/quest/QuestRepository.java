package com.gmail.bobason01.questmanager.core.quest;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;

import java.io.File;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * QuestRepository
 * - In memory cache and async storage bridge
 * - Designed for 200+ player servers
 * - Read heavy, write light
 */
public final class QuestRepository {

    private final QuestManagerPlugin plugin;
    private final QuestStorageAdapter storage;

    // Memory cache
    private final Map<String, QuestDefinition> quests = new ConcurrentHashMap<>();
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock(true);

    // IO pool for async saves
    private final ExecutorService ioPool;

    // Folder reference for default adapter
    private final File folder;

    public QuestRepository(QuestManagerPlugin plugin, QuestStorageAdapter storage) {
        this.plugin = plugin;
        this.storage = storage;
        this.folder = new File(plugin.getDataFolder(), "quests");
        if (!folder.exists()) folder.mkdirs();
        this.ioPool = new ThreadPoolExecutor(
                Math.max(2, Runtime.getRuntime().availableProcessors() / 2),
                Math.max(4, Runtime.getRuntime().availableProcessors()),
                60L, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(1024),
                r -> {
                    Thread t = new Thread(r, "QuestRepo-IO");
                    t.setDaemon(true);
                    return t;
                },
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
        loadAll();
    }

    /**
     * Load all quests into memory cache
     * Called at startup
     */
    public void loadAll() {
        List<QuestDefinition> list = storage.loadAll();
        lock.writeLock().lock();
        try {
            quests.clear();
            for (QuestDefinition def : list) {
                quests.put(def.getId().toLowerCase(Locale.ROOT), def);
            }
        } finally {
            lock.writeLock().unlock();
        }
        plugin.getLogger().info("[QuestRepository] Loaded quests: " + quests.size());
    }

    /**
     * Get quest by id (case insensitive)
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
     * Return a snapshot list of all quests
     */
    public List<QuestDefinition> all() {
        lock.readLock().lock();
        try {
            return new ArrayList<>(quests.values());
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Create or replace a quest in memory, then schedule async save
     */
    public void putAndSave(QuestDefinition def) {
        if (def == null) return;
        lock.writeLock().lock();
        try {
            quests.put(def.getId().toLowerCase(Locale.ROOT), def);
        } finally {
            lock.writeLock().unlock();
        }
        save(def);
    }

    /**
     * Fire and forget async save
     */
    public void save(QuestDefinition def) {
        if (def == null) return;
        ioPool.execute(() -> {
            boolean ok = storage.save(def);
            if (!ok) plugin.getLogger().warning("[QuestRepository] Failed to save quest: " + def.getId());
        });
    }

    /**
     * Save and return a future
     */
    public CompletableFuture<Boolean> saveAsync(QuestDefinition def) {
        if (def == null) return CompletableFuture.completedFuture(false);
        return CompletableFuture.supplyAsync(() -> storage.save(def), ioPool);
    }

    /**
     * Delete a quest by id, both memory and storage
     */
    public boolean delete(String id) {
        if (id == null) return false;
        String key = id.toLowerCase(Locale.ROOT);
        lock.writeLock().lock();
        try {
            quests.remove(key);
        } finally {
            lock.writeLock().unlock();
        }
        return storage.delete(id);
    }

    /**
     * Reload a single quest from storage into memory
     */
    public boolean reload(String id) {
        if (id == null) return false;
        QuestDefinition loaded = storage.load(id);
        if (loaded == null) return false;
        lock.writeLock().lock();
        try {
            quests.put(loaded.getId().toLowerCase(Locale.ROOT), loaded);
        } finally {
            lock.writeLock().unlock();
        }
        return true;
    }

    /**
     * Check existence
     */
    public boolean exists(String id) {
        if (id == null) return false;
        lock.readLock().lock();
        try {
            return quests.containsKey(id.toLowerCase(Locale.ROOT));
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Shutdown IO pool
     * Call on plugin disable
     */
    public void shutdown() {
        ioPool.shutdown();
        try {
            if (!ioPool.awaitTermination(3, TimeUnit.SECONDS)) {
                ioPool.shutdownNow();
            }
        } catch (InterruptedException e) {
            ioPool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Utility to get or create default file adapter
     */
    public static QuestStorageAdapter defaultAdapter(File dataFolder) {
        File folder = new File(dataFolder, "quests");
        return new FileQuestStorageAdapter(folder);
    }
    /**
     * Return all quest IDs (case-insensitive, sorted)
     * Used for tab-completion and quick listing
     */

    public List<String> ids() {
        lock.readLock().lock();
        try {
            List<String> list = new ArrayList<>(quests.keySet());
            Collections.sort(list);
            return list;
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Find a quest by its display name (case-insensitive)
     * Returns the first matching quest, or null if not found.
     * Used by GUIs and commands that search by name.
     */
    public QuestDefinition findByName(String name) {
        if (name == null || name.isEmpty()) return null;
        lock.readLock().lock();
        try {
            String lower = name.toLowerCase(Locale.ROOT);
            for (QuestDefinition def : quests.values()) {
                String defName = def.getDisplayName().toLowerCase(Locale.ROOT);
                if (defName.equals(lower)) return def;                 // 정확히 일치
                if (defName.contains(lower)) return def;               // 부분 일치 허용
            }
            return null;
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Find all quests whose name contains the given keyword.
     * Useful for search commands or GUIs.
     */
    public List<QuestDefinition> findAllByName(String keyword) {
        if (keyword == null || keyword.isEmpty()) return Collections.emptyList();
        List<QuestDefinition> result = new ArrayList<>();
        lock.readLock().lock();
        try {
            String lower = keyword.toLowerCase(Locale.ROOT);
            for (QuestDefinition def : quests.values()) {
                if (def.getDisplayName().toLowerCase(Locale.ROOT).contains(lower)) {
                    result.add(def);
                }
            }
        } finally {
            lock.readLock().unlock();
        }
        return result;
    }
}
