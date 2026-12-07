package pl.aurora.client.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Animowane efekty 3D: duszek, Kosiarz, czaszka, cięcie, fala, liczby obrażeń. */
public final class Effects3D {
    private Effects3D() {}

    // ---------------- obrazki pikselowe (własne projekty) ----------------

    public static final String[] GHOST = {
            "...XXXXX...",
            ".XXXXXXXXX.",
            "XXXXXXXXXXX",
            "XXBBXXXBBXX",
            "XXBBXXXBBXX",
            "XXXXXXXXXXX",
            "XXXXXMMXXXX",
            "XXXXXMMXXXX",
            "XXXXXXXXXXX",
            "XXXXXXXXXXX",
            "XX.XXX.XXX.",
            "X...X...X..",
    };

    /** Kosiarz – zakapturzona postać z kosą */
    public static final String[] REAPER = {
            "..SSSSSSSSW...",
            ".SS.......W...",
            "SS........W...",
            "....HHH...W...",
            "...HHHHH..W...",
            "..HHFFFHH.W...",
            "..HFEFEFH.W...",
            "..HHFFFHHHW...",
            ".HHHHHHHHHW...",
            ".HHHHHHH..W...",
            "HHHHHHHHH.W...",
            "HHHHHHHHH.W...",
            ".HHHHHHHH.W...",
            ".HHHHHHHH.W...",
            "HH.HH.HH..W...",
            "..........W...",
    };

    public static final String[] SKULL = {
            "..XXXXX..",
            ".XXXXXXX.",
            "XXXXXXXXX",
            "XX..X..XX",
            "XX..X..XX",
            "XXXX.XXXX",
            ".XXXXXXX.",
            "..X.X.X..",
    };

    public static final Map<Character, Integer> GHOST_PAL = Map.of('X', 0xF0F4F8FF, 'B', 0xFF1A1A2E, 'M', 0xFF2A2A40);
    public static final Map<Character, Integer> REAPER_PAL = Map.of(
            'S', 0xFFD9E2EC, 'W', 0xFF6B4A2B, 'H', 0xFF241634, 'F', 0xFF07050C, 'E', 0xFFFF2B4A);
    public static final Map<Character, Integer> SKULL_PAL = Map.of('X', 0xFFEDEDE5);

    // ---------------------------------------------------------------------

    public abstract static class Fx {
        public final Vec3d pos;
        public int age;
        public final int life;
        protected Fx(Vec3d pos, int life) { this.pos = pos; this.life = life; }
        public void tick() {}
        public abstract void render(World3D w, float t);
        protected float progress(float delta) { return Math.min(1f, (age + delta) / life); }
    }

    private static final List<Fx> FX = new ArrayList<>();

    public static void add(Fx fx) { if (FX.size() < 200) FX.add(fx); }
    public static void clear() { FX.clear(); }

    public static void tick() {
        Iterator<Fx> it = FX.iterator();
        while (it.hasNext()) {
            Fx f = it.next();
            f.age++;
            f.tick();
            if (f.age >= f.life) it.remove();
        }
    }

    public static void render(World3D w) {
        if (FX.isEmpty()) return;
        Render3D.begin();
        for (Fx f : new ArrayList<>(FX)) {
            if (f.pos.squaredDistanceTo(w.cam) > 96 * 96) continue;
            f.render(w, w.delta);
        }
        Render3D.end();
    }

    // ------------------------------ efekty -------------------------------

    /** mały duszek wylatujący z trafionego gracza */
    public static class Ghost extends Fx {
        private final float scale, sway;
        public Ghost(Vec3d pos, float scale) { super(pos, 34); this.scale = scale; this.sway = (float) (Math.random() * 6.28); }
        @Override public void render(World3D w, float d) {
            float p = progress(d);
            double rise = Anim.easeOut(p) * 1.3 * scale;
            double sx = Math.sin(p * 9 + sway) * 0.15;
            MatrixStack ms = w.billboard(pos.x + w.right.x * sx, pos.y + rise, pos.z + w.right.z * sx);
            float a = p < 0.15f ? p / 0.15f : 1f - Math.max(0, (p - 0.5f) / 0.5f);
            Render3D.sprite(ms, GHOST, GHOST_PAL, 0.055f * scale, a * 0.9f);
        }
    }

    /** Kosiarz – pojawia się obok ofiary i ścina ją kosą */
    public static class Reaper extends Fx {
        private boolean slashed;
        public Reaper(Vec3d pos) { super(pos, 46); }
        @Override public void tick() {
            if (age == 12 && !slashed) {
                slashed = true;
                Particles.blood(pos.add(0, 1, 0), 40);
                add(new Slash(pos.add(0, 1.0, 0)));
                add(new Skull(pos.add(0, 1.6, 0)));
            }
        }
        @Override public void render(World3D w, float d) {
            float t = age + d;
            float a = t < 6 ? t / 6f : t > 32 ? Math.max(0, 1 - (t - 32) / 14f) : 1f;
            double rise = t < 6 ? (t / 6f - 1) * 0.5 : t > 32 ? (t - 32) * 0.05 : 0;
            double side = 0.9;
            MatrixStack ms = w.billboard(pos.x + w.right.x * side, pos.y + rise, pos.z + w.right.z * side);
            float swing;
            if (t < 8) swing = -35;
            else if (t < 14) swing = -35 + (t - 8) / 6f * 110;
            else swing = 75 - Math.min(1, (t - 14) / 10f) * 60;
            ms.translate(0, 0.4, 0);
            ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(swing * 0.45f));
            ms.translate(0, -0.4, 0);
            Render3D.sprite(ms, REAPER, REAPER_PAL, 0.12f, a);
        }
    }

    public static class Slash extends Fx {
        public Slash(Vec3d pos) { super(pos, 10); }
        @Override public void render(World3D w, float d) {
            float p = progress(d);
            MatrixStack ms = w.billboard(pos.x, pos.y, pos.z);
            ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-30));
            Render3D.arc(ms, 1.1f, 0.35f, 200 - p * 40, 340 + p * 20, 0xFFFF2B4A, 1 - p);
            Render3D.arc(ms, 1.0f, 0.18f, 210 - p * 40, 330 + p * 20, 0xFFFFFFFF, (1 - p) * 0.8f);
        }
    }

    public static class Skull extends Fx {
        public Skull(Vec3d pos) { super(pos, 40); }
        @Override public void render(World3D w, float d) {
            float p = progress(d);
            float a = p < 0.1f ? p / 0.1f : 1 - Math.max(0, (p - 0.6f) / 0.4f);
            MatrixStack ms = w.billboard(pos.x, pos.y + p * 0.6, pos.z);
            float s = 0.06f * (1 + 0.2f * (float) Math.sin(p * 20));
            Render3D.sprite(ms, SKULL, SKULL_PAL, s, a);
        }
    }

    /** fala uderzeniowa na ziemi */
    public static class Shockwave extends Fx {
        public Shockwave(Vec3d pos) { super(pos, 20); }
        @Override public void render(World3D w, float d) {
            float p = Anim.easeOut(progress(d));
            float r = 0.3f + p * 3.5f;
            Render3D.flatRing(w, pos.x, pos.y + 0.05, pos.z, r * 0.75f, r, 48, 0, 1 - p);
        }
    }

    /** okrąg po skoku / lądowaniu */
    public static class JumpCircle extends Fx {
        private final float max;
        public JumpCircle(Vec3d pos, float max) { super(pos, 22); this.max = max; }
        @Override public void render(World3D w, float d) {
            float p = Anim.easeOut(progress(d));
            float r = 0.2f + p * max;
            Render3D.flatRing(w, pos.x, pos.y + 0.02, pos.z, r * 0.6f, r, 40, 0, 1 - progress(d));
        }
    }

    /** liczba obrażeń unosząca się nad celem */
    public static class Number extends Fx {
        private final String text;
        private final int color;
        private final double ox, oz;
        public Number(Vec3d pos, String text, int color) {
            super(pos, 26);
            this.text = text; this.color = color;
            this.ox = (Math.random() - 0.5) * 0.6; this.oz = (Math.random() - 0.5) * 0.6;
        }
        @Override public void render(World3D w, float d) {
            float p = progress(d);
            float a = 1 - Math.max(0, (p - 0.6f) / 0.4f);
            int col = Colors.alpha(color, (int) (255 * a));
            if (Colors.a(col) < 8) return;
            float s = 0.028f * (p < 0.15f ? 0.6f + p / 0.15f * 0.6f : 1.2f - (p - 0.15f) * 0.3f);
            Render3D.text(w, text, pos.x + ox, pos.y + Anim.easeOut(p) * 0.7, pos.z + oz, s, col);
            Render3D.begin();
        }
    }

    // ------------------------- cząsteczki pomocnicze ----------------------

    public static final class Particles {
        private Particles() {}
        public static void blood(Vec3d p, int count) {
            var mc = MinecraftClient.getInstance();
            var eff = new net.minecraft.particle.BlockStateParticleEffect(net.minecraft.particle.ParticleTypes.BLOCK,
                    net.minecraft.block.Blocks.REDSTONE_BLOCK.getDefaultState());
            for (int i = 0; i < count; i++) {
                mc.particleManager.addParticle(eff, p.x, p.y, p.z,
                        (Math.random() - 0.5) * 0.6, Math.random() * 0.5, (Math.random() - 0.5) * 0.6);
            }
        }

        public static void burst(net.minecraft.particle.ParticleEffect type, Vec3d p, int count, double speed) {
            var mc = MinecraftClient.getInstance();
            for (int i = 0; i < count; i++) {
                mc.particleManager.addParticle(type, p.x + (Math.random() - 0.5) * 0.4, p.y + (Math.random() - 0.5) * 0.4,
                        p.z + (Math.random() - 0.5) * 0.4,
                        (Math.random() - 0.5) * speed, (Math.random() - 0.2) * speed, (Math.random() - 0.5) * speed);
            }
        }
    }
}
