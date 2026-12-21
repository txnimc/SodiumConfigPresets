package ol1v3.sodiumconfigpresets.sodium;

import net.minecraft.client.gui.GuiGraphics;
import ol1v3.sodiumconfigpresets.SodiumConfigPresets;
import ol1v3.sodiumconfigpresets.gui.PresetBar;
import toni.sodiumoptionsapi.gui.config.ConfigScreen;
import toni.sodiumoptionsapi.gui.config.ConfigScreens;
import toni.sodiumoptionsapi.gui.config.HeadingAddon;

/**
 * Minecraft 1.20.1: puts the preset bar on the "Sodium" heading of Sodium Options API's settings screen (which shows
 * Sodium 0.5's or Embeddium's options in the layout of newer Sodium), through that mod's heading addons.
 */
public final class LegacyScreen implements HeadingAddon {
    private static PresetBar bar;

    private LegacyScreen() {
    }

    public static void register() {
        try {
            ConfigScreens.addHeadingAddon(new LegacyScreen());
        } catch (LinkageError e) {
            SodiumConfigPresets.LOG.warn("Sodium Options API 2.2.0 or newer is needed for the preset buttons: {}", e.toString());
        }
    }

    /** The bar on the settings screen laid out last; null before one was shown. */
    public static PresetBar bar() {
        return bar;
    }

    @Override
    public Part create(ConfigScreen screen, String modId, Layout layout) {
        if (!modId.equals("sodium")) return null;
        LegacySettings.use(screen);
        int color = 0xFFCCFDEE;
        for (ConfigScreen.Entry entry : screen.entries()) {
            if (entry.modId().equals(modId)) {
                color = entry.color();
                break;
            }
        }
        PresetBar created = new PresetBar(screen, layout.scroll(), layout.x(), layout.y(), layout.width(), layout.headingHeight(),
            layout.clipTop(), layout.clipBottom(), color);
        bar = created;
        return new Part() {
            @Override
            public int height() {
                return created.rowsHeight();
            }

            @Override
            public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
                created.render(g, mouseX, mouseY, delta);
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int button) {
                return created.mouseClicked(mouseX, mouseY, button);
            }

            @Override
            public boolean isMouseOver(double mouseX, double mouseY) {
                return created.isMouseOver(mouseX, mouseY);
            }

            @Override
            public void setFocused(boolean focused) {
            }

            @Override
            public boolean isFocused() {
                return false;
            }
        };
    }
}
