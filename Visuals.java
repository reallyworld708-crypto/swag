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
        private static final String[] TITLES = {"HUD", "Visuals", "Utility"};
        private static final String[][] ITEMS = {
            {"hud", "fps", "coords", "effects", "armor", "keys"},
            {"fullbright", "crosshair", "timeChanger", "clearWeather", "noDynamicFov"},
            {"antiSpam", "compactTab", "compactBossbar", "hideScoreboard", "backgroundFpsLimit"}};

        Menu() {
            super(Text.literal("swag_visual"));
        }

        @Override
        public boolean shouldPause() {
            return false;
        }

        @Override
        public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
            ctx.fill(0, 0, width, height, 0x90000000);
        }

        private boolean state(int col, String n) {
            if (n.equals("hud")) return hud;
            if (n.equals("fullbright")) return fullbright;
            return col == 0 ? on(n) : Extras.flag(n);
        }

        private int left() {
            return width / 2 - 191;
        }

        @Override
        public void render(DrawContext ctx, int mx, int my, float delta) {
            super.render(ctx, mx, my, delta);
            int top = height / 2 - 70;
            ctx.drawCenteredTextWithShadow(textRenderer, "swag_visual", width / 2, top - 16, ACCENT);
            for (int c = 0; c < 3; c++) {
                int x = left() + c * 130;
                card(ctx, x, top, 122, 22 + ITEMS[c].length * 18);
                ctx.drawTextWithShadow(textRenderer, TITLES[c], x + 8, top + 7, ACCENT);
                for (int i = 0; i < ITEMS[c].length; i++) {
                    int y = top + 20 + i * 18;
                    boolean active = state(c, ITEMS[c][i]);
                    boolean hover = mx >= x && mx < x + 122 && my >= y && my < y + 18;
                    if (hover) ctx.fill(x + 3, y, x + 119, y + 17, 0x30FFFFFF);
                    ctx.drawTextWithShadow(textRenderer, ITEMS[c][i], x + 8, y + 5,
                            active ? 0xFFFFFFFF : 0xFF80808C);
                    ctx.fill(x + 108, y + 6, x + 114, y + 12, active ? ACCENT : 0xFF404048);
                }
            }
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            int top = height / 2 - 70;
            for (int c = 0; c < 3; c++) {
                int x = left() + c * 130;
                for (int i = 0; i < ITEMS[c].length; i++) {
                    int y = top + 20 + i * 18;
                    if (mx < x || mx >= x + 122 || my < y || my >= y + 18) continue;
                    String n = ITEMS[c][i];
                    boolean next = !state(c, n);
                    if (n.equals("hud")) hud = next;
                    else if (n.equals("fullbright")) fullbright = next;
                    else if (c == 0) save(n, next);
                    else Extras.set(n, next);
                    if (n.equals("noDynamicFov") && !next) client.options.getFovEffectScale().setValue(1.0);
                    return true;
                }
            }
            return super.mouseClicked(mx, my, button);
        }
    }
}
