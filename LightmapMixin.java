package ua.visuals.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import ua.visuals.Visuals;

@Mixin(LightmapTextureManager.class)
public class LightmapMixin {
    @Redirect(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/option/SimpleOption;getValue()Ljava/lang/Object;"))
    private Object gamma(SimpleOption<?> option) {
        if (Visuals.fullbright && option == MinecraftClient.getInstance().options.getGamma()) {
            return 15.0;
        }
        return option.getValue();
    }
}
