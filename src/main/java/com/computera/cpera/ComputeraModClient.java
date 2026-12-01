package com.computera.cpera;

import com.computera.cpera.net.TerminalFilePayload;
import com.computera.cpera.net.TerminalLinesPayload;
import com.computera.cpera.net.TerminalStatePayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@Mod(value = Computera.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = Computera.MODID, value = Dist.CLIENT)
public class ComputeraModClient {
    public ComputeraModClient(ModContainer container) {
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        com.computera.cpera.item.GuideBookItem.setClientOpener(com.computera.cpera.client.GuideBookScreen::open);
        Computera.LOGGER.info("Computera client setup");
    }

    @SubscribeEvent
    static void registerClientPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(TerminalStatePayload.TYPE, com.computera.cpera.client.TerminalClientHandler::handleState);
        event.register(TerminalLinesPayload.TYPE, com.computera.cpera.client.TerminalClientHandler::handleLines);
        event.register(TerminalFilePayload.TYPE, com.computera.cpera.client.TerminalClientHandler::handleFile);
        event.register(com.computera.cpera.net.LogisticsStatePayload.TYPE,
                com.computera.cpera.client.TerminalClientHandler::handleLogistics);
        event.register(com.computera.cpera.net.AutomationStatePayload.TYPE,
                com.computera.cpera.client.TerminalClientHandler::handleAutomation);
        event.register(com.computera.cpera.net.DisplayStatePayload.TYPE,
                com.computera.cpera.client.TerminalClientHandler::handleDisplay);
        event.register(com.computera.cpera.net.DisplayListPayload.TYPE,
                com.computera.cpera.client.TerminalClientHandler::handleDisplayList);
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(com.computera.cpera.registry.ModBlockEntities.DISPLAY_PANEL.get(),
                com.computera.cpera.client.DisplayPanelRenderer::new);
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(com.computera.cpera.registry.ModMenus.CABINET.get(), com.computera.cpera.client.CabinetScreen::new);
        event.register(com.computera.cpera.registry.ModMenus.CRATE.get(), com.computera.cpera.client.CrateScreen::new);
    }
}
