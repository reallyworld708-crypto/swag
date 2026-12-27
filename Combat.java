package ua.visuals;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Бойовые визуалы: комбо, перезарядка удара, волна от удара. */
final class Combat {
    private static int combo;
    private static long lastHit;
    private static Vec3d wave;

    static void init() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && player == MinecraftClient.getInstance().player
                    && entity instanceof LivingEntity target) {
                combo++;
                lastHit = System.currentTimeMillis();
                wave = target.getPos().add(0, target.getHeight() * 0.55, 0);
            }
            return ActionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            // комбо сбрасывается, если получил урон или 3 с не бил
            if (mc.player == null || mc.player.hurtTime > 0
                    || System.currentTimeMillis() - lastHit > 3000) combo = 0;
            if (mc.world == null) wave = null;
        });
        HudRenderCallback.EVENT.register((ctx, tick) -> hud(ctx));
        WorldRenderEvents.AFTER_ENTITIES.register(Combat::world);
    }

    private static void hud(DrawContext ctx) {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
        if (Extras.flag("combo") && combo > 1) {
            // цифра подпрыгивает после каждого удара
            int jump = Math.max(0, 6 - (int) ((System.currentTimeMillis() - lastHit) / 25));
            ctx.drawCenteredTextWithShadow(mc.textRenderer, "x" + combo + " combo",
                    cx, cy + 34 - jump, Ui.flow(0));
        }
        float ready = mc.player.getAttackCooldownProgress(0);
        if (Extras.flag("cooldownBar") && ready < 1f) {
            Ui.round(ctx, cx - 12, cy + 12, 24, 3, 1, 0x90000000);
            Ui.bar(ctx, cx - 12, cy + 12, (int) (24 * ready), 3);
        }
    }

    private static void world(WorldRenderContext ctx) {
        float t = (System.currentTimeMillis() - lastHit) / 350f;
        if (wave == null || t >= 1 || !Extras.flag("hitWave")) return;
        Vec3d p = wave.subtract(ctx.camera().getPos());
        float outer = 0.2f + 1.3f * (1 - (1 - t) * (1 - t));
        float inner = outer * 0.75f, y = (float) p.y;
        var matrices = ctx.matrixStack();
        matrices.push();
        Matrix4f m = matrices.peek().getPositionMatrix();
        VertexConsumer buf = ctx.consumers().getBuffer(RenderLayer.getLightning());
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 40, b = Math.PI * 2 * (i + 1) / 40;
            int color = Ui.flow(i * 6);
            int solid = Ui.alpha(color, (int) (200 * (1 - t))), clear = Ui.alpha(color, 0);
            float ax = (float) Math.cos(a), az = (float) Math.sin(a);
            float bx = (float) Math.cos(b), bz = (float) Math.sin(b);
            float px = (float) p.x, pz = (float) p.z;
            // обе стороны: волну видно сверху и снизу
            buf.vertex(m, px + ax * outer, y, pz + az * outer).color(solid);
            buf.vertex(m, px + bx * outer, y, pz + bz * outer).color(solid);
            buf.vertex(m, px + bx * inner, y, pz + bz * inner).color(clear);
            buf.vertex(m, px + ax * inner, y, pz + az * inner).color(clear);

            buf.vertex(m, px + ax * inner, y, pz + az * inner).color(clear);
            buf.vertex(m, px + bx * inner, y, pz + bz * inner).color(clear);
            buf.vertex(m, px + bx * outer, y, pz + bz * outer).color(solid);
            buf.vertex(m, px + ax * outer, y, pz + az * outer).color(solid);
        }
        matrices.pop();
    }
}
