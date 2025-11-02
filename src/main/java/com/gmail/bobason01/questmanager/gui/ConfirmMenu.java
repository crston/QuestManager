package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ConfirmMenu
 * - 예/아니오 GUI 확인창
 * - TPS 친화적 / 안전한 비동기-동기 연동
 */
public final class ConfirmMenu {

    private final QuestManagerPlugin plugin;
    private final Map<UUID, Runnable[]> actions = new ConcurrentHashMap<>();

    public ConfirmMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player p, String title, Runnable yesAction, Runnable noAction) {
        Inventory inv = Bukkit.createInventory(new GuiHolder("CONFIRM_GENERIC"), 27, title);

        inv.setItem(11, create(Material.LIME_CONCRETE, "§a예"));
        inv.setItem(15, create(Material.RED_CONCRETE, "§c아니오"));

        p.openInventory(inv);
        actions.put(p.getUniqueId(), new Runnable[]{yesAction, noAction});
        plugin.sound().play(p, "open");
    }

    public void click(Player p, Inventory inv, int slot) {
        UUID id = p.getUniqueId();
        Runnable[] act = actions.remove(id);
        if (act == null) return;

        switch (slot) {
            case 11 -> {
                plugin.sound().play(p, "click_confirm");
                p.closeInventory();
                Bukkit.getScheduler().runTask(plugin, act[0]);
            }
            case 15 -> {
                plugin.sound().play(p, "click_cancel");
                p.closeInventory();
                Bukkit.getScheduler().runTask(plugin, act[1]);
            }
        }
    }

    private ItemStack create(Material mat, String name) {
        ItemStack i = new ItemStack(mat);
        ItemMeta m = i.getItemMeta();
        m.setDisplayName(name);
        i.setItemMeta(m);
        return i;
    }
}
