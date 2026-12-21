package ol1v3.sodiumconfigpresets.preset;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * One saved preset: the values of the options that were marked for saving at the time, by option id, and the shader
 * pack state if that was saved too. Values are booleans, whole numbers or enum constant names. No Minecraft classes
 * here, so the format is unit tested.
 */
public final class Preset {
    private final String name;
    private final int order;
    private final Map<String, Object> options;
    private final Shaders shaders;
    private final GpuTier defaultFor;

    public Preset(String name, int order, Map<String, Object> options, Shaders shaders) {
        this(name, order, options, shaders, null);
    }

    public Preset(String name, int order, Map<String, Object> options, Shaders shaders, GpuTier defaultFor) {
        this.name = name;
        this.order = order;
        this.options = Collections.unmodifiableMap(new LinkedHashMap<>(options));
        this.shaders = shaders;
        this.defaultFor = defaultFor;
    }

    public String name() {
        return name;
    }

    /** Position in the row of preset buttons: lower comes first. */
    public int order() {
        return order;
    }

    /** Option id to Boolean, Integer or String (an enum constant's name). */
    public Map<String, Object> options() {
        return options;
    }

    /** Null when the preset says nothing about shaders. */
    public Shaders shaders() {
        return shaders;
    }

    /**
     * The graphics cards this preset is applied for when the game first starts on a computer (see
     * {@link GpuTier}); null when it is no one's default.
     */
    public GpuTier defaultFor() {
        return defaultFor;
    }

    public Preset withName(String name) {
        return new Preset(name, order, options, shaders, defaultFor);
    }

    public Preset withValues(Map<String, Object> options, Shaders shaders) {
        return new Preset(name, order, options, shaders, defaultFor);
    }

    public Preset withDefaultFor(GpuTier tier) {
        return new Preset(name, order, options, shaders, tier);
    }

    /**
     * The shader pack part of a preset. {@code enabled} is null when the pack choice was not saved (then {@code pack}
     * only says which pack the options belong to); {@code options} is null when the pack's settings were not saved.
     */
    public record Shaders(Boolean enabled, String pack, Map<String, String> options) {
        public Shaders {
            options = options == null ? null : Collections.unmodifiableMap(new TreeMap<>(options));
        }
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("name", name);
        json.addProperty("order", order);
        if (defaultFor != null) json.addProperty("default_for", defaultFor.key());
        JsonObject values = new JsonObject();
        options.forEach((id, value) -> {
            if (value instanceof Boolean b) values.addProperty(id, b);
            else if (value instanceof Number n) values.addProperty(id, n.intValue());
            else values.addProperty(id, String.valueOf(value));
        });
        json.add("options", values);
        if (shaders != null) {
            JsonObject s = new JsonObject();
            if (shaders.enabled() != null) s.addProperty("enabled", shaders.enabled());
            if (shaders.pack() != null) s.addProperty("pack", shaders.pack());
            if (shaders.options() != null) {
                JsonObject o = new JsonObject();
                shaders.options().forEach(o::addProperty);
                s.add("options", o);
            }
            json.add("shaders", s);
        }
        return json;
    }

    /** Reads a preset file. Entries it does not understand are skipped, so a hand-edited file still loads. */
    public static Preset fromJson(JsonObject json, String fallbackName) {
        String name = json.has("name") && json.get("name").isJsonPrimitive() ? json.get("name").getAsString().trim() : "";
        if (name.isEmpty()) name = fallbackName;
        int order = 0;
        if (json.has("order") && json.get("order").isJsonPrimitive() && json.getAsJsonPrimitive("order").isNumber()) {
            order = json.get("order").getAsInt();
        }
        Map<String, Object> options = new LinkedHashMap<>();
        if (json.has("options") && json.get("options").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("options").entrySet()) {
                if (!e.getValue().isJsonPrimitive()) continue;
                JsonPrimitive p = e.getValue().getAsJsonPrimitive();
                if (p.isBoolean()) options.put(e.getKey(), p.getAsBoolean());
                else if (p.isNumber()) options.put(e.getKey(), p.getAsInt());
                else options.put(e.getKey(), p.getAsString());
            }
        }
        Shaders shaders = null;
        if (json.has("shaders") && json.get("shaders").isJsonObject()) {
            JsonObject s = json.getAsJsonObject("shaders");
            Boolean enabled = s.has("enabled") && s.get("enabled").isJsonPrimitive() ? s.get("enabled").getAsBoolean() : null;
            String pack = s.has("pack") && s.get("pack").isJsonPrimitive() ? s.get("pack").getAsString() : null;
            Map<String, String> packOptions = null;
            if (s.has("options") && s.get("options").isJsonObject()) {
                packOptions = new TreeMap<>();
                for (Map.Entry<String, JsonElement> e : s.getAsJsonObject("options").entrySet()) {
                    if (e.getValue().isJsonPrimitive()) packOptions.put(e.getKey(), e.getValue().getAsString());
                }
            }
            if (enabled != null || packOptions != null) shaders = new Shaders(enabled, pack, packOptions);
        }
        GpuTier defaultFor = json.has("default_for") && json.get("default_for").isJsonPrimitive()
            ? GpuTier.byKey(json.get("default_for").getAsString()) : null;
        return new Preset(name, order, options, shaders, defaultFor);
    }

    /**
     * Whether the settings in {@code current} are the ones this preset holds. Options the preset names that are not
     * in {@code current} (their mod is gone) are ignored, and so are current options the preset does not name.
     *
     * @param currentShaders the shader state now, with everything filled in; null when no shader mod is installed
     */
    public boolean matches(Map<String, Object> current, Shaders currentShaders) {
        for (Map.Entry<String, Object> e : options.entrySet()) {
            Object now = current.get(e.getKey());
            if (now != null && !sameValue(now, e.getValue())) return false;
        }
        return shadersMatch(currentShaders);
    }

    private boolean shadersMatch(Shaders now) {
        if (shaders == null || now == null) return true;
        boolean nowOn = Boolean.TRUE.equals(now.enabled()) && now.pack() != null;
        if (shaders.enabled() != null) {
            boolean wantOn = shaders.enabled() && shaders.pack() != null;
            if (wantOn != nowOn) return false;
            if (wantOn && !shaders.pack().equals(now.pack())) return false;
        }
        if (shaders.options() != null && nowOn && Objects.equals(shaders.pack(), now.pack())) {
            Map<String, String> nowOptions = now.options() == null ? Map.of() : now.options();
            return shaders.options().equals(nowOptions);
        }
        return true;
    }

    static boolean sameValue(Object a, Object b) {
        if (a instanceof Number x && b instanceof Number y) return x.intValue() == y.intValue();
        return String.valueOf(a).equals(String.valueOf(b));
    }

    /** A file name for a preset name: lower case, anything but letters and digits becomes an underscore. */
    public static String fileName(String name) {
        StringBuilder out = new StringBuilder();
        for (char c : name.trim().toLowerCase(java.util.Locale.ROOT).toCharArray()) {
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '-') out.append(c);
            else if (out.length() > 0 && out.charAt(out.length() - 1) != '_') out.append('_');
        }
        while (out.length() > 0 && out.charAt(out.length() - 1) == '_') out.setLength(out.length() - 1);
        if (out.length() > 40) out.setLength(40);
        return out.length() == 0 ? "preset" : out.toString();
    }
}
