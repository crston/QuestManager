package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import com.gmail.bobason01.questmanager.core.quest.QuestStage;
import com.gmail.bobason01.questmanager.gui.stageedit.StageRewardsMenu;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

/**
 * StageEditMenu
 * - 퀘스트의 스테이지 목록과 기본 편집 동작을 제공
 * - 호출 시그니처:
 *   open(Player, String questId)
 *   click(Player, String questId, int slot, ClickType)
 * - 제공 기능:
 *   좌클릭: 해당 스테이지 이벤트 선택 메뉴로 이동
 *   쉬프트+좌클릭: 해당 스테이지 보상 편집
 *   쉬프트+우클릭: 해당 스테이지 조건 편집
 *   우클릭: 해당 스테이지 삭제 확인
 *   53번 슬롯: 새 스테이지 추가
 *   45번 슬롯: 뒤로 (퀘스트 편집)
 *   49번 슬롯: 닫기
 */
public final class StageEditMenu {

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

        // 배경
        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta pm = pane.getItemMeta(); pm.setDisplayName(" "); pane.setItemMeta(pm);
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, pane);

        // 네비게이션
        inv.setItem(BACK_SLOT, icon(Material.ARROW, "§f뒤로", null));
        inv.setItem(CLOSE_SLOT, icon(Material.BARRIER, "§f닫기", null));
        inv.setItem(ADD_SLOT, icon(Material.LIME_CONCRETE, "§a스테이지 추가", List.of("§7클릭: stageN 추가")));

        // 스테이지 목록
        List<Map.Entry<String, QuestStage>> entries = new ArrayList<>(def.getAllRewardSets().size());
        // 실제로는 stages를 나열해야 한다
        List<String> ids = new ArrayList<>(def.stageIds());
        int idx = 0;
        for (String sid : ids) {
            QuestStage st = def.getStage(sid);
            if (st == null) continue;
            if (idx >= GRID.length) break;

            List<String> lore = new ArrayList<>();
            lore.add("§7ID: §f" + st.getId());
            lore.add("§7이벤트: §f" + st.getEvent());
            lore.add("");
            lore.add("§e좌클릭: 이벤트 선택");
            lore.add("§e쉬프트+좌클릭: 보상 편집");
            lore.add("§e쉬프트+우클릭: 조건 편집");
            lore.add("§e우클릭: 스테이지 삭제");

            inv.setItem(GRID[idx++], icon(Material.BOOK, "§f" + st.getName(), lore));
        }

        try { plugin.sound().play(p, "open"); } catch (Throwable ignored) {}
        p.openInventory(inv);
    }

    public void click(Player p, String questId, int slot, ClickType type) {
        QuestDefinition def = plugin.repo().get(questId);
        if (def == null) return;

        // 네비게이션
        if (slot == BACK_SLOT) { Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().edit().open(p, questId)); return; }
        if (slot == CLOSE_SLOT) { p.closeInventory(); return; }
        if (slot == ADD_SLOT)   { addStage(def); plugin.repo().save(def); Bukkit.getScheduler().runTask(plugin, () -> open(p, questId)); return; }

        // 그리드 클릭 처리
        int index = indexFromSlot(slot);
        if (index < 0) return;

        String stageId = stageIdByIndex(def, index);
        if (stageId == null) return;
        QuestStage st = def.getStage(stageId);
        if (st == null) return;

        // 쉬프트+좌클릭: 보상 편집
        if (type.isLeftClick() && type.isShiftClick()) {
            plugin.gui().putSession(p, "reward_back_target", questId);
            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().stageRewards().open(p, questId, stageId, new StageRewardsMenu.RewardData()));
            return;
        }

        // 쉬프트+우클릭: 조건 편집
        if (type.isRightClick() && type.isShiftClick()) {
            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().stageConditions().openStrings(
                    p,
                    questId,
                    stageId,
                    st.getStartConditions(),
                    st.getSuccessConditions(),
                    st.getFailConditions()
            ));
            return;
        }

        // 우클릭: 삭제 확인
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

        // 좌클릭: 이벤트 선택 메뉴
        if (type.isLeftClick()) {
            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().eventSelector().open(p, questId, stageId));
        }
    }

    private void addStage(QuestDefinition def) {
        // stage0, stage1 ... 비어있는 첫 아이디를 찾는다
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
