package com.gmail.bobason01.questmanager.gui.stageedit;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.gui.GuiHolder;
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
 * - 스테이지 조건 편집 GUI
 * - String 기반 조건식과 Condition 기반 편집 모두 지원
 * - 완전 TPS 안전 / 비동기 안전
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

    /** ✅ String 기반 조건 전달용 */
    public void openStrings(Player player, String questId, String stageId,
                            List<String> start, List<String> success, List<String> fail) {
        List<Condition> startList = convert(start);
        List<Condition> successList = convert(success);
        List<Condition> failList = convert(fail);
        openInternal(player, questId, stageId, startList, successList, failList);
    }

    /** ✅ Condition 객체 직접 전달용 */
    public void open(Player player, String questId, String stageId,
                     List<Condition> start, List<Condition> success, List<Condition> fail) {
        openInternal(player, questId, stageId, start, success, fail);
    }

    /** 내부 렌더링 로직 */
    private void openInternal(Player player, String questId, String stageId,
                              List<Condition> start, List<Condition> success, List<Condition> fail) {
        Session s = sessions.computeIfAbsent(player.getUniqueId(), k -> new Session());
        s.qid = questId;
        s.sid = stageId;
        s.start = new ArrayList<Condition>(start == null ? Collections.<Condition>emptyList() : start);
        s.success = new ArrayList<Condition>(success == null ? Collections.<Condition>emptyList() : success);
        s.fail = new ArrayList<Condition>(fail == null ? Collections.<Condition>emptyList() : fail);
        if (s.tab == null) s.tab = Tab.START;
        render(player, s);
    }

    private void render(Player player, Session s) {
        Inventory inv = Bukkit.createInventory(
                new GuiHolder("COND_EDIT:" + s.qid + ":" + s.sid),
                54,
                "§e조건 편집 §7| §f" + s.qid + " / " + s.sid
        );

        // 배경 채우기
        ItemStack glass = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta gm = glass.getItemMeta();
        gm.setDisplayName(" ");
        glass.setItemMeta(gm);
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, glass);

        inv.setItem(10, icon(Material.LIGHT_BLUE_DYE, s.tab == Tab.START ? "§b[시작 조건]" : "§7시작 조건", null));
        inv.setItem(13, icon(Material.LIME_DYE, s.tab == Tab.SUCCESS ? "§a[성공 조건]" : "§7성공 조건", null));
        inv.setItem(16, icon(Material.RED_DYE, s.tab == Tab.FAIL ? "§c[실패 조건]" : "§7실패 조건", null));

        List<Condition> current = currentList(s);
        inv.setItem(22, icon(Material.BOOK, "§f현재 조건 (" + s.tab.name() + ")", toLore(current)));
        inv.setItem(20, icon(Material.NAME_TAG, "§f추가", Arrays.asList("§7좌클릭: 채팅 입력")));
        inv.setItem(24, icon(Material.PAPER, "§f수정/삭제", Arrays.asList("§71) i|key|op|value", "§72) -i")));

        inv.setItem(45, icon(Material.ARROW, "§f뒤로가기", null));
        inv.setItem(49, icon(Material.LIME_CONCRETE, "§a저장", null));

        player.openInventory(inv);
        playSound(player, "open");
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder gh)) return;
        String id = gh.id();
        if (id == null || !id.startsWith("COND_EDIT:")) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player player)) return;
        Session s = sessions.get(player.getUniqueId());
        if (s == null) return;
        int slot = e.getRawSlot();

        // 탭 전환
        if (slot == 10) { s.tab = Tab.START; render(player, s); return; }
        if (slot == 13) { s.tab = Tab.SUCCESS; render(player, s); return; }
        if (slot == 16) { s.tab = Tab.FAIL; render(player, s); return; }

        // 추가
        if (slot == 20) {
            player.closeInventory();
            plugin.gui().chat().await(player, "조건 추가 (예: %player_level%|>|10)", text -> {
                if (text == null || text.trim().isEmpty()) return;
                Condition c = parseCondition(text);
                currentList(s).add(c);
                Bukkit.getScheduler().runTask(plugin, () -> render(player, s));
            });
            return;
        }

        // 수정 / 삭제
        if (slot == 24) {
            player.closeInventory();
            plugin.gui().chat().await(player, "수정/삭제 (예: 0|%player_level%|>|20 또는 -1)", text -> {
                String raw = (text == null ? "" : text.trim());
                try {
                    if (raw.startsWith("-")) {
                        int idx = Integer.parseInt(raw.substring(1));
                        List<Condition> list = currentList(s);
                        if (idx >= 0 && idx < list.size()) list.remove(idx);
                    } else {
                        String[] sp = raw.split("\\|", 4);
                        if (sp.length == 4) {
                            int idx = Integer.parseInt(sp[0]);
                            Condition nc = new Condition(sp[1].trim(), sp[2].trim(), sp[3].trim());
                            List<Condition> list = currentList(s);
                            if (idx >= 0 && idx < list.size()) list.set(idx, nc);
                        }
                    }
                } catch (Exception ignored) {}
                Bukkit.getScheduler().runTask(plugin, () -> render(player, s));
            });
            return;
        }

        // 저장
        if (slot == 49) {
            player.closeInventory();
            if (callback != null)
                callback.onReturn(player, s.qid, s.sid, s.start, s.success, s.fail);
            return;
        }

        // 뒤로가기
        if (slot == 45) {
            player.closeInventory();
            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().stage().open(player, s.qid));
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder gh)) return;
        if (gh.id() == null || !gh.id().startsWith("COND_EDIT:")) return;
        e.setCancelled(true);
    }

    private void playSound(Player player, String key) {
        try { plugin.sound().play(player, key); } catch (Throwable ignored) {}
    }

    private List<Condition> convert(Collection<String> src) {
        List<Condition> list = new ArrayList<>();
        if (src != null) for (String s : src) list.add(parseCondition(s));
        return list;
    }

    private List<String> toLore(List<Condition> list) {
        if (list == null || list.isEmpty()) return Arrays.asList("§7(없음)");
        List<String> lore = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            Condition c = list.get(i);
            lore.add("§7#" + i + " §f" + c.getKey() + " " + c.getOperator() + " " + c.getValue());
        }
        return lore;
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
        String qid;
        String sid;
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
