package ua.visuals;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;

/** Косметические эффекты: всё видно только тебе. */
public final class Effects {
    private static boolean wasOnGround = true;
    private static LivingEntity lastHit;
    private static int lastHitAge, age;

    public static int skyColor() {
        return Ui.accent() & 0x00FFFFFF;
    }

    private static void dust(MinecraftClient mc, double x, double y, double z, float size, int color) {
        mc.particleManager.addParticle(new DustParticleEffect(color & 0x00FFFFFF, size), x, y, z, 0, 0, 0);
    }

    private static void ring(MinecraftClient mc, double x, double y, double z, double r, int points, float size) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            int color = Ui.mix(Ui.accent(), Ui.accent2(), (float) Math.abs(Math.sin(a)));
            dust(mc, x + Math.cos(a) * r, y, z + Math.sin(a) * r, size, color);
        }
    }

    static void init() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (!world.isClient() || player != mc.player || !(entity instanceof LivingEntity target)) {
                return ActionResult.PASS;
            }
            lastHit = target;
            lastHitAge = age;
            if (Extras.flag("hitParticles")) {
                var r = player.getRandom();
                for (int i = 0; i < 18; i++) {
                    dust(mc, target.getX() + r.nextGaussian() * 0.35, target.getBodyY(0.6) + r.nextGaussian() * 0.35,
                            target.getZ() + r.nextGaussian() * 0.35, 0.9f, i % 2 == 0 ? Ui.accent() : Ui.accent2());
                }
            }
            if (Extras.flag("hitSound")) {
                player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5f, 1.6f);
            }
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null || mc.world == null || mc.isPaused()) {
                lastHit = null;
                return;
            }
            age++;
            var r = p.getRandom();
            boolean ground = p.isOnGround();
            if (Extras.flag("jumpCircle") && ground != wasOnGround) {
                ring(mc, p.getX(), p.getY() + 0.1, p.getZ(), ground ? 1.0 : 0.6, 36, 0.8f);
            }
            wasOnGround = ground;

            boolean moving = p.getVelocity().horizontalLengthSquared() > 0.005;
            if (Extras.flag("trails") && moving) {
                dust(mc, p.getX(), p.getY() + 0.25, p.getZ(), 1.0f, age % 10 < 5 ? Ui.accent() : Ui.accent2());
            }
            // Шляпа только от третьего лица, чтобы не закрывала обзор
            if (Extras.flag("chinaHat") && !mc.options.getPerspective().isFirstPerson() && age % 3 == 0) {
                double top = p.getY() + p.getHeight() + 0.05;
                for (int i = 0; i < 4; i++) {
                    ring(mc, p.getX(), top + i * 0.08, p.getZ(), 0.55 - i * 0.16, 20 - i * 4, 0.35f);
                }
            }
            if (Extras.flag("ambient") && age % 2 == 0) {
                dust(mc, p.getX() + (r.nextDouble() - 0.5) * 16, p.getY() + r.nextDouble() * 5,
                        p.getZ() + (r.nextDouble() - 0.5) * 16, 0.6f, Ui.accent());
            }
            if (lastHit != null && age - lastHitAge < 100) {
                if (lastHit.getHealth() <= 0) {
                    if (Extras.flag("killEffect")) {
                        for (int i = 0; i < 30; i++) {
                            dust(mc, lastHit.getX(), lastHit.getY() + i * 0.2, lastHit.getZ(), 1.4f,
                                    Ui.mix(Ui.accent(), Ui.accent2(), i / 30f));
                        }
                    }
                    lastHit = null;
                }
            } else {
                lastHit = null;
            }
        });
    }

    /** Атмосферный оттенок погоды и виньетка при низком здоровье. */
    static void overlay(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.options.hudHidden) return;
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        if (Extras.flag("weatherColor")) {
            int a = mc.world.isRaining() ? 0x38 : 0x18;
            ctx.fillGradient(0, 0, w, h, Ui.alpha(Ui.accent(), a), Ui.alpha(Ui.accent2(), a / 3));
        }
        if (Extras.flag("lowHealth") && mc.player.getHealth() <= 8) {
            float pulse = 0.6f + 0.4f * (float) Math.sin(System.currentTimeMillis() / 180.0);
            int red = Ui.alpha(0xFFFF2244, (int) (110 * pulse));
            ctx.fillGradient(0, 0, w, h / 4, red, 0x00FF2244);
            ctx.fillGradient(0, h - h / 4, w, h, 0x00FF2244, red);
        }
    }
}
