package com.gmail.bobason01.questmanager.listener;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.variable.VariableManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import java.util.UUID;

public final class PlayerLifecycleListener implements Listener {
    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        if (QuestManagerPlugin.getInstance().getCore() != null) QuestManagerPlugin.getInstance().getCore().clearPlayer(id);
        VariableManager.clear(id);
    }
}
