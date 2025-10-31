package com.gmail.bobason01.questmanager.core.action;

import org.bukkit.entity.Player;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class CompositeAction extends Action {

    private final List<Action> actions;

    public CompositeAction(String id) {
        super(id);
        this.actions = new CopyOnWriteArrayList<>();
    }

    public void addAction(Action action) {
        if (action != null) actions.add(action);
    }

    public List<Action> getActions() {
        return actions;
    }

    @Override
    public void execute(Player player) {
        for (Action a : actions) {
            try {
                a.execute(player);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public String toString() {
        return "CompositeAction{" +
                "actions=" + actions.size() +
                '}';
    }
}
