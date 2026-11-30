package dev.souls.net;

import dev.souls.common.PlayerData;
import dev.souls.common.Upgrades;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Купить следующий уровень ветки души. Сервер сам проверяет, что душа поглощена и хватает очков. */
public class UpgradePacket {
    public final int soul, branch;
    public UpgradePacket(int soul, int branch) { this.soul = soul; this.branch = branch; }
    public static void encode(UpgradePacket m, FriendlyByteBuf b) { b.writeByte(m.soul); b.writeByte(m.branch); }
    public static UpgradePacket decode(FriendlyByteBuf b) { return new UpgradePacket(b.readByte(), b.readByte()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p == null || soul < 0 || soul > 7 || branch < 0 || branch > 2 || !PlayerData.has(p, soul)) return;
            int lvl = PlayerData.getLevel(p, soul, branch);
            if (lvl >= Upgrades.max(branch)) return;
            int cost = Upgrades.COST[branch][lvl];
            if (PlayerData.getPoints(p) < cost) { p.displayClientMessage(Component.translatable("message.souls.nopoints"), true); return; }
            PlayerData.setPoints(p, PlayerData.getPoints(p) - cost);
            PlayerData.setLevel(p, soul, branch, lvl + 1);
            Sync.send(p);
            p.displayClientMessage(Component.translatable("message.souls.upgraded", Component.translatable("souls.up." + Upgrades.NAMES[branch])), true);
        });
        ctx.get().setPacketHandled(true);
    }
}
