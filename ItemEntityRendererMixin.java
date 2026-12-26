package ua.visuals.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ua.visuals.Extras;

@Mixin(net.minecraft.client.render.entity.ItemEntityRenderer.class)
public class ItemEntityRendererMixin {
    private static final String RENDER = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V";

    @Inject(method = RENDER, at = @At("HEAD"))
    private void scale(net.minecraft.client.render.entity.state.ItemEntityRenderState s, MatrixStack m,
            net.minecraft.client.render.VertexConsumerProvider v, int light, CallbackInfo ci) {
        float k = Extras.number("itemScale", 1);
        m.push();
        m.scale(k, k, k);
    }

    @Inject(method = RENDER, at = @At("RETURN"))
    private void restore(net.minecraft.client.render.entity.state.ItemEntityRenderState s, MatrixStack m,
            net.minecraft.client.render.VertexConsumerProvider v, int light, CallbackInfo ci) {
        m.pop();
    }
}
