package ua.visuals;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

public class Extras {
    private static final Properties cfg = new Properties();
    private static String lastMessage = "";
    private static long lastTime;
    private static Integer savedFps;

    public static boolean flag(String name) {
        return Boolean.parseBoolean(cfg.getProperty(name, "false"));
    }

    public static float number(String name, float def) {
        try {
            return Float.parseFloat(cfg.getProperty(name, "" + def));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(name, code, "swag_visual"));
    }

    public static String text(String name, String def) {
        return cfg.getProperty(name, def);
    }

    static void set(String name, Object value) {
        cfg.setProperty(name, "" + value);
        Path file = FabricLoader.getInstance().getConfigDir().resolve("swag_visual-extra.properties");
        try (Writer w = Files.newBufferedWriter(file)) {
            cfg.store(w, null);
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    static void init() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("swag_visual-extra.properties");
        try {
            if (!Files.exists(file)) {
                Files.writeString(file, String.join("\n",
                        "crosshair=true", "noDynamicFov=false", "timeChanger=false", "time=6000",
                        "clearWeather=false", "itemScale=1.0", "antiSpam=true", "compactTab=true",
                        "compactBossbar=true", "hideScoreboard=false", "backgroundFpsLimit=true", ""));
            }
            try (Reader r = Files.newBufferedReader(file)) { cfg.load(r); }
        } catch (IOException e) {
            e.printStackTrace();
        }

        KeyBinding sprint = key("Toggle Sprint mode", GLFW.GLFW_KEY_J);
        KeyBinding sneak = key("Toggle Sneak mode", GLFW.GLFW_KEY_K);
        KeyBinding copy = key("Copy last chat message", GLFW.GLFW_KEY_Y);
        KeyBinding shots = key("Open screenshots", GLFW.GLFW_KEY_O);

        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (overlay) return true;
            String text = message.getString();
            long now = System.currentTimeMillis();
            boolean spam = flag("antiSpam") && text.equals(lastMessage) && now - lastTime < 2000;
            lastMessage = text;
            lastTime = now;
            return !spam;
        });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, at) ->
                lastMessage = message.getString());

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            limitFps(mc);
            while (sprint.wasPressed()) {
                var o = mc.options.getSprintToggled();
                o.setValue(!o.getValue());
            }
            while (sneak.wasPressed()) {
                var o = mc.options.getSneakToggled();
                o.setValue(!o.getValue());
            }
            while (copy.wasPressed()) mc.keyboard.setClipboard(lastMessage);
            while (shots.wasPressed()) {
                Util.getOperatingSystem().open(new File(mc.runDirectory, "screenshots"));
            }
            if (mc.world == null) return;
            if (flag("noDynamicFov")) mc.options.getFovEffectScale().setValue(0.0);
            if (flag("timeChanger")) {
                mc.world.setTime(mc.world.getTime(), (long) number("time", 6000), false);
            }
            if (flag("clearWeather")) {
                mc.world.setRainGradient(0);
                mc.world.setThunderGradient(0);
            }
        });
    }

    private static void limitFps(MinecraftClient mc) {
        if (!flag("backgroundFpsLimit")) return;
        var fps = mc.options.getMaxFps();
        if (!mc.isWindowFocused() && savedFps == null) {
            savedFps = fps.getValue();
            fps.setValue(20);
        } else if (mc.isWindowFocused() && savedFps != null) {
            fps.setValue(savedFps);
            savedFps = null;
        }
    }
}
