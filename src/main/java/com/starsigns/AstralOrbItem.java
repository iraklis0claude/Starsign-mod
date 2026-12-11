package com.starsigns;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Right-click to throw your fate to the stars: rerolls your star sign (always a different one). */
public class AstralOrbItem extends Item {
    public AstralOrbItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            ItemStack stack = player.getItemInHand(hand);
            StarSign next = SignStore.reroll(sp);
            if (!player.hasInfiniteMaterials()) {
                stack.shrink(1);
            }
            Abilities.setCooldown(sp, 20);
            playRerollEffects(sl, sp, next);
        }
        return InteractionResult.SUCCESS;
    }

    private static void playRerollEffects(ServerLevel l, ServerPlayer p, StarSign next) {
        Vec3 start = p.position();
        ParticleOptions color = Fx.dust(next.color, 1.4f);

        Fx.sound(l, start, "block.beacon.activate", 1.0f, 1.5f);
        Fx.sound(l, start, "block.enchantment_table.use", 1.0f, 0.8f);

        // A rising double-helix of stars that tightens as it climbs
        Scheduler.repeat(1, 40, k -> {
            if (!p.isAlive() || p.isRemoved()) {
                return;
            }
            Vec3 c = p.position();
            double y = k * 0.06;
            double radius = 2.2 - k * 0.045;
            for (int strand = 0; strand < 2; strand++) {
                double a = k * 0.45 + strand * Math.PI;
                double x = c.x + Math.cos(a) * radius;
                double z = c.z + Math.sin(a) * radius;
                Fx.at(l, color, x, c.y + y, z);
                Fx.at(l, ParticleTypes.END_ROD, x, c.y + y + 0.1, z);
                Fx.at(l, ParticleTypes.ENCHANT, x, c.y + y + 0.2, z);
            }
            if (k % 8 == 0) {
                Fx.ring(l, color, c, 1.2 + k * 0.05, 16, 0.1);
            }
        });

        Scheduler.later(42, () -> {
            if (!p.isAlive() || p.isRemoved()) {
                return;
            }
            Vec3 c = p.position().add(0, 1, 0);
            Fx.sound(l, c, "item.totem.use", 0.8f, 1.4f);
            Fx.sound(l, c, "entity.firework_rocket.blast", 1.0f, 1.0f);
            Fx.burst(l, ParticleTypes.TOTEM_OF_UNDYING, c, 60, 0.6, 0.5);
            Fx.burst(l, ParticleTypes.FIREWORK, c, 40, 0.5, 0.3);
            Fx.ring(l, color, p.position(), 2.5, 40, 0.2);
            Fx.ring(l, color, p.position(), 4.0, 60, 0.2);
            SignStore.announce(p, next, true);
        });
    }
}
