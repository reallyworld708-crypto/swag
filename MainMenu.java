package ua.visuals;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

/** Своё главное меню: анимированный фон и кнопки. */
public final class MainMenu {
    private static final String[] BUTTONS = {"Одиночная игра", "Сетевая игра", "Настройки", "Обычное меню", "Выход"};
    private static boolean vanilla;
    private static boolean registered;

    static void init() {
        register();
    }

    static void register() {
        if (registered) return;
        registered = true;
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!vanilla && mc.currentScreen != null && mc.currentScreen.getClass() == TitleScreen.class) {
                mc.setScreen(new Gui());
            }
        });
    }

    private static class Gui extends Screen {
        private final long opened = System.currentTimeMillis();

        private Gui() {
            super(Text.literal(Ui.NAME));
        }

        @Override
        public boolean shouldCloseOnEsc() {
            return false;
        }

        @Override
        public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
            double t = System.currentTimeMillis() / 1000.0;
            ctx.fillGradient(0, 0, width, height, 0xFF050506,
                    Ui.mix(0xFF050506, Ui.flow(0), 0.18f));
            // Волны внизу экрана
            for (int layer = 0; layer < 3; layer++) {
                int color = Ui.alpha(layer % 2 == 0 ? Ui.accent() : Ui.accent2(), 0x22 + layer * 0x0C);
                for (int x = 0; x < width; x += 3) {
                    int y = (int) (height * (0.70 + layer * 0.08)
                            + Math.sin(x / (55.0 + layer * 20) + t * (0.7 + layer * 0.35)) * 14);
                    ctx.fill(x, y, Math.min(x + 3, width), height, color);
                }
            }
            // Светящиеся точки, плывущие вверх
            for (int i = 0; i < 70; i++) {
                double speed = 8 + i % 7 * 4;
                int x = (int) ((i * 97.13 + Math.sin(t * 0.6 + i) * 12) % width);
                int y = (int) (height - (i * 53.7 + t * speed) % height);
                int size = 1 + i % 3 / 2;
                Ui.round(ctx, x - 1, y - 1, size + 2, size + 2, 2, Ui.alpha(Ui.accent(), 0x30));
                ctx.fill(x, y, x + size, y + size, Ui.alpha(Ui.accent2(), 0xB0));
            }
        }

        private int top() {
            return height / 2 - 50;
        }

        private boolean over(double mx, double my, int i) {
            int y = top() + i * 26;
            return mx >= width / 2 - 90 && mx < width / 2 + 90 && my >= y && my < y + 22;
        }

        /** Крупная пиксельная надпись RONALDO, не зависит от версии рендера. */
        private static void logo(DrawContext ctx, int center, int y) {
            String[][] letters = {
                    {"11110", "10001", "11110", "10010", "10001"},
                    {"01110", "10001", "10001", "10001", "01110"},
                    {"10001", "11001", "10101", "10011", "10001"},
                    {"01110", "10001", "11111", "10001", "10001"},
                    {"10000", "10000", "10000", "10000", "11111"},
                    {"11110", "10001", "10001", "10001", "11110"},
                    {"01110", "10001", "10001", "10001", "01110"}};
            int p = 4, x = center - (letters.length * 6 - 1) * p / 2;
            for (int l = 0; l < letters.length; l++) {
                for (int row = 0; row < 5; row++) {
                    for (int col = 0; col < 5; col++) {
                        if (letters[l][row].charAt(col) != '1') continue;
                        int px = x + (l * 6 + col) * p;
                        ctx.fill(px + 2, y + row * p + 2, px + p + 2, y + (row + 1) * p + 2, 0x66000000);
                        ctx.fill(px, y + row * p, px + p, y + (row + 1) * p, Ui.flow(l * 24 + col * 4));
                    }
                }
            }
        }

        @Override
        public void render(DrawContext ctx, int mx, int my, float delta) {
            super.render(ctx, mx, my, delta);

            Seasons.draw(ctx);
            logo(ctx, width / 2, top() - 44);
            ctx.drawCenteredTextWithShadow(textRenderer, "topчик 2 2", width / 2, top() - 17, 0xFFD8D8E4);
            ctx.drawTextWithShadow(textRenderer, Ui.NAME + "  " + Ui.VERSION,
                    width - textRenderer.getWidth(Ui.NAME + "  " + Ui.VERSION) - 6, height - 12, 0xFF6E6E78);

            Music.controls(ctx, width / 2 - Music.W / 2, height - Music.H - 6, mx, my);

            for (int i = 0; i < BUTTONS.length; i++) {
                float h = Ui.anim("menu." + i, over(mx, my, i) ? 1 : 0);
                int grow = (int) (h * 6);
                float in = Math.max(0f, Math.min(1f, (System.currentTimeMillis() - opened - i * 60) / 300f));
                int x = width / 2 - 90 - grow, y = top() + i * 26 + (int) ((1 - in) * (1 - in) * 18), w = 180 + grow * 2;
                Ui.panel(ctx, x, y, w, 22);
                Ui.round(ctx, x, y, w, 22, 5, Ui.alpha(Ui.accent(), (int) (h * 110)));
                Ui.bar(ctx, width / 2 - (int) (h * 40), y + 20, (int) (h * 80), 1);
                ctx.drawCenteredTextWithShadow(textRenderer, BUTTONS[i], width / 2, y + 7, -1);
            }
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button == 0 && Music.click(mx, my, width / 2 - Music.W / 2, height - Music.H - 6)) return true;
            for (int i = 0; button == 0 && i < BUTTONS.length; i++) {
                if (!over(mx, my, i)) continue;
                switch (i) {
                    case 0 -> client.setScreen(new SelectWorldScreen(this));
                    case 1 -> client.setScreen(new MultiplayerScreen(this));
                    case 2 -> client.setScreen(new OptionsScreen(this, client.options));
                    case 3 -> {
                        vanilla = true;
                        client.setScreen(new TitleScreen());
                    }
                    default -> client.scheduleStop();
                }
                return true;
            }
            return super.mouseClicked(mx, my, button);
        }
    }
}
