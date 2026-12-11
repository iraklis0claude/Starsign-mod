package com.starsigns.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.starsigns.ActivateAbilityPayload;
import com.starsigns.StarSignsMod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/** Registers the ability keybind (default: R, changeable in Options > Controls > Star Signs). */
public class StarSignsClient implements ClientModInitializer {
    private static KeyMapping abilityKey;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(StarSignsMod.MOD_ID, "main"));

        abilityKey = new KeyMapping("key.starsigns.ability", InputConstants.Type.KEYSYM, InputConstants.KEY_R, category);
        KeyMappingHelper.registerKeyMapping(abilityKey);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (abilityKey.consumeClick()) {
                if (client.player != null) {
                    ClientPlayNetworking.send(new ActivateAbilityPayload());
                }
            }
        });
    }
}
