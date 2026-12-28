package ua.visuals;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.math.MathHelper;

/** Десять информационных функций по центру сверху. */
final class InfoPack {
    static void init() {
        HudRenderCallback.EVENT.register((ctx, tick) -> draw(ctx));
    }

    private static void draw(DrawContext ctx) {
        var mc = MinecraftClient.getInstance();
        var p = mc.player;
        if (p == null || mc.world == null || mc.options.hudHidden || mc.currentScreen != null) return;
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();

        if (Extras.flag("damageFlash") && p.hurtTime > 0) {
            int red = Ui.alpha(0xFFFF2244, p.hurtTime * 9);
            ctx.fillGradient(0, 0, sw, sh / 3, red, 0x00FF2244);
            ctx.fillGradient(0, sh - sh / 3, sw, sh, 0x00FF2244, red);
        }

        int y = 44;
        if (Extras.flag("compass")) {
            float yaw = MathHelper.wrapDegrees(p.getYaw());
            String[] names = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
            Ui.panel(ctx, sw / 2 - 70, y, 140, 14);
            for (int i = 0; i < names.length; i++) {
                float diff = MathHelper.wrapDegrees(i * 45 - yaw);
                if (Math.abs(diff) > 80) continue;
                ctx.drawCenteredTextWithShadow(mc.textRenderer, names[i],
                        sw / 2 + (int) (diff * 0.75f), y + 3, i % 2 == 0 ? -1 : 0xFF8A8A99);
            }
            ctx.fill(sw / 2, y + 12, sw / 2 + 1, y + 16, Ui.accent());
            y += 20;
        }

        List<String> lines = new ArrayList<>();
        if (Extras.flag("clock")) {
            LocalTime now = LocalTime.now();
            lines.add(String.format("Time %02d:%02d", now.getHour(), now.getMinute()));
        }
        if (Extras.flag("speed")) {
            double x = p.getX() - p.prevX, z = p.getZ() - p.prevZ;
            lines.add(String.format("Speed %.1f b/s", Math.sqrt(x * x + z * z) * 20));
        }
        if (Extras.flag("dayCounter")) lines.add("Day " + mc.world.getTimeOfDay() / 24000);
        if (Extras.flag("lightLevel")) lines.add("Light " + mc.world.getLightLevel(p.getBlockPos()));
        if (Extras.flag("saturation")) {
            lines.add(String.format("Saturation %.1f", p.getHungerManager().getSaturationLevel()));
        }
        if (Extras.flag("memory")) {
            Runtime r = Runtime.getRuntime();
            lines.add("RAM " + (r.totalMemory() - r.freeMemory()) / 1048576 + " MB");
        }
        int totems = 0, arrows = 0;
        var inv = p.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            var stack = inv.getStack(i);
            if (stack.isOf(Items.TOTEM_OF_UNDYING)) totems += stack.getCount();
            if (stack.isIn(ItemTags.ARROWS)) arrows += stack.getCount();
        }
        if (Extras.flag("totemCount")) lines.add("Totems " + totems);
        if (Extras.flag("arrowCount")) lines.add("Arrows " + arrows);

        for (String s : lines) {
            int w = mc.textRenderer.getWidth(s) + 12;
            Ui.panel(ctx, sw / 2 - w / 2, y, w, 13);
            ctx.drawCenteredTextWithShadow(mc.textRenderer, s, sw / 2, y + 3, -1);
            y += 18;
        }
    }
}
