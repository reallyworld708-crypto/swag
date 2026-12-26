package ua.visuals;

import java.io.*;
import java.nio.file.*;
import java.util.*;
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
        loadConfig();
        Extras.init();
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
        HudRenderCallback.EVENT.register((ctx, tick) -> render(ctx));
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
        long now = System.currentTimeMillis();
        while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000) clicks.removeFirst();

        if (on("fps")) {
            var entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            lines.add("FPS " + mc.getCurrentFps() + " | Ping " + (entry == null ? 0 : entry.getLatency())
                    + " | CPS " + clicks.size());
        }
        if (on("coords")) {
            var pos = mc.player.getBlockPos();
            String biome = mc.world.getBiome(pos).getKey().map(k -> k.getValue().getPath()).orElse("?");
            lines.add("XYZ " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
            lines.add(biome + " | " + mc.player.getHorizontalFacing().asString());
        }
        if (on("effects")) {
            for (StatusEffectInstance e : mc.player.getStatusEffects()) {
                String time = e.isInfinite() ? "∞" : e.getDuration() / 20 + "s";
                lines.add(e.getEffectType().value().getName().getString() + " " + (e.getAmplifier() + 1) + " " + time);
            }
        }
    }

    private void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!hud || mc.player == null || mc.options.hudHidden) return;

        boolean down = mc.currentScreen == null && GLFW.glfwGetMouseButton(
                mc.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (down && !mouseWasDown) clicks.addLast(System.currentTimeMillis());
        mouseWasDown = down;

        if (!lines.isEmpty()) {
            int w = 0;
            for (String s : lines) w = Math.max(w, mc.textRenderer.getWidth(s));
            card(ctx, 4, 4, w + 14, 14);
            ctx.drawTextWithShadow(mc.textRenderer, "swag_visual", 11, 7, ACCENT);
            card(ctx, 4, 21, w + 14, lines.size() * 11 + 7);
            int y = 25;
            for (String s : lines) {
                ctx.drawTextWithShadow(mc.textRenderer, s, 11, y, 0xFFFFFFFF);
                y += 11;
            }
        }

        if (on("armor")) {
            int y = 28 + lines.size() * 11 + 6;
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack stack = mc.player.getEquippedStack(slot);
                if (stack.isEmpty()) continue;
                card(ctx, 4, y, 52, 18);
                ctx.drawItem(stack, 7, y + 1);
                if (stack.isDamageable()) {
                    int left = stack.getMaxDamage() - stack.getDamage();
                    int color = left * 4 < stack.getMaxDamage() ? 0xFFFF5566 : 0xFFFFFFFF;
                    ctx.drawTextWithShadow(mc.textRenderer, "" + left, 27, y + 5, color);
                }
                y += 20;
            }
        }

        if (on("keys")) {
            int x = ctx.getScaledWindowWidth() - 66;
            var o = mc.options;
            box(ctx, "W", o.forwardKey, x + 21, 4);
            box(ctx, "A", o.leftKey, x, 25);
            box(ctx, "S", o.backKey, x + 21, 25);
            box(ctx, "D", o.rightKey, x + 42, 25);
        }
    }

    private static final int ACCENT = 0xFFA875FF;

    private static void card(DrawContext ctx, int x, int y, int w, int h) {
        ctx.fill(x + 2, y, x + w - 2, y + h, 0xC0101018);
        ctx.fill(x + 1, y + 1, x + 2, y + h - 1, 0xC0101018);
        ctx.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, 0xC0101018);
        ctx.fill(x, y + 2, x + 1, y + h - 2, ACCENT);
    }

    private void box(DrawContext ctx, String label, KeyBinding k, int x, int y) {
        card(ctx, x, y, 19, 19);
        if (k.isPressed()) ctx.fill(x + 2, y + 1, x + 17, y + 18, 0xAAA875FF);
        ctx.drawTextWithShadow(MinecraftClient.getInstance().textRenderer, label, x + 7, y + 6, 0xFFFFFFFF);
    }

    static void save(String name, boolean value) {
        cfg.setProperty(name, "" + value);
        Path file = FabricLoader.getInstance().getConfigDir().resolve("swag_visual.properties");
        try (Writer w = Files.newBufferedWriter(file)) {
            cfg.store(w, null);
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    static class Menu extends Screen {
        private static final String[] TABS = {"HUD", "Visuals", "Utility"};
        private static final String[][] ITEMS = {
            {"hud", "fps", "coords", "effects", "armor", "keys"},
            {"nameTags", "fullbright", "crosshair", "timeChanger", "clearWeather", "noDynamicFov", "bigItems"},
            {"fpsBoost", "toggleSprint", "toggleSneak", "antiSpam", "compactTab", "compactBossbar",
             "hideScoreboard", "backgroundFpsLimit"}};
        private static final String[][] SERVERS = {{"HolyWorld", "\u00a7b"}, {"FunTime", "\u00a7c"}, {"ReallyWorld", "\u00a7a"}};
        private static int tab = 1;
        private boolean nameSettings;
        private final long opened = System.currentTimeMillis();

        Menu() {
            super(Text.literal("swag_visual"));
        }

        @Override
        public boolean shouldPause() {
            return false;
        }

        private int x() { return width / 2 - 160; }
        private int y() { return height / 2 - 105; }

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
            ctx.fill(0, 0, width, height, 0x80000000);
            card(ctx, x(), y(), 320, 210);
            ctx.fill(x() + 2, y(), x() + 88, y() + 210, 0x60000000);
            ctx.fillGradient(x() + 2, y(), x() + 318, y() + 2, ACCENT, 0xFF5BC8FF);
        }

        private boolean state(String n) {
            if (n.equals("hud")) return hud;
            if (n.equals("fullbright")) return fullbright;
            if (n.equals("toggleSprint")) return client.options.getSprintToggled().getValue();
            if (n.equals("toggleSneak")) return client.options.getSneakToggled().getValue();
            if (n.equals("bigItems")) return Extras.number("itemScale", 1) > 1;
            return tab == 0 ? on(n) : Extras.flag(n);
        }

        private void toggle(String n) {
            boolean next = !state(n);
            if (n.equals("hud")) hud = next;
            else if (n.equals("fullbright")) fullbright = next;
            else if (n.equals("toggleSprint")) client.options.getSprintToggled().setValue(next);
            else if (n.equals("toggleSneak")) client.options.getSneakToggled().setValue(next);
            else if (n.equals("bigItems")) Extras.set("itemScale", next ? 1.6 : 1.0);
            else if (tab == 0) save(n, next);
            else Extras.set(n, next);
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
            ctx.drawTextWithShadow(textRenderer, "swag_visual", x + 12, y + 12, ACCENT);
            for (int i = 0; i < TABS.length; i++) {
                int ty = y + 34 + i * 24;
                if (i == tab) card(ctx, x + 8, ty, 72, 20);
                ctx.drawTextWithShadow(textRenderer, TABS[i], x + 18, ty + 6, i == tab ? 0xFFFFFFFF : 0xFF8A8A99);
            }
            if (nameSettings) {
                ctx.drawTextWithShadow(textRenderer, "< Name Tags", x + 100, y + 14, ACCENT);
                for (int i = 0; i < 3; i++) {
                    int bx = x + 100 + i * 70;
                    card(ctx, bx, y + 40, 66, 20);
                    boolean sel = Extras.text("server", "HolyWorld").equals(SERVERS[i][0]);
                    ctx.drawCenteredTextWithShadow(textRenderer, (sel ? SERVERS[i][1] : "\u00a77") + SERVERS[i][0], bx + 33, y + 46, -1);
                }
                ctx.drawTextWithShadow(textRenderer, "Nick", x + 100, y + 80, 0xFF8A8A99);
                ctx.drawTextWithShadow(textRenderer, "Donate", x + 100, y + 120, 0xFF8A8A99);
                ctx.drawTextWithShadow(textRenderer, fakeName(), x + 100, y + 170, -1);
                return;
            }
            float anim = Math.min(1f, (System.currentTimeMillis() - opened) / 200f);
            for (int i = 0; i < ITEMS[tab].length; i++) {
                String n = ITEMS[tab][i];
                int ry = y + 10 + i * 24, rx = x + 96 + (int) ((1 - anim) * 20);
                boolean hover = mx >= x + 96 && mx < x + 312 && my >= ry && my < ry + 22;
                ctx.fill(rx, ry, rx + 216, ry + 22, hover ? 0x40A875FF : 0x25FFFFFF);
                ctx.drawTextWithShadow(textRenderer, n, rx + 8, ry + 7, -1);
                boolean active = state(n);
                int sx = rx + 186;
                card(ctx, sx, ry + 5, 24, 12);
                ctx.fill(sx + 2, ry + 6, sx + 22, ry + 16, active ? ACCENT : 0xFF34343E);
                int knob = active ? sx + 13 : sx + 3;
                ctx.fill(knob, ry + 7, knob + 8, ry + 15, -1);
            }
        }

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
            for (int i = 0; i < TABS.length; i++) {
                if (mx >= x + 8 && mx < x + 80 && my >= y + 34 + i * 24 && my < y + 54 + i * 24) {
                    tab = i;
                    nameSettings = false;
                    clearAndInit();
                    return true;
                }
            }
            if (nameSettings) {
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
            for (int i = 0; i < ITEMS[tab].length; i++) {
                int ry = y + 10 + i * 24;
                if (mx < x + 96 || mx >= x + 312 || my < ry || my >= ry + 22) continue;
                if (ITEMS[tab][i].equals("nameTags") && button == 1) {
                    nameSettings = true;
                    clearAndInit();
                } else {
                    toggle(ITEMS[tab][i]);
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
