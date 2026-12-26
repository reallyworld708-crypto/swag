package ua.visuals.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ua.visuals.Extras;

@Mixin(net.minecraft.client.gui.hud.InGameHud.class)
public class InGameHudMixin {
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void crosshair(DrawContext ctx, net.minecraft.client.render.RenderTickCounter t, CallbackInfo ci) {
        var mc = net.minecraft.client.MinecraftClient.getInstance();
        if (!Extras.flag("crosshair") || !mc.options.getPerspective().isFirstPerson()) return;
        int x = ctx.getScaledWindowWidth() / 2, y = ctx.getScaledWindowHeight() / 2;
        ctx.fill(x - 5, y, x - 1, y + 1, 0xFF00FF88);
        ctx.fill(x + 2, y, x + 6, y + 1, 0xFF00FF88);
        ctx.fill(x, y - 5, x + 1, y - 1, 0xFF00FF88);
        ctx.fill(x, y + 2, x + 1, y + 6, 0xFF00FF88);
        ci.cancel();
    }

    @Inject(method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V",
            at = @At("HEAD"), cancellable = true)
    private void scoreboard(DrawContext ctx, net.minecraft.client.render.RenderTickCounter t, CallbackInfo ci) {
        if (Extras.flag("hideScoreboard")) ci.cancel();
    }
}
