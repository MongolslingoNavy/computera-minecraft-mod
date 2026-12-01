package com.computera.cpera.blockentity;

import com.computera.cpera.item.ProgramItems;
import com.computera.cpera.registry.ModBlockEntities;
import com.computera.cpera.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class PunchMachineBlockEntity extends BlockEntity {
    public PunchMachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PUNCH_MACHINE.get(), pos, state);
    }

    public void describeTo(Player player) {
        message(player, "cpera.msg.punch.describe");
    }

    public void useCard(Player player, ItemStack stack, InteractionHand hand) {
        TerminalBlockEntity terminal = adjacentTerminal();
        if (terminal == null) {
            message(player, "cpera.msg.punch.no_terminal");
            return;
        }
        if (stack.is(ModItems.BLANK_CARD.get())) {
            String file = terminal.editingFile(player);
            if (file == null || file.isEmpty()) {
                message(player, "cpera.msg.punch.open_file_first");
                return;
            }
            String source = terminal.fileSource(file);
            if (source == null) {
                message(player, "cpera.msg.punch.file_not_found", file);
                return;
            }
            String cardName = stripDrivePrefix(file);
            ItemStack card = new ItemStack(ModItems.PUNCHED_CARD.get(), 1);
            if (!ProgramItems.writeCard(card, cardName, source)) {
                message(player, "cpera.msg.punch.file_too_large");
                return;
            }
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            if (stack.isEmpty()) {
                player.setItemInHand(hand, card);
            } else if (!player.getInventory().add(card)) {
                player.drop(card, false);
            }
            message(player, "cpera.msg.punch.punched", cardName);
        } else if (stack.is(ModItems.PUNCHED_CARD.get())) {
            String name = stripDrivePrefix(ProgramItems.singleName(stack));
            String source = ProgramItems.read(stack, ProgramItems.singleName(stack));
            if (name.isEmpty() || source == null) {
                message(player, "cpera.msg.punch.card_empty");
                return;
            }
            if (terminal.saveFileFromCard(name, source)) {
                message(player, "cpera.msg.punch.loaded", name);
            } else {
                message(player, "cpera.msg.punch.save_failed");
            }
        } else {
            message(player, "cpera.msg.punch.hold_card");
        }
    }

    private static String stripDrivePrefix(String name) {
        if (name == null) {
            return "";
        }
        if (name.startsWith("hd1:") || name.startsWith("hd2:")) {
            return name.substring(4);
        }
        return name;
    }

    @Nullable
    public TerminalBlockEntity adjacentTerminal() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        for (Direction direction : Direction.values()) {
            BlockEntity blockEntity = serverLevel.getBlockEntity(worldPosition.relative(direction));
            if (blockEntity instanceof TerminalBlockEntity terminal) {
                return terminal;
            }
        }
        return null;
    }

    private static void message(Player player, String key, Object... args) {
        player.sendSystemMessage(Component.translatable(key, args));
    }
}
