package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.gui.event.CustomEventMenu;
import com.gmail.bobason01.questmanager.gui.stageedit.*;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * GuiManager
 * - 모든 GUI 서브시스템의 중앙 허브
 * - 하위 GUI 접근, 세션, 정렬 상태, 공용 아이콘 관리
 * - 200인 서버 기준 TPS 저하 없는 캐시 기반 설계
 */
public final class GuiManager {

    private final QuestManagerPlugin plugin;

    private final Map<UUID, Map<String, Object>> session = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> sortAscending = new ConcurrentHashMap<>();
    private final Map<String, ItemStack> staticItems = new ConcurrentHashMap<>();

    // === 서브 GUI들 ===
    private final ConfirmMenu confirm;
    private final ChatInput chat;
    private final QuestListMenu listMenu;
    private final QuestEditMenu editMenu;
    private final AvailableQuestMenu availableMenu;
    private final LeaderboardMenu leaderboardMenu;
    private final QuestDetailMenu questDetailMenu;
    private final QuestCancelConfirmMenu cancelConfirmMenu;
    private final QuestRewardMenu questRewardMenu;
    private final StageEditMenu stageEditMenu;
    private final StageEventSelectorMenu eventSelectorMenu;
    private final CustomEventMenu customEventMenu;
    private final StageRewardsMenu stageRewardsMenu;
    private final CommandRewardMenu commandRewardMenu; // ✅ 추가
    private final StageConditionsMenu stageConditionsMenu;
    private final StageConditionStartMenu condStartMenu;
    private final StageConditionSuccessMenu condSuccessMenu;
    private final StageConditionFailMenu condFailMenu;
    private final QuestEditorMenu editor;

    public GuiManager(QuestManagerPlugin plugin) {
        this.plugin = plugin;

        this.confirm = new ConfirmMenu(plugin);
        this.chat = ChatInput.get();
        this.listMenu = new QuestListMenu(plugin);
        this.editMenu = new QuestEditMenu(plugin);
        this.availableMenu = new AvailableQuestMenu(plugin);
        this.leaderboardMenu = new LeaderboardMenu(plugin);
        this.questDetailMenu = new QuestDetailMenu(plugin);
        this.cancelConfirmMenu = new QuestCancelConfirmMenu(plugin);
        this.questRewardMenu = new QuestRewardMenu(plugin);
        this.stageEditMenu = new StageEditMenu(plugin);
        this.eventSelectorMenu = new StageEventSelectorMenu(plugin);
        this.customEventMenu = new CustomEventMenu(plugin, this);
        this.stageRewardsMenu = new StageRewardsMenu(plugin);
        this.commandRewardMenu = new CommandRewardMenu(plugin);
        this.stageConditionsMenu = new StageConditionsMenu(plugin, (player, questId, stageId, start, success, fail) -> {
            plugin.repo().saveAsync(plugin.repo().get(questId));
        });
        this.condStartMenu = new StageConditionStartMenu(plugin);
        this.condSuccessMenu = new StageConditionSuccessMenu(plugin);
        this.condFailMenu = new StageConditionFailMenu(plugin);
        this.editor = new QuestEditorMenu(plugin);

        preloadStaticItems();
    }

    // === Accessors ===
    public QuestManagerPlugin plugin() { return plugin; }
    public ConfirmMenu confirm() { return confirm; }
    public ChatInput chat() { return chat; }
    public QuestListMenu list() { return listMenu; }
    public QuestEditMenu edit() { return editMenu; }
    public AvailableQuestMenu available() { return availableMenu; }
    public LeaderboardMenu leaderboard() { return leaderboardMenu; }
    public QuestDetailMenu questDetail() { return questDetailMenu; }
    public QuestCancelConfirmMenu cancelConfirm() { return cancelConfirmMenu; }
    public QuestRewardMenu reward() { return questRewardMenu; }
    public StageEditMenu stage() { return stageEditMenu; }
    public StageEventSelectorMenu eventSelector() { return eventSelectorMenu; }
    public CustomEventMenu customEvent() { return customEventMenu; }
    public StageRewardsMenu stageRewards() { return stageRewardsMenu; }
    public CommandRewardMenu commandReward() { return commandRewardMenu; } // ✅ 추가
    public StageConditionsMenu stageConditions() { return stageConditionsMenu; }
    public StageConditionStartMenu condStart() { return condStartMenu; }
    public StageConditionSuccessMenu condSuccess() { return condSuccessMenu; }
    public StageConditionFailMenu condFail() { return condFailMenu; }
    public QuestEditorMenu editor() { return editor; }

    // === 세션 관리 ===
    public void putSession(Player p, String key, Object value) {
        session.computeIfAbsent(p.getUniqueId(), k -> new ConcurrentHashMap<>()).put(key, value);
    }

    public Object getSession(Player p, String key) {
        Map<String, Object> map = session.get(p.getUniqueId());
        return map == null ? null : map.get(key);
    }

    public void removeSession(Player p) {
        session.remove(p.getUniqueId());
    }

    public String getSessionString(Player p, String key) {
        Object o = getSession(p, key);
        return o instanceof String ? (String) o : null;
    }

    // === 정렬 상태 ===
    public boolean getSortState(Player p) {
        return sortAscending.getOrDefault(p.getUniqueId(), Boolean.TRUE);
    }

    public void toggleSortState(Player p) {
        sortAscending.merge(p.getUniqueId(), Boolean.TRUE, (oldV, one) -> oldV == null ? Boolean.TRUE : !oldV);
    }

    // === 정적 아이템 ===
    private void preloadStaticItems() {
        staticItems.put("decor.disabled", name(icon(Material.GRAY_STAINED_GLASS_PANE), " "));
        staticItems.put("decor.enabled", name(icon(Material.LIGHT_BLUE_STAINED_GLASS_PANE), " "));
        staticItems.put("control.prev", name(icon(Material.ARROW), "§f< Prev"));
        staticItems.put("control.next", name(icon(Material.ARROW), "§fNext >"));
        staticItems.put("control.back", name(icon(Material.BARRIER), "§cBack"));
        staticItems.put("control.search", name(icon(Material.COMPASS), "§fSearch"));
        staticItems.put("control.sort", name(icon(Material.HOPPER), "§fSort"));
        staticItems.put("control.confirm", name(icon(Material.LIME_CONCRETE), "§aConfirm"));
    }

    // === GUI 유틸 ===
    public ItemStack icon(Material mat) { return new ItemStack(mat); }

    public ItemStack icon(Material mat, String name, List<String> lore) {
        ItemStack it = new ItemStack(mat);
        ItemMeta im = it.getItemMeta();
        if (name != null) im.setDisplayName(name);
        if (lore != null) im.setLore(lore);
        it.setItemMeta(im);
        return it;
    }

    public ItemStack name(ItemStack it, String name) {
        if (it == null) return null;
        ItemMeta im = it.getItemMeta();
        if (im != null) {
            im.setDisplayName(name);
            it.setItemMeta(im);
        }
        return it;
    }

    public void fill(Inventory inv, ItemStack filler) {
        if (inv == null || filler == null) return;
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack cur = inv.getItem(i);
            if (cur == null || cur.getType().isAir()) inv.setItem(i, filler.clone());
        }
    }

    public void sound(Player p, String key) {
        try { plugin.sound().play(p, key); } catch (Throwable ignored) {}
    }

    public ItemStack glass(Material mat) {
        ItemStack it = new ItemStack(mat);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName(" ");
        it.setItemMeta(im);
        return it;
    }

    public ItemStack glass(boolean gray) {
        ItemStack it = new ItemStack(gray ? Material.GRAY_STAINED_GLASS_PANE : Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName(" ");
        it.setItemMeta(im);
        return it;
    }

    // === GUI 공용 기능 ===
    public void openMain(Player p) {
        if (p == null) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            try {
                plugin.gui().list().open(p, 0);
            } catch (Throwable t) {
                p.sendMessage("§c메인 GUI를 여는 중 오류: " + t.getMessage());
            }
        });
    }

    public List<String> searchEvents(List<String> all, String query) {
        if (query == null || query.isBlank()) return all;
        String lower = query.toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        for (String s : all) {
            if (s.toLowerCase(Locale.ROOT).contains(lower)) result.add(s);
        }
        return result;
    }

    public ItemStack getStatic(String key) {
        ItemStack it = staticItems.get(key);
        return it == null ? null : it.clone();
    }
}
