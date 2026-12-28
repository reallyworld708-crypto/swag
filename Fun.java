package ua.visuals;

import java.util.ArrayDeque;
import java.util.Deque;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.math.BlockPos;

/** Десять ещё визуалов: всё только на твоём экране. */
final class Fun {
    private static final Deque<Integer> fps = new ArrayDeque<>();
    private static BlockPos deathPos;
    private static boolean wasDead;
    private static int age;

    static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null || mc.world == null) return;
            age++;
            if (age % 5 == 0) {
                fps.addLast(mc.getCurrentFps());
                while (fps.size() > 60) fps.removeFirst();
            }
            boolean dead = p.getHealth() <= 0;
            if (dead && !wasDead) deathPos = p.getBlockPos();
            wasDead = dead;

            if (Extras.flag("stepDust") && p.isSprinting() && p.isOnGround() && age % 2 == 0) {
                var r = p.getRandom();
                for (int i = 0; i < 2; i++) {
                    dust(mc, p.getX() + r.nextGaussian() * 0.2, p.getY() + 0.1,
                            p.getZ() + r.nextGaussian() * 0.2, 0.7f, i == 0 ? Ui.accent() : Ui.accent2());
                }
            }
            if (Extras.flag("orbit") && !mc.options.getPerspective().isFirstPerson()) {
                for (int i = 0; i < 3; i++) {
                    double a = age * 0.12 + i * Math.PI * 2 / 3;
                    dust(mc, p.getX() + Math.cos(a) * 0.9, p.getY() + 1.0 + Math.sin(age * 0.05 + i) * 0.5,
                            p.getZ() + Math.sin(a) * 0.9, 0.6f, Ui.flow(i * 60));
                }
            }
        });
        HudRenderCallback.EVENT.register((ctx, tick) -> draw(ctx));
    }

    private static void dust(MinecraftClient mc, double x, double y, double z, float size, int color) {
        mc.particleManager.addParticle(new DustParticleEffect(color & 0x00FFFFFF, size), x, y, z, 0, 0, 0);
    }

    private static void draw(DrawContext ctx) {
        var mc = MinecraftClient.getInstance();
        var p = mc.player;
        if (p == null || mc.world == null || mc.options.hudHidden || mc.currentScreen != null) return;
        var font = mc.textRenderer;
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        int cx = sw / 2, cy = sh / 2;

        if (Extras.flag("vignette")) {
            int edge = Ui.alpha(Ui.accent(), 0x40);
            ctx.fillGradient(0, 0, sw, sh / 6, edge, 0);
            ctx.fillGradient(0, sh - sh / 6, sw, sh, 0, edge);
        }
        if (Extras.flag("pulseCrosshair")) {
            float pulse = (float) (Math.sin(System.currentTimeMillis() / 300.0) * 0.5 + 0.5);
            int r = 6 + (int) (pulse * 3);
            Ui.round(ctx, cx - r, cy - r, r * 2, r * 2, r, Ui.alpha(Ui.flow(0), 0x28));
        }
        if (Extras.flag("fpsGraph")) {
            int x = 6, y = sh - 140, i = 0;
            Ui.panel(ctx, x, y, 124, 32);
            for (int v : fps) {
                int h = Math.min(28, v / 5);
                ctx.fill(x + 2 + i * 2, y + 30 - h, x + 3 + i * 2, y + 30,
                        Ui.mix(0xFFFF5566, 0xFF55E08A, Math.min(1f, v / 120f)));
                i++;
            }
        }
        if (Extras.flag("rotation")) {
            String s = String.format("Yaw %.0f  Pitch %.0f", p.getYaw(), p.getPitch());
            ctx.drawTextWithShadow(font, s, sw - font.getWidth(s) - 6, sh - 14, 0xFFB0B0C0);
        }
        ItemStack held = p.getMainHandStack();
        if (Extras.flag("heldInfo") && !held.isEmpty()) {
            String s = held.getName().getString();
            if (held.isDamageable()) s += "  " + (held.getMaxDamage() - held.getDamage()) + "/" + held.getMaxDamage();
            ctx.drawCenteredTextWithShadow(font, s, cx, sh - 62, 0xFFE0E0F0);
        }
        if (Extras.flag("durabilityWarn") && held.isDamageable()
                && held.getMaxDamage() - held.getDamage() < held.getMaxDamage() * 0.1f) {
            if (System.currentTimeMillis() / 400 % 2 == 0) {
                ctx.drawCenteredTextWithShadow(font, "LOW DURABILITY", cx, cy + 50, 0xFFFF5566);
            }
        }
        if (Extras.flag("invFull") && p.getInventory().getEmptySlot() == -1) {
            ctx.drawCenteredTextWithShadow(font, "INVENTORY FULL", cx, cy + 62, 0xFFFFB547);
        }
        if (Extras.flag("deathCoords") && deathPos != null) {
            String s = "Death " + deathPos.getX() + " " + deathPos.getY() + " " + deathPos.getZ();
            ctx.drawTextWithShadow(font, s, 6, sh - 14, 0xFFFF8899);
        }
    }
}
