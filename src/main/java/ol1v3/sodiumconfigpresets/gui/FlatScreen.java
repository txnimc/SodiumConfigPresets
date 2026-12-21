package ol1v3.sodiumconfigpresets.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
//? if >=1.21.9 {
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//?}
//? if <26.1 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
*///?}

/**
 * Base of the mod's dialogs: a screen drawn over the screen it was opened from (which stays visible, dimmed, the
 * way the game's own popups do it), with flat buttons in the look of Sodium's settings screen. Subclasses only see
 * {@link #layout()}, {@link #draw(Draw)}, {@link #key(int)} and {@link #scroll(double)}: the Minecraft version
 * differences in drawing and input are all in this file.
 */
public abstract class FlatScreen extends Screen {
    protected final Screen parent;
    protected final List<FlatButton> buttons = new ArrayList<>();

    protected FlatScreen(Screen parent, Component title) {
        super(title);
        this.parent = parent;
    }

    /** Called when the screen opens or is resized: add buttons and widgets for the current width and height. */
    protected abstract void layout();

    /** Draws the dialog (the dimmed parent is already there; buttons and text fields are drawn after this). */
    protected abstract void draw(Draw d);

    /** A key was pressed; return true when it was used. */
    protected boolean key(int key) {
        return false;
    }

    /** The mouse wheel moved; return true when it was used. */
    protected boolean scroll(double amount) {
        return false;
    }

    /** A click that hit no button; return true when it was used. */
    protected boolean click(double x, double y) {
        return false;
    }

    /** The dialog's buttons, as laid out. */
    public List<FlatButton> buttons() {
        return List.copyOf(buttons);
    }

    /** Back to the screen this was opened from. */
    public void close() {
        Ui.setScreen(parent);
    }

    @Override
    public void onClose() {
        close();
    }

    @Override
    protected void init() {
        if (parent != null && (parent.width != width || parent.height != height)) {
            //? if >=26.1 {
            parent.resize(width, height);
            //?} else {
            /*parent.resize(minecraft, width, height);
            *///?}
        }
        buttons.clear();
        layout();
    }

    private void paint(Draw d) {
        draw(d);
        for (FlatButton button : buttons) button.draw(d);
    }

    private boolean pressed(double x, double y, int button) {
        if (!Ui.leftButton(button)) return false;
        for (FlatButton b : buttons) {
            if (b.contains(x, y)) {
                if (b.enabled()) {
                    Ui.clickSound();
                    b.action().run();
                }
                return true;
            }
        }
        return click(x, y);
    }

    //? if >=1.20.2 {
    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        return scroll(scrollY) || super.mouseScrolled(x, y, scrollX, scrollY);
    }
    //?} else {
    /*@Override
    public boolean mouseScrolled(double x, double y, double amount) {
        return scroll(amount) || super.mouseScrolled(x, y, amount);
    }
    *///?}

    //? if >=26.3 {
    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        if (parent != null) {
            extractBackgroundScreen(g, parent);
            g.nextStratum();
            extractTransparentBackground(g);
        } else {
            super.extractBackground(g);
        }
        paint(new Draw(g, g.mouseX(), g.mouseY()));
    }
    //?}

    //? if >=26.1 <26.3 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        if (parent != null) {
            parent.extractBackground(g, mouseX, mouseY, a);
            g.nextStratum();
            parent.extractRenderState(g, -1, -1, a);
            g.nextStratum();
            extractTransparentBackground(g);
        } else {
            super.extractBackground(g, mouseX, mouseY, a);
        }
        paint(new Draw(g, mouseX, mouseY));
    }
    *///?}

    //? if >=1.20.2 <26.1 {
    /*@Override
    public void renderBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        if (parent != null) {
            parent.render(g, -1, -1, a);
            g.flush();
            RenderSystem.clear(256, Minecraft.ON_OSX);
            renderTransparentBackground(g);
        } else {
            super.renderBackground(g, mouseX, mouseY, a);
        }
        paint(new Draw(g, mouseX, mouseY));
    }
    *///?}

    //? if <1.20.2 {
    /*// 1.20.1: a screen draws its own background, first thing in render
    @Override
    public void render(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        if (parent != null) {
            parent.render(g, -1, -1, a);
            g.flush();
            RenderSystem.clear(256, Minecraft.ON_OSX);
            g.fillGradient(0, 0, width, height, 0xC0101010, 0xD0101010);
        } else {
            renderBackground(g);
        }
        paint(new Draw(g, mouseX, mouseY));
        super.render(g, mouseX, mouseY, a);
    }
    *///?}

    //? if >=1.21.9 {
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return pressed(event.x(), event.y(), event.button()) || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return key(event.key()) || super.keyPressed(event);
    }
    //?} else {
    /*@Override
    public boolean mouseClicked(double x, double y, int button) {
        return pressed(x, y, button) || super.mouseClicked(x, y, button);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        return key(key) || super.keyPressed(key, scanCode, modifiers);
    }
    *///?}
}
