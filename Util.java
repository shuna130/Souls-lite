package dev.souls.server;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Util {
    private Util() { }

    public static boolean valid(LivingEntity e, Player owner) {
        if (e == owner || !e.isAlive() || e instanceof ArmorStand) return false;
        if (e instanceof TamableAnimal t && t.isOwnedBy(owner)) return false;
        if (e instanceof Player o && !owner.canHarmPlayer(o)) return false;
        return !e.isAlliedTo(owner);
    }

    public static void hurt(ServerPlayer p, LivingEntity e, float dmg) {
        e.invulnerableTime = 0;
        e.hurt(p.damageSources().playerAttack(p), dmg);
    }

    public static void push(LivingEntity e, Vec3 from, double strength, double up) {
        Vec3 d = e.position().subtract(from);
        d = new Vec3(d.x, 0, d.z);
        d = d.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : d.normalize();
        e.setDeltaMovement(d.x * strength, up, d.z * strength);
        e.hurtMarked = true;
    }

    public static Vec3 center(LivingEntity e) { return e.getBoundingBox().getCenter(); }

    public static List<LivingEntity> near(ServerPlayer p, double radius) {
        List<LivingEntity> l = new ArrayList<>(p.level().getEntitiesOfClass(LivingEntity.class,
                p.getBoundingBox().inflate(radius), e -> valid(e, p) && e.distanceToSqr(p) <= radius * radius));
        l.sort(Comparator.comparingDouble(e -> e.distanceToSqr(p)));
        return l;
    }

    public static LivingEntity aimed(ServerPlayer p, double range, double maxAngleDeg) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity best = null; double bestA = Math.cos(Math.toRadians(maxAngleDeg));
        for (LivingEntity e : near(p, range)) {
            double c = center(e).subtract(eye).normalize().dot(look);
            if (c > bestA) { bestA = c; best = e; }
        }
        return best;
    }

    public static double distSeg(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double t = Mth.clamp(p.subtract(a).dot(ab) / ab.lengthSqr(), 0, 1);
        return p.distanceTo(a.add(ab.scale(t)));
    }

    public static ParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(new Vector3f(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f), size);
    }

    /** Цвет радуги по оттенку 0..1. */
    public static int hue(double h) {
        h = h - Math.floor(h);
        double x = h * 6, f = x - Math.floor(x);
        double r, g, b;
        switch ((int) x % 6) {
            case 0 -> { r = 1; g = f; b = 0; }
            case 1 -> { r = 1 - f; g = 1; b = 0; }
            case 2 -> { r = 0; g = 1; b = f; }
            case 3 -> { r = 0; g = 1 - f; b = 1; }
            case 4 -> { r = f; g = 0; b = 1; }
            default -> { r = 1; g = 0; b = 1 - f; }
        }
        return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    public static void burst(ServerLevel l, ParticleOptions o, Vec3 p, int n, double spread, double speed) {
        l.sendParticles(o, p.x, p.y, p.z, n, spread, spread, spread, speed);
    }

    public static void sound(ServerLevel l, Vec3 p, SoundEvent s, float vol, float pitch) {
        l.playSound(null, p.x, p.y, p.z, s, SoundSource.PLAYERS, vol, pitch);
    }
}
