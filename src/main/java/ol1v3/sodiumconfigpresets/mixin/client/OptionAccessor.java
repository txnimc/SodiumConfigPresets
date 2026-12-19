package ol1v3.sodiumconfigpresets.mixin.client;

import net.caffeinemc.mods.sodium.client.config.structure.Option;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Sodium's options know their id but have no getter for it. */
@Mixin(value = Option.class, remap = false)
public interface OptionAccessor {
    @Accessor(value = "id", remap = false)
    Identifier sodium_config_presets$id();
}
