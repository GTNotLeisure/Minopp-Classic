package com.hfstudio.minopp.block;

import java.util.ArrayList;
import java.util.List;

import com.hfstudio.minopp.config.PlatformConfig;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.item.HandActions;
import com.hfstudio.minopp.item.HandBinding;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

public class TableCommands {
    private TableCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("minopp")
                .then(Commands.literal("shout").executes(context -> shout(context.getSource().getPlayerOrException())))
                .then(Commands.literal("force_discard").requires(TableCommands::operator)
                        .executes(context -> force(context.getSource().getPlayerOrException(), false, 1)))
                .then(Commands.literal("force_draw").requires(TableCommands::operator)
                        .executes(context -> force(context.getSource().getPlayerOrException(), true, 1))
                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 100)).executes(context ->
                                force(context.getSource().getPlayerOrException(), true, IntegerArgumentType.getInteger(context, "count")))))
                .then(Commands.literal("set_table_award").requires(TableCommands::operator)
                        .executes(context -> award(context.getSource().getPlayerOrException())))
                .then(Commands.literal("set_table_demo").requires(TableCommands::operator)
                        .then(Commands.argument("enabled", BoolArgumentType.bool()).executes(context ->
                                demo(context.getSource().getPlayerOrException(), BoolArgumentType.getBool(context, "enabled")))))
                .then(Commands.literal("debug").requires(source -> source.getEntity() instanceof ServerPlayer player && PlatformConfig.debugger(player))
                        .executes(context -> debug(context.getSource().getPlayerOrException(), "start"))
                        .then(Commands.argument("action", StringArgumentType.greedyString())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(debugModes(), builder))
                                .executes(context -> debug(context.getSource().getPlayerOrException(), StringArgumentType.getString(context, "action"))))));
    }

    private static boolean operator(CommandSourceStack source) {
        return source.getEntity() instanceof ServerPlayer player && PlatformConfig.operator(player);
    }

    private static void requireOperator(ServerPlayer player) throws CommandSyntaxException {
        if (!PlatformConfig.operator(player)) throw error("commands.generic.permission");
    }

    private static CommandSyntaxException error(String key) {
        return new SimpleCommandExceptionType(Component.translatable(key)).create();
    }

    private static CommandSyntaxException requirement(String text) {
        return new SimpleCommandExceptionType(Component.literal("Requirement: " + text)).create();
    }

    public static List<String> debugModes() {
        List<String> modes = new ArrayList<>(CardGame.DEBUG_ACTIONS);
        modes.add(0, "start");
        for (String rule : CardGame.DEBUG_RULES) modes.add("rule:" + rule);
        return modes;
    }

    public static int shout(ServerPlayer player) throws CommandSyntaxException {
        if (!HandActions.shout(player)) throw error("game.minopp.play.no_game");
        return 1;
    }

    public static int force(ServerPlayer player, boolean draw, int count) throws CommandSyntaxException {
        requireOperator(player);
        TableEntity table = HandBinding.boundTable(player);
        if (table == null) throw error("game.minopp.play.no_game");
        table.force(player, draw, count);
        return 1;
    }

    public static int award(ServerPlayer player) throws CommandSyntaxException {
        requireOperator(player);
        if (player.getMainHandItem().isEmpty()) throw requirement("Hold an item");
        under(player).setAward(player.getMainHandItem());
        player.createCommandSourceStack().sendSuccess(() -> Component.literal("Table award set"), true);
        return 1;
    }

    public static int demo(ServerPlayer player, boolean enabled) throws CommandSyntaxException {
        requireOperator(player);
        under(player).setDemo(enabled);
        player.createCommandSourceStack().sendSuccess(() -> Component.literal("Table demo set"), true);
        return 1;
    }

    public static int debug(ServerPlayer player, String action) throws CommandSyntaxException {
        if (!PlatformConfig.debugger(player)) throw error("commands.generic.permission");
        TableEntity table = TableDirectory.nearest(player);
        if (table == null) throw error("game.minopp.debug.no_table");
        if (!action.equals("start") && (table.game() == null || !table.game().debug))
            throw error("game.minopp.debug.not_debug");
        table.debugCommand(player, action);
        return 1;
    }

    private static TableEntity under(ServerPlayer player) throws CommandSyntaxException {
        BlockPos pos = BlockPos.containing(player.getX(), player.getBoundingBox().minY - .2, player.getZ());
        if (player.level().hasChunkAt(pos)) {
            BlockState state = player.level().getBlockState(pos);
            if (state.getBlock() instanceof TableBlock) {
                BlockPos origin = state.getValue(TableBlock.PART).origin(pos);
                if (player.level().hasChunkAt(origin) && player.level().getBlockEntity(origin) instanceof TableEntity table)
                    return table;
            }
        }
        throw requirement("Stand on a table");
    }
}
