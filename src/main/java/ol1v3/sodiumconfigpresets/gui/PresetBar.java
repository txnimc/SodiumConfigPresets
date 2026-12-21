package ol1v3.sodiumconfigpresets.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.9 {
import net.minecraft.client.input.MouseButtonEvent;
//?}
import ol1v3.sodiumconfigpresets.Presets;
import ol1v3.sodiumconfigpresets.preset.Preset;

/**
 * What the mod adds to the option list of Sodium's settings screen: on the "Sodium" heading the plus and, once there
 * is a preset, the minus and the gear (which settings a preset holds); below it, one button for each preset (a right
 * click renames it). It is a child of Sodium's list widget (added by OptionListWidgetMixin), so
 * it scrolls and clips with the list; the list leaves {@link #rowsHeight()} of room under the heading for the
 * preset buttons.
 */
public final class PresetBar implements Renderable, GuiEventListener {
    public static final int GAP = 3;
    private static final int HEADER_BUTTON = 14;
    private static final int COLUMNS = 4;
    /** The preset buttons are indented like the option groups under a heading. */
    private static final int INDENT = 3;
    /** Room above the first row of buttons, and extra room below the last (the list adds its own gap after it). */
    private static final int ABOVE = 5, BELOW = 3;
    private static final long HINT_DELAY_MS = 600;
    private static String restName;
    private static long restSince;
    private static final String[] TRASH = {
        "...###...",
        "#########",
        ".........",
        ".#######.",
        ".##.#.##.",
        ".##.#.##.",
        ".##.#.##.",
        ".##.#.##.",
        ".#######.",
    };

    /** A preset button's place, relative to the top of the heading and before scrolling. */
    public record Slot(Preset preset, int x, int y, int width, int height) {
    }

    private final Screen screen;
    private final IntSupplier scrollAmount;
    private final int x, y, width, entryHeight, clipTop, clipBottom, color;
    private final List<Slot> slots = new ArrayList<>();
    private final int rowsHeight;

    /**
     * @param x            left edge of the heading
     * @param y            top of the heading when the list is not scrolled
     * @param width        width of the heading
     * @param entryHeight  height of the heading, and of one row of preset buttons
     * @param clipTop      top of the list's visible area; clipBottom its bottom
     * @param color        the heading's text colour
     */
    public PresetBar(Screen screen, IntSupplier scrollAmount, int x, int y, int width, int entryHeight, int clipTop, int clipBottom, int color) {
        this.screen = screen;
        this.scrollAmount = scrollAmount;
        this.x = x;
        this.y = y;
        this.width = width;
        this.entryHeight = entryHeight;
        this.clipTop = clipTop;
        this.clipBottom = clipBottom;
        this.color = color;

        // four columns; a longer name takes as many as it needs
        var font = net.minecraft.client.Minecraft.getInstance().font;
        int inner = width - INDENT;
        int column = (inner - GAP * (COLUMNS - 1)) / COLUMNS;
        int at = 0, cy = entryHeight + ABOVE;
        for (Preset preset : Presets.store().presets()) {
            int span = 1;
            while (span < COLUMNS && span * column + (span - 1) * GAP < font.width(preset.name()) + 12) span++;
            if (at + span > COLUMNS) {
                at = 0;
                cy += entryHeight + GAP;
            }
            int w = at + span == COLUMNS ? inner - at * (column + GAP) : span * column + (span - 1) * GAP;
            slots.add(new Slot(preset, INDENT + at * (column + GAP), cy, w, entryHeight));
            at += span;
        }
        rowsHeight = slots.isEmpty() ? 0 : cy + BELOW;
    }

    /** How much room the preset buttons need below the heading (0 without presets). */
    public int rowsHeight() {
        return rowsHeight;
    }

    public List<Slot> slots() {
        return slots;
    }

    private int top() {
        return y - scrollAmount.getAsInt();
    }

    private int plusX() {
        return x + width - 4 - HEADER_BUTTON;
    }

    private int minusX() {
        return plusX() - 2 - HEADER_BUTTON;
    }

    private int gearX() {
        return minusX() - 2 - HEADER_BUTTON;
    }

    private boolean hasMinus() {
        return !slots.isEmpty();
    }

    private boolean visible(double my) {
        return my >= clipTop && my < clipBottom;
    }

    private boolean overHeader(double mx, double my) {
        return mx >= x && mx < x + width && my >= top() && my < top() + entryHeight && visible(my);
    }

    /**
     * Sodium shows its own reset button at the right of a heading while Shift is held: the plus and minus step aside.
     * Sodium Options API's screen on 1.20.1 has no such button.
     */
    private boolean yielding() {
        //? if >=1.21 {
        return Ui.shiftDown();
        //?} else {
        /*return false;
        *///?}
    }

    public boolean overPlus(double mx, double my) {
        return !yielding() && overHeader(mx, my) && mx >= plusX() && mx < plusX() + HEADER_BUTTON;
    }

    public boolean overMinus(double mx, double my) {
        return hasMinus() && !yielding() && overHeader(mx, my) && mx >= minusX() && mx < minusX() + HEADER_BUTTON;
    }

    /** The gear is there whenever the minus is: with at least one preset. */
    public boolean overGear(double mx, double my) {
        return hasMinus() && !yielding() && overHeader(mx, my) && mx >= gearX() && mx < gearX() + HEADER_BUTTON;
    }

    public Slot slotAt(double mx, double my) {
        if (!visible(my)) return null;
        for (Slot slot : slots) {
            int sx = x + slot.x(), sy = top() + slot.y();
            if (mx >= sx && mx < sx + slot.width() && my >= sy && my < sy + slot.height()) return slot;
        }
        return null;
    }

    /** Screen position of the middle of the gear: for tests. */
    public int[] gearCenter() {
        return new int[] {gearX() + HEADER_BUTTON / 2, top() + entryHeight / 2};
    }

    /** Screen position of the middle of the plus (0), the minus (1) or a preset button (2 and up): for tests. */
    public int[] center(int what) {
        if (what == 0) return new int[] {plusX() + HEADER_BUTTON / 2, top() + entryHeight / 2};
        if (what == 1) return new int[] {minusX() + HEADER_BUTTON / 2, top() + entryHeight / 2};
        Slot slot = slots.get(what - 2);
        return new int[] {x + slot.x() + slot.width() / 2, top() + slot.y() + slot.height() / 2};
    }

    @Override
    public boolean isMouseOver(double mx, double my) {
        return overPlus(mx, my) || overMinus(mx, my) || overGear(mx, my) || slotAt(mx, my) != null;
    }

    private boolean pressed(double mx, double my, int button) {
        if (Ui.rightButton(button)) {
            Slot slot = slotAt(mx, my);
            if (slot == null || PresetActions.deleteMode()) return false;
            Ui.clickSound();
            PresetActions.rename(screen, slot.preset());
            return true;
        }
        if (!Ui.leftButton(button)) return false;
        if (overPlus(mx, my)) {
            Ui.clickSound();
            PresetActions.plus(screen);
            return true;
        }
        if (overMinus(mx, my)) {
            Ui.clickSound();
            PresetActions.minus();
            return true;
        }
        if (overGear(mx, my)) {
            Ui.clickSound();
            PresetActions.gear(screen);
            return true;
        }
        Slot slot = slotAt(mx, my);
        if (slot != null) {
            Ui.clickSound();
            PresetActions.pick(screen, slot.preset());
            return true;
        }
        return false;
    }

    /** Whether the mouse has stayed on this preset's button for a moment. Kept across rebuilds of the bar. */
    private static boolean restingOn(String name) {
        long now = System.currentTimeMillis();
        if (!name.equals(restName)) {
            restName = name;
            restSince = now;
        }
        return now - restSince >= HINT_DELAY_MS;
    }

    private void draw(Draw d) {
        int top = top();
        boolean deleting = PresetActions.deleteMode();
        if (!(yielding() && overHeader(d.mouseX, d.mouseY))) {
            int cy = top + entryHeight / 2;
            boolean overPlus = overPlus(d.mouseX, d.mouseY);
            int px = plusX();
            if (overPlus) d.fill(px, top + 2, px + HEADER_BUTTON, top + entryHeight - 2, Ui.HIGHLIGHT);
            int pc = overPlus ? Ui.TEXT : color;
            int pcx = px + HEADER_BUTTON / 2;
            d.fill(pcx - 4, cy - 1, pcx + 4, cy + 1, pc);
            d.fill(pcx - 1, cy - 4, pcx + 1, cy + 4, pc);
            if (overPlus) d.tooltip(Ui.text("tooltip.plus", "Save your settings as a preset"));

            if (hasMinus()) {
                boolean overMinus = overMinus(d.mouseX, d.mouseY);
                int mx = minusX();
                if (deleting) d.fill(mx, top + 2, mx + HEADER_BUTTON, top + entryHeight - 2, Ui.DANGER_FILL);
                else if (overMinus) d.fill(mx, top + 2, mx + HEADER_BUTTON, top + entryHeight - 2, Ui.HIGHLIGHT);
                int mcx = mx + HEADER_BUTTON / 2;
                d.fill(mcx - 4, cy - 1, mcx + 4, cy + 1, overMinus || deleting ? Ui.TEXT : color);
                if (overMinus) d.tooltip(deleting ? Ui.text("tooltip.minus.stop", "Stop deleting") : Ui.text("tooltip.minus", "Delete a preset"));

                boolean overGear = overGear(d.mouseX, d.mouseY);
                int gx = gearX();
                if (overGear) d.fill(gx, top + 2, gx + HEADER_BUTTON, top + entryHeight - 2, Ui.HIGHLIGHT);
                d.gear(gx + (HEADER_BUTTON - GearIcon.SIZE) / 2, cy - GearIcon.SIZE / 2, overGear ? Ui.TEXT : color);
                if (overGear) d.tooltip(Ui.text("tooltip.gear", "Choose which settings presets save"));
            }
        }

        Preset active = deleting ? null : Presets.active();
        Slot hovered = slotAt(d.mouseX, d.mouseY);
        if (hovered == null || deleting) restName = null;
        for (Slot slot : slots) {
            int sx = x + slot.x(), sy = top + slot.y(), ex = sx + slot.width(), ey = sy + slot.height();
            boolean hover = slot == hovered;
            boolean isActive = active != null && active.name().equalsIgnoreCase(slot.preset().name());
            d.fill(sx, sy, ex, ey, hover && !deleting ? Ui.BUTTON_HOVER : Ui.BUTTON);
            String label = d.fit(slot.preset().name(), slot.width() - 8);
            int textY = sy + (slot.height() - d.font.lineHeight) / 2 + 1;
            if (deleting) {
                // red, with a trash can in front of the name (the can alone when the two do not fit)
                d.fill(sx, sy, ex, ey, hover ? 0xF0C62828 : Ui.DANGER_FILL);
                int iconWidth = TRASH[0].length();
                int room = slot.width() - 8 - iconWidth - 4;
                String name = room >= 12 ? d.fit(slot.preset().name(), room) : "";
                int nameWidth = d.font.width(name);
                int total = iconWidth + (name.isEmpty() ? 0 : 4 + nameWidth);
                int ix = sx + (slot.width() - total) / 2;
                d.icon(TRASH, ix, sy + (slot.height() - TRASH.length) / 2, Ui.TEXT);
                if (!name.isEmpty()) d.text(name, ix + iconWidth + 4, textY, Ui.TEXT);
                if (hover) d.tooltip(Ui.text("tooltip.delete", "Delete the %s preset", slot.preset().name()));
            } else {
                d.centered(label, sx + slot.width() / 2, textY, isActive ? Ui.TEXT : hover ? Ui.THEME_LIGHT : color);
                if (isActive) d.fill(sx, ey - 1, ex, ey, Ui.THEME);
                if (hover) {
                    d.border(sx, sy, ex, ey, Ui.PANEL_BORDER);
                    // only when the mouse rests on it, so the hint is not in the way of a click on its neighbour
                    if (restingOn(slot.preset().name())) d.tooltip(Ui.text("tooltip.preset", "Right click to rename"));
                }
            }
        }
    }

    //? if >=26.3 {
    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        draw(new Draw(g, g.mouseX(), g.mouseY()));
    }
    //?}

    //? if >=26.1 <26.3 {
    /*@Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        draw(new Draw(g, mouseX, mouseY));
    }
    *///?}

    //? if <26.1 {
    /*@Override
    public void render(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        draw(new Draw(g, mouseX, mouseY));
    }
    *///?}

    //? if >=1.21.9 {
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return pressed(event.x(), event.y(), event.button());
    }
    //?} else {
    /*@Override
    public boolean mouseClicked(double mx, double my, int button) {
        return pressed(mx, my, button);
    }
    *///?}

    @Override
    public void setFocused(boolean focused) {
    }

    @Override
    public boolean isFocused() {
        return false;
    }
}
