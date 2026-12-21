package ol1v3.sodiumconfigpresets.gui;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import ol1v3.sodiumconfigpresets.Presets;
import ol1v3.sodiumconfigpresets.iris.IrisBridge;
import ol1v3.sodiumconfigpresets.preset.Preset;

/** Asks for a preset's name: "Save new settings preset", or "Rename preset". Enter saves, Escape cancels. */
public final class NameDialog extends FlatScreen {
    private static final int WIDTH = 250;
    private static final int PAD = 12;

    private final Consumer<String> onSave;
    private final Component body;
    /** The preset being renamed, or null when a new one is saved. */
    private final Preset renaming;
    private EditBox field;
    private String typed = "";
    private int panelX, panelY, panelHeight, fieldY;
    private List<FormattedCharSequence> bodyLines = List.of();

    public NameDialog(Screen parent, Consumer<String> onSave) {
        super(parent, Ui.text("save_new.title", "Save New Settings Preset"));
        this.onSave = onSave;
        this.renaming = null;
        this.body = IrisBridge.present()
            ? Ui.text("save_new.body.shaders", "Saves your performance settings and shader pack settings, so you can switch back to them with one click.")
            : Ui.text("save_new.body", "Saves your performance settings, so you can switch back to them with one click.");
    }

    /** Renames a preset: the field starts with its name, and a name another preset has is refused. */
    public NameDialog(Screen parent, Preset renaming, Consumer<String> onSave) {
        super(parent, Ui.text("rename.title", "Rename Preset"));
        this.onSave = onSave;
        this.renaming = renaming;
        this.body = Ui.text("rename.body", "A new name for the %s preset. Its settings stay as they are.", renaming.name());
        this.typed = renaming.name();
    }

    /** When renaming: another preset already has the typed name. */
    private boolean taken() {
        if (renaming == null || name().isEmpty()) return false;
        Preset other = Presets.store().byName(name());
        return other != null && !other.name().equalsIgnoreCase(renaming.name());
    }

    public void setName(String name) {
        typed = name;
        if (field != null) field.setValue(name);
    }

    public String name() {
        return (field != null ? field.getValue() : typed).trim();
    }

    private boolean valid() {
        return !name().isEmpty() && !taken();
    }

    /** Saves under the typed name, as the Save button does. */
    public void save() {
        if (!valid()) return;
        String name = name();
        close();
        onSave.accept(name);
    }

    @Override
    protected void layout() {
        if (field != null) typed = field.getValue();
        bodyLines = font.split(body, WIDTH - PAD * 2);
        int textHeight = font.lineHeight + 8 + bodyLines.size() * (font.lineHeight + 2);
        panelHeight = PAD + textHeight + 8 + 20 + 14 + 8 + 20 + (renaming == null ? 8 + 12 : 0) + PAD;
        panelX = (width - WIDTH) / 2;
        panelY = (height - panelHeight) / 2;
        fieldY = panelY + PAD + textHeight + 8;

        field = new EditBox(font, panelX + PAD + 5, fieldY + 6, WIDTH - PAD * 2 - 10, 12, title);
        field.setBordered(false);
        field.setMaxLength(24);
        field.setValue(typed);
        field.setHint(Ui.text("save_new.hint", "Preset name"));
        addRenderableWidget(field);
        setInitialFocus(field);

        int buttonY = fieldY + 20 + 14 + 8;
        int w = (WIDTH - PAD * 2 - 6) / 2;
        Component save = renaming == null ? Ui.text("save", "Save") : Ui.text("rename", "Rename");
        buttons.add(new FlatButton(panelX + PAD, buttonY, w, 20, save, FlatButton.Style.PRIMARY, this::save).enabledWhen(this::valid));
        buttons.add(new FlatButton(panelX + PAD + w + 6, buttonY, w, 20, Component.translatable("gui.cancel"), FlatButton.Style.NORMAL, this::close));
        if (renaming == null) {
            buttons.add(new FlatButton(panelX + PAD, buttonY + 20 + 8, WIDTH - PAD * 2, 12, Ui.text("choose_saved", "Choose which settings get saved..."),
                FlatButton.Style.LINK, () -> Ui.setScreen(new SavedSettingsScreen(this))));
        }
    }

    @Override
    protected void draw(Draw d) {
        d.fill(panelX, panelY, panelX + WIDTH, panelY + panelHeight, Ui.PANEL);
        d.border(panelX, panelY, panelX + WIDTH, panelY + panelHeight, Ui.PANEL_BORDER);
        int centerX = panelX + WIDTH / 2;
        d.centered(title, centerX, panelY + PAD, Ui.THEME_LIGHT);
        d.centeredLines(bodyLines, centerX, panelY + PAD + font.lineHeight + 8, Ui.TEXT_DIM);
        d.fill(panelX + PAD, fieldY, panelX + WIDTH - PAD, fieldY + 20, 0xFF000000);
        d.border(panelX + PAD, fieldY, panelX + WIDTH - PAD, fieldY + 20, field != null && field.isFocused() ? Ui.THEME : 0xFF555555);
        String name = name();
        if (taken()) {
            d.centered(Ui.text("rename.taken", "Another preset already has this name"), centerX, fieldY + 24, Ui.DANGER);
        } else if (renaming == null && !name.isEmpty() && Presets.store().byName(name) != null) {
            d.centered(Ui.text("save_new.replaces", "Replaces the preset that already has this name"), centerX, fieldY + 24, 0xFFFFC857);
        }
    }

    @Override
    protected boolean key(int key) {
        if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
            save();
            return true;
        }
        return false;
    }
}
