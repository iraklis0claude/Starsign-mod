package com.starsigns;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The 12 active abilities, triggered by the keybind. All logic runs on the server. */
public final class Abilities {
    private static final Map<UUID, Long> READY_AT = new HashMap<>();
    private static final Set<UUID> NOTIFY_READY = new HashSet<>();
    private static final Map<UUID, Long> SHELL_UNTIL = new HashMap<>();

    private record Leap(long start, long expire) {}

    private static final Map<UUID, Leap> LEAPS = new HashMap<>();

    private Abilities() {}

    public static void clear() {
        READY_AT.clear();
        NOTIFY_READY.clear();
        SHELL_UNTIL.clear();
        LEAPS.clear();
    }

    // ------------------------------------------------------------------ entry points

    public static void activate(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator()) {
            return;
        }
        if (SignStore.get(p) == null) {
            SignStore.assignIfMissing(p);
        }
        StarSign sign = SignStore.get(p);
        if (sign == null) {
            return;
        }
        ServerLevel l = lvl(p);
        long now = now(l);
        long ready = READY_AT.getOrDefault(p.getUUID(), 0L);
        if (now < ready) {
            long secs = (ready - now + 19) / 20;
            actionBar(p, Component.literal(sign.symbol + " " + sign.abilityName + " recharging: " + secs + "s")
                    .withStyle(sign.style()));
            Fx.sound(l, p.position(), "block.dispenser.fail", 0.6f, 1.0f);
            return;
        }
        READY_AT.put(p.getUUID(), now + sign.cooldownSeconds * 20L);
        NOTIFY_READY.add(p.getUUID());

        switch (sign) {
            case ARIES -> aries(p, l);
            case TAURUS -> taurus(p, l);
            case GEMINI -> gemini(p, l);
            case CANCER -> cancer(p, l);
            case LEO -> leo(p, l);
            case VIRGO -> virgo(p, l);
            case LIBRA -> libra(p, l);
            case SCORPIO -> scorpio(p, l);
            case SAGITTARIUS -> sagittarius(p, l);
            case CAPRICORN -> capricorn(p, l);
            case AQUARIUS -> aquarius(p, l);
            case PISCES -> pisces(p, l);
        }
        actionBar(p, Component.literal(sign.symbol + " " + sign.abilityName + "!").withStyle(sign.style().withBold(true)));
    }

    /** Sets the cooldown to a fixed number of seconds from now (used by the reroll item). */
    public static void setCooldown(ServerPlayer p, int seconds) {
        ServerLevel l = lvl(p);
        READY_AT.put(p.getUUID(), now(l) + seconds * 20L);
        NOTIFY_READY.add(p.getUUID());
    }

    public static boolean shellActive(ServerPlayer p) {
        Long until = SHELL_UNTIL.get(p.getUUID());
        return until != null && until > now(lvl(p));
    }

    /** Called every server tick. */
    public static void tick(MinecraftServer server) {
        long now = server.getTickCount();

        if (!LEAPS.isEmpty()) {
            Iterator<Map.Entry<UUID, Leap>> it = LEAPS.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Leap> e = it.next();
                Leap leap = e.getValue();
                ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
                if (p == null || !p.isAlive() || now > leap.expire()) {
                    it.remove();
                } else if (now > leap.start() + 5 && p.onGround()) {
                    it.remove();
                    slam(p, lvl(p));
                }
            }
        }

        if (now % 20 == 0 && !NOTIFY_READY.isEmpty()) {
            Iterator<UUID> it = NOTIFY_READY.iterator();
            while (it.hasNext()) {
                UUID id = it.next();
                if (now >= READY_AT.getOrDefault(id, 0L)) {
                    it.remove();
                    ServerPlayer p = server.getPlayerList().getPlayer(id);
                    StarSign s = p == null ? null : SignStore.get(p);
                    if (p != null && s != null) {
                        actionBar(p, Component.literal(s.symbol + " " + s.abilityName + " ready").withStyle(s.style()));
                        Fx.sound(lvl(p), p.position(), "block.amethyst_block.chime", 0.8f, 1.6f);
                        Fx.burst(lvl(p), ParticleTypes.END_ROD, p.position().add(0, 1, 0), 8, 0.4, 0.05);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ 1. ARIES

    private static void aries(ServerPlayer p, ServerLevel l) {
        Vec3 dir = flat(p.getLookAngle());
        Vec3 start = p.position();
        double dist = freeDistance(p, l, dir, 11);
        Vec3 end = start.add(dir.scale(dist));
        Vec3 chest = new Vec3(0, 0.9, 0);

        Fx.sound(l, start, "entity.blaze.shoot", 1.2f, 0.6f);
        Fx.sound(l, start, "entity.ravager.roar", 0.5f, 1.5f);

        ParticleOptions orange = Fx.dust(0xFF6A00, 1.6f);
        for (double d = 0; d <= dist; d += 0.35) {
            Vec3 pt = start.add(dir.scale(d)).add(chest);
            Fx.burst(l, ParticleTypes.FLAME, pt, 3, 0.35, 0.02);
            Fx.burst(l, orange, pt, 2, 0.4, 0);
            if (((int) (d * 10)) % 4 == 0) {
                Fx.burst(l, ParticleTypes.LAVA, pt.add(0, -0.3, 0), 1, 0.2, 0);
            }
        }
        for (LivingEntity t : along(p, l, start.add(chest), end.add(chest), 1.7)) {
            hurt(p, l, t, 7f);
            push(t, dir, 1.4, 0.45);
            t.igniteForSeconds(4);
            Fx.burst(l, ParticleTypes.CRIT, t.position().add(0, 1, 0), 14, 0.5, 0.3);
        }
        if (dist > 0.5) {
            p.teleportTo(end.x, end.y, end.z);
        }
        p.resetFallDistance();
        eff(p, "speed", 1, 60);
        Fx.ring(l, ParticleTypes.FLAME, end, 1.6, 20, 0.2);
        Fx.burst(l, ParticleTypes.EXPLOSION_EMITTER, end.add(0, 0.5, 0), 1, 0, 0);
    }

    // ------------------------------------------------------------------ 2. TAURUS

    private static void taurus(ServerPlayer p, ServerLevel l) {
        Vec3 c = p.position();
        Fx.sound(l, c, "block.anvil.land", 1.2f, 0.5f);
        Fx.sound(l, c, "entity.generic.explode", 0.9f, 0.7f);

        for (LivingEntity t : near(p, l, c, 8)) {
            hurt(p, l, t, 6f);
            push(t, t.position().subtract(c), 1.3, 0.55);
            eff(t, "slowness", 1, 60);
        }
        eff(p, "resistance", 1, 80);

        ParticleOptions brown = Fx.dust(0x8B5A2B, 1.4f);
        for (int i = 0; i < 9; i++) {
            final int r = i + 1;
            Scheduler.later(i * 2, () -> {
                Fx.ring(l, brown, c, r, r * 10, 0.15);
                Fx.ring(l, ParticleTypes.CLOUD, c, r, r * 4, 0.1);
            });
        }
        Fx.burst(l, ParticleTypes.EXPLOSION_EMITTER, c.add(0, 0.5, 0), 1, 0, 0);
    }

    // ------------------------------------------------------------------ 3. GEMINI

    private static void gemini(ServerPlayer p, ServerLevel l) {
        Vec3 look = p.getLookAngle();
        Vec3 start = p.position();
        double dist = freeDistance(p, l, look, 12);
        Vec3 end = start.add(look.scale(dist));

        ParticleOptions gold = Fx.dust(0xFFE45C, 1.2f);
        Fx.sound(l, start, "entity.enderman.teleport", 1.0f, 1.4f);
        Fx.burst(l, ParticleTypes.REVERSE_PORTAL, start.add(0, 1, 0), 40, 0.4, 0.1);

        // afterimage twin that lingers, then detonates
        for (int i = 0; i < 6; i++) {
            Scheduler.later(i * 5, () -> Fx.figure(l, start, ParticleTypes.END_ROD, gold));
        }
        Scheduler.later(32, () -> {
            Vec3 mid = start.add(0, 1, 0);
            Fx.sound(l, start, "entity.firework_rocket.blast", 1.2f, 0.8f);
            Fx.burst(l, ParticleTypes.FIREWORK, mid, 60, 0.6, 0.25);
            Fx.ring(l, gold, start, 2.0, 24, 0.5);
            Fx.ring(l, gold, start, 4.0, 40, 0.5);
            for (LivingEntity t : near(p, l, start, 4.5)) {
                hurt(p, l, t, 6f);
                push(t, t.position().subtract(start), 1.0, 0.4);
            }
        });

        if (dist > 1) {
            p.teleportTo(end.x, end.y, end.z);
        }
        p.resetFallDistance();
        eff(p, "speed", 1, 80);
        Fx.burst(l, ParticleTypes.PORTAL, end.add(0, 1, 0), 40, 0.4, 0.3);
    }

    // ------------------------------------------------------------------ 4. CANCER

    private static void cancer(ServerPlayer p, ServerLevel l) {
        SHELL_UNTIL.put(p.getUUID(), now(l) + 120);
        eff(p, "resistance", 2, 120);
        eff(p, "absorption", 2, 120);
        p.heal(4f);
        Fx.sound(l, p.position(), "block.conduit.activate", 1.2f, 1.2f);
        Fx.burst(l, ParticleTypes.SPLASH, p.position().add(0, 1, 0), 60, 0.8, 0.2);

        ParticleOptions teal = Fx.dust(0x3FD0D0, 1.0f);
        Scheduler.repeat(2, 60, k -> {
            if (!p.isAlive() || p.isRemoved()) {
                return;
            }
            Vec3 c = p.position();
            double[] heights = {0.2, 0.8, 1.4, 1.9};
            double[] radii = {1.0, 1.35, 1.2, 0.7};
            for (int h = 0; h < heights.length; h++) {
                for (int j = 0; j < 3; j++) {
                    double a = k * 0.4 + j * (Math.PI * 2 / 3) + h * 0.7;
                    double x = c.x + Math.cos(a) * radii[h];
                    double z = c.z + Math.sin(a) * radii[h];
                    Fx.at(l, teal, x, c.y + heights[h], z);
                    if (j == 0) {
                        Fx.at(l, ParticleTypes.BUBBLE_POP, x, c.y + heights[h], z);
                    }
                }
            }
        });
    }

    // ------------------------------------------------------------------ 5. LEO

    private static void leo(ServerPlayer p, ServerLevel l) {
        Vec3 c = p.position();
        Fx.sound(l, c, "entity.ravager.roar", 1.5f, 0.7f);
        Fx.sound(l, c, "entity.blaze.shoot", 1.0f, 0.5f);

        for (LivingEntity t : near(p, l, c, 8)) {
            hurt(p, l, t, 7f);
            t.igniteForSeconds(5);
            push(t, t.position().subtract(c), 1.6, 0.5);
        }
        eff(p, "strength", 1, 160);

        ParticleOptions gold = Fx.dust(0xFFC83D, 1.5f);
        for (int i = 0; i < 8; i++) {
            final int r = i + 1;
            Scheduler.later(i * 2, () -> {
                Fx.ring(l, gold, c, r, r * 9, 0.4);
                Fx.ring(l, ParticleTypes.FLAME, c, r, r * 3, 0.2);
            });
        }
        // a blazing sun halo behind the player's head, facing the look direction
        Vec3 look = flat(p.getLookAngle());
        Vec3 right = new Vec3(-look.z, 0, look.x);
        Vec3 haloCenter = c.add(0, 2.3, 0).add(look.scale(-0.2));
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 40;
            Vec3 pt = haloCenter.add(right.scale(Math.cos(a) * 1.1)).add(0, Math.sin(a) * 1.1, 0);
            Fx.at(l, ParticleTypes.FLAME, pt);
            if (i % 5 == 0) {
                Fx.line(l, gold, haloCenter, pt.add(pt.subtract(haloCenter).scale(0.5)), 0.3);
            }
        }
        Fx.burst(l, ParticleTypes.EXPLOSION_EMITTER, c.add(0, 1, 0), 1, 0, 0);
    }

    // ------------------------------------------------------------------ 6. VIRGO

    private static void virgo(ServerPlayer p, ServerLevel l) {
        Vec3 c = p.position();
        Fx.sound(l, c, "block.beacon.activate", 1.0f, 1.8f);
        Fx.sound(l, c, "entity.player.levelup", 0.8f, 1.3f);

        p.heal(10f);
        cleanse(p);
        eff(p, "regeneration", 1, 120);
        Fx.burst(l, ParticleTypes.HEART, p.position().add(0, 2.2, 0), 6, 0.4, 0.05);

        for (ServerPlayer other : l.players()) {
            if (other == p || other.isSpectator() || !other.isAlive() || other.position().distanceTo(c) > 8) {
                continue;
            }
            other.heal(6f);
            cleanse(other);
            eff(other, "regeneration", 1, 100);
            Fx.burst(l, ParticleTypes.HEART, other.position().add(0, 2.2, 0), 6, 0.4, 0.05);
            Fx.burst(l, ParticleTypes.HAPPY_VILLAGER, other.position().add(0, 1, 0), 20, 0.5, 0.1);
        }

        // nudge nearby crops through extra growth ticks
        BlockPos origin = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-6, -2, -6), origin.offset(6, 2, 6))) {
            BlockState state = l.getBlockState(pos);
            if (state.getBlock() instanceof CropBlock) {
                for (int i = 0; i < 3; i++) {
                    BlockState cur = l.getBlockState(pos);
                    cur.randomTick(l, pos, l.getRandom());
                }
                Fx.burst(l, ParticleTypes.HAPPY_VILLAGER, Vec3.atCenterOf(pos), 4, 0.3, 0.02);
            }
        }

        ParticleOptions green = Fx.dust(0x7DE08A, 1.3f);
        for (int i = 0; i < 8; i++) {
            final int r = i + 1;
            Scheduler.later(i * 2, () -> {
                Fx.ring(l, green, c, r, r * 8, 0.15);
                Fx.ring(l, ParticleTypes.HAPPY_VILLAGER, c, r, r * 2, 0.3);
            });
        }
    }

    // ------------------------------------------------------------------ 7. LIBRA

    private static void libra(ServerPlayer p, ServerLevel l) {
        Vec3 c = p.position();
        Fx.sound(l, c, "block.beacon.activate", 1.2f, 0.6f);
        Fx.sound(l, c, "entity.evoker.cast_spell", 1.0f, 1.2f);

        float missing = p.getMaxHealth() - p.getHealth();
        float damage = Math.max(3f, Math.min(12f, 3f + missing * 0.5f));
        float dealt = 0;
        Vec3 shoulder = p.getEyePosition().add(0, -0.3, 0);
        ParticleOptions pink = Fx.dust(0xF5C6F0, 1.2f);

        for (LivingEntity t : near(p, l, c, 9)) {
            hurt(p, l, t, damage);
            dealt += damage;
            Fx.line(l, ParticleTypes.END_ROD, shoulder, t.position().add(0, 1, 0), 0.5);
            Fx.burst(l, ParticleTypes.CRIT, t.position().add(0, 1, 0), 12, 0.4, 0.3);
        }
        if (dealt > 0) {
            p.heal(Math.min(6f, dealt * 0.25f));
            Fx.burst(l, ParticleTypes.HEART, p.position().add(0, 2.2, 0), 4, 0.3, 0.05);
        }

        // rotating "scales" rings: ground ring, halo and a balance beam
        Scheduler.repeat(1, 24, k -> {
            if (!p.isAlive() || p.isRemoved()) {
                return;
            }
            Vec3 pos = p.position();
            double rot = k * 0.25;
            for (int i = 0; i < 4; i++) {
                double a = rot + i * Math.PI / 2;
                for (double r = 1; r <= 9; r += 1.0) {
                    Fx.at(l, pink, pos.x + Math.cos(a) * r, pos.y + 0.15, pos.z + Math.sin(a) * r);
                }
            }
            Vec3 left = new Vec3(Math.cos(rot), 0, Math.sin(rot));
            Vec3 top = pos.add(0, 2.6, 0);
            Fx.line(l, ParticleTypes.END_ROD, top.add(left.scale(-1.4)), top.add(left.scale(1.4)), 0.35);
            Fx.ring(l, pink, top.add(left.scale(-1.4)).add(0, -0.6, 0), 0.4, 8, 0);
            Fx.ring(l, pink, top.add(left.scale(1.4)).add(0, -0.6, 0), 0.4, 8, 0);
        });
    }

    // ------------------------------------------------------------------ 8. SCORPIO

    private static void scorpio(ServerPlayer p, ServerLevel l) {
        Vec3 eye = p.getEyePosition();
        Vec3 dir = p.getLookAngle();
        double range = 22;
        Vec3 end = rayEnd(p, l, eye, dir, range);

        List<LivingEntity> hits = along(p, l, eye, end, 0.9);
        LivingEntity primary = hits.isEmpty() ? null : hits.get(0);
        Vec3 impact = primary != null ? primary.position().add(0, 1, 0) : end;

        Fx.sound(l, eye, "entity.wither.shoot", 0.8f, 1.7f);
        Fx.sound(l, eye, "entity.bee.sting", 1.0f, 0.6f);

        ParticleOptions purple = Fx.dust(0x9B3DDB, 1.3f);
        Vec3 muzzle = eye.add(dir.scale(0.8)).add(0, -0.25, 0);
        for (double d = 0; d <= muzzle.distanceTo(impact); d += 0.3) {
            Vec3 pt = muzzle.add(impact.subtract(muzzle).normalize().scale(d));
            Fx.at(l, purple, pt);
            Fx.at(l, ParticleTypes.SOUL_FIRE_FLAME, pt);
        }

        if (primary != null) {
            hurt(p, l, primary, 4f);
        }
        for (LivingEntity t : near(p, l, impact, 4.5)) {
            eff(t, "poison", 2, 120);
            eff(t, "wither", 1, 60);
            eff(t, "slowness", 1, 80);
        }
        // lingering toxic cloud
        for (int i = 0; i < 10; i++) {
            Scheduler.later(i * 3, () -> {
                ThreadLocalRandom rnd = ThreadLocalRandom.current();
                for (int n = 0; n < 14; n++) {
                    double ox = (rnd.nextDouble() - 0.5) * 7;
                    double oy = (rnd.nextDouble() - 0.5) * 3;
                    double oz = (rnd.nextDouble() - 0.5) * 7;
                    if (ox * ox + oz * oz > 12) {
                        continue;
                    }
                    Fx.at(l, n % 2 == 0 ? purple : ParticleTypes.SCULK_SOUL, impact.add(ox, oy, oz));
                }
                Fx.burst(l, ParticleTypes.WITCH, impact, 6, 1.5, 0.05);
            });
        }

        eff(p, "invisibility", 0, 60);
        eff(p, "speed", 1, 60);
        Fx.burst(l, ParticleTypes.LARGE_SMOKE, p.position().add(0, 1, 0), 25, 0.4, 0.05);
    }

    // ------------------------------------------------------------------ 9. SAGITTARIUS

    private static void sagittarius(ServerPlayer p, ServerLevel l) {
        Vec3 aim = p.getLookAngle();
        Map<LivingEntity, Integer> hitCount = new HashMap<>();
        ParticleOptions gold = Fx.dust(0xFFB347, 1.1f);

        Fx.sound(l, p.position(), "entity.firework_rocket.launch", 1.0f, 1.2f);
        for (int i = 0; i < 7; i++) {
            final double angle = Math.toRadians((i - 3) * 6.0);
            Scheduler.later(i * 2, () -> {
                if (!p.isAlive() || p.isRemoved()) {
                    return;
                }
                Vec3 eye = p.getEyePosition();
                Vec3 dir = aim.yRot((float) angle).normalize();
                Vec3 end = rayEnd(p, l, eye, dir, 32);
                Vec3 from = eye.add(dir.scale(0.8)).add(0, -0.2, 0);

                Fx.sound(l, eye, "entity.arrow.shoot", 0.9f, 1.3f + 0.1f * (float) angle);
                Fx.line(l, ParticleTypes.END_ROD, from, end, 0.7);
                Fx.line(l, gold, from, end, 0.35);
                Fx.at(l, ParticleTypes.FLAME, from);

                int pierced = 0;
                for (LivingEntity t : along(p, l, eye, end, 0.8)) {
                    if (pierced >= 2) {
                        break;
                    }
                    int count = hitCount.getOrDefault(t, 0);
                    if (count >= 3) {
                        continue;
                    }
                    hitCount.put(t, count + 1);
                    hurt(p, l, t, 4f);
                    pierced++;
                    Fx.burst(l, ParticleTypes.FIREWORK, t.position().add(0, 1, 0), 8, 0.3, 0.12);
                }
                Fx.burst(l, ParticleTypes.CRIT, end, 6, 0.2, 0.2);
            });
        }
        // a little recoil for flavour
        push(p, aim.scale(-1), 0.25, 0.1);
    }

    // ------------------------------------------------------------------ 10. CAPRICORN

    private static void capricorn(ServerPlayer p, ServerLevel l) {
        Vec3 h = flat(p.getLookAngle());
        p.setDeltaMovement(h.x * 0.9, 1.45, h.z * 0.9);
        p.connection.send(new ClientboundSetEntityMotionPacket(p));
        long now = now(l);
        LEAPS.put(p.getUUID(), new Leap(now, now + 140));

        Fx.sound(l, p.position(), "entity.goat.long_jump", 1.4f, 0.7f);
        Fx.burst(l, ParticleTypes.CLOUD, p.position(), 30, 0.5, 0.08);

        ParticleOptions grey = Fx.dust(0xA89F91, 1.3f);
        Scheduler.repeat(2, 35, k -> {
            if (!p.isAlive() || p.isRemoved()) {
                return;
            }
            Vec3 pos = p.position();
            Fx.burst(l, ParticleTypes.CLOUD, pos, 3, 0.3, 0.01);
            Fx.burst(l, grey, pos.add(0, 0.5, 0), 3, 0.4, 0);
            Fx.ring(l, grey, pos, 0.9, 8, 0.1);
        });
    }

    private static void slam(ServerPlayer p, ServerLevel l) {
        Vec3 c = p.position();
        Fx.sound(l, c, "block.anvil.land", 1.4f, 0.6f);
        Fx.sound(l, c, "entity.iron_golem.attack", 1.2f, 0.6f);
        for (LivingEntity t : near(p, l, c, 6.5)) {
            hurt(p, l, t, 7f);
            push(t, t.position().subtract(c), 1.2, 0.6);
            eff(t, "slowness", 0, 60);
        }
        ParticleOptions grey = Fx.dust(0xA89F91, 1.6f);
        for (int i = 0; i < 7; i++) {
            final int r = i + 1;
            Scheduler.later(i * 2, () -> {
                Fx.ring(l, grey, c, r, r * 9, 0.15);
                Fx.ring(l, ParticleTypes.CLOUD, c, r, r * 3, 0.1);
            });
        }
        Fx.burst(l, ParticleTypes.EXPLOSION_EMITTER, c.add(0, 0.5, 0), 1, 0, 0);
    }

    // ------------------------------------------------------------------ 11. AQUARIUS

    private static void aquarius(ServerPlayer p, ServerLevel l) {
        Vec3 dir = p.getLookAngle();
        Vec3 origin = p.getEyePosition().add(0, -0.3, 0);
        double range = 12;
        double cos = Math.cos(Math.toRadians(35));

        Fx.sound(l, origin, "item.trident.riptide_3", 1.0f, 1.0f);
        Fx.sound(l, origin, "entity.dolphin.splash", 1.2f, 0.8f);

        for (LivingEntity t : near(p, l, p.position(), range + 1)) {
            Vec3 to = t.getBoundingBox().getCenter().subtract(origin);
            double d = to.length();
            if (d < 0.01 || d > range || to.normalize().dot(dir) < cos) {
                continue;
            }
            hurt(p, l, t, 4f);
            push(t, dir, 1.8, 0.45);
            eff(t, "slowness", 1, 60);
            t.clearFire();
        }
        p.clearFire();
        eff(p, "regeneration", 1, 80);

        Vec3 right = dir.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : right.normalize();
        final Vec3 rightF = right;
        final Vec3 up = rightF.cross(dir).normalize();
        ParticleOptions blue = Fx.dust(0x4DB8FF, 1.2f);
        for (int i = 0; i < 10; i++) {
            final int k = i;
            Scheduler.later(i, () -> {
                ThreadLocalRandom rnd = ThreadLocalRandom.current();
                double dist = 1.2 + k * 1.1;
                double spread = dist * Math.tan(Math.toRadians(33));
                for (int n = 0; n < 28; n++) {
                    double a = rnd.nextDouble() * Math.PI * 2;
                    double r = Math.sqrt(rnd.nextDouble()) * spread;
                    Vec3 pt = origin.add(dir.scale(dist)).add(rightF.scale(Math.cos(a) * r)).add(up.scale(Math.sin(a) * r));
                    ParticleOptions pick = switch (n % 4) {
                        case 0 -> ParticleTypes.BUBBLE;
                        case 1 -> ParticleTypes.SPLASH;
                        case 2 -> blue;
                        default -> ParticleTypes.CLOUD;
                    };
                    Fx.at(l, pick, pt);
                }
            });
        }
    }

    // ------------------------------------------------------------------ 12. PISCES

    private static void pisces(ServerPlayer p, ServerLevel l) {
        Fx.sound(l, p.position(), "block.enchantment_table.use", 1.2f, 0.6f);
        Fx.sound(l, p.position(), "entity.elder_guardian.curse", 0.7f, 1.4f);

        ParticleOptions violet = Fx.dust(0x8F7BFF, 1.3f);
        for (int i = 0; i < 10; i++) {
            final int k = i;
            Scheduler.later(i * 2, () -> {
                if (!p.isAlive() || p.isRemoved()) {
                    return;
                }
                Vec3 c = p.position();
                for (LivingEntity t : near(p, l, c, 10)) {
                    Vec3 to = c.subtract(t.position());
                    double d = to.length();
                    if (d < 1.2) {
                        continue;
                    }
                    Vec3 pull = to.normalize().scale(0.55);
                    t.setDeltaMovement(t.getDeltaMovement().scale(0.4).add(pull.x, 0.12, pull.z));
                    if (t instanceof ServerPlayer sp) {
                        sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                    }
                }
                for (int arm = 0; arm < 3; arm++) {
                    for (int j = 0; j < 14; j++) {
                        double radius = 9.5 - j * 0.65;
                        double a = arm * (Math.PI * 2 / 3) + j * 0.45 + k * 0.5;
                        double x = c.x + Math.cos(a) * radius;
                        double z = c.z + Math.sin(a) * radius;
                        double y = c.y + 0.3 + j * 0.05;
                        Fx.at(l, j % 2 == 0 ? violet : ParticleTypes.GLOW, x, y, z);
                        if (j % 4 == 0) {
                            Fx.at(l, ParticleTypes.END_ROD, x, y + 0.2, z);
                        }
                    }
                }
            });
        }
        Scheduler.later(22, () -> {
            if (!p.isAlive() || p.isRemoved()) {
                return;
            }
            Vec3 c = p.position();
            Fx.sound(l, c, "entity.generic.explode", 0.8f, 1.6f);
            Fx.burst(l, ParticleTypes.SQUID_INK, c.add(0, 1, 0), 40, 0.8, 0.12);
            Fx.burst(l, ParticleTypes.END_ROD, c.add(0, 1, 0), 40, 0.6, 0.3);
            Fx.ring(l, violet, c, 3, 30, 0.6);
            Fx.ring(l, violet, c, 6, 50, 0.6);
            for (LivingEntity t : near(p, l, c, 6)) {
                hurt(p, l, t, 3f);
                eff(t, "nausea", 0, 100);
                eff(t, "slowness", 0, 80);
                eff(t, "blindness", 0, 40);
            }
            eff(p, "invisibility", 0, 100);
            eff(p, "speed", 1, 100);
        });
    }

    // ------------------------------------------------------------------ shared helpers

    static ServerLevel lvl(ServerPlayer p) {
        return (ServerLevel) p.level();
    }

    static long now(ServerLevel l) {
        return l.getServer().getTickCount();
    }

    static void actionBar(ServerPlayer p, Component text) {
        p.connection.send(new ClientboundSetActionBarTextPacket(text));
    }

    static void eff(LivingEntity e, String effectId, int amplifier, int ticks) {
        e.addEffect(new MobEffectInstance(Reg.effect(effectId), ticks, amplifier));
    }

    /** Beacon-style effect: no particles, no HUD icon. */
    static void quietEff(LivingEntity e, String effectId, int amplifier, int ticks) {
        e.addEffect(new MobEffectInstance(Reg.effect(effectId), ticks, amplifier, true, false, false));
    }

    static void cleanse(LivingEntity e) {
        List<Holder<MobEffect>> bad = new ArrayList<>();
        for (MobEffectInstance inst : e.getActiveEffects()) {
            if (inst.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                bad.add(inst.getEffect());
            }
        }
        for (Holder<MobEffect> h : bad) {
            e.removeEffect(h);
        }
        e.clearFire();
    }

    private static void hurt(ServerPlayer p, ServerLevel l, LivingEntity target, float amount) {
        target.hurtServer(l, l.damageSources().playerAttack(p), amount);
    }

    static void push(Entity e, Vec3 dir, double horizontal, double vertical) {
        Vec3 h = new Vec3(dir.x, 0, dir.z);
        h = h.lengthSqr() < 1.0E-6 ? Vec3.ZERO : h.normalize();
        e.setDeltaMovement(h.x * horizontal, vertical, h.z * horizontal);
        if (e instanceof ServerPlayer sp) {
            sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
        }
    }

    private static Vec3 flat(Vec3 look) {
        Vec3 h = new Vec3(look.x, 0, look.z);
        return h.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : h.normalize();
    }

    private static boolean isTarget(ServerPlayer p, LivingEntity e) {
        return e != p && e.isAlive() && !e.isSpectator() && !e.isAlliedTo(p);
    }

    private static List<LivingEntity> near(ServerPlayer p, ServerLevel l, Vec3 c, double r) {
        AABB box = new AABB(c.x - r, c.y - r, c.z - r, c.x + r, c.y + r, c.z + r);
        return new ArrayList<>(l.getEntitiesOfClass(LivingEntity.class, box,
                e -> isTarget(p, e) && e.position().distanceTo(c) <= r));
    }

    private static List<LivingEntity> along(ServerPlayer p, ServerLevel l, Vec3 a, Vec3 b, double radius) {
        AABB box = new AABB(a, b).inflate(radius + 1.0);
        List<LivingEntity> found = new ArrayList<>(l.getEntitiesOfClass(LivingEntity.class, box,
                e -> isTarget(p, e)
                        && segmentDistance(e.getBoundingBox().getCenter(), a, b) <= radius + e.getBbWidth() * 0.5));
        found.sort(Comparator.comparingDouble((LivingEntity e) -> e.distanceToSqr(a)));
        return found;
    }

    private static double segmentDistance(Vec3 pt, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double len2 = ab.lengthSqr();
        double t = len2 < 1.0E-9 ? 0 : Math.max(0, Math.min(1, pt.subtract(a).dot(ab) / len2));
        return pt.distanceTo(a.add(ab.scale(t)));
    }

    private static Vec3 rayEnd(ServerPlayer p, ServerLevel l, Vec3 from, Vec3 dir, double range) {
        Vec3 to = from.add(dir.scale(range));
        BlockHitResult r = l.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return r.getType() == HitResult.Type.MISS ? to : r.getLocation();
    }

    /** How far the player can travel along dir (in 0.5 block steps) before hitting a solid block. */
    private static double freeDistance(ServerPlayer p, ServerLevel l, Vec3 dir, double max) {
        double d = 0;
        while (d + 0.5 <= max) {
            AABB moved = p.getBoundingBox().move(dir.scale(d + 0.5));
            if (!l.noCollision(p, moved)) {
                break;
            }
            d += 0.5;
        }
        return d;
    }
}
