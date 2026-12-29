package com.computera.cpera.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Server administration for network displays and cable connections. */
public final class ComputeraCommands {
    /** Registers the operator-only commands. */
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("cpera")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .then(Commands.literal("setdisplay")
                        .then(Commands.argument("pos", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                                .then(Commands.argument("mode", com.mojang.brigadier.arguments.StringArgumentType.word())
                                        .executes(ComputeraCommands::setDisplay))))
                .then(Commands.literal("fixconnections")
                        .executes(context -> fixConnections(context, 32))
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1, 64))
                                .executes(context -> fixConnections(
                                        context, IntegerArgumentType.getInteger(context, "radius"))))));
    }

    private static int fixConnections(CommandContext<CommandSourceStack> context, int radius) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        BlockPos center = BlockPos.containing(source.getPosition());
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int fixed = 0;
        for (int dy = -radius; dy <= radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    cursor.setWithOffset(center, dx, dy, dz);
                    BlockState state = level.getBlockState(cursor);
                    if (!(state.getBlock() instanceof com.computera.cpera.block.CordBlock)) {
                        continue;
                    }
                    BlockState updated = com.computera.cpera.block.Connections.withConnections(level, cursor, state);
                    if (updated != state) {
                        level.setBlock(cursor, updated, 3);
                        fixed++;
                    }
                }
            }
        }
        int result = fixed;
        source.sendSuccess(() -> Component.translatable("cpera.command.refreshed", result, radius), true);
        return fixed;
    }

    private static int setDisplay(CommandContext<CommandSourceStack> context) {
        BlockPos pos = net.minecraft.commands.arguments.coordinates.BlockPosArgument.getBlockPos(context, "pos");
        String posText = pos.getX() + "," + pos.getY() + "," + pos.getZ();
        String modeText = com.mojang.brigadier.arguments.StringArgumentType.getString(context, "mode");
        ServerLevel level = context.getSource().getLevel();
        if (level.getBlockEntity(pos) instanceof com.computera.cpera.blockentity.DisplayPanelBlockEntity panel) {
            panel.setMode(com.computera.cpera.blockentity.DisplayMode.byName(modeText));
            context.getSource().sendSuccess(() -> Component.translatable("cpera.command.mode", panel.mode().toString()), true);
            return 1;
        }
        context.getSource().sendFailure(Component.translatable("cpera.command.no_panel", posText));
        return 0;
    }

    private ComputeraCommands() {
    }
}
