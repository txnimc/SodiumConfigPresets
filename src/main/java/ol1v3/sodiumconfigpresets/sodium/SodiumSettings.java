package ol1v3.sodiumconfigpresets.sodium;

import java.util.List;
import java.util.Map;

/**
 * Reads and writes the options on the video settings screen. Values are Boolean, Integer or an enum constant's name;
 * ids look like {@code sodium:general.render_distance}. From 1.21.1 on these are official Sodium's options
 * ({@link ModernSettings}); on 1.20.1 the ones Sodium Options API's settings screen shows for Sodium 0.5 or Embeddium
 * ({@code LegacySettings}), named the same way where they are the same setting.
 */
public final class SodiumSettings {
    private SodiumSettings() {
    }

    public record OptionInfo(String id, String name, boolean hasImpact) {
    }

    public record PageInfo(String name, List<OptionInfo> options) {
    }

    public record ModInfo(String id, String name, int color, List<PageInfo> pages) {
    }

    /** Every option with a value, as the settings screen lays them out; pages without one are left out. */
    public static List<ModInfo> tree() {
        //? if >=1.21 {
        return ModernSettings.tree();
        //?} else {
        /*return LegacySettings.tree();
        *///?}
    }

    /** The value of every option the screen shows now (edits not applied yet included), by id. */
    public static Map<String, Object> current() {
        //? if >=1.21 {
        return ModernSettings.current();
        //?} else {
        /*return LegacySettings.current();
        *///?}
    }

    /** Whether each option is rated for performance impact by its mod, by id. */
    public static Map<String, Boolean> impacts() {
        //? if >=1.21 {
        return ModernSettings.impacts();
        //?} else {
        /*return LegacySettings.impacts();
        *///?}
    }

    /** Sets the options named in {@code values} and applies them like the screen's Apply button (which also applies
     * any other edit that was pending). Options that no longer exist and values an option does not know are skipped. */
    public static void apply(Map<String, Object> values) {
        //? if >=1.21 {
        ModernSettings.apply(values);
        //?} else {
        /*LegacySettings.apply(values);
        *///?}
    }

    /** Changes the options named in {@code values} the way the screen's controls do: shown, not applied yet. */
    public static void edit(Map<String, Object> values) {
        //? if >=1.21 {
        ModernSettings.edit(values);
        //?} else {
        /*LegacySettings.edit(values);
        *///?}
    }

    /** Drops edits not applied yet: every option shows the value in effect again. */
    public static void discardEdits() {
        //? if >=1.21 {
        ModernSettings.discardEdits();
        //?} else {
        /*LegacySettings.discardEdits();
        *///?}
    }
}
