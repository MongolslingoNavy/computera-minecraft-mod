package com.computera.cpera.client;

import com.computera.cpera.Computera;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Shared steel panels, inset slots and high-contrast displays. */
final class MachineGui {
    static final int INK = 0xFF202D3E;
    static final int LABEL = 0xFF34465B;
    static final int ACCENT = 0xFF155579;
    static final int AMBER = 0xFFFFCC68;
    static final int CYAN = 0xFF6EE5FF;
    static final int TEXT = 0xFFDEEDF6;
    static final int DIM = 0xFF99B1C6;
    static final int ROW = 0xFF1D3142;
    static final int ALT_ROW = 0xFF142331;

    enum Sprite {
        FRAME, GLASS, SLOT, BOARD, DISK, SELECTED, BUTTON, HOVER, ACTIVE, TARGET;

        private final Identifier id = Identifier.fromNamespaceAndPath(
                Computera.MODID, name().toLowerCase(java.util.Locale.ROOT));

        void draw(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, id, x, y, width, height);
        }
    }

    private MachineGui() {
    }

    static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(Computera.MODID, "textures/gui/" + name + ".png");
    }

    static void panel(GuiGraphicsExtractor graphics, Identifier id, int x, int y, int w, int h) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0, 0, w, h, w, h);
    }

    static String fit(Font font, String text, int width) {
        if (font.width(text) <= width) {
            return text;
        }
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width("…"))) + "…";
    }

    static void button(GuiGraphicsExtractor graphics, Font font, int x, int y, int w, int h,
                       Component label, int mouseX, int mouseY, Sprite state) {
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        boolean pressed = state == Sprite.ACTIVE || state == Sprite.TARGET;
        (hover && !pressed ? Sprite.HOVER : state).draw(graphics, x, y, w, h);
        String text = fit(font, label.getString(), w - 4);
        graphics.text(font, text, x + (w - font.width(text)) / 2, y + (h - 8) / 2,
                pressed ? TEXT : INK, false);
    }

    static void slot(GuiGraphicsExtractor graphics, int x, int y, boolean selected) {
        (selected ? Sprite.SELECTED : Sprite.SLOT).draw(graphics, x, y, 18, 18);
    }

    static EditBox field(Font font, int frameX, int frameY, int frameWidth, int frameHeight, Component name) {
        EditBox field = new EditBox(font, frameX + 4, frameY + (frameHeight - 8) / 2, frameWidth - 8, 10, name) {
            @Override
            public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tick) {
                if (isVisible()) {
                    Sprite.GLASS.draw(graphics, frameX, frameY, frameWidth, frameHeight);
                    if (isFocused()) {
                        graphics.fill(frameX + 2, frameY + frameHeight - 2, frameX + frameWidth - 2, frameY + frameHeight - 1, CYAN);
                    }
                }
                super.extractWidgetRenderState(graphics, mouseX, mouseY, tick);
            }
        };
        field.setBordered(false);
        field.setTextShadow(false);
        field.setTextColor(TEXT);
        return field;
    }

    static void console(GuiGraphicsExtractor graphics, Font font, Component header, int width, int height) {
        Sprite.FRAME.draw(graphics, 0, 0, width, height);
        Sprite.GLASS.draw(graphics, 7, 23, width - 14, height - 30);
        graphics.text(font, fit(font, header.getString(), width - 24), 12, 9, INK, false);
    }
}
