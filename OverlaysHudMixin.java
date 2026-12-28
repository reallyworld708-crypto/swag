package ua.visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ua.visuals.Extras;

import net.minecraft.client.gui.hud.InGameHud;

/** Тыква на голове, порошковый снег и портал. */
@Mixin(InGameHud.class)
public class OverlaysHudMixin {
    @Inject(method = "renderOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void swag$overlay(CallbackInfo ci) {
        if (Extras.flag("noScreenOverlays")) ci.cancel();
    }

    @Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void swag$portal(CallbackInfo ci) {
        if (Extras.flag("noPortal")) ci.cancel();
    }
}
