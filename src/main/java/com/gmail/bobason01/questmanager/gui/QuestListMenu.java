package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.stream.Collectors;

public final class QuestListMenu implements Listener {

    private final QuestManagerPlugin plugin;

    public QuestListMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void open(Player p, int page) {
        String title = "§b퀘스트 목록 §7| §f페이지 " + (page + 1);
        Inventory inv = Bukkit.createInventory(new GuiHolder("Q_LIST"), 54, title);
        ((GuiHolder)inv.getHolder()).setInventory(inv);

        fill(inv);

        // 상단 오른쪽 정렬 토글
        inv.setItem(8, icon(Material.COMPARATOR, "§f정렬: §e" + (getAsc(p) ? "오름차순" : "내림차순"),
                List.of("§7클릭: 정렬 전환")));

        // 검색 버튼(닫고 채팅 입력 받기)
        inv.setItem(7, icon(Material.OAK_SIGN, "§f검색", List.of("§7클릭: 검색어 입력")));

        // 페이지 컨트롤 하단
        inv.setItem(45, icon(Material.ARROW, "§f이전 페이지", null));
        inv.setItem(49, icon(Material.NAME_TAG, "§f페이지 입력", List.of("§7클릭: 페이지 번호 입력")));
        inv.setItem(53, icon(Material.ARROW, "§f다음 페이지", null));

        // 퀘스트 목록 채우기
        List<QuestDefinition> all = new ArrayList<>(plugin.core().all());
        String q = getSearch(p);
        if (q != null && !q.isBlank()) {
            String needle = ChatColor.stripColor(q).toLowerCase(Locale.ROOT);
            all = all.stream().filter(d -> {
                String n = ChatColor.stripColor(d.getDisplayName());
                boolean nameHit = n != null && n.toLowerCase(Locale.ROOT).contains(needle);
                boolean loreHit = d.getLore().stream().anyMatch(l -> ChatColor.stripColor(l).toLowerCase(Locale.ROOT).contains(needle));
                return nameHit || loreHit;
            }).collect(Collectors.toList());
        }

        all.sort(Comparator.comparing(QuestDefinition::getDisplayName, Comparator.nullsLast(String::compareToIgnoreCase)));
        if (!getAsc(p)) Collections.reverse(all);

        int start = page * 28;
        int end = Math.min(all.size(), start + 28);
        if (start >= all.size() && page > 0) { open(p, page - 1); return; }

        int[] slots = gridSlots();
        int idx = 0;
        for (int i = start; i < end; i++) {
            QuestDefinition d = all.get(i);
            List<String> lore = new ArrayList<>(d.getLore());
            lore.add(" ");
            lore.add("§7좌클릭: 상세 보기");
            ItemStack it = icon(d.getIcon(), "§f" + d.getDisplayName(), lore);
            inv.setItem(slots[idx++], it);
        }

        plugin.gui().putSession(p, "list_page", page);
        plugin.gui().sound(p, "open");
        p.openInventory(inv);
    }

    private boolean getAsc(Player p) {
        Object v = plugin.gui().getSession(p, "list_sort_asc");
        if (v instanceof Boolean b) return b;
        plugin.gui().putSession(p, "list_sort_asc", true);
        return true;
    }

    private String getSearch(Player p) {
        Object v = plugin.gui().getSession(p, "list_search");
        return v == null ? "" : v.toString();
    }

    private void setSearch(Player p, String q) {
        plugin.gui().putSession(p, "list_search", q == null ? "" : q);
    }

    private int[] gridSlots() {
        return new int[]{
                10,11,12,13,14,15,16,
                19,20,21,22,23,24,25,
                28,29,30,31,32,33,34,
                37,38,39,40,41,42,43
        };
    }

    private void fill(Inventory inv) {
        ItemStack f = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta im = f.getItemMeta(); im.setDisplayName(" "); f.setItemMeta(im);
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, f);
    }

    private ItemStack icon(Material m, String name, List<String> lore) {
        ItemStack it = new ItemStack(m == null ? Material.BOOK : m);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName(name);
        if (lore != null) im.setLore(lore);
        it.setItemMeta(im);
        return it;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder gh)) return;
        if (!"Q_LIST".equals(gh.id())) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        int slot = e.getRawSlot();

        Integer pageObj = (Integer) plugin.gui().getSession(p, "list_page");
        int page = pageObj == null ? 0 : pageObj;

        if (slot == 8) { // 정렬 토글
            boolean now = !getAsc(p);
            plugin.gui().putSession(p, "list_sort_asc", now);
            open(p, page);
            plugin.gui().sound(p, "page");
            return;
        }
        if (slot == 7) { // 검색
            p.closeInventory();
            StageEditListener.ChatInput.await(plugin, p, "검색어를 입력하세요 (빈칸=초기화)", (pp, text) -> {
                setSearch(pp, text == null ? "" : text.trim());
                Bukkit.getScheduler().runTask(plugin, () -> open(pp, 0));
            });
            return;
        }
        if (slot == 45) { // 이전
            if (page > 0) open(p, page - 1);
            plugin.gui().sound(p, "page");
            return;
        }
        if (slot == 53) { // 다음
            open(p, page + 1);
            plugin.gui().sound(p, "page");
            return;
        }
        if (slot == 49) { // 페이지 입력
            p.closeInventory();
            StageEditListener.ChatInput.await(plugin, p, "이동할 페이지 번호를 입력하세요", (pp, text) -> {
                int to = 0;
                try { to = Math.max(0, Integer.parseInt(text) - 1); } catch (Exception ignored) {}
                final int dest = to;
                Bukkit.getScheduler().runTask(plugin, () -> open(pp, dest));
            });
            return;
        }

        // 퀘스트 선택
        ItemStack clicked = e.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;
        String name = ChatColor.stripColor(clicked.getItemMeta().getDisplayName());
        QuestDefinition d = plugin.repo().findByName(name);
        if (d == null) return;

        // 플레이어 GUI에서는 상세 보기만 (에디터 열지 않음)
        plugin.gui().sound(p, "open");
        // 여기선 그냥 퀘스트 설명만 보여주고 끝. 필요 시 플레이어용 상세 GUI 연결 가능.
        p.sendMessage("§b[" + d.getDisplayName() + "] §7스테이지 수: §f" + d.getStages().size());
        p.sendMessage("§7로어: §f" + String.join(", ", d.getLore()));
    }

    @EventHandler public void onDrag(InventoryDragEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder gh)) return;
        if (!"Q_LIST".equals(gh.id())) return;
        e.setCancelled(true);
    }
    public void click(Player p, Inventory inv, int slot, ClickType type) {
        // 클릭은 onClick에서 다 처리되므로 여기선 단순 재호출만 허용
        InventoryClickEvent dummy = null;
    }
}
