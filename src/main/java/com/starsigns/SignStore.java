package com.starsigns;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

/** Stores each player's star sign in the world folder (starsigns.properties, keyed by UUID). */
public final class SignStore {
    private static final Map<UUID, StarSign> SIGNS = new HashMap<>();
    private static Path file;

    private SignStore() {}

    public static void load(MinecraftServer server) {
        SIGNS.clear();
        file = server.getWorldPath(LevelResource.ROOT).resolve("starsigns.properties");
        if (!Files.exists(file)) {
            return;
        }
        Properties props = new Properties();
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            props.load(r);
        } catch (IOException e) {
            StarSignsMod.LOGGER.error("Could not read star signs", e);
            return;
        }
        for (String key : props.stringPropertyNames()) {
            try {
                SIGNS.put(UUID.fromString(key), StarSign.valueOf(props.getProperty(key)));
            } catch (IllegalArgumentException ignored) {
                // skip corrupted entries
            }
        }
        StarSignsMod.LOGGER.info("Loaded {} star sign assignments", SIGNS.size());
    }

    public static void save() {
        if (file == null) {
            return;
        }
        Properties props = new Properties();
        SIGNS.forEach((id, sign) -> props.setProperty(id.toString(), sign.name()));
        Path tmp = file.resolveSibling("starsigns.properties.tmp");
        try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            props.store(w, "Star Signs - player UUID to sign");
        } catch (IOException e) {
            StarSignsMod.LOGGER.error("Could not save star signs", e);
            return;
        }
        try {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            StarSignsMod.LOGGER.error("Could not replace star sign file", e);
        }
    }

    public static StarSign get(ServerPlayer p) {
        return SIGNS.get(p.getUUID());
    }

    public static void set(ServerPlayer p, StarSign sign) {
        SIGNS.put(p.getUUID(), sign);
        save();
    }

    /** Gives the player a random sign if they have none yet. Returns true if a sign was assigned. */
    public static boolean assignIfMissing(ServerPlayer p) {
        if (SIGNS.containsKey(p.getUUID())) {
            return false;
        }
        StarSign[] all = StarSign.values();
        set(p, all[ThreadLocalRandom.current().nextInt(all.length)]);
        return true;
    }

    /** Picks a new random sign that differs from the current one. */
    public static StarSign reroll(ServerPlayer p) {
        StarSign current = SIGNS.get(p.getUUID());
        List<StarSign> pool = new ArrayList<>(List.of(StarSign.values()));
        pool.remove(current);
        StarSign next = pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
        set(p, next);
        return next;
    }

    /** Big title + chat summary announcing a sign. */
    public static void announce(ServerPlayer p, StarSign s, boolean rerolled) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 25));
        p.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.literal(s.abilityName + " - press your ability key").withStyle(s.style())));
        p.connection.send(new ClientboundSetTitleTextPacket(s.title()));

        p.sendSystemMessage(Component.literal(rerolled ? "The stars have shifted. You are now " : "You were born under ")
                .append(s.title()));
        p.sendSystemMessage(Component.literal("Ability: ").append(s.colored(s.abilityName))
                .append(Component.literal(" (" + s.cooldownSeconds + "s cooldown) - " + s.abilityDescription)));
        for (String passive : s.passives) {
            p.sendSystemMessage(Component.literal(" * ").append(s.colored(passive)));
        }
    }
}
