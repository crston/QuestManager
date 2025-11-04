package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.progress.QuestProgress;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * LeaderboardMenu
 * - 주간 퀘스트 완료 순위 표시 GUI
 * - 완료 퀘스트 수 기준 정렬
 */
public final class LeaderboardMenu {

    private final QuestManagerPlugin plugin;
    private final Map<UUID, Boolean> sortAscending = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> pageCache = new ConcurrentHashMap<>();

    public LeaderboardMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player p, int page) {
        pageCache.put(p.getUniqueId(), page);
        boolean ascending = sortAscending.getOrDefault(p.getUniqueId(), false);

        CompletableFuture
                .supplyAsync(() -> getSortedList(ascending))
                .thenAccept(list -> Bukkit.getScheduler().runTask(plugin, () -> render(p, list, page, ascending)));
    }

    private void render(Player p, List<OfflinePlayer> list, int page, boolean ascending) {
        int totalPages = Math.max(1, (int) Math.ceil(list.size() / 28.0));
        int start = Math.max(0, page) * 28;
        int end = Math.min(start + 28, list.size());

        Inventory inv = Bukkit.createInventory(new GuiHolder("LEADERBOARD"),
                54, "§6퀘스트 리더보드 §7(" + (page + 1) + "/" + totalPages + ")");

        // 장식 채우기
        try {
            plugin.gui().fill(inv, plugin.gui().getStatic("decor.disabled"));
        } catch (Throwable ignored) {}

        int slot = 10;
        for (int i = start; i < end; i++, slot++) {
            if (slot % 9 == 8) slot += 2;
            OfflinePlayer target = list.get(i);
            int rank = i + 1;
            inv.setItem(slot, createRankItem(target, rank));
        }

        inv.setItem(45, controlItem("§c◀ 이전", "prev"));
        inv.setItem(49, controlItem(ascending ? "§b정렬: 오름차순" : "§b정렬: 내림차순", ascending ? "sort_desc" : "sort_asc"));
        inv.setItem(53, controlItem("§a다음 ▶", "next"));

        p.openInventory(inv);
        plugin.sound().play(p, "open");
    }

    public void click(Player p, Inventory inv, int slot) {
        UUID id = p.getUniqueId();
        int page = pageCache.getOrDefault(id, 0);
        boolean asc = sortAscending.getOrDefault(id, false);

        if (slot == 45) { if (page > 0) open(p, page - 1); return; }
        if (slot == 49) { sortAscending.put(id, !asc); open(p, 0); return; }
        if (slot == 53) { open(p, page + 1); return; }
    }

    private List<OfflinePlayer> getSortedList(boolean ascending) {
        List<OfflinePlayer> list = Arrays.asList(Bukkit.getOfflinePlayers());
        list.sort(Comparator.comparingInt(this::getCompletedCount));
        if (!ascending) Collections.reverse(list);
        return list;
    }

    private int getCompletedCount(OfflinePlayer player) {
        List<QuestProgress> progressList = plugin.progress().list(player.getUniqueId());
        int count = 0;
        for (QuestProgress qp : progressList) if (qp.isCompleted()) count++;
        return count;
    }

    private ItemStack createRankItem(OfflinePlayer target, int rank) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§e#" + rank + " §f" + (target.getName() == null ? "Unknown" : target.getName()));
        List<String> lore = new ArrayList<>();
        lore.add("§7완료한 퀘스트 수: §a" + getCompletedCount(target));
        lore.add("§7UUID: " + target.getUniqueId());
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack controlItem(String name, String desc) {
        ItemStack it = new ItemStack(Material.PAPER);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName(name);
        im.setLore(Collections.singletonList("§7" + desc));
        it.setItemMeta(im);
        return it;
    }
}
