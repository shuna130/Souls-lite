package dev.souls.common;

import dev.souls.net.PulsePacket;
import dev.souls.net.Net;
import dev.souls.net.Sync;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.PacketDistributor;

/** Предмет-душа. Пока не съешь — силы нет. После поглощения открывается способность. */
public class SoulItem extends Item {
    private final Soul soul;

    public SoulItem(Soul soul) { super(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)); this.soul = soul; }

    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.EAT; }
    @Override public int getUseDuration(ItemStack s) { return 32; }
    @Override public boolean isFoil(ItemStack s) { return true; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer p) absorb(p, soul, true);
        if (!(entity instanceof Player pl && pl.getAbilities().instabuild)) stack.shrink(1);
        return stack;
    }

    /** Общая логика поглощения (предмет и команда): способность, очки, пульс и цвет экрана. */
    public static void absorb(ServerPlayer p, Soul soul, boolean effects) {
        boolean wasAll = PlayerData.allSeven(p);
        boolean isNew = PlayerData.unlock(p, soul.ordinal());
        if (isNew) PlayerData.setPoints(p, PlayerData.getPoints(p) + 3);
        else PlayerData.setPoints(p, PlayerData.getPoints(p) + 2);
        Sync.send(p);
        if (!effects) return;
        Component name = Component.translatable("soul.souls." + soul.id + ".name")
                .withStyle(Style.EMPTY.withColor(soul.color).withBold(true));
        p.sendSystemMessage(Component.translatable(isNew ? "message.souls.got" : "message.souls.dup", name));
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new PulsePacket(soul.ordinal()));
        for (int i = 0; i < 3; i++) dev.souls.server.Abilities.later(p, i * 14, () ->
                p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.3f, 1.0f));
        if (!wasAll && PlayerData.allSeven(p)) {
            p.sendSystemMessage(Component.translatable("message.souls.rainbow").withStyle(Style.EMPTY.withBold(true).withColor(0xFFFFFF)));
            Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new PulsePacket(7));
        }
    }
}
