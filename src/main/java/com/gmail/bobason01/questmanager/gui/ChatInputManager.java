package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public final class ChatInputManager implements Listener {

    private final QuestManagerPlugin plugin;
    private final Map<UUID, Consumer<String>> waiting = new ConcurrentHashMap<>();
    private final Map<UUID, ConfirmPair> confirm = new ConcurrentHashMap<>();

    public ChatInputManager(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void await(Player p, String prompt, Consumer<String> callback) {
        cancelIfWaiting(p);
        p.sendMessage(prompt);
        waiting.put(p.getUniqueId(), callback);
    }

    public void awaitConfirm(Player p, String prompt, Runnable yes, Runnable no) {
        cancelIfWaiting(p);
        p.sendMessage(prompt);
        confirm.put(p.getUniqueId(), new ConfirmPair(yes, no));
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent e) {
        Player p = e.getPlayer();
        UUID u = p.getUniqueId();
        Consumer<String> cb = waiting.remove(u);
        if (cb != null) {
            e.setCancelled(true);
            String msg = e.getMessage();
            Bukkit.getScheduler().runTask(plugin, () -> cb.accept(msg));
            return;
        }
        ConfirmPair pair = confirm.remove(u);
        if (pair != null) {
            e.setCancelled(true);
            String s = e.getMessage().toLowerCase(Locale.ROOT);
            Runnable run = (s.equals("y")||s.equals("yes")) ? pair.yes : pair.no;
            Bukkit.getScheduler().runTask(plugin, run);
        }
    }

    public boolean isAwaiting(Player p) {
        UUID u = p.getUniqueId();
        return waiting.containsKey(u) || confirm.containsKey(u);
    }

    public void cancelIfWaiting(Player p) {
        UUID u = p.getUniqueId();
        waiting.remove(u);
        confirm.remove(u);
    }

    public void shutdown() {
        waiting.clear();
        confirm.clear();
    }

    private record ConfirmPair(Runnable yes, Runnable no) {}
}
