package dev.souls.server;

import dev.souls.SoulsMod;
import dev.souls.common.PlayerData;
import dev.souls.net.Sync;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SoulsMod.MODID)
public class SoulEvents {
    /** Шанс выпадения случайной души с любого моба. */
    public static final float DROP_CHANCE = 0.01f;
    public static final int KILLS_PER_POINT = 20;

    @SubscribeEvent
    public static void drops(LivingDropsEvent e) {
        if (!(e.getEntity() instanceof Mob) || e.getEntity().level().isClientSide) return;
        if (e.getEntity().level().random.nextFloat() >= DROP_CHANCE) return;
        int i = e.getEntity().level().random.nextInt(SoulsMod.SOUL_ITEMS.size());
        e.getDrops().add(new ItemEntity(e.getEntity().level(), e.getEntity().getX(), e.getEntity().getY() + 0.5, e.getEntity().getZ(),
                new ItemStack(SoulsMod.SOUL_ITEMS.get(i).get())));
    }

    /** +1 очко прокачки за каждые 20 убитых мобов. */
    @SubscribeEvent
    public static void kills(LivingDeathEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || !(e.getEntity() instanceof Mob)) return;
        int k = PlayerData.getKills(p) + 1;
        PlayerData.setKills(p, k);
        if (k % KILLS_PER_POINT == 0) {
            PlayerData.setPoints(p, PlayerData.getPoints(p) + 1);
            p.displayClientMessage(Component.translatable("message.souls.point"), true);
        }
        Sync.send(p);
    }

    /** Купол Доброты и Божественная форма: полная защита от урона. */
    @SubscribeEvent
    public static void attack(LivingAttackEvent e) {
        if (Abilities.protectedFromDamage(e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone e) { PlayerData.copyOnDeath(e.getOriginal(), e.getEntity()); }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) Sync.send(p); }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) { if (e.getEntity() instanceof ServerPlayer p) Sync.send(p); }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { Abilities.forget(e.getEntity().getUUID()); }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent e) { if (e.phase == TickEvent.Phase.END) Abilities.tickTasks(); }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.level().isClientSide || !(e.player instanceof ServerPlayer p)) return;
        Abilities.tickCooldowns(p);
    }
}
