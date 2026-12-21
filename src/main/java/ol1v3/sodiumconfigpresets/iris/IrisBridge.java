package ol1v3.sodiumconfigpresets.iris;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.TreeMap;
import ol1v3.sodiumconfigpresets.SodiumConfigPresets;
import ol1v3.sodiumconfigpresets.platform.Platform;
import ol1v3.sodiumconfigpresets.preset.Preset;

/**
 * The shader pack side of a preset, for Iris: whether shaders are on, which pack, and that pack's settings (the
 * {@code shaderpacks/<pack>.txt} file Iris keeps, which holds every setting changed from the pack's default).
 * Iris is optional and has no API for this, so its classes are reached by name: if an Iris update moves something,
 * presets leave shaders alone and say so in the log instead of crashing.
 */
public final class IrisBridge {
    private static Boolean usable;
    private static Method getConfig, getPacksDir, reload, clearQueue;
    private static Method areShadersEnabled, getPackName, setPackName, setShadersEnabled, save;

    private IrisBridge() {
    }

    public static boolean present() {
        if (usable == null) {
            usable = false;
            if (Platform.get() != null && (Platform.get().isModLoaded("iris") || Platform.get().isModLoaded("oculus"))) {
                try {
                    Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
                    getConfig = iris.getMethod("getIrisConfig");
                    getPacksDir = iris.getMethod("getShaderpacksDirectory");
                    reload = iris.getMethod("reload");
                    clearQueue = iris.getMethod("clearShaderPackOptionQueue");
                    Class<?> config = Class.forName("net.irisshaders.iris.config.IrisConfig");
                    areShadersEnabled = config.getMethod("areShadersEnabled");
                    getPackName = config.getMethod("getShaderPackName");
                    setPackName = config.getMethod("setShaderPackName", String.class);
                    setShadersEnabled = config.getMethod("setShadersEnabled", boolean.class);
                    save = config.getMethod("save");
                    usable = true;
                } catch (ReflectiveOperationException | LinkageError e) {
                    SodiumConfigPresets.LOG.warn("This version of Iris is not understood, presets will leave shader packs alone: {}", e.toString());
                }
            }
        }
        return usable;
    }

    private static Path packsDir() throws ReflectiveOperationException {
        return (Path) getPacksDir.invoke(null);
    }

    private static Map<String, String> packOptions(String pack) throws ReflectiveOperationException {
        Map<String, String> options = new TreeMap<>();
        Path file = packsDir().resolve(pack + ".txt");
        if (Files.isRegularFile(file)) {
            Properties properties = new Properties();
            try (InputStream in = Files.newInputStream(file)) {
                properties.load(in);
            } catch (IOException | IllegalArgumentException e) {
                SodiumConfigPresets.LOG.warn("Could not read {}: {}", file.getFileName(), e.toString());
            }
            for (String key : properties.stringPropertyNames()) options.put(key, properties.getProperty(key));
        }
        return options;
    }

    /** Shaders on or off, the selected pack and its changed settings; null without Iris. */
    @SuppressWarnings("unchecked")
    public static Preset.Shaders current() {
        if (!present()) return null;
        try {
            Object config = getConfig.invoke(null);
            if (config == null) return null;
            boolean enabled = (Boolean) areShadersEnabled.invoke(config);
            String pack = ((Optional<String>) getPackName.invoke(config)).orElse(null);
            return new Preset.Shaders(enabled, pack, pack == null ? Map.of() : packOptions(pack));
        } catch (ReflectiveOperationException | RuntimeException e) {
            SodiumConfigPresets.LOG.warn("Could not read the shader pack state: {}", e.toString());
            return null;
        }
    }

    /** What happened to a preset's shader part. */
    public enum Result { UNCHANGED, APPLIED, PACK_MISSING, FAILED }

    /** Switches shaders and the pack's settings to what the preset holds, reloading the pack only if something changed. */
    public static Result apply(Preset.Shaders want) {
        if (want == null || !present()) return Result.UNCHANGED;
        try {
            Object config = getConfig.invoke(null);
            Preset.Shaders now = current();
            if (config == null || now == null) return Result.FAILED;
            boolean on = Boolean.TRUE.equals(now.enabled()) && now.pack() != null;
            String pack = now.pack();
            boolean changed = false;

            if (want.enabled() != null) {
                boolean wantOn = want.enabled() && want.pack() != null;
                if (wantOn && !Files.exists(packsDir().resolve(want.pack()))) return Result.PACK_MISSING;
                if (wantOn != on || (wantOn && !want.pack().equals(pack))) {
                    if (wantOn) setPackName.invoke(config, want.pack());
                    setShadersEnabled.invoke(config, wantOn);
                    save.invoke(config);
                    on = wantOn;
                    if (wantOn) pack = want.pack();
                    changed = true;
                }
            }

            if (want.options() != null && on && pack != null && pack.equals(want.pack()) && !want.options().equals(packOptions(pack))) {
                Properties properties = new Properties();
                want.options().forEach(properties::setProperty);
                try (OutputStream out = Files.newOutputStream(packsDir().resolve(pack + ".txt"))) {
                    properties.store(out, null);
                }
                clearQueue.invoke(null);
                changed = true;
            }

            if (!changed) return Result.UNCHANGED;
            reload.invoke(null);
            return Result.APPLIED;
        } catch (ReflectiveOperationException | IOException | RuntimeException e) {
            SodiumConfigPresets.LOG.warn("Could not switch the shader pack: {}", e.toString());
            return Result.FAILED;
        }
    }
}
