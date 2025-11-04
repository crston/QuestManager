package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class GuiListener implements Listener {

    private final QuestManagerPlugin plugin;
    private final GuiManager gui;
    private final ConcurrentHashMap<UUID, Long> cooldown = new ConcurrentHashMap<>();

    public GuiListener(QuestManagerPlugin plugin, GuiManager gui) {
        this.plugin = plugin;
        this.gui = gui;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent e) {
        if (!(e.getPlayer() instanceof Player p)) return;
        if (!(e.getInventory().getHolder() instanceof GuiHolder)) return;
        safePlay(p, "open");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder)) return;
        e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        Inventory inv = e.getInventory();
        if (!(inv.getHolder() instanceof GuiHolder gh)) return;

        long now = System.currentTimeMillis();
        long last = cooldown.getOrDefault(p.getUniqueId(), 0L);
        if (now - last < 120) { e.setCancelled(true); return; }
        cooldown.put(p.getUniqueId(), now);

        e.setCancelled(true);
        int slot = e.getRawSlot();
        ClickType type = e.getClick();
        String kind = gh.getType();
        String head = kind.split(":", 2)[0];

        switch (head) {
            case "MAIN" -> handleMain(p, slot);
            case "AVAILABLE" -> handleAvailable(p, slot, type);
            case "LEADER" -> handleLeader(p, slot, type);
            case "QUEST_DETAIL" -> handleQuestDetail(p, kind, slot);
            case "STAGE_EDIT" -> handleStageEdit(p, inv, slot, type);
            case "REWARD" -> handleReward(p, slot);
            default -> {}
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onClose(InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player p)) return;
        if (!(e.getInventory().getHolder() instanceof GuiHolder)) return;
        cooldown.remove(p.getUniqueId());
    }

    private void handleMain(Player p, int slot) {
        if (slot == 20) gui.available().open(p, 0);
        else if (slot == 24) gui.leaderboard().open(p, 0);
        else if (slot == 8) { gui.toggleSortState(p); gui.openMain(p); }
        else safePlay(p, "click");
    }

    private void handleAvailable(Player p, int slot, ClickType type) {
        if (slot == 8) { gui.toggleSortState(p); gui.available().open(p, 0); return; }
        if (slot == 45) { gui.available().open(p, 0); return; }
        if (slot == 49) { gui.openMain(p); return; }
        if (slot == 53) { gui.available().open(p, 1); return; }

        ItemStack clicked = p.getOpenInventory().getItem(slot);
        if (clicked != null && clicked.hasItemMeta() && clicked.getItemMeta().hasDisplayName()) {
            String name = ChatColor.stripColor(clicked.getItemMeta().getDisplayName());
            gui.questDetail().open(p, name);
        }
    }

    private void handleLeader(Player p, int slot, ClickType type) {
        if (slot == 8) { gui.toggleSortState(p); gui.leaderboard().open(p, 0); }
        else if (slot == 45) gui.leaderboard().open(p, 0);
        else if (slot == 49) gui.openMain(p);
        else if (slot == 53) gui.leaderboard().open(p, 1);
    }

    private void handleQuestDetail(Player p, String kind, int slot) {
        String[] sp = kind.split(":", 2);
        String questId = sp.length > 1 ? sp[1] : "";
        if (slot == 21) {
            p.sendMessage("§a퀘스트 시작");
        } else if (slot == 22) {
            gui.confirm().open(p, "퀘스트를 취소하시겠습니까", () -> p.sendMessage("§c퀘스트 취소 완료"),
                    () -> gui.questDetail().open(p, questId));
        } else if (slot == 23) {
            gui.stage().open(p, questId);
        } else if (slot == 49) {
            gui.available().open(p, 0);
        } else if (slot == 8) {
            gui.toggleSortState(p);
            gui.questDetail().open(p, questId);
        }
    }

    private void handleStageEdit(Player p, Inventory inv, int slot, ClickType type) {
        String title = p.getOpenInventory().getTitle();

        String questId = extractQuestId(title);
        if (questId == null) return;
        if (slot == 4) {
            gui.stage().open(p, questId);
        } else if (slot == 7) {
            gui.stageRewards().open(p, questId, "0", new com.gmail.bobason01.questmanager.gui.stageedit.StageRewardsMenu.RewardData());
        } else if (slot == 49) {
            gui.questDetail().open(p, questId);
        }
    }

    private void handleReward(Player p, int slot) {
        if (slot == 49) gui.openMain(p);
    }

    private String extractQuestId(String title) {
        if (title == null) return null;
        int c = title.indexOf(':');
        if (c < 0) return null;
        return title.substring(c + 1).trim();
    }

    private void safePlay(Player p, String key) {
        try { plugin.sound().play(p, key); }
        catch (Throwable ignored) { p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1f); }
    }
}
