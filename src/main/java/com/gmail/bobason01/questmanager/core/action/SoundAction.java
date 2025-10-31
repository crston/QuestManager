package com.gmail.bobason01.questmanager.core.action;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

public class SoundAction extends Action {

    private final String sound;
    private final float volume;
    private final float pitch;

    public SoundAction(String id, String sound, float volume, float pitch) {
        super(id);
        this.sound = sound;
        this.volume = volume;
        this.pitch = pitch;
    }

    @Override
    public void execute(Player player) {
        try {
            if (sound.contains(":")) {
                player.playSound(player.getLocation(), sound, volume, pitch);
            } else {
                Sound s = Sound.valueOf(sound.toUpperCase());
                player.playSound(player.getLocation(), s, volume, pitch);
            }
        } catch (Exception e) {
            Bukkit.getLogger().warning("[QuestManager] Invalid sound: " + sound);
        }
    }

    @Override
    public String toString() {
        return "SoundAction{" +
                "sound='" + sound + '\'' +
                ", volume=" + volume +
                ", pitch=" + pitch +
                '}';
    }
}
