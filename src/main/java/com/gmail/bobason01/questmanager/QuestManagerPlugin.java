package com.gmail.bobason01.questmanager;

import com.gmail.bobason01.questmanager.commands.QuestManagerCommand;
import com.gmail.bobason01.questmanager.core.papi.QuestPAPIExpansion;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import com.gmail.bobason01.questmanager.core.quest.QuestManager;
import com.gmail.bobason01.questmanager.core.quest.QuestProgress;
import com.gmail.bobason01.questmanager.managers.MessageManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Locale;
import java.util.Queue;
import java.util.concurrent.*;
import java.util.logging.Logger;

public final class QuestManagerPlugin extends JavaPlugin {

    private static QuestManagerPlugin instance;
    private final Queue<Runnable> mainQueue = new ConcurrentLinkedQueue<>();
    private ExecutorService ioPool;
    private QuestManager core;
    private MessageManager messageManager;
    private Logger log;
    private double tps = 20.0;
    private long lastTick;
    private long tickCount;

    private String npcProvider = "none";
    private String performanceMode = "NORMAL";
    private long eventSampleCount = 0L;

    public static QuestManagerPlugin getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        this.log = getLogger();

        saveDefaultConfig();
        setupExecutors();

        this.messageManager = new MessageManager(this);
        this.core = new QuestManager(this);


        registerCommands();
        registerPlaceholderAPI();
        startTPSMonitor();

        log.info("[QuestManager] Enabled successfully.");
    }

    @Override
    public void onDisable() {
        if (core != null) core.saveAllProgressSync();
        if (ioPool != null && !ioPool.isShutdown()) {
            ioPool.shutdown();
            try {
                if (!ioPool.awaitTermination(3, TimeUnit.SECONDS))
                    ioPool.shutdownNow();
            } catch (InterruptedException e) {
                ioPool.shutdownNow();
            }
        }
        log.info("[QuestManager] Disabled.");
    }

    // ============================================================
    // Internal setup
    // ============================================================

    private void setupExecutors() {
        this.ioPool = Executors.newFixedThreadPool(
                Math.max(2, Runtime.getRuntime().availableProcessors() / 2)
        );
    }

    private void registerCommands() {
        QuestManagerCommand cmd = new QuestManagerCommand(this);
        getCommand("questmanager").setExecutor(cmd);
        getCommand("questmanager").setTabCompleter(cmd);
    }

    private void registerPlaceholderAPI() {
        try {
            if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
                new QuestPAPIExpansion(this).register();
                log.info("[QuestManager] PlaceholderAPI detected — placeholders registered.");
            } else {
                log.warning("[QuestManager] PlaceholderAPI not found — placeholders disabled.");
            }
        } catch (Exception e) {
            log.warning("[QuestManager] Failed to register PlaceholderAPI expansion: " + e.getMessage());
        }
    }

    private void startTPSMonitor() {
        this.lastTick = System.nanoTime();
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            long now = System.nanoTime();
            double diff = (now - lastTick) / 1_000_000_000.0;
            lastTick = now;
            tickCount++;

            if (diff > 0) tps = Math.min(20.0, 1.0 / diff);

            long start = System.nanoTime();
            int processed = 0;
            while (!mainQueue.isEmpty()) {
                Runnable task = mainQueue.poll();
                if (task == null) break;
                try {
                    task.run();
                } catch (Throwable ignored) {}
                processed++;
                if (System.nanoTime() - start > 1_000_000) break;
            }

        }, 1L, 1L);
    }

    // ============================================================
    // Public API for other modules / PAPI
    // ============================================================

    public ExecutorService getIoPool() {
        return ioPool;
    }

    public MessageManager getMessageManager() {
        return messageManager;
    }

    public QuestManager getCore() {
        return core;
    }

    public void enqueue(Runnable task) {
        mainQueue.offer(task);
    }

    public double getTPS() {
        return tps;
    }

    public Logger getPluginLogger() {
        return log;
    }

    public String getNpcProvider() {
        return npcProvider;
    }

    public void setNpcProvider(String provider) {
        this.npcProvider = provider == null ? "none" : provider.toLowerCase(Locale.ROOT);
        log.info("[QuestManager] NPC Provider set to: " + this.npcProvider);
    }

    // ============================================================
    // Wrappers for QuestManager (for PAPI, GUI, etc.)
    // ============================================================

    public int getActiveQuestCount(Player player) {
        long active = core.getAllProgress(player).stream()
                .filter(q -> !q.isCompleted() && !q.isFailed())
                .count();
        return (int) active;
    }

    public int getCompletedQuestCount(Player player) {
        long completed = core.getAllProgress(player).stream()
                .filter(QuestProgress::isCompleted)
                .count();
        return (int) completed;
    }

    public int getPlayerPoints(Player player) {
        // 나중에 실제 포인트 시스템 연동 시 교체
        return core.getAllProgress(player).stream()
                .mapToInt(qp -> qp.isCompleted() ? 10 : 0)
                .sum();
    }

    public String getPlayerStage(Player player, String questId) {
        QuestProgress qp = core.getProgress(player, questId);
        return qp == null ? "none" : qp.getCurrentStageId();
    }

    public String getQuestName(String questId) {
        QuestDefinition q = core.getQuest(questId);
        return q == null ? questId : q.getDisplayName();
    }

    public String getQuestLore(String questId) {
        QuestDefinition q = core.getQuest(questId);
        return q == null ? "" : String.join("\n", q.getLore());
    }

    public String getQuestStatus(Player player, String questId) {
        QuestProgress qp = core.getProgress(player, questId);
        if (qp == null) return "not started";
        if (qp.isCompleted()) return "completed";
        if (qp.isFailed()) return "failed";
        return "in progress";
    }

    public String getTopPlayerByPoints(int rank) {
        if (rank <= 0) return "";
        return Bukkit.getOnlinePlayers().stream()
                .sorted((a, b) -> Integer.compare(getPlayerPoints(b), getPlayerPoints(a)))
                .skip(rank - 1)
                .map(Player::getName)
                .findFirst()
                .orElse("");
    }

    public int getTopPoints(int rank) {
        if (rank <= 0) return 0;
        return Bukkit.getOnlinePlayers().stream()
                .sorted((a, b) -> Integer.compare(getPlayerPoints(b), getPlayerPoints(a)))
                .skip(rank - 1)
                .mapToInt(this::getPlayerPoints)
                .findFirst()
                .orElse(0);
    }

    public String getPerformanceMode() {
        return performanceMode;
    }

    public void setPerformanceMode(String mode) {
        this.performanceMode = mode;
    }

    public long getEventSampleCount() {
        return eventSampleCount;
    }

    public void incrementEventSample() {
        this.eventSampleCount++;
    }

    public void broadcast(String key, Object... args) {
        String msg = messageManager.get(key, args);
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.sendMessage(msg);
        }
    }

    public void reloadAll() {
        reloadConfig();
        messageManager.loadAll();
        core.loadAll();
    }
}
