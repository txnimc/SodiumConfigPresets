package ol1v3.sodiumconfigpresets;


/** Client-only setup, called by each loader's client entry after {@link SodiumConfigPresets#init}. Never runs on a dedicated server. */
public final class SodiumConfigPresetsClient {
    private SodiumConfigPresetsClient() {
    }

    public static void init() {
        SodiumConfigPresets.LOG.info("{} client ready", SodiumConfigPresets.NAME);
    }
}
