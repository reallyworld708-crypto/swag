package ua.visuals;

import java.io.File;
import java.util.Arrays;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Плеер .wav из папки swag_music в папке игры. */
final class Music {
    static final int W = 320, H = 34;
    private static File[] tracks = new File[0];
    private static int index;
    private static Clip clip;
    private static boolean paused;
    private static float volume = 0.6f;
    private static String error;

    static void init() {
        folder().mkdirs();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (clip != null && !paused && !clip.isRunning() && clip.getFramePosition() >= clip.getFrameLength()) {
                play(index + 1);
            }
        });
    }

    private static File folder() {
        return new File(MinecraftClient.getInstance().runDirectory, "swag_music");
    }

    private static void play(int i) {
        File[] found = folder().listFiles((d, n) -> n.toLowerCase().endsWith(".wav"));
        if (clip != null) clip.close();
        clip = null;
        paused = false;
        error = null;
        if (found == null || found.length == 0) return;
        Arrays.sort(found);
        tracks = found;
        index = Math.floorMod(i, tracks.length);
        try (AudioInputStream in = AudioSystem.getAudioInputStream(tracks[index])) {
            clip = AudioSystem.getClip();
            clip.open(in);
            applyVolume();
            clip.start();
        } catch (Exception e) {
            clip = null;
            error = "Не открылся: " + tracks[index].getName();
        }
    }

    private static void applyVolume() {
        if (clip == null || !clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        float db = (float) (20 * Math.log10(Math.max(0.001f, volume)));
        gain.setValue(Math.max(gain.getMinimum(), Math.min(db, gain.getMaximum())));
    }

    static boolean playing() {
        return clip != null;
    }

    private static String title() {
        if (error != null) return error;
        if (clip == null) return "Кинь .wav в swag_music и нажми >";
        String n = tracks[index].getName();
        n = n.substring(0, n.length() - 4);
        return n.length() > 30 ? n.substring(0, 29) + "…" : n;
    }

    private static float progress() {
        return clip == null ? 0 : Math.min(1f, clip.getFramePosition() / (float) Math.max(1, clip.getFrameLength()));
    }

    /** Плашка на HUD. */
    static int[] widget(DrawContext ctx, int x, int y) {
        var font = MinecraftClient.getInstance().textRenderer;
        String title = title();
        int w = Math.max(110, font.getWidth(title) + 30);
        Ui.panel(ctx, x, y, w, 26);
        for (int i = 0; i < 3; i++) {
            int h = clip == null || paused ? 3
                    : 3 + (int) (8 * Math.abs(Math.sin(System.currentTimeMillis() / 170.0 + i * 1.7)));
            ctx.fill(x + 7 + i * 4, y + 16 - h, x + 10 + i * 4, y + 16, Ui.flow(i * 12));
        }
        ctx.drawTextWithShadow(font, title, x + 23, y + 7, -1);
        Ui.bar(ctx, x + 7, y + 21, (int) ((w - 14) * progress()), 2);
        return new int[]{w, 26};
    }

    private static final String[] LABELS = {"<", ">", ">", "-", "+"};

    /** Панель управления: назад, пуск/пауза, дальше, тише, громче. */
    static void controls(DrawContext ctx, int x, int y, int mx, int my) {
        var font = MinecraftClient.getInstance().textRenderer;
        Ui.panel(ctx, x, y, W, H);
        ctx.drawTextWithShadow(font, title(), x + 8, y + 7, -1);
        ctx.drawTextWithShadow(font, Math.round(volume * 100) + "%", x + 8, y + 19, 0xFF9A9AAA);
        for (int i = 0; i < LABELS.length; i++) {
            int bx = x + 200 + i * 23;
            boolean hover = mx >= bx && mx < bx + 20 && my >= y + 7 && my < y + 27;
            Ui.round(ctx, bx, y + 7, 20, 20, 5, hover ? Ui.alpha(Ui.accent(), 0x90) : 0x30FFFFFF);
            String label = i == 1 && clip != null && !paused ? "||" : LABELS[i];
            ctx.drawCenteredTextWithShadow(font, label, bx + 10, y + 13, -1);
        }
        Ui.bar(ctx, x + 8, y + H - 3, (int) ((W - 16) * progress()), 1);
    }

    static boolean click(double mx, double my, int x, int y) {
        if (my < y + 7 || my >= y + 27) return false;
        for (int i = 0; i < LABELS.length; i++) {
            int bx = x + 200 + i * 23;
            if (mx < bx || mx >= bx + 20) continue;
            switch (i) {
                case 0 -> play(index - 1);
                case 2 -> play(index + 1);
                case 1 -> {
                    if (clip == null) {
                        play(index);
                    } else if (paused) {
                        paused = false;
                        clip.start();
                    } else {
                        paused = true;
                        clip.stop();
                    }
                }
                default -> {
                    volume = Math.max(0f, Math.min(1f, volume + (i == 3 ? -0.1f : 0.1f)));
                    applyVolume();
                }
            }
            return true;
        }
        return false;
    }
}
