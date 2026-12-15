package com.computera.cpera.client;

import com.computera.cpera.net.TerminalActionPayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AutomationScreen extends PanelScreen {
    private static final int WIDTH = 400;
    private static final int HEIGHT = 230;
    private static final int ROW = 18;
    private static final int MAX_ROWS = 6;

    private static final Identifier PICKER = MachineGui.texture("picker");
    private static final int PICK_COLS = 9;
    private static final int PICK_ROWS = 5;
    private static final int PICK_CELL = 20;
    private static final int PICK_W = PICK_COLS * PICK_CELL + 8;
    private static final int PICK_H = PICK_ROWS * PICK_CELL + 52;

    private record ItemEntry(String id, long count) {
    }

    private final BlockPos pos;
    private final List<String> rules = new ArrayList<>();
    private final List<ItemEntry> networkItems = new ArrayList<>();
    private final List<ItemEntry> playerItems = new ArrayList<>();

    private int ruleScroll;

    private boolean pickerOpen;
    private int pickerTab;
    private int pickerScroll;
    private String hoveredId;

    private EditBox fromBox;
    private EditBox toBox;
    private EditBox itemBox;
    private EditBox countBox;
    private EditBox intervalBox;

    public AutomationScreen(BlockPos pos, List<String> rules, List<String> items) {
        super(Component.translatable("cpera.gui.auto.title"), "automation", WIDTH, HEIGHT);
        this.pos = pos;
        this.rules.addAll(rules);
        for (String line : items) {
            String[] parts = line.split("=", 2);
            if (parts.length == 2) {
                try {
                    networkItems.add(new ItemEntry(parts[0], Long.parseLong(parts[1])));
                } catch (NumberFormatException ignored) {
                }
            }
        }
    }

    @Override
    protected void init() {
        super.init();

        int y1 = top + 154;
        int y2 = top + 181;
        fromBox = box(left + 10, y1, 90, "chest_1");
        toBox = box(left + 110, y1, 90, "chest_2");
        itemBox = box(left + 210, y1, 150, networkItems.isEmpty() ? "minecraft:iron_ingot" : networkItems.get(0).id());
        countBox = box(left + 10, y2, 40, "16");
        intervalBox = box(left + 60, y2, 50, "40");
    }

    private EditBox box(int x, int y, int w, String value) {
        EditBox box = MachineGui.field(this.font, x, y, w, 14, Component.literal(value));
        box.setMaxLength(64);
        box.setValue(value);
        this.addRenderableWidget(box);
        return box;
    }

    private void send(String action, String name, String data) {
        ClientPacketDistributor.sendToServer(new TerminalActionPayload(pos, action, name, data));
    }

    // ------------------------------------------------------------------ picker

    private void refreshPlayerItems() {
        playerItems.clear();
        if (this.minecraft == null || this.minecraft.player == null) {
            return;
        }
        Map<String, Long> totals = new LinkedHashMap<>();
        var inventory = this.minecraft.player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            totals.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),
                    (long) stack.getCount(), Long::sum);
        }
        totals.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> playerItems.add(new ItemEntry(entry.getKey(), entry.getValue())));
    }

    private List<ItemEntry> pickerEntries() {
        if (pickerTab == 1) {
            return playerItems;
        }
        if (pickerTab == 2) {
            if (this.minecraft == null || this.minecraft.player == null) {
                return List.of();
            }
            ItemStack held = this.minecraft.player.getMainHandItem();
            if (held.isEmpty()) {
                return List.of();
            }
            return List.of(new ItemEntry(BuiltInRegistries.ITEM.getKey(held.getItem()).toString(), held.getCount()));
        }
        return networkItems;
    }

    private int pickerLeft() {
        return left + (WIDTH - PICK_W) / 2;
    }

    private int pickerTop() {
        return top + (HEIGHT - PICK_H) / 2;
    }

    private int pickerGridY() {
        return pickerTop() + 34;
    }

    private void openPicker() {
        refreshPlayerItems();
        pickerOpen = true;
        pickerScroll = 0;
    }

    private boolean clickPicker(double mx, double my) {
        int px = pickerLeft();
        int py = pickerTop();
        if (mx < px || mx >= px + PICK_W || my < py || my >= py + PICK_H) {
            pickerOpen = false;
            return true;
        }
        for (int tab = 0; tab < 3; tab++) {
            int tx = px + 4 + tab * 56;
            if (mx >= tx && mx < tx + 54 && my >= py + 4 && my < py + 16) {
                pickerTab = tab;
                pickerScroll = 0;
                return true;
            }
        }
        if (mx >= px + PICK_W - 16 && my >= py + 3 && my < py + 16) {
            pickerOpen = false;
            return true;
        }
        int gx = px + 4;
        int gy = pickerGridY();
        int col = (int) Math.floor((mx - gx) / PICK_CELL);
        int row = (int) Math.floor((my - gy) / PICK_CELL);
        if (col >= 0 && col < PICK_COLS && row >= 0 && row < PICK_ROWS
                && (mx - gx) % PICK_CELL < 18 && (my - gy) % PICK_CELL < 18) {
            int index = pickerScroll * PICK_COLS * PICK_ROWS + row * PICK_COLS + col;
            List<ItemEntry> entries = pickerEntries();
            if (index < entries.size()) {
                itemBox.setValue(entries.get(index).id());
                pickerOpen = false;
            }
            return true;
        }
        return true;
    }

    private int pickerPageCount() {
        int size = pickerEntries().size();
        return Math.max(1, (size + PICK_COLS * PICK_ROWS - 1) / (PICK_COLS * PICK_ROWS));
    }

    // ------------------------------------------------------------------ input

    @Override
    protected boolean clickPanel(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        if (pickerOpen) {
            return clickPicker(mx, my);
        }
        if (super.clickPanel(event, doubleClick)) {
            return true;
        }
        int y1 = top + 154;

        if (inside(mx, my, left + 364, y1 - 1, 18, 18)) {
            openPicker();
            return true;
        }
        if (inside(mx, my, left + 10, top + 204, 56, 16)) {
            String data = fromBox.getValue() + "|" + toBox.getValue() + "|" + itemBox.getValue()
                    + "|" + countBox.getValue() + "|" + intervalBox.getValue();
            send("auto_add", "move", data);
            return true;
        }
        if (inside(mx, my, left + 70, top + 204, 56, 16)) {
            send("request", "", "");
            return true;
        }

        int maxRuleScroll = Math.max(0, rules.size() - MAX_ROWS);
        ruleScroll = Math.max(0, Math.min(ruleScroll, maxRuleScroll));
        int rows = Math.min(rules.size() - ruleScroll, MAX_ROWS);
        for (int i = 0; i < rows; i++) {
            int index = ruleScroll + i;
            int y = top + 30 + i * ROW;
            if (inside(mx, my, left + WIDTH - 78, y, 40, 14)) {
                send("auto_toggle", String.valueOf(index), "");
                return true;
            }
            if (inside(mx, my, left + WIDTH - 34, y, 28, 14)) {
                send("auto_del", String.valueOf(index), "");
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean scrollPanel(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (pickerOpen) {
            pickerScroll = Math.max(0, Math.min(pickerPageCount() - 1,
                    pickerScroll + (scrollY < 0 ? 1 : -1)));
            return true;
        }
        if (rules.size() > MAX_ROWS) {
            ruleScroll = Math.max(0, Math.min(rules.size() - MAX_ROWS,
                    ruleScroll + (scrollY < 0 ? 1 : -1)));
            return true;
        }
        return super.scrollPanel(mouseX, mouseY, scrollX, scrollY);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ----------------------------------------------------------------- render

    @Override
    protected void drawPanel(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.text(this.font, Component.translatable("cpera.gui.auto.title"),
                left + 10, top + 8, MachineGui.INK, false);
        int maxRuleScroll = Math.max(0, rules.size() - MAX_ROWS);
        ruleScroll = Math.max(0, Math.min(ruleScroll, maxRuleScroll));
        if (maxRuleScroll > 0) {
            graphics.text(this.font, Component.literal((ruleScroll + 1) + "/" + (maxRuleScroll + 1)),
                    left + WIDTH - 42, top + 8, MachineGui.LABEL, false);
        }

        int rows = Math.min(rules.size() - ruleScroll, MAX_ROWS);
        if (rules.isEmpty()) {
            graphics.text(this.font, Component.translatable("cpera.gui.auto.empty"),
                    left + 12, top + 34, MachineGui.DIM, false);
        }
        String moveLabel = Component.translatable("cpera.gui.auto.type.move").getString();
        for (int i = 0; i < rows; i++) {
            int index = ruleScroll + i;
            String[] p = rules.get(index).split("\\|", 7);
            int y = top + 30 + i * ROW;
            graphics.fill(left + 10, y, left + WIDTH - 85, y + 14, i % 2 == 0 ? MachineGui.ROW : MachineGui.ALT_ROW);
            String summary = p.length >= 6
                    ? (p[0].equals("unbound") ? Component.translatable("cpera.gui.auto.unbound").getString()
                    : p[0].equals("offline") ? Component.translatable("cpera.gui.auto.offline").getString()
                    : moveLabel) + " " + p[1] + " -> " + p[2]
                      + "  " + p[3] + " x" + p[4] + "  /" + p[5] + "t"
                    : rules.get(index);
            graphics.text(this.font, MachineGui.fit(font, summary, 300), left + 12, y + 3,
                    p.length >= 7 && Boolean.parseBoolean(p[6]) ? MachineGui.TEXT : MachineGui.DIM, false);
            drawButton(graphics, left + WIDTH - 78, y, 40, 14,
                    Component.translatable("cpera.gui.auto.toggle"), mouseX, mouseY);
            drawButton(graphics, left + WIDTH - 34, y, 28, 14,
                    Component.translatable("cpera.gui.auto.delete"), mouseX, mouseY);
        }

        int y1 = top + 154;
        int y2 = top + 181;
        graphics.text(this.font, Component.translatable("cpera.gui.auto.from"), left + 10, y1 - 10, MachineGui.LABEL, false);
        graphics.text(this.font, Component.translatable("cpera.gui.auto.to"), left + 110, y1 - 10, MachineGui.LABEL, false);
        graphics.text(this.font, Component.translatable("cpera.gui.auto.item"), left + 210, y1 - 10, MachineGui.LABEL, false);
        graphics.text(this.font, Component.translatable("cpera.gui.auto.count"), left + 10, y2 - 10, MachineGui.LABEL, false);
        graphics.text(this.font, Component.translatable("cpera.gui.auto.interval"), left + 60, y2 - 10, MachineGui.LABEL, false);

        drawItemButton(graphics, mouseX, mouseY);

        drawButton(graphics, left + 10, top + 204, 56, 16,
                Component.translatable("cpera.gui.auto.add"), mouseX, mouseY);
        drawButton(graphics, left + 70, top + 204, 56, 16,
                Component.translatable("cpera.gui.auto.back"), mouseX, mouseY);

        super.drawPanel(graphics, mouseX, mouseY, partialTick);

        if (pickerOpen) {
            drawPicker(graphics, mouseX, mouseY);
        }
    }

    private void drawItemButton(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int x = left + 364;
        int y = top + 153;
        boolean hover = mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18;
        MachineGui.slot(graphics, x, y, hover);
        Item item = itemOf(itemBox.getValue());
        if (item != null && item != Items.AIR) {
            graphics.item(new ItemStack(item), x + 1, y + 1);
        } else {
            graphics.text(this.font, "?", x + 6, y + 5, MachineGui.DIM, false);
        }
        if (hover) {
            graphics.text(this.font, Component.translatable("cpera.gui.auto.pick"),
                    x + 18 - font.width(Component.translatable("cpera.gui.auto.pick")), y - 12, MachineGui.ACCENT, false);
        }
    }

    private void drawPicker(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int px = pickerLeft();
        int py = pickerTop();
        graphics.nextStratum();
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, 0x990D151C);
        MachineGui.panel(graphics, PICKER, px, py, PICK_W, PICK_H);

        Component[] tabs = {
                Component.translatable("cpera.gui.auto.tab.network"),
                Component.translatable("cpera.gui.auto.tab.inventory"),
                Component.translatable("cpera.gui.auto.tab.hand")};
        for (int tab = 0; tab < 3; tab++) {
            int tx = px + 4 + tab * 56;
            boolean sel = tab == pickerTab;
            MachineGui.button(graphics, font, tx, py + 4, 54, 12, tabs[tab], mouseX, mouseY,
                    sel ? MachineGui.Sprite.ACTIVE : MachineGui.Sprite.BUTTON);
        }
        drawButton(graphics, px + PICK_W - 16, py + 3, 13, 13, Component.literal("x"), mouseX, mouseY);

        List<ItemEntry> entries = pickerEntries();
        int start = pickerScroll * PICK_COLS * PICK_ROWS;
        int gx = px + 4;
        int gy = pickerGridY();
        hoveredId = null;
        if (entries.isEmpty()) {
            graphics.text(this.font, Component.translatable("cpera.gui.auto.pick_empty"),
                    gx + 4, gy + 30, MachineGui.LABEL, false);
        }
        for (int row = 0; row < PICK_ROWS; row++) {
            for (int col = 0; col < PICK_COLS; col++) {
                int index = start + row * PICK_COLS + col;
                if (index >= entries.size()) {
                    continue;
                }
                ItemEntry entry = entries.get(index);
                int x = gx + col * PICK_CELL;
                int y = gy + row * PICK_CELL;
                boolean hover = mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18;
                MachineGui.slot(graphics, x, y, hover);
                Item item = itemOf(entry.id());
                if (item != null && item != Items.AIR) {
                    ItemStack stack = new ItemStack(item, (int) Math.min(entry.count(), 64));
                    graphics.item(stack, x + 1, y + 1);
                    graphics.itemDecorations(this.font, stack, x + 1, y + 1);
                }
                if (hover) {
                    hoveredId = entry.id() + " x" + entry.count();
                }
            }
        }

        int footer = py + PICK_H - 14;
        String hint = hoveredId != null ? hoveredId : Component.translatable("cpera.gui.auto.pick_hint").getString();
        graphics.text(font, MachineGui.fit(font, hint, PICK_W - 38), px + 7, footer, MachineGui.LABEL, false);
        String page = (pickerScroll + 1) + "/" + pickerPageCount();
        graphics.text(font, page, px + PICK_W - 7 - font.width(page), footer, MachineGui.ACCENT, false);
    }

    private static Item itemOf(String id) {
        return com.computera.cpera.util.ItemFilter.previewItem(id);
    }

    @Override
    public void onClose() {
        send("close", "", "");
        super.onClose();
    }
}
