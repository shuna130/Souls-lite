package dev.souls.client;

import dev.souls.SoulsMod;
import dev.souls.net.Net;
import dev.souls.net.UsePacket;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SoulsMod.MODID, value = Dist.CLIENT)
public class ClientEvents {
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        boolean ok = mc.player != null && mc.screen == null;
        while (Keys.WHEEL.consumeClick()) if (ok) mc.setScreen(new WheelScreen());
        while (Keys.UPGRADE.consumeClick()) if (ok) mc.setScreen(new UpgradeScreen());
        while (Keys.USE.consumeClick()) if (ok) Net.CHANNEL.sendToServer(new UsePacket(ClientData.selected));
        for (int i = 0; i < 8; i++)
            while (Keys.SKILL[i].consumeClick()) if (ok) Net.CHANNEL.sendToServer(new UsePacket(i));
    }
}
