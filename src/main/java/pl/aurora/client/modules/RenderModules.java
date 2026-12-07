package pl.aurora.client.modules;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import org.joml.Matrix4f;
import pl.aurora.client.AuroraClient;
import pl.aurora.client.module.Category;
import pl.aurora.client.module.Module;
import pl.aurora.client.module.ModuleManager;
import pl.aurora.client.module.OptionModule;
import pl.aurora.client.setting.Setting;
import pl.aurora.client.util.Colors;
import pl.aurora.client.util.Combat;
import pl.aurora.client.util.Effects3D;
import pl.aurora.client.util.Render2D;
import pl.aurora.client.util.Render3D;
import pl.aurora.client.util.World3D;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 19 modułów wizualnych. */
public final class RenderModules {
    private RenderModules() {}

    public static void register() {
        ModuleManager.add(new TargetEsp());
        ModuleManager.add(new Fullbright());
        ModuleManager.add(new Crosshair());
        ModuleManager.add(new NoHurtCam());
        ModuleManager.add(new ViewModel());
        ModuleManager.add(new Trails());
        ModuleManager.add(new JumpCircles());
        ModuleManager.add(new ChinaHat());
        ModuleManager.add(new BlockOverlay());
        ModuleManager.add(new Zoom());
        ModuleManager.add(new HitNumbers());
        ModuleManager.add(new Vignette());
        ModuleManager.add(new LowHpWarning());
        ModuleManager.add(new SlowSwing());
        ModuleManager.add(new Hitboxes());
        ModuleManager.add(new OptionModule<>("NoFovChange", "FOV nie zmienia się przy biegu/łuku", Category.RENDER, o -> o.getFovEffectScale(), () -> 0.0, false));
        ModuleManager.add(new OptionModule<>("NoDistortion", "Brak falowania ekranu (portal, nudności)", Category.RENDER, o -> o.getDistortionEffectScale(), () -> 0.0, false));
        ModuleManager.add(new OptionModule<>("NoBobbing", "Wyłącza bujanie kamery", Category.RENDER, o -> o.getBobView(), () -> false, false));
        ModuleManager.add(new MenuBackground());
    }

    // =====================================================================

    public static class TargetEsp extends Module {
        final Setting.Mode mode = add(new Setting.Mode("Tryb", "Okrąg", "Okrąg", "Orby", "Duszki", "Pudełko"));
        final Setting.Num speed = add(new Setting.Num("Prędkość", 1.0, 0.3, 3.0, 0.1));
        final Setting.Bool aimed = add(new Setting.Bool("Też celowany", false));
        public TargetEsp() { super("TargetESP", "Efekt na przeciwniku, którego bijesz", Category.RENDER); }
        @Override public String suffix() { return mode.get(); }

        @Override public void onWorld(World3D w) {
            LivingEntity t = Combat.target();
            if (t == null && aimed.on() && mc.targetedEntity instanceof LivingEntity le) t = le;
            if (t == null || t == mc.player) return;
            Vec3d p = t.getLerpedPos(w.delta);
            float h = t.getHeight(), r = t.getWidth() * 0.85f;
            double time = System.currentTimeMillis() / 1000.0 * speed.get();
            switch (mode.get()) {
                case "Orby" -> {
                    for (int i = 0; i < 3; i++) {
                        for (int k = 0; k < 6; k++) {
                            double a = time * 3 + i * Math.PI * 2 / 3 - k * 0.12;
                            double y = h * (0.5 + 0.4 * Math.sin(time * 2 + i * 2.1 - k * 0.12));
                            float size = 0.22f * (1 - k / 7f);
                            Render3D.orb(w, p.x + Math.cos(a) * r, p.y + y, p.z + Math.sin(a) * r, size,
                                    Colors.theme(i * 6, (int) (230 * (1 - k / 6f))));
                        }
                    }
                }
                case "Duszki" -> {
                    for (int i = 0; i < 3; i++) {
                        double a = time * 2 + i * Math.PI * 2 / 3;
                        double y = h * 0.35 + Math.sin(time * 3 + i) * 0.2;
                        MatrixStack ms = w.billboard(p.x + Math.cos(a) * r * 1.2, p.y + y, p.z + Math.sin(a) * r * 1.2);
                        Render3D.sprite(ms, Effects3D.GHOST, Effects3D.GHOST_PAL, 0.035f, 0.85f);
                    }
                }
                case "Pudełko" -> {
                    Vec3d off = p.subtract(t.getPos());
                    Box b = t.getBoundingBox().offset(off).expand(0.05);
                    int col = Colors.theme(0);
                    if (t.hurtTime > 0) col = Colors.lerp(col, 0xFFFF3040, t.hurtTime / 10f);
                    Render3D.box(w, b, Colors.alpha(col, 45), Colors.alpha(col, 220));
                }
                default -> {
                    double wave = Math.sin(time * 2.2);
                    double y = (wave * 0.5 + 0.5) * h;
                    float dir = Math.cos(time * 2.2) > 0 ? -0.45f : 0.45f;
                    Render3D.ringWall(w, p.x, p.y + y, p.z, r, dir, 64, 0, 1f);
                    Render3D.flatRing(w, p.x, p.y + y, p.z, r - 0.03f, r + 0.03f, 64, 0, 0.9f);
                }
            }
        }
    }

    public static class Fullbright extends Module {
        public Fullbright() { super("Fullbright", "Wszystko jasne – widzisz w ciemności", Category.RENDER); }
        @Override public void onTick() {
            if (mc.player == null) return;
            StatusEffectInstance e = mc.player.getStatusEffect(StatusEffects.NIGHT_VISION);
            if (e == null || (!e.shouldShowIcon() && e.getDuration() < 400)) {
                mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 1200, 0, false, false, false));
            }
        }
        @Override public void onDisable() {
            if (mc.player == null) return;
            StatusEffectInstance e = mc.player.getStatusEffect(StatusEffects.NIGHT_VISION);
            if (e != null && !e.shouldShowIcon()) mc.player.removeStatusEffectInternal(StatusEffects.NIGHT_VISION);
        }
    }

    public static class Crosshair extends Module {
        final Setting.Mode style = add(new Setting.Mode("Styl", "Plus", "Plus", "Kropka", "Plus+Kropka", "Okrąg", "Strzałka"));
        final Setting.Num size = add(new Setting.Num("Rozmiar", 4, 1, 10, 1));
        final Setting.Num gap = add(new Setting.Num("Przerwa", 2, 0, 8, 1));
        final Setting.Num thick = add(new Setting.Num("Grubość", 1, 1, 3, 1));
        final Setting.Bool dynamic = add(new Setting.Bool("Dynamiczny", true));
        final Setting.Bool outline = add(new Setting.Bool("Obrys", true));
        final Setting.Bool cooldown = add(new Setting.Bool("Pasek ataku", true));
        private float spread;
        public Crosshair() { super("Crosshair", "Własny celownik", Category.RENDER); }

        @Override public void onHud(DrawContext c, float d) {
            if (mc.player == null || !mc.options.getPerspective().isFirstPerson()) return;
            int cx = mc.getWindow().getScaledWidth() / 2, cy = mc.getWindow().getScaledHeight() / 2;
            double v = mc.player.getVelocity().horizontalLength();
            spread += ((dynamic.on() ? (float) Math.min(4, v * 12) : 0) - spread) * 0.2f;
            int g = gap.i() + Math.round(spread), s = size.i(), t = thick.i();
            int col = Colors.theme(0);
            int ol = 0xC0000000;
            switch (style.get()) {
                case "Kropka" -> dot(c, cx, cy, t + 1, col, ol);
                case "Okrąg" -> {
                    if (outline.on()) ring(c, cx, cy, s + g + 1, t + 2, ol);
                    ring(c, cx, cy, s + g, t, col);
                }
                case "Strzałka" -> {
                    for (int i = 0; i < s + 2; i++) {
                        c.fill(cx - i, cy + g + i, cx - i + t, cy + g + i + 1, col);
                        c.fill(cx + i, cy + g + i, cx + i + t, cy + g + i + 1, col);
                    }
                }
                default -> {
                    plus(c, cx, cy, s, g, t, col, ol);
                    if (style.is("Plus+Kropka")) dot(c, cx, cy, 1, col, ol);
                }
            }
            if (cooldown.on()) {
                float k = mc.player.getAttackCooldownProgress(0f);
                if (k < 1f) {
                    Render2D.rect(c, cx - 8, cy + 10, 16, 2, 0x90000000);
                    Render2D.rect(c, cx - 8, cy + 10, (int) (16 * k), 2, col);
                }
            }
        }
        private void plus(DrawContext c, int cx, int cy, int s, int g, int t, int col, int ol) {
            int h = t / 2;
            int[][] bars = {{cx - g - s, cy - h, s, t}, {cx + g + 1, cy - h, s, t}, {cx - h, cy - g - s, t, s}, {cx - h, cy + g + 1, t, s}};
            if (outline.on()) for (int[] b : bars) c.fill(b[0] - 1, b[1] - 1, b[0] + b[2] + 1, b[1] + b[3] + 1, ol);
            for (int[] b : bars) c.fill(b[0], b[1], b[0] + b[2], b[1] + b[3], col);
        }
        private void dot(DrawContext c, int cx, int cy, int r, int col, int ol) {
            if (outline.on()) c.fill(cx - r, cy - r, cx + r + 1, cy + r + 1, ol);
            c.fill(cx - r + 1, cy - r + 1, cx + r, cy + r, col);
        }
        private void ring(DrawContext c, int cx, int cy, int r, int t, int col) {
            for (int i = 0; i < 64; i++) {
                double a = Math.PI * 2 * i / 64;
                int x = cx + (int) Math.round(Math.cos(a) * r), y = cy + (int) Math.round(Math.sin(a) * r);
                c.fill(x, y, x + t, y + t, col);
            }
        }
    }

    public static class NoHurtCam extends Module {
        public NoHurtCam() { super("NoHurtCam", "Ekran nie trzęsie się po otrzymaniu obrażeń", Category.RENDER); }
    }

    public static class ViewModel extends Module {
        public final Setting.Num x = add(new Setting.Num("X", 0, -1, 1, 0.05));
        public final Setting.Num y = add(new Setting.Num("Y", 0, -1, 1, 0.05));
        public final Setting.Num z = add(new Setting.Num("Z", 0, -1, 1, 0.05));
        public final Setting.Num scale = add(new Setting.Num("Skala", 1, 0.3, 1.5, 0.05));
        public ViewModel() { super("ViewModel", "Pozycja i wielkość rąk/przedmiotów", Category.RENDER); }
    }

    public static class Trails extends Module {
        final Setting.Num length = add(new Setting.Num("Długość", 30, 5, 80, 1));
        final Setting.Num height = add(new Setting.Num("Wysokość", 0.6, 0.1, 1.8, 0.05));
        private final List<Vec3d> points = new ArrayList<>();
        public Trails() { super("Trails", "Kolorowy ślad za tobą (widać w F5)", Category.RENDER); }
        @Override public void onTick() {
            if (mc.player == null) return;
            Vec3d p = mc.player.getPos();
            if (points.isEmpty() || points.get(points.size() - 1).squaredDistanceTo(p) > 0.0004) points.add(p);
            else if (!points.isEmpty()) points.remove(0);
            while (points.size() > length.i()) points.remove(0);
        }
        @Override public void onDisable() { points.clear(); }
        @Override public void onWorld(World3D w) {
            if (points.size() < 2 || mc.options.getPerspective().isFirstPerson()) return;
            List<Vec3d> pts = new ArrayList<>(points);
            pts.add(mc.player.getLerpedPos(w.delta));
            Matrix4f m = w.at(w.cam.x, w.cam.y, w.cam.z).peek().getPositionMatrix();
            var b = Render3D.quads();
            float hh = height.f();
            for (int i = 0; i < pts.size() - 1; i++) {
                Vec3d a = pts.get(i).subtract(w.cam), c = pts.get(i + 1).subtract(w.cam);
                float k1 = i / (float) pts.size(), k2 = (i + 1) / (float) pts.size();
                int c1 = Colors.theme(i), c2 = Colors.theme(i + 1);
                Render3D.v(b, m, (float) a.x, (float) a.y + 0.05f, (float) a.z, Colors.alpha(c1, (int) (200 * k1)));
                Render3D.v(b, m, (float) c.x, (float) c.y + 0.05f, (float) c.z, Colors.alpha(c2, (int) (200 * k2)));
                Render3D.v(b, m, (float) c.x, (float) c.y + hh, (float) c.z, Colors.alpha(c2, 0));
                Render3D.v(b, m, (float) a.x, (float) a.y + hh, (float) a.z, Colors.alpha(c1, 0));
            }
            Render3D.draw(b);
        }
    }

    public static class JumpCircles extends Module {
        final Setting.Num radius = add(new Setting.Num("Promień", 1.2, 0.4, 3, 0.1));
        final Setting.Bool landing = add(new Setting.Bool("Przy lądowaniu", true));
        private boolean wasOnGround = true;
        public JumpCircles() { super("JumpCircles", "Okręgi pod nogami przy skoku", Category.RENDER); }
        @Override public void onTick() {
            if (mc.player == null) return;
            boolean on = mc.player.isOnGround();
            if (wasOnGround && !on && mc.player.getVelocity().y > 0.1) Effects3D.add(new Effects3D.JumpCircle(mc.player.getPos(), radius.f()));
            if (!wasOnGround && on && landing.on()) Effects3D.add(new Effects3D.JumpCircle(mc.player.getPos(), radius.f() * 0.7f));
            wasOnGround = on;
        }
    }

    public static class ChinaHat extends Module {
        final Setting.Num size = add(new Setting.Num("Rozmiar", 0.65, 0.3, 1.2, 0.05));
        public ChinaHat() { super("ChinaHat", "Kolorowy kapelusz nad głową (F5)", Category.RENDER); }
        @Override public void onWorld(World3D w) {
            if (mc.player == null || mc.options.getPerspective().isFirstPerson()) return;
            Vec3d p = mc.player.getLerpedPos(w.delta);
            double top = p.y + mc.player.getHeight() + (mc.player.isSneaking() ? -0.05 : 0.08);
            Matrix4f m = w.at(p.x, top, p.z).peek().getPositionMatrix();
            var b = Render3D.triangles();
            int seg = 48;
            float r = size.f();
            float rot = (float) Math.toRadians(-mc.player.getYaw(w.delta));
            for (int i = 0; i < seg; i++) {
                double a1 = rot + Math.PI * 2 * i / seg, a2 = rot + Math.PI * 2 * (i + 1) / seg;
                int c1 = Colors.theme(i * 24 / seg, 170), c2 = Colors.theme((i + 1) * 24 / seg, 170);
                Render3D.v(b, m, 0, 0.3f, 0, Colors.alpha(Colors.theme(0), 230));
                Render3D.v(b, m, (float) Math.cos(a1) * r, 0, (float) Math.sin(a1) * r, c1);
                Render3D.v(b, m, (float) Math.cos(a2) * r, 0, (float) Math.sin(a2) * r, c2);
            }
            Render3D.draw(b);
        }
    }

    public static class BlockOverlay extends Module {
        final Setting.Num fill = add(new Setting.Num("Wypełnienie", 40, 0, 150, 5));
        public BlockOverlay() { super("BlockOverlay", "Kolorowa ramka bloku, na który patrzysz", Category.RENDER); }
        @Override public void onWorld(World3D w) {
            if (!(mc.crosshairTarget instanceof BlockHitResult bhr) || bhr.getType() != HitResult.Type.BLOCK) return;
            BlockPos pos = bhr.getBlockPos();
            VoxelShape shape = mc.world.getBlockState(pos).getOutlineShape(mc.world, pos);
            if (shape.isEmpty()) return;
            Box bb = shape.getBoundingBox().offset(pos).expand(0.002);
            int col = Colors.theme(0);
            Render3D.box(w, bb, Colors.alpha(col, fill.i()), Colors.alpha(col, 230));
        }
    }

    public static class Zoom extends Module {
        final Setting.Num fov = add(new Setting.Num("FOV przybliżenia", 30, 30, 70, 1));
        final Setting.Bool smooth = add(new Setting.Bool("Płynna kamera", true));
        private Integer prevFov;
        private boolean prevSmooth;
        public Zoom() { super("Zoom", "Trzymaj C (zmienisz w Sterowaniu) aby przybliżyć", Category.RENDER); }
        @Override public void onTick() {
            boolean held = AuroraClient.ZOOM_KEY.isPressed() && mc.currentScreen == null;
            if (held && prevFov == null) {
                prevFov = mc.options.getFov().getValue();
                prevSmooth = mc.options.smoothCameraEnabled;
                mc.options.getFov().setValue(fov.i());
                if (smooth.on()) mc.options.smoothCameraEnabled = true;
            } else if (!held && prevFov != null) restore();
        }
        @Override public void onDisable() { if (prevFov != null) restore(); }
        private void restore() {
            mc.options.getFov().setValue(prevFov);
            mc.options.smoothCameraEnabled = prevSmooth;
            prevFov = null;
        }
    }

    public static class HitNumbers extends Module {
        final Setting.Bool hearts = add(new Setting.Bool("W sercach", false));
        public HitNumbers() { super("HitNumbers", "Liczby obrażeń nad przeciwnikiem", Category.RENDER); }
        public void spawn(Entity e, float amount) {
            float v = hearts.on() ? amount / 2f : amount;
            String t = String.format(Locale.ROOT, "%.1f", v) + (hearts.on() ? "❤" : "");
            int col = amount >= 6 ? 0xFFFF4A5C : amount >= 3 ? 0xFFFFB13B : Colors.theme(0);
            Effects3D.add(new Effects3D.Number(e.getPos().add(0, e.getHeight() + 0.25, 0), t, col));
        }
    }

    public static class Vignette extends Module {
        final Setting.Num strength = add(new Setting.Num("Siła", 90, 20, 200, 5));
        public Vignette() { super("Vignette", "Kolorowa winieta na brzegach ekranu", Category.RENDER); }
        @Override public void onHud(DrawContext c, float d) {
            int w = mc.getWindow().getScaledWidth(), h = mc.getWindow().getScaledHeight();
            edges(c, w, h, Colors.theme(0), strength.i(), 50);
        }
        static void edges(DrawContext c, int w, int h, int color, int alpha, int size) {
            int on = Colors.alpha(color, alpha), off = Colors.alpha(color, 0);
            c.fillGradient(0, 0, w, size, on, off);
            c.fillGradient(0, h - size, w, h, off, on);
            Render2D.gradientH(c, 0, 0, size, h, on, off);
            Render2D.gradientH(c, w - size, 0, size, h, off, on);
        }
    }

    public static class LowHpWarning extends Module {
        final Setting.Num hp = add(new Setting.Num("Próg HP", 6, 1, 14, 1));
        final Setting.Bool text = add(new Setting.Bool("Napis", true));
        public LowHpWarning() { super("LowHPWarning", "Czerwone ostrzeżenie przy małym HP", Category.RENDER); }
        @Override public void onHud(DrawContext c, float d) {
            if (mc.player == null || mc.player.isDead() || mc.player.getHealth() > hp.get()) return;
            int w = mc.getWindow().getScaledWidth(), h = mc.getWindow().getScaledHeight();
            float pulse = (float) (Math.sin(System.currentTimeMillis() / 180.0) * 0.5 + 0.5);
            Vignette.edges(c, w, h, 0xFFFF1E3C, (int) (80 + 100 * pulse), 70);
            if (text.on()) {
                String t = "MAŁO HP!";
                Render2D.text(c, t, w / 2 - Render2D.width(t) / 2, h / 2 + 20, Colors.alpha(0xFFFF4A5C, (int) (150 + 105 * pulse)));
            }
        }
    }

    public static class SlowSwing extends Module {
        public final Setting.Num slow = add(new Setting.Num("Spowolnienie", 1.8, 1.0, 4.0, 0.1));
        public SlowSwing() { super("SlowSwing", "Wolniejsza, płynna animacja machania ręką", Category.RENDER); }
    }

    public static class Hitboxes extends Module {
        public Hitboxes() { super("Hitboxes", "Pokazuje hitboxy (jak F3+B)", Category.RENDER); }
        @Override public void onEnable() { mc.getEntityRenderDispatcher().setRenderHitboxes(true); }
        @Override public void onDisable() { mc.getEntityRenderDispatcher().setRenderHitboxes(false); }
    }

    public static class MenuBackground extends Module {
        public final Setting.Mode style = add(new Setting.Mode("Tło", "Zorza", "Zorza", "Galaktyka", "Zachód", "Ocean", "Neon"));
        public final Setting.Bool noBlur = add(new Setting.Bool("Bez rozmycia", true));
        public MenuBackground() { super("MenuBackground", "Animowane tło menu głównego i GUI", Category.RENDER); this.listed = false; }
        @Override public String suffix() { return style.get(); }
    }
}
