package dev.souls.client;

import dev.souls.common.Soul;
import dev.souls.common.Upgrades;
import dev.souls.net.Net;
import dev.souls.net.UpgradePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

/** Меню прокачки душ (K): слева сердца-вкладки, справа три ветки выбранной души. Цвета — цвет души. */
public class UpgradeScreen extends Screen {
    private int sel = ClientData.selected;
    private int hoverTab = -1, hoverBranch = -1;

    public UpgradeScreen() { super(Component.literal("upgrade")); }

    @Override public boolean isPauseScreen() { return false; }

    private int accent() { return 0xFF000000 | Soul.byIndex(sel).color; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        Soul s = Soul.byIndex(sel);
        boolean has = ClientData.has(sel);
        int ac = has ? accent() : 0xFF666670;
        int r = (ac >> 16) & 255, gr = (ac >> 8) & 255, b = ac & 255;
        g.fillGradient(0, 0, width, height, 0xFF000000, 0xFF000000 | ((r / 8) << 16) | ((gr / 8) << 8) | (b / 8));
        g.renderOutline(6, 6, width - 12, height - 12, 0xFFFFFFFF);
        g.renderOutline(8, 8, width - 16, height - 16, ac);

        g.drawCenteredString(font, Component.translatable("souls.up.title"), width / 2, 16, 0xFFFFFFFF);
        g.drawCenteredString(font, Component.translatable("souls.up.points", ClientData.points), width / 2, 28, 0xFFFFE070);
        g.drawCenteredString(font, Component.translatable("souls.up.kills", ClientData.kills), width / 2, 40, 0xFFAAAAAA);

        // вкладки-сердца слева
        hoverTab = -1;
        int tx = 28, ty0 = Math.max(54, height / 2 - 4 * 34);
        for (int i = 0; i < 8; i++) {
            int ty = ty0 + i * 34;
            boolean hov = mx >= tx - 4 && mx <= tx + 36 && my >= ty - 4 && my <= ty + 32;
            if (hov) hoverTab = i;
            int col = i == sel ? 0xFFFFFFFF : hov ? 0xFFAAAAAA : 0xFF333338;
            g.renderOutline(tx - 4, ty - 4, 40, 36, col);
            g.blit(WheelScreen.icon(WheelScreen.iconName(i)), tx, ty, 32, 28, 0, 0, 16, 16, 16, 16);
        }

        // выбранная душа
        int px = width / 2 - 140, py = 60;
        g.blit(WheelScreen.icon(WheelScreen.iconName(sel)), px - 4, py, 48, 48, 0, 0, 16, 16, 16, 16);
        g.drawString(font, Component.translatable("soul.souls." + s.id + ".name").withStyle(Style.EMPTY.withColor(has ? s.color : 0x888890).withBold(true)), px + 56, py + 8, 0xFFFFFF, false);
        int ly = py + 22, shown = 0;
        for (net.minecraft.util.FormattedCharSequence line : font.split(Component.translatable("soul.souls." + s.id + ".desc"), Math.max(120, width / 2 + 60))) {
            if (shown++ >= 3) break;
            g.drawString(font, line, px + 56, ly, 0xFFAAAAAA, false);
            ly += 10;
        }

        hoverBranch = -1;
        if (!has) {
            g.drawCenteredString(font, Component.translatable("souls.up.locked"), width / 2, py + 90, 0xFFFF8888);
        } else {
            for (int br = 0; br < 3; br++) {
                int cx = width / 2 - 130, cy = py + 66 + br * 62, w = 280, h = 54;
                boolean hov = mx >= cx && mx <= cx + w && my >= cy && my <= cy + h;
                if (hov) hoverBranch = br;
                int lvl = ClientData.LEVELS[sel * 3 + br], max = Upgrades.max(br);
                boolean can = lvl < max && ClientData.points >= Upgrades.COST[br][lvl];
                g.fill(cx, cy, cx + w, cy + h, 0xE0000000);
                g.renderOutline(cx, cy, w, h, hov ? 0xFFFFFFFF : can ? ac : 0xFF55555E);
                g.setColor(r / 255f, gr / 255f, b / 255f, 1f);
                g.blit(WheelScreen.icon("up_" + Upgrades.NAMES[br]), cx + 6, cy + 11, 32, 32, 0, 0, 32, 32, 32, 32);
                g.setColor(1f, 1f, 1f, 1f);
                g.drawString(font, Component.translatable("souls.up." + Upgrades.NAMES[br]), cx + 46, cy + 7, 0xFFFFFFFF, false);
                g.drawString(font, Component.translatable("souls.up." + Upgrades.NAMES[br] + ".desc"), cx + 46, cy + 19, 0xFF999999, false);
                for (int k = 0; k < max; k++) {                                        // уровни — сердечки
                    if (k >= lvl) g.setColor(0.2f, 0.2f, 0.22f, 1f); else g.setColor(r / 255f, gr / 255f, b / 255f, 1f);
                    g.blit(WheelScreen.icon("soul_" + s.id), cx + 46 + k * 16, cy + 33, 14, 14, 0, 0, 16, 16, 16, 16);
                    g.setColor(1f, 1f, 1f, 1f);
                }
                int pct = (int) Math.round(Upgrades.bonus(br, lvl) * 100);
                g.drawString(font, (br == 2 ? "-" : "+") + pct + "%", cx + w - 44, cy + 7, ac, false);
                if (lvl < max) {
                    int inc = (int) Math.round(Upgrades.INC[br][lvl] * 100);
                    g.drawString(font, Component.translatable("souls.up.cost", Upgrades.COST[br][lvl]).append(" (" + (br == 2 ? "-" : "+") + inc + "%)"), cx + 120, cy + 35, can ? 0xFFFFE070 : 0xFF777777, false);
                    if (hov) g.drawString(font, Component.translatable("souls.up.click"), cx + w - 90, cy + 21, 0xFFAAAAAA, false);
                } else g.drawString(font, Component.translatable("souls.up.max"), cx + 120, cy + 35, ac, false);
            }
        }
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 0) {
            if (hoverTab >= 0) { sel = hoverTab; return true; }
            if (hoverBranch >= 0) { Net.CHANNEL.sendToServer(new UpgradePacket(sel, hoverBranch)); return true; }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (Keys.UPGRADE.matches(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }
}
