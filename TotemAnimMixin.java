package ua.visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ua.visuals.Extras;

import net.minecraft.client.render.GameRenderer;

/** Убирает большой тотем по центру экрана. */
@Mixin(GameRenderer.class)
public class TotemAnimMixin {
    @Inject(method = "showFloatingItem", at = @At("HEAD"), cancellable = true, require = 0)
    private void swag$totem(CallbackInfo ci) {
        if (Extras.flag("noTotemAnim")) ci.cancel();
    }

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true, require = 0)
    private void swag$hurtCam(CallbackInfo ci) {
        if (Extras.flag("noHurtCam")) ci.cancel();
    }
}
