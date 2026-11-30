package dev.souls.net;

import dev.souls.SoulsMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Net {
    private static final String PV = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SoulsMod.MODID, "main"), () -> PV, PV::equals, PV::equals);

    public static void init() {
        int id = 0;
        CHANNEL.registerMessage(id++, UsePacket.class, UsePacket::encode, UsePacket::decode, UsePacket::handle);
        CHANNEL.registerMessage(id++, UpgradePacket.class, UpgradePacket::encode, UpgradePacket::decode, UpgradePacket::handle);
        CHANNEL.registerMessage(id++, SyncPacket.class, SyncPacket::encode, SyncPacket::decode, SyncPacket::handle);
        CHANNEL.registerMessage(id++, CooldownsPacket.class, CooldownsPacket::encode, CooldownsPacket::decode, CooldownsPacket::handle);
        CHANNEL.registerMessage(id++, PulsePacket.class, PulsePacket::encode, PulsePacket::decode, PulsePacket::handle);
    }
    private Net() { }
}
