package dev.souls.client;

import dev.souls.common.Soul;
import dev.souls.server.Util;
import net.minecraft.client.gui.GuiGraphics;

/** Пульс при поглощении души: края экрана окрашиваются в цвет души в такт трём ударам сердца. */
public final class PulseOverlay {
    private static final int[] BEATS = {0, 14, 28};
    public static final int LENGTH = 58;
    private PulseOverlay() { }

    public static boolean active(long now, float pt) { return now + pt - ClientData.pulseStart < LENGTH; }

    public static void render(GuiGraphics g, int w, int h, long now, float pt) {
        float age = now + pt - ClientData.pulseStart;
        if (age < 0 || age >= LENGTH) return;
        double k = 0;
        for (int b : BEATS) if (age >= b) k = Math.max(k, Math.exp(-(age - b) / 5.0));
        double fade = age > LENGTH - 10 ? (LENGTH - age) / 10.0 : 1.0;
        int color = ClientData.pulseSoul >= 7 ? Util.hue(age * 0.02) : Soul.byIndex(Math.max(0, ClientData.pulseSoul)).color;
        int a = (int) (Math.min(1.0, 0.30 + 0.70 * k) * fade * 190);
        int band = Math.max(24, h / 6);
        g.fillGradient(0, 0, w, band, (a << 24) | color, color & 0xFFFFFF);
        g.fillGradient(0, h - band, w, h, color & 0xFFFFFF, (a << 24) | color);
        int side = Math.max(30, w / 10);
        for (int i = 0; i < side; i += 2) {
            int c = ((int) (a * (1 - i / (double) side)) << 24) | color;
            g.fill(i, 0, i + 2, h, c);
            g.fill(w - i - 2, 0, w - i, h, c);
        }
    }
}
