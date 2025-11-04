package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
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

/**
 * QuestMainMenu
 * - /quest 명령으로 열리는 메인 퀘스트 목록 GUI
 * - 검색 / 정렬 / 페이지 이동 / 퀘스트 취소 / 상세보기 기능 포함
 * - 완전 비동기 로드 및 메인스레드 안전 출력
 */
public final class QuestMainMenu {

    private final QuestManagerPlugin plugin;
    private final Map<UUID, Integer> page = new HashMap<>();
    private final Map<UUID, String> search = new HashMap<>();
    private final Map<UUID, Boolean> sortAsc = new HashMap<>();
    private final Map<UUID, List<QuestDefinition>> cache = new HashMap<>();

    public QuestMainMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    /** /quest GUI 열기 */
    public void open(Player p, int pageIndex) {
        page.put(p.getUniqueId(), Math.max(0, pageIndex));
        String q = search.getOrDefault(p.getUniqueId(), "");
        buildAsync(p, q, pageIndex);
    }

    /** 현재 페이지 다시 열기 */
    public void reopen(Player p) {
        open(p, page.getOrDefault(p.getUniqueId(), 0));
    }

    /** 정렬 전환 */
    private void toggleSort(Player p) {
        sortAsc.put(p.getUniqueId(), !sortAsc.getOrDefault(p.getUniqueId(), true));
        reopen(p);
    }

    /** 검색 요청 */
    public void search(Player p) {
        p.closeInventory();
        ChatInputManager.getInstance().await(p, "quest_search", input ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    search.put(p.getUniqueId(), input == null ? "" : input.trim());
                    open(p, 0);
                }));
    }

    /** 비동기 퀘스트 목록 구성 */
    private void buildAsync(Player p, String query, int pageIndex) {
        UUID id = p.getUniqueId();

        CompletableFuture.supplyAsync(() -> {
            List<QuestDefinition> all = new ArrayList<>(plugin.repo().all());
            String q = query == null ? "" : ChatColor.stripColor(query).toLowerCase(Locale.ROOT);

            // 검색 필터링
            if (!q.isEmpty()) {
                all = all.stream()
                        .filter(d -> safe(d.getName()).toLowerCase(Locale.ROOT).contains(q)
                                || d.getLore().stream().anyMatch(line -> ChatColor.stripColor(line).toLowerCase(Locale.ROOT).contains(q)))
                        .collect(Collectors.toList());
            }

            // 정렬
            boolean asc = sortAsc.getOrDefault(id, true);
            all.sort(Comparator.comparing(a -> safe(a.getName()).toLowerCase(Locale.ROOT)));
            if (!asc) Collections.reverse(all);
            return all;
        }, plugin.io()).whenCompleteAsync((list, err) -> {
            if (err != null) {
                p.sendMessage("§c퀘스트 목록 불러오기 실패: " + err.getMessage());
                return;
            }

            cache.put(id, list);
            int perPage = 28;
            int maxPage = Math.max(1, (int) Math.ceil(list.size() / (double) perPage));
            int pg = Math.max(0, Math.min(pageIndex, maxPage - 1));
            page.put(id, pg);

            Inventory inv = Bukkit.createInventory(new GuiHolder("QUEST_MAIN:" + pg), 54, "§b퀘스트 목록");
            fillDecor(inv);

            // 중앙 목록
            int[] grid = {10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34,37,38,39,40,41,42,43};
            int start = pg * perPage;
            int end = Math.min(start + perPage, list.size());
            for (int i = start, s = 0; i < end && s < grid.length; i++, s++) {
                QuestDefinition def = list.get(i);
                inv.setItem(grid[s], iconQuest(def));
            }

            // 하단 바
            inv.setItem(45, icon(Material.ARROW, "§f이전 페이지", null));
            inv.setItem(46, icon(Material.PLAYER_HEAD, "§b리더보드", List.of("§7클릭하여 열기")));
            inv.setItem(49, icon(Material.OAK_SIGN, "§e검색", List.of("§7클릭 후 채팅으로 입력")));
            inv.setItem(50, icon(Material.CLOCK, "§b정렬", List.of("§7현재: " + (sortAsc.getOrDefault(id, true) ? "§a오름차순" : "§c내림차순"))));
            inv.setItem(53, icon(Material.ARROW, "§f다음 페이지", null));
            inv.setItem(52, icon(Material.COMPASS, "§a공개 퀘스트", List.of("§7시작 가능한 퀘스트 보기")));

            plugin.sound().play(p, "open");
            p.openInventory(inv);
        }, r -> Bukkit.getScheduler().runTask(plugin, r));
    }

    /** GUI 배경 채우기 */
    private void fillDecor(Inventory inv) {
        ItemStack glass = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta im = glass.getItemMeta();
        im.setDisplayName(" ");
        glass.setItemMeta(im);
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, glass);
    }

    /** 퀘스트 아이콘 */
    private ItemStack iconQuest(QuestDefinition def) {
        Material mat = def.getIcon() == null ? Material.BOOK : def.getIcon();
        ItemStack is = new ItemStack(mat);
        ItemMeta im = is.getItemMeta();
        im.setDisplayName("§f" + safe(def.getName()));

        List<String> lore = new ArrayList<>();
        lore.addAll(def.getLore().isEmpty() ? List.of("§7설명 없음") : def.getLore());
        lore.add(" ");
        lore.add("§8ID: §f" + def.getId());
        lore.add("§7좌클릭: 상세보기 / §c우클릭: 취소");
        im.setLore(lore);
        im.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        if (def.getModelData() > 0) im.setCustomModelData(def.getModelData());
        is.setItemMeta(im);
        return is;
    }

    /** 일반 아이콘 */
    private ItemStack icon(Material mat, String name, List<String> lore) {
        ItemStack it = new ItemStack(mat);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName(name);
        if (lore != null) im.setLore(lore);
        im.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        it.setItemMeta(im);
        return it;
    }

    /** 클릭 이벤트 처리 */
    public void click(Player p, Inventory inv, int slot, ClickType type) {
        if (!(inv.getHolder() instanceof GuiHolder gh)) return;
        if (!gh.id().startsWith("QUEST_MAIN")) return;
        int pg = Integer.parseInt(gh.id().split(":")[1]);

        switch (slot) {
            case 45 -> open(p, Math.max(0, pg - 1));
            case 53 -> open(p, pg + 1);
            case 49 -> search(p);
            case 46 -> plugin.gui().leaderboard().open(p, 0);
            case 50 -> toggleSort(p);
            case 52 -> plugin.gui().available().open(p, 0);
            default -> handleQuestClick(p, inv, slot, type, pg);
        }
    }

    /** 퀘스트 클릭 로직 */
    private void handleQuestClick(Player p, Inventory inv, int slot, ClickType type, int page) {
        ItemStack it = inv.getItem(slot);
        if (it == null || it.getType() == Material.AIR || !it.hasItemMeta()) return;
        String name = ChatColor.stripColor(it.getItemMeta().getDisplayName());

        QuestDefinition target = cache.getOrDefault(p.getUniqueId(), Collections.emptyList())
                .stream().filter(d -> ChatColor.stripColor(d.getName()).equalsIgnoreCase(name))
                .findFirst().orElse(null);
        if (target == null) return;

        // 우클릭: 퀘스트 취소
        if (type.isRightClick()) {
            plugin.gui().confirm().open(p, "§c" + target.getName() + "§7 퀘스트를 취소하시겠습니까?", new ConfirmMenu.Handler() {
                @Override public void onYes(Player pl) {
                    plugin.core().cancelQuest(pl, target.getId());
                    Bukkit.getScheduler().runTask(plugin, () -> open(pl, page));
                }
                @Override public void onNo(Player pl) {
                    Bukkit.getScheduler().runTask(plugin, () -> open(pl, page));
                }
            });
            return;
        }

        // 좌클릭: 상세보기
        plugin.gui().questDetail().open(p, target.getId());
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}
