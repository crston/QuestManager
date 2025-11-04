package com.gmail.bobason01.questmanager.core.assign;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.progress.QuestProgress;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;

import java.util.List;
import java.util.UUID;

/**
 * EntityQuestListener
 * - 엔티티가 죽거나 완전히 언로드되어 이세계로 사라지면 자동 실패
 */
public final class EntityQuestListener implements Listener {

    private final QuestManagerPlugin plugin;
    private final QuestAssignmentManager assign;

    public EntityQuestListener(QuestManagerPlugin plugin, QuestAssignmentManager assign) {
        this.plugin = plugin;
        this.assign = assign;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler
    public void onDeath(EntityDeathEvent e) {
        LivingEntity le = e.getEntity();
        List<QuestProgress> list = plugin.progress().list(le.getUniqueId());
        for (QuestProgress qp : list) {
            if (qp.isActive()) assign.failForEntity(le, qp.getQuestId(), "dead");
        }
    }

    /** 청크 언로드로 완전 제거될 때(페이즈아웃) 안전 처리 */
    @EventHandler
    public void onEntitiesUnload(EntitiesUnloadEvent e) {
        for (Entity ent : e.getEntities()) {
            UUID id = ent.getUniqueId();
            List<QuestProgress> list = plugin.progress().list(id);
            for (QuestProgress qp : list) {
                if (qp.isActive()) assign.failForEntity(ent, qp.getQuestId(), "unloaded");
            }
        }
    }
}
