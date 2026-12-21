package ol1v3.sodiumconfigpresets.mixin.client;

import net.minecraft.client.Minecraft;
import ol1v3.sodiumconfigpresets.Startup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gives {@link Startup} a tick, so the default preset is applied once the game has loaded. */
@Mixin(Minecraft.class)
public abstract class StartupMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void sodium_config_presets$tick(CallbackInfo ci) {
        Startup.tick((Minecraft) (Object) this);
    }
}
