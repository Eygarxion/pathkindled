package com.pathkindled.progression;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.pathkindled.api.PathkindledApi;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class ExperienceCommand {
    private ExperienceCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("pathkindled")
                .then(literal("experience")
                        .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(argument("players", EntityArgument.players())
                                .then(argument("amount", IntegerArgumentType.integer(1))
                                        .executes(context -> give(context, Leveling.MAX_LEVEL))
                                        .then(argument("levels", IntegerArgumentType.integer(1, Leveling.MAX_LEVEL))
                                                .executes(context -> give(
                                                        context,
                                                        IntegerArgumentType.getInteger(context, "levels"))))))));
    }

    private static int give(CommandContext<CommandSourceStack> context, int levelsAtMost)
            throws CommandSyntaxException {
        int learned = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            long given = PathkindledApi.grantExperience(
                    player, IntegerArgumentType.getInteger(context, "amount"), levelsAtMost);
            if (given > 0) {
                player.sendSystemMessage(Component.translatable("commands.pathkindled.experience.received", given)
                        .withStyle(ChatFormatting.GREEN));
                learned++;
            }
        }
        int players = learned;
        context.getSource()
                .sendSuccess(
                        () -> Component.translatable(
                                "commands.pathkindled.experience.success",
                                IntegerArgumentType.getInteger(context, "amount"),
                                players),
                        true);
        return learned;
    }
}
