package dev.souls.net;

import dev.souls.common.PlayerData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

public final class Sync {
    private Sync() { }

    /** Отправляет игроку маску душ, очки, счётчик убийств, уровни и остаток блокировки. */
    public static void send(ServerPlayer p) {
        long rem = Math.max(0, PlayerData.getLock(p) - p.serverLevel().getGameTime());
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p),
                new SyncPacket(PlayerData.getMask(p), PlayerData.getPoints(p), PlayerData.getKills(p), PlayerData.levels(p), (int) rem));
    }
}
