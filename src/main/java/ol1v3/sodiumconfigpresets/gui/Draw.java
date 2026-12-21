package ol1v3.sodiumconfigpresets.gui;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

/**
 * The few drawing calls the mod needs, over the game's graphics object, so that the widgets and dialogs are written
 * once for every Minecraft version (the differences are renames in dev/renames.json and one block here).
 */
public final class Draw {
    private final GuiGraphicsExtractor g;
    public final int mouseX;
    public final int mouseY;
    public final Font font = Minecraft.getInstance().font;

    /** For playtests, which cannot move the real mouse: where the mod's widgets take the pointer to be, or null. */
    public static int[] pointer;

    public Draw(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        this.g = g;
        this.mouseX = pointer != null ? pointer[0] : mouseX;
        this.mouseY = pointer != null ? pointer[1] : mouseY;
    }

    public boolean hover(int x1, int y1, int x2, int y2) {
        return mouseX >= x1 && mouseX < x2 && mouseY >= y1 && mouseY < y2;
    }

    public void fill(int x1, int y1, int x2, int y2, int color) {
        g.fill(x1, y1, x2, y2, color);
    }

    public void border(int x1, int y1, int x2, int y2, int color) {
        g.fill(x1, y1, x2, y1 + 1, color);
        g.fill(x1, y2 - 1, x2, y2, color);
        g.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
        g.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
    }

    public void text(String text, int x, int y, int color) {
        g.text(font, text, x, y, color);
    }

    public void text(Component text, int x, int y, int color) {
        g.text(font, text, x, y, color);
    }

    public void centered(String text, int centerX, int y, int color) {
        g.text(font, text, centerX - font.width(text) / 2, y, color);
    }

    public void centered(Component text, int centerX, int y, int color) {
        g.text(font, text, centerX - font.width(text) / 2, y, color);
    }

    public List<FormattedCharSequence> wrap(FormattedText text, int width) {
        return font.split(text, width);
    }

    /** Draws wrapped lines centred on centerX and returns the y below the last one. */
    public int centeredLines(List<FormattedCharSequence> lines, int centerX, int y, int color) {
        for (FormattedCharSequence line : lines) {
            g.text(font, line, centerX - font.width(line) / 2, y, color);
            y += font.lineHeight + 2;
        }
        return y;
    }

    /** The text cut to fit the width, with an ellipsis when something was cut. */
    public String fit(String text, int width) {
        if (font.width(text) <= width) return text;
        String dots = "...";
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width(dots))).trim() + dots;
    }

    public void scissor(int x1, int y1, int x2, int y2) {
        g.enableScissor(x1, y1, x2, y2);
    }

    public void endScissor() {
        g.disableScissor();
    }

    /** A small pixel icon: each string is a row, `#` is a pixel. */
    public void icon(String[] rows, int x, int y, int color) {
        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            int c = 0;
            while (c < row.length()) {
                if (row.charAt(c) != '#') {
                    c++;
                    continue;
                }
                int start = c;
                while (c < row.length() && row.charAt(c) == '#') c++;
                g.fill(x + start, y + r, x + c, y + r + 1, color);
            }
        }
    }

    /** The gear icon, {@link GearIcon#SIZE} wide and high, drawn in the screen's own pixels so that it is smooth. */
    public void gear(int x, int y, int color) {
        int scale = (int) Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
        int rgb = color & 0xFFFFFF, opacity = color >>> 24;
        float f = 1f / scale;
        //? if >=26.1 {
        g.pose().pushMatrix();
        g.pose().scale(f, f);
        //?} else {
        /*g.pose().pushPose();
        g.pose().scale(f, f, 1f);
        *///?}
        int sx = x * scale, sy = y * scale;
        for (GearIcon.Run run : GearIcon.runs(scale)) {
            g.fill(sx + run.x1(), sy + run.y(), sx + run.x2(), sy + run.y() + 1, (opacity * run.alpha() / 255) << 24 | rgb);
        }
        //? if >=26.1 {
        g.pose().popMatrix();
        //?} else {
        /*g.pose().popPose();
        *///?}
    }

    /** Shows a tooltip at the mouse once this frame is drawn. */
    public void tooltip(Component text) {
        //? if >=26.1 {
        g.setTooltipForNextFrame(font, text, mouseX, mouseY);
        //?} else {
        /*Screen screen = Minecraft.getInstance().screen;
        if (screen == null) return;
        int x = mouseX, y = mouseY;
        screen.setTooltipForNextRenderPass(font.split(text, 200), (screenWidth, screenHeight, mx, my, width, height) ->
            net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner.INSTANCE.positionTooltip(screenWidth, screenHeight, x, y, width, height), true);
        *///?}
    }
}
