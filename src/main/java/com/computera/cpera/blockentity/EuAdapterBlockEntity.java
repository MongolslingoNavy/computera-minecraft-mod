package com.computera.cpera.blockentity;

import com.computera.cpera.cluster.ClusterManager;
import com.computera.cpera.registry.ModBlockEntities;
import com.computera.cpera.registry.ModBlocks;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import org.jetbrains.annotations.Nullable;

/** Cluster Power Adapter. The existing eu_adapter block and block entity IDs remain valid. */
public class EuAdapterBlockEntity extends BlockEntity {
    private static final int CLUSTER_LIMIT = 1_000;
    private final ClusterEnergy energy = new ClusterEnergy(this, 100_000);
    private long lastTick = Long.MIN_VALUE;
    private int sent;

    public EuAdapterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.EU_ADAPTER.get(), pos, state);
    }

    /** Internal storage. Platform callers receive a live, sided port instead. */
    public EnergyHandler energy() {
        return energy;
    }

    /** A directionless query can inspect the buffer but cannot move energy. */
    public EnergyHandler energyPort(@Nullable Direction side) {
        return energy.port(side != null);
    }

    /** Returns the committed transfer to cabinets for the current server tick. */
    public int sentThisTick() {
        return level != null && level.getGameTime() == lastTick ? sent : 0;
    }

    /** Distribute one shared budget across unique, loaded cabinets only. */
    public void serverTick() {
        if (isRemoved() || !(level instanceof ServerLevel serverLevel)) return;
        if (lastTick != serverLevel.getGameTime()) {
            lastTick = serverLevel.getGameTime();
            sent = 0;
        }
        if (energy.getAmountAsLong() == 0 || sent >= CLUSTER_LIMIT) return;
        Set<BlockPos> targets = new LinkedHashSet<>();
        for (Direction direction : Direction.values()) {
            BlockPos neighbor = worldPosition.relative(direction);
            if (!serverLevel.hasChunkAt(neighbor)) continue;
            BlockState state = serverLevel.getBlockState(neighbor);
            if (state.is(ModBlocks.CABINET.get())) {
                targets.add(neighbor);
            } else if (!state.is(ModBlocks.CABLE.get()) && !state.is(ModBlocks.LOGISTICS_PIPE.get())) {
                continue;
            }
            var cluster = ClusterManager.clusterFor(serverLevel, neighbor);
            if (cluster != null) targets.addAll(cluster.cabinets());
        }
        for (BlockPos target : targets) {
            if (sent >= CLUSTER_LIMIT || energy.getAmountAsLong() == 0) break;
            if (!target.equals(worldPosition) && serverLevel.hasChunkAt(target)
                    && serverLevel.getBlockEntity(target) instanceof CabinetBlockEntity cabinet
                    && !cabinet.isRemoved()) {
                sent += EnergyHandlerUtil.move(energy, cabinet.energy(), CLUSTER_LIMIT - sent, null);
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        energy.serialize(output.child("Energy"));
        if (sentThisTick() > 0) {
            output.putLong("TransferTick", lastTick);
            output.putInt("TransferredFe", sent);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.child("Energy").ifPresent(energy::deserialize);
        lastTick = input.getLongOr("TransferTick", Long.MIN_VALUE);
        sent = Math.clamp(input.getIntOr("TransferredFe", 0), 0, CLUSTER_LIMIT);
    }
}
