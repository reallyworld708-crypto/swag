package ua.visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ua.visuals.Extras;

import net.minecraft.client.gui.hud.InGameOverlayRenderer;

/** Убирает огонь и воду перед глазами. require = 0: если метод не найден, мод всё равно запустится. */
@Mixin(InGameOverlayRenderer.class)
public class FireOverlayMixin {
    @Inject(method = "renderFireOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private static void swag$fire(CallbackInfo ci) {
        if (Extras.flag("noFire")) ci.cancel();
    }

    @Inject(method = "renderUnderwaterOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private static void swag$water(CallbackInfo ci) {
        if (Extras.flag("noUnderwater")) ci.cancel();
    }
}
