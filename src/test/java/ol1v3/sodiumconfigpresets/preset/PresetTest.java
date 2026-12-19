package ol1v3.sodiumconfigpresets.preset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PresetTest {
    private static Map<String, Object> options() {
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("sodium:general.render_distance", 12);
        o.put("sodium:quality.leaves_quality", "FAST");
        o.put("sodium:performance.use_fog_occlusion", true);
        return o;
    }

    @Test
    void jsonRoundTrip() {
        Preset.Shaders shaders = new Preset.Shaders(true, "Pack.zip", Map.of("SHADOW_QUALITY", "2", "BLOOM", "false"));
        Preset p = new Preset("Low", 3, options(), shaders);
        Preset back = Preset.fromJson(JsonParser.parseString(p.toJson().toString()).getAsJsonObject(), "x");
        assertEquals("Low", back.name());
        assertEquals(3, back.order());
        assertEquals(options(), back.options());
        assertEquals(shaders, back.shaders());
    }

    @Test
    void handEditedFilesStillLoad() {
        JsonObject json = JsonParser.parseString("{\"options\": {\"a:b\": 4.0, \"a:c\": [1], \"a:d\": \"X\"}, \"shaders\": {}}").getAsJsonObject();
        Preset p = Preset.fromJson(json, "from_file");
        assertEquals("from_file", p.name());
        assertEquals(Map.of("a:b", 4, "a:d", "X"), p.options());
        assertNull(p.shaders());
    }

    @Test
    void matchesOnlyLooksAtWhatThePresetHolds() {
        Preset p = new Preset("p", 0, options(), null);
        Map<String, Object> now = options();
        now.put("sodium:general.gui_scale", 3);
        assertTrue(p.matches(now, null));
        now.put("sodium:general.render_distance", 16);
        assertFalse(p.matches(now, null));
        now.remove("sodium:general.render_distance");
        assertTrue(p.matches(now, null), "an option that no longer exists is ignored");
    }

    @Test
    void shaderMatching() {
        Map<String, Object> none = Map.of();
        Preset on = new Preset("on", 0, none, new Preset.Shaders(true, "A.zip", Map.of("X", "1")));
        assertTrue(on.matches(none, null), "no shader mod installed: nothing to compare");
        assertTrue(on.matches(none, new Preset.Shaders(true, "A.zip", Map.of("X", "1"))));
        assertFalse(on.matches(none, new Preset.Shaders(true, "A.zip", Map.of("X", "2"))));
        assertFalse(on.matches(none, new Preset.Shaders(true, "A.zip", Map.of())));
        assertFalse(on.matches(none, new Preset.Shaders(true, "B.zip", Map.of("X", "1"))));
        assertFalse(on.matches(none, new Preset.Shaders(false, "A.zip", Map.of("X", "1"))));

        Preset off = new Preset("off", 0, none, new Preset.Shaders(false, "A.zip", null));
        assertTrue(off.matches(none, new Preset.Shaders(false, "B.zip", Map.of())));
        assertFalse(off.matches(none, new Preset.Shaders(true, "A.zip", Map.of())));

        Preset settingsOnly = new Preset("s", 0, none, new Preset.Shaders(null, "A.zip", Map.of("X", "1")));
        assertTrue(settingsOnly.matches(none, new Preset.Shaders(true, "B.zip", Map.of())), "another pack: its settings are not this preset's");
        assertTrue(settingsOnly.matches(none, new Preset.Shaders(false, "A.zip", Map.of())));
        assertFalse(settingsOnly.matches(none, new Preset.Shaders(true, "A.zip", Map.of())));
    }

    @Test
    void fileNames() {
        assertEquals("low", Preset.fileName(" Low "));
        assertEquals("my_best-settings_2", Preset.fileName("My  Best-Settings (2)"));
        assertEquals("preset", Preset.fileName("!!!"));
    }
}
