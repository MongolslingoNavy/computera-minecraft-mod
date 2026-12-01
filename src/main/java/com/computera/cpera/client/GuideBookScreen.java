package com.computera.cpera.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class GuideBookScreen extends Screen {
    private static final int WIDTH = 380;
    private static final int HEIGHT = 230;
    private static final int LINE = 10;
    private static final int MAX_LINES = 16;

    private static final int PAGE_COUNT = 11;

    private int page;
    private int left;
    private int top;
    private final List<String> wrapped = new ArrayList<>();

    public static void open() {
        Minecraft.getInstance().setScreen(new GuideBookScreen());
    }

    public GuideBookScreen() {
        super(Component.translatable("item.cpera.guide_book"));
    }

    @Override
    protected void init() {
        left = (this.width - WIDTH) / 2;
        top = (this.height - HEIGHT) / 2;
        rebuild();
    }

    private void rebuild() {
        wrapped.clear();
        String body = Component.translatable("guide.cpera.page." + (page + 1) + ".body").getString();
        int maxWidth = WIDTH - 30;
        for (String para : body.split("\n")) {
            String rest = para;
            while (this.font.width(rest) > maxWidth) {
                int cut = rest.length();
                while (cut > 1 && this.font.width(rest.substring(0, cut)) > maxWidth) {
                    cut--;
                }
                int spaceCut = rest.lastIndexOf(' ', cut);
                if (spaceCut > 0 && spaceCut >= cut / 2) {
                    wrapped.add(rest.substring(0, spaceCut));
                    rest = rest.substring(spaceCut + 1);
                } else {
                    wrapped.add(rest.substring(0, cut));
                    rest = rest.substring(cut);
                }
            }
            wrapped.add(rest);
        }
        if (wrapped.size() > MAX_LINES) {
            wrapped.subList(MAX_LINES, wrapped.size()).clear();
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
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
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xB0000000);
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, 0xFFF0E6C8);
        graphics.fill(left, top, left + WIDTH, top + 2, 0xFF8A6A3A);
        graphics.fill(left, top + HEIGHT - 2, left + WIDTH, top + HEIGHT, 0xFF8A6A3A);

        Component title = Component.translatable("guide.cpera.page." + (page + 1) + ".title");
        graphics.text(this.font, title, left + 12, top + 10, 0xFF3A2A1A, false);
        int y = top + 26;
        for (String line : wrapped) {
            graphics.text(this.font, line, left + 14, y, 0xFF2A2218, false);
            y += LINE;
        }

        graphics.text(this.font, Component.literal((page + 1) + "/" + PAGE_COUNT),
                left + WIDTH - 150, top + HEIGHT - 20, 0xFF6A5A3A, false);
        drawButton(graphics, left + WIDTH - 110, top + HEIGHT - 24, 46, 16,
                Component.translatable("cpera.gui.guide.prev"), mouseX, mouseY);
        drawButton(graphics, left + WIDTH - 58, top + HEIGHT - 24, 46, 16,
                Component.translatable("cpera.gui.guide.next"), mouseX, mouseY);

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private void drawButton(GuiGraphicsExtractor graphics, int x, int y, int w, int h,
                            Component label, int mouseX, int mouseY) {
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        graphics.fill(x, y, x + w, y + h, hover ? 0xFFD8C8A0 : 0xFFCDBB92);
        graphics.fill(x, y, x + w, y + 1, 0xFF8A6A3A);
        int tx = x + (w - this.font.width(label)) / 2;
        graphics.text(this.font, label, tx, y + (h - 8) / 2, 0xFF3A2A1A, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
