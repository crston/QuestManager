package com.gmail.bobason01.questmanager.managers;

import org.bukkit.SoundCategory;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

/**
 * SoundManager
 * GUI 및 시스템 사운드 관리
 * - gui_sounds.yml 기반
 * - Custom resource sound id 지원 (예: test:ui.click)
 * - TPS 영향 없이 즉시 재생
 */
public final class SoundManager {

    private final YamlConfiguration cfg;

    public SoundManager(YamlConfiguration cfg) {
        this.cfg = cfg;
    }

    /**
     * 사운드 재생
     * @param p    플레이어
     * @param key  gui_sounds.yml 내 sounds.key
     */
    public void play(Player p, String key) {
        if (p == null) return;
        String id = cfg.getString("sounds." + key, null);
        if (id == null || id.isEmpty()) return;
        try {
            p.playSound(p.getLocation(), id, SoundCategory.MASTER, 1.0f, 1.0f);
        } catch (Exception e) {
            System.err.println("[QuestManager] 잘못된 사운드 ID: " + id + " (" + key + ")");
        }
    }

    /**
     * 음량/피치 커스텀 재생
     */
    public void play(Player p, String key, float volume, float pitch) {
        if (p == null) return;
        String id = cfg.getString("sounds." + key, null);
        if (id == null || id.isEmpty()) return;
        try {
            p.playSound(p.getLocation(), id, SoundCategory.MASTER, volume, pitch);
        } catch (Exception e) {
            System.err.println("[QuestManager] 잘못된 사운드 ID: " + id + " (" + key + ")");
        }
    }
}
