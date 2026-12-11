package com.starsigns;

import java.util.concurrent.ThreadLocalRandom;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Always-on passive bonuses for each star sign. */
public final class Passives {
    private Passives() {}

    // ------------------------------------------------------------------ effect passives (run once per second)

    public static void tickAll(MinecraftServer server) {
        long tick = server.getTickCount();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isSpectator() || !p.isAlive()) {
                continue;
            }
            StarSign s = SignStore.get(p);
            if (s != null) {
                apply(p, s, (ServerLevel) p.level(), tick);
            }
        }
    }

    private static void apply(ServerPlayer p, StarSign s, ServerLevel l, long tick) {
        float hp = p.getHealth() / p.getMaxHealth();
        switch (s) {
            case ARIES -> {
                q(p, "fire_resistance", 0);
                q(p, "haste", 0);
                if (hp <= 0.5f) {
                    q(p, "strength", 0);
                }
            }
            case TAURUS -> {
                q(p, "health_boost", 0);
                if (p.isShiftKeyDown()) {
                    q(p, "resistance", 0);
                }
                strip(p, "hunger", "nausea");
            }
            case GEMINI -> {
                q(p, "speed", 0);
                q(p, "jump_boost", 0);
            }
            case CANCER -> {
                q(p, "water_breathing", 0);
                if (p.isInWater()) {
                    q(p, "dolphins_grace", 0);
                }
                if (hp < 0.5f) {
                    q(p, "resistance", 0);
                }
            }
            case LEO -> {
                if (l.canSeeSky(p.blockPosition()) && l.getMaxLocalRawBrightness(p.blockPosition()) >= 14) {
                    q(p, "strength", 0);
                    q(p, "regeneration", 0);
                }
                if (hp >= 0.99f) {
                    q(p, "resistance", 0);
                }
            }
            case VIRGO -> {
                q(p, "luck", 0);
                strip(p, "poison", "hunger", "nausea");
                if (tick % 600 == 0) {
                    Abilities.quietEff(p, "saturation", 0, 2);
                }
            }
            case LIBRA -> {
                if (p.isShiftKeyDown() && !p.onGround() && !p.isInWater()) {
                    q(p, "slow_falling", 0);
                }
                if (hp < 0.5f) {
                    q(p, "speed", 0);
                }
                strip(p, "weakness");
            }
            case SCORPIO -> {
                Abilities.quietEff(p, "night_vision", 0, 260);
                strip(p, "poison", "wither");
                if (l.getMaxLocalRawBrightness(p.blockPosition()) <= 7) {
                    q(p, "strength", 0);
                }
            }
            case SAGITTARIUS -> {
                q(p, "jump_boost", 1);
                if (p.isSprinting()) {
                    q(p, "speed", 0);
                }
            }
            case CAPRICORN -> {
                q(p, "jump_boost", 0);
                strip(p, "slowness", "mining_fatigue");
                if (p.getY() > 100) {
                    q(p, "resistance", 0);
                }
            }
            case AQUARIUS -> {
                if (p.isInWaterOrRain()) {
                    q(p, "regeneration", 0);
                    q(p, "speed", 0);
                    p.clearFire();
                }
            }
            case PISCES -> {
                if (p.isInWater()) {
                    q(p, "dolphins_grace", 0);
                }
                if (p.isUnderWater()) {
                    Abilities.quietEff(p, "night_vision", 0, 260);
                }
            }
        }
    }

    /** Short-lived, particle-free, icon-free effect that is re-applied every second. */
    private static void q(ServerPlayer p, String id, int amp) {
        Abilities.quietEff(p, id, amp, 60);
    }

    private static void strip(ServerPlayer p, String... ids) {
        for (String id : ids) {
            Holder<MobEffect> h = Reg.effect(id);
            if (p.hasEffect(h)) {
                p.removeEffect(h);
            }
        }
    }

    // ------------------------------------------------------------------ damage-based passives

    public static void registerHooks() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayer p)) {
                return true;
            }
            StarSign s = SignStore.get(p);
            if (s == null) {
                return true;
            }
            return !cancelsDamage(p, s, source, amount);
        });
    }

    /** Returns true if the sign's passives completely negate this hit. May also trigger side effects (reflect, ignite). */
    private static boolean cancelsDamage(ServerPlayer p, StarSign s, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false; // /kill and the void always work
        }
        ServerLevel l = (ServerLevel) p.level();

        switch (s) {
            case ARIES:
                return source.is(DamageTypeTags.IS_FIRE);
            case GEMINI:
            case CAPRICORN:
                return source.is(DamageTypeTags.IS_FALL);
            case CANCER:
                if (source.is(DamageTypeTags.IS_DROWNING)) {
                    return true;
                }
                if (Abilities.shellActive(p) && !source.is(DamageTypes.THORNS)
                        && source.getEntity() instanceof LivingEntity attacker && attacker != p) {
                    attacker.hurtServer(l, l.damageSources().thorns(p), Math.max(1f, amount * 0.5f));
                    Fx.burst(l, ParticleTypes.SPLASH, attacker.position().add(0, 1, 0), 15, 0.4, 0.2);
                }
                return false;
            case LEO:
                if (source.getEntity() instanceof LivingEntity attacker && attacker != p) {
                    attacker.igniteForSeconds(3);
                }
                return false;
            case SAGITTARIUS:
                if (source.is(DamageTypeTags.IS_PROJECTILE) && ThreadLocalRandom.current().nextFloat() < 0.25f) {
                    dodge(p, l);
                    return true;
                }
                return false;
            case AQUARIUS:
                return source.is(DamageTypeTags.IS_LIGHTNING);
            case PISCES:
                if (ThreadLocalRandom.current().nextFloat() < 0.15f) {
                    dodge(p, l);
                    return true;
                }
                return false;
            default:
                return false;
        }
    }

    private static void dodge(ServerPlayer p, ServerLevel l) {
        Vec3 c = p.position().add(0, 1, 0);
        Fx.burst(l, ParticleTypes.CLOUD, c, 12, 0.4, 0.05);
        Fx.burst(l, ParticleTypes.END_ROD, c, 8, 0.4, 0.1);
        Fx.sound(l, c, "entity.enderman.teleport", 0.5f, 1.8f);
    }
}
