package ol1v3.sodiumconfigpresets.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import ol1v3.sodiumconfigpresets.SodiumConfigPresets;

/** Small things that differ between Minecraft versions, and the colours the mod draws with (Sodium's screen palette). */
public final class Ui {
    public static final int TEXT = 0xFFFFFFFF;
    public static final int TEXT_DIM = 0xFFAAAAAA;
    public static final int THEME = 0xFF94E4D3;
    public static final int THEME_LIGHT = 0xFFCCFDEE;
    public static final int PANEL = 0xF0101214;
    public static final int PANEL_BORDER = 0x8000FFEE;
    public static final int BUTTON = 0x90000000;
    public static final int BUTTON_HOVER = 0xE0000000;
    public static final int HIGHLIGHT = 0x28FFFFFF;
    public static final int DANGER = 0xFFFF6B6B;
    public static final int DANGER_FILL = 0xB8B3261E;

    private Ui() {
    }

    public static void setScreen(Screen screen) {
        //? if >=26.3 {
        Minecraft.getInstance().gui.setScreen(screen);
        //?} else {
        /*Minecraft.getInstance().setScreen(screen);
        *///?}
    }

    public static Screen screen() {
        //? if >=26.3 {
        return Minecraft.getInstance().gui.screen();
        //?} else {
        /*return Minecraft.getInstance().screen;
        *///?}
    }

    /**
     * Whether a mouse button number is the left button. The number is not the same everywhere: 0 up to Minecraft
     * 26.3, 1 since 26.4, so it is never compared with a number written here.
     */
    public static boolean leftButton(int button) {
        return button == InputConstants.MOUSE_BUTTON_LEFT;
    }

    public static boolean rightButton(int button) {
        return button == InputConstants.MOUSE_BUTTON_RIGHT;
    }

    public static boolean shiftDown() {
        //? if >=1.21.9 {
        return Minecraft.getInstance().hasShiftDown();
        //?} else {
        /*return Screen.hasShiftDown();
        *///?}
    }

    public static void clickSound() {
        //? if >=26.3 {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
        //?} else {
        /*Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        *///?}
    }

    /** Text from the language file, with the English text as fallback (Fabric without Fabric API loads no mod lang files). */
    public static Component text(String key, String english, Object... args) {
        return Component.translatableWithFallback(SodiumConfigPresets.MOD_ID + "." + key, english, args);
    }
}
