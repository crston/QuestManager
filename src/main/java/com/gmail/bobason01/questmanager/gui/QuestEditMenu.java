package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public final class QuestEditMenu {

    private final QuestManagerPlugin plugin;

    public QuestEditMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player p, String questId) {
        QuestDefinition def = plugin.repo().get(questId);
        if (def == null) {
            def = new QuestDefinition();
            def.setId(questId);
            def.setName("New Quest");
            plugin.repo().save(def);
        }

        Inventory inv = Bukkit.createInventory(new GuiHolder("QUEST_EDIT"), 54, "§bQuest Edit: " + def.getName());
        fill(inv);

        inv.setItem(10, button(Material.NAME_TAG, "§eName: " + def.getName()));
        inv.setItem(12, button(Material.PAPER, "§eLore (" + (def.getLore() == null ? 0 : def.getLore().size()) + " lines)"));
        inv.setItem(14, button(def.getIcon() == null ? Material.BOOK : def.getIcon(), "§eIcon"));
        inv.setItem(16, button(Material.REPEATER, "§eStages (" + def.getStages().size() + ")"));
        inv.setItem(28, button(Material.BARRIER, "§cDelete Quest"));
        inv.setItem(49, button(Material.ARROW, "§eBack"));

        p.openInventory(inv);
    }

    public void click(Player p, QuestDefinition def, int slot, ClickType type) {
        if (slot == 10) {
            p.closeInventory();
            plugin.chat().await(p, "§eEnter new quest name:", input -> {
                def.setName(input);
                plugin.repo().save(def);
                Bukkit.getScheduler().runTask(plugin, () -> open(p, def.getId()));
            });
        } else if (slot == 12) {
            p.closeInventory();
            plugin.chat().await(p, "§eEnter lore lines separated by ';'", input -> {
                def.setLore(List.of(input.split(";")));
                plugin.repo().save(def);
                Bukkit.getScheduler().runTask(plugin, () -> open(p, def.getId()));
            });
        } else if (slot == 16) {
            plugin.gui().stage().open(p, def.getId());
        } else if (slot == 28) {
            p.closeInventory();
            plugin.chat().awaitConfirm(p, "§cDelete quest " + def.getName() + "? (yes/no)",
                    () -> {
                        plugin.repo().delete(def.getId());
                        p.sendMessage("§cDeleted quest " + def.getId());
                        Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().list().open(p, 0));
                    },
                    () -> Bukkit.getScheduler().runTask(plugin, () -> open(p, def.getId())));
        } else if (slot == 49) {
            plugin.gui().list().open(p, 0);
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

