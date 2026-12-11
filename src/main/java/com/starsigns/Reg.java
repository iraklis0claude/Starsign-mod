package com.starsigns;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;

/**
 * Looks vanilla effects and sounds up by their stable registry id
 * (for example "speed" or "entity.enderman.teleport") instead of by Java constant name.
 * Registry ids don't change between versions, constant names sometimes do.
 */
public final class Reg {
    private static final Map<String, Holder<MobEffect>> EFFECTS = new HashMap<>();
    private static final Map<String, Optional<SoundEvent>> SOUNDS = new HashMap<>();

    private Reg() {}

    public static Holder<MobEffect> effect(String path) {
        return EFFECTS.computeIfAbsent(path, p -> BuiltInRegistries.MOB_EFFECT
                .get(ResourceKey.create(Registries.MOB_EFFECT, Identifier.withDefaultNamespace(p)))
                .orElseThrow(() -> new IllegalStateException("Unknown mob effect: " + p)));
    }

    public static Optional<SoundEvent> sound(String path) {
        return SOUNDS.computeIfAbsent(path, p -> BuiltInRegistries.SOUND_EVENT
                .get(ResourceKey.create(Registries.SOUND_EVENT, Identifier.withDefaultNamespace(p)))
                .map(h -> h.value()));
    }
}
