package com.gmail.bobason01.questmanager.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * StageEditListener.ChatInput
 * - 채팅 입력을 기다리고, 입력을 GUI 콜백으로 전달.
 * - Paper/Spigot 자동 감지 + 채팅 완전 캔슬.
 */
public final class StageEditListener implements Listener {

    public StageEditListener(Plugin plugin) {
        Bukkit.getPluginManager().registerEvents(new ChatInput(plugin), plugin);
    }

    // ==========================================================
    public static final class ChatInput implements Listener {
        private static Plugin plugin;
        private static final Map<UUID, BiConsumer<Player, String>> WAITING = new ConcurrentHashMap<>();

        public ChatInput(Plugin pl) {
            plugin = pl;
            registerPaperBridge(pl);
        }

        /**
         * 플레이어의 입력을 대기
         */
        public static void await(Plugin pl, Player p, String prompt, BiConsumer<Player, String> callback) {
            p.sendMessage("§d" + prompt);
            p.sendMessage("§7(입력 취소: cancel / 취소)");
            WAITING.put(p.getUniqueId(), callback);
        }

        public static void clear(Player p) {
            WAITING.remove(p.getUniqueId());
        }

        // ────────────────────────────────────────────────
        // Spigot: AsyncPlayerChatEvent
        @EventHandler(priority = EventPriority.HIGHEST)
        public void onLegacyChat(AsyncPlayerChatEvent e) {
            Player p = e.getPlayer();
            BiConsumer<Player, String> cb = WAITING.remove(p.getUniqueId());
            if (cb == null) return;

            e.setCancelled(true); // 전역 채팅 차단
            String msg = e.getMessage();
            Bukkit.getScheduler().runTask(plugin, () -> handleInput(p, msg, cb));
        }

        // ────────────────────────────────────────────────
        // Paper: AsyncChatEvent (리플렉션 등록)
        @SuppressWarnings("unchecked")
        private static void registerPaperBridge(Plugin pl) {
            try {
                Class<? extends Event> paperClass = (Class<? extends Event>)
                        Class.forName("io.papermc.paper.event.player.AsyncChatEvent");

                Bukkit.getPluginManager().registerEvent(
                        paperClass,
                        new ChatInput(pl),
                        EventPriority.HIGHEST,
                        (listener, event) -> {
                            try {
                                Method getPlayer = paperClass.getMethod("getPlayer");
                                Method message = paperClass.getMethod("message");
                                Method cancel = paperClass.getMethod("setCancelled", boolean.class);

                                Player player = (Player) getPlayer.invoke(event);
                                Object comp = message.invoke(event);
                                String plain = PlainTextComponentSerializer.plainText()
                                        .serialize((Component) comp);

                                BiConsumer<Player, String> cb = WAITING.remove(player.getUniqueId());
                                if (cb == null) return;

                                cancel.invoke(event, true); // 전역 채팅 차단
                                Bukkit.getScheduler().runTask(pl, () -> handleInput(player, plain, cb));
                            } catch (Throwable t) {
                                t.printStackTrace();
                            }
                        },
                        pl,
                        true
                );

                Bukkit.getLogger().info("[QuestManager] Paper AsyncChatEvent hook enabled.");
            } catch (ClassNotFoundException ex) {
                Bukkit.getLogger().info("[QuestManager] Running on non-Paper server (legacy chat mode).");
            }
        }

        // ────────────────────────────────────────────────
        private static void handleInput(Player p, String msg, BiConsumer<Player, String> cb) {
            if (msg == null) {
                p.sendMessage("§7입력이 감지되지 않았습니다.");
                return;
            }
            String trimmed = msg.trim();
            if (trimmed.equalsIgnoreCase("cancel") || trimmed.equals("취소")) {
                p.sendMessage("§7입력이 취소되었습니다.");
                return;
            }
            try {
                cb.accept(p, trimmed);
            } catch (Throwable t) {
                t.printStackTrace();
                p.sendMessage("§c입력 처리 중 오류가 발생했습니다.");
            }
        }
    }
}
