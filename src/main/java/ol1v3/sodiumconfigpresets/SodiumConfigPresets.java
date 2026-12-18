package ol1v3.sodiumconfigpresets;

import ol1v3.sodiumconfigpresets.platform.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entry point. Every loader's entry class (platform/<loader>) calls {@link #init} first, on the client and on
 * a dedicated server. Keep loader-specific code out of here: ask {@link Platform#get()} for what differs.
 */
public final class SodiumConfigPresets {
    public static final String MOD_ID = "sodium_config_presets";
    public static final String NAME = "Sodium Config Presets";
    public static final Logger LOG = LoggerFactory.getLogger(NAME);

    private SodiumConfigPresets() {
    }

    public static void init(Platform platform) {
        Platform.set(platform);
        LOG.info("{} loaded on {}", NAME, platform.loader());
    }
}
