package com.gmail.bobason01.questmanager.core.action;

import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.Location;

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
            Location loc = player.getLocation();
            if (particle.contains(":")) {
                player.spawnParticle(Particle.valueOf(particle.split(":")[1].toUpperCase()), loc, count, offsetX, offsetY, offsetZ, speed);
            } else {
                player.spawnParticle(Particle.valueOf(particle.toUpperCase()), loc, count, offsetX, offsetY, offsetZ, speed);
            }
        } catch (Exception e) {
            Bukkit.getLogger().warning("[QuestManager] Invalid particle: " + particle);
        }
    }

    @Override
    public String toString() {
        return "ParticleAction{" +
                "particle='" + particle + '\'' +
                ", count=" + count +
                ", offsetX=" + offsetX +
                ", offsetY=" + offsetY +
                ", offsetZ=" + offsetZ +
                ", speed=" + speed +
                '}';
    }
}
