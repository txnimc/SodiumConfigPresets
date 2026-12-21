package ol1v3.sodiumconfigpresets.preset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PresetStoreTest {
    private final List<String> log = new ArrayList<>();

    private static List<String> names(PresetStore store) {
        return store.presets().stream().map(Preset::name).toList();
    }

    @Test
    void savesInOrderAndReloads(@TempDir Path dir) {
        PresetStore store = new PresetStore(dir, log::add);
        store.load();
        assertTrue(store.presets().isEmpty());
        store.save("low", Map.of("a:x", 1), null);
        store.save("High", Map.of("a:x", 2), new Preset.Shaders(true, "P.zip", Map.of("K", "v")));
        store.save("Low", Map.of("a:x", 3), null);   // same preset, other capitals: replaced in place
        assertEquals(List.of("low", "High"), names(store));
        assertEquals(3, store.byName("LOW").options().get("a:x"));

        PresetStore again = new PresetStore(dir, log::add);
        again.load();
        assertEquals(List.of("low", "High"), names(again));
        assertEquals(new Preset.Shaders(true, "P.zip", Map.of("K", "v")), again.byName("high").shaders());
        assertTrue(Files.isRegularFile(dir.resolve("presets").resolve("low.json")));
        assertTrue(log.isEmpty(), log.toString());
    }

    @Test
    void renameKeepsPlaceAndValuesAndMovesTheFile(@TempDir Path dir) {
        PresetStore store = new PresetStore(dir, log::add);
        store.load();
        store.save("low", Map.of("a:x", 1), new Preset.Shaders(true, "P.zip", Map.of("K", "v")));
        store.save("high", Map.of("a:x", 2), null);

        assertNull(store.rename(store.byName("low"), "HIGH"), "another preset has that name");
        assertNull(store.rename(store.byName("low"), "  "), "empty");
        assertEquals(List.of("low", "high"), names(store));

        Preset renamed = store.rename(store.byName("low"), " Quality ");
        assertNotNull(renamed);
        assertEquals(List.of("Quality", "high"), names(store));
        assertEquals(1, renamed.options().get("a:x"));
        assertEquals(new Preset.Shaders(true, "P.zip", Map.of("K", "v")), renamed.shaders());
        assertTrue(Files.isRegularFile(dir.resolve("presets").resolve("quality.json")));
        assertFalse(Files.exists(dir.resolve("presets").resolve("low.json")));

        // other capitals of its own name: same file
        assertNotNull(store.rename(store.byName("quality"), "QUALITY"));
        assertEquals(List.of("QUALITY", "high"), names(store));
        assertTrue(Files.isRegularFile(dir.resolve("presets").resolve("quality.json")));

        PresetStore again = new PresetStore(dir, log::add);
        again.load();
        assertEquals(List.of("QUALITY", "high"), names(again));
        assertTrue(log.isEmpty(), log.toString());
    }

    @Test
    void deleteRemovesTheFile(@TempDir Path dir) {
        PresetStore store = new PresetStore(dir, log::add);
        store.load();
        Preset p = store.save("gone", Map.of(), null);
        store.save("stays", Map.of(), null);
        store.delete(p);
        assertEquals(List.of("stays"), names(store));
        assertFalse(Files.exists(dir.resolve("presets").resolve("gone.json")));
        assertNull(store.byName("gone"));
    }

    @Test
    void namesThatMakeTheSameFileNameGetTheirOwnFile(@TempDir Path dir) throws Exception {
        PresetStore store = new PresetStore(dir, log::add);
        store.load();
        store.save("a b", Map.of("a:x", 1), null);
        store.save("a_b", Map.of("a:x", 2), null);
        try (var files = Files.list(dir.resolve("presets"))) {
            assertEquals(2, files.count());
        }
        store.load();
        assertEquals(1, store.byName("a b").options().get("a:x"));
        assertEquals(2, store.byName("a_b").options().get("a:x"));
    }

    @Test
    void brokenFilesAreSkippedWithAWarning(@TempDir Path dir) throws Exception {
        Files.createDirectories(dir.resolve("presets"));
        Files.writeString(dir.resolve("presets").resolve("bad.json"), "{ not json");
        Files.writeString(dir.resolve("presets").resolve("shipped.json"), "{\"name\": \"Shipped\", \"options\": {\"a:x\": true}}");
        PresetStore store = new PresetStore(dir, log::add);
        store.load();
        assertEquals(List.of("Shipped"), names(store));
        assertEquals(1, log.size());
    }

    @Test
    void rulesAreKept(@TempDir Path dir) {
        PresetStore store = new PresetStore(dir, log::add);
        store.load();
        store.rules().set("sodium:general.gui_scale", false, true);
        store.saveRules();
        PresetStore again = new PresetStore(dir, log::add);
        again.load();
        assertNotNull(again.rules());
        assertTrue(again.rules().saved("sodium:general.gui_scale", false));
    }

    @Test
    void oneDefaultPerGroupKeptThroughSaveAndRename(@TempDir Path dir) {
        PresetStore store = new PresetStore(dir, log::add);
        store.load();
        store.save("low", Map.of("a:x", 1), null);
        store.save("fast", Map.of("a:x", 2), null);
        store.setDefaultFor(store.byName("low"), GpuTier.LOW);
        assertEquals("low", store.defaultFor(GpuTier.LOW).name());
        store.setDefaultFor(store.byName("fast"), GpuTier.LOW);
        assertEquals("fast", store.defaultFor(GpuTier.LOW).name());
        assertNull(store.byName("low").defaultFor());
        store.save("fast", Map.of("a:x", 5), null);
        store.rename(store.byName("fast"), "quick");
        PresetStore again = new PresetStore(dir, log::add);
        again.load();
        assertEquals("quick", again.defaultFor(GpuTier.LOW).name());
        assertNull(again.defaultFor(GpuTier.HIGH));
        assertNull(again.startupDefaultAppliedFor());
        again.startupDefaultApplied("GPU X", "quick");
        assertEquals("GPU X", again.startupDefaultAppliedFor());
        again.forgetStartupDefault();
        assertNull(again.startupDefaultAppliedFor());
        assertTrue(log.isEmpty(), log.toString());
    }
}
