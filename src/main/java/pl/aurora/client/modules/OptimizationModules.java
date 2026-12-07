package pl.aurora.client.modules;

import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.client.option.SimpleOption;
import pl.aurora.client.module.Category;
import pl.aurora.client.module.Module;
import pl.aurora.client.module.ModuleManager;
import pl.aurora.client.module.OptionModule;
import pl.aurora.client.setting.Setting;
import pl.aurora.client.util.Notifications;

import java.util.ArrayList;
import java.util.List;

/** 13 modułów optymalizacji + wielki przycisk FPS BOOST. Działa razem z Sodium. */
public final class OptimizationModules {
    private OptimizationModules() {}

    public static void register() {
        ModuleManager.add(new FpsBoost());
        ModuleManager.add(new OptionModule<>("NoParticles", "Minimalne cząsteczki", Category.OPTIMIZATION, o -> o.getParticles(), () -> ParticlesMode.MINIMAL, false));
        ModuleManager.add(new OptionModule<>("NoClouds", "Wyłącza chmury", Category.OPTIMIZATION, o -> o.getCloudRenderMode(), () -> CloudRenderMode.OFF, false));
        ModuleManager.add(new OptionModule<>("FastGraphics", "Szybka grafika", Category.OPTIMIZATION, o -> o.getGraphicsMode(), () -> GraphicsMode.FAST, true));
        ModuleManager.add(new OptionModule<>("NoShadows", "Brak cieni pod mobami", Category.OPTIMIZATION, o -> o.getEntityShadows(), () -> false, false));
        ModuleManager.add(new OptionModule<>("NoBiomeBlend", "Brak mieszania kolorów biomów", Category.OPTIMIZATION, o -> o.getBiomeBlendRadius(), () -> 0, true));
        ModuleManager.add(new OptionModule<>("LowEntityDistance", "Moby renderowane bliżej", Category.OPTIMIZATION, o -> o.getEntityDistanceScaling(), () -> 0.5, false));
        ModuleManager.add(new OptionModule<>("UnlimitedFPS", "Bez limitu klatek", Category.OPTIMIZATION, o -> o.getMaxFps(), () -> 260, false));
        ModuleManager.add(new OptionModule<>("NoVsync", "Wyłącza VSync", Category.OPTIMIZATION, o -> o.getEnableVsync(), () -> false, false));
        ModuleManager.add(new OptionModule<>("NoSmoothLighting", "Wyłącza gładkie oświetlenie", Category.OPTIMIZATION, o -> o.getAo(), () -> false, true));
        ModuleManager.add(new DynamicFps());
        ModuleManager.add(new RamCleaner());
        ModuleManager.add(new LowRenderDistance());
    }

    /** zapamiętana zmiana opcji (do przywrócenia) */
    private record Change<T>(SimpleOption<T> option, T previous) {
        void restore() { option.setValue(previous); }
        static <T> Change<T> apply(SimpleOption<T> o, T value) {
            Change<T> c = new Change<>(o, o.getValue());
            o.setValue(value);
            return c;
        }
    }

    // =====================================================================

    public static class FpsBoost extends Module {
        final Setting.Num distance = add(new Setting.Num("Zasięg renderowania", 6, 2, 16, 1));
        final Setting.Bool particles = add(new Setting.Bool("Mniej cząsteczek", true));
        final Setting.Bool clouds = add(new Setting.Bool("Bez chmur", true));
        final Setting.Bool fast = add(new Setting.Bool("Szybka grafika", true));
        final Setting.Bool shadows = add(new Setting.Bool("Bez cieni", true));
        final Setting.Bool smooth = add(new Setting.Bool("Bez gładkiego światła", true));
        final Setting.Bool entities = add(new Setting.Bool("Moby bliżej", true));
        final Setting.Bool unlimited = add(new Setting.Bool("Bez limitu FPS", true));
        final Setting.Bool ram = add(new Setting.Bool("Wyczyść RAM", true));
        private final List<Change<?>> changes = new ArrayList<>();

        public FpsBoost() { super("FPSBoost", "Jedno kliknięcie = więcej FPS (przycisk w GUI)", Category.OPTIMIZATION); }

        @Override public void onEnable() {
            if (mc.options == null) return;
            var o = mc.options;
            changes.clear();
            int curDist = o.getViewDistance().getValue();
            if (curDist > distance.i()) changes.add(Change.apply(o.getViewDistance(), distance.i()));
            if (particles.on()) changes.add(Change.apply(o.getParticles(), ParticlesMode.MINIMAL));
            if (clouds.on()) changes.add(Change.apply(o.getCloudRenderMode(), CloudRenderMode.OFF));
            if (fast.on()) changes.add(Change.apply(o.getGraphicsMode(), GraphicsMode.FAST));
            if (shadows.on()) changes.add(Change.apply(o.getEntityShadows(), false));
            if (smooth.on()) changes.add(Change.apply(o.getAo(), false));
            if (entities.on()) changes.add(Change.apply(o.getEntityDistanceScaling(), 0.5));
            if (unlimited.on()) {
                changes.add(Change.apply(o.getMaxFps(), 260));
                changes.add(Change.apply(o.getEnableVsync(), false));
            }
            changes.add(Change.apply(o.getBiomeBlendRadius(), 0));
            if (ram.on()) System.gc();
            reload();
            Notifications.push("FPS Boost", "Włączony – więcej klatek!", true);
        }

        @Override public void onDisable() {
            for (int i = changes.size() - 1; i >= 0; i--) {
                try { changes.get(i).restore(); } catch (Exception ignored) {}
            }
            changes.clear();
            reload();
        }

        private void reload() {
            if (mc.worldRenderer != null && mc.world != null) mc.worldRenderer.reload();
        }
    }

    public static class DynamicFps extends Module {
        final Setting.Num fps = add(new Setting.Num("FPS w tle", 15, 5, 60, 1));
        private Integer saved;
        public DynamicFps() { super("DynamicFPS", "Mniej FPS gdy gra jest w tle (chłodniejszy PC)", Category.OPTIMIZATION); }
        @Override public void onTick() {
            boolean focused = mc.isWindowFocused();
            if (!focused && saved == null) {
                saved = mc.options.getMaxFps().getValue();
                mc.options.getMaxFps().setValue(fps.i());
            } else if (focused && saved != null) {
                mc.options.getMaxFps().setValue(saved);
                saved = null;
            }
        }
        @Override public void onDisable() { if (saved != null) { mc.options.getMaxFps().setValue(saved); saved = null; } }
    }

    public static class RamCleaner extends Module {
        public RamCleaner() { super("RamCleaner", "Kliknij aby zwolnić pamięć RAM", Category.OPTIMIZATION); this.listed = false; }
        @Override public void onEnable() {
            Runtime r = Runtime.getRuntime();
            long before = r.totalMemory() - r.freeMemory();
            System.gc();
            long after = r.totalMemory() - r.freeMemory();
            Notifications.push("RAM", "Zwolniono " + Math.max(0, (before - after) / 1048576) + " MB", true);
            setEnabled(false);
        }
    }

    public static class LowRenderDistance extends Module {
        final Setting.Num distance = add(new Setting.Num("Zasięg", 8, 2, 16, 1));
        private Integer prev;
        public LowRenderDistance() { super("LowRenderDistance", "Ustawia mniejszy zasięg renderowania", Category.OPTIMIZATION); }
        @Override public String suffix() { return String.valueOf(distance.i()); }
        @Override public void onEnable() { if (mc.options != null) { prev = mc.options.getViewDistance().getValue(); mc.options.getViewDistance().setValue(distance.i()); } }
        @Override public void onTick() { if (mc.options.getViewDistance().getValue() != distance.i() && prev != null) mc.options.getViewDistance().setValue(distance.i()); }
        @Override public void onDisable() { if (prev != null) { mc.options.getViewDistance().setValue(prev); prev = null; } }
    }
}
