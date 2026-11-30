package dev.souls.client;

import dev.souls.SoulsMod;
import dev.souls.common.Soul;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.network.chat.Component;

@Mod.EventBusSubscriber(modid = SoulsMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) {
        e.register(Keys.WHEEL);
        e.register(Keys.USE);
        e.register(Keys.UPGRADE);
        for (var k : Keys.SKILL) e.register(k);
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent e) {
        // индикатор выбранной способности у панели быстрого доступа
        e.registerAboveAll("selected_soul", (gui, g, pt, w, h) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null || mc.options.hideGui || ClientData.mask == 0) return;
            int x = w / 2 - 91 - 29 - 24, y = h - 22, s = ClientData.selected;
            boolean has = ClientData.has(s);
            g.fill(x, y, x + 20, y + 20, 0xCC000000);
            g.blit(WheelScreen.icon(WheelScreen.iconName(s)), x + 2, y + 2, 16, 16, 0, 0, 16, 16, 16, 16);
            long now = mc.level.getGameTime(), rem = ClientData.END[s] - now;
            int color = has ? 0xFF000000 | Soul.byIndex(s).color : 0xFF666670;
            if (has && rem > 0) {
                int hh = Math.min(20, (int) (20 * rem / (float) Math.max(1, ClientData.TOTAL[s])));
                g.fill(x, y, x + 20, y + hh, 0xBB000000);
                g.drawCenteredString(mc.font, String.valueOf((int) Math.ceil(rem / 20.0)), x + 10, y + 6, 0xFFFFFF);
                color = 0xFF777777;
            }
            g.renderOutline(x, y, 20, 20, color);
            long lockRem = ClientData.lockEnd - now;
            if (lockRem > 0) g.drawString(mc.font, Component.translatable("souls.wheel.lockrem", (lockRem + 19) / 20), x - 4, y - 12, 0xFFFF6060, true);
        });

        // пульс: края экрана на время звука цвета души
        e.registerAboveAll("soul_pulse", (gui, g, pt, w, h) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            PulseOverlay.render(g, w, h, mc.level.getGameTime(), pt);
        });
    }
}
