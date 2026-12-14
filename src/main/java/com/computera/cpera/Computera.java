package com.computera.cpera;

import com.mojang.logging.LogUtils;
import com.computera.cpera.blockentity.CabinetBlockEntity;
import com.computera.cpera.command.ComputeraCommands;
import com.computera.cpera.net.ComputeraNetwork;
import com.computera.cpera.registry.ModDataComponents;
import com.computera.cpera.registry.ModEntities;
import com.computera.cpera.registry.ModMenus;
import com.computera.cpera.cluster.ClusterManager;
import com.computera.cpera.registry.ModBlockEntities;
import com.computera.cpera.registry.ModBlocks;
import com.computera.cpera.registry.ModCreativeTabs;
import com.computera.cpera.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import org.slf4j.Logger;

@Mod(Computera.MODID)
public class Computera {
    public static final String MODID = "cpera";
    /** Uninsulated Machinera cable used for crafting and legacy stack migration. */
    public static final Identifier COPPER_CABLE = Identifier.parse("mhera:copper_cable");
    public static final Logger LOGGER = LogUtils.getLogger();

    public Computera(IEventBus modEventBus, ModContainer modContainer) {
        ModBlocks.BLOCKS.register(modEventBus);
        boolean hasMachinera = ModList.get().isLoaded("mhera");
        // Migrate stacks saved before the duplicate item was retired, without registering a second item.
        ModItems.ITEMS.addAlias(Identifier.fromNamespaceAndPath(MODID, "copper_wire"),
                hasMachinera ? COPPER_CABLE : Identifier.withDefaultNamespace("copper_ingot"));
        if (!hasMachinera) {
            modEventBus.addListener(Computera::addStandaloneCopper);
        }
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModEntities.ENTITIES.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);

        modEventBus.addListener(Computera::registerCapabilities);
        modEventBus.addListener(ComputeraNetwork::register);
        modEventBus.addListener(com.computera.cpera.datagen.ComputeraDataGen::gatherClient);
        modEventBus.addListener(com.computera.cpera.datagen.ComputeraDataGen::gatherServer);
        com.computera.cpera.compat.ComputeraTopCompat.install(modEventBus);
        NeoForge.EVENT_BUS.addListener(ClusterManager::onServerTick);
        NeoForge.EVENT_BUS.addListener(ComputeraCommands::register);
        NeoForge.EVENT_BUS.addListener(com.computera.cpera.compat.ConnectionRefresher::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(com.computera.cpera.compat.ConnectionRefresher::onServerTick);
        NeoForge.EVENT_BUS.addListener(com.computera.cpera.util.WrenchSupport::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(Computera::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(Computera::onServerStopping);
    }

    private static void addStandaloneCopper(AddPackFindersEvent event) {
        // A required hidden pack participates in reloads without leaving a saved pack ID
        // behind when Machinera is added to a standalone world.
        var embedded = new AddPackFindersEvent(event.getPackType(),
                source -> event.addRepositorySource(output -> source.loadPacks(pack -> output.accept(pack.hidden()))),
                event.isTrusted());
        embedded.addPackFinders(Identifier.fromNamespaceAndPath(MODID, "data_packs/standalone_copper"),
                PackType.SERVER_DATA, Component.translatable("pack.cpera.standalone_copper"),
                PackSource.BUILT_IN, true, Pack.Position.BOTTOM);
    }

    private static void onLevelUnload(net.neoforged.neoforge.event.level.LevelEvent.Unload event) {
        if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            ClusterManager.onLevelUnload(serverLevel);
            com.computera.cpera.compat.ConnectionRefresher.onLevelUnload(serverLevel);
            com.computera.cpera.menu.RemoteMenus.onLevelUnload(serverLevel);
        }
    }

    private static void onServerStopping(net.neoforged.neoforge.event.server.ServerStoppingEvent event) {
        ClusterManager.clearAll();
        com.computera.cpera.compat.ConnectionRefresher.clearAll();
        com.computera.cpera.menu.RemoteMenus.clearAll();
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlock(Capabilities.Energy.BLOCK,
                (level, pos, state, blockEntity, side) ->
                        blockEntity instanceof CabinetBlockEntity cabinet ? cabinet.energyPort(side) : null,
                ModBlocks.CABINET.get());
        event.registerBlock(Capabilities.Energy.BLOCK,
                (level, pos, state, blockEntity, side) ->
                        blockEntity instanceof com.computera.cpera.blockentity.EuAdapterBlockEntity adapter
                                ? adapter.energyPort(side) : null,
                ModBlocks.EU_ADAPTER.get());
        event.registerBlock(Capabilities.Item.BLOCK,
                (level, pos, state, blockEntity, side) ->
                        blockEntity instanceof com.computera.cpera.blockentity.CrateBlockEntity crate
                                ? crate.groupHandler() : null,
                ModBlocks.CRATE.get());
    }
}
