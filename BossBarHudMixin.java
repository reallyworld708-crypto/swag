package ua.visuals.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ua.visuals.Extras;

@Mixin(net.minecraft.client.gui.hud.BossBarHud.class)
public class BossBarHudMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void shrink(DrawContext ctx, CallbackInfo ci) {
        ctx.getMatrices().push();
        if (Extras.flag("compactBossbar")) {
            ctx.getMatrices().translate(ctx.getScaledWindowWidth() * 0.125f, 0, 0);
            ctx.getMatrices().scale(0.75f, 0.75f, 1);
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void restore(DrawContext ctx, CallbackInfo ci) {
        ctx.getMatrices().pop();
    }
}
