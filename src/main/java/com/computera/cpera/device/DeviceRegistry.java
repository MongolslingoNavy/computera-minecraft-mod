package com.computera.cpera.device;

import com.computera.cpera.blockentity.CabinetBlockEntity;
import com.computera.cpera.blockentity.CrateBlockEntity;
import com.computera.cpera.cluster.Cluster;
import com.computera.cpera.script.Device;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class DeviceRegistry {
    public record DeviceEntry(String key, BlockPos pos, @Nullable Direction accessSide, boolean fluid) {
        /** Stable address for saved rules and UI operations. Display names remain script-compatible. */
        public String address(ServerLevel level) {
            return addressOf(level, pos, accessSide, fluid ? "fluid" : "item");
        }
    }

    private static String addressOf(ServerLevel level, BlockPos pos, Direction side, String channel) {
        String id = level.dimension().identifier() + "@" + pos.asLong() + "@"
                + BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()) + "@"
                + (side == null ? "*" : side.getName()) + "@" + channel;
        // The logistics command syntax reserves ':', ',' and '|'.
        return "@" + java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString(id.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public static Map<String, DeviceEntry> addressed(ServerLevel level, Cluster cluster) {
        Map<String, DeviceEntry> result = new LinkedHashMap<>();
        scanEntries(level, cluster, entry -> result.putIfAbsent(entry.address(level), entry));
        return result;
    }

    /** Menu-only targets do not expose inventory slots or participate in script discovery. */
    public static Map<String, BlockPos> cabinets(ServerLevel level, Cluster cluster) {
        Map<String, BlockPos> result = new LinkedHashMap<>();
        for (var pos : cluster.cabinets()) {
            if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof CabinetBlockEntity cabinet
                    && !cabinet.isRemoved()) {
                result.put(addressOf(level, pos, null, "menu"), pos);
            }
        }
        return result;
    }

    public static Map<String, DeviceEntry> entries(ServerLevel level, Cluster cluster) {
        Map<String, DeviceEntry> map = new LinkedHashMap<>();
        scanEntries(level, cluster, entry -> map.put(entry.key(), entry));
        return map;
    }

    public static Map<String, BlockPos> positions(ServerLevel level, Cluster cluster) {
        Map<String, BlockPos> map = new LinkedHashMap<>();
        scanEntries(level, cluster, entry -> map.put(entry.key(), entry.pos()));
        return map;
    }

    public static List<String> describe(ServerLevel level, Cluster cluster) {
        List<String> lines = new ArrayList<>();
        scanEntries(level, cluster, entry ->
                lines.add(entry.key() + "  "
                        + BuiltInRegistries.BLOCK.getKey(level.getBlockState(entry.pos()).getBlock()).getPath()
                        + " @ " + entry.pos().toShortString()));
        return lines;
    }

    @Nullable
    public static ResourceHandler<ItemResource> itemHandler(ServerLevel level, DeviceEntry entry) {
        if (entry == null || entry.fluid() || !level.hasChunkAt(entry.pos())) {
            return null;
        }
        return level.getCapability(Capabilities.Item.BLOCK, entry.pos(), entry.accessSide());
    }

    @Nullable
    public static ResourceHandler<FluidResource> fluidHandler(ServerLevel level, DeviceEntry entry) {
        if (entry == null || !entry.fluid() || !level.hasChunkAt(entry.pos())) {
            return null;
        }
        return level.getCapability(Capabilities.Fluid.BLOCK, entry.pos(), entry.accessSide());
    }

    private interface EntrySink {
        void accept(DeviceEntry entry);
    }

    private static void scanEntries(ServerLevel level, Cluster cluster, EntrySink sink) {
        Map<BlockPos, Set<Direction>> contacts = new LinkedHashMap<>();
        Set<BlockPos> blocks = cluster.blocks();
        for (BlockPos base : blocks) {
            if (!level.hasChunkAt(base)) continue;
            for (Direction direction : Direction.values()) {
                BlockPos pos = base.relative(direction);
                if (!blocks.contains(pos) && level.hasChunkAt(pos)) {
                    contacts.computeIfAbsent(pos.immutable(), ignored -> new LinkedHashSet<>())
                            .add(direction.getOpposite());
                }
            }
        }
        Map<String, Integer> counters = new HashMap<>();
        Set<BlockPos> crateRoots = new HashSet<>();
        var items = new DeviceContacts();
        var fluids = new DeviceContacts();
        Set<BlockPos> wiredItems = new HashSet<>();
        for (var contact : contacts.entrySet()) {
            var pos = contact.getKey();
            var block = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
            var host = level.getBlockEntity(pos);
            // Vanilla non-sided container facades can be newly allocated on each query.
            boolean shared = block.getNamespace().equals("minecraft") && host instanceof net.minecraft.world.Container
                    && !(host instanceof net.minecraft.world.WorldlyContainer);
            if (items.visit(contact.getValue(), side -> level.getCapability(Capabilities.Item.BLOCK, pos, side),
                    shared, side -> {
                        if (host instanceof CrateBlockEntity crate && !crateRoots.add(crate.groupRoot())) return;
                        emit(sink, counters, block.getPath(), pos, side, false);
                    })) wiredItems.add(pos);
            fluids.visit(contact.getValue(), side -> level.getCapability(Capabilities.Fluid.BLOCK, pos, side), false,
                    side -> emit(sink, counters, block.getPath(), pos, side, true));
        }
        // Network connectors currently pair item containers only, on their recorded face.
        for (BlockPos cabinetPos : cluster.cabinets()) {
            if (!level.hasChunkAt(cabinetPos)
                    || !(level.getBlockEntity(cabinetPos) instanceof CabinetBlockEntity cabinet)) continue;
            cabinet.pruneWireless(level);
            for (BlockPos pos : List.copyOf(cabinet.wireless())) {
                if (!level.hasChunkAt(pos) || wiredItems.contains(pos)) continue;
                Direction face = cabinet.wirelessFace(pos);
                var faces = face == null ? List.<Direction>of() : List.of(face);
                if (items.visit(faces, side -> level.getCapability(Capabilities.Item.BLOCK, pos, side), false,
                        side -> {
                            if (level.getBlockEntity(pos) instanceof CrateBlockEntity crate
                                    && !crateRoots.add(crate.groupRoot())) return;
                            String type = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).getPath();
                            emit(sink, counters, type + "_wireless", pos, side, false);
                        })) wiredItems.add(pos);
            }
        }
    }

    private static void emit(EntrySink sink, Map<String, Integer> counters, String type,
                             BlockPos pos, Direction side, boolean fluid) {
        String prefix = fluid ? type + "_fluid" : type;
        sink.accept(new DeviceEntry(prefix + "_" + counters.merge(prefix, 1, Integer::sum),
                pos.immutable(), side, fluid));
    }

    public static Map<String, Device> scan(ServerLevel level, Cluster cluster) {
        BlockPos anchor = cluster.cabinets().isEmpty()
                ? (cluster.blocks().isEmpty() ? null : cluster.blocks().iterator().next())
                : cluster.cabinets().iterator().next();
        return scan(level, anchor, cluster);
    }

    public static Map<String, Device> scan(ServerLevel level, @Nullable BlockPos anchorPos, Cluster cluster) {
        Map<String, Device> devices = new LinkedHashMap<>();
        scanEntries(level, cluster, entry -> {
            if (anchorPos != null) {
                devices.put(entry.key(), entry.fluid()
                        ? new FluidDevice(level, anchorPos, entry.key(), entry.pos(), entry.address(level))
                        : new ContainerDevice(level, anchorPos, entry.key(), entry.pos(), entry.address(level)));
            } else if (entry.fluid()) {
                var h = fluidHandler(level, entry);
                if (h != null) {
                    devices.put(entry.key(), new FluidDevice(h));
                }
            } else {
                var h = itemHandler(level, entry);
                if (h != null) {
                    devices.put(entry.key(), new ContainerDevice(h));
                }
            }
        });
        return devices;
    }

    private DeviceRegistry() {
    }
}
