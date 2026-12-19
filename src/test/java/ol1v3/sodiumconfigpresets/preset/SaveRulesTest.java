package ol1v3.sodiumconfigpresets.preset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class SaveRulesTest {
    @Test
    void defaults() {
        SaveRules rules = new SaveRules();
        assertTrue(rules.saved("sodium:general.render_distance", true), "rated for performance");
        assertFalse(rules.saved("sodium:general.gui_scale", false), "not rated: not a performance setting");
        assertFalse(rules.saved("sodium:general.gamma", false));
        assertTrue(rules.saved("sodium:general.vsync", false), "listed although not rated");
        assertTrue(rules.saved("sodium:general.framerate_limit", false));
        assertFalse(rules.saved("sodium:general.fullscreen_mode", true), "rated, but about the monitor");
        assertFalse(rules.saved("sodium:performance.chunk_update_threads", true), "about the computer");
        assertFalse(rules.saved("sodium:advanced.cpu_render_ahead_limit", true));
        assertTrue(rules.saved("sodium_density_culling:mode", false));
        assertTrue(rules.saved(SaveRules.SHADER_PACK, false));
        assertTrue(rules.saved(SaveRules.SHADER_SETTINGS, false));
        assertFalse(rules.saved("somemod:some_toggle", false));
        assertTrue(rules.saved("iris:shadow_distance", true));
    }

    @Test
    void overridesWinAndDefaultsAreNotStored() {
        SaveRules rules = new SaveRules();
        rules.set("sodium:general.gui_scale", false, true);
        assertTrue(rules.saved("sodium:general.gui_scale", false));
        assertEquals(Map.of("sodium:general.gui_scale", true), rules.overrides());
        rules.set("sodium:general.gui_scale", false, false);
        assertTrue(rules.overrides().isEmpty(), "back at the default: nothing to remember");
        rules.set("sodium:general.render_distance", true, false);
        assertFalse(rules.saved("sodium:general.render_distance", true));
        rules.reset();
        assertTrue(rules.saved("sodium:general.render_distance", true));
    }
}
