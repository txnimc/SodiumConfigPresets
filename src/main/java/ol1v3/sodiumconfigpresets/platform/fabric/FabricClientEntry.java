package ol1v3.sodiumconfigpresets.platform.fabric;

//? fabric {
import ol1v3.sodiumconfigpresets.SodiumConfigPresetsClient;
import net.fabricmc.api.ClientModInitializer;

public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SodiumConfigPresetsClient.init();
    }
}
//?}
