package ua.visuals;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.ActionResult;

/** Времена года поверх экрана и хитмаркер. */
final class Seasons {
    private static final String[] NAMES = {"Off", "Winter", "Spring", "Summer", "Autumn"};
    private static final int[][] COLORS = {
            {},
            {0xFFFFFFFF, 0xFFD6ECFF},
            {0xFFFFB7D5, 0xFFFF8FBF},
            {0xFFFFE680, 0xFFFFC94D},
            {0xFFE8842C, 0xFFC0431F, 0xFFD9A520}};
    private static final int[] TINTS = {0, 0x2899C8FF, 0x18FF9AC8, 0x20FFC640, 0x24E07020};
    private static long hitTime;

    private static int current() {
        return Math.floorMod((int) Extras.number("season", 0), NAMES.length);
    }

    static boolean active() {
        return current() != 0;
    }

    static String label() {
        return "Season: " + NAMES[current()];
    }

    static void next() {
        Extras.set("season", (double) ((current() + 1) % NAMES.length));
    }

    static void init() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && player == MinecraftClient.getInstance().player) {
                hitTime = System.currentTimeMillis();
            }
            return ActionResult.PASS;
        });
    }

    /** Снежинки, лепестки, солнечные искры или листья. */
    static void draw(DrawContext ctx) {
        int s = current();
        if (s == 0) return;
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        ctx.fillGradient(0, 0, w, h, TINTS[s], 0x00000000);
        double t = System.currentTimeMillis() / 1000.0;
        for (int i = 0; i < 45; i++) {
            double speed = (s == 3 ? -8 : 18) - (s == 3 ? i % 5 * 2 : -(i % 5 * 6));
            double sway = Math.sin(t * (0.8 + i % 3 * 0.3) + i) * (s == 1 ? 8 : 18);
            int x = (int) Math.floorMod((long) (i * 137.5 + sway + (s == 4 ? t * 9 : 0)), (long) w);
            int y = (int) Math.floorMod((long) (i * 61.7 + t * speed), (long) h);
            int color = Ui.alpha(COLORS[s][i % COLORS[s].length], 0xB0);
            if (s == 1) {
                ctx.fill(x - 2, y, x + 3, y + 1, color);
                ctx.fill(x, y - 2, x + 1, y + 3, color);
            } else if (s == 3) {
                Ui.round(ctx, x - 2, y - 2, 5, 5, 2, Ui.alpha(color, 0x40));
                ctx.fill(x, y, x + 1, y + 1, color);
            } else {
                int flip = (int) (t * 3 + i) % 2;
                ctx.fill(x, y, x + 3 + flip, y + 2, color);
                ctx.fill(x + 1, y + 2, x + 4 + flip, y + 4 - flip, color);
            }
        }
    }

    static void hitMarker(DrawContext ctx) {
        long life = System.currentTimeMillis() - hitTime;
        if (!Extras.flag("hitMarker") || life > 250) return;
        int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
        int color = Ui.alpha(Ui.accent(), (int) (255 * (1 - life / 250f)));
        for (int i = 4; i < 9; i++) {
            ctx.fill(cx - i, cy - i, cx - i + 1, cy - i + 1, color);
            ctx.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, color);
            ctx.fill(cx - i, cy + i, cx - i + 1, cy + i + 1, color);
            ctx.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, color);
        }
    }
}
