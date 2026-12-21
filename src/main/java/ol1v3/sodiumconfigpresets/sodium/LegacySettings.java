package ol1v3.sodiumconfigpresets.sodium;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import me.jellysquid.mods.sodium.client.gui.SodiumOptionsGUI;
import me.jellysquid.mods.sodium.client.gui.options.Option;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import ol1v3.sodiumconfigpresets.SodiumConfigPresets;
import ol1v3.sodiumconfigpresets.gui.FlatScreen;
import toni.sodiumoptionsapi.gui.config.ConfigScreen;
import toni.sodiumoptionsapi.gui.config.ConfigScreens;

/**
 * {@link SodiumSettings} on Minecraft 1.20.1: the options Sodium Options API's settings screen shows for Sodium 0.5
 * or Embeddium (and every mod that adds a page there). Those options have no ids of their own, so one is made from
 * the mod, the page and the option's name: {@code sodium:general.render_distance} for "options.renderDistance" on
 * Sodium's General page, the same id the setting has in newer Sodium.
 *
 * <p>The options belong to a screen. While that screen (or one of this mod's dialogs over it) is open, its options are
 * the ones read and changed, so what the player sees and what presets see is the same. Otherwise a settings screen is
 * built without being shown, which reads the values in effect.
 */
public final class LegacySettings {
    private static ConfigScreen open;

    private LegacySettings() {
    }

    /** The settings screen being shown: called by the preset bar each time the screen lays its list out. */
    public static void use(ConfigScreen screen) {
        open = screen;
    }

    private record Named(String id, ConfigScreen.Entry entry) {
    }

    private static ConfigScreen screen() {
        Screen shown = Minecraft.getInstance().screen;
        if (shown instanceof ConfigScreen config) return open = config;
        if (open != null && shown instanceof FlatScreen) return open;
        open = null;
        try {
            //? fabric {
            Screen built = ConfigScreens.replace(SodiumOptionsGUI.createScreen(null));
            //?} else {
            /*Screen built = ConfigScreens.replace(new SodiumOptionsGUI(null));
            *///?}
            return built instanceof ConfigScreen config ? config : null;
        } catch (RuntimeException | LinkageError e) {
            SodiumConfigPresets.LOG.warn("Could not read the video settings: {}", e.toString());
            return null;
        }
    }

    private static List<Named> named(ConfigScreen screen) {
        List<Named> named = new ArrayList<>();
        if (screen == null) return named;
        Map<String, Integer> seen = new HashMap<>();
        for (ConfigScreen.Entry entry : screen.entries()) {
            String id = entry.modId() + ":" + pageSlug(entry.page()) + "." + slug(entry.option().getName());
            int count = seen.merge(id, 1, Integer::sum);
            named.add(new Named(count == 1 ? id : id + "_" + count, entry));
        }
        return named;
    }

    private static String pageSlug(Component page) {
        String slug = slug(page);
        // Sodium's first page is named after the vanilla "General" statistics tab
        return slug.equals("general_button") ? "general" : slug;
    }

    /** The last meaningful part of a translation key, in snake case; the words of a literal name otherwise. */
    static String slug(Component name) {
        String text;
        if (name.getContents() instanceof TranslatableContents translatable) {
            String[] parts = translatable.getKey().split("\\.");
            text = parts[parts.length - 1];
            if ((text.equals("name") || text.equals("title")) && parts.length > 1) text = parts[parts.length - 2];
            text = text.replaceAll("([a-z0-9])([A-Z])", "$1_$2");
        } else {
            text = name.getString();
        }
        String slug = text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
        return slug.isEmpty() ? "option" : slug;
    }

    private static Object value(Option<?> option) {
        Object value;
        try {
            value = option.getValue();
        } catch (RuntimeException e) {
            return null;
        }
        if (value instanceof Boolean || value instanceof Integer) return value;
        if (value instanceof Enum<?> e) return e.name();
        return null;
    }

    public static List<SodiumSettings.ModInfo> tree() {
        Map<String, SodiumSettings.ModInfo> mods = new LinkedHashMap<>();
        Map<String, Map<String, List<SodiumSettings.OptionInfo>>> pages = new LinkedHashMap<>();
        for (Named n : named(screen())) {
            ConfigScreen.Entry e = n.entry();
            if (value(e.option()) == null) continue;
            mods.putIfAbsent(e.modId(), new SodiumSettings.ModInfo(e.modId(), e.modName(), e.color(), new ArrayList<>()));
            pages.computeIfAbsent(e.modId(), id -> new LinkedHashMap<>())
                .computeIfAbsent(e.page().getString(), page -> new ArrayList<>())
                .add(new SodiumSettings.OptionInfo(n.id(), e.option().getName().getString(), e.option().getImpact() != null));
        }
        List<SodiumSettings.ModInfo> tree = new ArrayList<>();
        mods.forEach((id, mod) -> {
            pages.get(id).forEach((page, options) -> mod.pages().add(new SodiumSettings.PageInfo(page, options)));
            tree.add(mod);
        });
        return tree;
    }

    /**
     * Greyed out options are left out: their value is set by something else (Iris takes the shadow distance from the
     * shader pack), so it is not one of the player's settings and changes on its own.
     */
    public static Map<String, Object> current() {
        Map<String, Object> values = new LinkedHashMap<>();
        for (Named n : named(screen())) {
            if (!n.entry().option().isAvailable()) continue;
            Object value = value(n.entry().option());
            if (value != null) values.put(n.id(), value);
        }
        return values;
    }

    public static Map<String, Boolean> impacts() {
        Map<String, Boolean> impacts = new LinkedHashMap<>();
        for (Named n : named(screen())) impacts.put(n.id(), n.entry().option().getImpact() != null);
        return impacts;
    }

    public static void apply(Map<String, Object> values) {
        ConfigScreen screen = screen();
        if (screen == null) return;
        edit(screen, values);
        screen.applyChanges();
    }

    public static void edit(Map<String, Object> values) {
        edit(screen(), values);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void edit(ConfigScreen screen, Map<String, Object> values) {
        for (Named n : named(screen)) {
            Object want = values.get(n.id());
            if (want == null) continue;
            Option option = n.entry().option();
            try {
                Object now = option.getValue();
                Object next = null;
                if (now instanceof Boolean && want instanceof Boolean) next = want;
                else if (now instanceof Integer && want instanceof Number number) next = number.intValue();
                else if (now instanceof Enum<?> e && want instanceof String s) next = Enum.valueOf((Class) e.getDeclaringClass(), s);
                if (next != null && !Objects.equals(now, next) && option.isAvailable()) option.setValue(next);
            } catch (RuntimeException e) {
                SodiumConfigPresets.LOG.warn("Could not set {} to {}: {}", n.id(), want, e.toString());
            }
        }
    }

    public static void discardEdits() {
        for (Named n : named(screen())) n.entry().option().reset();
    }
}
