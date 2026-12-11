package com.starsigns;

import java.util.List;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;

public final class ModItems {
    private ModItems() {}

    public static final ResourceKey<Item> ASTRAL_ORB_KEY = ResourceKey.create(Registries.ITEM,
            Identifier.fromNamespaceAndPath(StarSignsMod.MOD_ID, "astral_orb"));

    private static final Style LORE = Style.EMPTY.withColor(TextColor.fromRgb(0xB9A7FF)).withItalic(false);

    public static final Item ASTRAL_ORB = Registry.register(BuiltInRegistries.ITEM, ASTRAL_ORB_KEY,
            new AstralOrbItem(new Item.Properties()
                    .setId(ASTRAL_ORB_KEY)
                    .stacksTo(16)
                    .rarity(Rarity.EPIC)
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
                    .component(DataComponents.LORE, new ItemLore(List.of(
                            Component.literal("Right-click to cast your fate to the stars.").withStyle(LORE),
                            Component.literal("Rerolls your star sign into a different one.").withStyle(LORE))))));

    /** Call from the mod initializer to make sure the static fields above are loaded. */
    public static void init() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(output -> output.accept(ASTRAL_ORB));
    }
}
