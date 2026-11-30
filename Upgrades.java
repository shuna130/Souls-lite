package dev.souls.common;

/** Три ветки прокачки каждой души: 0 сила, 1 радиус, 2 перезарядка. Бонусы уровней складываются. */
public final class Upgrades {
    public static final String[] NAMES = {"power", "range", "cd"};
    public static final double[][] INC = {{0.15, 0.15, 0.20}, {0.10, 0.10, 0.15}, {0.10, 0.10, 0.15}};
    public static final int[][] COST = {{1, 2, 3}, {1, 2, 3}, {1, 2, 3}};
    private Upgrades() { }

    public static int max(int branch) { return INC[branch].length; }

    public static double bonus(int branch, int level) {
        double s = 0;
        for (int i = 0; i < Math.min(level, INC[branch].length); i++) s += INC[branch][i];
        return s;
    }
}
