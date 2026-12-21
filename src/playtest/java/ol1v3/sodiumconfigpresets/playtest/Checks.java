package ol1v3.sodiumconfigpresets.playtest;

import static ol1v3.comparator.api.Checks.equal;
import static ol1v3.comparator.api.Checks.fail;
import static ol1v3.comparator.api.Checks.pass;
import static ol1v3.comparator.api.Checks.registerWithArgument;
import static ol1v3.comparator.api.Checks.result;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
//? if >=1.21 {
import net.caffeinemc.mods.sodium.client.config.ConfigManager;
import net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen;
import ol1v3.sodiumconfigpresets.gui.PresetBarHolder;
//?} else {
/*import toni.sodiumoptionsapi.gui.config.ConfigScreen;
*///?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.9 {
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
//?}
import ol1v3.comparator.api.CheckSet;
import ol1v3.comparator.api.Checks.Result;
import ol1v3.sodiumconfigpresets.Presets;
import ol1v3.sodiumconfigpresets.gui.ChoiceDialog;
import ol1v3.sodiumconfigpresets.gui.NameDialog;
import ol1v3.sodiumconfigpresets.gui.PresetActions;
import ol1v3.sodiumconfigpresets.gui.PresetBar;
import ol1v3.sodiumconfigpresets.gui.SavedSettingsScreen;
import ol1v3.sodiumconfigpresets.gui.Ui;
import ol1v3.sodiumconfigpresets.iris.IrisBridge;
import ol1v3.sodiumconfigpresets.preset.Preset;
import ol1v3.sodiumconfigpresets.sodium.SodiumSettings;

/**
 * This mod's playtest checks, run from a script with `java <name> [argument]` (dev/playtest/README.md). This source
 * set (src/playtest) is only part of dev runs: nothing here is in the release jar.
 *
 * <p>The buttons are clicked through the screen's own mouse handling, at the place they are drawn, so a check that
 * passes also shows the click reaches them past Sodium's widgets.
 */
public final class Checks implements CheckSet {
    @Override
    public void register() {
        // java clean  -> no presets, the default choice of saved settings, no delete mode
        ol1v3.comparator.api.Checks.register("clean", () -> {
            for (Preset preset : new ArrayList<>(Presets.store().presets())) Presets.delete(preset);
            Presets.store().rules().reset();
            Presets.store().saveRules();
            Presets.store().forgetStartupDefault();
            PresetActions.setDeleteMode(false);
            return equal("presets", List.of(), names());
        });

        // java open  -> Sodium's settings screen (on 1.20.1 Sodium Options API's), with the values that are in effect
        ol1v3.comparator.api.Checks.register("open", () -> {
            //? if >=1.21 {
            ConfigManager.CONFIG.resetAllOptionsFromBindings();
            Ui.setScreen(VideoSettingsScreen.createScreen(null));
            //?} else if fabric {
            /*Ui.setScreen(me.jellysquid.mods.sodium.client.gui.SodiumOptionsGUI.createScreen(null));
            *///?} else {
            /*Ui.setScreen(new me.jellysquid.mods.sodium.client.gui.SodiumOptionsGUI(null));
            *///?}
            return result(bar() != null, bar() == null ? "the preset bar is not in Sodium's option list" : "preset bar with " + names(bar()));
        });

        // java buttons low,high  -> the preset buttons on the open screen, in order ("none" for none)
        registerWithArgument("buttons", arg -> {
            PresetBar bar = bar();
            if (bar == null) return fail("no preset bar on the open screen");
            return equal("preset buttons", arg.trim().equals("none") ? List.of() : List.of(arg.trim().split("\\s*,\\s*")), names(bar));
        });

        // java click plus | minus | gear | <preset name>  -> a left click where that button is drawn
        registerWithArgument("click", arg -> {
            PresetBar bar = bar();
            if (bar == null) return fail("no preset bar on the open screen");
            String what = arg.trim();
            if (what.equals("gear")) {
                int[] at = bar.gearCenter();
                if (!bar.overGear(at[0], at[1])) return fail("no gear at " + at[0] + "," + at[1]);
                return mouseClick(at, "clicked the gear");
            }
            int index = what.equals("plus") ? 0 : what.equals("minus") ? 1 : 2 + names(bar).indexOf(what);
            if (index == 1 && names(bar).isEmpty()) return fail("no minus without presets");
            if (index < 0 || (index >= 2 && !names(bar).contains(what))) return fail("no button " + what + " in " + names(bar));
            int[] at = bar.center(index);
            if (!bar.isMouseOver(at[0], at[1])) return fail("the button " + what + " is not at " + at[0] + "," + at[1]);
            return mouseClick(at, "clicked " + what);
        });

        // java hover plus | minus | <preset name> | off  -> draws as if the pointer were on that button (for a screenshot)
        registerWithArgument("hover", arg -> {
            String what = arg.trim();
            if (what.equals("off")) {
                ol1v3.sodiumconfigpresets.gui.Draw.pointer = null;
                return pass("pointer released");
            }
            PresetBar bar = bar();
            if (bar == null) return fail("no preset bar on the open screen");
            if (what.equals("gear")) {
                int[] at = bar.gearCenter();
                ol1v3.sodiumconfigpresets.gui.Draw.pointer = at;
                return result(bar.overGear(at[0], at[1]), "pointer at " + at[0] + "," + at[1]);
            }
            int index = what.equals("plus") ? 0 : what.equals("minus") ? 1 : 2 + names(bar).indexOf(what);
            if (index < 0 || (index >= 2 && !names(bar).contains(what))) return fail("no button " + what + " in " + names(bar));
            int[] at = bar.center(index);
            ol1v3.sodiumconfigpresets.gui.Draw.pointer = at;
            boolean over = index == 0 ? bar.overPlus(at[0], at[1]) : index == 1 ? bar.overMinus(at[0], at[1]) : bar.slotAt(at[0], at[1]) != null;
            return result(over, "pointer at " + at[0] + "," + at[1] + (over ? "" : ": the button is not there"));
        });

        // java rclick <preset name>  -> a right click on that preset's button
        registerWithArgument("rclick", arg -> {
            PresetBar bar = bar();
            if (bar == null) return fail("no preset bar on the open screen");
            int index = names(bar).indexOf(arg.trim());
            if (index < 0) return fail("no button " + arg.trim() + " in " + names(bar));
            return mouseClick(bar.center(2 + index), RIGHT, "right clicked " + arg.trim());
        });

        // java gear yes | no  -> whether the gear is on the heading
        registerWithArgument("gear", arg -> {
            PresetBar bar = bar();
            if (bar == null) return fail("no preset bar on the open screen");
            int[] at = bar.gearCenter();
            return equal("gear shown", arg.trim().equals("yes"), bar.overGear(at[0], at[1]));
        });

        // java sidebar_entry no  -> whether the mod has an entry of its own in the list at the left of Sodium's screen
        registerWithArgument("sidebar_entry", arg -> {
            boolean has = false;
            //? if >=1.21 {
            for (var mod : ConfigManager.CONFIG.getModOptions()) {
                if (mod.configId().equals(ol1v3.sodiumconfigpresets.SodiumConfigPresets.MOD_ID)) has = true;
            }
            //?} else {
            /*for (var mod : SodiumSettings.tree()) {
                if (mod.id().equals(ol1v3.sodiumconfigpresets.SodiumConfigPresets.MOD_ID)) has = true;
            }
            *///?}
            return equal("own entry in Sodium's list", arg.trim().equals("yes"), has);
        });

        // java name_is low  -> what the name dialog's field holds
        registerWithArgument("name_is", arg -> {
            if (!(Ui.screen() instanceof NameDialog dialog)) return fail("the open screen is " + screenName());
            return equal("name field", arg.trim(), dialog.name());
        });

        // java can_save yes | no  -> whether the name dialog's Save / Rename button is enabled
        registerWithArgument("can_save", arg -> {
            if (!(Ui.screen() instanceof NameDialog dialog)) return fail("the open screen is " + screenName());
            return equal("save enabled", arg.trim().equals("yes"), dialog.buttons().get(0).enabled());
        });

        // java vanilla_click  -> the test's own mouse click, proven on a vanilla button: opens the game's options screen and
        // clicks "Video Settings..." the same way the preset buttons are clicked; Sodium's screen must open
        ol1v3.comparator.api.Checks.register("vanilla_click", () -> {
            Minecraft mc = Minecraft.getInstance();
            //? if >=26.1 <26.3 {
            /*Ui.setScreen(new net.minecraft.client.gui.screens.options.OptionsScreen(null, mc.options, true));
            *///?} else if >=1.21 {
            Ui.setScreen(new net.minecraft.client.gui.screens.options.OptionsScreen(null, mc.options));
            //?} else {
            /*Ui.setScreen(new net.minecraft.client.gui.screens.OptionsScreen(null, mc.options));
            *///?}
            for (GuiEventListener child : Ui.screen().children()) {
                if (child instanceof net.minecraft.client.gui.components.AbstractWidget w && w.getMessage().getString().toLowerCase(java.util.Locale.ROOT).contains("video")) {
                    Result clicked = mouseClick(new int[] {w.getX() + w.getWidth() / 2, w.getY() + w.getHeight() / 2}, "clicked " + w.getMessage().getString());
                    return result(onSettingsScreen(), clicked.detail());
                }
            }
            return fail("no video settings button on " + screenName());
        });

        // java settings_screen <label>  -> the video settings screen is open (Sodium's; on 1.20.1 Sodium Options API's)
        registerWithArgument("settings_screen", arg -> result(onSettingsScreen(), "screen is " + screenName()));

        // java dialog Overwrite Your Settings?  -> the open dialog's heading
        registerWithArgument("dialog", arg -> {
            if (!(Ui.screen() instanceof ChoiceDialog dialog)) return fail("the open screen is " + screenName());
            return equal("dialog heading", arg.trim(), dialog.heading().getString());
        });

        // java dialog_says Switching to the low preset  -> text the open dialog's body contains
        registerWithArgument("dialog_says", arg -> {
            if (!(Ui.screen() instanceof ChoiceDialog dialog)) return fail("the open screen is " + screenName());
            String body = dialog.body().getString();
            return result(body.contains(arg.trim()), "dialog body: " + body);
        });

        // java dialog_choices Save Into "low" | Save a New Preset | Cancel
        registerWithArgument("dialog_choices", arg -> {
            if (!(Ui.screen() instanceof ChoiceDialog dialog)) return fail("the open screen is " + screenName());
            List<String> labels = dialog.choices().stream().map(c -> c.label().getString()).toList();
            return equal("choices", List.of(arg.trim().split("\\s*\\|\\s*")), labels);
        });

        // java choose Switch  -> the dialog button with this label
        registerWithArgument("choose", arg -> {
            if (!(Ui.screen() instanceof ChoiceDialog dialog)) return fail("the open screen is " + screenName());
            for (int i = 0; i < dialog.choices().size(); i++) {
                if (dialog.choices().get(i).label().getString().equals(arg.trim())) return clickButton(dialog, arg.trim());
            }
            return fail("no choice " + arg.trim());
        });

        // java type low  -> a name into the "save new preset" dialog (shown, not saved yet)
        registerWithArgument("type", arg -> {
            if (!(Ui.screen() instanceof NameDialog dialog)) return fail("the open screen is " + screenName());
            dialog.setName(arg.trim());
            return equal("typed name", arg.trim(), dialog.name());
        });

        // java save_name  -> the dialog's Save button
        ol1v3.comparator.api.Checks.register("save_name", () -> {
            if (!(Ui.screen() instanceof NameDialog dialog)) return fail("the open screen is " + screenName());
            Result clicked = clickButton(dialog, dialog.buttons().get(0).label().getString());
            return result(clicked.pass(), clicked.detail() + ", presets " + names());
        });

        // java presets low,high  -> the presets on disk
        registerWithArgument("presets", arg -> {
            Presets.reload();
            return equal("presets", arg.trim().equals("none") ? List.of() : List.of(arg.trim().split("\\s*,\\s*")), names());
        });

        // java set sodium:general.render_distance 8  -> change an option and Apply
        registerWithArgument("set", arg -> {
            String[] w = arg.trim().split("\\s+", 2);
            SodiumSettings.discardEdits();
            SodiumSettings.apply(Map.of(w[0], parse(w[1])));
            Presets.changed();
            return equal(w[0], String.valueOf(parse(w[1])), String.valueOf(SodiumSettings.current().get(w[0])));
        });

        // java edit sodium:general.render_distance 8  -> change an option on the screen without applying it
        registerWithArgument("edit", arg -> {
            String[] w = arg.trim().split("\\s+", 2);
            SodiumSettings.edit(Map.of(w[0], parse(w[1])));
            Presets.changed();
            return equal(w[0], String.valueOf(parse(w[1])), String.valueOf(SodiumSettings.current().get(w[0])));
        });

        // java value sodium:general.render_distance 8  -> the value in effect (read back from the game)
        registerWithArgument("value", arg -> {
            String[] w = arg.trim().split("\\s+", 2);
            SodiumSettings.discardEdits();
            return equal(w[0], w[1], String.valueOf(SodiumSettings.current().get(w[0])));
        });

        // java active low | none  -> the preset the current settings are
        registerWithArgument("active", arg -> {
            Presets.changed();
            Preset active = Presets.active();
            String name = active == null ? "none" : active.name();
            if (name.equals(arg.trim())) return pass("active preset is " + name);
            Preset wanted = Presets.store().presets().stream().filter(p -> p.name().equals(arg.trim())).findFirst().orElse(null);
            if (wanted == null) return fail("active preset is " + name + ", expected " + arg.trim());
            // what keeps the expected preset from matching
            Map<String, Object> current = SodiumSettings.current();
            List<String> off = new ArrayList<>();
            wanted.options().forEach((id, value) -> {
                Object now = current.get(id);
                if (now != null && !String.valueOf(now).equals(String.valueOf(value))) off.add(id + " is " + now + " not " + value);
            });
            return fail("active preset is " + name + ", expected " + arg.trim() + "; differs: " + off + ", shaders now " + IrisBridge.current() + " saved " + wanted.shaders());
        });

        // java holds low sodium:general.render_distance 8  -> a value in a preset ("absent" when it is not saved, "present" for any value)
        registerWithArgument("holds", arg -> {
            String[] w = arg.trim().split("\\s+", 3);
            Preset preset = Presets.store().byName(w[0]);
            if (preset == null) return fail("no preset " + w[0]);
            Object value = preset.options().get(w[1]);
            if (w[2].equals("present")) return result(value != null, w[0] + " " + w[1] + " is " + (value == null ? "absent" : value));
            return equal(w[0] + " " + w[1], w[2], value == null ? "absent" : String.valueOf(value));
        });

        // java deleting true  -> delete mode
        registerWithArgument("deleting", arg -> equal("delete mode", Boolean.parseBoolean(arg.trim()), PresetActions.deleteMode()));

        // java editor  -> the "which settings get saved" screen, over the open screen
        ol1v3.comparator.api.Checks.register("editor", () -> {
            Ui.setScreen(new SavedSettingsScreen(Ui.screen()));
            return pass("opened over " + screenName());
        });

        // java editor_saved sodium:general.gui_scale false  -> whether the editor shows a setting as saved
        registerWithArgument("editor_saved", arg -> {
            if (!(Ui.screen() instanceof SavedSettingsScreen editor)) return fail("the open screen is " + screenName());
            String[] w = arg.trim().split("\\s+", 2);
            if (!editor.knows(w[0])) return fail("the editor has no row for " + w[0]);
            return equal(w[0] + " saved", Boolean.parseBoolean(w[1]), editor.isSaved(w[0]));
        });

        // java editor_set sodium:general.gui_scale true  -> tick or clear a setting
        registerWithArgument("editor_set", arg -> {
            if (!(Ui.screen() instanceof SavedSettingsScreen editor)) return fail("the open screen is " + screenName());
            String[] w = arg.trim().split("\\s+", 2);
            if (!editor.knows(w[0])) return fail("the editor has no row for " + w[0]);
            editor.set(w[0], Boolean.parseBoolean(w[1]));
            return equal(w[0] + " saved", Boolean.parseBoolean(w[1]), editor.isSaved(w[0]));
        });

        // java gpu  -> the graphics card and its group (always passes; the log shows what this computer is)
        ol1v3.comparator.api.Checks.register("gpu", () -> {
            ol1v3.sodiumconfigpresets.Gpu gpu = ol1v3.sodiumconfigpresets.Gpu.current();
            return result(!gpu.name().isEmpty(), gpu.name() + " / " + gpu.vendor() + (gpu.integrated() ? " (integrated)" : "") + ": " + gpu.tier().key());
        });

        // java dropdown Quality  -> clicks the "default for" dropdown of a preset in the editor
        registerWithArgument("dropdown", arg -> {
            if (!(Ui.screen() instanceof SavedSettingsScreen editor)) return fail("the open screen is " + screenName());
            int[] box = editor.dropdownBox(arg.trim());
            if (box == null) return fail("no dropdown for " + arg.trim() + " in view");
            Result clicked = mouseClick(new int[] {(box[0] + box[2]) / 2, (box[1] + box[3]) / 2}, "clicked the dropdown of " + arg.trim());
            return result(arg.trim().equals(editor.openDropdown()), clicked.detail() + ", open: " + editor.openDropdown());
        });

        // java dropdown_choose none | low | mid | high | mine  -> clicks a choice in the open dropdown (mine: this computer's group)
        registerWithArgument("dropdown_choose", arg -> {
            if (!(Ui.screen() instanceof SavedSettingsScreen editor)) return fail("the open screen is " + screenName());
            if (editor.openDropdown() == null) return fail("no dropdown is open");
            int[] at = editor.choiceCenter(tier(arg));
            if (at == null) return fail("no choice " + arg.trim());
            Result clicked = mouseClick(at, "clicked " + arg.trim());
            return result(editor.openDropdown() == null, clicked.detail());
        });

        // java default_is Quality mine  -> which graphics cards a preset is the default for (none | low | mid | high | mine)
        registerWithArgument("default_is", arg -> {
            String[] w = arg.trim().split("\\s+");
            Presets.reload();
            Preset preset = Presets.store().byName(w[0]);
            if (preset == null) return fail("no preset " + w[0]);
            ol1v3.sodiumconfigpresets.preset.GpuTier want = tier(w[1]);
            return equal(w[0] + " is the default for", want == null ? "none" : want.key(), preset.defaultFor() == null ? "none" : preset.defaultFor().key());
        });

        // java startup  -> as if the game had just started on a new computer: the default preset is applied on the next tick
        ol1v3.comparator.api.Checks.register("startup", () -> {
            Presets.store().forgetStartupDefault();
            ol1v3.sodiumconfigpresets.Startup.again();
            return pass("startup check runs on the next tick");
        });

        // java startup_again  -> as if the game had just started again on the same computer (nothing is applied)
        ol1v3.comparator.api.Checks.register("startup_again", () -> {
            ol1v3.sodiumconfigpresets.Startup.again();
            return pass("startup check runs on the next tick");
        });

        // java startup_applied Quality | none  -> the preset the startup check applied on this computer
        registerWithArgument("startup_applied", arg -> {
            String gpu = Presets.store().startupDefaultAppliedFor();
            boolean mine = ol1v3.sodiumconfigpresets.Gpu.current().renderer().equals(gpu);
            return equal("applied at startup", arg.trim().equals("none") ? "none" : "yes", mine ? "yes" : "none");
        });

        // java editor_done  -> the Done button
        ol1v3.comparator.api.Checks.register("editor_done", () -> {
            if (!(Ui.screen() instanceof SavedSettingsScreen editor)) return fail("the open screen is " + screenName());
            return clickButton(editor, "Done");
        });

        // java shaders ComplementaryReimagined_r5.6.1.zip | off | absent  -> the shader pack in use
        registerWithArgument("shaders", arg -> equal("shaders", arg.trim(), shaderState()));

        // java shader_option SHADOW_QUALITY 2  -> a pack setting as saved for the pack in use ("default" when unset)
        registerWithArgument("shader_option", arg -> {
            String[] w = arg.trim().split("\\s+", 2);
            Preset.Shaders now = IrisBridge.current();
            if (now == null || now.options() == null) return fail("no shader pack state");
            return equal(w[0], w[1], now.options().getOrDefault(w[0], "default"));
        });

        // java shader_option_set SHADOW_QUALITY 2  -> change a pack setting, as the pack's settings screen would
        registerWithArgument("shader_option_set", arg -> {
            String[] w = arg.trim().split("\\s+", 2);
            Preset.Shaders now = IrisBridge.current();
            if (now == null || now.pack() == null) return fail("no shader pack in use");
            Map<String, String> options = new TreeMap<>(now.options() == null ? Map.of() : now.options());
            options.put(w[0], w[1]);
            IrisBridge.Result r = IrisBridge.apply(new Preset.Shaders(null, now.pack(), options));
            Presets.changed();
            return equal("result", IrisBridge.Result.APPLIED, r);
        });

        // java shaders_set off | <pack file name>  -> switch the pack, as Iris's pack screen would
        registerWithArgument("shaders_set", arg -> {
            boolean off = arg.trim().equals("off");
            Preset.Shaders now = IrisBridge.current();
            if (now == null) return fail("no shader mod");
            IrisBridge.Result r = IrisBridge.apply(new Preset.Shaders(!off, off ? now.pack() : arg.trim(), null));
            Presets.changed();
            return result(r == IrisBridge.Result.APPLIED || r == IrisBridge.Result.UNCHANGED, "result " + r + ", shaders now " + shaderState());
        });

        // java preset_shaders low off  -> what a preset holds about shaders ("nothing", "off", or the pack name)
        registerWithArgument("preset_shaders", arg -> {
            String[] w = arg.trim().split("\\s+", 2);
            Preset preset = Presets.store().byName(w[0]);
            if (preset == null) return fail("no preset " + w[0]);
            Preset.Shaders s = preset.shaders();
            String held = s == null ? "nothing" : s.enabled() == null ? "settings of " + s.pack()
                : s.enabled() && s.pack() != null ? s.pack() : "off";
            return equal(w[0] + " shaders", w[1], held);
        });

        // java ghost_preset  -> a preset "ghost" that wants a shader pack which is not installed
        ol1v3.comparator.api.Checks.register("ghost_preset", () -> {
            Presets.store().save("ghost", Presets.captureOptions(), new Preset.Shaders(true, "NotInstalled.zip", null));
            Presets.changed();
            return result(Presets.store().byName("ghost") != null, "presets " + names());
        });

        // java preset_shader_option high SHADOW_QUALITY 2
        registerWithArgument("preset_shader_option", arg -> {
            String[] w = arg.trim().split("\\s+", 3);
            Preset preset = Presets.store().byName(w[0]);
            if (preset == null) return fail("no preset " + w[0]);
            Map<String, String> options = preset.shaders() == null ? null : preset.shaders().options();
            return equal(w[0] + " " + w[1], w[2], options == null ? "not saved" : options.getOrDefault(w[1], "default"));
        });
    }

    private static String shaderState() {
        Preset.Shaders now = IrisBridge.current();
        if (now == null) return "absent";
        return Boolean.TRUE.equals(now.enabled()) && now.pack() != null ? now.pack() : "off";
    }

    private static Object parse(String value) {
        if (value.equals("true") || value.equals("false")) return Boolean.parseBoolean(value);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return value;
        }
    }

    private static String screenName() {
        Screen screen = Ui.screen();
        return screen == null ? "no screen" : screen.getClass().getSimpleName();
    }

    private static List<String> names() {
        return Presets.store().presets().stream().map(Preset::name).toList();
    }

    private static List<String> names(PresetBar bar) {
        return bar.slots().stream().map(s -> s.preset().name()).toList();
    }

    /** The left mouse button's number on this Minecraft version (0 up to 26.3, 1 since). */
    private static final int LEFT = com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;
    private static final int RIGHT = com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;

    private static String name(Screen screen) {
        return screen == null ? "none" : screen.getClass().getSimpleName();
    }

    /** Clicks a dialog's button (by its label) where it is drawn. */
    private static Result clickButton(ol1v3.sodiumconfigpresets.gui.FlatScreen dialog, String label) {
        for (var button : dialog.buttons()) {
            if (button.label().getString().equals(label)) {
                return mouseClick(new int[] {button.x() + button.width() / 2, button.y() + button.height() / 2}, "clicked " + label);
            }
        }
        return fail("no button " + label + " on " + screenName());
    }

    /**
     * A left click the way a player's arrives: the mouse is moved to the GUI position, pressed and released through
     * the game's own mouse handler, so the button number and the path to the screen are the game's, not the test's.
     * The mouse is parked in a corner afterwards, so screenshots show no hover.
     */
    private static Result mouseClick(int[] at, String what) {
        return mouseClick(at, LEFT, what);
    }

    private static Result mouseClick(int[] at, int which, String what) {
        try {
            Minecraft mc = Minecraft.getInstance();
            var handler = mc.mouseHandler;
            //? if >=1.21.9 {
            long window = mc.getWindow().handle();
            //?} else {
            /*long window = mc.getWindow().getWindow();
            *///?}
            java.lang.reflect.Method move = null, button = null;
            for (var m : handler.getClass().getDeclaredMethods()) {
                if (m.getName().equals("onMove")) move = m;
                if (m.getName().equals("onButton") || m.getName().equals("onPress")) button = m;
            }
            if (move == null || button == null) return fail("the mouse handler has no onMove / onButton");
            move.setAccessible(true);
            button.setAccessible(true);
            moveMouse(move, handler, window, at[0], at[1]);
            //? if >=1.21.9 {
            button.invoke(handler, window, new MouseButtonInfo(which, 0), 1);
            button.invoke(handler, window, new MouseButtonInfo(which, 0), 0);
            //?} else {
            /*button.invoke(handler, window, which, 1, 0);
            button.invoke(handler, window, which, 0, 0);
            *///?}
            moveMouse(move, handler, window, 1, 1);
            return pass(what + " at " + at[0] + "," + at[1] + ", now " + screenName());
        } catch (ReflectiveOperationException e) {
            return fail(what + ": " + (e.getCause() != null ? e.getCause() : e));
        }
    }

    private static void moveMouse(java.lang.reflect.Method move, Object handler, long window, int x, int y) throws ReflectiveOperationException {
        var w = Minecraft.getInstance().getWindow();
        double px = (x + 0.5) * w.getScreenWidth() / w.getGuiScaledWidth();
        double py = (y + 0.5) * w.getScreenHeight() / w.getGuiScaledHeight();
        if (move.getParameterCount() == 5) move.invoke(handler, window, px, py, 0.0, 0.0);
        else move.invoke(handler, window, px, py);
    }

    private static ol1v3.sodiumconfigpresets.preset.GpuTier tier(String arg) {
        String a = arg.trim();
        if (a.equals("mine")) return ol1v3.sodiumconfigpresets.Gpu.current().tier();
        return ol1v3.sodiumconfigpresets.preset.GpuTier.byKey(a);
    }

    private static boolean onSettingsScreen() {
        //? if >=1.21 {
        return Ui.screen() instanceof VideoSettingsScreen;
        //?} else {
        /*return Ui.screen() instanceof ConfigScreen;
        *///?}
    }

    private static PresetBar bar() {
        Screen screen = Ui.screen();
        if (screen == null) return null;
        //? if >=1.21 {
        for (GuiEventListener child : screen.children()) {
            if (child instanceof PresetBarHolder holder) return holder.sodium_config_presets$bar();
        }
        return null;
        //?} else {
        /*return screen instanceof ConfigScreen ? ol1v3.sodiumconfigpresets.sodium.LegacyScreen.bar() : null;
        *///?}
    }
}
