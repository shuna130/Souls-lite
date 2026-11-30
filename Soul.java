package dev.souls.common;

/** Семь душ и восьмая — радужная (открывается, когда собраны все семь). Перезарядки в тиках. */
public enum Soul {
    DETERMINATION("determination", "soul_red", 0xFF2020, 900),        // Решимость, 45 с
    PATIENCE("patience", "soul_cyan", 0x42FCFF, 600),                 // Терпение, 30 с
    BRAVERY("bravery", "soul_orange", 0xFCA600, 400),                 // Храбрость, 20 с
    INTEGRITY("integrity", "soul_blue", 0x2060FF, 600),               // Целостность, 30 с
    PERSEVERANCE("perseverance", "soul_purple", 0xD535D9, 500),       // Настойчивость, 25 с
    KINDNESS("kindness", "soul_green", 0x00C000, 900),                // Доброта, 45 с
    JUSTICE("justice", "soul_yellow", 0xFFFF20, 400),                 // Справедливость, 20 с
    RAINBOW("rainbow", "", 0xFFFFFF, 2400);                           // Божественная форма, 120 с

    public static final int COUNT = 8;
    public final String id, item;
    public final int color, cooldown;

    Soul(String id, String item, int color, int cooldown) { this.id = id; this.item = item; this.color = color; this.cooldown = cooldown; }

    public static Soul byIndex(int i) { Soul[] v = values(); return i >= 0 && i < v.length ? v[i] : null; }
}
