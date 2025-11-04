package com.gmail.bobason01.questmanager.gui.stageedit;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.gui.GuiHolder;
import com.gmail.bobason01.questmanager.gui.ChatInput;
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
 * StageConditionsMenu
 * - 조건 편집 GUI (로어 즉시 반영 + 우클릭 삭제 지원)
 */
public final class StageConditionsMenu implements Listener {

    public interface Callback {
        void onReturn(Player player, String questId, String stageId,
                      List<Condition> start, List<Condition> success, List<Condition> fail);
    }

    private final QuestManagerPlugin plugin;
    private final Callback callback;
    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();

    public StageConditionsMenu(QuestManagerPlugin plugin, Callback callback) {
        this.plugin = plugin;
        this.callback = callback;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void openStrings(Player p, String qid, String sid, List<String> start, List<String> success, List<String> fail) {
        open(p, qid, sid, convert(start), convert(success), convert(fail));
    }

    public void open(Player p, String qid, String sid, List<Condition> start, List<Condition> success, List<Condition> fail) {
        Session s = sessions.computeIfAbsent(p.getUniqueId(), k -> new Session());
        s.qid = qid;
        s.sid = sid;
        s.start = new ArrayList<>(start == null ? List.of() : start);
        s.success = new ArrayList<>(success == null ? List.of() : success);
        s.fail = new ArrayList<>(fail == null ? List.of() : fail);
        if (s.tab == null) s.tab = Tab.START;
        render(p, s);
    }

    private void render(Player p, Session s) {
        Inventory inv = Bukkit.createInventory(
                new GuiHolder("COND_EDIT:" + s.qid + ":" + s.sid),
                54,
                "§e조건 편집 §7| §f" + s.qid + " / " + s.sid
        );

        ItemStack glass = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta gm = glass.getItemMeta(); gm.setDisplayName(" "); glass.setItemMeta(gm);
        for (int i = 0; i < 54; i++) inv.setItem(i, glass);

        inv.setItem(10, icon(Material.LIGHT_BLUE_DYE, s.tab == Tab.START ? "§b[시작 조건]" : "§7시작 조건", null));
        inv.setItem(13, icon(Material.LIME_DYE, s.tab == Tab.SUCCESS ? "§a[성공 조건]" : "§7성공 조건", null));
        inv.setItem(16, icon(Material.RED_DYE, s.tab == Tab.FAIL ? "§c[실패 조건]" : "§7실패 조건", null));

        inv.setItem(22, icon(Material.NAME_TAG, "§a조건 추가", List.of("§7클릭: 새 조건 입력")));
        inv.setItem(45, icon(Material.BARRIER, "§f뒤로가기", null));
        inv.setItem(49, icon(Material.EMERALD_BLOCK, "§a저장", List.of("§7클릭: 변경사항 저장")));

        // 현재 탭 조건들 개별 표시
        List<Condition> list = currentList(s);
        int[] slots = {28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};
        for (int i = 0; i < list.size() && i < slots.length; i++) {
            Condition c = list.get(i);
            inv.setItem(slots[i],
                    icon(Material.PAPER,
                            "§f#" + i + " §7" + c.getKey(),
                            List.of("§f" + c.getOperator() + " " + c.getValue(),
                                    "§e좌클릭: 수정", "§c우클릭: 삭제")));
        }

        p.openInventory(inv);
        playSound(p, "open");
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder gh)) return;
        if (gh.id() == null || !gh.id().startsWith("COND_EDIT:")) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;

        Session s = sessions.get(p.getUniqueId());
        if (s == null) return;
        int slot = e.getRawSlot();

        // 탭 전환
        if (slot == 10) { s.tab = Tab.START; render(p, s); return; }
        if (slot == 13) { s.tab = Tab.SUCCESS; render(p, s); return; }
        if (slot == 16) { s.tab = Tab.FAIL; render(p, s); return; }

        // 추가
        if (slot == 22) {
            p.closeInventory();
            ChatInput.get().await(p, "§e조건 추가 (예: %player_level%|>|10)", (pp, text) -> {
                if (text == null || text.trim().isEmpty()) return;
                currentList(s).add(parseCondition(text));
                Bukkit.getScheduler().runTask(plugin, () -> render(pp, s));
            });
            return;
        }

        // 뒤로가기
        if (slot == 45) {
            p.closeInventory();
            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().stage().open(p, s.qid));
            return;
        }

        // 저장
        if (slot == 49) {
            p.closeInventory();
            if (callback != null)
                callback.onReturn(p, s.qid, s.sid, s.start, s.success, s.fail);
            return;
        }

        // 조건 목록 처리
        int[] slots = {28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};
        List<Condition> list = currentList(s);
        for (int i = 0; i < slots.length && i < list.size(); i++) {
            if (slot == slots[i]) {
                if (e.isRightClick()) { // 우클릭 삭제
                    list.remove(i);
                    Bukkit.getScheduler().runTask(plugin, () -> render(p, s));
                    return;
                } else if (e.isLeftClick()) { // 좌클릭 수정
                    Condition old = list.get(i);
                    p.closeInventory();
                    int finalI = i;
                    ChatInput.get().await(p,
                            "§e조건 수정 (예: %player_level%|>=|20)",
                            (pp, text) -> {
                                if (text != null && !text.trim().isEmpty())
                                    list.set(finalI, parseCondition(text));
                                Bukkit.getScheduler().runTask(plugin, () -> render(pp, s));
                            });
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder gh)) return;
        if (gh.id() == null || !gh.id().startsWith("COND_EDIT:")) return;
        e.setCancelled(true);
    }

    private void playSound(Player p, String key) {
        try { plugin.sound().play(p, key); } catch (Throwable ignored) {}
    }

    private List<Condition> convert(Collection<String> src) {
        List<Condition> list = new ArrayList<>();
        if (src != null) for (String s : src) list.add(parseCondition(s));
        return list;
    }

    private List<Condition> currentList(Session s) {
        switch (s.tab) {
            case START: return s.start;
            case SUCCESS: return s.success;
            case FAIL: return s.fail;
            default: return s.start;
        }
    }

    private ItemStack icon(Material mat, String name, List<String> lore) {
        ItemStack it = new ItemStack(mat);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName(name);
        if (lore != null) im.setLore(lore);
        it.setItemMeta(im);
        return it;
    }

    private Condition parseCondition(String raw) {
        if (raw == null || raw.trim().isEmpty()) return new Condition("%player_level%", ">", "0");
        String[] sp = raw.split("\\|", 3);
        if (sp.length == 3) return new Condition(sp[0].trim(), sp[1].trim(), sp[2].trim());
        String[] sp2 = raw.split(" ", 3);
        if (sp2.length == 3) return new Condition(sp2[0].trim(), sp2[1].trim(), sp2[2].trim());
        return new Condition(raw.trim(), "==", "true");
    }

    private enum Tab { START, SUCCESS, FAIL }

    private static final class Session {
        String qid, sid;
        Tab tab;
        List<Condition> start = new ArrayList<>();
        List<Condition> success = new ArrayList<>();
        List<Condition> fail = new ArrayList<>();
    }

    public static final class Condition {
        private final String key;
        private final String operator;
        private final String value;

        public Condition(String key, String operator, String value) {
            this.key = key;
            this.operator = operator;
            this.value = value;
        }

        public String getKey() { return key; }
        public String getOperator() { return operator; }
        public String getValue() { return value; }

        @Override
        public String toString() {
            return key + " " + operator + " " + value;
        }
    }
}
