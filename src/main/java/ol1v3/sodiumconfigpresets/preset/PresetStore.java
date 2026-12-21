package ol1v3.sodiumconfigpresets.preset;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * The presets on disk: one JSON file each in {@code config/sodium_config_presets/presets}, so a modpack can ship
 * its own and a pack update never touches the ones a player made. The player's choices of what gets saved are in
 * {@code config/sodium_config_presets/saved_settings.json}. No Minecraft classes here.
 */
public final class PresetStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final Path folder;
    private final Consumer<String> log;
    /** Preset to the file it was read from or written to. */
    private final Map<Preset, Path> files = new LinkedHashMap<>();
    private List<Preset> presets = List.of();
    private SaveRules rules = new SaveRules();

    public PresetStore(Path folder, Consumer<String> log) {
        this.folder = folder;
        this.log = log;
    }

    private Path presetFolder() {
        return folder.resolve("presets");
    }

    private Path rulesFile() {
        return folder.resolve("saved_settings.json");
    }

    public void load() {
        files.clear();
        List<Preset> found = new ArrayList<>();
        if (Files.isDirectory(presetFolder())) {
            try (Stream<Path> list = Files.list(presetFolder())) {
                for (Path file : list.filter(f -> f.getFileName().toString().endsWith(".json")).sorted().toList()) {
                    try {
                        JsonElement json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
                        String base = file.getFileName().toString().replaceFirst("\\.json$", "");
                        Preset preset = Preset.fromJson(json.getAsJsonObject(), base);
                        if (found.stream().anyMatch(p -> p.name().equalsIgnoreCase(preset.name()))) {
                            log.accept("Skipped preset file " + file.getFileName() + ": a preset named '" + preset.name() + "' already exists");
                            continue;
                        }
                        found.add(preset);
                        files.put(preset, file);
                    } catch (RuntimeException | IOException e) {
                        log.accept("Could not read preset file " + file.getFileName() + ": " + e);
                    }
                }
            } catch (IOException e) {
                log.accept("Could not list the preset folder: " + e);
            }
        }
        found.sort(Comparator.comparingInt(Preset::order).thenComparing(Preset::name, String.CASE_INSENSITIVE_ORDER));
        presets = List.copyOf(found);

        rules = new SaveRules();
        if (Files.isRegularFile(rulesFile())) {
            try {
                JsonObject json = JsonParser.parseString(Files.readString(rulesFile(), StandardCharsets.UTF_8)).getAsJsonObject();
                Map<String, Boolean> overrides = new TreeMap<>();
                if (json.has("saved") && json.get("saved").isJsonObject()) {
                    for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("saved").entrySet()) {
                        if (e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isBoolean()) {
                            overrides.put(e.getKey(), e.getValue().getAsBoolean());
                        }
                    }
                }
                rules = new SaveRules(overrides);
            } catch (RuntimeException | IOException e) {
                log.accept("Could not read saved_settings.json, using the defaults: " + e);
            }
        }
    }

    /** In button order. */
    public List<Preset> presets() {
        return presets;
    }

    public SaveRules rules() {
        return rules;
    }

    public Preset byName(String name) {
        for (Preset preset : presets) {
            if (preset.name().equalsIgnoreCase(name.trim())) return preset;
        }
        return null;
    }

    /** Adds a preset, or replaces the one with the same name (keeping its place in the row). */
    public Preset save(String name, Map<String, Object> options, Preset.Shaders shaders) {
        name = name.trim();
        Preset old = byName(name);
        Preset preset;
        Path file;
        if (old != null) {
            preset = old.withValues(options, shaders);
            file = files.get(old);
        } else {
            int order = presets.stream().mapToInt(Preset::order).max().orElse(-1) + 1;
            preset = new Preset(name, order, options, shaders);
            file = null;
        }
        if (file == null) file = freeFile(Preset.fileName(name));
        write(file, GSON.toJson(preset.toJson()));
        load();
        return byName(name);
    }

    /**
     * Gives a preset another name, keeping its place in the row and what it holds. Returns the renamed preset, or
     * null when the name is empty or another preset already has it (other capitals of its own name are fine).
     */
    public Preset rename(Preset preset, String name) {
        name = name.trim();
        Preset mine = byName(preset.name());
        Preset taken = name.isEmpty() ? null : byName(name);
        if (mine == null || name.isEmpty() || (taken != null && taken != mine)) return null;
        if (mine.name().equals(name)) return mine;
        Path old = files.get(mine);
        // the file is named after the preset, so it moves too
        Path file = old;
        if (old == null || !old.getFileName().toString().replaceFirst("(_\\d+)?\\.json$", "").equals(Preset.fileName(name))) {
            file = freeFile(Preset.fileName(name));
        }
        write(file, GSON.toJson(mine.withName(name).toJson()));
        if (old != null && !old.equals(file) && Files.isRegularFile(file)) {
            try {
                Files.deleteIfExists(old);
            } catch (IOException e) {
                log.accept("Could not delete preset file " + old.getFileName() + ": " + e);
            }
        }
        load();
        return byName(name);
    }

    /** The preset that is the default for these graphics cards, or null. */
    public Preset defaultFor(GpuTier tier) {
        for (Preset preset : presets) if (preset.defaultFor() == tier) return preset;
        return null;
    }

    /**
     * Makes a preset the default for these graphics cards (null: for none). Each group has one default, so the preset
     * that was the default for it before stops being it.
     */
    public void setDefaultFor(Preset preset, GpuTier tier) {
        Preset mine = byName(preset.name());
        if (mine == null || mine.defaultFor() == tier) return;
        if (tier != null) {
            Preset before = defaultFor(tier);
            if (before != null && files.get(before) != null) write(files.get(before), GSON.toJson(before.withDefaultFor(null).toJson()));
        }
        Path file = files.get(mine);
        if (file != null) write(file, GSON.toJson(mine.withDefaultFor(tier).toJson()));
        load();
    }

    private Path startupFile() {
        return folder.resolve("startup_default.json");
    }

    /**
     * The graphics card the startup default was last applied for, or null when it never was. Kept apart from the
     * presets so that it says which computer it was on: a modpack that ships this file by mistake made on another
     * card still gets its default applied.
     */
    public String startupDefaultAppliedFor() {
        if (!Files.isRegularFile(startupFile())) return null;
        try {
            JsonObject json = JsonParser.parseString(Files.readString(startupFile(), StandardCharsets.UTF_8)).getAsJsonObject();
            return json.has("gpu") && json.get("gpu").isJsonPrimitive() ? json.get("gpu").getAsString() : null;
        } catch (RuntimeException | IOException e) {
            log.accept("Could not read startup_default.json: " + e);
            return null;
        }
    }

    public void startupDefaultApplied(String gpu, String preset) {
        JsonObject json = new JsonObject();
        json.addProperty("gpu", gpu);
        if (preset != null) json.addProperty("preset", preset);
        write(startupFile(), GSON.toJson(json));
    }

    public void forgetStartupDefault() {
        try {
            Files.deleteIfExists(startupFile());
        } catch (IOException e) {
            log.accept("Could not delete startup_default.json: " + e);
        }
    }

    public void delete(Preset preset) {
        // by name: the caller may hold the object from before the files were last read
        Preset mine = byName(preset.name());
        Path file = mine == null ? null : files.get(mine);
        if (file != null) {
            try {
                Files.deleteIfExists(file);
            } catch (IOException e) {
                log.accept("Could not delete preset file " + file.getFileName() + ": " + e);
            }
        }
        load();
    }

    public void saveRules() {
        JsonObject json = new JsonObject();
        JsonObject saved = new JsonObject();
        rules.overrides().forEach(saved::addProperty);
        json.add("saved", saved);
        write(rulesFile(), GSON.toJson(json));
    }

    private Path freeFile(String base) {
        Path file = presetFolder().resolve(base + ".json");
        for (int n = 2; Files.exists(file); n++) file = presetFolder().resolve(base + "_" + n + ".json");
        return file;
    }

    private void write(Path file, String text) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, text + "\n", StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.accept("Could not write " + file.getFileName() + ": " + e);
        }
    }
}
