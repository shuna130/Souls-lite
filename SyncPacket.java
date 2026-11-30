package dev.souls.net;

import dev.souls.client.ClientData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncPacket {
    public final int mask, points, kills, lockRemaining;
    public final int[] levels;
    public SyncPacket(int mask, int points, int kills, int[] levels, int lockRemaining) {
        this.mask = mask; this.points = points; this.kills = kills; this.levels = levels; this.lockRemaining = lockRemaining;
    }
    public static void encode(SyncPacket m, FriendlyByteBuf b) {
        b.writeVarInt(m.mask); b.writeVarInt(m.points); b.writeVarInt(m.kills); b.writeVarInt(m.lockRemaining);
        for (int i = 0; i < 24; i++) b.writeByte(m.levels[i]);
    }
    public static SyncPacket decode(FriendlyByteBuf b) {
        int mask = b.readVarInt(), pts = b.readVarInt(), kills = b.readVarInt(), lock = b.readVarInt();
        int[] l = new int[24];
        for (int i = 0; i < 24; i++) l[i] = b.readByte();
        return new SyncPacket(mask, pts, kills, l, lock);
    }
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientData.onSync(this)));
        ctx.get().setPacketHandled(true);
    }
}
