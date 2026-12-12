package com.computera.cpera.client;

import com.computera.cpera.net.TerminalActionPayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** CRT page: pick what each display wall shows. */
public class DisplayListScreen extends PanelScreen {
    private static final int WIDTH = 380;
    private static final int HEIGHT = 220;
    private static final int ROW = 22;
    private static final int MAX_ROWS = 6;
    private static final String[] MODES = {"OVERVIEW", "ITEMS", "DEVICES"};
    private static final int[] MODE_X = {220, 280, 328};
    private static final int[] MODE_WIDTH = {56, 44, 44};

    private record WallView(String posText, int w, int h, String mode) {
    }

    private final BlockPos terminalPos;
    private final List<WallView> walls = new ArrayList<>();
    private int scroll;

    public DisplayListScreen(BlockPos terminalPos, List<String> raw) {
        super(Component.translatable("cpera.gui.displays.title"), "displays", WIDTH, HEIGHT);
        this.terminalPos = terminalPos;
        for (String line : raw) {
            String[] parts = line.split("\\|", 4);
            if (parts.length != 4) {
                continue;
            }
            try {
                walls.add(new WallView(parts[0], Integer.parseInt(parts[1]),
                        Integer.parseInt(parts[2]), parts[3]));
            } catch (NumberFormatException ignored) {
            }
        }
    }

    @Override
    protected void init() {
        super.init();
        scroll = Math.min(scroll, Math.max(0, walls.size() - MAX_ROWS));
    }

    private void send(String action, String name, String data) {
        ClientPacketDistributor.sendToServer(new TerminalActionPayload(terminalPos, action, name, data));
    }

    @Override
    protected boolean clickPanel(MouseButtonEvent event, boolean doubleClick) {
        if (super.clickPanel(event, doubleClick)) {
            return true;
        }
        double mx = event.x();
        double my = event.y();
        if (inside(mx, my, left + 10, top + HEIGHT - 26, 56, 16)) {
            send("display_list", "", "");
            return true;
        }
        if (inside(mx, my, left + 70, top + HEIGHT - 26, 56, 16)) {
            send("request", "", "");
            return true;
        }
        int row = (int) ((my - (top + 46)) / ROW);
        if (row >= 0 && row < MAX_ROWS && my >= top + 48 + row * ROW && my < top + 62 + row * ROW) {
            int index = scroll + row;
            if (index >= walls.size()) {
                return false;
            }
            WallView wall = walls.get(index);
            for (int i = 0; i < MODES.length; i++) {
                int x = left + MODE_X[i];
                if (mx >= x && mx < x + MODE_WIDTH[i]) {
                    send("display_mode", wall.posText(), MODES[i]);
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    protected boolean scrollPanel(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Math.max(0, Math.min(Math.max(0, walls.size() - MAX_ROWS),
                scroll + (scrollY < 0 ? 1 : -1)));
        return true;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    protected void drawPanel(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.text(this.font, Component.translatable("cpera.gui.displays.title"),
                left + 10, top + 9, MachineGui.INK, false);
        graphics.text(this.font, Component.translatable("cpera.gui.displays.hint"),
                left + 130, top + 9, MachineGui.LABEL, false);

        if (walls.isEmpty()) {
            graphics.text(this.font, Component.translatable("cpera.gui.displays.empty"),
                    left + 12, top + 50, MachineGui.DIM, false);
        }
        for (int row = 0; row < MAX_ROWS; row++) {
            int index = scroll + row;
            if (index >= walls.size()) {
                break;
            }
            WallView wall = walls.get(index);
            int y = top + 46 + row * ROW;
            graphics.fill(left + 10, y, left + 212, y + 18, row % 2 == 0 ? MachineGui.ROW : MachineGui.ALT_ROW);
            graphics.text(this.font, MachineGui.fit(font, wall.posText(), 138),
                    left + 12, y + 5, MachineGui.TEXT, false);
            graphics.text(this.font, Component.literal(wall.w() + "x" + wall.h()),
                    left + 156, y + 5, MachineGui.CYAN, false);
            for (int i = 0; i < MODES.length; i++) {
                int x = left + MODE_X[i];
                boolean active = wall.mode().equalsIgnoreCase(MODES[i]);
                drawModeButton(graphics, x, y + 2, MODE_WIDTH[i], 14, modeLabel(MODES[i]), active, mouseX, mouseY);
            }
        }
        if (walls.size() > MAX_ROWS) {
            graphics.text(this.font, Component.literal((scroll + 1) + "/" + (walls.size() - MAX_ROWS + 1)),
                    left + WIDTH - 46, top + HEIGHT - 21, MachineGui.LABEL, false);
        }

        drawButton(graphics, left + 10, top + HEIGHT - 26, 56, 16,
                Component.translatable("cpera.gui.displays.refresh"), mouseX, mouseY);
        drawButton(graphics, left + 70, top + HEIGHT - 26, 56, 16,
                Component.translatable("cpera.gui.displays.back"), mouseX, mouseY);

        super.drawPanel(graphics, mouseX, mouseY, partialTick);
    }

    private void drawModeButton(GuiGraphicsExtractor graphics, int x, int y, int w, int h,
                                Component label, boolean active, int mouseX, int mouseY) {
        MachineGui.button(graphics, font, x, y, w, h, label, mouseX, mouseY,
                active ? MachineGui.Sprite.ACTIVE : MachineGui.Sprite.BUTTON);
    }

    private Component modeLabel(String mode) {
        if ("ITEMS".equalsIgnoreCase(mode)) {
            return Component.translatable("cpera.gui.display.mode.items");
        }
        if ("DEVICES".equalsIgnoreCase(mode)) {
            return Component.translatable("cpera.gui.display.mode.devices");
        }
        return Component.translatable("cpera.gui.display.mode.overview");
    }

    @Override
    public void onClose() {
        send("close", "", "");
        super.onClose();
    }
}
