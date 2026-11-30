package dev.souls.common;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/** Данные игрока в persistent-NBT: переживают смерть и перезаход. */
public final class PlayerData {
    private static final String MASK = "souls_mask", POINTS = "souls_points", KILLS = "souls_kills", LV = "souls_lv", LOCK = "souls_lock";
    private PlayerData() { }

    public static int getMask(Player p) { return p.getPersistentData().getInt(MASK); }
    public static boolean has(Player p, int soul) { return (getMask(p) & (1 << soul)) != 0; }

    /** Поглотить душу. Когда собраны все семь, открывается радужная. Возвращает true, если душа новая. */
    public static boolean unlock(Player p, int soul) {
        int m = getMask(p);
        boolean isNew = (m & (1 << soul)) == 0;
        m |= 1 << soul;
        if ((m & 0x7F) == 0x7F) m |= 1 << 7;
        p.getPersistentData().putInt(MASK, m);
        return isNew;
    }
    public static boolean allSeven(Player p) { return (getMask(p) & 0x7F) == 0x7F; }

    public static int getPoints(Player p) { return p.getPersistentData().getInt(POINTS); }
    public static void setPoints(Player p, int v) { p.getPersistentData().putInt(POINTS, Math.max(0, v)); }
    public static int getKills(Player p) { return p.getPersistentData().getInt(KILLS); }
    public static void setKills(Player p, int v) { p.getPersistentData().putInt(KILLS, v); }

    public static int[] levels(Player p) {
        int[] a = p.getPersistentData().getIntArray(LV);
        if (a.length != Soul.COUNT * 3) a = new int[Soul.COUNT * 3];
        return a;
    }
    public static int getLevel(Player p, int soul, int branch) { return levels(p)[soul * 3 + branch]; }
    public static void setLevel(Player p, int soul, int branch, int v) {
        int[] a = levels(p).clone();
        a[soul * 3 + branch] = v;
        p.getPersistentData().putIntArray(LV, a);
    }

    /** Игровое время, до которого души «без сил» (после Божественной формы). */
    public static long getLock(Player p) { return p.getPersistentData().getLong(LOCK); }
    public static void setLock(Player p, long t) { p.getPersistentData().putLong(LOCK, t); }

    public static void copyOnDeath(Player from, Player to) {
        CompoundTag f = from.getPersistentData(), t = to.getPersistentData();
        for (String k : new String[]{MASK, POINTS, KILLS, LOCK}) if (f.contains(k)) t.put(k, f.get(k).copy());
        if (f.contains(LV)) t.putIntArray(LV, f.getIntArray(LV));
    }
}
