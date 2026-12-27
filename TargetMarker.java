package ua.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Кольцо вокруг того, на кого навёл прицел. Сквозь стены не видно. */
final class TargetMarker {
    private static LivingEntity target;
    private static long seen;

    /** Цель под прицелом, держится ещё 1.2 с, пока её реально видно. */
    static LivingEntity target() {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null) return target = null;
        long now = System.currentTimeMillis();
        if (mc.targetedEntity instanceof LivingEntity l && !l.isInvisible()) {
            target = l;
            seen = now;
        } else if (target != null && (now - seen > 1200 || !target.isAlive()
                || target.isInvisible() || target.getWorld() != mc.world || !mc.player.canSee(target))) {
            target = null;
        }
        return target;
    }

    static void init() {
        WorldRenderEvents.AFTER_ENTITIES.register(TargetMarker::render);
    }

    private static void render(WorldRenderContext ctx) {
        LivingEntity e = target();
        float show = Ui.anim("marker", e != null && Extras.flag("targetMarker") ? 1 : 0);
        if (e == null || show < 0.02f) return;
        Vec3d p = e.getLerpedPos(ctx.tickCounter().getTickDelta(false))
                .subtract(ctx.camera().getPos());
        double time = System.currentTimeMillis() / 450.0;
        float wave = (float) Math.sin(time);
        float y = (float) p.y + e.getHeight() * (wave * 0.5f + 0.5f);
        // шлейф тянется против движения кольца
        float tail = (float) -Math.cos(time) * 0.35f;
        float radius = e.getWidth() * 0.8f + (1 - show) * 0.5f;

        var matrices = ctx.matrixStack();
        matrices.push();
        Matrix4f m = matrices.peek().getPositionMatrix();
        VertexConsumer buf = ctx.consumers().getBuffer(RenderLayer.getLightning());
        int points = 48;
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points, b = Math.PI * 2 * (i + 1) / points;
            float x1 = (float) (p.x + Math.cos(a) * radius), z1 = (float) (p.z + Math.sin(a) * radius);
            float x2 = (float) (p.x + Math.cos(b) * radius), z2 = (float) (p.z + Math.sin(b) * radius);
            int color = Ui.flow(i * 6);
            int solid = Ui.alpha(color, (int) (170 * show)), clear = Ui.alpha(color, 0);
            quad(buf, m, x1, z1, x2, z2, y, y + tail, solid, clear);
        }
        matrices.pop();
    }

    /** Две стороны, чтобы кольцо было видно и снаружи, и изнутри. */
    private static void quad(VertexConsumer buf, Matrix4f m, float x1, float z1, float x2, float z2,
                             float y, float end, int solid, int clear) {
        buf.vertex(m, x1, y, z1).color(solid);
        buf.vertex(m, x2, y, z2).color(solid);
        buf.vertex(m, x2, end, z2).color(clear);
        buf.vertex(m, x1, end, z1).color(clear);

        buf.vertex(m, x1, end, z1).color(clear);
        buf.vertex(m, x2, end, z2).color(clear);
        buf.vertex(m, x2, y, z2).color(solid);
        buf.vertex(m, x1, y, z1).color(solid);
    }
}
