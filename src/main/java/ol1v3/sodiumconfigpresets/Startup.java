package ol1v3.sodiumconfigpresets;

import net.minecraft.client.Minecraft;
import ol1v3.sodiumconfigpresets.preset.GpuTier;
import ol1v3.sodiumconfigpresets.preset.Preset;
import ol1v3.sodiumconfigpresets.preset.PresetStore;

/**
 * The default preset for the player's graphics card, applied once when the game has finished loading: the first
 * time it starts on a computer, and again when the graphics card changes. Never again after that, so the player's own
 * changes are kept. Which preset is the default for which cards is set in the saved settings screen.
 */
public final class Startup {
    private static boolean done;

    private Startup() {
    }

    /** Called every client tick (from a mixin) until the game has loaded. */
    public static void tick(Minecraft mc) {
        if (done) return;
        //? if >=26.4 {
        if (!mc.isGameLoadFinished()) return;
        //?} else {
        /*if (mc.getOverlay() != null) return;
        *///?}
        done = true;
        try {
            applyDefault();
        } catch (RuntimeException | LinkageError e) {
            SodiumConfigPresets.LOG.warn("Could not apply the default preset for this graphics card", e);
        }
    }

    /** Runs the startup check again on the next tick, as if the game had just started (playtests). */
    public static void again() {
        done = false;
    }

    static void applyDefault() {
        Gpu gpu = Gpu.current();
        GpuTier tier = gpu.tier();
        PresetStore store = Presets.store();
        Preset preset = store.defaultFor(tier);
        SodiumConfigPresets.LOG.info("Graphics card: {} ({}), default preset: {}", gpu.name(), tier.key(), preset == null ? "none" : preset.name());
        if (preset == null || gpu.renderer().equals(store.startupDefaultAppliedFor())) return;
        Presets.apply(preset);
        store.startupDefaultApplied(gpu.renderer(), preset.name());
    }
}
