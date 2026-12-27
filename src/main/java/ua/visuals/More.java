package ua.visuals;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.DustParticleEffect;

/** Светлячки, уведомления и статистика сессии. */
final class More {
    private record Note(String text, long time) {}

    private static final List<Note> notes = new ArrayList<>();
    private static final List<String> warned = new ArrayList<>();
    private static final long start = System.currentTimeMillis();
    private static int age;

    static void push(String text) {
        if (!Extras.flag("notifications")) return;
        notes.add(new Note(text, System.currentTimeMillis()));
        if (notes.size() > 5) notes.remove(0);
    }

    /** Предупреждает один раз, пока условие не исчезнет. */
    private static void warn(String key, boolean bad, String text) {
        if (!bad) {
            warned.remove(key);
        } else if (!warned.contains(key)) {
            warned.add(key);
            notes.add(new Note(text, System.currentTimeMillis()));
        }
    }

    static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null || mc.world == null || mc.isPaused()) return;
            age++;
            var r = p.getRandom();
            if (Extras.flag("fireflies") && age % 4 == 0) {
                double x = p.getX() + (r.nextDouble() - 0.5) * 20;
                double y = p.getY() + 0.5 + r.nextDouble() * 3;
                double z = p.getZ() + (r.nextDouble() - 0.5) * 20;
                int color = (r.nextBoolean() ? Ui.accent() : Ui.accent2()) & 0x00FFFFFF;
                mc.particleManager.addParticle(new DustParticleEffect(color, 0.7f), x, y, z, 0, 0, 0);
            }
            if (age % 10 != 0) return;
            for (var e : p.getStatusEffects()) {
                String name = e.getEffectType().value().getName().getString();
                warn("potion." + name, Extras.flag("potionAlert") && !e.isInfinite() && e.getDuration() < 200,
                        name + " заканчивается");
            }
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack s = p.getEquippedStack(slot);
                boolean low = s.isDamageable() && s.getDamage() > s.getMaxDamage() * 0.9;
                warn("armor." + slot, Extras.flag("armorAlert") && low, "Ломается: " + s.getName().getString());
            }
        });
    }

    static void overlay(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        long now = System.currentTimeMillis();
        notes.removeIf(n -> now - n.time > 3000);
        int y = ctx.getScaledWindowHeight() - 60;
        for (int i = notes.size() - 1; i >= 0; i--) {
            Note n = notes.get(i);
            long life = now - n.time;
            float show = Math.min(1f, Math.min(life, 3000 - life) / 200f);
            int w = mc.textRenderer.getWidth(n.text) + 18;
            int x = ctx.getScaledWindowWidth() - (int) ((w + 6) * show);
            Ui.panel(ctx, x, y, w, 20);
            ctx.drawTextWithShadow(mc.textRenderer, n.text, x + 9, y + 6, -1);
            Ui.bar(ctx, x + 4, y + 18, (int) ((w - 8) * (1f - life / 3000f)), 1);
            y -= 24;
        }
    }

    /** Плашка: время в игре и скорость. */
    static int[] session(DrawContext ctx, int x, int y) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long s = (System.currentTimeMillis() - start) / 1000;
        var v = mc.player.getVelocity();
        String time = String.format("Сессия %d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
        String speed = String.format("Скорость %.1f б/с", Math.sqrt(v.x * v.x + v.z * v.z) * 20);
        int w = Math.max(mc.textRenderer.getWidth(time), mc.textRenderer.getWidth(speed)) + 16;
        Ui.panel(ctx, x, y, w, 30);
        ctx.drawTextWithShadow(mc.textRenderer, time, x + 8, y + 5, -1);
        ctx.drawTextWithShadow(mc.textRenderer, speed, x + 8, y + 17, 0xFFD8D8E4);
        return new int[]{w, 30};
    }
}
