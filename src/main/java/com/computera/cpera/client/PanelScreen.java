package com.computera.cpera.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Fixed-pixel consoles scale down together with their controls on narrow GUI viewports. */
abstract class PanelScreen extends Screen {
    private final Identifier texture;
    private final int panelWidth;
    private final int panelHeight;
    private float scale = 1;
    protected int left;
    protected int top;

    protected PanelScreen(Component title, String texture, int panelWidth, int panelHeight) {
        super(title);
        this.texture = MachineGui.texture(texture);
        this.panelWidth = panelWidth;
        this.panelHeight = panelHeight;
    }

    @Override
    protected void init() {
        scale = Math.min(1, Math.min((float) width / panelWidth, (float) height / panelHeight));
        left = Math.round((width / scale - panelWidth) / 2);
        top = Math.round((height / scale - panelHeight) / 2);
    }

    @Override
    public final void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tick) {
        graphics.pose().pushMatrix();
        graphics.pose().scale(scale, scale);
        MachineGui.panel(graphics, texture, left, top, panelWidth, panelHeight);
        drawPanel(graphics, (int) Math.floor(mouseX / scale), (int) Math.floor(mouseY / scale), tick);
        graphics.pose().popMatrix();
    }

    protected void drawPanel(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tick) {
        super.extractRenderState(graphics, mouseX, mouseY, tick);
    }

    protected void drawButton(GuiGraphicsExtractor graphics, int x, int y, int w, int h,
                              Component label, int mouseX, int mouseY) {
        MachineGui.button(graphics, font, x, y, w, h, label, mouseX, mouseY, MachineGui.Sprite.BUTTON);
    }

    private MouseButtonEvent local(MouseButtonEvent event) {
        return new MouseButtonEvent(event.x() / scale, event.y() / scale, event.buttonInfo());
    }

    @Override
    public final boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return clickPanel(local(event), doubleClick);
    }

    protected boolean clickPanel(MouseButtonEvent event, boolean doubleClick) {
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return super.mouseReleased(local(event));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return super.mouseDragged(local(event), dx / scale, dy / scale);
    }

    @Override
    public final boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        return scrollPanel(x / scale, y / scale, scrollX, scrollY);
    }

    protected boolean scrollPanel(double x, double y, double scrollX, double scrollY) {
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
