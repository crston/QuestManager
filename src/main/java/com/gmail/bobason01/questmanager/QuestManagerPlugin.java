package com.gmail.bobason01.questmanager;

import com.gmail.bobason01.questmanager.commands.QuestCommand;
import com.gmail.bobason01.questmanager.commands.QuestManagerCommand;
import com.gmail.bobason01.questmanager.core.progress.ProgressRepository;
import com.gmail.bobason01.questmanager.core.quest.FileQuestStorageAdapter;
import com.gmail.bobason01.questmanager.core.quest.QuestManager;
import com.gmail.bobason01.questmanager.core.quest.QuestRepository;
import com.gmail.bobason01.questmanager.core.variable.VariableManager;
import com.gmail.bobason01.questmanager.gui.ChatInputManager;
import com.gmail.bobason01.questmanager.gui.ConfirmMenu;
import com.gmail.bobason01.questmanager.gui.GuiClickListener;
import com.gmail.bobason01.questmanager.gui.GuiManager;
import com.gmail.bobason01.questmanager.leaderboard.WeeklyLeaderboard;
import com.gmail.bobason01.questmanager.managers.AutoSaveManager;
import com.gmail.bobason01.questmanager.messages.Messages;
import com.gmail.bobason01.questmanager.sound.SoundManager;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * QuestManagerPlugin
 * - 퀘스트 시스템의 메인 플러그인 엔트리포인트
 * - 모든 매니저 및 GUI 초기화
 * - Vault / PAPI / 자동저장 / 리더보드 연동
 */
public final class QuestManagerPlugin extends JavaPlugin {

    private static QuestManagerPlugin instance;

    private long serverStartTime;
    private QuestRepository repo;
    private ProgressRepository progress;
    private Messages messages;
    private GuiManager gui;
    private ConfirmMenu confirm;
    private SoundManager sound;
    private VariableManager variables;
    private QuestManager core;
    private AutoSaveManager autoSave;
    private WeeklyLeaderboard weeklyLeaderboard;
    private ExecutorService ioPool;
    private boolean vaultEnabled;
    private boolean papiEnabled;
    private Economy economy;

    public static QuestManagerPlugin getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        this.serverStartTime = System.currentTimeMillis();

        saveDefaultConfig();
        ensureDataDirs();
        detectHooks();

        this.ioPool = Executors.newFixedThreadPool(4, r -> {
            Thread t = new Thread(r, "QuestManager-IO");
            t.setDaemon(true);
            return t;
        });

        // 1) 메시지 시스템: lang 없이 messages.yml만 사용 (Messages 클래스가 처리)
        this.messages = new Messages(this);

        // 2) 저장소/핵심 시스템
        File questsFolder = new File(getDataFolder(), "quests");
        this.repo = new QuestRepository(this, new FileQuestStorageAdapter(questsFolder));
        this.progress = new ProgressRepository(this);
        this.sound = new SoundManager(this);

        // 3) ChatInputManager 싱글턴 초기화 (필수)
        ChatInputManager.init(this);

        // 4) GUI들
        this.gui = new GuiManager(this);
        this.confirm = new ConfirmMenu(this);

        // 5) 변수/코어/자동저장/리더보드
        this.variables = new VariableManager(this);
        this.core = new QuestManager(this);
        this.weeklyLeaderboard = new WeeklyLeaderboard();
        this.autoSave = new AutoSaveManager(this, core);

        // 6) 이벤트 리스너 등록
        //    - 채팅 가로채기(입력 모드일 때만 cancel)
        //    - GUI 클릭 라우팅
        Bukkit.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onJoin(PlayerJoinEvent e) {
                progress.load(e.getPlayer().getUniqueId());
            }

            @EventHandler
            public void onChat(AsyncPlayerChatEvent e) {
                if (ChatInputManager.handleChat(e.getPlayer(), e.getMessage())) {
                    e.setCancelled(true);
                }
            }
        }, this);
        Bukkit.getPluginManager().registerEvents(new GuiClickListener(this), this);

        // 7) 명령어 등록 (탭 완성 포함은 각 Command 클래스에서 setTabCompleter까지 처리)
        new QuestCommand(this);
        new QuestManagerCommand(this);

        getLogger().info("[QuestManager] Enabled successfully.");
    }

    @Override
    public void onDisable() {
        try {
            if (autoSave != null) autoSave.shutdown();
            if (repo != null) repo.shutdown();
            if (progress != null) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    progress.save(p.getUniqueId());
                }
                progress.shutdown();
            }
        } catch (Throwable ignored) {}
        if (ioPool != null) ioPool.shutdownNow();
        getLogger().info("[QuestManager] Disabled.");
    }

    private void ensureDataDirs() {
        File quests = new File(getDataFolder(), "quests");
        File pdata = new File(getDataFolder(), "playerdata");
        if (!quests.exists()) quests.mkdirs();
        if (!pdata.exists()) pdata.mkdirs();

        // messages.yml 기본 배포
        File msg = new File(getDataFolder(), "messages.yml");
        if (!msg.exists()) {
            saveResource("messages.yml", false);
        }
    }

    private void detectHooks() {
        PluginManager pm = Bukkit.getPluginManager();

        this.papiEnabled = pm.getPlugin("PlaceholderAPI") != null;
        if (papiEnabled) getLogger().info("[QuestManager] Hooked into PlaceholderAPI.");

        if (pm.getPlugin("Vault") != null) {
            this.vaultEnabled = true;
            RegisteredServiceProvider<Economy> rsp = getServer()
                    .getServicesManager()
                    .getRegistration(Economy.class);
            if (rsp != null) {
                this.economy = rsp.getProvider();
                getLogger().info("[QuestManager] Vault economy hooked: " + economy.getName());
            } else {
                getLogger().warning("[QuestManager] No Vault economy provider found.");
            }
        } else {
            this.vaultEnabled = false;
            getLogger().warning("[QuestManager] Vault not detected.");
        }
    }

    public boolean papi() { return papiEnabled; }
    public boolean vault() { return vaultEnabled; }
    public Economy eco() { return economy; }

    public double getTPS() {
        try {
            Object server = Bukkit.getServer();
            var method = server.getClass().getMethod("getTPS");
            Object result = method.invoke(server);
            if (result instanceof double[] tps && tps.length > 0) {
                return tps[0];
            }
        } catch (Throwable ignored) {}
        return 20.0;
    }

    public long getServerStartTime() {
        return serverStartTime;
    }

    /** 모든 플레이어 진행도 저장 */
    public void saveAllProgressSync() {
        try {
            for (Player p : Bukkit.getOnlinePlayers()) {
                progress.save(p.getUniqueId());
            }
        } catch (Throwable t) {
            getLogger().warning("[QuestManager] saveAllProgressSync failed: " + t.getMessage());
        }
    }

    // ===== Getter들 =====
    public QuestRepository repo() { return repo; }
    public ProgressRepository progress() { return progress; }
    public Messages messages() { return messages; }
    public GuiManager gui() { return gui; }
    public ConfirmMenu confirm() { return confirm; }
    public SoundManager sound() { return sound; }
    public ExecutorService io() { return ioPool; }
    public VariableManager variables() { return variables; }
    public QuestManager core() { return core; }
    public WeeklyLeaderboard weeklyLeaderboard() { return weeklyLeaderboard; }
    public Messages msgs() { return messages; }
}
