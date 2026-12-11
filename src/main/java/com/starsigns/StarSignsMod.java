package com.starsigns;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public class StarSignsMod implements ModInitializer {
    public static final String MOD_ID = "starsigns";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        // keybind packet: client -> server
        PayloadTypeRegistry.serverboundPlay().register(ActivateAbilityPayload.TYPE, ActivateAbilityPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ActivateAbilityPayload.TYPE,
                (payload, context) -> Abilities.activate(context.player()));

        ModItems.init();
        SignCommands.register();
        Passives.registerHooks();

        ServerLifecycleEvents.SERVER_STARTED.register(SignStore::load);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            SignStore.save();
            Scheduler.clear();
            Abilities.clear();
        });

        // every player gets a random sign the first time they join
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            if (SignStore.assignIfMissing(player)) {
                Scheduler.later(50, () -> {
                    StarSign sign = SignStore.get(player);
                    if (sign != null && !player.isRemoved()) {
                        SignStore.announce(player, sign, false);
                    }
                });
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Scheduler.tick();
            Abilities.tick(server);
            if (server.getTickCount() % 20 == 0) {
                Passives.tickAll(server);
            }
        });

        LOGGER.info("Star Signs loaded: 12 signs, 12 abilities, 1 reroll item");
    }
}
