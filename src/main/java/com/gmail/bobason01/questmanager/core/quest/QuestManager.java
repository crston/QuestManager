package com.gmail.bobason01.questmanager.core.quest;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.condition.ConditionEvaluator;
import com.gmail.bobason01.questmanager.core.progress.ProgressRepository;
import com.gmail.bobason01.questmanager.core.progress.QuestProgress;
import com.gmail.bobason01.questmanager.core.progress.StageProgress;
import com.gmail.bobason01.questmanager.core.progress.QuestProgress.State;
import com.gmail.bobason01.questmanager.core.reward.RewardExecutor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * QuestManager
 * - 퀘스트 진행과 데이터 접근의 핵심 컨트롤러
 */
public final class QuestManager {

    private final QuestManagerPlugin plugin;
    private final QuestRepository repo;
    private final ProgressRepository progressRepo;
    private final Map<UUID, Map<String, QuestProgress>> activeCache = new ConcurrentHashMap<>();

    public QuestManager(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        this.repo = plugin.repo();
        this.progressRepo = plugin.progress();
    }

    // 조회 관련
    public Collection<QuestDefinition> all() { return repo.all(); }

    public QuestDefinition getQuest(String id) { return repo.get(id); }

    public QuestProgress getProgress(UUID uuid, String questId) {
        return progressRepo.get(uuid, questId);
    }

    public StageProgress getStageProgress(Player player, String questId, String stageId) {
        QuestProgress qp = progressRepo.get(player.getUniqueId(), questId);
        if (qp == null) return null;
        return new StageProgress("stage" + qp.getStageIndex(), qp.getStageProgress());
    }

    public boolean isCompleted(UUID playerId, String questId) {
        QuestProgress prog = progressRepo.getOrCreate(playerId, questId);
        return prog.isCompleted();
    }

    // 진행 로직
    public void startQuest(Player p, String questId) {
        QuestDefinition def = repo.get(questId);
        if (def == null) { p.sendMessage("§c존재하지 않는 퀘스트입니다."); return; }
        if (def.getStages().isEmpty()) { p.sendMessage("§c스테이지가 없습니다."); return; }

        QuestProgress prog = progressRepo.getOrCreate(p.getUniqueId(), questId);
        if (prog.isActive()) { p.sendMessage("§e이미 진행 중입니다."); return; }

        QuestStage first = def.getStageByIndex(0);
        if (first != null && !ConditionEvaluator.all(plugin, p, first.getStartConditions())) {
            p.sendMessage("§c시작 조건을 충족하지 못했습니다."); return;
        }

        prog.start(0);
        progressRepo.putAndSave(prog);
        p.sendMessage("§a퀘스트 시작: §f" + def.getName());
    }

    public void completeStage(Player p, String questId) {
        QuestDefinition def = repo.get(questId);
        if (def == null) { p.sendMessage("§c존재하지 않는 퀘스트입니다."); return; }

        QuestProgress prog = progressRepo.getOrCreate(p.getUniqueId(), questId);
        if (!prog.isActive()) { p.sendMessage("§c진행 중이 아닙니다."); return; }

        int index = prog.getStageIndex();
        QuestStage stage = def.getStageByIndex(index);
        if (stage == null) { p.sendMessage("§c단계 정보를 찾을 수 없습니다."); return; }

        if (ConditionEvaluator.any(plugin, p, stage.getFailConditions())) {
            prog.fail(); progressRepo.putAndSave(prog);
            p.sendMessage("§c실패 조건 충족으로 퀘스트 실패!"); return;
        }

        if (!ConditionEvaluator.all(plugin, p, stage.getSuccessConditions())) {
            p.sendMessage("§e성공 조건이 아직 충족되지 않았습니다."); return;
        }

        Bukkit.getScheduler().runTask(plugin, () -> RewardExecutor.execute(p, stage.getAllRewardSets()));

        int next = index + 1;
        if (next >= def.getStageCount()) {
            prog.complete(); progressRepo.putAndSave(prog);
            p.sendMessage("§b퀘스트 완료!");
        } else {
            prog.nextStage(); progressRepo.putAndSave(prog);
            p.sendMessage("§a다음 단계로 이동했습니다. §7(" + (next + 1) + "/" + def.getStageCount() + ")");
        }
    }

    public void cancelQuest(Player p, String questId) {
        QuestProgress prog = progressRepo.getOrCreate(p.getUniqueId(), questId);
        if (prog.getState() == State.NONE) {
            p.sendMessage("§c시작되지 않았습니다."); return;
        }
        prog.cancel();
        progressRepo.putAndSave(prog);
        p.sendMessage("§7퀘스트가 취소되었습니다.");
    }

    public void failQuest(Player p, String questId) {
        QuestProgress prog = progressRepo.getOrCreate(p.getUniqueId(), questId);
        prog.fail(); progressRepo.putAndSave(prog);
        p.sendMessage("§c퀘스트 실패: §f" + questId);
    }

    public void resetQuest(Player p, String questId) {
        QuestProgress prog = progressRepo.getOrCreate(p.getUniqueId(), questId);
        prog.reset(); progressRepo.putAndSave(prog);
        p.sendMessage("§7퀘스트 진행도가 초기화되었습니다.");
    }

    // ✅ 신규 추가: 퀘스트 완료 가능 여부
    public boolean canCompleteQuest(Player p, String questId) {
        QuestDefinition def = repo.get(questId);
        if (def == null) return false;

        QuestProgress prog = progressRepo.getOrCreate(p.getUniqueId(), questId);
        if (!prog.isActive()) return false;

        int index = prog.getStageIndex();
        QuestStage stage = def.getStageByIndex(index);
        if (stage == null) return false;

        // 실패 조건이 있으면 false, 성공 조건 모두 만족해야 true
        if (ConditionEvaluator.any(plugin, p, stage.getFailConditions())) return false;
        return ConditionEvaluator.all(plugin, p, stage.getSuccessConditions());
    }

    // ✅ 신규 추가: 퀘스트 즉시 완료
    public void completeQuest(Player p, String questId) {
        QuestDefinition def = repo.get(questId);
        if (def == null) { p.sendMessage("§c존재하지 않는 퀘스트입니다."); return; }

        QuestProgress prog = progressRepo.getOrCreate(p.getUniqueId(), questId);
        if (!prog.isActive()) { p.sendMessage("§c진행 중인 퀘스트가 아닙니다."); return; }

        int index = prog.getStageIndex();
        QuestStage stage = def.getStageByIndex(index);
        if (stage == null) { p.sendMessage("§c현재 단계 정보를 찾을 수 없습니다."); return; }

        if (!ConditionEvaluator.all(plugin, p, stage.getSuccessConditions())) {
            p.sendMessage("§e조건이 아직 충족되지 않았습니다."); return;
        }

        Bukkit.getScheduler().runTask(plugin, () -> RewardExecutor.execute(p, stage.getAllRewardSets()));
        prog.complete(); progressRepo.putAndSave(prog);
        p.sendMessage("§a퀘스트 '" + def.getName() + "' 완료!");
    }

    // 캐시 관리
    public void clearPlayer(UUID uuid) { activeCache.remove(uuid); }

    public void clearAll() { activeCache.clear(); }

    public void saveAllProgressSync() {
        try {
            for (Player p : Bukkit.getOnlinePlayers()) {
                progressRepo.save(p.getUniqueId());
            }
        } catch (Throwable t) {
            plugin.getLogger().warning("[QuestManager] saveAllProgressSync failed: " + t.getMessage());
        }
    }
}
