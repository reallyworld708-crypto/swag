package ua.visuals;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Погода только у тебя на экране: сервер и другие игроки её не видят. */
final class Weather {
    private static final String[] NAMES = {"Off", "Clear", "Rain", "Thunderstorm", "Snow", "Hail"};
    private static boolean forced;

    private static int current() {
        return Math.floorMod((int) Extras.number("weather", 0), NAMES.length);
    }

    static boolean active() {
        return current() != 0;
    }

    static String label() {
        return "Weather: " + NAMES[current()];
    }

    static void next() {
        Extras.set("weather", (double) ((current() + 1) % NAMES.length));
    }

    static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.world == null) return;
            int w = current();
            if (w == 0 && !forced) return;
            forced = w != 0;
            mc.world.setRainGradient(w == 2 || w == 3 ? 1 : 0);
            mc.world.setThunderGradient(w == 3 ? 1 : 0);
        });
        HudRenderCallback.EVENT.register((ctx, tick) -> draw(ctx));
    }

    private static void draw(DrawContext ctx) {
        var mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.options.hudHidden) return;
        int kind = current();
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        long now = System.currentTimeMillis();
        if (kind == 3) {
            // двойная вспышка молнии раз в 7 секунд
            long phase = now % 7000;
            if (phase < 90 || phase > 180 && phase < 240) ctx.fill(0, 0, w, h, 0x50DDE6FF);
        }
        if (kind < 4) return;
        boolean hail = kind == 5;
        double t = now / 1000.0;
        ctx.fillGradient(0, 0, w, h, hail ? 0x30708090 : 0x28BBD5FF, 0x00000000);
        for (int i = 0; i < (hail ? 60 : 90); i++) {
            double speed = hail ? 260 + i % 7 * 25 : 25 + i % 5 * 9;
            double drift = hail ? t * 30 : Math.sin(t + i) * 10;
            int x = (int) Math.floorMod((long) (i * 97.3 + drift), (long) w);
            int y = (int) Math.floorMod((long) (i * 53.9 + t * speed), (long) h);
            if (hail) {
                ctx.fill(x, y - 5, x + 1, y, 0x50DCEBFF);
                Ui.round(ctx, x - 1, y, 3, 3, 1, 0xE0EAF4FF);
            } else {
                int size = 1 + i % 3;
                Ui.round(ctx, x, y, size, size, size / 2, 0xC0FFFFFF);
            }
        }
    }
}
