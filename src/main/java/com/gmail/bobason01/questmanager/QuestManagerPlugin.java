package com.gmail.bobason01.questmanager;

import com.gmail.bobason01.questmanager.commands.QuestCommand;
import com.gmail.bobason01.questmanager.commands.QuestManagerCommand;
import com.gmail.bobason01.questmanager.core.papi.QuestPAPIExpansion;
import com.gmail.bobason01.questmanager.core.quest.*;
import com.gmail.bobason01.questmanager.gui.ChatInputManager;
import com.gmail.bobason01.questmanager.gui.GuiListener;
import com.gmail.bobason01.questmanager.gui.GuiManager;
import com.gmail.bobason01.questmanager.gui.LeaderboardMenu;
import com.gmail.bobason01.questmanager.leader.LeaderboardTask;
import com.gmail.bobason01.questmanager.managers.AsyncPool;
import com.gmail.bobason01.questmanager.managers.MessageManager;
import com.gmail.bobason01.questmanager.managers.SoundManager;
import com.gmail.bobason01.questmanager.managers.ThemeManager;
import com.gmail.bobason01.questmanager.managers.TrashManager;
import com.gmail.bobason01.questmanager.util.LogManager;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.concurrent.Executor;

public final class QuestManagerPlugin extends JavaPlugin {

    private static QuestManagerPlugin instance;

    public static QuestManagerPlugin getInstance() {
        return instance;
    }

    private AsyncPool pool;
    private MessageManager messages;
    private ThemeManager theme;
    private SoundManager sound;
    private GuiManager gui;
    private LeaderboardMenu leaderMenu;
    private ChatInputManager chat;
    private com.gmail.bobason01.questmanager.core.variable.VariableManager variables;
    private TrashManager trash;
    private QuestStorageAdapter storage;
    private QuestRepository repo;
    private QuestProgressStore progressStore;
    private QuestManager core;
    private LogManager logs;
    private LeaderboardTask leaderTask;

    private Economy economy;
    private boolean vaultEnabled;
    private boolean papiEnabled;

    public static QuestManagerPlugin get() {
        return instance;
    }

    public QuestManager core() {
        return core;
    }

    public QuestRepository repo() {
        return repo;
    }

    public QuestProgressStore progress() {
        return progressStore;
    }

    public AsyncPool pool() {
        return pool;
    }

    public MessageManager msgs() {
        return messages;
    }

    public GuiManager gui() {
        return gui;
    }

    public SoundManager sound() {
        return sound;
    }

    public ChatInputManager chat() {
        return chat;
    }

    public TrashManager trash() {
        return trash;
    }

    public Executor io() {
        return pool;
    }

    public boolean papi() {
        return papiEnabled;
    }

    public boolean vault() {
        return vaultEnabled;
    }

    public Economy eco() {
        return economy;
    }

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        saveResourceIfAbsent("messages.yml");
        saveResourceIfAbsent("gui_icons.yml");
        saveResourceIfAbsent("gui_sounds.yml");
        messages = new MessageManager(loadYaml("messages.yml"));
        theme = new ThemeManager(loadYaml("gui_icons.yml"));
        sound = new SoundManager(loadYaml("gui_sounds.yml"));
        int threads = Math.min(Runtime.getRuntime().availableProcessors() * 2, 12);
        pool = new AsyncPool(Math.max(4, getConfig().getInt("io-pool-size", threads)));
        chat = new ChatInputManager(this);
        variables = new com.gmail.bobason01.questmanager.core.variable.VariableManager();
        trash = new TrashManager(this);
        String type = getConfig().getString("storage", "yaml").toLowerCase();
        storage = type.equals("sqlite") ? new SQLiteStorageAdapter(this) : new YamlStorageAdapter(this);
        repo = new QuestRepository(this, storage);
        progressStore = new QuestProgressStore(this, storage);
        core = new QuestManager(this, repo);
        gui = new GuiManager(this);
        leaderMenu = new LeaderboardMenu(this);
        leaderTask = new LeaderboardTask(this);
        logs = new LogManager(this);
        Bukkit.getPluginManager().registerEvents(new GuiListener(this), this);
        QuestCommand qc = new QuestCommand(this);
        if (getCommand("quest") != null) getCommand("quest").setExecutor(qc);
        if (getCommand("quests") != null) getCommand("quests").setExecutor(qc);
        QuestManagerCommand qmc = new QuestManagerCommand(this);
        if (getCommand("questmanager") != null) {
            getCommand("questmanager").setExecutor(qmc);
            getCommand("questmanager").setTabCompleter(qmc);
        }
        papiEnabled = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
        setupVault();
        new QuestPAPIExpansion(this).register();
        leaderTask.start();
        logs.start();
        getLogger().info("[QuestManager] Enabled successfully.");
    }

    @Override
    public void onDisable() {
        try {
            if (leaderTask != null) leaderTask.stop();
            if (logs != null) logs.stop();
            if (repo != null) repo.saveAllSync();
            if (progressStore != null) progressStore.saveAll();
            if (pool != null) pool.shutdown();
            if (chat != null) chat.shutdown();
            if (storage != null) storage.close();
        } catch (Throwable t) {
            getLogger().warning("[QuestManager] Error during disable: " + t.getMessage());
        }
        getLogger().info("[QuestManager] Disabled.");
    }

    public void reloadAll() {
        reloadConfig();
        messages = new MessageManager(loadYaml("messages.yml"));
        theme = new ThemeManager(loadYaml("gui_icons.yml"));
        sound = new SoundManager(loadYaml("gui_sounds.yml"));
        repo.reload();
        gui = new GuiManager(this);
        leaderMenu = new LeaderboardMenu(this);
    }

    public double getTPS() {
        try {
            double[] tps = (double[]) Bukkit.getServer().getClass().getMethod("getTPS").invoke(Bukkit.getServer());
            return tps.length > 0 ? tps[0] : 20.0;
        } catch (Throwable ignored) {
            return 20.0;
        }
    }

    public YamlConfiguration loadYaml(String name) {
        File f = new File(getDataFolder(), name);
        return YamlConfiguration.loadConfiguration(f);
    }

    private void saveResourceIfAbsent(String name) {
        File f = new File(getDataFolder(), name);
        if (!f.exists()) saveResource(name, false);
    }

    private void setupVault() {
        Plugin vault = Bukkit.getPluginManager().getPlugin("Vault");
        if (vault == null) {
            vaultEnabled = false;
            economy = null;
            return;
        }
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp != null) {
            economy = rsp.getProvider();
            vaultEnabled = economy != null;
        } else {
            vaultEnabled = false;
            economy = null;
        }
    }
}
