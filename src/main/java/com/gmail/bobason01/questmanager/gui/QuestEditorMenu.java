package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.stream.Collectors;

public final class QuestEditorMenu implements Listener {

    private final QuestManagerPlugin plugin;

    public QuestEditorMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void open(Player p, int page) {
        String title = "§8Quest Editor §7| §f페이지 " + (page + 1);
        Inventory inv = Bukkit.createInventory(new GuiHolder("Q_EDITOR"), 54, title);
        ((GuiHolder) inv.getHolder()).setInventory(inv);

        fill(inv);

        inv.setItem(8, icon(Material.COMPARATOR, "§f정렬: §e" + (isAsc(p) ? "오름차순" : "내림차순"),
                List.of("§7클릭: 정렬 전환")));
        inv.setItem(7, icon(Material.OAK_SIGN, "§f검색", List.of("§7클릭: 검색어 입력 (취소: cancel/취소)")));

        inv.setItem(45, icon(Material.ARROW, "§f이전 페이지", null));
        inv.setItem(49, icon(Material.NAME_TAG, "§f페이지 입력", List.of("§7클릭: 페이지 번호 입력")));
        inv.setItem(53, icon(Material.ARROW, "§f다음 페이지", null));

        List<QuestDefinition> all = new ArrayList<>(plugin.core().all());
        String q = getSearch(p);
        if (q != null && !q.trim().isEmpty()) {
            String needle = ChatColor.stripColor(q).toLowerCase(Locale.ROOT);
            all = all.stream().filter(d -> {
                String n = ChatColor.stripColor(d.getDisplayName());
                boolean nameHit = n != null && n.toLowerCase(Locale.ROOT).contains(needle);
                boolean idHit = d.getId() != null && d.getId().toLowerCase(Locale.ROOT).contains(needle);
                boolean loreHit = d.getLore().stream().anyMatch(l ->
                        ChatColor.stripColor(l).toLowerCase(Locale.ROOT).contains(needle));
                return nameHit || idHit || loreHit;
            }).collect(Collectors.toList());
        }

        all.sort(Comparator.comparing(QuestDefinition::getDisplayName,
                Comparator.nullsLast(String::compareToIgnoreCase)));
        if (!isAsc(p)) Collections.reverse(all);

        int pageIndex = Math.max(0, page);
        int start = pageIndex * 28;
        int end = Math.min(all.size(), start + 28);
        if (start >= all.size() && pageIndex > 0) {
            open(p, pageIndex - 1);
            return;
        }

        int[] slots = gridSlots();
        int idx = 0;
        for (int i = start; i < end; i++) {
            QuestDefinition d = all.get(i);
            inv.setItem(slots[idx++], questIcon(d));
        }

        plugin.gui().putSession(p, "editor_page", pageIndex);
        plugin.gui().sound(p, "open");
        p.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder gh)) return;
        if (!"Q_EDITOR".equals(gh.id())) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        int slot = e.getRawSlot();

        Integer pageObj = (Integer) plugin.gui().getSession(p, "editor_page");
        int page = pageObj == null ? 0 : pageObj;

        // 정렬
        if (slot == 8) {
            setAsc(p, !isAsc(p));
            open(p, page);
            plugin.gui().sound(p, "page");
            return;
        }

        // 검색
        if (slot == 7) {
            p.closeInventory();
            ChatInput.get().request(p, "검색어를 입력하세요 (취소: cancel/취소)",
                    msg -> {
                        if (msg == null || msg.equalsIgnoreCase("cancel") || msg.equals("취소")) {
                            setSearch(p, "");
                        } else {
                            setSearch(p, msg.trim());
                        }
                        Bukkit.getScheduler().runTask(plugin, () -> open(p, 0));
                    },
                    () -> Bukkit.getScheduler().runTask(plugin, () -> open(p, 0))
            );
            return;
        }

        // 이전 페이지
        if (slot == 45) {
            if (page > 0) open(p, page - 1);
            plugin.gui().sound(p, "page");
            return;
        }

        // 다음 페이지
        if (slot == 53) {
            open(p, page + 1);
            plugin.gui().sound(p, "page");
            return;
        }

        // 페이지 입력
        if (slot == 49) {
            p.closeInventory();
            ChatInput.get().request(p, "이동할 페이지 번호를 입력하세요 (취소: cancel/취소)",
                    msg -> {
                        int to = 0;
                        try {
                            to = Math.max(0, Integer.parseInt(msg.trim()) - 1);
                        } catch (Exception ignored) {}
                        final int dest = to;
                        Bukkit.getScheduler().runTask(plugin, () -> open(p, dest));
                    },
                    () -> Bukkit.getScheduler().runTask(plugin, () -> open(p, page))
            );
            return;
        }

        // 퀘스트 아이콘 클릭
        ItemStack clicked = e.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;
        String disp = ChatColor.stripColor(clicked.getItemMeta().getDisplayName());
        if (disp == null || disp.trim().isEmpty()) return;

        String questId = extractIdFromDisplay(disp);
        if (questId == null || questId.trim().isEmpty()) {
            QuestDefinition fallback = plugin.repo().findByName(disp);
            questId = fallback == null ? null : fallback.getId();
        }
        if (questId == null) return;

        // 삭제
        if (e.getClick().isRightClick()) {
            final String qid = questId;
            plugin.gui().confirm().open(p, "§c퀘스트 삭제: " + qid + " ?", new ConfirmMenu.Handler() {
                @Override
                public void onYes(Player pp) {
                    try {
                        File dataDir = plugin.getDataFolder();
                        File src = new File(new File(dataDir, "quests"), qid + ".yml");
                        File trDir = new File(new File(dataDir, "trash/quests/" + qid), "");
                        if (!trDir.exists()) trDir.mkdirs();
                        File dst = unique(trDir, "quest", "yml");
                        if (src.exists()) Files.move(src.toPath(), dst.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    } catch (Exception ignored) {}
                    plugin.repo().delete(qid);
                    Bukkit.getScheduler().runTask(plugin, () -> open(pp, page));
                }
                @Override
                public void onNo(Player pp) {
                    Bukkit.getScheduler().runTask(plugin, () -> open(pp, page));
                }
            });
            return;
        }

        // 편집
        if (e.getClick().isLeftClick()) {
            final String qid = questId;
            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().edit().open(p, qid));
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder gh)) return;
        if (!"Q_EDITOR".equals(gh.id())) return;
        e.setCancelled(true);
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

    private ItemStack questIcon(QuestDefinition def) {
        Material mat = def.getIcon() == null ? Material.BOOK : def.getIcon();
        ItemStack is = new ItemStack(mat);
        ItemMeta im = is.getItemMeta();
        im.setDisplayName("§f" + safe(def.getDisplayName()) + " §7(" + def.getId() + ")");
        List<String> lore = new ArrayList<>();
        lore.addAll(def.getLore().isEmpty() ? List.of("§7설명 없음") : def.getLore());
        lore.add(" ");
        lore.add("§8ID: §f" + def.getId());
        lore.add("§7좌클릭: 편집 / §c우클릭: 삭제");
        im.setLore(lore);
        if (def.getModelData() > 0) try {
            im.setCustomModelData(def.getModelData());
        } catch (Throwable ignored) {}
        is.setItemMeta(im);
        return is;
    }

    private String safe(String s) { return s == null ? "" : s; }

    private boolean isAsc(Player p) {
        Object v = plugin.gui().getSession(p, "editor_sort_asc");
        if (v instanceof Boolean b) return b;
        plugin.gui().putSession(p, "editor_sort_asc", true);
        return true;
    }

    private void setAsc(Player p, boolean asc) {
        plugin.gui().putSession(p, "editor_sort_asc", asc);
    }

    private String getSearch(Player p) {
        Object v = plugin.gui().getSession(p, "editor_search");
        return v == null ? "" : v.toString();
    }

    private void setSearch(Player p, String q) {
        plugin.gui().putSession(p, "editor_search", q == null ? "" : q);
    }

    private int[] gridSlots() {
        return new int[]{
                10, 11, 12, 13, 14, 15, 16,
                19, 20, 21, 22, 23, 24, 25,
                28, 29, 30, 31, 32, 33, 34,
                37, 38, 39, 40, 41, 42, 43
        };
    }

    private String extractIdFromDisplay(String disp) {
        int s = disp.lastIndexOf('(');
        int e = disp.lastIndexOf(')');
        if (s == -1 || e == -1 || e <= s) return null;
        return disp.substring(s + 1, e).trim().toLowerCase(Locale.ROOT);
    }

    private File unique(File dir, String base, String ext) {
        int i = 0;
        while (true) {
            File f = new File(dir, base + (i == 0 ? "" : "(" + i + ")") + "." + ext);
            if (!f.exists()) return f;
            i++;
        }
    }
}
