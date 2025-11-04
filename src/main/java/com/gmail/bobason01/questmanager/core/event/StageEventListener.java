package com.gmail.bobason01.questmanager.core.event;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.condition.ConditionEvaluator;
import com.gmail.bobason01.questmanager.core.progress.QuestProgress;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import com.gmail.bobason01.questmanager.core.quest.QuestManager;
import com.gmail.bobason01.questmanager.core.quest.QuestStage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.List;

/**
 * StageEventListener
 * - 플레이어의 행동 이벤트를 감지하고 퀘스트 조건 충족 시 자동 진행 처리
 */
public final class StageEventListener implements Listener {

    private final QuestManagerPlugin plugin;
    private final QuestManager questManager;

    public StageEventListener(QuestManagerPlugin plugin, QuestManager questManager) {
        this.plugin = plugin;
        this.questManager = questManager;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        handle(e.getPlayer(), e);
    }

    @EventHandler
    public void onKill(EntityDeathEvent e) {
        if (e.getEntity().getKiller() != null)
            handle(e.getEntity().getKiller(), e);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        handle(e.getPlayer(), e);
    }

    @EventHandler
    public void onFish(PlayerFishEvent e) {
        handle(e.getPlayer(), e);
    }

    private void handle(Player player, org.bukkit.event.Event e) {
        String trigger = ConditionEventMap.from(e);
        if (trigger == null) return;

        // 진행 중인 퀘스트 목록 순회
        List<QuestProgress> progresses = plugin.progress().list(player.getUniqueId());
        for (QuestProgress prog : progresses) {
            if (!prog.isActive()) continue;

            QuestDefinition def = plugin.repo().get(prog.getQuestId());
            if (def == null) continue;

            QuestStage stage = def.getStageByIndex(prog.getStageIndex());
            if (stage == null) continue;

            // 이벤트 트리거 매칭
            if (trigger.equalsIgnoreCase(stage.getEvent())) {
                Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                    // static 유틸 메서드 사용으로 수정
                    if (ConditionEvaluator.all(plugin, player, stage.getSuccessConditions())) {
                        Bukkit.getScheduler().runTask(plugin, () ->
                                questManager.completeStage(player, def.getId()));
                    }
                });
            }
        }
    }
}
