package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ConfirmMenu
 * - 예/아니오 확인창
 * - 두 가지 API를 모두 지원
 *   1) open(player, title, Runnable yes, Runnable no)
 *   2) open(player, title, Handler handler)
 * - GuiClickListener 에서 confirm().click(...) 으로 위임 처리 가능
 */
public final class ConfirmMenu {

    public interface Handler {
        void onYes(Player p);
        void onNo(Player p);
    }

    private final QuestManagerPlugin plugin;

    // 플레이어별 대기중 액션 저장
    private final Map<UUID, Runnable> yesActions = new ConcurrentHashMap<>();
    private final Map<UUID, Runnable> noActions = new ConcurrentHashMap<>();
    private final Map<UUID, Handler> handlers = new ConcurrentHashMap<>();

    public ConfirmMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player p, String title, Runnable yesAction, Runnable noAction) {
        clearAll(p.getUniqueId());
        if (yesAction != null) yesActions.put(p.getUniqueId(), yesAction);
        if (noAction != null) noActions.put(p.getUniqueId(), noAction);
        openInventory(p, title);
    }

    public void open(Player p, String title, Handler handler) {
        clearAll(p.getUniqueId());
        if (handler != null) handlers.put(p.getUniqueId(), handler);
        openInventory(p, title);
    }

    public void click(Player p, Inventory inv, int slot) {
        if (!(inv.getHolder() instanceof GuiHolder holder)) return;
        String id = holder.id();
        if (id == null || !id.startsWith("CONFIRM_")) return;

        // 예
        if (slot == 11) {
            try {
                Handler h = handlers.remove(p.getUniqueId());
                if (h != null) {
                    h.onYes(p);
                } else {
                    Runnable r = yesActions.remove(p.getUniqueId());
                    if (r != null) r.run();
                }
            } catch (Throwable ignored) {}
            finally {
                clearAll(p.getUniqueId());
                p.closeInventory();
            }
            return;
        }

        // 아니오
        if (slot == 15) {
            try {
                Handler h = handlers.remove(p.getUniqueId());
                if (h != null) {
                    h.onNo(p);
                } else {
                    Runnable r = noActions.remove(p.getUniqueId());
                    if (r != null) r.run();
                }
            } catch (Throwable ignored) {}
            finally {
                clearAll(p.getUniqueId());
                p.closeInventory();
            }
        }
    }

    private void openInventory(Player p, String title) {
        String t = title == null ? "Confirm" : title;
        Inventory inv = Bukkit.createInventory(new GuiHolder("CONFIRM_GENERIC"), 27, t);
        ((GuiHolder) inv.getHolder()).setInventory(inv);

        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta pm = pane.getItemMeta(); pm.setDisplayName(" "); pane.setItemMeta(pm);
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, pane);

        inv.setItem(11, themed(Material.LIME_CONCRETE, "§a예"));
        inv.setItem(15, themed(Material.RED_CONCRETE, "§c아니오"));

        try { plugin.sound().play(p, "open"); } catch (Throwable ignored) {}
        p.openInventory(inv);
    }

    private ItemStack themed(Material m, String name) {
        ItemStack it = new ItemStack(m);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName(name);
        it.setItemMeta(im);
        return it;
    }

    private void clearAll(UUID id) {
        yesActions.remove(id);
        noActions.remove(id);
        handlers.remove(id);
    }
}
