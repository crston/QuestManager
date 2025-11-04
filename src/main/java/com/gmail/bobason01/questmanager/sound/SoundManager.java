package com.gmail.bobason01.questmanager.sound;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/**
 * SoundManager
 * - Simple key to sound mapping
 * - Non-blocking, safe defaults
 */
public final class SoundManager {

    private final QuestManagerPlugin plugin;

    public SoundManager(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    public void play(Player p, String key) {
        // Map known keys to UI sounds
        switch (key == null ? "" : key.toLowerCase()) {
            case "open" -> p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
            case "click" -> p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.0f);
            case "error" -> p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 0.8f);
            default -> p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.0f);
        }
    }
}
