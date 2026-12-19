package ol1v3.sodiumconfigpresets.gui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import ol1v3.sodiumconfigpresets.Presets;
import ol1v3.sodiumconfigpresets.iris.IrisBridge;
import ol1v3.sodiumconfigpresets.preset.SaveRules;
import ol1v3.sodiumconfigpresets.sodium.SodiumSettings;

/**
 * The editor for what a preset saves: every option on Sodium's screen, mod by mod and page by page, each with a
 * tick box, plus the two shader pack parts when Iris is installed. A click on a mod or page line ticks or clears
 * everything under it. Choices are kept as differences from the defaults and written when the screen closes.
 */
public final class SavedSettingsScreen extends FlatScreen {
    private static final int MOD = 0, PAGE = 1, OPTION = 2;
    private static final int PAD = 12;

    private record Row(int kind, String label, int color, List<String> ids) {
        int height() {
            return kind == MOD ? 20 : 16;
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private final Map<String, Boolean> impacts = new LinkedHashMap<>();
    private final SaveRules rules = Presets.store().rules();
    private final Component hint = Ui.text("saved.hint",
        "Ticked settings are stored in a preset and restored when you switch to it. Presets you already made keep what they hold until you save into them again.");
    private List<FormattedCharSequence> hintLines = List.of();
    private int panelX, panelY, panelWidth, panelHeight, listY, listHeight, contentHeight;
    private int scroll;

    public SavedSettingsScreen(Screen parent) {
        super(parent, Ui.text("saved.title", "Settings Saved in Presets"));
        if (IrisBridge.present()) {
            rows.add(new Row(MOD, Ui.text("saved.shaders", "Shader Pack").getString(), 0xFFF556E2, List.of(SaveRules.SHADER_PACK, SaveRules.SHADER_SETTINGS)));
            rows.add(new Row(OPTION, Ui.text("saved.shaders.pack", "Shaders on or off, and which pack").getString(), Ui.TEXT, List.of(SaveRules.SHADER_PACK)));
            rows.add(new Row(OPTION, Ui.text("saved.shaders.settings", "The pack's own settings").getString(), Ui.TEXT, List.of(SaveRules.SHADER_SETTINGS)));
            impacts.put(SaveRules.SHADER_PACK, false);
            impacts.put(SaveRules.SHADER_SETTINGS, false);
        }
        for (SodiumSettings.ModInfo mod : SodiumSettings.tree()) {
            List<String> modIds = new ArrayList<>();
            rows.add(new Row(MOD, mod.name(), mod.color() | 0xFF000000, modIds));
            for (SodiumSettings.PageInfo page : mod.pages()) {
                List<String> pageIds = new ArrayList<>();
                rows.add(new Row(PAGE, page.name(), mod.color() | 0xFF000000, pageIds));
                for (SodiumSettings.OptionInfo option : page.options()) {
                    rows.add(new Row(OPTION, option.name(), Ui.TEXT, List.of(option.id())));
                    impacts.put(option.id(), option.hasImpact());
                    pageIds.add(option.id());
                    modIds.add(option.id());
                }
            }
        }
    }

    public boolean isSaved(String id) {
        return rules.saved(id, impacts.getOrDefault(id, false));
    }

    public boolean knows(String id) {
        return impacts.containsKey(id);
    }

    /** Ticks or clears one setting. */
    public void set(String id, boolean saved) {
        rules.set(id, impacts.getOrDefault(id, false), saved);
    }

    private int savedCount(List<String> ids) {
        int n = 0;
        for (String id : ids) if (isSaved(id)) n++;
        return n;
    }

    private void toggle(Row row) {
        boolean all = savedCount(row.ids()) == row.ids().size();
        for (String id : row.ids()) set(id, !all);
    }

    public void resetToDefaults() {
        rules.reset();
    }

    @Override
    public void close() {
        Presets.store().saveRules();
        Presets.changed();
        super.close();
    }

    @Override
    protected void layout() {
        panelWidth = Math.min(340, width - 20);
        panelHeight = Math.min(height - 16, 420);
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;
        hintLines = font.split(hint, panelWidth - PAD * 2);
        listY = panelY + PAD + font.lineHeight + 6 + hintLines.size() * (font.lineHeight + 2) + 6;
        int buttonY = panelY + panelHeight - PAD - 20;
        listHeight = buttonY - 8 - listY;
        contentHeight = 0;
        for (Row row : rows) contentHeight += row.height();
        clampScroll();
        int w = (panelWidth - PAD * 2 - 6) / 2;
        buttons.add(new FlatButton(panelX + PAD, buttonY, w, 20, Ui.text("saved.reset", "Reset to Defaults"), FlatButton.Style.NORMAL, this::resetToDefaults));
        buttons.add(new FlatButton(panelX + PAD + w + 6, buttonY, w, 20, Component.translatable("gui.done"), FlatButton.Style.PRIMARY, this::close));
    }

    private void clampScroll() {
        scroll = Math.max(0, Math.min(scroll, contentHeight - listHeight));
    }

    @Override
    protected boolean scroll(double amount) {
        scroll -= (int) Math.round(amount * 24);
        clampScroll();
        return true;
    }

    @Override
    protected boolean click(double x, double y) {
        int left = panelX + PAD, right = panelX + panelWidth - PAD;
        if (x < left || x >= right || y < listY || y >= listY + listHeight) return false;
        int rowY = listY - scroll;
        for (Row row : rows) {
            if (y >= rowY && y < rowY + row.height()) {
                toggle(row);
                Ui.clickSound();
                return true;
            }
            rowY += row.height();
        }
        return false;
    }

    @Override
    protected void draw(Draw d) {
        d.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, Ui.PANEL);
        d.border(panelX, panelY, panelX + panelWidth, panelY + panelHeight, Ui.PANEL_BORDER);
        int centerX = panelX + panelWidth / 2;
        d.centered(title, centerX, panelY + PAD, Ui.THEME_LIGHT);
        d.centeredLines(hintLines, centerX, panelY + PAD + font.lineHeight + 6, Ui.TEXT_DIM);

        int left = panelX + PAD, right = panelX + panelWidth - PAD;
        boolean bar = contentHeight > listHeight;
        int rowRight = bar ? right - 6 : right;
        d.fill(left, listY, right, listY + listHeight, 0x50000000);
        d.scissor(left, listY, right, listY + listHeight);
        boolean inList = d.hover(left, listY, rowRight, listY + listHeight);
        int y = listY - scroll;
        for (Row row : rows) {
            int h = row.height();
            if (y + h > listY && y < listY + listHeight) drawRow(d, row, left, y, rowRight, inList && d.mouseY >= y && d.mouseY < y + h);
            y += h;
        }
        if (bar) {
            int thumb = Math.max(12, listHeight * listHeight / contentHeight);
            int travel = listHeight - thumb;
            int thumbY = listY + (contentHeight == listHeight ? 0 : travel * scroll / (contentHeight - listHeight));
            d.fill(right - 3, listY, right, listY + listHeight, 0x40000000);
            d.fill(right - 3, thumbY, right, thumbY + thumb, 0xFFAAAAAA);
        }
        d.endScissor();
    }

    private void drawRow(Draw d, Row row, int left, int y, int right, boolean hover) {
        int h = row.height();
        int saved = savedCount(row.ids());
        int textY = y + (h - d.font.lineHeight) / 2 + 1;
        if (row.kind() == MOD) {
            d.fill(left, y + 2, right, y + h, 0xB0000000);
            if (hover) d.fill(left, y + 2, right, y + h, Ui.HIGHLIGHT);
            textY = y + 2 + (h - 2 - d.font.lineHeight) / 2 + 1;
            d.text(d.fit(row.label(), right - left - 70), left + 6, textY, row.color());
            String count = saved + " / " + row.ids().size();
            d.text(count, right - 6 - d.font.width(count), textY, saved == 0 ? Ui.TEXT_DIM : Ui.TEXT);
        } else if (row.kind() == PAGE) {
            d.fill(left, y, right, y + h, 0x70000000);
            if (hover) d.fill(left, y, right, y + h, Ui.HIGHLIGHT);
            d.text(d.fit(row.label(), right - left - 70), left + 12, textY, row.color());
            String count = saved + " / " + row.ids().size();
            d.text(count, right - 6 - d.font.width(count), textY, Ui.TEXT_DIM);
        } else {
            if (hover) d.fill(left, y, right, y + h, Ui.HIGHLIGHT);
            boolean on = saved > 0;
            d.text(d.fit(row.label(), right - left - 44), left + 18, textY, on ? Ui.TEXT : Ui.TEXT_DIM);
            int box = 10, bx = right - 6 - box, by = y + (h - box) / 2;
            d.border(bx, by, bx + box, by + box, on ? Ui.THEME : 0xFF777777);
            if (on) d.fill(bx + 2, by + 2, bx + box - 2, by + box - 2, Ui.THEME);
        }
    }
}
