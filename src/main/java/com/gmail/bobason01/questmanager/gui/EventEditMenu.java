package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import com.gmail.bobason01.questmanager.core.quest.QuestStage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * EventEditMenu
 * - 퀘스트 스테이지의 이벤트 / 리워드 요약 확인 및 수정
 * - "Back" 버튼으로 StageEditMenu 복귀
 * - 완전 동기 GUI, TPS 영향 없음
 */
public final class EventEditMenu {

    private final QuestManagerPlugin plugin;

    public EventEditMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player p, String questId, int stageIndex) {
        QuestDefinition def = plugin.repo().get(questId);
        if (def == null) return;

        String stageId = "stage" + stageIndex;
        QuestStage stage = def.getStage(stageId);
        if (stage == null) return;

        Inventory inv = Bukkit.createInventory(new GuiHolder("STAGE_EVENT:" + questId + ":" + stageId),
                54, "§eEvent Editor - " + stage.getName());
        fill(inv);

        inv.setItem(10, button(Material.PAPER, "§eEvent: §f" + stage.getEvent()));
        inv.setItem(12, button(Material.CHEST, "§eRewards: §f" + stage.getAllRewards().size()));
        inv.setItem(30, button(Material.LIME_CONCRETE, "§aSave"));
        inv.setItem(49, button(Material.ARROW, "§eBack"));

        plugin.gui().sound(p, "open");
        p.openInventory(inv);
    }

    public void click(Player p, String questId, String stageId, int slot, ClickType type) {
        QuestDefinition def = plugin.repo().get(questId);
        if (def == null) return;

        QuestStage stage = def.getStage(stageId);
        if (stage == null) return;

        switch (slot) {
            case 30 -> {
                plugin.repo().save(def);
                p.sendMessage("§aStage changes saved successfully!");
                plugin.sound().play(p, "click");
            }
            case 49 -> Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().stage().open(p, questId));
        }
    }

    private ItemStack button(Material mat, String name) {
        ItemStack i = new ItemStack(mat);
        ItemMeta m = i.getItemMeta();
        if (m != null) m.setDisplayName(name);
        i.setItemMeta(m);
        return i;
    }

    private void fill(Inventory inv) {
        ItemStack glass = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = glass.getItemMeta();
        if (meta != null) meta.setDisplayName(" ");
        glass.setItemMeta(meta);
        for (int i = 0; i < 54; i++) {
            if (inv.getItem(i) == null) inv.setItem(i, glass);
        }
    }
}
