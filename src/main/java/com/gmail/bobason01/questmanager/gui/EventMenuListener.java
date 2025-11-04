package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.gui.event.EventConfig;
import com.gmail.bobason01.questmanager.gui.event.Operator;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * EventMenuListener
 * - EVENT_LIST / EVENT_DETAIL / CUSTOM_EVENT 세 화면 처리
 * - ChatInputManager의 최신 API 사용
 * - static/non-static 호출 혼동 문제 수정
 */
public final class EventMenuListener implements Listener {

    private final GuiManager gui;
    private final Saver saver;

    public interface Saver {
        void apply(Player p, String questId, String stageId, EventConfig cfg);
    }

    public EventMenuListener(GuiManager gui, Saver saver) {
        this.gui = gui;
        this.saver = saver;
        Bukkit.getPluginManager().registerEvents(this, Bukkit.getPluginManager().getPlugins()[0]);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (!(e.getInventory().getHolder() instanceof GuiHolder h)) return;
        String id = h.id();
        if (!(id.equals("EVENT_LIST") || id.equals("EVENT_DETAIL") || id.equals("CUSTOM_EVENT"))) return;

        e.setCancelled(true);
        if (e.getClickedInventory() == null) return;
        ItemStack it = e.getCurrentItem();
        if (it == null || it.getType() == Material.AIR) return;

        // ===== EVENT LIST =====
        if (id.equals("EVENT_LIST")) {
            int slot = e.getRawSlot();
            if (slot == 45) {
                QuestEventMenu.Session s = QuestEventMenu.session(p);
                if (s == null || s.page <= 0) return;
                gui.sound(p, "page");
                QuestEventMenu.open(gui, p, s.questId, s.stageId, s.page - 1, s.query);
                return;
            }
            if (slot == 49) {
                gui.sound(p, "edit");
                ChatInputManager.request(p, "event_search", msg -> {
                    Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugins()[0], () -> {
                        QuestEventMenu.Session s = QuestEventMenu.session(p);
                        if (s == null) return;
                        s.page = 0;
                        QuestEventMenu.open(gui, p, s.questId, s.stageId, 0, msg);
                    });
                }, () -> {
                    Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugins()[0], () -> {
                        QuestEventMenu.Session s = QuestEventMenu.session(p);
                        if (s == null) return;
                        QuestEventMenu.open(gui, p, s.questId, s.stageId, s.page, s.query);
                    });
                });
                return;
            }
            if (slot == 53) {
                QuestEventMenu.Session s = QuestEventMenu.session(p);
                if (s == null) return;
                List<String> base = gui.searchEvents(Arrays.asList(
                        "BLOCK_BREAK", "BLOCK_PLACE", "PLAYER_JOIN", "PLAYER_QUIT",
                        "KILL_ENTITY", "FISH_CATCH", "INVENTORY_CLICK", "INTERACT",
                        "MOVE", "DAMAGE", "DEATH", "CRAFT", "SMELT", "CUSTOM_EVENT"
                ), s.query);
                if ((s.page + 1) * 21 >= base.size()) return;
                gui.sound(p, "page");
                QuestEventMenu.open(gui, p, s.questId, s.stageId, s.page + 1, s.query);
                return;
            }

            int r = slot / 9, c = slot % 9;
            if (r >= 1 && r <= 3 && c >= 1 && c <= 7) {
                String name = it.getItemMeta() != null ? it.getItemMeta().getDisplayName() : "";
                String ev = name.replace("§f", "").trim();
                gui.sound(p, "open");
                QuestEventMenu.setEventAndOpenDetail(gui, p, ev);
            }
            return;
        }

        // ===== EVENT DETAIL =====
        if (id.equals("EVENT_DETAIL")) {
            int slot = e.getRawSlot();
            QuestEventMenu.Session s = QuestEventMenu.session(p);
            if (s == null) return;

            switch (slot) {
                case 10 -> {
                    gui.sound(p, "open");
                    QuestEventMenu.open(gui, p, s.questId, s.stageId, 0, "");
                }
                case 12 -> {
                    gui.sound(p, "edit");
                    ChatInputManager.request(p, "check_key", msg -> {
                        Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugins()[0], () -> {
                            s.config.checkKey = msg;
                            QuestEventMenu.openDetail(gui, p, null);
                        });
                    }, () -> Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugins()[0],
                            () -> QuestEventMenu.openDetail(gui, p, null)));
                }
                case 14 -> {
                    gui.sound(p, "edit");
                    Operator[] ops = Operator.values();
                    int idx = 0;
                    for (int i = 0; i < ops.length; i++) if (ops[i] == s.config.operator) { idx = i; break; }
                    s.config.operator = ops[(idx + 1) % ops.length];
                    QuestEventMenu.openDetail(gui, p, null);
                }
                case 16 -> {
                    gui.sound(p, "edit");
                    ChatInputManager.request(p, "compare_value", msg -> {
                        Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugins()[0], () -> {
                            s.config.valueRaw = msg;
                            QuestEventMenu.openDetail(gui, p, null);
                        });
                    }, () -> Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugins()[0],
                            () -> QuestEventMenu.openDetail(gui, p, null)));
                }
                case 28 -> {
                    gui.sound(p, "open");
                    s.config.custom = true;
                    gui.customEvent().open(p);
                }
                case 30 -> {
                    gui.sound(p, "edit");
                    s.config.basis = s.config.basis == null ? Basis.SELF : s.config.basis.next();
                    QuestEventMenu.openDetail(gui, p, null);
                }
                case 32 -> {
                    gui.sound(p, "edit");
                    ChatInputManager.request(p, "actionbar", msg -> {
                        Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugins()[0], () -> {
                            s.config.actionbar = (msg == null || msg.isBlank()) ? "none" : msg;
                            QuestEventMenu.openDetail(gui, p, null);
                        });
                    }, () -> Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugins()[0],
                            () -> QuestEventMenu.openDetail(gui, p, null)));
                }
                case 34 -> {
                    gui.sound(p, "edit");
                    ChatInputManager.request(p, "titlemsg", msg -> {
                        Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugins()[0], () -> {
                            s.config.titlemsg = (msg == null || msg.isBlank()) ? "none" : msg;
                            QuestEventMenu.openDetail(gui, p, null);
                        });
                    }, () -> Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugins()[0],
                            () -> QuestEventMenu.openDetail(gui, p, null)));
                }
                case 45 -> {
                    gui.sound(p, "open");
                    QuestEventMenu.open(gui, p, s.questId, s.stageId, 0, "");
                }
                case 49 -> {
                    gui.sound(p, "open");
                    if (saver != null) saver.apply(p, s.questId, s.stageId, s.config.copy());
                    p.closeInventory();
                }
            }
            return;
        }

        // ===== CUSTOM EVENT =====
        if (id.equals("CUSTOM_EVENT")) {
            int slot = e.getRawSlot();
            if (slot == 45) {
                QuestEventMenu.Session s = QuestEventMenu.session(p);
                if (s == null) return;
                gui.sound(p, "open");
                QuestEventMenu.openDetail(gui, p, null);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder h)) return;
        String id = h.id();
        if (id.equals("EVENT_LIST") || id.equals("EVENT_DETAIL") || id.equals("CUSTOM_EVENT")) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onClose(InventoryCloseEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder h)) return;
        String id = h.id();
        if (!(id.equals("EVENT_LIST") || id.equals("EVENT_DETAIL") || id.equals("CUSTOM_EVENT"))) return;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onQuit(PlayerQuitEvent e) {
        ChatInputManager.cancelFor(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent e) {
        if (ChatInputManager.handleChat(e.getPlayer(), e.getMessage())) {
            e.setCancelled(true);
        }
    }
}
