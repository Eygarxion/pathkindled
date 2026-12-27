package com.pathkindled.debug;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.character.CharacterData;
import com.pathkindled.progression.Leveling;
import com.pathkindled.progression.Progression;
import com.pathkindled.race.Race;
import com.pathkindled.race.RacePowers;
import com.pathkindled.race.Races;
import com.pathkindled.resource.Resources;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class DebugCommands {
    private static final DynamicCommandExceptionType UNKNOWN_CLASS = new DynamicCommandExceptionType(
            id -> Component.translatable("commands.pathkindled.debug.setclass.invalid", id));

    private static final DynamicCommandExceptionType UNKNOWN_RACE = new DynamicCommandExceptionType(
            id -> Component.translatable("commands.pathkindled.debug.setrace.invalid", id));

    private static final SimpleCommandExceptionType PROTECTED_RECORD =
            new SimpleCommandExceptionType(Component.translatable("commands.pathkindled.debug.protected"));

    private DebugCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("pathkindled")
                .then(literal("debug")
                        .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(literal("info").executes(DebugCommands::info))
                        .then(literal("setclass")
                                .then(argument("class", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                                Arrays.stream(CharacterClass.values())
                                                        .map(CharacterClass::id),
                                                builder))
                                        .executes(DebugCommands::setClass)))
                        .then(literal("clearclass").executes(DebugCommands::clearClass))
                        .then(literal("setrace")
                                .then(argument("race", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                                Arrays.stream(Race.values()).map(Race::id), builder))
                                        .executes(DebugCommands::setRace)))
                        .then(literal("clearrace").executes(DebugCommands::clearRace))
                        .then(literal("addxp")
                                .then(argument("amount", IntegerArgumentType.integer(1))
                                        .executes(context -> progress(context, false))))
                        .then(literal("setlevel")
                                .then(argument("amount", IntegerArgumentType.integer(1, Leveling.MAX_LEVEL))
                                        .executes(context -> progress(context, true))))
                        .then(literal("setresource")
                                .then(argument("amount", IntegerArgumentType.integer(0))
                                        .executes(DebugCommands::setResource)))));
    }

    private static int info(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        CharacterData data = player.getData(CharacterAttachments.CHARACTER);
        context.getSource()
                .sendSuccess(
                        () -> Component.translatable(
                                "commands.pathkindled.debug.info",
                                data.classDisplayName(),
                                CharacterData.SCHEMA_VERSION),
                        false);
        context.getSource()
                .sendSuccess(
                        () -> Component.translatable(
                                "commands.pathkindled.debug.info.progress",
                                data.level(),
                                data.experience(),
                                Leveling.experienceForNextLevel(data.level()),
                                Leveling.skillPointsEarned(data.level()),
                                String.format(Locale.ROOT, "%.1f", player.getMaxHealth()),
                                String.format(
                                        Locale.ROOT,
                                        "%.1f / %.1f",
                                        Resources.current(player),
                                        Resources.maximum(player))),
                        false);
        data.preservedSave().ifPresent(original -> context.getSource()
                .sendSuccess(
                        () -> Component.translatable("commands.pathkindled.debug.info.protected", original.toString()),
                        false));
        return 1;
    }

    private static int setClass(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String id = StringArgumentType.getString(context, "class");
        CharacterClass characterClass = CharacterClass.byId(id).orElseThrow(() -> UNKNOWN_CLASS.create(id));

        if (!CharacterAttachments.trySetClass(player, Optional.of(characterClass))) {
            throw PROTECTED_RECORD.create();
        }
        context.getSource()
                .sendSuccess(
                        () -> Component.translatable(
                                "commands.pathkindled.debug.setclass.success", characterClass.displayName()),
                        false);
        return 1;
    }

    private static int setRace(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String id = StringArgumentType.getString(context, "race");
        Race race = Race.byId(id).orElseThrow(() -> UNKNOWN_RACE.create(id));
        Races.set(player, race);
        RacePowers.showRest(player);
        context.getSource()
                .sendSuccess(
                        () -> Component.translatable("commands.pathkindled.debug.setrace.success", race.displayName()),
                        false);
        return 1;
    }

    private static int clearRace(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Races.clear(context.getSource().getPlayerOrException());
        context.getSource()
                .sendSuccess(() -> Component.translatable("commands.pathkindled.debug.clearrace.success"), false);
        return 1;
    }

    private static int clearClass(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        CharacterData data = player.getData(CharacterAttachments.CHARACTER);
        if (data.protectedRecord()) {
            throw PROTECTED_RECORD.create();
        }
        if (data.characterClass().isEmpty()) {
            context.getSource().sendFailure(Component.translatable("commands.pathkindled.debug.clearclass.none"));
            return 0;
        }

        CharacterAttachments.trySetClass(player, Optional.empty());
        context.getSource()
                .sendSuccess(() -> Component.translatable("commands.pathkindled.debug.clearclass.success"), false);
        return 1;
    }

    private static int progress(CommandContext<CommandSourceStack> context, boolean setLevel)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        CharacterData before = player.getData(CharacterAttachments.CHARACTER);
        if (before.protectedRecord()) {
            throw PROTECTED_RECORD.create();
        }
        int amount = IntegerArgumentType.getInteger(context, "amount");
        if (setLevel) {
            Progression.setLevel(player, amount);
        } else {
            Progression.grantExperience(player, amount);
        }
        CharacterData after = player.getData(CharacterAttachments.CHARACTER);
        context.getSource()
                .sendSuccess(
                        () -> Component.translatable(
                                "commands.pathkindled.debug.progress.success", after.level(), after.experience()),
                        false);
        return 1;
    }

    private static int setResource(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (!Resources.available(player)) {
            context.getSource().sendFailure(Component.translatable("commands.pathkindled.debug.clearclass.none"));
            return 0;
        }
        Resources.set(player, IntegerArgumentType.getInteger(context, "amount"));
        context.getSource()
                .sendSuccess(
                        () -> Component.translatable(
                                "commands.pathkindled.debug.setresource.success",
                                String.format(
                                        Locale.ROOT,
                                        "%.1f / %.1f",
                                        Resources.current(player),
                                        Resources.maximum(player))),
                        false);
        return 1;
    }
}
