package ol1v3.sodiumconfigpresets.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * A question with a heading, a line of explanation and a few answers. Every answer closes the dialog first, then
 * runs; Escape is the same as the last answer when that one does nothing (Cancel).
 */
public final class ChoiceDialog extends FlatScreen {
    public record Choice(Component label, FlatButton.Style style, Runnable action) {
    }

    private static final int WIDTH = 250;
    private static final int PAD = 12;
    private static final int BUTTON_HEIGHT = 20;

    private final Component heading;
    private final Component body;
    private final List<Choice> choices = new ArrayList<>();
    private int panelX, panelY, panelHeight;
    private List<FormattedCharSequence> bodyLines = List.of();

    public ChoiceDialog(Screen parent, Component heading, Component body) {
        super(parent, heading);
        this.heading = heading;
        this.body = body;
    }

    public ChoiceDialog choice(Component label, FlatButton.Style style, Runnable action) {
        choices.add(new Choice(label, style, action));
        return this;
    }

    /** An answer that only closes the dialog. */
    public ChoiceDialog cancel() {
        return choice(Component.translatable("gui.cancel"), FlatButton.Style.NORMAL, () -> { });
    }

    public List<Choice> choices() {
        return choices;
    }

    public Component heading() {
        return heading;
    }

    public Component body() {
        return body;
    }

    /** Runs the answer with this index, as a click on its button would (for tests and keyboard use). */
    public void choose(int index) {
        Choice choice = choices.get(index);
        close();
        choice.action().run();
    }

    @Override
    protected void layout() {
        bodyLines = font.split(body, WIDTH - PAD * 2);
        boolean stacked = choices.size() > 2;
        int textHeight = font.lineHeight + 8 + bodyLines.size() * (font.lineHeight + 2);
        int buttonsHeight = stacked ? choices.size() * (BUTTON_HEIGHT + 4) - 4 : BUTTON_HEIGHT;
        panelHeight = PAD + textHeight + 10 + buttonsHeight + PAD;
        panelX = (width - WIDTH) / 2;
        panelY = (height - panelHeight) / 2;
        int y = panelY + PAD + textHeight + 10;
        if (stacked) {
            for (int i = 0; i < choices.size(); i++) {
                int index = i;
                Choice c = choices.get(i);
                buttons.add(new FlatButton(panelX + PAD, y + i * (BUTTON_HEIGHT + 4), WIDTH - PAD * 2, BUTTON_HEIGHT, c.label(), c.style(), () -> choose(index)));
            }
        } else {
            int gap = 6;
            int w = (WIDTH - PAD * 2 - gap * (choices.size() - 1)) / Math.max(1, choices.size());
            for (int i = 0; i < choices.size(); i++) {
                int index = i;
                Choice c = choices.get(i);
                buttons.add(new FlatButton(panelX + PAD + i * (w + gap), y, w, BUTTON_HEIGHT, c.label(), c.style(), () -> choose(index)));
            }
        }
    }

    @Override
    protected void draw(Draw d) {
        d.fill(panelX, panelY, panelX + WIDTH, panelY + panelHeight, Ui.PANEL);
        d.border(panelX, panelY, panelX + WIDTH, panelY + panelHeight, Ui.PANEL_BORDER);
        int centerX = panelX + WIDTH / 2;
        d.centered(heading, centerX, panelY + PAD, Ui.THEME_LIGHT);
        d.centeredLines(bodyLines, centerX, panelY + PAD + font.lineHeight + 8, Ui.TEXT_DIM);
    }
}
