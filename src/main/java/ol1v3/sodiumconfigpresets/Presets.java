package ol1v3.sodiumconfigpresets;

import java.util.LinkedHashMap;
import java.util.Map;
import ol1v3.sodiumconfigpresets.iris.IrisBridge;
import ol1v3.sodiumconfigpresets.platform.Platform;
import ol1v3.sodiumconfigpresets.preset.Preset;
import ol1v3.sodiumconfigpresets.preset.PresetStore;
import ol1v3.sodiumconfigpresets.preset.SaveRules;
import ol1v3.sodiumconfigpresets.sodium.SodiumSettings;

/**
 * What the buttons do: save the current settings as a preset, find the preset the current settings are, switch to
 * one. Client only, and only reached from the Sodium screen.
 */
public final class Presets {
    private static PresetStore store;
    private static Preset active;
    private static long activeChecked;

    private Presets() {
    }

    public static synchronized PresetStore store() {
        if (store == null) {
            store = new PresetStore(Platform.get().configDir().resolve(SodiumConfigPresets.MOD_ID), SodiumConfigPresets.LOG::warn);
            store.load();
        }
        return store;
    }

    /** Reads the preset files again (they may have been edited or shipped by a pack update while the game ran). */
    public static void reload() {
        store().load();
        changed();
    }

    /** Forgets the cached "which preset is this", after anything that may have changed it. */
    public static void changed() {
        activeChecked = 0;
    }

    /** The values a new preset would hold: the options marked for saving, as the settings screen shows them now. */
    public static Map<String, Object> captureOptions() {
        SaveRules rules = store().rules();
        Map<String, Boolean> impacts = SodiumSettings.impacts();
        Map<String, Object> values = new LinkedHashMap<>();
        SodiumSettings.current().forEach((id, value) -> {
            if (rules.saved(id, impacts.getOrDefault(id, false))) values.put(id, value);
        });
        return values;
    }

    /** The shader part a new preset would hold; null when nothing about shaders is saved or there is no Iris. */
    public static Preset.Shaders captureShaders() {
        Preset.Shaders now = IrisBridge.current();
        if (now == null) return null;
        SaveRules rules = store().rules();
        boolean savePack = rules.saved(SaveRules.SHADER_PACK, false);
        boolean saveSettings = rules.saved(SaveRules.SHADER_SETTINGS, false);
        boolean on = Boolean.TRUE.equals(now.enabled()) && now.pack() != null;
        Map<String, String> settings = saveSettings && on ? now.options() : null;
        if (!savePack && settings == null) return null;
        return new Preset.Shaders(savePack ? now.enabled() : null, now.pack(), settings);
    }

    /** Saves the current settings under this name, replacing a preset that already has it. */
    public static Preset save(String name) {
        Preset preset = store().save(name, captureOptions(), captureShaders());
        changed();
        return preset;
    }

    /** Null when the name is empty or taken by another preset. */
    public static Preset rename(Preset preset, String name) {
        Preset renamed = store().rename(preset, name);
        changed();
        return renamed;
    }

    public static void delete(Preset preset) {
        store().delete(preset);
        changed();
    }

    /** The first preset whose settings are exactly the current ones, or null. Looked up at most a few times a second. */
    public static Preset active() {
        long now = System.currentTimeMillis();
        if (now - activeChecked > 250) {
            activeChecked = now;
            active = null;
            if (!store().presets().isEmpty()) {
                Map<String, Object> current = SodiumSettings.current();
                Preset.Shaders shaders = IrisBridge.current();
                for (Preset preset : store().presets()) {
                    if (preset.matches(current, shaders)) {
                        active = preset;
                        break;
                    }
                }
            }
        }
        return active;
    }

    /** True when the current settings are in no preset, so switching away would lose them. */
    public static boolean unsavedChanges() {
        changed();
        return active() == null;
    }

    public static boolean isCurrent(Preset preset) {
        return preset.matches(SodiumSettings.current(), IrisBridge.current());
    }

    /** Switches to a preset: the shader pack first (it decides which values some options allow), then the options. */
    public static IrisBridge.Result apply(Preset preset) {
        IrisBridge.Result shaders = IrisBridge.apply(preset.shaders());
        SodiumSettings.apply(preset.options());
        changed();
        SodiumConfigPresets.LOG.info("Switched to the {} preset ({} options, shaders: {})", preset.name(), preset.options().size(),
            shaders.name().toLowerCase(java.util.Locale.ROOT));
        return shaders;
    }
}
