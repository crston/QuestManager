package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import com.gmail.bobason01.questmanager.core.quest.QuestStage;
import com.gmail.bobason01.questmanager.gui.stageedit.StageRewardsMenu;
import org.bukkit.Bukkit;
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

import java.util.ArrayList;
import java.util.List;

/**
 * StageEditMenu
 * - 퀘스트 스테이지 목록 + 편집 동작
 * 사용법:
 *   new StageEditMenu(plugin).open(player, questId)
 * 기능:
 *   좌클릭: 이벤트 선택 메뉴로 이동
 *   쉬프트+좌클릭: 보상 편집
 *   쉬프트+우클릭: 조건 편집
 *   우클릭: 스테이지 삭제 확인
 *   53번: 스테이지 추가
 *   45번: 뒤로 (퀘스트 편집)
 *   49번: 닫기
 */
public final class StageEditMenu implements Listener {

    private static final int SIZE = 54;
    private static final int BACK_SLOT = 45;
    private static final int CLOSE_SLOT = 49;
    private static final int ADD_SLOT = 53;

    private static final int[] GRID = {
            10,11,12,13,14,15,16,
            19,20,21,22,23,24,25,
            28,29,30,31,32,33,34,
            37,38,39,40,41,42,43
    };

    private final QuestManagerPlugin plugin;

    public StageEditMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void open(Player p, String questId) {
        QuestDefinition def = plugin.repo().get(questId);
        if (def == null) {
            p.sendMessage("§c존재하지 않는 퀘스트: " + questId);
            return;
        }

        String title = "§b스테이지 편집 §7(" + def.getId() + ")";
        GuiHolder holder = new GuiHolder("STAGE_EDIT:" + def.getId());
        Inventory inv = Bukkit.createInventory(holder, SIZE, title);
        holder.setInventory(inv);

        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta pm = pane.getItemMeta();
        pm.setDisplayName(" ");
        pane.setItemMeta(pm);
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, pane);

        inv.setItem(BACK_SLOT, icon(Material.ARROW, "§f뒤로", null));
        inv.setItem(CLOSE_SLOT, icon(Material.BARRIER, "§f닫기", null));
        inv.setItem(ADD_SLOT, icon(Material.LIME_CONCRETE, "§a스테이지 추가", List.of("§7클릭: stageN 추가")));

        int idx = 0;
        for (String sid : def.stageIds()) {
            if (idx >= GRID.length) break;
            QuestStage st = def.getStage(sid);
            if (st == null) continue;

            List<String> lore = new ArrayList<>();
            lore.add("§7ID: §f" + st.getId());
            lore.add("§7이벤트: §f" + (st.getEvent() == null ? "CUSTOM" : st.getEvent()));
            lore.add("");
            lore.add("§e좌클릭: 이벤트 선택");
            lore.add("§e쉬프트+좌클릭: 보상 편집");
            lore.add("§e쉬프트+우클릭: 조건 편집");
            lore.add("§e우클릭: 스테이지 삭제");

            inv.setItem(GRID[idx++], icon(Material.BOOK, "§f" + (st.getName() == null ? st.getId() : st.getName()), lore));
        }

        try { plugin.sound().play(p, "open"); } catch (Throwable ignored) {}
        p.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder gh)) return;
        String id = gh.id();
        if (id == null || !id.startsWith("STAGE_EDIT:")) return;
        if (!(e.getWhoClicked() instanceof Player p)) return;

        int raw = e.getRawSlot();
        if (raw < e.getInventory().getSize()) e.setCancelled(true);

        String questId = id.substring("STAGE_EDIT:".length());
        click(p, questId, raw, e.getClick());
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder gh)) return;
        String id = gh.id();
        if (id == null || !id.startsWith("STAGE_EDIT:")) return;
        e.setCancelled(true);
    }

    public void click(Player p, String questId, int slot, ClickType type) {
        QuestDefinition def = plugin.repo().get(questId);
        if (def == null) return;

        if (slot == BACK_SLOT) {
            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().edit().open(p, questId));
            return;
        }
        if (slot == CLOSE_SLOT) {
            p.closeInventory();
            return;
        }
        if (slot == ADD_SLOT) {
            addStage(def);
            plugin.repo().save(def);
            Bukkit.getScheduler().runTask(plugin, () -> open(p, questId));
            return;
        }

        int index = indexFromSlot(slot);
        if (index < 0) return;

        String stageId = stageIdByIndex(def, index);
        if (stageId == null) return;
        QuestStage st = def.getStage(stageId);
        if (st == null) return;

        if (type.isLeftClick() && type.isShiftClick()) {
            plugin.gui().putSession(p, "reward_back_target", questId);
            Bukkit.getScheduler().runTask(plugin, () ->
                    plugin.gui().stageRewards().open(p, questId, stageId, new StageRewardsMenu.RewardData()));
            return;
        }

        if (type.isRightClick() && type.isShiftClick()) {
            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().stageConditions().openStrings(
                    p, questId, stageId,
                    st.getStartConditions(), st.getSuccessConditions(), st.getFailConditions()
            ));
            return;
        }

        if (type.isRightClick()) {
            plugin.gui().confirm().open(p, "§c스테이지 삭제: " + stageId + " ?", new ConfirmMenu.Handler() {
                @Override public void onYes(Player pp) {
                    def.removeStage(stageId);
                    plugin.repo().save(def);
                    Bukkit.getScheduler().runTask(plugin, () -> open(pp, questId));
                }
                @Override public void onNo(Player pp) {
                    Bukkit.getScheduler().runTask(plugin, () -> open(pp, questId));
                }
            });
            return;
        }

        if (type.isLeftClick()) {
            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().eventSelector().open(p, questId, stageId));
        }
    }

    private void addStage(QuestDefinition def) {
        int n = 0;
        while (def.hasStage("stage" + n)) n++;
        String id = "stage" + n;

        QuestStage s = new QuestStage(id);
        s.setName(id);
        s.setEvent("CUSTOM");
        def.putStage(id, s);
    }

    private int indexFromSlot(int slot) {
        for (int i = 0; i < GRID.length; i++) if (GRID[i] == slot) return i;
        return -1;
    }

    private String stageIdByIndex(QuestDefinition def, int index) {
        int i = 0;
        for (String sid : def.stageIds()) {
            if (i++ == index) return sid;
        }
        return null;
    }

    private ItemStack icon(Material m, String name, List<String> lore) {
        ItemStack it = new ItemStack(m == null ? Material.BOOK : m);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName(name);
        if (lore != null) im.setLore(lore);
        it.setItemMeta(im);
        return it;
    }
}
