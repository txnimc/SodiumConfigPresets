package ol1v3.sodiumconfigpresets.preset;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Which options a preset saves. The player's own choices (the in-game editor) come first; everything else follows
 * the defaults: a short built-in list, then "it is saved when its mod says it affects performance" (Sodium's impact
 * rating). That keeps things like GUI scale and brightness out of presets without listing every mod's options.
 */
public final class SaveRules {
    /** Pseudo options for the two shader pack parts of a preset. */
    public static final String SHADER_PACK = "shaders:pack";
    public static final String SHADER_SETTINGS = "shaders:settings";

    private record Rule(String pattern, boolean saved) {
    }

    /** First match wins; `*` matches any run of characters. Options no rule names fall back to their impact rating. */
    private static final List<Rule> BUILT_IN = List.of(
        new Rule(SHADER_PACK, true),
        new Rule(SHADER_SETTINGS, true),
        // frame pacing has no impact rating in Sodium but is what a "low" or "high" preset is about
        new Rule("sodium:general.vsync", true),
        new Rule("sodium:general.framerate_limit", true),
        // rated, but about the monitor or the machine rather than the pack
        new Rule("sodium:general.fullscreen*", false),
        new Rule("sodium:performance.chunk_update_threads", false),
        new Rule("sodium:performance.dxgi_surface", false),
        new Rule("sodium:performance.use_no_error_context", false),
        new Rule("sodium:advanced.*", false),
        // addons whose options are all about what gets drawn
        new Rule("sodium_density_culling:*", true),
        new Rule("sodium_dynamic_lights:*", true),
        new Rule("sodium_leaf_culling:*", true));

    private final Map<String, Boolean> overrides = new TreeMap<>();

    public SaveRules() {
    }

    public SaveRules(Map<String, Boolean> overrides) {
        this.overrides.putAll(overrides);
    }

    /** The player's choices that differ from nothing in particular: every option they have set by hand. */
    public Map<String, Boolean> overrides() {
        return Collections.unmodifiableMap(overrides);
    }

    public boolean saved(String id, boolean hasImpact) {
        Boolean chosen = overrides.get(id);
        return chosen != null ? chosen : savedByDefault(id, hasImpact);
    }

    public static boolean savedByDefault(String id, boolean hasImpact) {
        for (Rule rule : BUILT_IN) {
            if (glob(rule.pattern(), id)) return rule.saved();
        }
        return hasImpact;
    }

    /** Sets the player's choice; a choice equal to the default is forgotten, so later default changes reach them. */
    public void set(String id, boolean hasImpact, boolean saved) {
        if (saved == savedByDefault(id, hasImpact)) overrides.remove(id);
        else overrides.put(id, saved);
    }

    public void reset() {
        overrides.clear();
    }

    static boolean glob(String pattern, String text) {
        int star = pattern.indexOf('*');
        if (star < 0) return pattern.equals(text);
        String head = pattern.substring(0, star);
        if (!text.startsWith(head)) return false;
        String rest = pattern.substring(star + 1);
        if (rest.isEmpty()) return true;
        for (int i = head.length(); i <= text.length(); i++) {
            if (glob(rest, text.substring(i))) return true;
        }
        return false;
    }
}
