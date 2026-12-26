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

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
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

        int y = 4;
        for (String s : lines) {
            ctx.drawTextWithShadow(mc.textRenderer, s, 4, y, 0xFFFFFFFF);
            y += 10;
        }

        if (on("armor")) {
            y += 4;
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack stack = mc.player.getEquippedStack(slot);
                if (stack.isEmpty()) continue;
                ctx.drawItem(stack, 4, y);
                if (stack.isDamageable()) {
                    ctx.drawTextWithShadow(mc.textRenderer,
                            String.valueOf(stack.getMaxDamage() - stack.getDamage()), 24, y + 4, 0xFFFFFFFF);
                }
                y += 18;
            }
        }

        if (on("keys")) {
            int x = ctx.getScaledWindowWidth() - 64;
            var o = mc.options;
            box(ctx, "W", o.forwardKey, x + 20, 4);
            box(ctx, "A", o.leftKey, x, 24);
            box(ctx, "S", o.backKey, x + 20, 24);
            box(ctx, "D", o.rightKey, x + 40, 24);
        }
    }

    private void box(DrawContext ctx, String label, KeyBinding k, int x, int y) {
        ctx.fill(x, y, x + 18, y + 18, k.isPressed() ? 0xAAFFFFFF : 0x66000000);
        ctx.drawTextWithShadow(MinecraftClient.getInstance().textRenderer, label, x + 6, y + 5, 0xFFFFFFFF);
    }
}
