package com.gmail.bobason01.questmanager.core.quest;

import com.gmail.bobason01.questmanager.core.action.Action;
import com.gmail.bobason01.questmanager.core.condition.ConditionNode;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class Stage {

    private final String id;
    private String name;
    private List<String> lore;
    private String material;
    private int customModelData;

    private ConditionNode startConditions;
    private ConditionNode successConditions;
    private ConditionNode failConditions;

    private final List<Action> onStartActions;
    private final List<Action> onSuccessActions;
    private final List<Action> onFailActions;

    private long startTime;
    private long completeTime;
    private boolean completed;
    private boolean failed;

    public Stage(String id) {
        this.id = id.toLowerCase(Locale.ROOT);
        this.name = id;
        this.lore = new CopyOnWriteArrayList<>();
        this.material = "PAPER";
        this.customModelData = 0;
        this.onStartActions = new CopyOnWriteArrayList<>();
        this.onSuccessActions = new CopyOnWriteArrayList<>();
        this.onFailActions = new CopyOnWriteArrayList<>();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<String> getLore() {
        return lore;
    }

    public void setLore(List<String> lore) {
        this.lore = new CopyOnWriteArrayList<>(lore);
    }

    public String getMaterial() {
        return material;
    }

    public void setMaterial(String material) {
        this.material = material;
    }

    public int getCustomModelData() {
        return customModelData;
    }

    public void setCustomModelData(int customModelData) {
        this.customModelData = customModelData;
    }

    public ConditionNode getStartConditions() {
        return startConditions;
    }

    public void setStartConditions(ConditionNode startConditions) {
        this.startConditions = startConditions;
    }

    public ConditionNode getSuccessConditions() {
        return successConditions;
    }

    public void setSuccessConditions(ConditionNode successConditions) {
        this.successConditions = successConditions;
    }

    public ConditionNode getFailConditions() {
        return failConditions;
    }

    public void setFailConditions(ConditionNode failConditions) {
        this.failConditions = failConditions;
    }

    public List<Action> getOnStartActions() {
        return onStartActions;
    }

    public List<Action> getOnSuccessActions() {
        return onSuccessActions;
    }

    public List<Action> getOnFailActions() {
        return onFailActions;
    }

    public void addStartAction(Action action) {
        if (action != null) onStartActions.add(action);
    }

    public void addSuccessAction(Action action) {
        if (action != null) onSuccessActions.add(action);
    }

    public void addFailAction(Action action) {
        if (action != null) onFailActions.add(action);
    }

    public boolean canStart(Player player) {
        return startConditions == null || startConditions.evaluate(player, null);
    }

    public boolean checkSuccess(Player player) {
        return successConditions == null || successConditions.evaluate(player, null);
    }

    public boolean checkFail(Player player) {
        return failConditions != null && failConditions.evaluate(player, null);
    }

    public void start(Player player) {
        startTime = System.currentTimeMillis();
        completed = false;
        failed = false;
        for (Action a : onStartActions) {
            a.execute(player);
        }
    }

    public void complete(Player player) {
        completed = true;
        completeTime = System.currentTimeMillis();
        for (Action a : onSuccessActions) {
            a.execute(player);
        }
    }

    public void fail(Player player) {
        failed = true;
        completeTime = System.currentTimeMillis();
        for (Action a : onFailActions) {
            a.execute(player);
        }
    }

    public boolean isCompleted() {
        return completed;
    }

    public boolean isFailed() {
        return failed;
    }

    public long getStartTime() {
        return startTime;
    }

    public long getCompleteTime() {
        return completeTime;
    }

    public Stage copy() {
        Stage s = new Stage(id);
        s.name = name;
        s.lore = new CopyOnWriteArrayList<>(lore);
        s.material = material;
        s.customModelData = customModelData;
        s.startConditions = startConditions;
        s.successConditions = successConditions;
        s.failConditions = failConditions;
        s.onStartActions.addAll(onStartActions);
        s.onSuccessActions.addAll(onSuccessActions);
        s.onFailActions.addAll(onFailActions);
        return s;
    }

    @Override
    public String toString() {
        return "Stage{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", completed=" + completed +
                ", failed=" + failed +
                '}';
    }
}
