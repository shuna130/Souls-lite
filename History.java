package dev.souls.server;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** «Решимость»: раз в секунду запоминаем состояние существ рядом, при использовании возвращаем состояние 10 секунд назад. */
public final class History {
    private static final class Ent {
        UUID id; boolean player; Vec3 pos; float yaw, pitch, health; int food; CompoundTag nbt; ListTag effects = new ListTag();
    }
    private static final class Snap { ServerLevel level; List<Ent> ents = new ArrayList<>(); }
    private static final Map<UUID, Deque<Snap>> HIST = new HashMap<>();
    private static final int KEEP = 11;           // 11 снимков по секунде: самый старый — 10 секунд назад

    private History() { }

    public static void forget(UUID id) { HIST.remove(id); }

    public static void snapshot(ServerPlayer p, double radius) {
        ServerLevel l = p.serverLevel();
        Snap s = new Snap();
        s.level = l;
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(radius), x -> x.isAlive() && x.distanceToSqr(p) <= radius * radius)) {
            Ent en = new Ent();
            en.id = e.getUUID(); en.pos = e.position(); en.yaw = e.getYRot(); en.pitch = e.getXRot(); en.health = e.getHealth();
            for (MobEffectInstance m : e.getActiveEffects()) en.effects.add(m.save(new CompoundTag()));
            if (e instanceof ServerPlayer sp) { en.player = true; en.food = sp.getFoodData().getFoodLevel(); }
            else { CompoundTag t = new CompoundTag(); if (e.save(t)) en.nbt = t; }
            s.ents.add(en);
        }
        Deque<Snap> d = HIST.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
        d.addLast(s);
        while (d.size() > KEEP) d.removeFirst();
    }

    /** Возвращает true, если было что перематывать. */
    public static boolean rewind(ServerPlayer p) {
        Deque<Snap> d = HIST.get(p.getUUID());
        if (d == null || d.size() < 3) return false;
        Snap s = d.peekFirst();
        ServerLevel l = p.serverLevel();
        if (s.level != l) return false;
        for (Ent en : s.ents) {
            Entity cur = l.getEntity(en.id);
            LivingEntity le = null;
            if (en.player) {
                if (cur instanceof ServerPlayer sp && sp.isAlive()) {
                    sp.teleportTo(l, en.pos.x, en.pos.y, en.pos.z, en.yaw, en.pitch);
                    sp.getFoodData().setFoodLevel(en.food);
                    sp.fallDistance = 0;
                    le = sp;
                }
            } else if (cur instanceof LivingEntity c && c.isAlive()) {
                c.moveTo(en.pos.x, en.pos.y, en.pos.z, en.yaw, en.pitch);
                c.setDeltaMovement(Vec3.ZERO);
                c.hurtMarked = true;
                c.fallDistance = 0;
                le = c;
            } else if (en.nbt != null) {                        // существо погибло — воскрешаем из сохранённого состояния
                if (cur != null) cur.discard();
                Optional<Entity> opt = EntityType.create(en.nbt, l);
                if (opt.isPresent() && opt.get() instanceof LivingEntity ne) {
                    ne.moveTo(en.pos.x, en.pos.y, en.pos.z, en.yaw, en.pitch);
                    l.addFreshEntity(ne);
                    le = ne;
                }
            }
            if (le == null) continue;
            le.setHealth(en.health);
            le.removeAllEffects();
            for (int i = 0; i < en.effects.size(); i++) {
                MobEffectInstance mi = MobEffectInstance.load(en.effects.getCompound(i));
                if (mi != null) le.addEffect(mi);
            }
        }
        d.clear();
        return true;
    }
}
