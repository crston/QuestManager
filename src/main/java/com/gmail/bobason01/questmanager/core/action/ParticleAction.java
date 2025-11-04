package com.gmail.bobason01.questmanager.core.action;

import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.util.Locale;

public class ParticleAction extends Action {
    private final String particle;
    private final int count;
    private final double offsetX;
    private final double offsetY;
    private final double offsetZ;
    private final double speed;

    public ParticleAction(String id, String particle, int count, double offsetX, double offsetY, double offsetZ, double speed) {
        super(id);
        this.particle = particle;
        this.count = count;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.offsetZ = offsetZ;
        this.speed = speed;
    }

    @Override
    public void execute(Player player) {
        try {
            String name = particle.contains(":") ? particle.substring(particle.indexOf(':') + 1) : particle;
            Particle pt = Particle.valueOf(name.toUpperCase(Locale.ROOT));
            player.getWorld().spawnParticle(pt, player.getLocation(), count, offsetX, offsetY, offsetZ, speed);
        } catch (Exception e) {
            Bukkit.getLogger().warning("[QuestManager] Invalid particle: " + particle);
        }
    }

    @Override
    public String toString() {
        return "ParticleAction{particle='" + particle + "', count=" + count + "}";
    }
}
