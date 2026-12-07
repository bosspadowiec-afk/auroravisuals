package pl.aurora.client.modules;

import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import pl.aurora.client.module.Category;
import pl.aurora.client.module.Module;
import pl.aurora.client.module.ModuleManager;
import pl.aurora.client.setting.Setting;
import pl.aurora.client.util.Colors;
import pl.aurora.client.util.Render3D;
import pl.aurora.client.util.World3D;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 5 modułów świata: zorza, spadające gwiazdy, pora dnia, pogoda, cząsteczki. */
public final class WorldModules {
    private WorldModules() {}

    public static void register() {
        ModuleManager.add(new Aurora());
        ModuleManager.add(new ShootingStars());
        ModuleManager.add(new TimeChanger());
        ModuleManager.add(new WeatherChanger());
        ModuleManager.add(new WorldParticles());
    }

    static float night(net.minecraft.client.MinecraftClient mc) {
        long t = mc.world.getTimeOfDay() % 24000L;
        if (t < 12000 || t > 24000) return 0;
        if (t < 13500) return (t - 12000) / 1500f;
        if (t > 22500) return (24000 - t) / 1500f;
        return 1;
    }

    public static class Aurora extends Module {
        final Setting.Mode colors = add(new Setting.Mode("Kolory", "Klasyczna", "Klasyczna", "Motyw", "Różowa", "Lodowa"));
        final Setting.Bool always = add(new Setting.Bool("Także w dzień", false));
        final Setting.Num brightness = add(new Setting.Num("Jasność", 0.7, 0.2, 1.0, 0.05));
        public Aurora() { super("Aurora", "Zorza polarna na niebie", Category.WORLD); }
        @Override public String suffix() { return colors.get(); }

        private int[] palette() {
            return switch (colors.get()) {
                case "Motyw" -> new int[]{Colors.primary(), Colors.secondary()};
                case "Różowa" -> new int[]{0xFFFF5FC8, 0xFF7B4DFF};
                case "Lodowa" -> new int[]{0xFF7DF9FF, 0xFF3A7BFF};
                default -> new int[]{0xFF39FF9A, 0xFFB15CFF};
            };
        }

        @Override public void onWorld(World3D w) {
            float vis = always.on() ? 1 : night(mc);
            vis *= 1 - mc.world.getRainGradient(w.delta);
            if (vis <= 0.01f) return;
            Matrix4f m = w.sky().peek().getPositionMatrix();
            float t = (System.currentTimeMillis() % 1_000_000L) / 1000f;
            int[] pal = palette();
            var b = Render3D.quads();
            for (int band = 0; band < 3; band++) {
                double base = Math.toRadians(-30 + band * 70);
                int seg = 70;
                for (int i = 0; i < seg; i++) {
                    float[] p1 = point(band, i, seg, base, t), p2 = point(band, i + 1, seg, base, t);
                    float k1 = (float) (Math.sin(i * 0.15 + t * 0.4 + band) * 0.5 + 0.5);
                    float k2 = (float) (Math.sin((i + 1) * 0.15 + t * 0.4 + band) * 0.5 + 0.5);
                    float edge1 = (float) Math.sin(Math.PI * i / seg), edge2 = (float) Math.sin(Math.PI * (i + 1) / seg);
                    float a1 = vis * brightness.f() * edge1 * (0.55f + 0.45f * (float) Math.sin(i * 0.4 + t * 1.3));
                    float a2 = vis * brightness.f() * edge2 * (0.55f + 0.45f * (float) Math.sin((i + 1) * 0.4 + t * 1.3));
                    int c1 = Colors.lerp(pal[0], pal[1], k1 * 0.4f), c2 = Colors.lerp(pal[0], pal[1], k2 * 0.4f);
                    int top1 = Colors.lerp(pal[0], pal[1], 0.6f + k1 * 0.4f), top2 = Colors.lerp(pal[0], pal[1], 0.6f + k2 * 0.4f);
                    // dolna krawędź (rozbłysk)
                    Render3D.v(b, m, p1[0], p1[1] - 3, p1[2], Colors.alpha(c1, 0));
                    Render3D.v(b, m, p2[0], p2[1] - 3, p2[2], Colors.alpha(c2, 0));
                    Render3D.v(b, m, p2[0], p2[1], p2[2], Colors.alpha(c2, a2 * 0.9f));
                    Render3D.v(b, m, p1[0], p1[1], p1[2], Colors.alpha(c1, a1 * 0.9f));
                    // kurtyna do góry
                    Render3D.v(b, m, p1[0], p1[1], p1[2], Colors.alpha(c1, a1 * 0.9f));
                    Render3D.v(b, m, p2[0], p2[1], p2[2], Colors.alpha(c2, a2 * 0.9f));
                    Render3D.v(b, m, p2[0], p2[3], p2[2], Colors.alpha(top2, 0));
                    Render3D.v(b, m, p1[0], p1[3], p1[2], Colors.alpha(top1, 0));
                }
            }
            Render3D.draw(b);
        }

        /** {x, dolY, z, górnaY} względem kamery */
        private float[] point(int band, int i, int seg, double base, float t) {
            double ang = base + Math.toRadians(-60 + 120.0 * i / seg);
            double dist = 105 + Math.sin(i * 0.18 + t * 0.25 + band * 2) * 14;
            float x = (float) (Math.sin(ang) * dist), z = (float) (-Math.cos(ang) * dist);
            float y0 = (float) (38 + band * 6 + Math.sin(i * 0.11 + t * 0.5 + band) * 5);
            float y1 = (float) (y0 + 26 + Math.sin(i * 0.23 - t * 0.7 + band * 3) * 9);
            return new float[]{x, y0, z, y1};
        }
    }

    public static class ShootingStars extends Module {
        final Setting.Num rate = add(new Setting.Num("Częstość", 3, 1, 10, 1));
        private final List<float[]> stars = new ArrayList<>(); // x,y,z,dx,dy,dz,age,life
        private final Random rnd = new Random();
        public ShootingStars() { super("ShootingStars", "Spadające gwiazdy nocą", Category.WORLD); }
        @Override public void onTick() {
            if (mc.world == null) return;
            if (night(mc) > 0.5f && rnd.nextInt(200) < rate.i() * 2) {
                double ang = rnd.nextDouble() * Math.PI * 2;
                float x = (float) Math.sin(ang) * 110, z = (float) Math.cos(ang) * 110, y = 50 + rnd.nextFloat() * 40;
                float dx = (rnd.nextFloat() - 0.5f) * 6, dz = (rnd.nextFloat() - 0.5f) * 6;
                stars.add(new float[]{x, y, z, dx, -1.5f - rnd.nextFloat(), dz, 0, 18 + rnd.nextInt(10)});
            }
            stars.removeIf(s -> ++s[6] > s[7]);
        }
        @Override public void onWorld(World3D w) {
            if (stars.isEmpty()) return;
            Matrix4f m = w.sky().peek().getPositionMatrix();
            var b = Render3D.quads();
            for (float[] s : stars) {
                float age = s[6] + w.delta;
                float a = (float) Math.sin(Math.PI * age / s[7]);
                Vector3f head = new Vector3f(s[0] + s[3] * age, s[1] + s[4] * age, s[2] + s[5] * age);
                Vector3f tail = new Vector3f(s[3], s[4], s[5]).mul(-6).add(head);
                Vector3f dir = new Vector3f(head).sub(tail);
                Vector3f side = new Vector3f(dir).cross(new Vector3f(head).normalize()).normalize().mul(0.35f);
                Render3D.v(b, m, head.x - side.x, head.y - side.y, head.z - side.z, Colors.alpha(0xFFFFFFFF, a));
                Render3D.v(b, m, head.x + side.x, head.y + side.y, head.z + side.z, Colors.alpha(0xFFFFFFFF, a));
                Render3D.v(b, m, tail.x, tail.y, tail.z, Colors.alpha(0xFF9FD8FF, 0));
                Render3D.v(b, m, tail.x, tail.y, tail.z, Colors.alpha(0xFF9FD8FF, 0));
            }
            Render3D.draw(b);
        }
    }

    public static class TimeChanger extends Module {
        final Setting.Mode time = add(new Setting.Mode("Pora", "Noc", "Rano", "Dzień", "Zachód", "Noc", "Północ"));
        public TimeChanger() { super("TimeChanger", "Zmienia porę dnia (tylko u ciebie)", Category.WORLD); }
        @Override public String suffix() { return time.get(); }
        @Override public void onTick() {
            if (mc.world == null) return;
            long t = switch (time.get()) { case "Rano" -> 0; case "Dzień" -> 6000; case "Zachód" -> 12300; case "Północ" -> 18000; default -> 15000; };
            mc.world.getLevelProperties().setTimeOfDay(t);
        }
    }

    public static class WeatherChanger extends Module {
        final Setting.Mode weather = add(new Setting.Mode("Pogoda", "Czysto", "Czysto", "Deszcz", "Burza"));
        public WeatherChanger() { super("WeatherChanger", "Zmienia pogodę (tylko u ciebie)", Category.WORLD); }
        @Override public String suffix() { return weather.get(); }
        @Override public void onTick() {
            if (mc.world == null) return;
            float rain = weather.is("Czysto") ? 0 : 1, thunder = weather.is("Burza") ? 1 : 0;
            mc.world.setRainGradient(rain);
            mc.world.setThunderGradient(thunder);
        }
    }

    public static class WorldParticles extends Module {
        final Setting.Mode type = add(new Setting.Mode("Rodzaj", "Śnieg", "Śnieg", "Gwiazdy", "Wiśnie", "Iskry", "Dusze", "Magia"));
        final Setting.Num amount = add(new Setting.Num("Ilość", 4, 1, 15, 1));
        private final Random rnd = new Random();
        public WorldParticles() { super("WorldParticles", "Ozdobne cząsteczki wokół ciebie", Category.WORLD); }
        @Override public String suffix() { return type.get(); }
        @Override public void onTick() {
            if (mc.player == null) return;
            ParticleEffect p = switch (type.get()) {
                case "Gwiazdy" -> ParticleTypes.END_ROD;
                case "Wiśnie" -> ParticleTypes.CHERRY_LEAVES;
                case "Iskry" -> ParticleTypes.ELECTRIC_SPARK;
                case "Dusze" -> ParticleTypes.SOUL_FIRE_FLAME;
                case "Magia" -> ParticleTypes.WITCH;
                default -> ParticleTypes.SNOWFLAKE;
            };
            Vec3d pos = mc.player.getPos();
            for (int i = 0; i < amount.i(); i++) {
                double x = pos.x + (rnd.nextDouble() - 0.5) * 24, y = pos.y + rnd.nextDouble() * 10 - 1, z = pos.z + (rnd.nextDouble() - 0.5) * 24;
                double vy = type.is("Śnieg") || type.is("Wiśnie") ? -0.05 : 0.01;
                mc.particleManager.addParticle(p, x, y, z, 0, vy, 0);
            }
        }
    }
}
