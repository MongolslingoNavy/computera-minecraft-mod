package com.computera.cpera.block;

import com.computera.cpera.blockentity.EuAdapterBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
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

public class EuAdapterBlock extends Block implements EntityBlock {
    public static final MapCodec<EuAdapterBlock> CODEC = simpleCodec(EuAdapterBlock::new);

    public EuAdapterBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EuAdapterBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> {
            if (blockEntity instanceof EuAdapterBlockEntity adapter) {
                adapter.serverTick();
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
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        com.computera.cpera.cluster.ClusterManager.invalidate(level, pos);
    }

    @Override
    protected InteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level level,
                                          BlockPos pos, Player player, net.minecraft.world.InteractionHand hand,
                                          BlockHitResult hitResult) {
        if (com.computera.cpera.util.WrenchSupport.isWrench(stack)) {
            return com.computera.cpera.util.WrenchSupport.handleBlockUse(stack, state, level, pos, player, hand, hitResult);
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hitResult) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof EuAdapterBlockEntity adapter) {
            Component status = !com.computera.cpera.compat.MachineraEu.available()
                    ? Component.translatable("cpera.msg.eu_adapter.not_installed")
                    : Component.translatable(adapter.connected()
                            ? "cpera.msg.eu_adapter.connected"
                            : "cpera.msg.eu_adapter.disconnected");
            player.sendSystemMessage(Component.translatable(
                    "cpera.msg.eu_adapter.status", adapter.energy().getAmountAsLong(), status));
        }
        return InteractionResult.SUCCESS;
    }
}
