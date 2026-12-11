package com.starsigns;

import java.util.Locale;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

/**
 * The 12 star signs. Each has one active ability (keybind) and several passives.
 * The actual behaviour lives in {@link Abilities} and {@link Passives}; this enum
 * holds the display data, colour and cooldown.
 */
public enum StarSign {
    ARIES("Aries", "♈", 0xFF5533, "Ram's Charge", 22,
            "Dash forward in a blazing charge, ramming everything in your path.",
            "Fire Immunity: fire and lava can't hurt you",
            "Headstrong: permanent Haste I",
            "Warrior's Fury: Strength I below 5 hearts"),

    TAURUS("Taurus", "♉", 0x8FBF4D, "Titan's Stomp", 28,
            "Slam the ground, sending a shockwave that damages, launches and slows nearby enemies.",
            "Hearty: +2 hearts (Health Boost I)",
            "Stand Your Ground: Resistance I while sneaking",
            "Iron Stomach: immune to Hunger and Nausea"),

    GEMINI("Gemini", "♊", 0xFFE45C, "Mirror Blink", 20,
            "Blink forward, leaving a twin afterimage behind that detonates after 1.6 seconds.",
            "Quick Step: Speed I",
            "Light Feet: Jump Boost I",
            "Weightless: no fall damage"),

    CANCER("Cancer", "♋", 0x3FD0D0, "Tidal Shell", 30,
            "Wrap yourself in a swirling shell for 6 seconds: big defence, and attackers take reflected damage.",
            "Gills: permanent Water Breathing",
            "Tide Runner: Dolphin's Grace while in water",
            "Hard Shell: Resistance I below 50% health"),

    LEO("Leo", "♌", 0xFFC83D, "Solar Roar", 35,
            "Unleash a sun-fire roar: damages, ignites and blasts back everything near you, and you gain Strength II.",
            "Sun's Favour: Strength I and Regeneration I in bright daylight",
            "Mane of Fire: anything that hits you is set on fire",
            "Pride: Resistance I at full health"),

    VIRGO("Virgo", "♍", 0x7DE08A, "Blooming Grace", 30,
            "Heal yourself and nearby players, cleanse bad effects and make nearby crops grow.",
            "Fortune's Child: Luck I",
            "Pure Body: immune to Poison, Hunger and Nausea",
            "Gentle Appetite: slowly refills hunger"),

    LIBRA("Libra", "♎", 0xF5C6F0, "Scales of Judgement", 30,
            "Judge every enemy nearby: the more hurt you are, the harder it hits, and you heal from it.",
            "Poise: Slow Falling while sneaking in the air",
            "Balance: Speed I below 50% health",
            "Fair Fight: immune to Weakness"),

    SCORPIO("Scorpio", "♏", 0x9B3DDB, "Venom Strike", 26,
            "Fire a venom bolt that poisons, withers and slows everything it hits, while you turn invisible.",
            "Night Eyes: permanent Night Vision",
            "Immunity: immune to Poison and Wither",
            "Nightstalker: Strength I in the dark"),

    SAGITTARIUS("Sagittarius", "♐", 0xFF9A3C, "Starfall Volley", 24,
            "Loose a fan of 7 piercing starlight beams in rapid succession.",
            "Centaur Legs: Jump Boost II",
            "Windrunner: Speed I while sprinting",
            "Arrow Dodge: 25% chance to dodge any projectile"),

    CAPRICORN("Capricorn", "♑", 0xA89F91, "Summit Leap", 30,
            "Leap high into the sky, then crash down with a mountain-breaking shockwave.",
            "Sure-Footed: no fall damage",
            "Mountain Goat: Jump Boost I",
            "Unshakable: immune to Slowness and Mining Fatigue, Resistance I above Y=100"),

    AQUARIUS("Aquarius", "♒", 0x4DB8FF, "Cascade", 24,
            "Blast a torrent of water in a cone, knocking enemies back and dousing flames.",
            "Rainbringer: Regeneration I and Speed I in water or rain",
            "Stormproof: immune to lightning",
            "Cleansing Flow: you can't be set on fire while wet"),

    PISCES("Pisces", "♓", 0x8F7BFF, "Dreamtide", 32,
            "Pull enemies into a spiralling whirlpool, then burst it into nausea and darkness while you fade from sight.",
            "Fin Reflexes: Dolphin's Grace while in water",
            "Deep Sight: Night Vision while underwater",
            "Lucid Dreamer: 15% chance to dream through any attack");

    public final String displayName;
    public final String symbol;
    public final int color;
    public final String abilityName;
    public final int cooldownSeconds;
    public final String abilityDescription;
    public final String[] passives;

    StarSign(String displayName, String symbol, int color, String abilityName, int cooldownSeconds,
             String abilityDescription, String... passives) {
        this.displayName = displayName;
        this.symbol = symbol;
        this.color = color;
        this.abilityName = abilityName;
        this.cooldownSeconds = cooldownSeconds;
        this.abilityDescription = abilityDescription;
        this.passives = passives;
    }

    public Style style() {
        return Style.EMPTY.withColor(TextColor.fromRgb(color));
    }

    /** Coloured, bold "symbol Name". */
    public Component title() {
        return Component.literal(symbol + " " + displayName).withStyle(style().withBold(true));
    }

    public Component colored(String text) {
        return Component.literal(text).withStyle(style());
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static StarSign byId(String id) {
        for (StarSign s : values()) {
            if (s.id().equalsIgnoreCase(id)) {
                return s;
            }
        }
        return null;
    }
}
