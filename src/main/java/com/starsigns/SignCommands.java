package com.starsigns;

import java.util.Arrays;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

/**
 * /starsign            show your sign, ability and passives
 * /starsign list       list all 12 signs
 * /starsign set        (moderator+) force a player's sign
 */
public final class SignCommands {
    private SignCommands() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("starsign")
                        .executes(ctx -> info(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.literal("list").executes(ctx -> list(ctx.getSource())))
                        .then(Commands.literal("set")
                                .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_MODERATOR))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("sign", StringArgumentType.word())
                                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                        Arrays.stream(StarSign.values()).map(StarSign::id), builder))
                                                .executes(SignCommands::set))))));
    }

    private static int info(CommandSourceStack src, ServerPlayer p) {
        StarSign s = SignStore.get(p);
        if (s == null) {
            src.sendFailure(Component.literal("You have no star sign yet."));
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Your star sign: ").append(s.title()), false);
        src.sendSuccess(() -> Component.literal("Ability: ").append(s.colored(s.abilityName))
                .append(Component.literal(" (" + s.cooldownSeconds + "s) - " + s.abilityDescription)), false);
        for (String passive : s.passives) {
            src.sendSuccess(() -> Component.literal(" * ").append(s.colored(passive)), false);
        }
        return 1;
    }

    private static int list(CommandSourceStack src) {
        for (StarSign s : StarSign.values()) {
            src.sendSuccess(() -> s.title().copy()
                    .append(Component.literal(" - " + s.abilityName + " (" + s.cooldownSeconds + "s)")), false);
        }
        return StarSign.values().length;
    }

    private static int set(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
        String id = StringArgumentType.getString(ctx, "sign");
        StarSign sign = StarSign.byId(id);
        if (sign == null) {
            ctx.getSource().sendFailure(Component.literal("Unknown star sign: " + id));
            return 0;
        }
        SignStore.set(target, sign);
        SignStore.announce(target, sign, true);
        ctx.getSource().sendSuccess(() -> Component.literal("Set ")
                .append(target.getDisplayName()).append(Component.literal(" to ")).append(sign.title()), true);
        return 1;
    }
}
