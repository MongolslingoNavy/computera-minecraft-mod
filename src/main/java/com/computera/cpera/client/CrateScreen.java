package com.computera.cpera.client;

import com.computera.cpera.menu.CrateMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class CrateScreen extends AbstractContainerScreen<CrateMenu> {
    private static final Identifier PANEL = MachineGui.texture("crate");

    public CrateScreen(CrateMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 222);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x() - leftPos;
        double my = event.y() - topPos;
        if (my >= 4 && my < 16) {
            if (mx >= 100 && mx < 112) {
                sendButton(0);
                return true;
            }
            if (mx >= 148 && mx < 160) {
                sendButton(1);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void sendButton(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int x = leftPos;
        int y = topPos;
        MachineGui.panel(graphics, PANEL, x, y, imageWidth, imageHeight);
        for (var slot : menu.slots) {
            if (slot.isActive()) {
                MachineGui.slot(graphics, x + slot.x - 1, y + slot.y - 1, false);
            }
        }
        String page = (menu.page() + 1) + "/" + menu.pages();
        graphics.text(font, page, x + 130 - font.width(page) / 2, y + 6, MachineGui.CYAN, false);
        MachineGui.button(graphics, font, x + 100, y + 4, 12, 12,
                Component.literal("<"), mouseX, mouseY, MachineGui.Sprite.BUTTON);
        MachineGui.button(graphics, font, x + 148, y + 4, 12, 12,
                Component.literal(">"), mouseX, mouseY, MachineGui.Sprite.BUTTON);
    }
}
