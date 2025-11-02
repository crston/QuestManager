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

public final class StageEditMenu {

    private final QuestManagerPlugin plugin;

    public StageEditMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player p, String questId) {
        QuestDefinition def = plugin.repo().get(questId);
        if (def == null) return;
        Inventory inv = Bukkit.createInventory(new GuiHolder("STAGE_EDIT"), 54, "§bStage Editor §7(" + questId + ")");
        fill(inv);

        int slot = 10;
        for (QuestStage s : def.getStages()) {
            ItemStack i = new ItemStack(Material.PAPER);
            ItemMeta m = i.getItemMeta();
            m.setDisplayName("§fStage §e" + s.getIndex() + "§7: " + s.getName());
            m.setLore(List.of("§7Event: " + s.getEvent(), "§7Rewards: " + s.getRewards().size()));
            i.setItemMeta(m);
            inv.setItem(slot, i);
            slot++;
            if ((slot + 1) % 9 == 0) slot += 2;
        }

        inv.setItem(49, button(Material.ARROW, "§eBack"));
        inv.setItem(53, button(Material.EMERALD, "§aAdd Stage"));
        p.openInventory(inv);
    }

    public void click(Player p, String questId, int slot, ClickType type) {
        QuestDefinition def = plugin.repo().get(questId);
        if (def == null) return;

        if (slot == 53) {
            QuestStage s = new QuestStage();
            s.setIndex(def.getStages().size());
            s.setName("Stage " + s.getIndex());
            s.setEvent("BLOCK_BREAK");
            def.addStage(s);
            plugin.repo().save(def);
            open(p, questId);
        } else if (slot == 49) {
            plugin.gui().edit().open(p, questId);
        } else {
            List<QuestStage> stages = def.getStages();
            int index = (slot - 10) + (slot / 9 - 1) * 2;
            if (index >= 0 && index < stages.size()) {
                plugin.gui().event().open(p, questId, stages.get(index).getIndex());
            }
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
