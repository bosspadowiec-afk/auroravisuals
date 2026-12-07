package pl.aurora.client.module;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import pl.aurora.client.AuroraClient;
import pl.aurora.client.gui.ClickGuiScreen;
import pl.aurora.client.modules.ClientModules;
import pl.aurora.client.modules.EffectModules;
import pl.aurora.client.modules.HudModules;
import pl.aurora.client.modules.OptimizationModules;
import pl.aurora.client.modules.RenderModules;
import pl.aurora.client.modules.WorldModules;
import pl.aurora.client.util.Combat;
import pl.aurora.client.util.Effects3D;
import pl.aurora.client.util.Notifications;
import pl.aurora.client.util.Render3D;
import pl.aurora.client.util.World3D;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ModuleManager {
    private ModuleManager() {}

    public static final List<Module> MODULES = new ArrayList<>();
    private static final Map<Class<?>, Module> BY_CLASS = new HashMap<>();
    private static final Set<Integer> DOWN_KEYS = new HashSet<>();
    private static final Set<Module> REPORTED = new HashSet<>();

    public static void init() {
        HudModules.register();
        RenderModules.register();
        WorldModules.register();
        EffectModules.register();
        OptimizationModules.register();
        ClientModules.register();
        System.out.println("[Aurora] Załadowano modułów: " + MODULES.size());
    }

    public static void add(Module m) {
        MODULES.add(m);
        BY_CLASS.put(m.getClass(), m);
    }

    @SuppressWarnings("unchecked")
    public static <T extends Module> T get(Class<T> c) { return (T) BY_CLASS.get(c); }

    public static boolean on(Class<? extends Module> c) {
        Module m = BY_CLASS.get(c);
        return m != null && m.isEnabled();
    }

    public static List<Module> byCategory(Category c) {
        List<Module> out = new ArrayList<>();
        for (Module m : MODULES) if (m.category == c) out.add(m);
        return out;
    }

    /** domyślnie włączone moduły przy pierwszym uruchomieniu */
    public static void enableDefaults() {
        Class<?>[] defs = {
                HudModules.Watermark.class, HudModules.ModuleList.class, HudModules.Coords.class, HudModules.TargetHud.class,
                HudModules.Spotify.class, HudModules.Armor.class, HudModules.Potions.class, HudModules.Keystrokes.class,
                RenderModules.TargetEsp.class, RenderModules.Crosshair.class, RenderModules.HitNumbers.class,
                RenderModules.MenuBackground.class, RenderModules.JumpCircles.class,
                WorldModules.Aurora.class, EffectModules.HitEffects.class, EffectModules.KillEffects.class,
                EffectModules.KillSound.class, ClientModules.Theme.class, ClientModules.NotificationsModule.class,
                ClientModules.ClickGui.class};
        for (Class<?> c : defs) {
            Module m = BY_CLASS.get(c);
            if (m != null) m.setEnabled(true);
        }
    }

    public static void report(Module m, Throwable t) {
        if (REPORTED.add(m)) {
            System.err.println("[Aurora] Błąd w module " + m.name + " (kolejne błędy tego modułu są ukrywane):");
            t.printStackTrace();
        }
    }

    // ------------------------------------------------------------------ eventy

    public static void tick(MinecraftClient mc) {
        while (AuroraClient.GUI_KEY.wasPressed()) {
            if (mc.currentScreen == null) mc.setScreen(new ClickGuiScreen());
        }

        if (mc.currentScreen == null && mc.getWindow() != null) {
            long handle = mc.getWindow().getHandle();
            for (Module m : MODULES) {
                if (m.key <= 0) continue;
                boolean down = InputUtil.isKeyPressed(handle, m.key);
                if (down && DOWN_KEYS.add(m.key)) m.toggle();
                else if (!down) DOWN_KEYS.remove(m.key);
            }
        }

        Combat.tick();
        Effects3D.tick();
        for (Module m : MODULES) {
            if (!m.isEnabled()) continue;
            try { m.onTick(); } catch (Throwable t) { report(m, t); }
        }
    }

    public static void hud(DrawContext ctx, RenderTickCounter counter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden) return;
        float delta = counter.getTickDelta(false);
        for (Module m : MODULES) {
            if (!m.isEnabled()) continue;
            try { m.onHud(ctx, delta); } catch (Throwable t) { report(m, t); }
        }
        Notifications.render(ctx);
    }

    public static void world(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        World3D w = new World3D(ctx);
        for (Module m : MODULES) {
            if (!m.isEnabled()) continue;
            try {
                Render3D.begin();
                m.onWorld(w);
            } catch (Throwable t) {
                report(m, t);
            } finally {
                Render3D.end();
            }
        }
        try { Effects3D.render(w); } catch (Throwable t) { t.printStackTrace(); Effects3D.clear(); } finally { Render3D.end(); }
    }
}
