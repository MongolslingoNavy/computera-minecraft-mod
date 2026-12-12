package com.computera.cpera.client;

import com.computera.cpera.net.DisplayActionPayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.List;

public class DisplayScreen extends PanelScreen {
    private static final int WIDTH = 340;
    private static final int HEIGHT = 214;
    private static final int MAX_VISIBLE_ROWS = 12;

    private final BlockPos pos;
    private final int wallW;
    private final int wallH;
    private final com.computera.cpera.blockentity.DisplayMode mode;
    private final List<String> lines = new ArrayList<>();
    private final List<String> itemEntries = new ArrayList<>();
    private final List<String> deviceEntries = new ArrayList<>();

    private int scroll;

    public DisplayScreen(BlockPos pos, int wallW, int wallH, String modeText,
                         List<String> lines, List<String> items, List<String> devices) {
        super(Component.translatable("cpera.gui.display.title"), "display", WIDTH, HEIGHT);
        this.pos = pos;
        this.wallW = wallW;
        this.wallH = wallH;
        this.mode = com.computera.cpera.blockentity.DisplayMode.byName(modeText);
        this.lines.addAll(lines);
        this.itemEntries.addAll(items);
        this.deviceEntries.addAll(devices);
    }

    @Override
    protected boolean clickPanel(MouseButtonEvent event, boolean doubleClick) {
        if (super.clickPanel(event, doubleClick)) {
            return true;
        }
        double mx = event.x();
        double my = event.y();
        if (mx >= left + 10 && mx < left + 66 && my >= top + HEIGHT - 26 && my < top + HEIGHT - 10) {
            ClientPacketDistributor.sendToServer(new DisplayActionPayload(pos));
            return true;
        }
        if (mx >= left + 70 && mx < left + 126 && my >= top + HEIGHT - 26 && my < top + HEIGHT - 10) {
            onClose();
            return true;
        }
        return false;
    }

    @Override
    protected void drawPanel(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.text(this.font, Component.translatable("cpera.gui.display.title"),
                left + 10, top + 9, MachineGui.INK, false);
        graphics.text(this.font, Component.literal(wallW + " x " + wallH + "  " + modeLabel()),
                left + 110, top + 9, MachineGui.LABEL, false);
        graphics.text(this.font, MachineGui.fit(font, pos.toShortString(), 120),
                left + 210, top + 9, MachineGui.LABEL, false);

        List<String> content = DisplayText.content(mode, lines, itemEntries, deviceEntries, false);
        int maxScroll = Math.max(0, content.size() - MAX_VISIBLE_ROWS);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        int y = top + 29;
        int end = Math.min(content.size(), scroll + MAX_VISIBLE_ROWS);
        for (int i = scroll; i < end; i++) {
            int color = i == 0 ? MachineGui.CYAN : MachineGui.TEXT;
            String line = content.get(i);
            line = MachineGui.fit(font, line, WIDTH - 28 - (maxScroll > 0 && i == end - 1 ? 38 : 0));
            graphics.text(this.font, Component.literal(line), left + 14, y, color, false);
            y += 12;
        }
        if (content.isEmpty()) {
            graphics.text(this.font, Component.translatable("cpera.gui.display.empty"),
                    left + 14, y, MachineGui.DIM, false);
        } else if (maxScroll > 0) {
            graphics.text(this.font, Component.literal((scroll + 1) + "/" + (maxScroll + 1)),
                    left + WIDTH - 44, top + HEIGHT - 51, MachineGui.DIM, false);
        }

        graphics.text(this.font, Component.translatable("cpera.gui.display.hint"),
                left + 132, top + HEIGHT - 21, MachineGui.LABEL, false);

        drawButton(graphics, left + 10, top + HEIGHT - 26, 56, 16,
                Component.translatable("cpera.gui.display.refresh"), mouseX, mouseY);
        drawButton(graphics, left + 70, top + HEIGHT - 26, 56, 16,
                Component.translatable("cpera.gui.display.close"), mouseX, mouseY);

        super.drawPanel(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    protected boolean scrollPanel(double mouseX, double mouseY, double scrollX, double scrollY) {
        List<String> content = DisplayText.content(mode, lines, itemEntries, deviceEntries, false);
        int maxScroll = Math.max(0, content.size() - MAX_VISIBLE_ROWS);
        if (maxScroll > 0) {
            scroll = Math.max(0, Math.min(maxScroll, scroll + (scrollY < 0 ? 1 : -1)));
            return true;
        }
        return super.scrollPanel(mouseX, mouseY, scrollX, scrollY);
    }

    private String modeLabel() {
        return switch (mode) {
            case ITEMS -> Component.translatable("cpera.gui.display.mode.items").getString();
            case DEVICES -> Component.translatable("cpera.gui.display.mode.devices").getString();
            default -> Component.translatable("cpera.gui.display.mode.overview").getString();
        };
    }
}
