package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * StageEditListener
 * This class only provides ChatInput helper used by GUI editors.
 * Keep comments ASCII only.
 */
public final class StageEditListener implements Listener {

    private final QuestManagerPlugin plugin;
    private final Bridge bridge;

    public interface Bridge {
        default void deleteStage(Player p, String questId, String stageId) {}
        default void deleteQuest(Player p, String questId) {}
        default void saveConditions(Player p, String questId, String stageId,
                                    java.util.List<com.gmail.bobason01.questmanager.gui.stageedit.Condition> start,
                                    java.util.List<com.gmail.bobason01.questmanager.gui.stageedit.Condition> success,
                                    java.util.List<com.gmail.bobason01.questmanager.gui.stageedit.Condition> fail) {}
        default void saveRewards(Player p, String questId, String stageId,
                                 com.gmail.bobason01.questmanager.gui.stageedit.StageRewardsMenu.RewardData data) {}
        default void reopenStageEditor(Player p, String questId, String stageId) {}
    }

    public StageEditListener(QuestManagerPlugin plugin, Bridge bridge) {
        this.plugin = plugin;
        this.bridge = bridge;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    /** Expose for other parts if needed */
    public Bridge bridge() { return bridge; }

    /**
     * Static chat input helper. Register once with init(plugin).
     */
    public static final class ChatInput implements Listener {

        private static QuestManagerPlugin plugin;
        private static ChatInput instance;

        private static final class Pending {
            String key;
            Consumer<String> onInputSimple;
            Runnable onCancel;
            BiConsumer<Player, String> onInputBi;
            String prompt;
        }

        private static final Map<UUID, Pending> pendings = new ConcurrentHashMap<>();

        private ChatInput(QuestManagerPlugin pl) { plugin = pl; }

        public static synchronized void init(QuestManagerPlugin pl) {
            if (instance == null) {
                instance = new ChatInput(pl);
                Bukkit.getPluginManager().registerEvents(instance, pl);
            } else {
                plugin = pl;
            }
        }

        public static boolean isWaiting(Player p) {
            return p != null && pendings.containsKey(p.getUniqueId());
        }

        public static void cancel(Player p) {
            if (p == null) return;
            pendings.remove(p.getUniqueId());
        }

        /**
         * Simple request API used by StageConditionsMenu.Chat.request
         * key is informational only.
         */
        public static void request(Player p, String key, Consumer<String> onInput, Runnable onCancel) {
            if (p == null) return;
            if (plugin == null) return;
            Pending pd = new Pending();
            pd.key = key == null ? "input" : key;
            pd.onInputSimple = onInput;
            pd.onCancel = onCancel;
            pendings.put(p.getUniqueId(), pd);
            p.sendMessage("Type your input in chat. Type /cancel to abort.");
        }

        /**
         * Await with prompt and bi-consumer. Used by various menus.
         */
        public static void await(QuestManagerPlugin pl, Player p, String prompt, BiConsumer<Player, String> onInput) {
            if (p == null) return;
            if (pl != null) plugin = pl;
            if (plugin == null) return;
            Pending pd = new Pending();
            pd.key = "await";
            pd.onInputBi = onInput;
            pd.prompt = prompt;
            pendings.put(p.getUniqueId(), pd);
            if (prompt != null && !prompt.isBlank()) p.sendMessage(prompt);
            p.sendMessage("Type your input in chat. Type /cancel to abort.");
        }

        @EventHandler
        public void onChat(AsyncPlayerChatEvent e) {
            Player p = e.getPlayer();
            Pending pd = pendings.get(p.getUniqueId());
            if (pd == null) return;
            e.setCancelled(true);
            final String msg = e.getMessage() == null ? "" : e.getMessage().trim();

            if (msg.equalsIgnoreCase("/cancel") || msg.equalsIgnoreCase("cancel") || msg.equals("취소")) {
                pendings.remove(p.getUniqueId());
                Runnable onCancel = pd.onCancel;
                if (onCancel != null) {
                    Bukkit.getScheduler().runTask(plugin, onCancel);
                } else {
                    Bukkit.getScheduler().runTask(plugin, () -> p.sendMessage("Canceled."));
                }
                return;
            }

            pendings.remove(p.getUniqueId());

            if (pd.onInputSimple != null) {
                Consumer<String> cb = pd.onInputSimple;
                Bukkit.getScheduler().runTask(plugin, () -> {
                    try { cb.accept(msg); } catch (Throwable ignored) {}
                });
                return;
            }

            if (pd.onInputBi != null) {
                BiConsumer<Player, String> cb = pd.onInputBi;
                Bukkit.getScheduler().runTask(plugin, () -> {
                    try { cb.accept(p, msg); } catch (Throwable ignored) {}
                });
            }
        }

        @EventHandler
        public void onQuit(PlayerQuitEvent e) {
            pendings.remove(e.getPlayer().getUniqueId());
        }
    }
}
