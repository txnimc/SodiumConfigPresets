package ol1v3.sodiumconfigpresets.gui;

import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ol1v3.sodiumconfigpresets.Presets;
import ol1v3.sodiumconfigpresets.iris.IrisBridge;
import ol1v3.sodiumconfigpresets.preset.Preset;

/** What a click on the plus, the minus or a preset button does. {@code screen} is Sodium's settings screen. */
public final class PresetActions {
    /** While true, preset buttons are shown as "delete me" and a click on one asks to delete it. */
    private static boolean deleteMode;

    private PresetActions() {
    }

    public static boolean deleteMode() {
        return deleteMode && !Presets.store().presets().isEmpty();
    }

    public static void setDeleteMode(boolean on) {
        deleteMode = on;
    }

    /** The plus: name a first preset, or ask whether to save into an existing one or a new one. */
    public static void plus(Screen screen) {
        deleteMode = false;
        Presets.reload();
        List<Preset> presets = Presets.store().presets();
        if (presets.isEmpty()) {
            Ui.setScreen(newPreset(screen));
            return;
        }
        Component existing = presets.size() == 1
            ? Ui.text("save.into_one", "Save Into \"%s\"", presets.get(0).name())
            : Ui.text("save.into_existing", "Save Into an Existing Preset");
        Ui.setScreen(new ChoiceDialog(screen,
            Ui.text("save.title", "Save Settings Preset"),
            Ui.text("save.body", "Save your current settings into a preset you already have, or as a new preset?"))
            .choice(existing, FlatButton.Style.NORMAL, () -> {
                if (presets.size() == 1) overwrite(screen, presets.get(0));
                else Ui.setScreen(pickExisting(screen));
            })
            .choice(Ui.text("save.new", "Save a New Preset"), FlatButton.Style.PRIMARY, () -> Ui.setScreen(newPreset(screen)))
            .cancel());
    }

    private static NameDialog newPreset(Screen screen) {
        return new NameDialog(screen, name -> {
            Presets.save(name);
            Ui.setScreen(screen);
        });
    }

    private static ChoiceDialog pickExisting(Screen screen) {
        ChoiceDialog dialog = new ChoiceDialog(screen,
            Ui.text("save.pick.title", "Save Into Which Preset?"),
            Ui.text("save.pick.body", "The preset you pick is replaced with your current settings."));
        for (Preset preset : Presets.store().presets()) {
            dialog.choice(Component.literal(preset.name()), FlatButton.Style.NORMAL, () -> overwrite(screen, preset));
        }
        return dialog.cancel();
    }

    private static void overwrite(Screen screen, Preset preset) {
        Presets.save(preset.name());
        Ui.setScreen(screen);
    }

    /** A right click on a preset button: asks for its new name. */
    public static void rename(Screen screen, Preset preset) {
        if (deleteMode()) return;
        Ui.setScreen(new NameDialog(screen, preset, name -> {
            Presets.rename(preset, name);
            Ui.setScreen(screen);
        }));
    }

    /** The gear: the screen where you choose which settings a preset holds. */
    public static void gear(Screen screen) {
        deleteMode = false;
        Ui.setScreen(new SavedSettingsScreen(screen));
    }

    /** The minus: turns delete mode on or off. */
    public static void minus() {
        deleteMode = !deleteMode;
    }

    /** A preset button. */
    public static void pick(Screen screen, Preset preset) {
        if (deleteMode()) {
            Ui.setScreen(new ChoiceDialog(screen,
                Ui.text("delete.title", "Delete Preset?"),
                Ui.text("delete.body", "The %s preset will be deleted. This can't be undone.", preset.name()))
                .choice(Ui.text("delete.confirm", "Delete"), FlatButton.Style.DANGER, () -> {
                    Presets.delete(preset);
                    deleteMode = false;
                    Ui.setScreen(screen);
                })
                .cancel());
            return;
        }
        if (Presets.isCurrent(preset)) return;
        if (!Presets.unsavedChanges()) {
            switchTo(screen, preset);
            return;
        }
        Ui.setScreen(new ChoiceDialog(screen,
            Ui.text("switch.title", "Overwrite Your Settings?"),
            Ui.text("switch.body", "You have unsaved changes. Switching to the %s preset will discard them.", preset.name()))
            .choice(Ui.text("switch.confirm", "Switch"), FlatButton.Style.PRIMARY, () -> switchTo(screen, preset))
            .cancel());
    }

    private static void switchTo(Screen screen, Preset preset) {
        IrisBridge.Result shaders = Presets.apply(preset);
        if (shaders == IrisBridge.Result.PACK_MISSING || shaders == IrisBridge.Result.FAILED) {
            String pack = preset.shaders() == null || preset.shaders().pack() == null ? "?" : preset.shaders().pack();
            Component body = shaders == IrisBridge.Result.PACK_MISSING
                ? Ui.text("pack_missing.body", "The %s preset uses the shader pack %s, which is not in your shaderpacks folder. Every other setting was applied.", preset.name(), pack)
                : Ui.text("pack_failed.body", "The shader pack of the %s preset could not be switched (see the log). Every other setting was applied.", preset.name());
            Ui.setScreen(new ChoiceDialog(screen, Ui.text("pack_missing.title", "Shader Pack Not Switched"), body)
                .choice(Component.translatable("gui.ok"), FlatButton.Style.PRIMARY, () -> { }));
            return;
        }
        // opening the screen again rebuilds its option list, so options the new settings enable or disable show it
        Ui.setScreen(screen);
    }
}
