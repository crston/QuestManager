package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import com.gmail.bobason01.questmanager.core.quest.QuestProgress;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public final class QuestManagerMainMenu {

    private final QuestManagerPlugin plugin;
    private final Map<UUID, Integer> page = new HashMap<>();
    private final Map<UUID, String> query = new HashMap<>();
    private final Map<UUID, Boolean> sortAsc = new HashMap<>();
    private final Map<UUID, List<QuestDefinition>> cache = new HashMap<>();
    private final boolean decor;

    public QuestManagerMainMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        this.decor = plugin.getConfig().getBoolean("gui.decor.enabled", true);
    }

    public void open(Player p, int pageIndex) {
        page.put(p.getUniqueId(), Math.max(0, pageIndex));
        String q = query.getOrDefault(p.getUniqueId(), "");
        buildAsync(p, q, pageIndex);
    }

    public void reopen(Player p) {
        open(p, page.getOrDefault(p.getUniqueId(), 0));
    }

    public void search(Player p) {
        p.closeInventory();
        plugin.chat().await(p, "§a검색어를 입력하세요:", input -> Bukkit.getScheduler().runTask(plugin, () -> {
            query.put(p.getUniqueId(), input == null ? "" : input.trim());
            open(p, 0);
        }));
    }

    private void toggleSort(Player p) {
        sortAsc.put(p.getUniqueId(), !sortAsc.getOrDefault(p.getUniqueId(), true));
        reopen(p);
    }

    public void click(Player p, Inventory inv, int slot, ClickType type) {
        if (!(inv.getHolder() instanceof GuiHolder holder)) return;
        if (!"QM_MAIN".equalsIgnoreCase(holder.id())) return;

        switch (slot) {
            case 36 -> {
                plugin.sound().play(p, "navigate");
                open(p, getPage(p) - 1);
                return;
            }
            case 38 -> {
                plugin.sound().play(p, "click_generic");
                search(p);
                return;
            }
            case 40 -> {
                plugin.sound().play(p, "click_generic");
                toggleSort(p);
                return;
            }
            case 42 -> {
                plugin.sound().play(p, "navigate");
                Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().openLeaderboard(p, 0, null, true));
                return;
            }
            case 44 -> {
                plugin.sound().play(p, "navigate");
                open(p, getPage(p) + 1);
                return;
            }
            case 53 -> {
                plugin.sound().play(p, "close");
                p.closeInventory();
                return;
            }
        }

        ItemStack it = inv.getItem(slot);
        if (it == null || it.getType() == Material.AIR) return;

        String raw = it.getItemMeta() != null ? it.getItemMeta().getDisplayName() : null;
        String name = raw == null ? "" : ChatColor.stripColor(raw);
        List<QuestDefinition> list = cache.getOrDefault(p.getUniqueId(), Collections.emptyList());
        QuestDefinition target = null;

        for (QuestDefinition d : list) {
            String dn = d.getName() == null ? d.getId() : d.getName();
            if (ChatColor.stripColor(dn).equalsIgnoreCase(name)) {
                target = d;
                break;
            }
        }
        if (target == null) return;

        if (type.isRightClick()) {
            plugin.sound().play(p, "click_cancel");
            final String questId = target.getId();
            p.closeInventory();
            plugin.chat().awaitConfirm(p, "§c퀘스트 §f" + questId + "§c 을(를) 취소할까요? (yes/no)",
                    () -> Bukkit.getScheduler().runTask(plugin, () -> {
                        try {
                            p.performCommand("questmanager cancel " + questId);
                        } finally {
                            open(p, getPage(p));
                        }
                    }),
                    () -> Bukkit.getScheduler().runTask(plugin, () -> open(p, getPage(p))));
            return;
        }

        plugin.sound().play(p, "click_generic");
        QuestDefinition finalTarget = target;
        Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().edit().open(p, finalTarget.getId()));
    }

    private void buildAsync(Player p, String q, int pageIndex) {
        UUID u = p.getUniqueId();

        CompletableFuture.supplyAsync(() -> {
            List<QuestDefinition> all = new ArrayList<>(plugin.repo().all());
            String qq = q == null ? "" : ChatColor.stripColor(q).toLowerCase(Locale.ROOT);

            if (!qq.isEmpty()) {
                all = all.stream().filter(d -> {
                    String n = safe(d.getName()).toLowerCase(Locale.ROOT);
                    if (n.contains(qq)) return true;
                    for (String line : d.getLore()) {
                        if (ChatColor.stripColor(safe(line)).toLowerCase(Locale.ROOT).contains(qq)) return true;
                    }
                    return false;
                }).collect(Collectors.toList());
            }

            boolean ascending = sortAsc.getOrDefault(u, true);
            List<QuestDefinition> active = new ArrayList<>();
            List<QuestDefinition> others = new ArrayList<>();

            for (QuestDefinition d : all) {
                QuestProgress qp = plugin.core().getProgress(p, d.getId());
                if (qp != null && qp.getProgress() > 0) active.add(d);
                else others.add(d);
            }

            Comparator<QuestDefinition> cmp = Comparator.comparing(a -> safe(a.getName()).toLowerCase(Locale.ROOT));
            if (!ascending) cmp = cmp.reversed();

            active.sort(cmp);
            others.sort(cmp);

            List<QuestDefinition> finalList = new ArrayList<>(active);
            finalList.addAll(others);
            return finalList;
        }, plugin.io()).whenCompleteAsync((list, err) -> {
            if (err != null) {
                p.sendMessage("§cGUI 생성 실패");
                return;
            }
            cache.put(u, list);
            int per = 27;
            int maxPage = Math.max(1, (int) Math.ceil(list.size() / (double) per));
            int pg = Math.max(0, Math.min(pageIndex, maxPage - 1));
            page.put(u, pg);

            Inventory inv = Bukkit.createInventory(new GuiHolder("QM_MAIN"), 54, "§b퀘스트 목록");
            if (decor) fillDecor(inv);

            placeNav(inv, pg, maxPage, q, sortAsc.getOrDefault(u, true));

            int start = pg * per;
            int end = Math.min(start + per, list.size());
            int s = 9;

            for (int i = start; i < end; i++) {
                QuestDefinition d = list.get(i);
                inv.setItem(s++, iconQuest(d, p));
                if ((s % 9) == 0) s += 0;
            }

            p.openInventory(inv);
            plugin.sound().play(p, "open");
        }, r -> Bukkit.getScheduler().runTask(plugin, r));
    }

    private void placeNav(Inventory inv, int pg, int maxPage, String q, boolean asc) {
        inv.setItem(36, icon(Material.ARROW, "§e이전 페이지", List.of("§7" + (pg + 1) + " / " + maxPage)));
        inv.setItem(38, icon(Material.NETHER_STAR, "§b검색", List.of("§7현재 검색어: §f" + (q == null || q.isEmpty() ? "없음" : q))));
        inv.setItem(40, icon(Material.CLOCK, "§b정렬", List.of("§7현재: §f" + (asc ? "오름차순" : "내림차순"))));
        inv.setItem(42, icon(Material.LIME_DYE, "§a리더보드", List.of("§7클릭하여 열기")));
        inv.setItem(44, icon(Material.ARROW, "§e다음 페이지", List.of("§7" + (pg + 1) + " / " + maxPage)));
        inv.setItem(53, icon(Material.BARRIER, "§c닫기", null));
    }

    private ItemStack iconQuest(QuestDefinition def, Player p) {
        Material m = def.getIcon() == null ? Material.BOOK : def.getIcon();
        String name = safe(def.getName());
        List<String> lore = new ArrayList<>();
        lore.addAll(def.getLore().isEmpty() ? List.of("§7설명 없음") : def.getLore().stream()
                .map(s -> s.startsWith("§") ? s : "§7" + s).collect(Collectors.toList()));
        lore.add(" ");
        lore.add("§8ID: §f" + def.getId());
        lore.add("§8우클릭: §c취소 요청");
        ItemStack is = new ItemStack(m);
        ItemMeta im = is.getItemMeta();
        im.setDisplayName("§f" + name);
        im.setLore(lore);
        im.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_DYE);
        if (def.getModelData() > 0) im.setCustomModelData(def.getModelData());
        is.setItemMeta(im);
        return is;
    }

    private ItemStack icon(Material mat, String name, List<String> lore) {
        ItemStack is = new ItemStack(mat);
        ItemMeta im = is.getItemMeta();
        im.setDisplayName(name);
        if (lore != null && !lore.isEmpty()) im.setLore(lore);
        im.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_DYE);
        is.setItemMeta(im);
        return is;
    }

    private void fillDecor(Inventory inv) {
        ItemStack glass = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta im = glass.getItemMeta();
        im.setDisplayName(" ");
        glass.setItemMeta(im);
        for (int i = 0; i < 9; i++) if (inv.getItem(i) == null) inv.setItem(i, glass);
        for (int i = 45; i < 54; i++) if (inv.getItem(i) == null) inv.setItem(i, glass);
        for (int i = 27; i < 36; i++) if (inv.getItem(i) == null) inv.setItem(i, glass);
    }

    private int getPage(Player p) {
        return page.getOrDefault(p.getUniqueId(), 0);
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}
