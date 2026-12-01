package com.computera.cpera.block;

import com.computera.cpera.blockentity.CabinetBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class CabinetBlock extends Block implements EntityBlock {
    public static final MapCodec<CabinetBlock> CODEC = simpleCodec(CabinetBlock::new);

    public CabinetBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CabinetBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> {
            if (blockEntity instanceof CabinetBlockEntity cabinet) {
                cabinet.serverTick();
            }
        };
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            com.computera.cpera.cluster.ClusterManager.invalidate(serverLevel, pos);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel level,
                                               BlockPos pos, boolean movedByPiston) {
        com.computera.cpera.cluster.ClusterManager.invalidate(level, pos);
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hitResult) {
        if (com.computera.cpera.util.WrenchSupport.isWrench(stack)) {
            return com.computera.cpera.util.WrenchSupport.handleBlockUse(stack, state, level, pos, player, hand, hitResult);
        }
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof CabinetBlockEntity cabinet
                && (stack.getItem() instanceof com.computera.cpera.item.ComputeCardItem
                    || stack.is(com.computera.cpera.registry.ModItems.HARD_DRIVE.get()))) {
            boolean isDrive = stack.is(com.computera.cpera.registry.ModItems.HARD_DRIVE.get());
            boolean inserted = isDrive
                    ? cabinet.insertDrive(stack)
                    : cabinet.insertCard(stack);
            if (inserted) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                if (isDrive) {
                    player.sendSystemMessage(Component.translatable("cpera.msg.cabinet.drive_inserted",
                            cabinet.installedDrives()));
                } else {
                    player.sendSystemMessage(Component.translatable("cpera.msg.cabinet.card_inserted",
                            cabinet.installedThreads()));
                }
            } else {
                player.sendSystemMessage(Component.translatable("cpera.msg.cabinet.no_free_slot"));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hitResult) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof CabinetBlockEntity cabinet) {
            if (player.isShiftKeyDown()) {
                ItemStack card = cabinet.popCard();
                if (card.isEmpty()) {
                    player.sendSystemMessage(Component.translatable("cpera.msg.cabinet.no_card"));
                } else if (!player.getInventory().add(card)) {
                    player.drop(card, false);
                }
                if (!card.isEmpty()) {
                    player.sendSystemMessage(Component.translatable("cpera.msg.cabinet.card_removed",
                            cabinet.installedThreads()));
                }
            } else if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                serverPlayer.openMenu(cabinet, buffer -> buffer.writeBlockPos(cabinet.getBlockPos()));
            }
        }
        return InteractionResult.SUCCESS;
    }
}
