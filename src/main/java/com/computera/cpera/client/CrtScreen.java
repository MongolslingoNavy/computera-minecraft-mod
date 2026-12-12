package com.computera.cpera.client;

import com.computera.cpera.net.TerminalActionPayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.List;

public class CrtScreen extends PanelScreen {
    private static final int WIDTH = 420;
    private static final int HEIGHT = 244;
    private static final int ROW = 18;
    private static final int MAX_ROWS = 5;

    private record Hit(int x, int y, int w, int h, Runnable action) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final BlockPos pos;
    private final int threads;
    private final int used;
    private final boolean running;
    private final String runningFile;
    private final List<String> output = new ArrayList<>();
    private final List<String> files = new ArrayList<>();
    private final List<Hit> hits = new ArrayList<>();

    private int fileScroll;
    private EditBox newName;

    public CrtScreen(BlockPos pos, int threads, int used, boolean running, String runningFile,
                     List<String> output, List<String> files) {
        super(Component.translatable("cpera.gui.crt.title"), "crt", WIDTH, HEIGHT);
        this.pos = pos;
        this.threads = threads;
        this.used = used;
        this.running = running;
        this.runningFile = runningFile;
        this.output.addAll(output);
        this.files.addAll(files);
    }

    @Override
    protected void init() {
        super.init();
        fileScroll = Math.max(0, Math.min(fileScroll, Math.max(0, files.size() - MAX_ROWS)));

        int footer = top + HEIGHT - 26;
        this.newName = MachineGui.field(this.font, left + 46, footer, 118, 16,
                Component.translatable("cpera.gui.crt.filename"));
        this.newName.setMaxLength(64);
        this.newName.setValue("program.py");
        this.addRenderableWidget(this.newName);
        this.setInitialFocus(this.newName);
        rebuildHits();
    }

    private void rebuildHits() {
        hits.clear();
        int maxScroll = Math.max(0, files.size() - MAX_ROWS);
        fileScroll = Math.max(0, Math.min(fileScroll, maxScroll));
        int shown = Math.min(files.size() - fileScroll, MAX_ROWS);
        for (int i = 0; i < shown; i++) {
            String name = files.get(fileScroll + i);
            int y = top + 48 + i * ROW;
            hits.add(new Hit(left + WIDTH - 132, y, 40, 14, () -> command("run " + name)));
            hits.add(new Hit(left + WIDTH - 88, y, 40, 14, () -> action("open", name, "")));
            hits.add(new Hit(left + WIDTH - 44, y, 36, 14, () -> command("rm " + name)));
        }

        int footer = top + HEIGHT - 26;
        hits.add(new Hit(left + 168, footer, 40, 16, () -> action("open", newName.getValue(), "")));
        hits.add(new Hit(left + 212, footer, 36, 16, () -> command("stop")));
        hits.add(new Hit(left + 252, footer, 48, 16, this::refresh));
        hits.add(new Hit(left + 304, footer, 56, 16, () -> action("logi", "", "")));
        hits.add(new Hit(left + 364, footer, 44, 16, this::openTextMode));
        hits.add(new Hit(left + 304, top + 7, 46, 15, () -> action("display_list", "", "")));
        hits.add(new Hit(left + 354, top + 7, 58, 15, () -> ClientPacketDistributor.sendToServer(
                new TerminalActionPayload(pos, "auto", "", ""))));
    }

    @Override
    protected boolean scrollPanel(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (files.size() > MAX_ROWS) {
            fileScroll = Math.max(0, Math.min(files.size() - MAX_ROWS,
                    fileScroll + (scrollY < 0 ? 1 : -1)));
            rebuildHits();
            return true;
        }
        return super.scrollPanel(mouseX, mouseY, scrollX, scrollY);
    }

    private void command(String command) {
        ClientPacketDistributor.sendToServer(new TerminalActionPayload(pos, "command", command, ""));
        refresh();
    }

    private void action(String action, String name, String data) {
        ClientPacketDistributor.sendToServer(new TerminalActionPayload(pos, action, name, data));
    }

    private void refresh() {
        ClientPacketDistributor.sendToServer(new TerminalActionPayload(pos, "request", "", ""));
    }

    private void openTextMode() {
        this.minecraft.setScreen(new TerminalScreen(pos, "CRT", threads, used, output, files));
    }

    public BlockPos pos() {
        return pos;
    }

    public void appendLines(List<String> lines) {
        output.addAll(lines);
        while (output.size() > 200) {
            output.removeFirst();
        }
    }

    @Override
    public void onClose() {
        action("close", "", "");
        super.onClose();
    }

    @Override
    protected boolean clickPanel(MouseButtonEvent event, boolean doubleClick) {
        if (super.clickPanel(event, doubleClick)) {
            return true;
        }
        for (Hit hit : hits) {
            if (hit.contains(event.x(), event.y())) {
                hit.action().run();
                return true;
            }
        }
        return false;
    }

    @Override
    protected void drawPanel(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.text(this.font, Component.translatable("cpera.gui.crt.title"),
                left + 10, top + 10, MachineGui.INK, false);
        Component load = Component.translatable("cpera.gui.crt.threads", used, threads);
        graphics.text(font, load, left + 102, top + 11, MachineGui.CYAN, false);
        int stateX = Math.max(184, 112 + font.width(load));
        Component state = running
                ? Component.translatable("cpera.gui.crt.running", runningFile)
                : Component.translatable("cpera.gui.crt.idle");
        graphics.text(this.font, MachineGui.fit(font, state.getString(), 296 - stateX), left + stateX, top + 11,
                running ? MachineGui.AMBER : MachineGui.DIM, false);

        graphics.text(this.font, Component.translatable("cpera.gui.crt.files"),
                left + 10, top + 36, MachineGui.LABEL, false);
        if (files.size() > MAX_ROWS) {
            int maxScroll = files.size() - MAX_ROWS;
            graphics.text(this.font, Component.literal((fileScroll + 1) + "/" + (maxScroll + 1)),
                    left + WIDTH - 42, top + 36, MachineGui.LABEL, false);
        }
        if (files.isEmpty()) {
            graphics.text(this.font, Component.translatable("cpera.gui.crt.empty"),
                    left + 12, top + 52, MachineGui.DIM, false);
        }
        int shown = Math.min(files.size() - fileScroll, MAX_ROWS);
        for (int i = 0; i < shown; i++) {
            int y = top + 48 + i * ROW;
            graphics.fill(left + 10, y, left + WIDTH - 138, y + 14, i % 2 == 0 ? MachineGui.ROW : MachineGui.ALT_ROW);
            graphics.text(this.font, MachineGui.fit(font, files.get(fileScroll + i), 264), left + 12, y + 3, MachineGui.TEXT, false);
            drawButton(graphics, left + WIDTH - 132, y, 40, 14,
                    Component.translatable("cpera.gui.crt.run"), mouseX, mouseY);
            drawButton(graphics, left + WIDTH - 88, y, 40, 14,
                    Component.translatable("cpera.gui.crt.edit"), mouseX, mouseY);
            drawButton(graphics, left + WIDTH - 44, y, 36, 14,
                    Component.translatable("cpera.gui.crt.delete"), mouseX, mouseY);
        }

        int outTop = top + 148;
        graphics.text(this.font, Component.translatable("cpera.gui.crt.output"),
                left + 12, outTop, MachineGui.CYAN, false);
        int start = Math.max(0, output.size() - 5);
        for (int i = start; i < output.size(); i++) {
            graphics.text(this.font, MachineGui.fit(font, output.get(i), WIDTH - 24),
                    left + 12, outTop + 12 + (i - start) * 10, MachineGui.TEXT, false);
        }

        int footer = top + HEIGHT - 26;
        graphics.text(this.font, Component.translatable("cpera.gui.crt.newname"),
                left + 10, footer + 4, MachineGui.LABEL, false);
        drawButton(graphics, left + 168, footer, 40, 16,
                Component.translatable("cpera.gui.crt.create"), mouseX, mouseY);
        drawButton(graphics, left + 212, footer, 36, 16,
                Component.translatable("cpera.gui.crt.stop"), mouseX, mouseY);
        drawButton(graphics, left + 252, footer, 48, 16,
                Component.translatable("cpera.gui.crt.refresh"), mouseX, mouseY);
        drawButton(graphics, left + 304, footer, 56, 16,
                Component.translatable("cpera.gui.crt.logistics"), mouseX, mouseY);
        drawButton(graphics, left + 364, footer, 44, 16,
                Component.translatable("cpera.gui.crt.text"), mouseX, mouseY);
        drawButton(graphics, left + 304, top + 7, 46, 15,
                Component.translatable("cpera.gui.crt.displays"), mouseX, mouseY);
        drawButton(graphics, left + 354, top + 7, 58, 15,
                Component.translatable("cpera.gui.auto.title"), mouseX, mouseY);

        super.drawPanel(graphics, mouseX, mouseY, partialTick);
    }
}
