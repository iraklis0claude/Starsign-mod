package com.starsigns;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

/** Client to server: "the player pressed the ability key". Carries no data; the server decides everything. */
public record ActivateAbilityPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ActivateAbilityPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(StarSignsMod.MOD_ID, "activate_ability"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ActivateAbilityPayload> CODEC =
            StreamCodec.unit(new ActivateAbilityPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
