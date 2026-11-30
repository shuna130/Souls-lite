package dev.souls.client;

import dev.souls.SoulsMod;
import dev.souls.common.Soul;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** Колесо душ (R): восемь слотов-сердец. Заблокированные души серые с замком, пока их не поглотишь. */
public class WheelScreen extends Screen {
    private int hovered = -1;

    public WheelScreen() { super(Component.literal("wheel")); }

    @Override public boolean isPauseScreen() { return false; }

    static ResourceLocation icon(String name) { return new ResourceLocation(SoulsMod.MODID, "textures/gui/" + name + ".png"); }

    static void circle(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int w = (int) Math.sqrt((double) r * r - (double) dy * dy);
            g.fill(cx - w, cy + dy, cx + w, cy + dy + 1, color);
        }
    }

    static String iconName(int i) { return ClientData.has(i) ? "soul_" + Soul.byIndex(i).id : "soul_locked"; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        int n = 8, cx = width / 2, cy = height / 2 - 14, ring = 100, rs = 27;
        g.fill(0, 0, width, height, 0x99000000);
        double dx = mx - cx, dy = my - cy;
        hovered = -1;
        double dist = Math.hypot(dx, dy);
        if (dist > 36 && dist < 160) {
            double ang = Math.atan2(dx, -dy);
            if (ang < 0) ang += Math.PI * 2;
            hovered = (int) Math.round(ang / (Math.PI * 2 / n)) % n;
        }
        long now = Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime();

        // в центре — выбранная душа
        circle(g, cx, cy, 40, 0xFFFFFFFF);
        circle(g, cx, cy, 38, 0xFF000000);
        if (ClientData.has(ClientData.selected))
            g.blit(icon("soul_" + Soul.byIndex(ClientData.selected).id), cx - 24, cy - 24, 48, 48, 0, 0, 16, 16, 16, 16);

        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            int ix = cx + (int) Math.round(Math.sin(a) * ring), iy = cy - (int) Math.round(Math.cos(a) * ring);
            boolean has = ClientData.has(i), hov = i == hovered, sel = i == ClientData.selected;
            int col = has ? (0xFF000000 | Soul.byIndex(i).color) : 0xFF555560;
            if (i == 7 && has) col = 0xFFFFFFFF;
            circle(g, ix, iy, hov ? rs + 3 : rs, hov ? 0xFFFFFFFF : sel ? 0xFFFFFF80 : col);
            circle(g, ix, iy, hov ? rs : rs - 3, 0xF0000000);
            g.blit(icon(iconName(i)), ix - 16, iy - 16, 32, 32, 0, 0, 16, 16, 16, 16);
            long rem = ClientData.END[i] - now;
            if (has && rem > 0) {
                circle(g, ix, iy, rs - 3, 0xAA000000);
                g.drawCenteredString(font, String.valueOf((int) Math.ceil(rem / 20.0)), ix, iy - 4, 0xFFFFFF);
            }
        }

        if (hovered >= 0) {
            Soul s = Soul.byIndex(hovered);
            boolean has = ClientData.has(hovered);
            int ty = cy + 128;
            g.drawCenteredString(font, Component.translatable("soul.souls." + s.id + ".name").withStyle(Style.EMPTY.withColor(has ? s.color : 0x888890).withBold(true)), width / 2, ty, 0xFFFFFF);
            List<FormattedCharSequence> lines = font.split(Component.translatable("soul.souls." + s.id + ".desc"), 300);
            int yy = ty + 12;
            for (FormattedCharSequence l : lines) { g.drawCenteredString(font, l, width / 2, yy, 0xBBBBBB); yy += 10; }
            Component info;
            if (!has) info = Component.translatable("souls.wheel.locked");
            else {
                long rem = ClientData.END[hovered] - now;
                info = Component.translatable("souls.wheel.cooldown", rem > 0 ? String.format("%.1f", rem / 20f) : String.valueOf(s.cooldown / 20));
            }
            g.drawCenteredString(font, info, width / 2, yy + 2, has ? 0xFFD070 : 0xFF8888);
            if (has) g.drawCenteredString(font, Component.translatable("souls.wheel.select"), width / 2, yy + 14, 0x888888);
        }
        long lockRem = ClientData.lockEnd - now;
        if (lockRem > 0) g.drawCenteredString(font, Component.translatable("souls.wheel.lockrem", (lockRem + 19) / 20), width / 2, 14, 0xFFFF6060);
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 && hovered >= 0 && ClientData.has(hovered)) {
            ClientData.selected = hovered;
            onClose();
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (Keys.WHEEL.matches(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }
}
