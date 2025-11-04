package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import com.gmail.bobason01.questmanager.core.quest.QuestStage;
import com.gmail.bobason01.questmanager.gui.event.EventConfig;
import com.gmail.bobason01.questmanager.gui.event.Operator;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * StageEventSelectorMenu
 * - EVT_LIST : 이벤트 목록 (48=돌아가기, 50=검색)
 * - EVT_DETAIL : 이벤트 상세 (48=검색, 49=저장, 50=돌아가기)
 */
public final class StageEventSelectorMenu implements Listener {

    private static final int SIZE = 54;

    private static final int[] GRID21 = {
            10,11,12,13,14,15,16,
            19,20,21,22,23,24,25,
            28,29,30,31,32,33,34
    };

    private static final ItemStack FILLER_GLASS;
    private static final ItemStack BORDER_GLASS;
    private static final ItemStack BTN_PREV;
    private static final ItemStack BTN_NEXT;
    private static final ItemStack BTN_SEARCH;
    private static final ItemStack BTN_BACK;
    private static final ItemStack BTN_SAVE;

    static {
        FILLER_GLASS = glass(Material.GRAY_STAINED_GLASS_PANE);
        BORDER_GLASS = glass(Material.BLACK_STAINED_GLASS_PANE);
        BTN_PREV = icon(Material.ARROW, "이전 페이지", null);
        BTN_NEXT = icon(Material.ARROW, "다음 페이지", null);
        BTN_SEARCH = icon(Material.COMPASS, "검색", Collections.singletonList("클릭 후 채팅 입력"));
        BTN_BACK = icon(Material.BARRIER, "돌아가기", Collections.singletonList("이전 메뉴로 돌아가기"));
        BTN_SAVE = icon(Material.EMERALD_BLOCK, "저장", Collections.singletonList("현재 설정 저장"));
    }

    private static final List<String> BASE_EVENTS;
    static {
        List<String> tmp = new ArrayList<>(32);
        Collections.addAll(tmp,
                "BLOCK_BREAK","BLOCK_PLACE","PLAYER_JOIN","PLAYER_QUIT",
                "KILL_ENTITY","FISH_CATCH","INVENTORY_CLICK","INTERACT",
                "MOVE","DAMAGE","DEATH","CRAFT","SMELT","CUSTOM_EVENT"
        );
        BASE_EVENTS = Collections.unmodifiableList(tmp);
    }

    private final QuestManagerPlugin plugin;
    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();

    public StageEventSelectorMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void open(Player p, String questId, String stageId) {
        Session s = sessions.computeIfAbsent(p.getUniqueId(), k -> new Session());
        s.questId = questId;
        s.stageId = stageId;
        s.query = s.query == null ? "" : s.query;
        s.page = Math.max(0, s.page);
        openList(p, s);
    }

    private void openList(Player p, Session s) {
        String title = "이벤트 목록";
        GuiHolder holder = new GuiHolder("EVT_LIST:" + s.questId + ":" + s.stageId + ":" + s.page);
        Inventory inv = Bukkit.createInventory(holder, SIZE, title);
        holder.setInventory(inv);

        fillBorder(inv);
        inv.setItem(45, BTN_PREV.clone());
        inv.setItem(48, BTN_BACK.clone());     // ← 돌아가기
        inv.setItem(50, BTN_SEARCH.clone());   // ← 검색
        inv.setItem(53, BTN_NEXT.clone());

        List<String> src = filter(BASE_EVENTS, s.query);
        int start = s.page * GRID21.length;
        int end = Math.min(src.size(), start + GRID21.length);
        for (int i = start, gi = 0; i < end; i++, gi++) {
            inv.setItem(GRID21[gi], icon(Material.PAPER, src.get(i), Collections.singletonList("클릭하여 선택")));
        }

        plugin.sound().play(p, "open");
        p.openInventory(inv);
    }

    private List<String> filter(List<String> base, String query) {
        if (query == null || query.trim().isEmpty()) return base;
        String q = query.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>(base.size());
        for (String ev : base) {
            if (ev.toLowerCase(Locale.ROOT).contains(q)) out.add(ev);
        }
        return out;
    }

    private void openDetail(Player p, Session s) {
        String title = "이벤트 설정";
        GuiHolder holder = new GuiHolder("EVT_DETAIL:" + s.questId + ":" + s.stageId);
        Inventory inv = Bukkit.createInventory(holder, SIZE, title);
        holder.setInventory(inv);

        fillAll(inv, FILLER_GLASS);

        EventConfig c = s.config;
        c.ensureDefaults();

        inv.setItem(10, icon(Material.NAME_TAG, "이벤트 이름", Collections.singletonList(c.eventName)));
        inv.setItem(12, icon(Material.PAPER, "조건 키", Collections.singletonList(c.checkKey)));
        inv.setItem(14, icon(Material.COMPARATOR, "비교 연산자", Collections.singletonList(c.operator.label())));
        inv.setItem(16, icon(Material.BOOK, "비교 값", Collections.singletonList(c.valueRaw)));

        inv.setItem(28, icon(Material.REDSTONE, "커스텀 이벤트", Collections.singletonList("클릭하여 이동")));
        inv.setItem(30, icon(Material.ENDER_EYE, "기준", Collections.singletonList(c.basis.name())));
        inv.setItem(32, icon(Material.FEATHER, "액션바", Collections.singletonList(c.actionbar)));
        inv.setItem(34, icon(Material.WRITABLE_BOOK, "타이틀", Collections.singletonList(c.titlemsg)));

        // 상세 화면: 48=검색 / 49=저장 / 50=돌아가기
        inv.setItem(48, icon(Material.COMPASS, "검색", Collections.singletonList("새 이벤트 이름 검색")));
        inv.setItem(49, BTN_SAVE.clone());
        inv.setItem(50, BTN_BACK.clone());

        plugin.sound().play(p, "open");
        p.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder h)) return;
        if (!(e.getWhoClicked() instanceof Player p)) return;
        String id = h.id();
        if (id == null || id.isEmpty()) return;

        int slot = e.getRawSlot();
        if (slot < SIZE) e.setCancelled(true);

        if (id.startsWith("EVT_LIST:")) {
            handleEventListClick(p, id, slot);
            return;
        }

        if (id.startsWith("EVT_DETAIL:")) {
            handleEventDetailClick(p, slot);
        }
    }

    private void handleEventListClick(Player p, String id, int slot) {
        String[] sp = id.split(":");
        if (sp.length < 4) return;
        Session s = sessions.computeIfAbsent(p.getUniqueId(), k -> new Session());
        s.questId = sp[1];
        s.stageId = sp[2];
        try { s.page = Integer.parseInt(sp[3]); } catch (Exception ignored) { s.page = 0; }
        if (s.config == null) s.config = new EventConfig();

        if (slot == 45) { // 이전 페이지
            if (s.page > 0) {
                s.page--;
                plugin.sound().play(p, "page");
                openList(p, s);
            }
            return;
        }
        if (slot == 48) { // 돌아가기 → 스테이지 편집으로
            plugin.sound().play(p, "back");
            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().stage().open(p, s.questId));
            return;
        }
        if (slot == 50) { // 검색
            p.closeInventory();
            ChatInput.get().await(p, "이벤트 이름 검색어를 입력. 빈칸은 전체", (pp, text) -> {
                s.query = text == null ? "" : text.trim();
                Bukkit.getScheduler().runTask(plugin, () -> openList(pp, s));
            });
            return;
        }
        if (slot == 53) { // 다음 페이지
            List<String> src = filter(BASE_EVENTS, s.query);
            int maxPage = Math.max(0, (src.size() - 1) / GRID21.length);
            if (s.page < maxPage) {
                s.page++;
                plugin.sound().play(p, "page");
                openList(p, s);
            }
            return;
        }

        int idx = indexOfGrid(slot);
        if (idx >= 0) {
            List<String> src = filter(BASE_EVENTS, s.query);
            int index = s.page * GRID21.length + idx;
            if (index >= 0 && index < src.size()) {
                String selected = src.get(index);
                s.config.eventName = selected;
                s.config.ensureDefaults();
                plugin.sound().play(p, "open");

                if ("CUSTOM_EVENT".equalsIgnoreCase(selected)) {
                    s.config.custom = true;
                    Bukkit.getScheduler().runTask(plugin, () ->
                            plugin.gui().customEvent().open(p, s.questId, s.stageId)
                    );
                } else {
                    openDetail(p, s);
                }
            }
        }
    }

    private void handleEventDetailClick(Player p, int slot) {
        Session s = sessions.get(p.getUniqueId());
        if (s == null) return;
        EventConfig c = s.config == null ? new EventConfig() : s.config;
        s.config = c;
        c.ensureDefaults();

        switch (slot) {
            case 12 -> {
                p.closeInventory();
                ChatInput.get().await(p, "조건 키를 입력", (pp, text) -> {
                    c.checkKey = (text == null || text.trim().isEmpty()) ? "none" : text.trim();
                    Bukkit.getScheduler().runTask(plugin, () -> openDetail(pp, s));
                });
            }
            case 14 -> {
                c.operator = c.operator == null ? Operator.EQ : c.operator.next();
                openDetail(p, s);
            }
            case 16 -> {
                p.closeInventory();
                ChatInput.get().await(p, "비교 값을 입력", (pp, text) -> {
                    c.valueRaw = (text == null || text.trim().isEmpty()) ? "none" : text.trim();
                    Bukkit.getScheduler().runTask(plugin, () -> openDetail(pp, s));
                });
            }
            case 28 -> {
                c.custom = true;
                plugin.sound().play(p, "open");
                Bukkit.getScheduler().runTask(plugin, () ->
                        plugin.gui().customEvent().open(p, s.questId, s.stageId)
                );
            }
            case 30 -> {
                c.basis = c.basis == null ? Basis.SELF : c.basis.next();
                openDetail(p, s);
            }
            case 32 -> {
                p.closeInventory();
                ChatInput.get().await(p, "액션바 메시지를 입력. none은 표시 안함", (pp, text) -> {
                    c.actionbar = (text == null || text.trim().isEmpty()) ? "none" : text.trim();
                    Bukkit.getScheduler().runTask(plugin, () -> openDetail(pp, s));
                });
            }
            case 34 -> {
                p.closeInventory();
                ChatInput.get().await(p, "타이틀 메시지를 입력. none은 표시 안함", (pp, text) -> {
                    c.titlemsg = (text == null || text.trim().isEmpty()) ? "none" : text.trim();
                    Bukkit.getScheduler().runTask(plugin, () -> openDetail(pp, s));
                });
            }
            case 48 -> { // 검색
                p.closeInventory();
                ChatInput.get().await(p, "새 이벤트 이름 검색어를 입력. 빈칸은 전체", (pp, text) -> {
                    s.query = text == null ? "" : text.trim();
                    Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().eventSelector().open(pp, s.questId, s.stageId));
                });
            }
            case 49 -> saveSelection(p, s); // 저장
            case 50 -> { // 돌아가기
                plugin.sound().play(p, "back");
                Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().eventSelector().open(p, s.questId, s.stageId));
            }
        }
    }

    private void saveSelection(Player p, Session s) {
        EventConfig c = s.config == null ? new EventConfig() : s.config;
        c.ensureDefaults();

        QuestDefinition def = plugin.repo().get(s.questId);
        if (def == null) {
            p.sendMessage("존재하지 않는 퀘스트입니다.");
            return;
        }
        QuestStage st = def.getStage(s.stageId);
        if (st == null) {
            p.sendMessage("존재하지 않는 스테이지입니다.");
            return;
        }

        st.setEvent(c.eventName == null ? "CUSTOM" : c.eventName);
        plugin.repo().save(def);

        p.sendMessage("§a이벤트가 설정되었습니다: §f" + st.getEvent());
        Bukkit.getScheduler().runTask(plugin, () ->
                plugin.gui().stage().open(p, s.questId)
        );
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder h)) return;
        String id = h.id();
        if (id == null) return;
        if (id.startsWith("EVT_LIST:") || id.startsWith("EVT_DETAIL:")) e.setCancelled(true);
    }

    private static int indexOfGrid(int slot) {
        for (int i = 0; i < GRID21.length; i++) if (GRID21[i] == slot) return i;
        return -1;
    }

    private static void fillBorder(Inventory inv) {
        for (int i = 0; i < 9; i++) inv.setItem(i, BORDER_GLASS.clone());
        for (int i = 45; i < 54; i++) inv.setItem(i, BORDER_GLASS.clone());
        for (int i = 9; i <= 44; i++) {
            ItemStack cur = inv.getItem(i);
            if (cur == null || cur.getType() == Material.AIR) inv.setItem(i, FILLER_GLASS.clone());
        }
    }

    private static void fillAll(Inventory inv, ItemStack filler) {
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, filler.clone());
    }

    private static ItemStack glass(Material mat) {
        ItemStack it = new ItemStack(mat);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName(" ");
        it.setItemMeta(im);
        return it;
    }

    private static ItemStack icon(Material m, String name, List<String> lore) {
        ItemStack it = new ItemStack(m == null ? Material.PAPER : m);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName("§f" + name);
        if (lore != null) im.setLore(lore);
        it.setItemMeta(im);
        return it;
    }

    private static final class Session {
        String questId;
        String stageId;
        String query = "";
        int page = 0;
        EventConfig config = new EventConfig();
    }

    public void click(Player p, String questId, String stageId, int slot, org.bukkit.event.inventory.ClickType type, org.bukkit.inventory.Inventory inv) {
        if (p == null || inv == null) return;
    }
}
