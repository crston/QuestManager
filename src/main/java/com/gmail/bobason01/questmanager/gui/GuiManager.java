package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class GuiManager {

    private final QuestManagerPlugin plugin;

    private final QuestListMenu listMenu;
    private final QuestEditMenu editMenu;
    private final StageEditMenu stageMenu;
    private final StageEventMenu eventMenu;
    private final LeaderboardMenu leaderMenu;
    private final ConfirmMenu confirmMenu;

    private final Map<UUID, GuiSession> sessions = new ConcurrentHashMap<>();

    public GuiManager(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        this.listMenu = new QuestListMenu(plugin);
        this.editMenu = new QuestEditMenu(plugin);
        this.stageMenu = new StageEditMenu(plugin);
        this.eventMenu = new StageEventMenu(plugin);
        this.leaderMenu = new LeaderboardMenu(plugin);
        this.confirmMenu = new ConfirmMenu(plugin);
    }

    public QuestListMenu list() { return listMenu; }
    public QuestEditMenu edit() { return editMenu; }
    public StageEditMenu stage() { return stageMenu; }
    public StageEventMenu event() { return eventMenu; }
    public LeaderboardMenu leaders() { return leaderMenu; }
    public ConfirmMenu confirm() { return confirmMenu; }

    // 메인 퀘스트 목록 GUI 열기
    public void openMain(Player p) {
        GuiSession s = session(p);
        openMain(p, s.page, s.query, s.asc);
    }

    public void openMain(Player p, int page, String query, boolean asc) {
        GuiSession s = session(p);
        s.page = Math.max(0, page);
        s.query = query;
        s.asc = asc;
        runSync(() -> listMenu.open(p, s.page));
    }

    // 리더보드 열기
    public void openLeaderboard(Player p) {
        GuiSession s = session(p);
        openLeaderboard(p, s.leaderPage, s.leaderQuery, s.leaderAsc);
    }

    public void openLeaderboard(Player p, int page, String query, boolean asc) {
        GuiSession s = session(p);
        s.leaderPage = Math.max(0, page);
        s.leaderQuery = query;
        s.leaderAsc = asc;
        runSync(() -> leaderMenu.open(p, s.leaderPage, true));
    }

    // 메인 검색
    public void promptSearchMain(Player p) {
        plugin.chat().await(p, "§e검색할 퀘스트 이름을 입력하세요:", input -> {
            GuiSession s = session(p);
            s.query = input == null ? "" : input.trim();
            openMain(p, 0, s.query, s.asc);
        });
    }

    // 리더보드 검색
    public void promptSearchLeader(Player p) {
        plugin.chat().await(p, "§e검색할 플레이어 이름을 입력하세요:", input -> {
            GuiSession s = session(p);
            s.leaderQuery = input == null ? "" : input.trim();
            openLeaderboard(p, 0, s.leaderQuery, s.leaderAsc);
        });
    }

    // 메인 정렬 토글
    public void toggleSort(Player p) {
        GuiSession s = session(p);
        s.asc = !s.asc;
        plugin.sound().play(p, "click_toggle");
        openMain(p, s.page, s.query, s.asc);
    }

    // 리더보드 정렬 토글
    public void toggleLeaderSort(Player p) {
        GuiSession s = session(p);
        s.leaderAsc = !s.leaderAsc;
        plugin.sound().play(p, "click_toggle");
        openLeaderboard(p, s.leaderPage, s.leaderQuery, s.leaderAsc);
    }

    public int pageOf(Player p) { return session(p).page; }
    public String queryOf(Player p) { return session(p).query; }
    public boolean ascOf(Player p) { return session(p).asc; }
    public int leaderPageOf(Player p) { return session(p).leaderPage; }
    public String leaderQueryOf(Player p) { return session(p).leaderQuery; }
    public boolean leaderAscOf(Player p) { return session(p).leaderAsc; }

    public void removeSession(Player p) {
        if (p != null) sessions.remove(p.getUniqueId());
    }

    public boolean isKeySlot(String menu, String key, int slot) {
        return switch (menu) {
            case "MAIN" -> switch (key) {
                case "sort" -> slot == 10;
                case "search" -> slot == 12;
                case "leaderboard" -> slot == 14;
                case "prev-page" -> slot == 45;
                case "next-page" -> slot == 53;
                default -> false;
            };
            case "LEADER" -> switch (key) {
                case "back" -> slot == 49;
                case "sort" -> slot == 10;
                case "search" -> slot == 12;
                case "prev-page" -> slot == 45;
                case "next-page" -> slot == 53;
                default -> false;
            };
            default -> false;
        };
    }

    private void runSync(Runnable task) {
        if (Bukkit.isPrimaryThread()) task.run();
        else Bukkit.getScheduler().runTask(plugin, task);
    }

    public ItemStack staticItem(String name) {
        return switch (name.toLowerCase()) {
            case "back" -> themed(Material.ARROW, "§eBack");
            case "next" -> themed(Material.ARROW, "§aNext Page");
            case "prev" -> themed(Material.ARROW, "§aPrev Page");
            case "sort" -> themed(Material.COMPARATOR, "§bSort");
            case "search" -> themed(Material.OAK_SIGN, "§bSearch");
            case "leaderboard" -> themed(Material.NETHER_STAR, "§eLeaderboard");
            default -> new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        };
    }

    private ItemStack themed(Material mat, String name) {
        ItemStack i = new ItemStack(mat);
        var meta = i.getItemMeta();
        meta.setDisplayName(name);
        i.setItemMeta(meta);
        return i;
    }

    private GuiSession session(Player p) {
        return sessions.computeIfAbsent(p.getUniqueId(), k -> new GuiSession());
    }

    private static final class GuiSession {
        int page = 0;
        String query = null;
        boolean asc = true;
        int leaderPage = 0;
        String leaderQuery = null;
        boolean leaderAsc = true;
    }
}
