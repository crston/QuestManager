package com.gmail.bobason01.questmanager.integration;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.gui.LeaderboardMenu;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

/**
 * LeaderboardNPCReflector
 * - Citizens 연동을 리플렉션으로 처리
 * - Citizens가 없으면 자동 비활성화
 */
public final class LeaderboardNPCReflector implements Listener {

    private final QuestManagerPlugin plugin;
    private final Set<Integer> npcIds = new HashSet<>();
    private Class<?> eventClass;
    private Method getNPCMethod;
    private Method getIdMethod;
    private Method getClickerMethod;
    private boolean active = false;

    public LeaderboardNPCReflector(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        try {
            // Citizens 이벤트 클래스 및 메서드 리플렉션 탐색
            eventClass = Class.forName("net.citizensnpcs.api.event.NPCRightClickEvent");
            getNPCMethod = eventClass.getMethod("getNPC");
            Class<?> npcClass = Class.forName("net.citizensnpcs.api.npc.NPC");
            getIdMethod = npcClass.getMethod("getId");
            getClickerMethod = eventClass.getMethod("getClicker");

            Bukkit.getPluginManager().registerEvents(this, plugin);
            active = true;
            plugin.getLogger().info("[QuestManager] Citizens integration active (reflection mode).");
        } catch (Throwable t) {
            plugin.getLogger().info("[QuestManager] Citizens not detected, skipping integration.");
        }
    }

    /**
     * Citizens용 NPC를 등록 (명령어 혹은 설정에서)
     */
    public void registerNPC(int id) {
        npcIds.add(id);
    }

    @EventHandler
    public void onEvent(Event e) {
        if (!active || !eventClass.isInstance(e)) return;
        try {
            Object npc = getNPCMethod.invoke(e);
            int id = (int) getIdMethod.invoke(npc);
            if (!npcIds.contains(id)) return;

            Player clicker = (Player) getClickerMethod.invoke(e);
            LeaderboardMenu menu = plugin.gui().leaderboard();
            Bukkit.getScheduler().runTask(plugin, () -> menu.open(clicker, 0));
        } catch (Throwable ex) {
            plugin.getLogger().warning("[QuestManager] Failed to handle Citizens click: " + ex.getMessage());
        }
    }
}
