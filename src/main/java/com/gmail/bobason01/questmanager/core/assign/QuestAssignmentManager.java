package com.gmail.bobason01.questmanager.core.assign;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.common.OwnerType;
import com.gmail.bobason01.questmanager.core.progress.QuestProgress;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import com.gmail.bobason01.questmanager.core.quest.QuestManager;
import com.gmail.bobason01.questmanager.core.quest.QuestRepository;
import com.gmail.bobason01.questmanager.core.quest.ReceiverScope;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.UUID;

public final class QuestAssignmentManager {

    private final QuestManagerPlugin plugin;
    private final QuestRepository repo;
    private final QuestManager core;

    public QuestAssignmentManager(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        this.repo = plugin.repo();
        this.core = new QuestManager(plugin);
    }

    public boolean canAssignTo(String questId, OwnerType targetType) {
        QuestDefinition def = repo.get(questId);
        if (def == null) return false;
        ReceiverScope s = def.getReceiverScope();
        if (s == ReceiverScope.BOTH) return true;
        if (s == ReceiverScope.PLAYER && targetType == OwnerType.PLAYER) return true;
        if (s == ReceiverScope.ENTITY && targetType == OwnerType.ENTITY) return true;
        return false;
    }

    /** 플레이어에게 시작 */
    public void assignToPlayer(Player p, String questId) {
        if (!canAssignTo(questId, OwnerType.PLAYER)) {
            p.sendMessage("§c이 퀘스트는 플레이어에게 부여할 수 없습니다.");
            return;
        }
        core.startQuest(p, questId);
    }

    /** 엔티티에게 시작 (미스틱몹 포함, LivingEntity 권장) */
    public void assignToEntity(Entity entity, String questId) {
        if (!canAssignTo(questId, OwnerType.ENTITY)) {
            if (entity instanceof Player pl) pl.sendMessage("§c이 퀘스트는 엔티티 전용이 아닙니다.");
            return;
        }
        QuestDefinition def = repo.get(questId);
        if (def == null) return;

        UUID id = entity.getUniqueId();
        QuestProgress prog = plugin.progress().getOrCreate(id, questId);
        if (prog.isActive()) return;

        // 엔티티용 시작 (스테이지 0)
        prog.start(0);
        plugin.progress().putAndSave(prog);

        // 알림: 엔티티는 메시지를 못 받으니 서버 로그로 대체
        plugin.getLogger().info("[QuestManager] Assigned quest '" + questId + "' to entity " + id);
    }

    /** 엔티티 퀘스트 완료(예: 미스틱몹이 조건 달성) */
    public void completeForEntity(Entity entity, String questId) {
        var p = plugin.progress().getOrCreate(entity.getUniqueId(), questId);
        if (!p.isActive()) return;

        // 엔티티용 완료: 보상은 엔티티 보상만 처리(플레이어 보상 제외)
        p.complete();
        plugin.progress().putAndSave(p);
        // 엔티티 특화 보상은 액션 실행기로 위임(예: 속성 강화)
        Bukkit.getScheduler().runTask(plugin, () ->
                plugin.getLogger().info("[QuestManager] Entity quest completed: " + questId + " -> " + entity.getUniqueId()));
    }

    /** 엔티티 퀘스트 실패(사망/소멸 등) */
    public void failForEntity(Entity entity, String questId, String reason) {
        var p = plugin.progress().getOrCreate(entity.getUniqueId(), questId);
        p.fail();
        plugin.progress().putAndSave(p);
        plugin.getLogger().info("[QuestManager] Entity quest failed (" + reason + "): " + questId + " -> " + entity.getUniqueId());
    }

    /** 콘솔/명령어에서 범용 진입점 */
    public boolean assignConsole(String targetType, String uuidOrName, String questId) {
        OwnerType type = OwnerType.valueOf(targetType.toUpperCase(Locale.ROOT));
        if (!canAssignTo(questId, type)) return false;

        if (type == OwnerType.PLAYER) {
            Player p = Bukkit.getPlayerExact(uuidOrName);
            if (p == null) return false;
            assignToPlayer(p, questId);
            return true;
        } else {
            try {
                UUID id = UUID.fromString(uuidOrName);

                // Paper / Spigot / Purpur 모두 호환
                Entity e = Bukkit.getEntity(id);

                if (e == null) {
                    // 혹시 월드 로드 상태에서 못 찾았을 때 수동 탐색 (fallback)
                    for (var world : Bukkit.getWorlds()) {
                        for (Entity ent : world.getEntities()) {
                            if (ent.getUniqueId().equals(id)) {
                                e = ent;
                                break;
                            }
                        }
                        if (e != null) break;
                    }
                }

                if (e == null) return false;

                assignToEntity(e, questId);
                return true;
            } catch (IllegalArgumentException ex) {
                return false;
            }
        }
    }
}
