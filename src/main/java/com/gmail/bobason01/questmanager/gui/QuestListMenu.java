package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.stream.Collectors;

/**
 * QuestListMenu
 * - 검색, 정렬, 페이지 이동 지원
 * - 좌클릭: 완료 / 우클릭: 취소
 */
public final class QuestListMenu implements Listener {

    private final QuestManagerPlugin plugin;

    public QuestListMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    /** GUI 열기 */
    public void open(Player p, int page) {
        String title = "§b퀘스트 목록 §7| §f페이지 " + (page + 1);
        Inventory inv = Bukkit.createInventory(new GuiHolder("Q_LIST"), 54, title);
        ((GuiHolder) inv.getHolder()).setInventory(inv);

        fill(inv);
        drawTopBar(p, inv);
        drawBottomBar(inv);
        drawQuests(p, inv, page);

        plugin.gui().putSession(p, "list_page", page);
        plugin.gui().sound(p, "open");
        p.openInventory(inv);
    }

    /** 상단 버튼 (정렬, 검색) */
    private void drawTopBar(Player p, Inventory inv) {
        inv.setItem(8, icon(Material.COMPARATOR, "§f정렬: §e" + (getAsc(p) ? "오름차순" : "내림차순"),
                Collections.singletonList("§7클릭: 정렬 전환")));
        inv.setItem(0, icon(Material.OAK_SIGN, "§f검색", Collections.singletonList("§7클릭: 검색어 입력")));
    }

    /** 하단 버튼 (페이지 컨트롤) */
    private void drawBottomBar(Inventory inv) {
        inv.setItem(45, icon(Material.ARROW, "§f이전 페이지", null));
        inv.setItem(49, icon(Material.NAME_TAG, "§f페이지 입력", Collections.singletonList("§7클릭: 페이지 번호 입력")));
        inv.setItem(53, icon(Material.ARROW, "§f다음 페이지", null));
    }

    /** 퀘스트 목록 표시 */
    private void drawQuests(Player p, Inventory inv, int page) {
        List<QuestDefinition> all = new ArrayList<>(plugin.core().all());
        String q = getSearch(p);
        if (q != null && !q.trim().isEmpty()) {
            String needle = ChatColor.stripColor(q).toLowerCase(Locale.ROOT);
            all = all.stream().filter(d -> {
                String name = ChatColor.stripColor(d.getDisplayName());
                boolean nameHit = name != null && name.toLowerCase(Locale.ROOT).contains(needle);
                boolean loreHit = d.getLore().stream().anyMatch(l ->
                        ChatColor.stripColor(l).toLowerCase(Locale.ROOT).contains(needle));
                return nameHit || loreHit;
            }).collect(Collectors.toList());
        }

        all.sort(Comparator.comparing(QuestDefinition::getDisplayName,
                Comparator.nullsLast(String::compareToIgnoreCase)));
        if (!getAsc(p)) Collections.reverse(all);

        int start = page * 28;
        int end = Math.min(all.size(), start + 28);
        int[] slots = gridSlots();

        for (int s : slots) inv.setItem(s, null);

        int idx = 0;
        for (int i = start; i < end; i++) {
            QuestDefinition d = all.get(i);
            List<String> lore = new ArrayList<>();
            lore.add("§7좌클릭: 완료 시도");
            lore.add("§7우클릭: 퀘스트 취소");
            inv.setItem(slots[idx++], icon(d.getIcon(), "§f" + d.getDisplayName(), lore));
        }
    }

    private boolean getAsc(Player p) {
        Object v = plugin.gui().getSession(p, "list_sort_asc");
        return (v instanceof Boolean b) ? b : true;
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
                10, 11, 12, 13, 14, 15, 16,
                19, 20, 21, 22, 23, 24, 25,
                28, 29, 30, 31, 32, 33, 34,
                37, 38, 39, 40, 41, 42, 43
        };
    }

    private void fill(Inventory inv) {
        ItemStack f = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta im = f.getItemMeta();
        im.setDisplayName(" ");
        f.setItemMeta(im);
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

        Inventory inv = e.getInventory();
        int slot = e.getRawSlot();

        Object obj = plugin.gui().getSession(p, "list_page");
        int page = 0;
        if (obj instanceof Integer i) {
            page = i;
        } else {
            String title = e.getView().getTitle();
            try {
                if (title.contains("페이지")) {
                    String num = title.split("페이지 ")[1];
                    page = Integer.parseInt(ChatColor.stripColor(num)) - 1;
                }
            } catch (Exception ignored) {}
        }

        if (slot == 8) {
            boolean next = !getAsc(p);
            plugin.gui().putSession(p, "list_sort_asc", next);
            inv.setItem(8, icon(Material.COMPARATOR,
                    "§f정렬: §e" + (next ? "오름차순" : "내림차순"),
                    Collections.singletonList("§7클릭: 정렬 전환")));
            drawQuests(p, inv, page);
            plugin.gui().sound(p, "page");
            return;
        }

        if (slot == 0) {
            p.closeInventory();
            ChatInput.get().await(p, "검색어를 입력하세요 (빈칸=초기화)", (pp, text) -> {
                setSearch(pp, text == null ? "" : text.trim());
                Bukkit.getScheduler().runTask(plugin, () -> open(pp, 0));
            });
            return;
        }

        if (slot == 45) {
            int newPage = Math.max(0, page - 1);
            if (newPage == page) {
                p.sendMessage("§7이미 첫 번째 페이지입니다.");
                return;
            }
            plugin.gui().sound(p, "page");
            plugin.gui().putSession(p, "list_page", newPage);
            Bukkit.getScheduler().runTaskLater(plugin, () -> open(p, newPage), 1L);
            return;
        }

        if (slot == 53) {
            int newPage = page + 1;
            plugin.gui().sound(p, "page");
            plugin.gui().putSession(p, "list_page", newPage);
            Bukkit.getScheduler().runTaskLater(plugin, () -> open(p, newPage), 1L);
            return;
        }

        if (slot == 49) {
            p.closeInventory();
            ChatInput.get().await(p, "이동할 페이지 번호를 입력하세요", (pp, text) -> {
                int to = 0;
                try { to = Math.max(0, Integer.parseInt(text.trim()) - 1); } catch (Exception ignored) {}
                final int dest = to;
                Bukkit.getScheduler().runTaskLater(plugin, () -> open(pp, dest), 1L);
            });
            return;
        }

        ItemStack clicked = e.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;
        String name = ChatColor.stripColor(clicked.getItemMeta().getDisplayName());
        QuestDefinition d = plugin.repo().findByName(name);
        if (d == null) return;

        // 좌클릭 = 완료, 우클릭 = 취소
        if (e.getClick().isLeftClick()) {
            if (plugin.core().canCompleteQuest(p, d.getId())) {
                plugin.core().completeQuest(p, d.getId());
                p.sendMessage("§a퀘스트 완료: §f" + d.getDisplayName());
            } else {
                p.sendMessage("§c조건이 충족되지 않아 완료할 수 없습니다.");
            }
            plugin.gui().sound(p, "click");
            return;
        }

        if (e.getClick().isRightClick()) {
            plugin.core().cancelQuest(p, d.getId());
            plugin.gui().sound(p, "cancel");
            p.sendMessage("§7퀘스트 취소: §f" + d.getDisplayName());
            return;
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder gh)) return;
        if (!"Q_LIST".equals(gh.id())) return;
        e.setCancelled(true);
    }

    public void click(Player p, Inventory inv, int slot, ClickType type) {}
}
