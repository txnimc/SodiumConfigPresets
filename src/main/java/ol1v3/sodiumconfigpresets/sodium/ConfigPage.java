package ol1v3.sodiumconfigpresets.sodium;

import net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.minecraft.resources.Identifier;
import ol1v3.sodiumconfigpresets.SodiumConfigPresets;
import ol1v3.sodiumconfigpresets.gui.SavedSettingsScreen;
import ol1v3.sodiumconfigpresets.gui.Ui;

/**
 * This mod's own entry in the list on Sodium's settings screen: one page, which opens the editor for which settings
 * a preset saves. Sodium finds this class through the {@code sodium:config_api_user} entrypoint (fabric.mod.json) or
 * mod property (neoforge.mods.toml).
 */
public final class ConfigPage implements ConfigEntryPoint {
    @Override
    public void registerConfigLate(ConfigBuilder builder) {
        builder.registerOwnModOptions()
            .setName("Config Presets")   // in Sodium's menu "Sodium" would be said twice
            .setNonTintedIcon(Identifier.fromNamespaceAndPath(SodiumConfigPresets.MOD_ID, "icon.png"))
            .setColorTheme(builder.createColorTheme().setBaseThemeRGB(0x97E060))
            .addPage(builder.createExternalPage()
                .setName(Ui.text("page.saved_settings", "Saved Settings"))
                .setScreenConsumer(parent -> Ui.setScreen(new SavedSettingsScreen(parent))));
    }
}
