package com.gmail.bobason01.questmanager.core.progress;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * ProgressRepository
 * Per-player quest progress cache with async file persistence
 * - File per player: plugins/QuestManager/playerdata/<uuid>.dat
 * - Each quest progress stored as one line for O(1) parsing
 * - Designed for 200+ players online
 */
public final class ProgressRepository {

    private final QuestManagerPlugin plugin;
    private final File folder;

    private final Map<UUID, Map<String, QuestProgress>> cache = new ConcurrentHashMap<>();
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock(true);

    private final ExecutorService ioPool;

    public ProgressRepository(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "playerdata");
        if (!folder.exists()) folder.mkdirs();
        this.ioPool = new ThreadPoolExecutor(
                Math.max(2, Runtime.getRuntime().availableProcessors() / 2),
                Math.max(4, Runtime.getRuntime().availableProcessors()),
                60L, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(2048),
                r -> {
                    Thread t = new Thread(r, "ProgressRepo-IO");
                    t.setDaemon(true);
                    return t;
                },
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
    }

    // ============================================================
    // == Public API ==============================================
    // ============================================================

    /** Returns existing progress or creates a new NONE-state progress */
    public QuestProgress getOrCreate(UUID playerId, String questId) {
        String key = questId.toLowerCase(Locale.ROOT);
        Map<String, QuestProgress> map = cache.computeIfAbsent(playerId, k -> new ConcurrentHashMap<>());
        return map.computeIfAbsent(key, k -> new QuestProgress(playerId, questId));
    }

    /** Returns existing progress or null if not loaded */
    public QuestProgress get(UUID playerId, String questId) {
        Map<String, QuestProgress> map = cache.get(playerId);
        if (map == null) {
            load(playerId);
            map = cache.get(playerId);
        }
        if (map == null) return null;
        return map.get(questId.toLowerCase(Locale.ROOT));
    }

    /** Returns immutable snapshot of all progresses for a player */
    public List<QuestProgress> list(UUID playerId) {
        Map<String, QuestProgress> map = cache.get(playerId);
        if (map == null) return Collections.emptyList();
        return new ArrayList<>(map.values());
    }

    /** Updates a progress in memory and schedules async save */
    public void putAndSave(QuestProgress prog) {
        Map<String, QuestProgress> map = cache.computeIfAbsent(prog.getPlayerId(), k -> new ConcurrentHashMap<>());
        map.put(prog.getQuestId().toLowerCase(Locale.ROOT), prog);
        saveAsync(prog.getPlayerId());
    }

    /** Remove a quest progress and schedule save */
    public void remove(UUID playerId, String questId) {
        Map<String, QuestProgress> map = cache.get(playerId);
        if (map != null) {
            map.remove(questId.toLowerCase(Locale.ROOT));
            saveAsync(playerId);
        }
    }

    /** Load a player's progress into memory (on-demand) */
    public void load(UUID playerId) {
        File f = fileOf(playerId);
        if (!f.exists()) {
            cache.put(playerId, new ConcurrentHashMap<>());
            return;
        }
        Map<String, QuestProgress> map = new ConcurrentHashMap<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                QuestProgress qp = QuestProgress.deserializeLine(playerId, line);
                if (qp != null) map.put(qp.getQuestId().toLowerCase(Locale.ROOT), qp);
            }
        } catch (IOException e) {
            plugin.getLogger().warning("[ProgressRepository] Failed to load " + playerId + ": " + e.getMessage());
        }
        cache.put(playerId, map);
    }

    /** Save all players online */
    public void saveAllOnline() {
        for (PlayerLike p : onlinePlayers()) {
            saveAsync(p.uuid());
        }
    }

    /** Save a single player asynchronously */
    public void saveAsync(UUID playerId) {
        Map<String, QuestProgress> snapshot = snapshot(playerId);
        ioPool.execute(() -> writeFile(playerId, snapshot));
    }

    /** Save a single player synchronously */
    public void save(UUID playerId) {
        Map<String, QuestProgress> snapshot = snapshot(playerId);
        writeFile(playerId, snapshot);
    }

    public void shutdown() {
        ioPool.shutdown();
        try {
            if (!ioPool.awaitTermination(3, TimeUnit.SECONDS)) ioPool.shutdownNow();
        } catch (InterruptedException e) {
            ioPool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    // ============================================================
    // == Internal methods ========================================
    // ============================================================

    private Map<String, QuestProgress> snapshot(UUID playerId) {
        Map<String, QuestProgress> map = cache.get(playerId);
        return map == null ? Collections.emptyMap() : new LinkedHashMap<>(map);
    }

    private void writeFile(UUID playerId, Map<String, QuestProgress> map) {
        File f = fileOf(playerId);
        f.getParentFile().mkdirs();
        try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(f, false), StandardCharsets.UTF_8))) {
            for (QuestProgress qp : map.values()) {
                bw.write(qp.serializeLine());
                bw.newLine();
            }
        } catch (IOException e) {
            plugin.getLogger().warning("[ProgressRepository] Failed to save " + playerId + ": " + e.getMessage());
        }
    }

    private File fileOf(UUID playerId) {
        return new File(folder, playerId.toString() + ".dat");
    }

    private List<PlayerLike> onlinePlayers() {
        List<PlayerLike> list = new ArrayList<>();
        for (OfflinePlayer op : Bukkit.getOfflinePlayers()) {
            if (op.isOnline() && op.getPlayer() != null) {
                list.add(new PlayerLike(op.getUniqueId()));
            }
        }
        return list;
    }

    private record PlayerLike(UUID uuid) {}
}
