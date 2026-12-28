package ua.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Список включённых функций справа: выезжает и переливается. */
final class ModList {
    private static final String[] NAMES = {
        "jumpCircle", "trails", "hitParticles", "hitSound", "killEffect", "chinaHat", "ambient",
        "lowHealth", "crosshair", "timeChanger", "clearWeather", "noDynamicFov", "weatherColor",
        "fireflies", "hitMarker", "targetMarker", "combo", "cooldownBar", "hitWave"};

    static void init() {
        HudRenderCallback.EVENT.register((ctx, tick) -> draw(ctx));
    }

    private static void draw(DrawContext ctx) {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || mc.currentScreen != null
                || !Extras.flag("moduleList")) return;
        var font = mc.textRenderer;
        List<String> list = new ArrayList<>(List.of(NAMES));
        // длинные сверху
        list.sort(Comparator.comparingInt((String s) -> font.getWidth(s)).reversed());
        int right = ctx.getScaledWindowWidth() - 4;
        float y = 100;
        int i = 0;
        for (String name : list) {
            float t = Ui.anim("list." + name, Extras.flag(name) ? 1 : 0, 110f);
            if (t < 0.03f) continue;
            int w = font.getWidth(name) + 8;
            int x = right - (int) (w * t);
            int top = (int) y;
            ctx.fill(x, top, x + w, top + 11, Ui.alpha(0xFF0D0D14, (int) (170 * t)));
            ctx.fill(x + w, top, x + w + 2, top + 11, Ui.flow(i * 14));
            ctx.drawTextWithShadow(font, name, x + 4, top + 2, Ui.flow(i * 14));
            y += 11 * t;
            i++;
        }
    }
}
