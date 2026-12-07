package pl.aurora.client.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import pl.aurora.client.module.Module;
import pl.aurora.client.module.ModuleManager;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Śledzi cel, trafienia, zabójstwa, serie i combo. */
public final class Combat {
    private Combat() {}

    private static final class Tracked {
        final LivingEntity e; long lastHit; float lastHealth;
        Tracked(LivingEntity e, long t) { this.e = e; this.lastHit = t; this.lastHealth = e.getHealth(); }
    }

    private static final Map<Integer, Tracked> TRACKED = new HashMap<>();
    private static LivingEntity target;
    private static long targetTime;
    private static Object lastWorld;
    private static boolean wasDead;
    private static int prevHurt;

    public static int kills, deaths, streak, bestStreak, combo;
    public static long lastComboHit, sessionStart = System.currentTimeMillis();

    public static void onAttack(Entity e) {
        if (!(e instanceof LivingEntity le) || !le.isAlive()) return;
        long now = System.currentTimeMillis();
        target = le;
        targetTime = now;
        Tracked t = TRACKED.get(le.getId());
        if (t == null || t.e != le) TRACKED.put(le.getId(), new Tracked(le, now));
        else t.lastHit = now;
        combo++;
        lastComboHit = now;
        for (Module m : ModuleManager.MODULES) {
            if (m.isEnabled()) {
                try { m.onAttack(le); } catch (Throwable ex) { ModuleManager.report(m, ex); }
            }
        }
    }

    public static LivingEntity target() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (target == null || mc.player == null) return null;
        if (!target.isAlive() || target.isRemoved() || System.currentTimeMillis() - targetTime > 6000
                || target.squaredDistanceTo(mc.player) > 20 * 20) return null;
        return target;
    }

    public static void tick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world != lastWorld) {
            lastWorld = mc.world;
            TRACKED.clear();
            target = null;
            Effects3D.clear();
            if (mc.world != null) sessionStart = System.currentTimeMillis();
        }
        if (mc.player == null || mc.world == null) return;
        long now = System.currentTimeMillis();

        // własna śmierć
        boolean dead = mc.player.isDead();
        if (dead && !wasDead) { deaths++; streak = 0; combo = 0; }
        wasDead = dead;

        // combo resetuje się gdy dostaniesz hita albo po 2.5 s
        int hurt = mc.player.hurtTime;
        if (hurt > prevHurt) combo = 0;
        prevHurt = hurt;
        if (now - lastComboHit > 2500) combo = 0;

        Iterator<Tracked> it = TRACKED.values().iterator();
        while (it.hasNext()) {
            Tracked t = it.next();
            LivingEntity e = t.e;
            boolean killed = e.isDead() || e.getHealth() <= 0
                    || (e.isRemoved() && e.getRemovalReason() == Entity.RemovalReason.KILLED);
            if (killed) {
                if (now - t.lastHit < 4000) kill(e);
                it.remove();
                continue;
            }
            if (e.isRemoved() || now - t.lastHit > 15000) { it.remove(); continue; }
            float h = e.getHealth();
            if (h < t.lastHealth - 0.01f) damaged(e, t.lastHealth - h);
            t.lastHealth = h;
        }
    }

    private static void damaged(LivingEntity e, float amount) {
        pl.aurora.client.modules.RenderModules.HitNumbers hn = ModuleManager.get(pl.aurora.client.modules.RenderModules.HitNumbers.class);
        if (hn != null && hn.isEnabled()) hn.spawn(e, amount);
    }

    private static void kill(LivingEntity e) {
        kills++;
        streak++;
        bestStreak = Math.max(bestStreak, streak);
        for (Module m : ModuleManager.MODULES) {
            if (m.isEnabled()) {
                try { m.onKill(e); } catch (Throwable ex) { ModuleManager.report(m, ex); }
            }
        }
    }

    public static Vec3d center(Entity e) {
        return e.getPos().add(0, e.getHeight() * 0.6, 0);
    }
}
