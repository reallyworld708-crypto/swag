package ua.visuals;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.entity.LivingEntity;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public class Visuals implements ClientModInitializer {
    public static boolean hud = true, fullbright = false;
    public static KeyBinding zoom;
    private static final Properties cfg = new Properties();
    private final List<String> lines = new ArrayList<>();
    private final Deque<Long> clicks = new ArrayDeque<>();
    private boolean mouseWasDown;

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(name, code, "swag_visual"));
    }

    private static boolean on(String name) {
        return Boolean.parseBoolean(cfg.getProperty(name, "true"));
    }

    @Override
    public void onInitializeClient() {
        instance = this;
        loadConfig();
        for (int i = 0; i < Ui.THEME_NAMES.length; i++) {
            if (Ui.THEME_NAMES[i].equals(cfg.getProperty("theme"))) Ui.theme = i;
        }
        Extras.init();
        Effects.init();
        MainMenu.register();
        Music.init();
        More.init();
        Seasons.init();
        TargetMarker.init();
        Combat.init();
        Weather.init();
        ModList.init();
        InfoPack.init();
        Fun.init();
        Clean.init();
        zoom = key("Zoom", GLFW.GLFW_KEY_C);
        KeyBinding hudKey = key("Toggle HUD", GLFW.GLFW_KEY_H);
        KeyBinding brightKey = key("Toggle FullBright", GLFW.GLFW_KEY_B);

        KeyBinding menuKey = key("Open menu", GLFW.GLFW_KEY_RIGHT_SHIFT);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.wasPressed()) mc.setScreen(new Menu());
            while (hudKey.wasPressed()) hud = !hud;
            while (brightKey.wasPressed()) fullbright = !fullbright;
            if (hud && mc.player != null && mc.world != null) update(mc);
        });
        HudRenderCallback.EVENT.register((ctx, tick) -> {
            Effects.overlay(ctx);
            if (!MinecraftClient.getInstance().options.hudHidden) {
                Seasons.draw(ctx);
                Seasons.hitMarker(ctx);
            }
            More.overlay(ctx);
            render(ctx);
        });
    }

    private void loadConfig() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("swag_visual.properties");
        try {
            if (Files.exists(file)) {
                try (Reader r = Files.newBufferedReader(file)) { cfg.load(r); }
            } else {
                Files.writeString(file, "fps=true\ncoords=true\narmor=true\neffects=true\nkeys=true\n");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void update(MinecraftClient mc) {
        lines.clear();
        effects.clear();

        if (on("fps")) {
            var entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            lines.add("FPS " + mc.getCurrentFps() + "  •  " + (entry == null ? 0 : entry.getLatency()) + " ms");
        }
        if (on("coords")) {
            var pos = mc.player.getBlockPos();
            String biome = mc.world.getBiome(pos).getKey().map(k -> k.getValue().getPath()).orElse("?");
            lines.add("XYZ " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
            lines.add(biome + " | " + mc.player.getHorizontalFacing().asString());
        }
        if (on("effects")) {
            for (StatusEffectInstance e : mc.player.getStatusEffects()) {
                int sec = e.getDuration() / 20;
                String time = e.isInfinite() ? "∞" : String.format("%d:%02d", sec / 60, sec % 60);
                effects.add(e.getEffectType().value().getName().getString() + " " + (e.getAmplifier() + 1) + "  " + time);
            }
        }
    }

    private static final String[] ELEMENTS = {"info", "effects", "armor", "keys", "target", "music", "session"};
    private static final Map<String, int[]> bounds = new HashMap<>();
    private final List<String> effects = new ArrayList<>();
    private final Deque<Long> rightClicks = new ArrayDeque<>();
    private boolean rightWasDown;
    private static Visuals instance;

    private void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!hud || mc.player == null || mc.options.hudHidden || mc.currentScreen instanceof Editor) return;
        mouseWasDown = click(mc, GLFW.GLFW_MOUSE_BUTTON_LEFT, mouseWasDown, clicks);
        rightWasDown = click(mc, GLFW.GLFW_MOUSE_BUTTON_RIGHT, rightWasDown, rightClicks);
        renderHud(ctx, false);
    }


    private static boolean click(MinecraftClient mc, int button, boolean was, Deque<Long> queue) {
        long now = System.currentTimeMillis();
        boolean down = mc.currentScreen == null
                && GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), button) == GLFW.GLFW_PRESS;
        if (down && !was) queue.addLast(now);
        while (!queue.isEmpty() && now - queue.peekFirst() > 1000) queue.removeFirst();
        return down;
    }

    private void renderHud(DrawContext ctx, boolean preview) {
        bounds.clear();
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        element(ctx, "info", 6, 6, preview);
        element(ctx, "session", 6, sh - 90, preview);
        element(ctx, "music", sw / 2 - 70, 6, preview);
        element(ctx, "effects", 6, 82, preview);
        element(ctx, "armor", sw / 2 + 98, sh - 24, preview);
        element(ctx, "keys", sw - 72, 6, preview);
        element(ctx, "target", sw / 2 + 14, sh / 2 + 14, preview);
    }

    private void element(DrawContext ctx, String id, int dx, int dy, boolean preview) {
        boolean visible = id.equals("info") ? on("fps") || on("coords")
                : id.equals("session") ? Extras.flag("session") : on(id);
        if (!visible) return;
        String[] pos = cfg.getProperty("pos." + id, "").split(",");
        int x = dx, y = dy;
        if (pos.length == 2) {
            try {
                x = Integer.parseInt(pos[0]);
                y = Integer.parseInt(pos[1]);
            } catch (NumberFormatException ignored) {
            }
        }
        int[] last = sizes.getOrDefault(id, new int[]{60, 20});
        x = Math.max(0, Math.min(x, ctx.getScaledWindowWidth() - last[0]));
        y = Math.max(0, Math.min(y, ctx.getScaledWindowHeight() - last[1]));
        int[] size = switch (id) {
            case "info" -> info(ctx, x, y);
            case "session" -> More.session(ctx, x, y);
            case "music" -> preview || Music.playing() ? Music.widget(ctx, x, y) : null;
            case "effects" -> effects(ctx, x, y, preview);
            case "armor" -> armor(ctx, x, y, preview);
            case "keys" -> keys(ctx, x, y);
            default -> target(ctx, x, y, preview);
        };
        if (size == null) return;
        sizes.put(id, size);
        bounds.put(id, new int[]{x, y, size[0], size[1]});
    }

    private static final Map<String, int[]> sizes = new HashMap<>();

    private int[] info(DrawContext ctx, int x, int y) {
        var font = MinecraftClient.getInstance().textRenderer;
        int w = font.getWidth("swag visual");
        for (String s : lines) w = Math.max(w, font.getWidth(s));
        w += 16;
        int h = 19 + lines.size() * 11;
        Ui.panel(ctx, x, y, w, h);
        Ui.bar(ctx, x + 6, y + 15, w - 12, 1);
        Ui.title(ctx, font, "swag visual", x + 8, y + 5);
        for (int i = 0; i < lines.size(); i++) {
            ctx.drawTextWithShadow(font, lines.get(i), x + 8, y + 19 + i * 11, 0xFFD8D8E4);
        }
        return new int[]{w, h};
    }

    private int[] effects(DrawContext ctx, int x, int y, boolean preview) {
        var font = MinecraftClient.getInstance().textRenderer;
        List<String> list = effects.isEmpty() && preview ? List.of("Speed 2  1:30") : effects;
        if (list.isEmpty()) return null;
        int w = 0;
        for (String s : list) w = Math.max(w, font.getWidth(s));
        w += 18;
        for (int i = 0; i < list.size(); i++) {
            Ui.panel(ctx, x, y + i * 17, w, 15);
            Ui.round(ctx, x + 4, y + i * 17 + 4, 3, 7, 1, Ui.accent());
            ctx.drawTextWithShadow(font, list.get(i), x + 11, y + i * 17 + 4, -1);
        }
        return new int[]{w, list.size() * 17 - 2};
    }

    private int[] armor(DrawContext ctx, int x, int y, boolean preview) {
        var mc = MinecraftClient.getInstance();
        List<ItemStack> list = new ArrayList<>();
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = mc.player.getEquippedStack(slot);
            if (!stack.isEmpty()) list.add(stack);
        }
        if (list.isEmpty() && !preview) return null;
        int w = Math.max(1, list.size()) * 20 + 4;
        Ui.panel(ctx, x, y, w, 22);
        for (int i = 0; i < list.size(); i++) {
            ItemStack stack = list.get(i);
            int ix = x + 4 + i * 20;
            ctx.drawItem(stack, ix, y + 2);
            if (stack.isDamageable()) {
                float left = 1f - stack.getDamage() / (float) stack.getMaxDamage();
                Ui.round(ctx, ix, y + 19, 16, 2, 0, 0xFF2A2A33);
                Ui.round(ctx, ix, y + 19, Math.max(1, (int) (16 * left)), 2, 0,
                        Ui.mix(0xFFFF5566, 0xFF55E08A, left));
            }
        }
        return new int[]{w, 22};
    }

    private int[] keys(DrawContext ctx, int x, int y) {
        var o = MinecraftClient.getInstance().options;
        box(ctx, "W", "w", o.forwardKey.isPressed(), x + 22, y, 20);
        box(ctx, "A", "a", o.leftKey.isPressed(), x, y + 22, 20);
        box(ctx, "S", "s", o.backKey.isPressed(), x + 22, y + 22, 20);
        box(ctx, "D", "d", o.rightKey.isPressed(), x + 44, y + 22, 20);
        box(ctx, "L " + clicks.size(), "l", o.attackKey.isPressed(), x, y + 44, 31);
        box(ctx, "R " + rightClicks.size(), "r", o.useKey.isPressed(), x + 33, y + 44, 31);
        box(ctx, "___", "space", o.jumpKey.isPressed(), x, y + 66, 64);
        return new int[]{64, 86};
    }

    private void box(DrawContext ctx, String label, String id, boolean pressed, int x, int y, int w) {
        float t = Ui.anim("key." + id, pressed ? 1 : 0);
        Ui.panel(ctx, x, y, w, 20);
        Ui.round(ctx, x, y, w, 20, 5, Ui.alpha(Ui.accent(), (int) (t * 190)));
        ctx.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, label, x + w / 2, y + 6, -1);
    }

    /** Только то, на что игрок сам навёл прицел. */
    private int[] target(DrawContext ctx, int x, int y, boolean preview) {
        var mc = MinecraftClient.getInstance();
        LivingEntity e = TargetMarker.target();
        if (e == null && !preview) return null;
        String name = e == null ? "Target" : e.getName().getString();
        float hp = e == null ? 14 : e.getHealth(), max = e == null ? 20 : e.getMaxHealth();
        int w = Math.max(110, mc.textRenderer.getWidth(name) + 16);
        float part = Ui.anim("target.hp", Math.min(1f, hp / Math.max(1f, max)));
        float lag = Ui.anim("target.lag", part, 260f);
        Ui.panel(ctx, x, y, w, 34);
        ctx.drawTextWithShadow(mc.textRenderer, name, x + 8, y + 6, -1);
        ctx.drawTextWithShadow(mc.textRenderer, String.format("%.1f HP", hp), x + 8, y + 17, 0xFF9A9AAA);
        Ui.round(ctx, x + 8, y + 28, w - 16, 3, 1, 0xFF2A2A33);
        Ui.round(ctx, x + 8, y + 28, (int) ((w - 16) * lag), 3, 1, 0xFFE8E8F0);
        Ui.bar(ctx, x + 8, y + 28, (int) ((w - 16) * part), 3);
        return new int[]{w, 34};
    }

    static class Editor extends Screen {
        private String drag;
        private int offX, offY;

        Editor() {
            super(Text.literal("HUD editor"));
        }

        @Override
        public boolean shouldPause() {
            return false;
        }

        @Override
        public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        }

        @Override
        public void render(DrawContext ctx, int mx, int my, float delta) {
            super.render(ctx, mx, my, delta);
            instance.renderHud(ctx, true);
            for (int[] b : bounds.values()) {
                Ui.round(ctx, b[0], b[1], b[2], b[3], 5, Ui.alpha(Ui.accent(), 0x28));
            }
            ctx.drawCenteredTextWithShadow(textRenderer, "ЛКМ: тащить   ПКМ: сбросить   ESC: готово",
                    width / 2, height / 2 - 30, -1);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            for (String id : ELEMENTS) {
                int[] b = bounds.get(id);
                if (b == null || mx < b[0] || mx >= b[0] + b[2] || my < b[1] || my >= b[1] + b[3]) continue;
                if (button == 1) {
                    store("pos." + id, "");
                } else {
                    drag = id;
                    offX = (int) mx - b[0];
                    offY = (int) my - b[1];
                }
                return true;
            }
            return super.mouseClicked(mx, my, button);
        }

        @Override
        public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
            if (drag == null) return false;
            cfg.setProperty("pos." + drag, ((int) mx - offX) + "," + ((int) my - offY));
            return true;
        }

        @Override
        public boolean mouseReleased(double mx, double my, int button) {
            if (drag != null) store("pos." + drag, cfg.getProperty("pos." + drag, ""));
            drag = null;
            return true;
        }
    }

    static void save(String name, boolean value) {
        store(name, "" + value);
    }

    static void store(String name, String value) {
        cfg.setProperty(name, value);
        Path file = FabricLoader.getInstance().getConfigDir().resolve("swag_visual.properties");
        try (Writer w = Files.newBufferedWriter(file)) {
            cfg.store(w, null);
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    static class Menu extends Screen {
        private static final String[] TABS = {"HUD", "Visuals", "Utility", "Effects", "More", "Combat", "Info", "Fun", "Clean"};
        private static final String[][] ITEMS = {
            {"hud", "fps", "coords", "effects", "armor", "keys", "target", "music"},
            {"nameTags", "fullbright", "crosshair", "timeChanger", "clearWeather", "noDynamicFov", "bigItems", "weatherColor", "weather"},
            {"fpsBoost", "toggleSprint", "toggleSneak", "antiSpam", "compactTab", "compactBossbar",
             "hideScoreboard", "backgroundFpsLimit"},
            {"jumpCircle", "trails", "hitParticles", "hitSound", "killEffect", "chinaHat", "ambient", "lowHealth"},
            {"fireflies", "notifications", "potionAlert", "armorAlert", "session", "season", "hitMarker", "moduleList"},
            {"targetMarker", "combo", "cooldownBar", "hitWave"},
            {"compass", "clock", "speed", "dayCounter", "lightLevel", "saturation", "memory",
             "totemCount", "arrowCount", "damageFlash"},
            {"stepDust", "orbit", "vignette", "pulseCrosshair", "fpsGraph", "rotation", "heldInfo",
             "durabilityWarn", "invFull", "deathCoords"},
            {"noFire", "noUnderwater", "noScreenOverlays", "noPortal", "noTotemAnim", "noHurtCam",
             "noBob", "noNausea"}};
        private static final String[][] SERVERS = {{"HolyWorld", "\u00a7b"}, {"FunTime", "\u00a7c"}, {"ReallyWorld", "\u00a7a"}};
        // Порядок как в SERVERS: HolyWorld, FunTime, ReallyWorld
        private static final String[][] RANKS = {
            {"GRIEFER", "MUSTANG", "GHAST", "WITHER", "KRAKEN", "DRAGON", "STINGER", "ETERNITY"},
            {"Барон", "Страж", "Герой", "Аспид", "Сквид", "Глава", "Элита", "Титан", "Принц", "Князь", "Герцог"},
            {"HERO", "TITAN", "AVENGER", "OVERLORD", "MAGISTER", "IMPERATOR", "DRAGON", "GOD"}};
        private static int tab = 1;

        private static void nextRank() {
            int server = 0;
            for (int i = 0; i < SERVERS.length; i++) {
                if (SERVERS[i][0].equals(Extras.text("server", "HolyWorld"))) server = i;
            }
            String[] list = RANKS[server];
            int next = 0;
            for (int i = 0; i < list.length; i++) {
                if (list[i].equals(Extras.text("rank", ""))) next = (i + 1) % list.length;
            }
            Extras.set("rank", list[next]);
        }
        private boolean nameSettings;
        private final long opened = System.currentTimeMillis();

        Menu() {
            super(Text.literal("swag_visual"));
        }

        @Override
        public boolean shouldPause() {
            return false;
        }

        private int x() { return width / 2 - 210; }
        private int y() {
            float left = 1f - Math.min(1f, (System.currentTimeMillis() - opened) / 260f);
            return height / 2 - 140 + (int) (left * left * left * 30);
        }
        private String query = "";

        /** Что показывать: вкладка или результаты поиска по всем вкладкам. */
        private List<String> visible() {
            if (query.isEmpty()) return List.of(ITEMS[tab]);
            List<String> found = new ArrayList<>();
            for (String[] group : ITEMS) {
                for (String n : group) {
                    if (n.toLowerCase(Locale.ROOT).contains(query) && found.size() < 10) found.add(n);
                }
            }
            return found;
        }

        private static String about(String n) {
            return switch (n) {
                case "hud" -> "Весь интерфейс";
                case "fps" -> "FPS и пинг";
                case "coords" -> "Координаты и биом";
                case "effects" -> "Активные эффекты";
                case "armor" -> "Прочность брони";
                case "keys" -> "Клавиши и CPS";
                case "target" -> "Панель цели";
                case "music" -> "Плеер на экране";
                case "jumpCircle" -> "Круг при прыжке";
                case "trails" -> "След за тобой";
                case "hitParticles" -> "Искры при ударе";
                case "hitSound" -> "Звук удара";
                case "killEffect" -> "Эффект убийства";
                case "chinaHat" -> "Шляпа (3-е лицо)";
                case "ambient" -> "Частицы вокруг";
                case "lowHealth" -> "Мало здоровья";
                case "targetMarker" -> "Кольцо на цели";
                case "combo" -> "Счётчик ударов";
                case "cooldownBar" -> "Перезарядка удара";
                case "hitWave" -> "Волна от удара";
                case "moduleList" -> "Список функций";
                case "compass" -> "Компас сверху";
                case "clock" -> "Настоящее время";
                case "speed" -> "Скорость бега";
                case "dayCounter" -> "День в мире";
                case "lightLevel" -> "Уровень света";
                case "saturation" -> "Насыщение";
                case "memory" -> "Память игры";
                case "totemCount" -> "Сколько тотемов";
                case "arrowCount" -> "Сколько стрел";
                case "damageFlash" -> "Вспышка при уроне";
                case "stepDust" -> "Пыль при беге";
                case "orbit" -> "Огни вокруг тебя";
                case "vignette" -> "Цветная рамка";
                case "pulseCrosshair" -> "Пульс прицела";
                case "fpsGraph" -> "График FPS";
                case "rotation" -> "Yaw и Pitch";
                case "heldInfo" -> "Предмет в руке";
                case "durabilityWarn" -> "Сломается скоро";
                case "invFull" -> "Нет места";
                case "deathCoords" -> "Где умер";
                case "noFire" -> "Без огня на экране";
                case "noUnderwater" -> "Без воды на экране";
                case "noScreenOverlays" -> "Без тыквы и снега";
                case "noPortal" -> "Без эффекта портала";
                case "noTotemAnim" -> "Без анимации тотема";
                case "noHurtCam" -> "Без тряски от урона";
                case "noBob" -> "Без покачивания";
                case "noNausea" -> "Без тошноты";
                case "weather" -> "Клик: следующая";
                case "season" -> "Клик: следующий";
                case "nameTags" -> "ПКМ: настройки";
                default -> "Вкл / выкл";
            };
        }

        @Override
        public boolean charTyped(char c, int modifiers) {
            if (nameSettings) return super.charTyped(c, modifiers);
            if (query.length() < 16 && Character.isLetterOrDigit(c)) query += Character.toLowerCase(c);
            return true;
        }

        @Override
        public boolean keyPressed(int code, int scan, int modifiers) {
            if (!nameSettings && code == GLFW.GLFW_KEY_BACKSPACE && !query.isEmpty()) {
                query = query.substring(0, query.length() - 1);
                return true;
            }
            return super.keyPressed(code, scan, modifiers);
        }

        @Override
        protected void init() {
            if (!nameSettings) return;
            field(y() + 92, "nick", client.getSession().getUsername());
            field(y() + 132, "rank", "PREMIUM");
        }

        private void field(int fy, String name, String def) {
            TextFieldWidget f = new TextFieldWidget(textRenderer, x() + 100, fy, 200, 18, Text.literal(name));
            f.setMaxLength(24);
            f.setText(Extras.text(name, def));
            f.setChangedListener(s -> Extras.set(name, s));
            addDrawableChild(f);
        }

        @Override
        public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
            float open = Math.min(1f, (System.currentTimeMillis() - opened) / 200f);
            ctx.fill(0, 0, width, height, (int) (0x90 * open) << 24);
            ctx.fillGradient(0, height / 2, width, height, 0, Ui.alpha(Ui.accent(), (int) (70 * open)));
            Ui.panel(ctx, x(), y(), 420, 250);
            Ui.round(ctx, x() + 4, y() + 4, 84, 242, 6, 0x40000000);
        }

        private boolean state(String n) {
            if (n.equals("hud")) return hud;
            if (n.equals("fullbright")) return fullbright;
            if (n.equals("toggleSprint")) return client.options.getSprintToggled().getValue();
            if (n.equals("toggleSneak")) return client.options.getSneakToggled().getValue();
            if (n.equals("bigItems")) return Extras.number("itemScale", 1) > 1;
            if (n.equals("season")) return Seasons.active();
            if (n.equals("weather")) return Weather.active();
            return List.of(ITEMS[0]).contains(n) ? on(n) : Extras.flag(n);
        }

        private void toggle(String n) {
            if (n.equals("season")) {
                Seasons.next();
                More.push(Seasons.label());
                return;
            }
            if (n.equals("weather")) {
                Weather.next();
                More.push(Weather.label());
                return;
            }
            boolean next = !state(n);
            if (n.equals("hud")) hud = next;
            else if (n.equals("fullbright")) fullbright = next;
            else if (n.equals("toggleSprint")) client.options.getSprintToggled().setValue(next);
            else if (n.equals("toggleSneak")) client.options.getSneakToggled().setValue(next);
            else if (n.equals("bigItems")) Extras.set("itemScale", next ? 1.6 : 1.0);
            else if (List.of(ITEMS[0]).contains(n)) save(n, next);
            else Extras.set(n, next);
            More.push(n + (next ? " включён" : " выключен"));
            if (n.equals("fpsBoost")) {
                client.options.getEntityShadows().setValue(!next);
                client.options.getEntityDistanceScaling().setValue(next ? 0.5 : 1.0);
            }
            if (n.equals("noDynamicFov") && !next) client.options.getFovEffectScale().setValue(1.0);
        }

        @Override
        public void render(DrawContext ctx, int mx, int my, float delta) {
            super.render(ctx, mx, my, delta);
            int x = x(), y = y();
            Music.controls(ctx, x + 50, y + 256, mx, my);
            Ui.title(ctx, textRenderer, "swag visual", x + 12, y + 12);
            ctx.drawTextWithShadow(textRenderer, "Theme", x + 12, y + 150, 0xFF8A8A99);
            for (int i = 0; i < Ui.THEME_NAMES.length; i++) {
                int saved = Ui.theme;
                Ui.theme = i;
                int color = Ui.accent();
                Ui.theme = saved;
                if (i == saved) Ui.round(ctx, x + 9 + i * 14, y + 163, 12, 12, 6, -1);
                Ui.round(ctx, x + 11 + i * 14, y + 165, 8, 8, 4, color);
            }
            Ui.round(ctx, x + 8, y + 180, 72, 20, 5, 0x30FFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, "Edit HUD", x + 44, y + 186, -1);
            for (int i = 0; i < TABS.length; i++) {
                int ty = y + 32 + i * 12;
                float sel = Ui.anim("tab." + i, i == tab ? 1 : 0);
                Ui.round(ctx, x + 8, ty, 72, 11, 5, Ui.alpha(Ui.accent(), (int) (sel * 80)));
                ctx.drawTextWithShadow(textRenderer, TABS[i], x + 18, ty + 2, i == tab ? 0xFFFFFFFF : 0xFF8A8A99);
            }
            if (nameSettings) {
                ctx.drawTextWithShadow(textRenderer, "< Name Tags", x + 100, y + 14, Ui.accent());
                for (int i = 0; i < 3; i++) {
                    int bx = x + 100 + i * 70;
                    Ui.panel(ctx, bx, y + 40, 66, 20);
                    boolean sel = Extras.text("server", "HolyWorld").equals(SERVERS[i][0]);
                    ctx.drawCenteredTextWithShadow(textRenderer, (sel ? SERVERS[i][1] : "\u00a77") + SERVERS[i][0], bx + 33, y + 46, -1);
                }
                ctx.drawTextWithShadow(textRenderer, "Nick", x + 100, y + 80, 0xFF8A8A99);
                ctx.drawTextWithShadow(textRenderer, "Donate", x + 100, y + 120, 0xFF8A8A99);
                ctx.drawTextWithShadow(textRenderer, fakeName(), x + 100, y + 170, -1);
                ctx.drawTextWithShadow(textRenderer, "Клик по нику: следующий донат", x + 100, y + 186, 0xFF8A8A99);
                return;
            }
            ctx.drawTextWithShadow(textRenderer, query.isEmpty() ? "Поиск: просто печатай" : "Поиск: " + query + "_",
                    x + 100, y + 14, query.isEmpty() ? 0xFF6E6E80 : -1);
            Ui.bar(ctx, x + 100, y + 27, 308, 1);
            List<String> list = visible();
            for (int i = 0; i < list.size(); i++) {
                String n = list.get(i);
                float slide = Math.max(0f, Math.min(1f, (System.currentTimeMillis() - opened - i * 35) / 240f));
                int rx = cardX(i), ry = cardY(i) + (int) ((1 - slide) * (1 - slide) * 24);
                boolean hover = mx >= rx && mx < rx + 152 && my >= ry && my < ry + 36;
                float h = Ui.anim("hover." + n, hover ? 1 : 0);
                float t = Ui.anim("switch." + n, state(n) ? 1 : 0, 90f);
                Ui.round(ctx, rx - 1, ry - 1, 154, 38, 7, Ui.alpha(Ui.accent(), (int) (t * 90 + h * 60)));
                Ui.round(ctx, rx, ry, 152, 36, 6, Ui.mix(0xF0171720, 0xF0262633, h));
                Ui.round(ctx, rx, ry + 8, 3, 20, 1, Ui.alpha(Ui.flow(i * 12), (int) (t * 255)));
                ctx.drawTextWithShadow(textRenderer, n.equals("season") ? Seasons.label() : n.equals("weather") ? Weather.label() : n,
                        rx + 9, ry + 8, Ui.mix(0xFFA0A0B0, 0xFFFFFFFF, t));
                ctx.drawTextWithShadow(textRenderer, about(n), rx + 9, ry + 21, 0xFF6E6E80);
                int sx = rx + 124;
                Ui.round(ctx, sx, ry + 7, 22, 11, 5, Ui.mix(0xFF34343E, Ui.accent(), t));
                Ui.round(ctx, sx + 2 + (int) (11 * t), ry + 9, 7, 7, 3, -1);
            }
        }

        private int cardX(int i) { return x() + 100 + i % 2 * 156; }

        private int cardY(int i) { return y() + 36 + i / 2 * 42; }

        static String fakeName() {
            String server = Extras.text("server", "HolyWorld");
            String color = SERVERS[0][1];
            for (String[] s : SERVERS) if (s[0].equals(server)) color = s[1];
            String me = MinecraftClient.getInstance().getSession().getUsername();
            return color + "[" + Extras.text("rank", "PREMIUM") + "] \u00a7f" + Extras.text("nick", me);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            int x = x(), y = y();
            if (button == 0 && Music.click(mx, my, x + 50, y + 256)) return true;
            for (int i = 0; i < Ui.THEME_NAMES.length; i++) {
                if (mx >= x + 9 + i * 14 && mx < x + 23 + i * 14 && my >= y + 163 && my < y + 177) {
                    Ui.theme = i;
                    store("theme", Ui.THEME_NAMES[i]);
                    return true;
                }
            }
            if (mx >= x + 8 && mx < x + 80 && my >= y + 180 && my < y + 200) {
                client.setScreen(new Editor());
                return true;
            }
            for (int i = 0; i < TABS.length; i++) {
                if (mx >= x + 8 && mx < x + 80 && my >= y + 32 + i * 12 && my < y + 43 + i * 12) {
                    tab = i;
                    query = "";
                    nameSettings = false;
                    clearAndInit();
                    return true;
                }
            }
            if (nameSettings) {
                if (mx >= x + 100 && mx < x + 312 && my >= y + 164 && my < y + 182) {
                    nextRank();
                    clearAndInit();
                    return true;
                }
                if (my >= y + 8 && my < y + 26 && mx >= x + 96 && mx < x + 180) {
                    nameSettings = false;
                    clearAndInit();
                    return true;
                }
                for (int i = 0; i < 3; i++) {
                    if (mx >= x + 100 + i * 70 && mx < x + 166 + i * 70 && my >= y + 40 && my < y + 60) {
                        Extras.set("server", SERVERS[i][0]);
                        return true;
                    }
                }
                return super.mouseClicked(mx, my, button);
            }
            List<String> list = visible();
            for (int i = 0; i < list.size(); i++) {
                int rx = cardX(i), ry = cardY(i);
                if (mx < rx || mx >= rx + 152 || my < ry || my >= ry + 36) continue;
                if (list.get(i).equals("nameTags") && button == 1) {
                    nameSettings = true;
                    clearAndInit();
                } else {
                    toggle(list.get(i));
                }
                return true;
            }
            return super.mouseClicked(mx, my, button);
        }
    }

    public static String replaceName(String s) {
        var mc = MinecraftClient.getInstance();
        if (mc == null || mc.getSession() == null || !Extras.flag("nameTags")) return s;
        String me = mc.getSession().getUsername();
        return me.isEmpty() || !s.contains(me) ? s : s.replace(me, Menu.fakeName() + "\u00a7r");
    }
}
