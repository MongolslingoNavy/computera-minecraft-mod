package com.computera.cpera.menu;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.computera.cpera.blockentity.TerminalBlockEntity;
import com.computera.cpera.cluster.ClusterManager;
import com.computera.cpera.device.DeviceRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import com.computera.cpera.blockentity.CabinetBlockEntity;
import com.computera.cpera.blockentity.CrateBlockEntity;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

public final class RemoteMenus {
    private static final class Session {
        final ServerPlayer player;
        final TerminalBlockEntity terminal;
        final BlockEntity target;
        @Nullable
        final BlockPos pairedPos;
        @Nullable
        final BlockEntity pairedTarget;
        final Block block;
        final boolean paired;

        Session(ServerPlayer player, TerminalBlockEntity terminal, BlockEntity target) {
            this.player = player;
            this.terminal = terminal;
            this.target = target;
            this.block = target.getBlockState().getBlock();
            this.paired = pairedChest(target.getBlockState());
            BlockPos pairPos = null;
            BlockEntity pairBe = null;
            if (target.getLevel() instanceof ServerLevel serverLevel) {
                BlockState state = target.getBlockState();
                if (state.getBlock() instanceof ChestBlock
                        && state.hasProperty(ChestBlock.TYPE)
                        && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                    BlockPos other = target.getBlockPos().relative(ChestBlock.getConnectedDirection(state));
                    if (serverLevel.hasChunkAt(other)) {
                        pairPos = other.immutable();
                        pairBe = serverLevel.getBlockEntity(other);
                    }
                }
            }
            this.pairedPos = pairPos;
            this.pairedTarget = pairBe;
        }
    }

    private static final Map<AbstractContainerMenu, Session> SESSIONS = new WeakHashMap<>();

    /** Addon hosts opt in explicitly and must re-evaluate all non-distance constraints on each access. */
    public interface RemoteTarget {
        boolean mayOpenRemote(ServerPlayer player, TerminalBlockEntity terminal);
        boolean stillValidRemote(ServerPlayer player, AbstractContainerMenu menu, TerminalBlockEntity terminal);
    }

    private static boolean pairedChest(BlockState state) {
        return state.getBlock() instanceof ChestBlock && state.hasProperty(ChestBlock.TYPE)
                && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE;
    }

    private static Class<? extends AbstractContainerMenu> vanillaMenu(Block block) {
        if (block == Blocks.CHEST || block == Blocks.TRAPPED_CHEST || block == Blocks.BARREL) return ChestMenu.class;
        if (block == Blocks.FURNACE) return FurnaceMenu.class;
        if (block == Blocks.SMOKER) return SmokerMenu.class;
        if (block == Blocks.BLAST_FURNACE) return BlastFurnaceMenu.class;
        if (block == Blocks.HOPPER) return HopperMenu.class;
        if (block == Blocks.DISPENSER || block == Blocks.DROPPER) return DispenserMenu.class;
        if (block == Blocks.BREWING_STAND) return BrewingStandMenu.class;
        if (block.getClass() == ShulkerBoxBlock.class
                && BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("minecraft")) return ShulkerBoxMenu.class;
        return null;
    }

    public static boolean canOpen(ServerPlayer player, TerminalBlockEntity terminal, BlockEntity target) {
        if (target == null || target.isRemoved() || player.isSpectator()
                || !(player.level() instanceof ServerLevel level) || target.getLevel() != level
                || !level.mayInteract(player, target.getBlockPos())) return false;
        if (target instanceof RemoteTarget addon) return addon.mayOpenRemote(player, terminal);
        return target.getClass() == CabinetBlockEntity.class || target.getClass() == CrateBlockEntity.class
                || vanillaMenu(target.getBlockState().getBlock()) != null;
    }

    private static boolean supported(Session session, AbstractContainerMenu menu) {
        if (session.target instanceof RemoteTarget addon) {
            return addon.stillValidRemote(session.player, menu, session.terminal);
        }
        if (session.target.getClass() == CabinetBlockEntity.class) return menu.getClass() == CabinetMenu.class;
        if (session.target.getClass() == CrateBlockEntity.class) return menu.getClass() == CrateMenu.class;
        return vanillaMenu(session.block) == menu.getClass();
    }

    public static void register(ServerPlayer player, TerminalBlockEntity terminal, BlockEntity target) {
        tryRegister(player, terminal, target);
    }

    public static boolean tryRegister(ServerPlayer player, TerminalBlockEntity terminal, BlockEntity target) {
        if (!canOpen(player, terminal, target)) return false;
        var session = new Session(player, terminal, target);
        if (!supported(session, player.containerMenu)) return false;
        SESSIONS.put(player.containerMenu, session);
        return true;
    }

    public static void onLevelUnload(ServerLevel level) {
        SESSIONS.values().removeIf(session -> session.target.getLevel() == level || session.terminal.getLevel() == level);
    }

    public static void clearAll() {
        SESSIONS.clear();
    }

    public static boolean stillValid(AbstractContainerMenu menu, Player player) {
        return stillValid(menu, player, args -> menu.stillValid(player));
    }

    public static boolean stillValid(AbstractContainerMenu menu, Player player, Operation<Boolean> original) {
        if (menu instanceof CabinetMenu || menu instanceof CrateMenu || !SESSIONS.containsKey(menu)) {
            return original.call(menu, player);
        }
        return validSession(menu, player);
    }

    static boolean hasSession(AbstractContainerMenu menu) {
        return SESSIONS.containsKey(menu);
    }

    static boolean validSession(AbstractContainerMenu menu, Player player) {
        var session = SESSIONS.get(menu);
        if (session == null) return false;
        if (validate(session, menu, player)) return true;
        SESSIONS.remove(menu);
        return false;
    }

    private static boolean validate(Session session, AbstractContainerMenu menu, Player player) {
        if (player != session.player || player.containerMenu != menu || !session.terminal.canAccess(session.player)
                || !(player.level() instanceof ServerLevel level)
                || !canOpen(session.player, session.terminal, session.target)
                || !supported(session, menu)) return false;
        BlockPos pos = session.target.getBlockPos();
        if (!level.hasChunkAt(pos) || level.getBlockEntity(pos) != session.target) return false;
        var state = level.getBlockState(pos);
        if (state.getBlock() != session.block || session.paired != pairedChest(state)) return false;
        if (session.paired) {
            if (session.pairedPos == null || session.pairedTarget == null || session.pairedTarget.isRemoved()
                    || !pos.relative(ChestBlock.getConnectedDirection(state)).equals(session.pairedPos)
                    || !level.hasChunkAt(session.pairedPos) || !level.mayInteract(player, session.pairedPos)
                    || level.getBlockEntity(session.pairedPos) != session.pairedTarget) return false;
            var other = level.getBlockState(session.pairedPos);
            if (!pairedChest(other) || other.getBlock() != session.block
                    || !session.pairedPos.relative(ChestBlock.getConnectedDirection(other)).equals(pos)
                    || session.pairedTarget instanceof BaseContainerBlockEntity container && !container.canOpen(player))
                return false;
        }
        if (session.target instanceof BaseContainerBlockEntity container && !container.canOpen(player)) return false;
        if (vanillaMenu(session.block) != null && state.getMenuProvider(level, pos) == null) return false;
        var cluster = ClusterManager.clusterFor(level, session.terminal.getBlockPos());
        if (cluster == null) return false;
        return session.target instanceof CabinetBlockEntity
                ? DeviceRegistry.cabinets(level, cluster).containsValue(pos)
                : DeviceRegistry.positions(level, cluster).containsValue(pos);
    }

    private RemoteMenus() {}
}
