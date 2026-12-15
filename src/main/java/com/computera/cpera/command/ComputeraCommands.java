package com.computera.cpera.command;

import com.computera.cpera.blockentity.CabinetBlockEntity;
import com.computera.cpera.blockentity.TerminalBlockEntity;
import com.computera.cpera.cluster.Cluster;
import com.computera.cpera.cluster.ClusterManager;
import com.computera.cpera.device.DeviceRegistry;
import com.computera.cpera.registry.ModBlocks;
import com.computera.cpera.registry.ModItems;
import com.computera.cpera.script.Device;
import com.computera.cpera.script.ScriptCompileException;
import com.computera.cpera.script.ScriptCompiler;
import com.computera.cpera.script.ScriptHost;
import com.computera.cpera.script.ScriptProgram;
import com.computera.cpera.script.ScriptVM;
import com.computera.cpera.script.Value;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ComputeraCommands {
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("cpera")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .then(Commands.literal("selftest")
                        .executes(ComputeraCommands::selfTest))
                .then(Commands.literal("selftestpower")
                        .executes(ComputeraCommands::selfTestPower))
                .then(Commands.literal("setdisplay")
                        .then(Commands.argument("pos", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                                .then(Commands.argument("mode", com.mojang.brigadier.arguments.StringArgumentType.word())
                                        .executes(ComputeraCommands::setDisplay))))
                .then(Commands.literal("openterminal")
                        .then(Commands.argument("pos", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                                .executes(context -> {
                                    ServerPlayer player = context.getSource().getPlayer();
                                    BlockPos pos = net.minecraft.commands.arguments.coordinates.BlockPosArgument
                                            .getBlockPos(context, "pos");
                                    if (player != null && context.getSource().getLevel()
                                            .getBlockEntity(pos) instanceof TerminalBlockEntity terminal) {
                                        terminal.beginSession(player);
                                        context.getSource().sendSuccess(() -> Component.literal(
                                                "opened terminal at " + pos), false);
                                        return 1;
                                    }
                                    context.getSource().sendFailure(Component.literal(
                                            (player == null ? "no player" : "no terminal") + " at " + pos));
                                    return 0;
                                })))
                .then(Commands.literal("opencrate")
                        .then(Commands.argument("pos", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                                .executes(context -> {
                                    ServerPlayer player = context.getSource().getPlayer();
                                    BlockPos pos = net.minecraft.commands.arguments.coordinates.BlockPosArgument
                                            .getBlockPos(context, "pos");
                                    if (player != null && context.getSource().getLevel()
                                            .getBlockEntity(pos) instanceof com.computera.cpera.blockentity.CrateBlockEntity crate) {
                                        player.openMenu(crate, buffer -> buffer.writeBlockPos(pos));
                                        context.getSource().sendSuccess(() -> Component.literal(
                                                "opened crate at " + pos), false);
                                        return 1;
                                    }
                                    context.getSource().sendFailure(Component.literal(
                                            (player == null ? "no player" : "no crate") + " at " + pos));
                                    return 0;
                                })))
                .then(Commands.literal("probe")
                        .then(Commands.argument("pos", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                                .executes(ComputeraCommands::probeBlock)))
                .then(Commands.literal("displays")
                        .then(Commands.argument("pos", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                                .executes(ComputeraCommands::openDisplays)))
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
        source.sendSuccess(() -> Component.literal("cpera: refreshed " + result
                + " cable/pipe blocks within " + radius + " blocks"), true);
        return fixed;
    }

    private static int setDisplay(CommandContext<CommandSourceStack> context) {
        BlockPos pos = net.minecraft.commands.arguments.coordinates.BlockPosArgument.getBlockPos(context, "pos");
        String posText = pos.getX() + "," + pos.getY() + "," + pos.getZ();
        String modeText = com.mojang.brigadier.arguments.StringArgumentType.getString(context, "mode");
        ServerLevel level = context.getSource().getLevel();
        if (level.getBlockEntity(pos) instanceof com.computera.cpera.blockentity.DisplayPanelBlockEntity panel) {
            panel.setMode(com.computera.cpera.blockentity.DisplayMode.byName(modeText));
            context.getSource().sendSuccess(() -> Component.literal("display mode = " + panel.mode()), true);
            return 1;
        }
        context.getSource().sendFailure(Component.literal("no display panel at " + posText));
        return 0;
    }

    private static int probeBlock(CommandContext<CommandSourceStack> context) {
        BlockPos pos = net.minecraft.commands.arguments.coordinates.BlockPosArgument.getBlockPos(context, "pos");
        ServerLevel level = context.getSource().getLevel();
        var handler = level.getCapability(
                net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, pos, null);
        if (handler == null) {
            for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.values()) {
                var sided = level.getCapability(
                        net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, pos, direction);
                if (sided != null) {
                    handler = sided;
                    context.getSource().sendSuccess(() -> Component.literal(
                            "item handler on side " + direction + ", size " + sided.size()), false);
                    break;
                }
            }
        } else {
            var h = handler;
            context.getSource().sendSuccess(() -> Component.literal("item handler (unsided), size " + h.size()), false);
        }
        if (handler == null) {
            context.getSource().sendFailure(Component.literal("no item handler at " + pos));
            return 0;
        }
        for (int slot = 0; slot < Math.min(handler.size(), 12); slot++) {
            var resource = handler.getResource(slot);
            long amount = handler.getAmountAsLong(slot);
            int finalSlot = slot;
            context.getSource().sendSuccess(() -> Component.literal(
                    "slot " + finalSlot + ": " + (resource.isEmpty() ? "-" : resource.toStack(1).getItem().toString())
                            + " x" + amount), false);
        }
        return 1;
    }

    private static int openDisplays(CommandContext<CommandSourceStack> context) {
        BlockPos pos = net.minecraft.commands.arguments.coordinates.BlockPosArgument.getBlockPos(context, "pos");
        ServerLevel level = context.getSource().getLevel();
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) {
            context.getSource().sendFailure(Component.literal("run as a player"));
            return 0;
        }
        if (level.getBlockEntity(pos) instanceof TerminalBlockEntity terminal) {
            terminal.sendDisplayList(player);
            return 1;
        }
        context.getSource().sendFailure(Component.literal("no terminal at " + pos));
        return 0;
    }

    private static int selfTest(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        BlockPos origin = findOrigin(level, BlockPos.containing(source.getPosition()));

        BlockPos cabinetPos = origin;
        BlockPos cablePos = origin.east();
        BlockPos terminalPos = origin.east(2);
        BlockPos sourcePort = origin.south();
        BlockPos sourceChest = sourcePort.south();
        BlockPos destPort = origin.north();
        BlockPos destChest = destPort.north();
        BlockPos pipePos = origin.west();
        BlockPos adapterPos = origin.above();
        BlockPos secondAdapter = adapterPos.above();
        BlockPos cratePos = origin.below();
        BlockPos remotePos = origin.east(12);

        Map<BlockPos, BlockState> previous = new LinkedHashMap<>();
        for (BlockPos pos : List.of(cabinetPos, cablePos, terminalPos,
                sourcePort, sourceChest, destPort, destChest, pipePos, adapterPos, secondAdapter, cratePos, remotePos, remotePos.east())) {
            if (!level.isEmptyBlock(pos) || (pos.equals(remotePos) && !level.isEmptyBlock(pos.above()))) {
                source.sendFailure(Component.translatable("cpera.audit.space"));
                return 0;
            }
            previous.put(pos, level.getBlockState(pos));
        }

        List<String> results = new ArrayList<>();
        boolean ok = true;
        try {
            level.setBlock(cabinetPos, ModBlocks.CABINET.get().defaultBlockState(), 3);
            level.setBlock(cablePos, ModBlocks.CABLE.get().defaultBlockState(), 3);
            level.setBlock(terminalPos, ModBlocks.TERMINAL_TELETYPE.get().defaultBlockState(), 3);
            level.setBlock(sourcePort, ModBlocks.LOGISTICS_PORT.get().defaultBlockState(), 3);
            level.setBlock(sourceChest, Blocks.CHEST.defaultBlockState(), 3);
            ClusterManager.invalidate(level, cabinetPos);

            ok &= check(results, "cabinet block entity",
                    level.getBlockEntity(cabinetPos) instanceof CabinetBlockEntity);
            CabinetBlockEntity cabinet = (CabinetBlockEntity) level.getBlockEntity(cabinetPos);
            if (cabinet != null) {
                cabinet.setCard(0, new ItemStack(ModItems.COMPUTE_CARD_1.get()));
            }
            ok &= check(results, "compute card gives 2 threads",
                    cabinet != null && cabinet.installedThreads() == 2);

            Cluster cluster = ClusterManager.clusterFor(level, cabinetPos);
            ok &= check(results, "cluster found",
                    cluster != null && cluster.cabinetCount() == 1 && cluster.terminalCount() >= 1);
            ok &= check(results, "terminal admitted",
                    cluster != null && cluster.canAdmitTerminal());

            ResourceHandler<ItemResource> chest =
                    level.getCapability(Capabilities.Item.BLOCK, sourceChest, null);
            ok &= check(results, "chest capability", chest != null);
            if (chest != null) {
                try (Transaction transaction = Transaction.openRoot()) {
                    chest.insert(0, ItemResource.of(new ItemStack(Items.DIAMOND)), 5, transaction);
                    transaction.commit();
                }
            }

            Map<String, Device> devices = cluster == null ? Map.of() : DeviceRegistry.scan(level, cluster);
            ok &= check(results, "container device scanned", devices.containsKey("chest_1"));
            ok &= check(results, "logistics port discovered", cluster != null && !cluster.ports().isEmpty());
            ok &= check(results, "logistics index counts diamonds", cluster != null
                    && com.computera.cpera.logistics.LogisticsIndex.count(level, cluster, "minecraft:diamond") == 5);
            ok &= check(results, "logistics index counts #c:gems/diamond tag", cluster != null
                    && com.computera.cpera.logistics.LogisticsIndex.count(level, cluster, "#c:gems/diamond") == 5);

            TerminalBlockEntity terminal = level.getBlockEntity(terminalPos) instanceof TerminalBlockEntity t
                    ? t
                    : null;
            ok &= check(results, "terminal block entity", terminal != null);
            if (cabinet != null) {
                cabinet.putFile("test.py",
                        "box = devices.chest_1\n"
                                + "print(\"size\", box.size())\n"
                                + "cell = box.get(0)\n"
                                + "print(\"slot0\", cell[\"id\"], cell[\"count\"])\n");
            }

            List<String> output = new ArrayList<>();
            String programSource = terminal == null ? null : terminal.fileSource("test.py");
            ok &= check(results, "program stored on cabinet", programSource != null);
            if (programSource != null) {
                try {
                    ScriptProgram program = ScriptCompiler.compile(programSource, "test.py");
                    ScriptVM vm = new ScriptVM(program, new ScriptHost() {
                        @Override
                        public void print(String text) {
                            output.add(text);
                        }

                        @Override
                        public void error(String text) {
                            output.add("[error] " + text);
                        }

                        @Override
                        public Device device(String name) {
                            return devices.get(name);
                        }

                        @Override
                        public long currentTimeMillis() {
                            return System.currentTimeMillis();
                        }
                    });
                    int guard = 0;
                    while (vm.step(50_000) && guard++ < 200) {
                        // drain the program in bounded slices
                    }
                    ok &= check(results, "script finished", vm.isFinished());
                } catch (ScriptCompileException e) {
                    results.add("FAIL compile: " + e.getMessage());
                    ok = false;
                }
            }
            ok &= check(results, "container read works",
                    output.stream().anyMatch(line -> line.contains("minecraft:diamond") && line.contains("5")));

            if (chest != null) {
                Device box = new com.computera.cpera.device.ContainerDevice(chest);
                boolean rejected = false;
                try {
                    box.call("put", List.of(Value.of(1L), Value.of("minecraft:diamond"), Value.of(64L)));
                } catch (com.computera.cpera.script.ScriptRuntimeException expected) {
                    rejected = true;
                }
                ok &= check(results, "container has_tag matches diamond tag",
                        box.call("has_tag", List.of(Value.of(0L), Value.of("c:gems/diamond"))).asBool()
                                && box.call("has_tag", List.of(Value.of(0L), Value.of("#c:gems/diamond"))).asBool()
                                && !box.call("has_tag", List.of(Value.of(0L), Value.of("c:ingots/iron"))).asBool());
                Value tagList = box.call("tags", List.of(Value.of(0L)));
                ok &= check(results, "container tags lists c:gems/diamond",
                        tagList.isList() && tagList.asList().stream().anyMatch(v -> "c:gems/diamond".equals(v.asString())));
                ok &= check(results, "script cannot create items", rejected && chest.getAmountAsLong(0) == 5);
                box.call("move", List.of(Value.of(0L), Value.of(1L), Value.of(2L)));
                ok &= check(results, "script move conserves items",
                        chest.getAmountAsLong(0) == 3 && chest.getAmountAsLong(1) == 2);
                box.call("move", List.of(Value.of(1L), Value.of(0L), Value.of(2L)));
                try (Transaction transaction = Transaction.openRoot()) {
                    chest.insert(1, ItemResource.of(new ItemStack(Items.DIAMOND)), 63, transaction);
                    transaction.commit();
                }
                box.call("move", List.of(Value.of(0L), Value.of(1L), Value.of(5L)));
                ok &= check(results, "partial target accepts only available space",
                        chest.getAmountAsLong(0) == 4 && chest.getAmountAsLong(1) == 64);
                try (Transaction transaction = Transaction.openRoot()) {
                    chest.extract(1, ItemResource.of(new ItemStack(Items.DIAMOND)), 64, transaction);
                    chest.insert(0, ItemResource.of(new ItemStack(Items.DIAMOND)), 1, transaction);
                    transaction.commit();
                }
            }
            if (cabinet != null && cluster != null) {
                cabinet.addWireless(sourceChest);
                cabinet.addWireless(destChest);
                ok &= check(results, "script and GUI discover identical devices",
                        DeviceRegistry.scan(level, cluster).keySet().equals(DeviceRegistry.positions(level, cluster).keySet()));
            }
            if (terminal != null && cabinet != null) {
                terminal.addTape(8192);
                var first = new net.neoforged.neoforge.common.util.FakePlayer(level,
                        new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "AuditFirst"));
                var second = new net.neoforged.neoforge.common.util.FakePlayer(level,
                        new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "AuditSecond"));
                first.setPos(terminalPos.getX() + 0.5, terminalPos.getY(), terminalPos.getZ() + 0.5);
                second.setPos(first.position());
                terminal.beginSession(first);
                terminal.beginSession(second);
                level.setBlock(remotePos, Blocks.CHEST.defaultBlockState(), 3);
                cabinet.addWireless(remotePos);
                var provider = (net.minecraft.world.MenuProvider) level.getBlockEntity(remotePos);
                var remote = provider.createMenu(81, first.getInventory(), first);
                first.containerMenu = remote;
                com.computera.cpera.menu.RemoteMenus.register(first, terminal, level.getBlockEntity(remotePos));
                ok &= check(results, "native chest distance check rejects remote player", !remote.stillValid(first));
                ok &= check(results, "terminal authorizes remote native chest", com.computera.cpera.menu.RemoteMenus.stillValid(remote, first));
                remote.slots.get(0).set(new ItemStack(Items.EMERALD, 3));
                remote.clicked(0, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, first);
                ok &= check(results, "remote native menu click moves real items", remote.getCarried().getCount() == 3
                        && ((net.minecraft.world.Container) provider).getItem(0).isEmpty());
                first.setPos(first.getX() + 20, first.getY(), first.getZ());
                ok &= check(results, "remote menu rejects leaving terminal", !com.computera.cpera.menu.RemoteMenus.stillValid(remote, first));
                first.setPos(terminalPos.getX() + 0.5, terminalPos.getY(), terminalPos.getZ() + 0.5);
                remote.removed(first);
                remote = provider.createMenu(83, first.getInventory(), first);
                first.containerMenu = remote;
                com.computera.cpera.menu.RemoteMenus.register(first, terminal, level.getBlockEntity(remotePos));
                ok &= check(results, "fresh remote session before disconnect",
                        com.computera.cpera.menu.RemoteMenus.stillValid(remote, first));
                cabinet.removeWireless(remotePos);
                ok &= check(results, "remote menu rejects disconnected device", !com.computera.cpera.menu.RemoteMenus.stillValid(remote, first));
                remote.removed(first);
                cabinet.addWireless(remotePos);
                var pairState = Blocks.CHEST.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.ChestBlock.FACING, net.minecraft.core.Direction.NORTH);
                var half = net.minecraft.world.level.block.ChestBlock.TYPE;
                var left = net.minecraft.world.level.block.state.properties.ChestType.LEFT;
                var right = net.minecraft.world.level.block.state.properties.ChestType.RIGHT;
                level.setBlock(remotePos, pairState.setValue(half, left), 2);
                level.setBlock(remotePos.east(), pairState.setValue(half, right), 2);
                var pairProvider = level.getBlockState(remotePos).getMenuProvider(level, remotePos);
                remote = pairProvider.createMenu(85, first.getInventory(), first);
                first.containerMenu = remote;
                ok &= check(results, "remote double chest opens both halves",
                        remote.slots.size() == 90 && com.computera.cpera.menu.RemoteMenus.tryRegister(
                                first, terminal, level.getBlockEntity(remotePos))
                                && com.computera.cpera.menu.RemoteMenus.stillValid(remote, first));
                level.setBlock(remotePos.east(), Blocks.AIR.defaultBlockState(), 3);
                ok &= check(results, "remote double chest detects a removed half",
                        !com.computera.cpera.menu.RemoteMenus.stillValid(remote, first));
                remote.removed(first);
                remote = provider.createMenu(84, first.getInventory(), first);
                first.containerMenu = remote;
                com.computera.cpera.menu.RemoteMenus.register(first, terminal, level.getBlockEntity(remotePos));
                ok &= check(results, "fresh remote session before block removal",
                        com.computera.cpera.menu.RemoteMenus.stillValid(remote, first));
                level.setBlock(remotePos, Blocks.AIR.defaultBlockState(), 3);
                ok &= check(results, "remote menu rejects removed device", !com.computera.cpera.menu.RemoteMenus.stillValid(remote, first));
                remote.removed(first);
                first.containerMenu = first.inventoryMenu;
                first.getInventory().clearContent();
                var uiPlayer = new net.neoforged.neoforge.common.util.FakePlayer(level,
                        new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "AuditMenu")) {
                    @Override
                    public java.util.OptionalInt openMenu(net.minecraft.world.MenuProvider menuProvider) {
                        var menu = menuProvider.createMenu(82, getInventory(), this);
                        if (menu == null) {
                            return java.util.OptionalInt.empty();
                        }
                        containerMenu = menu;
                        return java.util.OptionalInt.of(82);
                    }

                    @Override
                    public java.util.OptionalInt openMenu(net.minecraft.world.MenuProvider menuProvider,
                            java.util.function.Consumer<net.minecraft.network.RegistryFriendlyByteBuf> writer) {
                        return openMenu(menuProvider);
                    }
                };
                uiPlayer.setPos(first.position());
                terminal.beginSession(uiPlayer);
                for (String blockId : List.of("minecraft:chest", "minecraft:furnace", "mhera:generator")) {
                    var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(
                            net.minecraft.resources.Identifier.parse(blockId));
                    if (block == null || block == Blocks.AIR) {
                        continue;
                    }
                    level.setBlock(remotePos, block.defaultBlockState(), 3);
                    cabinet.addWireless(remotePos);
                    String key = DeviceRegistry.positions(level, cluster).entrySet().stream()
                            .filter(entry -> entry.getValue().equals(remotePos)).map(Map.Entry::getKey).findFirst().orElse("");
                    terminal.handleAction(uiPlayer, "logi_open", key, "");
                    var opened = uiPlayer.containerMenu;
                    boolean expectOpen = !blockId.startsWith("mhera:");
                    if (expectOpen) {
                        ok &= check(results, "logi_open native menu " + blockId,
                                opened != uiPlayer.inventoryMenu && com.computera.cpera.menu.RemoteMenus.stillValid(opened, uiPlayer));
                    } else {
                        ok &= check(results, "logi_open rejects third-party menu " + blockId,
                                opened == uiPlayer.inventoryMenu);
                    }
                    if (opened != uiPlayer.inventoryMenu) {
                        opened.removed(uiPlayer);
                        uiPlayer.containerMenu = uiPlayer.inventoryMenu;
                    }
                }
                String cabinetAddress = DeviceRegistry.cabinets(level, cluster).entrySet().stream()
                        .filter(e -> e.getValue().equals(cabinetPos)).map(Map.Entry::getKey).findFirst().orElseThrow();
                terminal.handleAction(uiPlayer, "logi_open", cabinetAddress, "");
                ok &= check(results, "cabinet menu is accessible without item automation slots",
                        uiPlayer.containerMenu instanceof com.computera.cpera.menu.CabinetMenu
                                && uiPlayer.containerMenu.stillValid(uiPlayer)
                                && !DeviceRegistry.addressed(level, cluster).containsKey(cabinetAddress));
                if (uiPlayer.containerMenu != uiPlayer.inventoryMenu) uiPlayer.containerMenu.removed(uiPlayer);
                uiPlayer.containerMenu = uiPlayer.inventoryMenu;
                terminal.handleAction(uiPlayer, "close", "", "");
                ok &= check(results, "two independent terminal sessions", terminal.canAccess(first) && terminal.canAccess(second));
                first.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 5));
                terminal.handleAction(first, "logi_pickup", "player", "0:half");
                ok &= check(results, "odd stack pickup rounds up",
                        first.inventoryMenu.getCarried().getCount() == 3 && first.getInventory().getItem(0).getCount() == 2);
                terminal.handleAction(first, "logi_drop", "player", "1:one");
                ok &= check(results, "right click places exactly one",
                        first.inventoryMenu.getCarried().getCount() == 2 && first.getInventory().getItem(1).getCount() == 1);
                terminal.handleAction(first, "close", "", "");
                ok &= check(results, "closing one viewer preserves other session",
                        !terminal.canAccess(first) && terminal.canAccess(second));
                ok &= check(results, "closing returns carried stack", first.inventoryMenu.getCarried().isEmpty()
                        && first.getInventory().countItem(Items.DIAMOND) == 5);
                second.setPos(second.getX() + 20, second.getY(), second.getZ());
                terminal.handleAction(second, "save", "unauthorized.py", "print(1)");
                ok &= check(results, "out of range action rejected", !terminal.canAccess(second)
                        && !cabinet.files().containsKey("unauthorized.py"));
            }
            if (cabinet != null && cluster != null) {
                level.setBlock(remotePos, Blocks.CHEST.defaultBlockState(), 3);
                level.setBlock(destChest, Blocks.CHEST.defaultBlockState(), 3);
                cabinet.addWireless(remotePos);
                cabinet.addWireless(destChest);
                var before = DeviceRegistry.addressed(level, cluster);
                String original = before.entrySet().stream().filter(e -> e.getValue().pos().equals(remotePos))
                        .map(Map.Entry::getKey).findFirst().orElseThrow();
                String shortName = before.get(original).key();
                cabinet.setAlias(shortName, "AuditSink");
                cabinet.setGroup(shortName, "AuditGroup");
                ok &= check(results, "aliases and groups resolve once by stable address",
                        "AuditSink".equals(cabinet.alias(original)) && "AuditGroup".equals(cabinet.group(original)));
                ok &= check(results, "automation binds the physical address",
                        cabinet.bindRule("move|chest_1|AuditSink|minecraft:diamond|1|20|true")
                                && cabinet.rules().getFirst().contains("|" + original + "|"));
                cabinet.removeWireless(remotePos);
                var after = DeviceRegistry.addressed(level, cluster);
                ok &= check(results, "device renumbering leaves the removed rule offline",
                        !after.containsKey(original)
                                && !cabinet.alias(shortName).equals("AuditSink") && cabinet.group(shortName).isEmpty()
                                && after.values().stream().anyMatch(e -> e.key().equals(shortName) && e.pos().equals(destChest))
                                && cabinet.displayRules(level, cluster).getFirst().startsWith("offline|"));
                cabinet.removeRule(0);
                cabinet.rules().add("move|chest_1|chest_wireless_1|minecraft:diamond|1|20|true");
                ok &= check(results, "legacy inexact rule is suspended",
                        cabinet.displayRules(level, cluster).getFirst().startsWith("unbound|"));
                cabinet.removeRule(0);
                cabinet.removeWireless(destChest);
            }
            var clientCrate = new com.computera.cpera.menu.CrateContainer(null, true);
            clientCrate.data().set(0, 2);
            clientCrate.data().set(1, 3);
            ok &= check(results, "crate client receives page count", clientCrate.pages() == 3 && clientCrate.page() == 2);

            level.setBlock(pipePos, ModBlocks.LOGISTICS_PIPE.get().defaultBlockState(), 3);
            level.setBlock(destPort, ModBlocks.LOGISTICS_PORT.get().defaultBlockState(), 3);
            level.setBlock(destChest, Blocks.CHEST.defaultBlockState(), 3);
            if (level.getBlockEntity(destPort) instanceof com.computera.cpera.blockentity.LogisticsPortBlockEntity port) {
                port.setFilter("#c:gems/diamond");
            }
            ClusterManager.invalidate(level, cabinetPos);
            Cluster pipeCluster = ClusterManager.clusterFor(level, cabinetPos);
            ok &= check(results, "logistics pipe discovered",
                    pipeCluster != null && !pipeCluster.pipes().isEmpty());
            int pipeMoved = pipeCluster == null ? 0 : com.computera.cpera.logistics.LogisticsMover.move(level, pipeCluster);
            ResourceHandler<ItemResource> destHandler =
                    level.getCapability(Capabilities.Item.BLOCK, destChest, null);
            long destCount = destHandler == null ? -1 : destHandler.getAmountAsLong(0);
            ok &= check(results, "pipe moved 4 diamonds via #tag filter", pipeMoved == 4 && destCount == 4);

            level.setBlock(adapterPos, ModBlocks.EU_ADAPTER.get().defaultBlockState(), 3);
            level.setBlock(secondAdapter, ModBlocks.EU_ADAPTER.get().defaultBlockState(), 3);
            var port = level.getCapability(Capabilities.Energy.BLOCK, adapterPos, net.minecraft.core.Direction.EAST);
            var view = level.getCapability(Capabilities.Energy.BLOCK, adapterPos, null);
            if (level.getBlockEntity(adapterPos) instanceof com.computera.cpera.blockentity.EuAdapterBlockEntity adapter
                    && level.getBlockEntity(secondAdapter) instanceof com.computera.cpera.blockentity.EuAdapterBlockEntity neighbor
                    && port != null && view != null && cabinet != null) {
                ok &= check(results, "native FE capacities",
                        port.getCapacityAsLong() == 100_000 && cabinet.energy().getCapacityAsLong() == 1_000_000);
                try (Transaction root = Transaction.openRoot()) {
                    ok &= check(results, "unsided FE is read-only", view.insert(5, root) == 0);
                    try (Transaction child = Transaction.open(root)) {
                        ok &= check(results, "adapter input limit per call", port.insert(15_000, child) == 10_000);
                        child.commit();
                    }
                    try (Transaction child = Transaction.open(root)) {
                        port.extract(5_000, child);
                    }
                    ok &= check(results, "adapter child rollback", port.getAmountAsLong() == 10_000);
                }
                ok &= check(results, "adapter root rollback", port.getAmountAsLong() == 0);
                try (Transaction transaction = Transaction.openRoot()) {
                    port.insert(10_000, transaction);
                    port.insert(2_000, transaction);
                    transaction.commit();
                }
                try (Transaction transaction = Transaction.openRoot()) {
                    ok &= check(results, "adapter output limit per call", port.extract(12_000, transaction) == 10_000);
                }
                long startFe = cabinet.energy().getAmountAsLong();
                adapter.serverTick();
                adapter.serverTick();
                ok &= check(results, "cluster transfer shares one tick budget",
                        cabinet.energy().getAmountAsLong() - startFe == 1_000
                                && adapter.sentThisTick() == 1_000 && port.getAmountAsLong() == 11_000
                                && neighbor.energy().getAmountAsLong() == 0);
                level.setBlock(adapterPos, Blocks.AIR.defaultBlockState(), 3);
                try (Transaction transaction = Transaction.openRoot()) {
                    ok &= check(results, "removed adapter rejects stale capabilities",
                            port.insert(100, transaction) == 0 && port.extract(100, transaction) == 0);
                }
            } else {
                ok &= check(results, "cluster adapter and cabinet FE ports", false);
            }
            level.setBlock(cratePos, ModBlocks.CRATE.get().defaultBlockState(), 3);
            if (level.getBlockEntity(cratePos) instanceof com.computera.cpera.blockentity.CrateBlockEntity crate) {
                crate.setItem(0, new ItemStack(Items.DIAMOND, 5));
                var crateWindow = new com.computera.cpera.menu.CrateContainer(crate, false);
                crateWindow.getItem(0).shrink(2);
                crateWindow.setChanged();
                ok &= check(results, "crate menu mutates real inventory", crate.getItem(0).getCount() == 3);
                ok &= check(results, "crate rejects unused last-page slots", !crateWindow.canPlace(27));
            } else {
                ok &= check(results, "crate block entity", false);
            }
            results.add(ok ? "RESULT: PASS" : "RESULT: FAIL");
        } finally {
            for (Map.Entry<BlockPos, BlockState> entry : previous.entrySet()) {
                if (level.getBlockEntity(entry.getKey()) instanceof net.minecraft.world.Container container) {
                    container.clearContent();
                }
                level.setBlock(entry.getKey(), entry.getValue(), 3);
            }
            ClusterManager.invalidate(level, cabinetPos);
        }

        for (String line : results) {
            source.sendSuccess(() -> Component.literal("[Computera] " + line), false);
        }
        return ok ? 1 : 0;
    }

    private static int selfTestPower(CommandContext<CommandSourceStack> context) {
        var source = context.getSource();
        var level = source.getLevel();
        var generator = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(
                net.minecraft.resources.Identifier.parse("mhera:generator"));
        var cable = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(
                net.minecraft.resources.Identifier.parse("mhera:copper_cable"));
        if (generator == null || generator == Blocks.AIR || cable == null || cable == Blocks.AIR) {
            source.sendFailure(Component.translatable("cpera.audit.missing"));
            return 0;
        }
        BlockPos origin = new BlockPos(2, Math.min(250, level.getMaxY() - 10), 50);
        level.getChunkAt(origin);
        // Three isolated fixtures in one chunk. Each generator gets one piece of coal.
        BlockPos direct = origin.south(3);
        BlockPos wired = origin.south(6);
        var positions = List.of(origin, origin.east(), origin.east(2), origin.east(3), origin.east(4), origin.east(5),
                direct, direct.east(), wired, wired.east(), wired.east(2));
        if (positions.stream().anyMatch(pos -> !level.isEmptyBlock(pos))) {
            source.sendFailure(Component.translatable("cpera.audit.space"));
            return 0;
        }
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;
        boolean addedTicket = level.setChunkForced(chunkX, chunkZ, true);
        level.setBlock(origin.east(), cable.defaultBlockState(), 3);
        level.setBlock(origin.east(2), ModBlocks.EU_ADAPTER.get().defaultBlockState(), 3);
        level.setBlock(origin.east(3), ModBlocks.CABLE.get().defaultBlockState(), 3);
        level.setBlock(origin.east(4), ModBlocks.CABLE.get().defaultBlockState(), 3);
        level.setBlock(origin.east(5), ModBlocks.CABINET.get().defaultBlockState(), 3);
        level.setBlock(direct.east(), ModBlocks.CABINET.get().defaultBlockState(), 3);
        level.setBlock(wired.east(), cable.defaultBlockState(), 3);
        level.setBlock(wired.east(2), ModBlocks.CABINET.get().defaultBlockState(), 3);
        for (BlockPos pos : List.of(origin, direct, wired)) {
            level.setBlock(pos, generator.defaultBlockState(), 3);
            for (var side : net.minecraft.core.Direction.values()) {
                var fuel = level.getCapability(Capabilities.Item.BLOCK, pos, side);
                if (fuel == null) continue;
                try (var transaction = Transaction.openRoot()) {
                    if (fuel.insert(ItemResource.of(new ItemStack(Items.COAL)), 1, transaction) == 1) {
                        transaction.commit();
                        break;
                    }
                }
            }
        }
        long start = level.getGameTime();
        var listener = new java.util.function.Consumer<net.neoforged.neoforge.event.tick.ServerTickEvent.Post>() {
            private long beforeDisconnect = -1;

            @Override
            public void accept(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
                if (event.getServer() != level.getServer()) {
                    return;
                }
                long elapsed = level.getGameTime() - start;
                if (elapsed < 200) {
                    return;
                }
                if (beforeDisconnect < 0) {
                    beforeDisconnect = level.getBlockEntity(origin.east(5)) instanceof CabinetBlockEntity cabinet
                            ? cabinet.energy().getAmountAsLong() : 0;
                    level.setBlock(origin.east(4), Blocks.AIR.defaultBlockState(), 3);
                    ClusterManager.invalidate(level, origin.east(4));
                    return;
                }
                if (elapsed < 220) {
                    return;
                }
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(this);
                long energy = level.getBlockEntity(origin.east(5)) instanceof CabinetBlockEntity cabinet
                        ? cabinet.energy().getAmountAsLong() : 0;
                long directFe = level.getBlockEntity(direct.east()) instanceof CabinetBlockEntity cabinet
                        ? cabinet.energy().getAmountAsLong() : 0;
                long wiredFe = level.getBlockEntity(wired.east(2)) instanceof CabinetBlockEntity cabinet
                        ? cabinet.energy().getAmountAsLong() : 0;
                boolean passed = beforeDisconnect > 0 && energy == beforeDisconnect && directFe > 0 && wiredFe > 0;
                source.sendSuccess(() -> Component.translatable("cpera.audit.result",
                        passed ? "PASS" : "FAIL", directFe, wiredFe, energy, energy == beforeDisconnect), false);
                for (BlockPos pos : positions) {
                    if (level.getBlockEntity(pos) instanceof net.minecraft.world.Container container) {
                        container.clearContent();
                    }
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                }
                ClusterManager.invalidate(level, origin);
                if (addedTicket) {
                    level.setChunkForced(chunkX, chunkZ, false);
                }
            }
        };
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(listener);
        source.sendSuccess(() -> Component.translatable("cpera.audit.started"), false);
        return 1;
    }

    private static boolean check(List<String> results, String name, boolean condition) {
        results.add((condition ? "PASS " : "FAIL ") + name);
        return condition;
    }

    private static BlockPos findOrigin(ServerLevel level, BlockPos around) {
        int x = around.getX() + 2;
        int z = around.getZ() + 2;
        int surface = level.getMinY();
        for (int dx = -1; dx <= 12; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                level.getChunkAt(new BlockPos(x + dx, 0, z + dz));
                surface = Math.max(surface, level.getHeight(
                        net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x + dx, z + dz));
            }
        }
        return new BlockPos(x, Math.min(level.getMaxY() - 4, surface + 3), z);
    }

    private ComputeraCommands() {
    }
}
