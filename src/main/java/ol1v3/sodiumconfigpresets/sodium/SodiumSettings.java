package ol1v3.sodiumconfigpresets.sodium;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import net.caffeinemc.mods.sodium.client.config.ConfigManager;
import net.caffeinemc.mods.sodium.client.config.structure.Config;
import net.caffeinemc.mods.sodium.client.config.structure.ModOptions;
import net.caffeinemc.mods.sodium.client.config.structure.Option;
import net.caffeinemc.mods.sodium.client.config.structure.OptionGroup;
import net.caffeinemc.mods.sodium.client.config.structure.Page;
import net.caffeinemc.mods.sodium.client.config.structure.StatefulOption;
import ol1v3.sodiumconfigpresets.SodiumConfigPresets;
import ol1v3.sodiumconfigpresets.mixin.client.OptionAccessor;

/**
 * Reads and writes the options on Sodium's settings screen: everything any mod registered through Sodium's config
 * API. Values are the ones the screen shows (edits not applied yet included), as Boolean, Integer or an enum
 * constant's name.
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

    private static boolean warned;

    /**
     * The option's id. Sodium keeps it in a private field, read through an accessor; on a Sodium where that field is
     * gone the accessor is not applied, and the option goes by its name instead, so the game still starts and presets
     * still work.
     */
    public static String id(Option option) {
        if (option instanceof OptionAccessor accessor) return accessor.sodium_config_presets$id().toString();
        if (!warned) {
            warned = true;
            SodiumConfigPresets.LOG.warn("This Sodium keeps its option ids somewhere else: presets go by the options' names");
        }
        return "name:" + option.getName().getString().toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
    }

    private static void each(BiConsumer<ModOptions, StatefulOption<?>> visitor) {
        Config config = ConfigManager.CONFIG;
        if (config == null) return;
        for (ModOptions mod : config.getModOptions()) {
            for (Page page : mod.pages()) {
                for (OptionGroup group : page.groups()) {
                    for (Option option : group.options()) {
                        if (option instanceof StatefulOption<?> stateful) visitor.accept(mod, stateful);
                    }
                }
            }
        }
    }

    /** Every option with a value, as the settings screen lays them out; pages without one are left out. */
    public static List<ModInfo> tree() {
        List<ModInfo> mods = new ArrayList<>();
        Config config = ConfigManager.CONFIG;
        if (config == null) return mods;
        for (ModOptions mod : config.getModOptions()) {
            List<PageInfo> pages = new ArrayList<>();
            for (Page page : mod.pages()) {
                List<OptionInfo> options = new ArrayList<>();
                for (OptionGroup group : page.groups()) {
                    for (Option option : group.options()) {
                        if (option instanceof StatefulOption<?> && value(option) != null) {
                            options.add(new OptionInfo(id(option), option.getName().getString(), option.getImpact() != null));
                        }
                    }
                }
                if (!options.isEmpty()) pages.add(new PageInfo(page.name().getString(), options));
            }
            if (!pages.isEmpty()) mods.add(new ModInfo(mod.configId(), mod.name(), mod.theme().theme, pages));
        }
        return mods;
    }

    private static Object value(Option option) {
        Object value;
        try {
            value = ((StatefulOption<?>) option).getValidatedValue();
        } catch (RuntimeException e) {
            return null;
        }
        if (value instanceof Boolean || value instanceof Integer) return value;
        if (value instanceof Enum<?> e) return e.name();
        return null;
    }

    /** The value of every option now, by id. */
    public static Map<String, Object> current() {
        Map<String, Object> values = new LinkedHashMap<>();
        each((mod, option) -> {
            Object value = value(option);
            if (value != null) values.put(id(option), value);
        });
        return values;
    }

    /** Whether each option is rated for performance impact by its mod, by id. */
    public static Map<String, Boolean> impacts() {
        Map<String, Boolean> impacts = new LinkedHashMap<>();
        each((mod, option) -> impacts.put(id(option), option.getImpact() != null));
        return impacts;
    }

    /**
     * Sets the options named in {@code values} and applies them like the screen's Apply button (which also applies
     * any other edit that was pending). Options that no longer exist and values an option does not know are skipped.
     */
    public static void apply(Map<String, Object> values) {
        Config config = ConfigManager.CONFIG;
        if (config == null) return;
        config.invalidateGlobalRebuildDependents();
        edit(values);
        config.applyAllOptions();
    }

    /** Changes the options named in {@code values} the way the screen's controls do: shown, not applied yet. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void edit(Map<String, Object> values) {
        each((mod, option) -> {
            Object want = values.get(id(option));
            if (want == null) return;
            try {
                Object now = option.getValidatedValue();
                Object next = null;
                if (now instanceof Boolean && want instanceof Boolean) next = want;
                else if (now instanceof Integer && want instanceof Number n) next = n.intValue();
                else if (now instanceof Enum<?> e && want instanceof String s) next = Enum.valueOf((Class) e.getDeclaringClass(), s);
                if (next != null && !Objects.equals(now, next)) ((StatefulOption) option).modifyValue(next);
            } catch (RuntimeException e) {
                SodiumConfigPresets.LOG.warn("Could not set {} to {}: {}", id(option), want, e.toString());
            }
        });
    }
}
