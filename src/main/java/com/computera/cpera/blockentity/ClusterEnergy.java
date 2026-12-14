package com.computera.cpera.blockentity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Native FE storage. The 3.9.9 Energy.energy value already uses FE. */
final class ClusterEnergy extends SimpleEnergyHandler {
    private final BlockEntity owner;
    private final EnergyHandler readOnly = new Port(false);
    private final EnergyHandler sided = new Port(true);

    ClusterEnergy(BlockEntity owner, int capacity) {
        super(capacity, 10_000);
        this.owner = owner;
    }

    @Override
    protected void onEnergyChanged(int previousAmount) {
        if (previousAmount != energy) owner.setChanged();
    }

    EnergyHandler port(boolean hasSide) {
        return hasSide ? sided : readOnly;
    }

    private final class Port implements EnergyHandler {
        private final boolean writable;

        private Port(boolean writable) {
            this.writable = writable;
        }

        private boolean live() {
            return !owner.isRemoved() && owner.getLevel() instanceof ServerLevel level
                    && level.hasChunkAt(owner.getBlockPos()) && level.getBlockEntity(owner.getBlockPos()) == owner;
        }

        @Override
        public long getAmountAsLong() {
            return owner.isRemoved() ? 0 : energy;
        }

        @Override
        public long getCapacityAsLong() {
            return owner.isRemoved() ? 0 : capacity;
        }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            TransferPreconditions.checkNonNegative(amount);
            return writable && live() ? ClusterEnergy.this.insert(amount, transaction) : 0;
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            TransferPreconditions.checkNonNegative(amount);
            return writable && live() ? ClusterEnergy.this.extract(amount, transaction) : 0;
        }
    }
}
