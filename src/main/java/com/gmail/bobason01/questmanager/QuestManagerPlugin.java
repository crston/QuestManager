package com.gmail.bobason01.questmanager;

import com.gmail.bobason01.questmanager.addon.QuestAddon;
import com.gmail.bobason01.questmanager.commands.QuestManagerCommand;
import com.gmail.bobason01.questmanager.core.papi.QuestPAPIExpansion;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import com.gmail.bobason01.questmanager.core.quest.QuestManager;
import com.gmail.bobason01.questmanager.core.quest.QuestProgress;
import com.gmail.bobason01.questmanager.managers.MessageManager;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Constructor;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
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
    private final Map<String, LoadedAddon> loadedAddons = new ConcurrentHashMap<>();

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
        loadAddons();
        log.info("[QuestManager] Enabled successfully.");
    }

    @Override
    public void onDisable() {
        try {
            unloadAddons();
        } catch (Throwable ignored) {}
        if (core != null) core.saveAllProgressSync();
        if (ioPool != null && !ioPool.isShutdown()) {
            ioPool.shutdown();
            try {
                if (!ioPool.awaitTermination(3, TimeUnit.SECONDS)) ioPool.shutdownNow();
            } catch (InterruptedException e) {
                ioPool.shutdownNow();
            }
        }
        log.info("[QuestManager] Disabled.");
    }

    private void setupExecutors() {
        this.ioPool = Executors.newFixedThreadPool(Math.max(2, Runtime.getRuntime().availableProcessors() / 2));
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

    private void loadAddons() {
        File addonDir = new File(getDataFolder(), "addon");
        if (!addonDir.exists()) addonDir.mkdirs();
        File[] jars = addonDir.listFiles((dir, name) -> name.endsWith(".jar"));
        if (jars == null || jars.length == 0) {
            log.info("[QuestManager] No addons found in addon/ folder.");
            return;
        }
        for (File jar : jars) {
            try {
                URLClassLoader loader = new URLClassLoader(new URL[]{jar.toURI().toURL()}, getClassLoader());
                InputStream stream = loader.getResourceAsStream("plugin.yml");
                if (stream == null) {
                    log.warning("[QuestManager] " + jar.getName() + " has no plugin.yml.");
                    safeClose(loader);
                    continue;
                }
                YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new InputStreamReader(stream));
                String main = yaml.getString("main");
                if (main == null) {
                    log.warning("[QuestManager] " + jar.getName() + " missing 'main' in plugin.yml.");
                    safeClose(loader);
                    continue;
                }
                Class<?> clazz = loader.loadClass(main);
                Constructor<?> ctor = clazz.getDeclaredConstructor();
                ctor.setAccessible(true);
                Object obj = ctor.newInstance();
                if (!(obj instanceof QuestAddon addon)) {
                    log.warning("[QuestManager] " + jar.getName() + " main class is not a QuestAddon.");
                    safeClose(loader);
                    continue;
                }
                addon.onEnable(this);
                LoadedAddon la = new LoadedAddon(addon.getName(), addon, loader);
                loadedAddons.put(addon.getName(), la);
                log.info("[QuestManager] Loaded addon: " + addon.getName());
            } catch (Throwable ex) {
                log.log(Level.WARNING, "[QuestManager] Failed to load addon: " + jar.getName(), ex);
            }
        }
    }

    public void reloadAddons() {
        unloadAddons();
        loadAddons();
    }

    private void unloadAddons() {
        for (LoadedAddon la : loadedAddons.values()) {
            try {
                la.addon.onDisable();
            } catch (Throwable ignored) {}
            safeClose(la.loader);
        }
        loadedAddons.clear();
    }

    private void safeClose(URLClassLoader loader) {
        try {
            loader.close();
        } catch (Throwable ignored) {}
    }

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

    public int getActiveQuestCount(Player player) {
        long active = core.getAllProgress(player).stream().filter(q -> !q.isCompleted() && !q.isFailed()).count();
        return (int) active;
    }

    public int getCompletedQuestCount(Player player) {
        long completed = core.getAllProgress(player).stream().filter(QuestProgress::isCompleted).count();
        return (int) completed;
    }

    public int getPlayerPoints(Player player) {
        return core.getAllProgress(player).stream().mapToInt(qp -> qp.isCompleted() ? 10 : 0).sum();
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
        return Bukkit.getOnlinePlayers().stream().sorted((a, b) -> Integer.compare(getPlayerPoints(b), getPlayerPoints(a))).skip(rank - 1).map(Player::getName).findFirst().orElse("");
    }

    public int getTopPoints(int rank) {
        if (rank <= 0) return 0;
        return Bukkit.getOnlinePlayers().stream().sorted((a, b) -> Integer.compare(getPlayerPoints(b), getPlayerPoints(a))).skip(rank - 1).mapToInt(this::getPlayerPoints).findFirst().orElse(0);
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
        String m = messageManager.get(key, args);
        for (Player p : Bukkit.getOnlinePlayers()) p.sendMessage(m);
    }

    public void reloadAll() {
        reloadConfig();
        messageManager.loadAll();
        core.loadAll();
        reloadAddons();
    }

    private static final class LoadedAddon {
        final String name;
        final QuestAddon addon;
        final URLClassLoader loader;
        LoadedAddon(String name, QuestAddon addon, URLClassLoader loader) {
            this.name = name;
            this.addon = addon;
            this.loader = loader;
        }
    }
}
