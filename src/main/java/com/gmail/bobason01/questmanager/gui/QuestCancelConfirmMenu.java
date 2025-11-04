package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Locale;

/**
 * QuestCancelConfirmMenu
 * - 퀘스트 취소 확인 GUI
 * - yes: 퀘스트 취소, no: 돌아가기
 */
public final class QuestCancelConfirmMenu implements Listener {

    private final QuestManagerPlugin plugin;

    public QuestCancelConfirmMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void open(Player p, String questId) {
        String id = questId == null ? "" : questId.toLowerCase(Locale.ROOT);
        Inventory inv = Bukkit.createInventory(new GuiHolder("CONFIRM_CANCEL:" + id), 27,
                "§c퀘스트 취소 확인 (" + id + ")");
        fill(inv);
        inv.setItem(11, themed(Material.RED_CONCRETE, "§c예, 취소합니다"));
        inv.setItem(15, themed(Material.LIME_CONCRETE, "§a아니오, 돌아가기"));
        p.openInventory(inv);
        plugin.sound().play(p, "open");
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (!(e.getInventory().getHolder() instanceof GuiHolder holder)) return;
        String id = holder.id();
        if (id == null || !id.startsWith("CONFIRM_CANCEL")) return;
        e.setCancelled(true);

        int slot = e.getRawSlot();
        String questId = extract(id);

        if (slot == 11) {
            plugin.core().cancelQuest(p, questId);
            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().openMain(p));
            return;
        }
        if (slot == 15) {
            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().openMain(p));
        }
    }

    private void fill(Inventory inv) {
        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = pane.getItemMeta();
        meta.setDisplayName(" ");
        pane.setItemMeta(meta);
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, pane);
    }

    private ItemStack themed(Material mat, String name) {
        ItemStack i = new ItemStack(mat);
        ItemMeta m = i.getItemMeta();
        m.setDisplayName(name);
        i.setItemMeta(m);
        return i;
    }

    private String extract(String holderId) {
        int c = holderId.indexOf(':');
        if (c < 0) return "";
        return holderId.substring(c + 1).trim().toLowerCase(Locale.ROOT);
    }
}
