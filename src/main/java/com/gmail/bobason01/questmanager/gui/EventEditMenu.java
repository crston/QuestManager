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

public final class EventEditMenu {

    private final QuestManagerPlugin plugin;

    public EventEditMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player p, String questId, int stageIndex) {
        QuestDefinition def = plugin.repo().get(questId);
        if (def == null || stageIndex >= def.getStages().size()) return;

        QuestStage stage = def.getStages().get(stageIndex);
        Inventory inv = Bukkit.createInventory(new GuiHolder("STAGE_EVENT"), 54,
                questId + "::" + stage.getName());
        fill(inv);

        inv.setItem(10, button(Material.PAPER, "§eEvent: §f" + stage.getEvent()));
        inv.setItem(12, button(Material.CHEST, "§eRewards: §f" + stage.getRewards().size()));
        inv.setItem(30, button(Material.LIME_CONCRETE, "§aSave"));
        inv.setItem(49, button(Material.ARROW, "§eBack"));

        p.openInventory(inv);
    }

    public void click(Player p, String questId, String stageName, int slot, ClickType type) {
        QuestDefinition def = plugin.repo().get(questId);
        if (def == null) return;

        QuestStage stage = def.getStage(Integer.parseInt(stageName));
        if (stage == null) return;

        if (slot == 30) {
            plugin.repo().save(def);
            p.sendMessage("§aSaved stage changes.");
            plugin.sound().play(p, "click_confirm");
            return;
        }

        if (slot == 49) {
            plugin.gui().stage().open(p, questId);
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
        for (int i = 0; i < 54; i++) if (inv.getItem(i) == null) inv.setItem(i, glass);
    }
}
