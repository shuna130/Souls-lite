package dev.souls.client;

import dev.souls.net.CooldownsPacket;
import dev.souls.net.PulsePacket;
import dev.souls.net.SyncPacket;
import net.minecraft.client.Minecraft;

public class ClientData {
    public static int mask, points, kills;
    public static final int[] LEVELS = new int[24];
    public static long lockEnd = 0;
    public static final long[] END = new long[8];
    public static final int[] TOTAL = {900, 600, 400, 600, 500, 900, 400, 2400};
    public static int selected = 0;
    public static int pulseSoul = -1;
    public static long pulseStart = -1000;

    public static boolean has(int soul) { return (mask & (1 << soul)) != 0; }

    public static void onSync(SyncPacket p) {
        mask = p.mask; points = p.points; kills = p.kills;
        System.arraycopy(p.levels, 0, LEVELS, 0, 24);
        Minecraft mc = Minecraft.getInstance();
        lockEnd = mc.level == null ? 0 : mc.level.getGameTime() + p.lockRemaining;
    }

    public static void onCooldowns(CooldownsPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long now = mc.level.getGameTime();
        for (int i = 0; i < 8; i++) { END[i] = now + p.remaining[i]; TOTAL[i] = Math.max(1, p.total[i]); }
    }

    public static void onPulse(PulsePacket p) {
        Minecraft mc = Minecraft.getInstance();
        pulseSoul = p.soul;
        pulseStart = mc.level == null ? 0 : mc.level.getGameTime();
    }
}
