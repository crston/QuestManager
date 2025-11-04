package com.gmail.bobason01.questmanager.gui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * ChatInput
 * - 모든 GUI에서 채팅 입력을 안전하게 처리
 * - 취소 가능 / 외부 이벤트에서도 handle() 가능
 * - Java 8 완전 호환 (isBlank() → trim().isEmpty())
 */
public final class ChatInput implements Listener {

    private static ChatInput instance;
    private final JavaPlugin plugin;
    private final Map<UUID, ChatSession> waiting = new ConcurrentHashMap<>();

    public ChatInput(JavaPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
        instance = this;
    }

    public static ChatInput get() {
        return instance;
    }

    /**
     * 플레이어 채팅 입력 대기
     * @param player 플레이어
     * @param prompt 안내 메시지
     * @param callback 입력 처리 콜백
     */
    public void await(Player player, String prompt, BiConsumer<Player, String> callback) {
        player.closeInventory();
        player.sendMessage(prompt);
        waiting.put(player.getUniqueId(), new ChatSession(callback, null));
    }

    /**
     * request - 취소 콜백까지 지원
     */
    public void request(Player player, String prompt, Consumer<String> onInput, Runnable onCancel) {
        player.closeInventory();
        player.sendMessage(prompt);
        waiting.put(player.getUniqueId(), new ChatSession(
                (p, msg) -> onInput.accept(msg),
                onCancel
        ));
    }

    /**
     * cancel - 외부에서 수동 취소
     */
    public void cancel(Player player) {
        if (player == null) return;
        waiting.remove(player.getUniqueId());
    }

    /**
     * handle - 외부에서 입력 직접 처리 (true 반환 시 이벤트 취소 필요)
     */
    public boolean handle(Player player, String message) {
        if (player == null) return false;
        ChatSession session = waiting.remove(player.getUniqueId());
        if (session == null) return false;

        if (message.equalsIgnoreCase("cancel") || message.equalsIgnoreCase("취소")) {
            if (session.onCancel != null) {
                Bukkit.getScheduler().runTask(plugin, session.onCancel);
            }
            player.sendMessage("§7입력이 취소되었습니다.");
            return true;
        }

        if (session.onInput != null) {
            Bukkit.getScheduler().runTask(plugin, () -> session.onInput.accept(player, message));
        }
        return true;
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent e) {
        Player p = e.getPlayer();
        UUID id = p.getUniqueId();
        ChatSession session = waiting.get(id);
        if (session == null) return;

        e.setCancelled(true);
        handle(p, e.getMessage());
    }

    private static final class ChatSession {
        final BiConsumer<Player, String> onInput;
        final Runnable onCancel;

        ChatSession(BiConsumer<Player, String> onInput, Runnable onCancel) {
            this.onInput = onInput;
            this.onCancel = onCancel;
        }
    }
    public static void init(JavaPlugin plugin) {
        if (instance == null) {
            instance = new ChatInput(plugin);
        }
    }
}
