package ua.visuals.mixin;

import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ua.visuals.Effects;
import ua.visuals.Extras;

@Mixin(ClientWorld.class)
public class SkyColorMixin {
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true, require = 0)
    private void swagSky(CallbackInfoReturnable<Integer> cir) {
        if (Extras.flag("weatherColor")) cir.setReturnValue(Effects.skyColor());
    }
}
