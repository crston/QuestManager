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

import java.util.List;

public final class StageEventMenu {

    private final QuestManagerPlugin plugin;

    public StageEventMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player p, String questId, int stageIndex) {
        QuestDefinition def = plugin.repo().get(questId);
        if (def == null) return;
        QuestStage s = def.getStage(stageIndex);
        if (s == null) return;
        Inventory inv = Bukkit.createInventory(new GuiHolder("STAGE_EVENT"), 54, questId + "::Stage " + s.getIndex());
        fill(inv);

        inv.setItem(10, button(Material.NAME_TAG, "§eEvent: " + s.getEvent()));
        inv.setItem(12, button(Material.BOOK, "§eStart Conditions"));
        inv.setItem(14, button(Material.BOOKSHELF, "§eSuccess Conditions"));
        inv.setItem(16, button(Material.BARRIER, "§eFail Conditions"));
        inv.setItem(28, button(Material.CHEST, "§eRewards (" + s.getRewards().size() + ")"));
        inv.setItem(49, button(Material.ARROW, "§eBack"));

        p.openInventory(inv);
    }

    public void click(Player p, String questId, String stageIndexStr, int slot, ClickType type) {
        int stageIndex = Integer.parseInt(stageIndexStr);
        QuestDefinition def = plugin.repo().get(questId);
        if (def == null) return;
        QuestStage s = def.getStage(stageIndex);
        if (s == null) return;

        if (slot == 49) {
            plugin.gui().stage().open(p, questId);
        } else if (slot == 10) {
            p.closeInventory();
            plugin.chat().await(p, "§eEnter event type:", input -> {
                s.setEvent(input.toUpperCase());
                plugin.repo().save(def);
                Bukkit.getScheduler().runTask(plugin, () -> open(p, questId, stageIndex));
            });
        } else if (slot == 28) {
            p.closeInventory();
            plugin.chat().await(p, "§eEnter rewards separated by ','", input -> {
                s.setRewards(List.of(input.split(",")));
                plugin.repo().save(def);
                Bukkit.getScheduler().runTask(plugin, () -> open(p, questId, stageIndex));
            });
        }
    }

    private ItemStack button(Material mat, String name) {
        ItemStack i = new ItemStack(mat);
        ItemMeta m = i.getItemMeta();
        m.setDisplayName(name);
        i.setItemMeta(m);
        return i;
    }

    private void fill(Inventory inv) {
        ItemStack glass = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = glass.getItemMeta();
        meta.setDisplayName(" ");
        glass.setItemMeta(meta);
        for (int i = 0; i < 54; i++) {
            if (inv.getItem(i) == null) inv.setItem(i, glass);
        }
    }
}
