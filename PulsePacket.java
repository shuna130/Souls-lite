package dev.souls.net;

import dev.souls.client.ClientData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Пульс при поглощении души: края экрана на время звука окрашиваются в цвет души. */
public class PulsePacket {
    public final int soul;
    public PulsePacket(int soul) { this.soul = soul; }
    public static void encode(PulsePacket m, FriendlyByteBuf b) { b.writeByte(m.soul); }
    public static PulsePacket decode(FriendlyByteBuf b) { return new PulsePacket(b.readByte()); }
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientData.onPulse(this)));
        ctx.get().setPacketHandled(true);
    }
}
