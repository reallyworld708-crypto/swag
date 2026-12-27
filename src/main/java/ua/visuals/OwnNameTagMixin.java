package ua.visuals.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ua.visuals.Extras;

@Mixin(LivingEntityRenderer.class)
public class OwnNameTagMixin {
    @Inject(method = "hasLabel(Lnet/minecraft/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true)
    private void ownTag(LivingEntity entity, double distance, CallbackInfoReturnable<Boolean> cir) {
        if (entity == MinecraftClient.getInstance().player && Extras.flag("nameTags")
                && MinecraftClient.isHudEnabled()) {
            cir.setReturnValue(true);
        }
    }
}
