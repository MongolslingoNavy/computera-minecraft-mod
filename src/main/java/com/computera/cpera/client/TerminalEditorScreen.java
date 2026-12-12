package com.computera.cpera.client;

import com.computera.cpera.net.TerminalActionPayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class TerminalEditorScreen extends Screen {
    private static final int HEADER = 26;
    private static final int LINE_HEIGHT = 12;

    private final BlockPos pos;
    private final String fileName;
    private final List<String> lines = new ArrayList<>();

    private EditBox currentLine;
    private int current;
    private int scroll;

    public TerminalEditorScreen(BlockPos pos, String name, String source) {
        super(Component.translatable("cpera.gui.editor.title", name));
        this.pos = pos;
        this.fileName = name;
        if (source == null || source.isEmpty()) {
            lines.add("");
        } else {
            for (String line : source.split("\n", -1)) {
                lines.add(line);
            }
        }
    }

    private int visibleLines() {
        return Math.max(1, (this.height - HEADER - 20) / LINE_HEIGHT);
    }

    @Override
    protected void init() {
        currentLine = new EditBox(this.font, 42, 0, this.width - 56, 10,
                Component.translatable("cpera.gui.editor.line"));
        currentLine.setBordered(false);
        currentLine.setTextShadow(false);
        currentLine.setTextColor(MachineGui.CYAN);
        currentLine.setMaxLength(1024);
        currentLine.setValue(lines.get(current));
        currentLine.setResponder(value -> {
            if (current < lines.size()) {
                lines.set(current, value);
            }
        });
        this.addRenderableWidget(currentLine);
        this.setInitialFocus(currentLine);
        layoutCurrentLine();
    }

    private void layoutCurrentLine() {
        int maxLines = visibleLines();
        if (current < scroll) {
            scroll = current;
        } else if (current >= scroll + maxLines) {
            scroll = current - maxLines + 1;
        }
        scroll = Math.max(0, Math.min(scroll, Math.max(0, lines.size() - maxLines)));
        int y = HEADER + 4 + (current - scroll) * LINE_HEIGHT;
        currentLine.setY(y);
        currentLine.setVisible(current >= scroll && current < scroll + maxLines);
        currentLine.setValue(lines.get(current));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        MachineGui.console(graphics, font,
                Component.translatable("cpera.gui.editor.header", fileName, current + 1, lines.size()), width, height);
        graphics.fill(10, HEADER, 37, height - 10, MachineGui.ROW);

        int maxLines = visibleLines();
        int end = Math.min(lines.size(), scroll + maxLines);
        int textWidth = Math.max(40, this.width - 56);
        for (int i = scroll; i < end; i++) {
            int y = HEADER + 4 + (i - scroll) * LINE_HEIGHT;
            if (i == current) {
                graphics.fill(10, y - 2, this.width - 10, y + 10, 0xFF25455C);
                graphics.fill(10, y - 2, 12, y + 10, MachineGui.CYAN);
            }
            String number = String.valueOf(i + 1);
            graphics.text(this.font, number, 32 - this.font.width(number), y, i == current ? MachineGui.CYAN : MachineGui.DIM, false);
            if (i != current) {
                graphics.text(font, MachineGui.fit(font, lines.get(i), textWidth), 42, y, MachineGui.TEXT, false);
            }
        }

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int maxScroll = Math.max(0, lines.size() - visibleLines());
        scroll = Math.max(0, Math.min(maxScroll, scroll + (scrollY < 0 ? 1 : -1)));
        int maxLines = visibleLines();
        currentLine.setY(HEADER + 4 + (current - scroll) * LINE_HEIGHT);
        currentLine.setVisible(current >= scroll && current < scroll + maxLines);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            saveAndBack();
            return true;
        }
        if (key == GLFW.GLFW_KEY_UP && current > 0) {
            current--;
            layoutCurrentLine();
            return true;
        }
        if (key == GLFW.GLFW_KEY_DOWN && current < lines.size() - 1) {
            current++;
            layoutCurrentLine();
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            if (current == lines.size() - 1) {
                lines.add("");
            } else {
                lines.add(current + 1, "");
            }
            current++;
            layoutCurrentLine();
            return true;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE && current > 0 && currentLine.getValue().isEmpty()) {
            lines.remove(current);
            current--;
            layoutCurrentLine();
            return true;
        }
        return super.keyPressed(event);
    }

    private void saveAndBack() {
        String source = String.join("\n", lines);
        ClientPacketDistributor.sendToServer(new TerminalActionPayload(pos, "save", fileName, source));
        ClientPacketDistributor.sendToServer(new TerminalActionPayload(pos, "request", "", ""));
        this.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
