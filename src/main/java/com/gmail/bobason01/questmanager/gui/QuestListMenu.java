package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import com.gmail.bobason01.questmanager.core.quest.QuestProgress;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public final class QuestListMenu {

    private final QuestManagerPlugin plugin;
    private final Map<UUID, Integer> page = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> asc = new ConcurrentHashMap<>();
    private final Map<UUID, String> query = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> showPublic = new ConcurrentHashMap<>();
    private final Map<UUID, List<QuestDefinition>> cache = new ConcurrentHashMap<>();

    public QuestListMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player p, int pageIndex) {
        open(p, pageIndex, query.getOrDefault(p.getUniqueId(), ""), asc.getOrDefault(p.getUniqueId(), true));
    }

    public void open(Player p, int pageIndex, String filter, boolean ascending) {
        UUID u = p.getUniqueId();
        page.put(u, Math.max(0, pageIndex));
        query.put(u, filter);
        asc.put(u, ascending);
        showPublic.putIfAbsent(u, false);
        buildAsync(p);
    }

    private void buildAsync(Player p) {
        UUID u = p.getUniqueId();
        int pageIndex = page.getOrDefault(u, 0);
        boolean ascending = asc.getOrDefault(u, true);
        boolean onlyPublic = showPublic.getOrDefault(u, false);
        String filter = query.getOrDefault(u, "").toLowerCase(Locale.ROOT);

        CompletableFuture.supplyAsync(() -> {
            List<QuestDefinition> all = new ArrayList<>(plugin.repo().all());
            if (onlyPublic)
                all = all.stream()
                        .filter(q -> q.getName() != null && q.getName().toLowerCase(Locale.ROOT).contains("public"))
                        .collect(Collectors.toCollection(ArrayList::new));
            if (!filter.isEmpty())
                all = all.stream()
                        .filter(q -> q.getName() != null && q.getName().toLowerCase(Locale.ROOT).contains(filter))
                        .collect(Collectors.toCollection(ArrayList::new));
            all.sort(Comparator.comparing(QuestDefinition::getId, Comparator.nullsLast(String::compareToIgnoreCase)));
            if (!ascending) Collections.reverse(all);
            return all;
        }, plugin.io()).thenAcceptAsync(list -> {
            cache.put(u, list);
            int perPage = 21;
            int maxPage = Math.max(1, (int) Math.ceil(list.size() / (double) perPage));
            int pg = Math.max(0, Math.min(pageIndex, maxPage - 1));
            page.put(u, pg);

            Inventory inv = Bukkit.createInventory(new GuiHolder("QUEST_LIST"), 54,
                    "§b퀘스트 목록 §7(Page " + (pg + 1) + ")");

            fillDecor(inv);
            inv.setItem(8, icon(Material.COMPARATOR, "§b정렬 전환", List.of("§7현재: §f" + (ascending ? "오름차순" : "내림차순"))));

            int[] slots = {10, 11, 12, 13, 14, 15, 16,
                    19, 20, 21, 22, 23, 24, 25,
                    28, 29, 30, 31, 32, 33, 34};
            int start = pg * perPage;
            int end = Math.min(start + perPage, list.size());
            List<QuestDefinition> display = list.subList(start, end);

            for (int i = 0; i < display.size() && i < slots.length; i++)
                inv.setItem(slots[i], buildQuestIcon(p, display.get(i)));

            placeControls(inv, p, pg, maxPage, onlyPublic, ascending, filter);

            Bukkit.getScheduler().runTask(plugin, () -> {
                p.openInventory(inv);
                plugin.sound().play(p, "open");
            });
        }, r -> Bukkit.getScheduler().runTask(plugin, r));
    }

    private void placeControls(Inventory inv, Player p, int pg, int maxPage, boolean onlyPublic, boolean asc, String filter) {
        inv.setItem(45, icon(Material.ARROW, "§e이전 페이지", List.of("§7" + (pg + 1) + " / " + maxPage)));
        inv.setItem(47, icon(Material.NETHER_STAR, "§a리더보드", List.of("§7리더보드 보기")));
        inv.setItem(48, icon(Material.OAK_SIGN, "§b검색", List.of("§7검색어: §f" + (filter.isEmpty() ? "없음" : filter))));
        inv.setItem(49, icon(Material.CHEST, "§e공개 퀘스트 보기", List.of("§7현재: §f" + (onlyPublic ? "공개" : "전체"))));
        inv.setItem(53, icon(Material.ARROW, "§e다음 페이지", List.of("§7" + (pg + 1) + " / " + maxPage)));
    }

    public void click(Player p, Inventory inv, int slot, ClickType type) {
        UUID u = p.getUniqueId();
        switch (slot) {
            case 8 -> {
                asc.put(u, !asc.getOrDefault(u, true));
                plugin.sound().play(p, "click_toggle");
                open(p, 0, query.getOrDefault(u, ""), asc.get(u));
            }
            case 45 -> open(p, page.getOrDefault(u, 0) - 1);
            case 47 -> plugin.gui().openLeaderboard(p);
            case 48 -> {
                plugin.sound().play(p, "click_generic");
                p.closeInventory();
                // GUI 재오픈 예약 삭제 → 입력 완료 후에만 실행
                plugin.chat().await(p, "§e검색할 퀘스트 이름을 입력하세요 (취소하려면 ESC):", input -> {
                    String q = input == null ? "" : input.trim();
                    query.put(u, q);
                    Bukkit.getScheduler().runTask(plugin, () -> open(p, 0, q, asc.getOrDefault(u, true)));
                });
            }
            case 49 -> {
                showPublic.put(u, !showPublic.getOrDefault(u, false));
                open(p, 0, query.getOrDefault(u, ""), asc.getOrDefault(u, true));
            }
            case 53 -> open(p, page.getOrDefault(u, 0) + 1);
        }
    }

    private ItemStack buildQuestIcon(Player p, QuestDefinition def) {
        QuestProgress progress = plugin.core().getProgress(p, def.getId());
        boolean completed = progress != null && progress.isCompleted();
        Material mat = def.getIcon() == null ? Material.BOOK : def.getIcon();

        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName((completed ? "§a" : "§f") + def.getDisplayName());
        List<String> lore = new ArrayList<>(def.getLore());
        if (lore.isEmpty()) lore.add("§7설명 없음");
        lore.add("");
        lore.add("§7상태: " + (completed ? "§a완료됨" : "§e진행 중"));
        meta.setLore(lore);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        item.setItemMeta(meta);
        return item;
    }

    private void fillDecor(Inventory inv) {
        ItemStack glass = icon(Material.GRAY_STAINED_GLASS_PANE, " ", null);
        for (int i = 0; i < 9; i++) inv.setItem(i, glass);
        for (int i = 45; i < 54; i++) if (inv.getItem(i) == null) inv.setItem(i, glass);
    }

    private ItemStack icon(Material mat, String name, List<String> lore) {
        ItemStack i = new ItemStack(mat);
        ItemMeta meta = i.getItemMeta();
        meta.setDisplayName(name);
        if (lore != null && !lore.isEmpty()) meta.setLore(lore);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        i.setItemMeta(meta);
        return i;
    }
}
