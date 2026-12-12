package com.computera.cpera.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

public class GuideBookScreen extends PanelScreen {
    private static final int WIDTH = 380;
    private static final int HEIGHT = 230;
    private static final int LINE = 10;
    private static final int MAX_LINES = 16;

    private static final int PAGE_COUNT = 11;

    private int page;
    private int scroll;
    private List<FormattedCharSequence> wrapped = List.of();

    public static void open() {
        Minecraft.getInstance().setScreen(new GuideBookScreen());
    }

    public GuideBookScreen() {
        super(Component.translatable("item.cpera.guide_book"), "guide", WIDTH, HEIGHT);
    }

    @Override
    protected void init() {
        super.init();
        rebuild();
    }

    private void rebuild() {
        wrapped = font.split(Component.translatable("guide.cpera.page." + (page + 1) + ".body"), WIDTH - 36);
        scroll = 0;
    }

    @Override
    protected boolean scrollPanel(double x, double y, double scrollX, double scrollY) {
        if (wrapped.size() <= MAX_LINES) {
            return false;
        }
        scroll = Math.clamp(scroll + (scrollY < 0 ? 1 : -1), 0, wrapped.size() - MAX_LINES);
        return true;
    }

    @Override
    protected boolean clickPanel(MouseButtonEvent event, boolean doubleClick) {
        if (super.clickPanel(event, doubleClick)) {
            return true;
        }
        int y = top + HEIGHT - 24;
        if (inside(event.x(), event.y(), left + WIDTH - 110, y, 46, 16)) {
            if (page > 0) {
                page--;
                rebuild();
            }
            return true;
        }
        if (inside(event.x(), event.y(), left + WIDTH - 58, y, 46, 16)) {
            if (page + 1 < PAGE_COUNT) {
                page++;
                rebuild();
            }
            return true;
        }
        return false;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    protected void drawPanel(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Component title = Component.translatable("guide.cpera.page." + (page + 1) + ".title");
        graphics.text(this.font, title, left + 12, top + 10, MachineGui.INK, false);
        int y = top + 26;
        for (int i = scroll; i < Math.min(wrapped.size(), scroll + MAX_LINES); i++) {
            graphics.text(this.font, wrapped.get(i), left + 14, y, MachineGui.INK, false);
            y += LINE;
        }

        if (wrapped.size() > MAX_LINES) {
            int marker = top + 26 + 150 * scroll / (wrapped.size() - MAX_LINES);
            graphics.fill(left + 362, marker, left + 368, marker + 10, MachineGui.ACCENT);
        }
        graphics.text(this.font, Component.literal((page + 1) + "/" + PAGE_COUNT),
                left + WIDTH - 150, top + HEIGHT - 20, MachineGui.LABEL, false);
        drawButton(graphics, left + WIDTH - 110, top + HEIGHT - 24, 46, 16,
                Component.translatable("cpera.gui.guide.prev"), mouseX, mouseY);
        drawButton(graphics, left + WIDTH - 58, top + HEIGHT - 24, 46, 16,
                Component.translatable("cpera.gui.guide.next"), mouseX, mouseY);

        super.drawPanel(graphics, mouseX, mouseY, partialTick);
    }
}
