package com.gmail.bobason01.questmanager.gui;

import java.util.*;

public final class StageEditSession {
    public final UUID playerId;
    public final String questId;
    public final String stageId;
    public String eventType;
    public String conditionKey;
    public CompareOp compareOp = CompareOp.EQ;
    public String conditionValue;
    public boolean gpsEnabled = false;
    public int gpsRadius = 0;
    public String stageName = "";
    public String stageLore = "";
    public String stageMaterial = "STONE";
    public int stageModelData = 0;
    public boolean actionbarEnabled = false;
    public String actionbarText = "none";
    public int actionbarCooldown = 0;
    public boolean titleEnabled = false;
    public String titleText = "none";
    public int titleCooldown = 0;
    public List<String> onSuccessActions = new ArrayList<>();
    public List<String> onFailActions = new ArrayList<>();
    public List<String> onStartActions = new ArrayList<>();
    public String iconAvailable = "LIME_STAINED_GLASS_PANE";
    public String iconRunning = "YELLOW_STAINED_GLASS_PANE";
    public String iconReadyToComplete = "EMERALD";
    public String iconCompleted = "DIAMOND";
    public String iconRepeatable = "CLOCK";
    public String iconCooldown = "GRAY_DYE";
    public String partyPolicy = "INDIVIDUAL";
    public boolean gpsPointSet = false;
    public double gpsX = 0;
    public double gpsY = 0;
    public double gpsZ = 0;
    public String gpsWorld = "";
    public String progressActionbarFormat = "none";
    public String progressTitleFormat = "none";
    public TargetBasis basis = TargetBasis.SELF;
    public String customTargetVar = "getPlayer()";
    public final List<String> customVarToCapture = new ArrayList<>();
    public StageEditSession(UUID playerId, String questId, String stageId) {
        this.playerId = playerId; this.questId = questId; this.stageId = stageId;
    }
}
