package dev.souls.server;

import dev.souls.common.PlayerData;
import dev.souls.common.Soul;
import dev.souls.common.Upgrades;
import dev.souls.net.CooldownsPacket;
import dev.souls.net.Net;
import dev.souls.net.Sync;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.*;

/** Восемь способностей душ, перезарядки, защитные состояния (купол, неуязвимость). */
public final class Abilities {
    private Abilities() { }

    private interface Task { boolean tick(); }
    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Task> NEW = new ArrayList<>();
    private static final Map<UUID, double[]> CD = new HashMap<>();
    private static final Map<UUID, double[]> TOT = new HashMap<>();
    private static final Random R = new Random();

    /** Зелёный купол: владелец -> {конец (игровой тик), радиус}. */
    public static final Map<UUID, double[]> DOMES = new HashMap<>();
    /** Божественная форма: владелец -> игровой тик конца неуязвимости. */
    public static final Map<UUID, Long> INVULN = new HashMap<>();

    public static void tickTasks() { TASKS.addAll(NEW); NEW.clear(); TASKS.removeIf(Task::tick); }

    public static void later(ServerPlayer p, int delay, Runnable r) {
        int[] t = {0};
        NEW.add(() -> { if (t[0]++ >= delay) { r.run(); return true; } return false; });
    }

    public static void forget(UUID id) { CD.remove(id); TOT.remove(id); DOMES.remove(id); INVULN.remove(id); History.forget(id); }

    // ================================================================= защита (вызывается из события урона)
    public static boolean protectedFromDamage(LivingEntity target) {
        long now = target.level().getGameTime();
        Long inv = INVULN.get(target.getUUID());
        if (inv != null && now < inv) return true;
        if (DOMES.isEmpty() || !(target instanceof Player || (target instanceof TamableAnimal t && t.isTame()))) return false;
        for (Map.Entry<UUID, double[]> en : DOMES.entrySet()) {
            if (now >= en.getValue()[0]) continue;
            Player owner = target.level().getPlayerByUUID(en.getKey());
            if (owner != null && owner.distanceToSqr(target) <= en.getValue()[1] * en.getValue()[1]) return true;
        }
        return false;
    }

    // ================================================================= перезарядка
    public static void tickCooldowns(ServerPlayer p) {
        double[] cd = CD.get(p.getUUID());
        if (cd == null) return;
        boolean any = false;
        for (int i = 0; i < 8; i++) if (cd[i] > 0) { any = true; cd[i] = Math.max(0, cd[i] - 1); }
        if (any && p.tickCount % 10 == 0) sendCooldowns(p);
        if (p.tickCount % 20 == 0 && PlayerData.has(p, 0)) History.snapshot(p, 24 * range(p, 0));
    }

    private static void sendCooldowns(ServerPlayer p) {
        double[] cd = CD.get(p.getUUID()), tot = TOT.get(p.getUUID());
        if (cd == null || tot == null) return;
        int[] rem = new int[8], t = new int[8];
        for (int i = 0; i < 8; i++) { rem[i] = (int) Math.ceil(cd[i]); t[i] = Math.max(1, (int) Math.ceil(tot[i])); }
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new CooldownsPacket(rem, t));
    }

    private static double power(ServerPlayer p, int slot) { return 1 + Upgrades.bonus(0, PlayerData.getLevel(p, slot, 0)); }
    private static double range(ServerPlayer p, int slot) { return 1 + Upgrades.bonus(1, PlayerData.getLevel(p, slot, 1)); }

    public static void use(ServerPlayer p, int slot) {
        if (!p.isAlive()) return;
        if (!PlayerData.has(p, slot)) { p.displayClientMessage(Component.translatable("message.souls.locked"), true); return; }
        ServerLevel l = p.serverLevel();
        long now = l.getGameTime();
        long lock = PlayerData.getLock(p);
        if (now < lock) { p.displayClientMessage(Component.translatable("message.souls.lock", (lock - now + 19) / 20), true); return; }
        double[] cd = CD.computeIfAbsent(p.getUUID(), k -> new double[8]);
        double[] tot = TOT.computeIfAbsent(p.getUUID(), k -> new double[8]);
        if (cd[slot] > 0) {
            p.displayClientMessage(Component.translatable("message.souls.cooldown", String.format("%.1f", cd[slot] / 20.0)), true);
            return;
        }
        double pw = power(p, slot), rg = range(p, slot);
        Soul s = Soul.byIndex(slot);
        boolean ok = switch (s) {
            case DETERMINATION -> determination(p, pw);
            case PATIENCE -> patience(p, pw, rg);
            case BRAVERY -> bravery(p, pw, rg);
            case INTEGRITY -> integrity(p, pw, rg);
            case PERSEVERANCE -> perseverance(p, pw, rg);
            case KINDNESS -> kindness(p, pw, rg);
            case JUSTICE -> justice(p, pw, rg);
            case RAINBOW -> rainbow(p, pw, rg);
        };
        if (!ok) return;
        double base = s.cooldown * (1 - Upgrades.bonus(2, PlayerData.getLevel(p, slot, 2)));
        cd[slot] = base; tot[slot] = base;
        sendCooldowns(p);
        p.swing(InteractionHand.MAIN_HAND, true);
    }

    private static Vec3 clipPoint(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        var hit = p.serverLevel().clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation();
    }

    // ================================================================= 1. Решимость (красная)
    private static boolean determination(ServerPlayer p, double pw) {
        if (!History.rewind(p)) { p.displayClientMessage(Component.translatable("message.souls.nohistory"), true); return false; }
        ServerLevel l = p.serverLevel();
        Vec3 c = p.position().add(0, 1, 0);
        Util.sound(l, c, SoundEvents.BEACON_DEACTIVATE, 1.2f, 0.6f);
        Util.sound(l, c, SoundEvents.ENDERMAN_TELEPORT, 1.0f, 0.5f);
        for (int i = 0; i < 40; i++) {
            double a = i * Math.PI / 20;
            Util.burst(l, Util.dust(Soul.DETERMINATION.color, 1.6f), c.add(Math.cos(a) * 2, Math.sin(a * 3) * 0.6, Math.sin(a) * 2), 2, 0.1, 0.02);
        }
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, (int) (60 * pw), 2));
        return true;
    }

    // ================================================================= 2. Терпение (голубая)
    private static final class Frozen { Entity e; boolean noAi, noGrav; Vec3 motion; }

    private static void freeze(Frozen f) {
        if (f.e instanceof Mob m) m.setNoAi(true);
        f.e.setNoGravity(true);
        f.e.setDeltaMovement(Vec3.ZERO);
    }
    private static void unfreeze(Frozen f) {
        if (f.e.isRemoved()) return;
        if (f.e instanceof Mob m) m.setNoAi(f.noAi);
        f.e.setNoGravity(f.noGrav);
        if (f.e instanceof Projectile) f.e.setDeltaMovement(f.motion);
    }

    private static boolean patience(ServerPlayer p, double pw, double rg) {
        ServerLevel l = p.serverLevel();
        double radius = 20 * rg;
        List<Frozen> list = new ArrayList<>();
        for (Entity e : l.getEntitiesOfClass(Entity.class, p.getBoundingBox().inflate(radius), x -> x != p && (x instanceof Projectile || (x instanceof Mob && Util.valid((LivingEntity) x, p))) && x.distanceToSqr(p) <= radius * radius)) {
            Frozen f = new Frozen();
            f.e = e; f.noAi = e instanceof Mob m && m.isNoAi(); f.noGrav = e.isNoGravity(); f.motion = e.getDeltaMovement();
            list.add(f);
        }
        Util.sound(l, p.position(), SoundEvents.PLAYER_HURT_FREEZE, 1.5f, 0.6f);
        Util.sound(l, p.position(), SoundEvents.GLASS_BREAK, 1.0f, 0.5f);
        int dur = (int) (160 * pw);
        int[] t = {0};
        NEW.add(() -> {
            t[0]++;
            for (Frozen f : list) if (!f.e.isRemoved()) freeze(f);
            if (t[0] % 4 == 0)
                for (Frozen f : list) if (!f.e.isRemoved()) Util.burst(l, ParticleTypes.SNOWFLAKE, f.e.getBoundingBox().getCenter(), 3, 0.4, 0.01);
            if (t[0] % 6 == 0)
                for (int k = 0; k < 14; k++) {
                    double a = R.nextDouble() * Math.PI * 2, d = R.nextDouble() * radius;
                    Util.burst(l, Util.dust(Soul.PATIENCE.color, 1.2f), p.position().add(Math.cos(a) * d, 0.3 + R.nextDouble() * 3, Math.sin(a) * d), 1, 0.1, 0);
                }
            if (t[0] >= dur || !p.isAlive()) { for (Frozen f : list) unfreeze(f); return true; }
            return false;
        });
        return true;
    }

    // ================================================================= 3. Храбрость (оранжевая)
    private static boolean bravery(ServerPlayer p, double pw, double rg) {
        ServerLevel l = p.serverLevel();
        double radius = 12 * rg;
        Vec3 c = p.position();
        Util.sound(l, c, SoundEvents.GENERIC_EXPLODE, 1.5f, 0.6f);
        Util.sound(l, c, SoundEvents.ANVIL_LAND, 1.2f, 0.5f);
        for (LivingEntity e : Util.near(p, radius)) {
            Util.hurt(p, e, (float) (30 * pw));
            Util.push(e, c, 2.6, 1.0);
        }
        var state = l.getBlockState(p.blockPosition().below());
        int[] t = {0};
        NEW.add(() -> {                                              // расходящаяся ударная волна
            double r = 1 + t[0] * (radius / 8.0);
            for (int k = 0; k < 40; k++) {
                double a = k * Math.PI / 20;
                Vec3 pos = c.add(Math.cos(a) * r, 0.2, Math.sin(a) * r);
                l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.x, pos.y, pos.z, 4, 0.2, 0.4, 0.2, 0.2);
                Util.burst(l, Util.dust(Soul.BRAVERY.color, 1.8f), pos, 1, 0.1, 0);
            }
            return ++t[0] >= 8;
        });
        return true;
    }

    // ================================================================= 4. Целостность (синяя)
    private static boolean integrity(ServerPlayer p, double pw, double rg) {
        ServerLevel l = p.serverLevel();
        List<LivingEntity> ts = Util.near(p, 14 * rg);
        if (ts.isEmpty()) { p.displayClientMessage(Component.translatable("message.souls.notarget"), true); return false; }
        Map<LivingEntity, Boolean> grav = new HashMap<>();
        for (LivingEntity e : ts) grav.put(e, e.isNoGravity());
        Set<LivingEntity> done = new HashSet<>();
        Util.sound(l, p.position(), SoundEvents.BEACON_POWER_SELECT, 1.2f, 0.6f);
        int[] t = {0};
        NEW.add(() -> {
            int k = t[0]++;
            for (LivingEntity e : ts) {
                if (!e.isAlive() || done.contains(e)) continue;
                if (k < 20) { e.setNoGravity(true); e.setDeltaMovement(0, 0.3, 0); e.hurtMarked = true; }
                else if (k < 34) { e.setNoGravity(true); e.setDeltaMovement(Vec3.ZERO); e.hurtMarked = true;
                    Util.burst(l, Util.dust(Soul.INTEGRITY.color, 1.4f), Util.center(e), 2, 0.4, 0.01); }
                else if (k == 34) { e.setNoGravity(grav.get(e)); e.fallDistance = 0; e.setDeltaMovement(0, -2.4, 0); e.hurtMarked = true; }
                else if (e.onGround()) {
                    done.add(e);
                    Util.hurt(p, e, (float) (30 * pw));
                    var st = l.getBlockState(e.blockPosition().below());
                    Vec3 c = e.position();
                    l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, st), c.x, c.y + 0.2, c.z, 30, 0.6, 0.2, 0.6, 0.2);
                    Util.sound(l, c, SoundEvents.ANVIL_LAND, 1.0f, 0.6f);
                }
            }
            boolean end = k > 60 || !p.isAlive() || done.size() >= ts.size();
            if (end) for (LivingEntity e : ts) if (e.isAlive()) e.setNoGravity(grav.get(e));
            return end;
        });
        return true;
    }

    // ================================================================= 5. Настойчивость (фиолетовая)
    private static boolean perseverance(ServerPlayer p, double pw, double rg) {
        ServerLevel l = p.serverLevel();
        LivingEntity e = Util.aimed(p, 30 * rg, 25);
        if (e == null) { p.displayClientMessage(Component.translatable("message.souls.notarget"), true); return false; }
        boolean oldAi = e instanceof Mob m && m.isNoAi();
        Vec3 anchor = e.position();
        double h = Math.max(1.4, e.getBbHeight() / 2 + 0.4);
        int dur = (int) (200 * pw);
        Util.sound(l, anchor, SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.5f, 0.7f);
        int[] t = {0};
        NEW.add(() -> {
            t[0]++;
            if (!e.isAlive() || t[0] >= dur || !p.isAlive()) { if (e instanceof Mob m) m.setNoAi(oldAi); return true; }
            if (e instanceof Mob m) m.setNoAi(true);
            e.setDeltaMovement(Vec3.ZERO);
            if (e.position().distanceToSqr(anchor) > 0.04) e.teleportTo(anchor.x, anchor.y, anchor.z);
            if (t[0] % 4 == 0) {                                      // решётка клетки из частиц
                Vec3 c = e.getBoundingBox().getCenter();
                for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) for (int k = -3; k <= 3; k++) {
                    double u = k / 3.0 * h;
                    Util.burst(l, Util.dust(Soul.PERSEVERANCE.color, 1.1f), c.add(a * h, b * h, u), 1, 0.01, 0);
                    Util.burst(l, Util.dust(Soul.PERSEVERANCE.color, 1.1f), c.add(a * h, u, b * h), 1, 0.01, 0);
                    Util.burst(l, Util.dust(Soul.PERSEVERANCE.color, 1.1f), c.add(u, a * h, b * h), 1, 0.01, 0);
                }
            }
            return false;
        });
        return true;
    }

    // ================================================================= 6. Доброта (зелёная)
    private static boolean kindness(ServerPlayer p, double pw, double rg) {
        ServerLevel l = p.serverLevel();
        long end = l.getGameTime() + (long) (200 * pw);
        double radius = 8 * rg;
        DOMES.put(p.getUUID(), new double[]{end, radius});
        Util.sound(l, p.position(), SoundEvents.BEACON_ACTIVATE, 1.5f, 1.3f);
        int[] t = {0};
        NEW.add(() -> {
            if (!p.isAlive() || l.getGameTime() >= end) { double[] d = DOMES.get(p.getUUID()); if (d != null && d[0] == end) DOMES.remove(p.getUUID()); return true; }
            if (t[0]++ % 3 == 0) {
                Vec3 c = p.position();
                for (int k = 0; k < 90; k++) {
                    Vec3 d = new Vec3(R.nextGaussian(), Math.abs(R.nextGaussian()), R.nextGaussian());
                    d = d.lengthSqr() < 1e-4 ? new Vec3(0, 1, 0) : d.normalize();
                    Util.burst(l, Util.dust(Soul.KINDNESS.color, 1.5f), c.add(d.scale(radius)), 1, 0.02, 0);
                }
                if (t[0] % 12 == 1) Util.burst(l, ParticleTypes.HAPPY_VILLAGER, c.add(0, 1, 0), 12, radius * 0.5, 0);
            }
            return false;
        });
        return true;
    }

    // ================================================================= 7. Справедливость (жёлтая)
    private static boolean justice(ServerPlayer p, double pw, double rg) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 start = p.getEyePosition().add(look.scale(1.2)).add(0, -0.25, 0);
        double len = 60 * rg, width = 2.5 * rg;
        Vec3 end = start.add(look.scale(len));
        Vec3 hit = clipPoint(p, len);
        if (hit != null) end = hit;
        final Vec3 fEnd = end;
        Util.sound(l, start, SoundEvents.WARDEN_SONIC_BOOM, 1.5f, 1.3f);
        Util.sound(l, start, SoundEvents.BEACON_ACTIVATE, 1.5f, 0.6f);
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new AABB(start, fEnd).inflate(width + 1), x -> Util.valid(x, p))) {
            if (Util.distSeg(Util.center(e), start, fEnd) <= width) {
                Util.hurt(p, e, (float) (40 * pw));
                Util.burst(l, Util.dust(Soul.JUSTICE.color, 2.0f), Util.center(e), 20, 0.5, 0.1);
            }
        }
        double total = start.distanceTo(fEnd);
        Vec3 dir = fEnd.subtract(start).normalize();
        Vec3 u = dir.cross(new Vec3(0, 1, 0));
        u = u.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : u.normalize();
        Vec3 v = dir.cross(u).normalize();
        final Vec3 fu = u, fv = v;
        int[] t = {0};
        NEW.add(() -> {                                              // луч светится 10 тиков
            for (double d = 0; d < total; d += 1.5) {
                Vec3 c = start.add(dir.scale(d));
                Util.burst(l, ParticleTypes.END_ROD, c, 1, 0.1, 0.01);
                for (int k = 0; k < 4; k++) {
                    double a = k * Math.PI / 2 + t[0] * 0.5;
                    Util.burst(l, Util.dust(Soul.JUSTICE.color, 2.0f), c.add(fu.scale(Math.cos(a) * width * 0.7)).add(fv.scale(Math.sin(a) * width * 0.7)), 1, 0.02, 0);
                }
            }
            return ++t[0] >= 10;
        });
        return true;
    }

    // ================================================================= 8. Божественная форма (все 7 душ)
    private static boolean rainbow(ServerPlayer p, double pw, double rg) {
        ServerLevel l = p.serverLevel();
        long now = l.getGameTime();
        double radius = 30 * rg;
        PlayerData.setLock(p, now + 160 + 2400);                     // после взрыва все души без сил ещё 2 минуты
        Sync.send(p);
        INVULN.put(p.getUUID(), now + 300);                          // 15 секунд неуязвимости
        p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0));
        Util.sound(l, p.position(), SoundEvents.END_PORTAL_SPAWN, 1.5f, 1.2f);
        Util.sound(l, p.position(), SoundEvents.BEACON_POWER_SELECT, 1.5f, 0.5f);

        List<LivingEntity> lifted = Util.near(p, radius);
        Map<LivingEntity, Boolean> grav = new HashMap<>();
        for (LivingEntity e : lifted) grav.put(e, e.isNoGravity());
        int[] t = {0};
        NEW.add(() -> {
            int k = t[0]++;
            if (!p.isAlive()) { for (LivingEntity e : lifted) if (e.isAlive()) e.setNoGravity(grav.get(e)); return true; }
            p.fallDistance = 0;
            // все враги в радиусе поднимаются в воздух
            for (LivingEntity e : lifted) {
                if (!e.isAlive() || k >= 160) continue;
                e.setNoGravity(true);
                e.setDeltaMovement(0, k < 40 ? 0.25 : 0, 0);
                e.hurtMarked = true;
            }
            Vec3 pos = p.position();
            // огромная радужная сфера над игроком
            Vec3 sc = pos.add(0, 7, 0);
            double sr = (0.8 + 3.7 * Math.min(1.0, k / 60.0)) * (1 + 0.05 * Math.sin(k * 0.4));
            for (int i = 0; i < 90; i++) {
                Vec3 d = new Vec3(R.nextGaussian(), R.nextGaussian(), R.nextGaussian());
                d = d.lengthSqr() < 1e-4 ? new Vec3(0, 1, 0) : d.normalize();
                Util.burst(l, Util.dust(Util.hue(d.y * 0.5 + k * 0.02 + d.x * 0.3), 1.8f), sc.add(d.scale(sr)), 1, 0.02, 0);
            }
            // семь цветов душ кружат вокруг игрока
            for (int i = 0; i < 7; i++) {
                double a = k * 0.15 + i * Math.PI * 2 / 7;
                Vec3 o = pos.add(Math.cos(a) * 1.5, 1.0 + 0.4 * Math.sin(k * 0.1 + i), Math.sin(a) * 1.5);
                Util.burst(l, Util.dust(Soul.byIndex(i).color, 2.0f), o, 1, 0.03, 0);
            }
            if (k == 160) {                                          // взрыв сферы
                Util.sound(l, sc, SoundEvents.GENERIC_EXPLODE, 2.0f, 0.5f);
                Util.sound(l, sc, SoundEvents.LIGHTNING_BOLT_THUNDER, 2.0f, 0.8f);
                Util.burst(l, ParticleTypes.EXPLOSION_EMITTER, sc, 6, 1.5, 0);
                for (int ring = 0; ring < 7; ring++)
                    for (int i = 0; i < 60; i++) {
                        double a = i * Math.PI / 30, rr = 3 + ring * 3.5;
                        Util.burst(l, Util.dust(Soul.byIndex(ring).color, 2.5f), sc.add(Math.cos(a) * rr, -ring * 0.5, Math.sin(a) * rr), 1, 0.05, 0);
                    }
                for (LivingEntity e : Util.near(p, radius)) {
                    Util.hurt(p, e, (float) (100 * pw));
                    Util.push(e, p.position(), 3.0, 1.2);
                }
                for (LivingEntity e : lifted) if (e.isAlive()) e.setNoGravity(grav.get(e));
            }
            return k >= 170;
        });
        return true;
    }
}
