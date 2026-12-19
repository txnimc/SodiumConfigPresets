package ol1v3.sodiumconfigpresets.mixin.client;

import java.util.List;
import net.caffeinemc.mods.sodium.client.config.ConfigManager;
import net.caffeinemc.mods.sodium.client.gui.options.control.AbstractOptionList;
import net.caffeinemc.mods.sodium.client.gui.widgets.OptionListWidget;
import net.caffeinemc.mods.sodium.client.util.Dim2i;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import ol1v3.sodiumconfigpresets.SodiumConfigPresets;
import ol1v3.sodiumconfigpresets.gui.PresetBar;
import ol1v3.sodiumconfigpresets.gui.PresetBarHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Puts the preset bar into the option list of Sodium's settings screen. Sodium lays the list out top to bottom in
 * renderAllPages, adding to a running height: right after the first heading (always Sodium's own) the bar is added
 * as a child of the list, and the running height grows by the room the preset buttons need.
 *
 * <p>Nothing here is required: if a Sodium update changes that method, the hook is skipped (or steps aside when what
 * it sees is not what it expects) and the settings screen works as if this mod were not there.
 */
@Mixin(value = OptionListWidget.class, remap = false)
public abstract class OptionListWidgetMixin extends AbstractOptionList implements PresetBarHolder {
    @Shadow(remap = false)
    private int entryHeight;

    @Unique
    private boolean sodium_config_presets$first;
    @Unique
    private PresetBar sodium_config_presets$bar;
    @Unique
    private static boolean sodium_config_presets$warned;

    private OptionListWidgetMixin(Dim2i dim) {
        super(dim);
    }

    @Override
    public PresetBar sodium_config_presets$bar() {
        return sodium_config_presets$bar;
    }

    @Inject(method = "renderAllPages", at = @At("HEAD"), remap = false, require = 0)
    private void sodium_config_presets$start(Screen screen, int x, int y, int width, CallbackInfoReturnable<Integer> cir) {
        sodium_config_presets$first = true;
        sodium_config_presets$bar = null;
    }

    /** The running height (the fourth int of the method), read right after the heading's own height was added. */
    @ModifyVariable(method = "renderAllPages",
        at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/config/structure/ModOptions;pages()Lcom/google/common/collect/ImmutableList;", ordinal = 1, remap = false),
        ordinal = 3, remap = false, require = 0)
    private int sodium_config_presets$afterHeading(int listHeight, Screen screen, int x, int y, int width) {
        if (!sodium_config_presets$first) return listHeight;
        sodium_config_presets$first = false;
        try {
            var mods = ConfigManager.CONFIG.getModOptions();
            if (listHeight != this.entryHeight || mods.isEmpty() || !"sodium".equals(mods.get(0).configId())) {
                if (!sodium_config_presets$warned) {
                    sodium_config_presets$warned = true;
                    SodiumConfigPresets.LOG.warn("Sodium's settings screen is laid out differently than expected: the preset buttons are not shown");
                }
                return listHeight;
            }
            PresetBar bar = new PresetBar(screen, this::getScrollAmount, x, y, width, this.entryHeight, this.getY(), this.getLimitY(),
                mods.get(0).theme().themeLighter);
            this.addRenderableChild(bar);
            // first in line for clicks: the heading under it covers the same spot
            @SuppressWarnings("unchecked")
            List<GuiEventListener> children = (List<GuiEventListener>) this.children();
            children.remove(bar);
            children.add(0, bar);
            sodium_config_presets$bar = bar;
            return listHeight + bar.rowsHeight();
        } catch (RuntimeException e) {
            SodiumConfigPresets.LOG.warn("Could not add the preset buttons to Sodium's settings screen", e);
            return listHeight;
        }
    }
}
