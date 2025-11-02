package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public final class LeaderboardMenu {

    private final QuestManagerPlugin plugin;
    private final Map<UUID, Integer> page = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> asc = new ConcurrentHashMap<>();
    private final Map<UUID, Mode> mode = new ConcurrentHashMap<>();
    private final Map<UUID, String> search = new ConcurrentHashMap<>();
    private final Map<UUID, List<OfflinePlayer>> cache = new ConcurrentHashMap<>();

    private enum Mode { POINTS, COMPLETED }

    public LeaderboardMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player p, int pageIndex, boolean reload) {
        UUID u = p.getUniqueId();
        if (reload) cache.remove(u);
        page.put(u, Math.max(0, pageIndex));
        mode.putIfAbsent(u, Mode.POINTS);
        asc.putIfAbsent(u, false);
        buildAsync(p);
    }

    private void buildAsync(Player p) {
        UUID u = p.getUniqueId();
        Mode m = mode.getOrDefault(u, Mode.POINTS);
        boolean ascending = asc.getOrDefault(u, false);
        int pg = page.getOrDefault(u, 0);
        String filter = search.getOrDefault(u, "").toLowerCase(Locale.ROOT);

        CompletableFuture.runAsync(() -> {
            Map<OfflinePlayer, Integer> map = new HashMap<>();
            for (OfflinePlayer off : Bukkit.getOfflinePlayers()) {
                if (!filter.isEmpty() && (off.getName() == null ||
                        !off.getName().toLowerCase(Locale.ROOT).contains(filter))) continue;
                try {
                    int v = (m == Mode.POINTS)
                            ? plugin.core().getPoints(off.getUniqueId())
                            : plugin.core().getCompletedCount(off.getUniqueId());
                    if (v > 0) map.put(off, v);
                } catch (Exception ignored) {}
            }

            Comparator<Map.Entry<OfflinePlayer, Integer>> cmp = Map.Entry.comparingByValue();
            if (!ascending) cmp = cmp.reversed();
            List<OfflinePlayer> sorted = map.entrySet().stream()
                    .sorted(cmp)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());

            Bukkit.getScheduler().runTask(plugin, () -> {
                cache.put(u, sorted);
                int perPage = 15;
                int maxPage = Math.max(1, (int) Math.ceil(sorted.size() / (double) perPage));
                int pgx = Math.max(0, Math.min(pg, maxPage - 1));

                Inventory inv = Bukkit.createInventory(new GuiHolder("LEADER"), 54,
                        (m == Mode.POINTS ? "§b퀘스트 포인트 순위" : "§a완료 횟수 순위")
                                + " §7(Page " + (pgx + 1) + ")");

                fillDecor(inv);

                // 맨 왼쪽 위: 검색 버튼
                inv.setItem(0, icon(Material.OAK_SIGN, "§b검색", List.of("§7검색어: " + (filter.isEmpty() ? "없음" : filter))));

                // 상단 우측: 정렬 버튼
                inv.setItem(8, icon(Material.COMPARATOR, "§b정렬 전환",
                        List.of("§7현재: §f" + (ascending ? "오름차순" : "내림차순"))));

                // 하단: 페이지 및 돌아가기
                inv.setItem(45, icon(Material.ARROW, "§e이전 페이지", null));
                inv.setItem(49, icon(Material.BARRIER, "§e돌아가기", List.of("§7퀘스트 목록으로 돌아가기")));
                inv.setItem(53, icon(Material.ARROW, "§e다음 페이지", null));

                int start = pgx * perPage;
                int end = Math.min(start + perPage, sorted.size());
                List<OfflinePlayer> display = sorted.subList(start, end);
                int[] slots = {10, 11, 12, 13, 14, 19, 20, 21, 22, 23, 28, 29, 30, 31, 32};
                for (int i = 0; i < display.size() && i < slots.length; i++) {
                    inv.setItem(slots[i], buildPlayerIcon(display.get(i), i + 1 + start, m));
                }

                p.openInventory(inv);
            });
        }, plugin.io());
    }

    public void click(Player p, Inventory inv, int slot) {
        UUID u = p.getUniqueId();
        switch (slot) {
            case 0 -> { // 검색 버튼 (맨 왼쪽 위)
                plugin.sound().play(p, "click_generic");
                p.closeInventory();
                Bukkit.getScheduler().runTaskLater(plugin, () ->
                        plugin.chat().await(p, "§e검색할 플레이어 이름을 입력하세요:", input -> {
                            String q = input == null ? "" : input.trim();
                            search.put(u, q);
                            Bukkit.getScheduler().runTask(plugin, () -> open(p, 0, true));
                        }), 2L);
            }
            case 8 -> { // 정렬 전환
                boolean newAsc = !asc.getOrDefault(u, false);
                asc.put(u, newAsc);
                plugin.sound().play(p, "click_toggle");
                cache.remove(u);
                open(p, page.getOrDefault(u, 0), true);
            }
            case 45 -> open(p, page.getOrDefault(u, 0) - 1, true);
            case 49 -> plugin.gui().openMain(p); // 돌아가기 버튼
            case 53 -> open(p, page.getOrDefault(u, 0) + 1, true);
        }
    }

    private ItemStack buildPlayerIcon(OfflinePlayer op, int rank, Mode mode) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta im = head.getItemMeta();
        im.setDisplayName("§f#" + rank + " §e" + (op.getName() == null ? "Unknown" : op.getName()));
        int value = (mode == Mode.POINTS)
                ? plugin.core().getPoints(op.getUniqueId())
                : plugin.core().getCompletedCount(op.getUniqueId());
        im.setLore(List.of("§7" + (mode == Mode.POINTS ? "퀘스트 포인트: " : "완료 횟수: ") + value));
        im.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        head.setItemMeta(im);
        return head;
    }

    private void fillDecor(Inventory inv) {
        ItemStack glass = icon(Material.GRAY_STAINED_GLASS_PANE, " ", null);
        for (int i = 0; i < 9; i++) inv.setItem(i, glass);
        for (int i = 45; i < 54; i++) if (inv.getItem(i) == null) inv.setItem(i, glass);
    }

    private ItemStack icon(Material m, String n, List<String> lore) {
        ItemStack i = new ItemStack(m);
        ItemMeta meta = i.getItemMeta();
        meta.setDisplayName(n);
        if (lore != null) meta.setLore(lore);
        i.setItemMeta(meta);
        return i;
    }
}
