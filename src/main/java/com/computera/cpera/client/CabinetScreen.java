package com.computera.cpera.client;

import com.computera.cpera.blockentity.CabinetBlockEntity;
import com.computera.cpera.menu.CabinetMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class CabinetScreen extends AbstractContainerScreen<CabinetMenu> {
    private static final Identifier PANEL = MachineGui.texture("cabinet");

    public CabinetScreen(CabinetMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int x = leftPos;
        int y = topPos;
        MachineGui.panel(graphics, PANEL, x, y, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            var sprite = MachineGui.Sprite.SLOT;
            if (!slot.hasItem() && slot.index < CabinetMenu.TOTAL_SLOTS) {
                sprite = slot.index < CabinetMenu.CARD_SLOTS ? MachineGui.Sprite.BOARD : MachineGui.Sprite.DISK;
            }
            sprite.draw(graphics, x + slot.x - 1, y + slot.y - 1, 18, 18);
        }

        int energy = menu.syncedEnergy();
        int bars = Math.clamp((int) Math.ceil(energy * 11.0 / CabinetBlockEntity.ENERGY_CAPACITY), 0, 11);
        for (int i = 0; i < bars; i++) {
            int row = y + 64 - i * 4;
            graphics.fill(x + 157, row, x + 164, row + 2, MachineGui.CYAN);
        }
        graphics.text(font, energy + " FE", x + 56, y + 45, MachineGui.CYAN, false);
        graphics.text(font, Component.translatable("cpera.gui.cabinet.threads", menu.syncedThreads()),
                x + 56, y + 56, MachineGui.TEXT, false);
    }
}
