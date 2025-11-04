package com.gmail.bobason01.questmanager.core.action;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class DelayAction extends Action {
    private final long delayTicks;
    private final Action next;

    public DelayAction(String id, long delayTicks, Action next) {
        super(id);
        this.delayTicks = delayTicks;
        this.next = next;
    }

    @Override
    public void execute(Player player) {
        if (next == null) return;
        Bukkit.getScheduler().runTaskLater(
                QuestManagerPlugin.getInstance(),
                () -> next.execute(player),
                delayTicks
        );
    }
}
