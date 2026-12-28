package com.tacticalops;

import com.tacticalops.RoundManager.Team;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.CommandSource;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.List;

import static net.minecraft.server.command.CommandManager.literal;
import static net.minecraft.server.command.CommandManager.argument;

public final class TacticalCommands {
    private static final List<String> BUY_ITEMS = List.of("rifle", "smg", "pistol", "vest", "helmet");

    private TacticalCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));
    }

    private static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("tactical")
                .then(literal("join")
                        .then(literal("alpha").executes(context -> join(context, Team.ALPHA)))
                        .then(literal("bravo").executes(context -> join(context, Team.BRAVO))))
                .then(literal("leave").executes(TacticalCommands::leave))
                .then(literal("start").executes(TacticalCommands::start))
                .then(literal("stop").executes(TacticalCommands::stop))
                .then(literal("practice").executes(TacticalCommands::practice))
                .then(literal("buy")
                        .then(argument("item", StringArgumentType.word())
                                .suggests((context, builder) -> CommandSource.suggestMatching(BUY_ITEMS, builder))
                                .executes(context -> buy(context, StringArgumentType.getString(context, "item")))))
                .then(literal("status").executes(TacticalCommands::status))
                .then(literal("help").executes(TacticalCommands::help)));
    }

    private static int join(CommandContext<ServerCommandSource> context, Team team) throws CommandSyntaxException {
        return RoundManager.join(context.getSource().getPlayerOrThrow(), team) ? 1 : 0;
    }

    private static int leave(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        RoundManager.leave(context.getSource().getPlayerOrThrow());
        return 1;
    }

    private static int start(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        if (!canManage(source)) {
            source.sendError(Text.translatable("message.tacticalops.no_permission"));
            return 0;
        }
        if (!RoundManager.start(source.getServer())) {
            source.sendError(Text.translatable("message.tacticalops.start_failed"));
            return 0;
        }
        return 1;
    }

    private static int stop(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        if (!canManage(source)) {
            source.sendError(Text.translatable("message.tacticalops.no_permission"));
            return 0;
        }
        if (!RoundManager.stop(source.getServer())) {
            source.sendError(Text.translatable("message.tacticalops.no_active_round"));
            return 0;
        }
        return 1;
    }

    private static int practice(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        RoundManager.practice(context.getSource().getPlayerOrThrow());
        return 1;
    }

    private static int buy(CommandContext<ServerCommandSource> context, String item) throws CommandSyntaxException {
        return RoundManager.buy(context.getSource().getPlayerOrThrow(), item) ? 1 : 0;
    }

    private static int status(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        RoundManager.status(context.getSource().getPlayerOrThrow());
        return 1;
    }

    private static int help(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        player.sendMessage(Text.translatable("message.tacticalops.help_join"), false);
        player.sendMessage(Text.translatable("message.tacticalops.help_buy"), false);
        player.sendMessage(Text.translatable("message.tacticalops.help_start"), false);
        player.sendMessage(Text.translatable("message.tacticalops.help_status"), false);
        return 1;
    }

    private static boolean canManage(ServerCommandSource source) {
        return source.hasPermissionLevel(2) || source.getServer().isSingleplayer();
    }
}
