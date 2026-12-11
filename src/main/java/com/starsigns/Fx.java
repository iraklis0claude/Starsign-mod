package com.starsigns;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Particle and sound helpers. All particles are sent from the server, so everyone nearby sees them. */
public final class Fx {
    private Fx() {}

    public static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(rgb, size);
    }

    public static void at(ServerLevel l, ParticleOptions p, double x, double y, double z) {
        l.sendParticles(p, x, y, z, 1, 0, 0, 0, 0);
    }

    public static void at(ServerLevel l, ParticleOptions p, Vec3 v) {
        at(l, p, v.x, v.y, v.z);
    }

    public static void burst(ServerLevel l, ParticleOptions p, Vec3 c, int count, double spread, double speed) {
        l.sendParticles(p, c.x, c.y, c.z, count, spread, spread, spread, speed);
    }

    /** A horizontal ring of particles. */
    public static void ring(ServerLevel l, ParticleOptions p, Vec3 c, double radius, int points, double yOffset) {
        for (int i = 0; i < points; i++) {
            double a = (Math.PI * 2 * i) / points;
            at(l, p, c.x + Math.cos(a) * radius, c.y + yOffset, c.z + Math.sin(a) * radius);
        }
    }

    /** A line of particles between two points. */
    public static void line(ServerLevel l, ParticleOptions p, Vec3 from, Vec3 to, double step) {
        Vec3 d = to.subtract(from);
        double len = d.length();
        if (len < 1.0E-4) {
            return;
        }
        Vec3 dir = d.scale(1.0 / len);
        for (double t = 0; t <= len; t += step) {
            at(l, p, from.add(dir.scale(t)));
        }
    }

    /** A rough humanoid silhouette made of particles (used by Gemini's afterimage). */
    public static void figure(ServerLevel l, Vec3 feet, ParticleOptions a, ParticleOptions b) {
        double x = feet.x;
        double y = feet.y;
        double z = feet.z;
        // head
        ring(l, a, new Vec3(x, y, z), 0.22, 8, 1.78);
        ring(l, a, new Vec3(x, y, z), 0.15, 6, 1.98);
        // body
        line(l, b, new Vec3(x, y + 0.8, z), new Vec3(x, y + 1.55, z), 0.18);
        // arms
        line(l, b, new Vec3(x - 0.55, y + 1.3, z), new Vec3(x + 0.55, y + 1.3, z), 0.18);
        // legs
        line(l, a, new Vec3(x, y + 0.8, z), new Vec3(x - 0.22, y, z), 0.18);
        line(l, a, new Vec3(x, y + 0.8, z), new Vec3(x + 0.22, y, z), 0.18);
    }

    /** Plays a vanilla sound by registry path (e.g. "entity.enderman.teleport"). Silently ignored if unknown. */
    public static void sound(ServerLevel l, Vec3 pos, String soundPath, float volume, float pitch) {
        Reg.sound(soundPath).ifPresent(s ->
                l.playSound((Player) null, pos.x, pos.y, pos.z, s, SoundSource.PLAYERS, volume, pitch));
    }
}
