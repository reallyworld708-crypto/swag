package ua.visuals;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

/** Темы, скруглённые панели и анимации. */
final class Ui {
    static final String NAME = "Ronaldo topчик 2 2";
    static final String SHORT = "Ronaldo";
    static final String VERSION = "v1.0";
    static final String[] THEME_NAMES = {"Mono", "Violet", "Ice", "Rose", "Mint", "Amber"};
    private static final int[][] THEMES = {
        {0xFFFFFFFF, 0xFF8E8E98}, {0xFFA875FF, 0xFF5BC8FF}, {0xFF5BC8FF, 0xFFB5F3FF}, {0xFFFF6FA5, 0xFFFFB38A},
        {0xFF45E0A8, 0xFF5BC8FF}, {0xFFFFB547, 0xFFFF6B5B}};
    static int theme;

    private static final Map<String, float[]> anims = new HashMap<>();

    static int accent() { return THEMES[theme][0]; }

    static int accent2() { return THEMES[theme][1]; }

    static int mix(int a, int b, float t) {
        int out = 0;
        for (int s = 0; s <= 24; s += 8) {
            int ca = a >>> s & 255, cb = b >>> s & 255;
            out |= (int) (ca + (cb - ca) * t) << s;
        }
        return out;
    }

    static int alpha(int color, int a) { return color & 0x00FFFFFF | a << 24; }

    /** Плавно тянет значение к цели, скорость не зависит от FPS. */
    static float anim(String id, float target) {
        return anim(id, target, 60f);
    }

    static float anim(String id, float target, float speed) {
        long now = Util.getMeasuringTimeMs();
        float[] v = anims.computeIfAbsent(id, k -> new float[]{target, now});
        float dt = Math.min(100f, now - v[1]);
        v[0] += (target - v[0]) * (1f - (float) Math.exp(-dt / speed));
        v[1] = now;
        return v[0];
    }

    static void round(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        ctx.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * r - d * d));
            ctx.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            ctx.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
    }

    /** Переливающийся цвет темы. */
    static int flow(int offset) {
        double t = Util.getMeasuringTimeMs() / 700.0 - offset / 40.0;
        return mix(accent(), accent2(), (float) (Math.sin(t) * 0.5 + 0.5));
    }

    static void title(DrawContext ctx, TextRenderer font, String text, int x, int y) {
        for (int i = 0; i < text.length(); i++) {
            String c = text.substring(i, i + 1);
            ctx.drawTextWithShadow(font, c, x, y, flow(i * 8));
            x += font.getWidth(c);
        }
    }

    /** Горизонтальный градиент текущей темы. */
    static void bar(DrawContext ctx, int x, int y, int w, int h) {
        for (int i = 0; i < w; i += 2) {
            ctx.fill(x + i, y, x + Math.min(i + 2, w), y + h, flow(i));
        }
    }

    static void panel(DrawContext ctx, int x, int y, int w, int h) {
        for (int i = 4; i > 0; i--) {
            round(ctx, x - i, y - i, w + i * 2, h + i * 2, 6 + i, alpha(accent(), 0x0C));
        }
        round(ctx, x - 1, y - 1, w + 2, h + 2, 7, alpha(flow(0), 0x70));
        round(ctx, x, y, w, h, 6, 0xE60C0C0E);
        ctx.fillGradient(x + 3, y + 2, x + w - 3, y + Math.min(h - 2, 16), alpha(accent(), 0x28), 0);
    }
}
