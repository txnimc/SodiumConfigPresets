package ol1v3.sodiumconfigpresets.gui;

import java.util.function.BooleanSupplier;
import net.minecraft.network.chat.Component;

/** A button of a {@link FlatScreen}: a dark tile with centred text, like the buttons on Sodium's settings screen. */
public final class FlatButton {
    public enum Style { NORMAL, PRIMARY, DANGER, LINK }

    private final int x;
    private final int y;
    private final int width;
    private final int height;
    private final Component label;
    private final Style style;
    private final Runnable action;
    private BooleanSupplier enabled = () -> true;

    public FlatButton(int x, int y, int width, int height, Component label, Style style, Runnable action) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.label = label;
        this.style = style;
        this.action = action;
    }

    public FlatButton enabledWhen(BooleanSupplier enabled) {
        this.enabled = enabled;
        return this;
    }

    public boolean enabled() {
        return enabled.getAsBoolean();
    }

    public Runnable action() {
        return action;
    }

    public Component label() {
        return label;
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public boolean contains(double mx, double my) {
        return mx >= x && mx < x + width && my >= y && my < y + height;
    }

    public void draw(Draw d) {
        boolean on = enabled();
        boolean hover = on && contains(d.mouseX, d.mouseY);
        int textY = y + (height - d.font.lineHeight) / 2 + 1;
        if (style == Style.LINK) {
            d.centered(label, x + width / 2, textY, hover ? Ui.TEXT : Ui.THEME);
            if (hover) d.fill(x + (width - d.font.width(label)) / 2, textY + d.font.lineHeight, x + (width + d.font.width(label)) / 2, textY + d.font.lineHeight + 1, Ui.TEXT);
            return;
        }
        d.fill(x, y, x + width, y + height, hover ? Ui.BUTTON_HOVER : Ui.BUTTON);
        int color = !on ? Ui.TEXT_DIM : style == Style.DANGER ? Ui.DANGER : style == Style.PRIMARY ? Ui.THEME_LIGHT : Ui.TEXT;
        d.centered(d.fit(label.getString(), width - 8), x + width / 2, textY, color);
        if (style == Style.PRIMARY && on) d.fill(x, y + height - 1, x + width, y + height, Ui.THEME);
        if (style == Style.DANGER && on) d.fill(x, y + height - 1, x + width, y + height, Ui.DANGER);
        if (hover) d.border(x, y, x + width, y + height, Ui.PANEL_BORDER);
    }
}
