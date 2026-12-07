package pl.aurora.client.util;

import pl.aurora.client.module.ModuleManager;
import pl.aurora.client.modules.ClientModules;

public final class Colors {
    private Colors() {}

    public static int argb(int a, int r, int g, int b) {
        return (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }

    public static int a(int c) { return (c >>> 24) & 255; }
    public static int r(int c) { return (c >> 16) & 255; }
    public static int g(int c) { return (c >> 8) & 255; }
    public static int b(int c) { return c & 255; }

    public static int alpha(int c, int a) { return (clamp(a) << 24) | (c & 0xFFFFFF); }
    public static int alpha(int c, float mul) { return alpha(c, (int) (a(c) * Math.max(0, Math.min(1, mul)))); }

    public static int lerp(int c1, int c2, float t) {
        t = Math.max(0, Math.min(1, t));
        return argb((int) (a(c1) + (a(c2) - a(c1)) * t), (int) (r(c1) + (r(c2) - r(c1)) * t),
                (int) (g(c1) + (g(c2) - g(c1)) * t), (int) (b(c1) + (b(c2) - b(c1)) * t));
    }

    public static int brighter(int c, float f) {
        return argb(a(c), (int) (r(c) + (255 - r(c)) * f), (int) (g(c) + (255 - g(c)) * f), (int) (b(c) + (255 - b(c)) * f));
    }

    /** h 0-1, s 0-1, v 0-1 */
    public static int hsv(float h, float s, float v, int alpha) {
        h = (h % 1f + 1f) % 1f;
        int i = (int) (h * 6);
        float f = h * 6 - i, p = v * (1 - s), q = v * (1 - f * s), t = v * (1 - (1 - f) * s);
        float r, g, b;
        switch (i % 6) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return argb(alpha, (int) (r * 255), (int) (g * 255), (int) (b * 255));
    }

    public static int rainbow(int index, float speed) {
        float t = (System.currentTimeMillis() % 100000L) / 1000f * speed * 0.2f;
        return hsv(t + index * 0.035f, 0.65f, 1f, 255);
    }

    // --- motyw ------------------------------------------------------------

    /** kolor motywu z animowanym gradientem; index przesuwa fazę (np. numer linijki) */
    public static int theme(int index) {
        ClientModules.Theme t = ModuleManager.get(ClientModules.Theme.class);
        if (t == null) return 0xFF7CFFCB;
        float speed = t.speed.f();
        if (t.mode.is("Tęcza")) return rainbow(index, speed);
        int[] p = t.pair();
        double phase = System.currentTimeMillis() / 1000.0 * speed + index * 0.35;
        float k = (float) (Math.sin(phase) * 0.5 + 0.5);
        return lerp(p[0], p[1], k);
    }

    public static int theme(int index, int alpha) { return alpha(theme(index), alpha); }

    public static int primary() { ClientModules.Theme t = ModuleManager.get(ClientModules.Theme.class); return t == null ? 0xFF7CFFCB : t.pair()[0]; }
    public static int secondary() { ClientModules.Theme t = ModuleManager.get(ClientModules.Theme.class); return t == null ? 0xFFA06BFF : t.pair()[1]; }
}
