package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.Inventory;

import java.util.Locale;

public final class GuiListener implements Listener {

    private final QuestManagerPlugin plugin;

    public GuiListener(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent e) {
        if (!(e.getPlayer() instanceof Player p)) return;
        if (!(e.getInventory().getHolder() instanceof GuiHolder)) return;
        plugin.sound().play(p, "open");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof GuiHolder) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        Inventory top = e.getView().getTopInventory();
        if (!(top.getHolder() instanceof GuiHolder holder)) return;
        if (e.getClickedInventory() == null) { e.setCancelled(true); return; }

        boolean clickedTop = e.getClickedInventory().equals(top);
        if (!clickedTop) {
            if (e.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY) e.setCancelled(true);
            return;
        }

        e.setCancelled(true);
        int slot = e.getSlot();
        ClickType type = e.getClick();

        try {
            switch (holder.id().toUpperCase(Locale.ROOT)) {
                case "QUEST_LIST" -> handleQuestList(p, top, slot, type);
                case "QUEST_EDIT" -> handleQuestEdit(p, e, slot, type);
                case "STAGE_EDIT" -> handleStageEdit(p, e, slot, type);
                case "STAGE_EVENT" -> handleStageEvent(p, e, slot, type);
                case "LEADER" -> {
                    plugin.sound().play(p, "click_generic");
                    plugin.gui().leaders().click(p, top, slot);
                }
                default -> {}
            }
        } catch (Exception ex) {
            p.sendMessage("§cGUI 처리 중 오류: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent e) {
        Inventory inv = e.getInventory();
        if (!(inv.getHolder() instanceof GuiHolder)) return;
        if (!(e.getPlayer() instanceof Player p)) return;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!(p.getOpenInventory().getTopInventory().getHolder() instanceof GuiHolder)) {
                if (!plugin.chat().isAwaiting(p)) plugin.chat().cancelIfWaiting(p);
            }
        }, 2L);
    }

    private void handleQuestList(Player p, Inventory inv, int slot, ClickType type) {
        if (slot == 48) {
            plugin.sound().play(p, "click_generic");
            plugin.gui().list().click(p, inv, slot, type);
            return;
        }
        plugin.sound().play(p, isNavSlot(slot) ? "navigate" : "click_generic");
        plugin.gui().list().click(p, inv, slot, type);
    }

    private void handleQuestEdit(Player p, InventoryClickEvent e, int slot, ClickType type) {
        String title = e.getView().getTitle();
        String qname = parseQuestNameFromEditTitle(title);
        if (qname == null) { plugin.sound().play(p, "error"); return; }
        QuestDefinition def = plugin.repo().all().stream()
                .filter(d -> ChatColor.stripColor(d.getName()).equals(ChatColor.stripColor(qname)))
                .findFirst().orElse(null);
        if (def == null) { plugin.sound().play(p, "error"); return; }
        plugin.gui().edit().click(p, def, slot, type);
    }

    private void handleStageEdit(Player p, InventoryClickEvent e, int slot, ClickType type) {
        String title = e.getView().getTitle();
        String questId = parseQuestIdFromStageTitle(title);
        if (questId == null) { plugin.sound().play(p, "error"); return; }
        plugin.gui().stage().click(p, questId, slot, type);
    }

    private void handleStageEvent(Player p, InventoryClickEvent e, int slot, ClickType type) {
        String title = e.getView().getTitle();
        String[] ctx = parseQuestAndStageFromEventTitle(title);
        if (ctx == null) { plugin.sound().play(p, "error"); return; }
        plugin.gui().event().click(p, ctx[0], ctx[1], slot, type);
    }

    private boolean isNavSlot(int slot) {
        return slot == 45 || slot == 53 || slot == 32 || slot == 49;
    }

    private String parseQuestNameFromEditTitle(String title) {
        if (title == null) return null;
        String plain = ChatColor.stripColor(title);
        int idx = plain.indexOf(":");
        if (idx < 0) return null;
        String name = plain.substring(idx + 1).trim();
        return name.isEmpty() ? null : name;
    }

    private String parseQuestIdFromStageTitle(String title) {
        if (title == null) return null;
        String plain = ChatColor.stripColor(title);
        int idx = plain.indexOf(" ");
        if (idx <= 0) return plain;
        return plain.substring(0, idx).trim();
    }

    private String[] parseQuestAndStageFromEventTitle(String title) {
        if (title == null) return null;
        String plain = ChatColor.stripColor(title);
        int sep = plain.indexOf("::");
        if (sep <= 0) return null;
        String q = plain.substring(0, sep).trim();
        String s = plain.substring(sep + 2).trim();
        if (q.isEmpty() || s.isEmpty()) return null;
        return new String[]{q, s};
    }
}
