package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Collections;
import java.util.List;

/**
 * StageConditionStartMenu
 * - 스테이지 시작 조건 편집용 간단 GUI
 */
public final class StageConditionStartMenu implements Listener {

    private final QuestManagerPlugin plugin;

    public StageConditionStartMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void open(Player p, String questId, String stageId) {
        Inventory inv = Bukkit.createInventory(new GuiHolder("STAGE_COND_START"), 27, "Start Conditions");
        for (int i = 0; i < 27; i++) inv.setItem(i, filler());
        inv.setItem(11, icon(Material.PAPER, "§fAdd Condition", List.of("Click to add new condition")));
        inv.setItem(15, icon(Material.LIME_CONCRETE, "§aSave", null));
        inv.setItem(22, icon(Material.BARRIER, "§cBack", null));
        p.openInventory(inv);
        plugin.gui().sound(p, "open");
    }

    public void click(Player p, String questId, String stageId, int slot, ClickType type) {
        if (slot == 11) p.sendMessage("§7조건 추가 기능은 StageConditionsMenu에서 처리됩니다.");
        else if (slot == 15) p.sendMessage("§a저장됨.");
        else if (slot == 22) plugin.gui().stage().open(p, questId);
    }

    private ItemStack icon(Material mat, String name, List<String> lore) {
        ItemStack it = new ItemStack(mat);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName(name);
        if (lore != null) im.setLore(lore);
        it.setItemMeta(im);
        return it;
    }

    private ItemStack filler() {
        ItemStack i = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta m = i.getItemMeta();
        m.setDisplayName(" ");
        i.setItemMeta(m);
        return i;
    }
}
