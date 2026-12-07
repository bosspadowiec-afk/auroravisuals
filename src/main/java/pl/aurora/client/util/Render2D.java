package pl.aurora.client.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Pomocnicze rysowanie 2D (HUD i GUI). */
public final class Render2D {
    private Render2D() {}

    private static TextRenderer font() { return MinecraftClient.getInstance().textRenderer; }

    public static void rect(DrawContext c, int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) return;
        c.fill(x, y, x + w, y + h, color);
    }

    /** prostokąt z zaokrąglonymi (ściętymi) rogami, r = 1..3 */
    public static void round(DrawContext c, int x, int y, int w, int h, int color, int r) {
        if (w <= 0 || h <= 0) return;
        r = Math.min(r, Math.min(w, h) / 2);
        c.fill(x + r, y, x + w - r, y + h, color);
        for (int i = 0; i < r; i++) {
            int inset = r - (int) Math.round(Math.sqrt(r * r - (r - i - 0.5) * (r - i - 0.5)));
            c.fill(x + i, y + inset, x + i + 1, y + h - inset, color);
            c.fill(x + w - i - 1, y + inset, x + w - i, y + h - inset, color);
        }
    }

    /** gradient poziomy (z lewej do prawej) */
    public static void gradientH(DrawContext c, int x, int y, int w, int h, int left, int right) {
        if (w <= 0 || h <= 0) return;
        int step = w > 300 ? 3 : 1;
        for (int i = 0; i < w; i += step) {
            c.fill(x + i, y, x + Math.min(w, i + step), y + h, Colors.lerp(left, right, i / (float) w));
        }
    }

    public static void gradientV(DrawContext c, int x, int y, int w, int h, int top, int bottom) {
        if (w <= 0 || h <= 0) return;
        c.fillGradient(x, y, x + w, y + h, top, bottom);
    }

    /** cień + tło panelu w stylu klienta */
    public static void panel(DrawContext c, int x, int y, int w, int h, int alpha) {
        for (int i = 3; i >= 1; i--) round(c, x - i, y - i, w + i * 2, h + i * 2, Colors.alpha(0x000000, (int) (alpha * 0.12f)), 3);
        round(c, x, y, w, h, Colors.alpha(0x0E0E16, alpha), 3);
    }

    /** panel z kolorowym paskiem u góry */
    public static void panelAccent(DrawContext c, int x, int y, int w, int h, int alpha) {
        panel(c, x, y, w, h, alpha);
        gradientH(c, x + 2, y, w - 4, 1, Colors.theme(0), Colors.theme(6));
    }

    public static void outline(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x, y, x + w, y + 1, color);
        c.fill(x, y + h - 1, x + w, y + h, color);
        c.fill(x, y, x + 1, y + h, color);
        c.fill(x + w - 1, y, x + w, y + h, color);
    }

    public static void circle(DrawContext c, float cx, float cy, float r, int color) {
        for (int dy = (int) -r; dy <= r; dy++) {
            int half = (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
            c.fill((int) cx - half, (int) cy + dy, (int) cx + half, (int) cy + dy + 1, color);
        }
    }

    public static int text(DrawContext c, String s, int x, int y, int color) {
        return c.drawText(font(), s, x, y, color, true);
    }

    public static int textNoShadow(DrawContext c, String s, int x, int y, int color) {
        return c.drawText(font(), s, x, y, color, false);
    }

    /** tekst w kolorach motywu (każda litera trochę inna) */
    public static int gradientText(DrawContext c, String s, int x, int y, int offset) {
        int cx = x;
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            c.drawText(font(), ch, cx, y, Colors.theme(offset + i), true);
            cx += width(ch);
        }
        return cx;
    }

    public static int width(String s) { return font().getWidth(s); }

    public static int fontHeight() { return font().fontHeight; }

    // ========================================================================
    //  TŁA (menu główne / GUI): Zorza, Galaktyka, Zachód, Ocean, Neon
    // ========================================================================

    private static float hash(int i) {
        int x = i * 374761393 + 668265263;
        x = (x ^ (x >>> 13)) * 1274126177;
        return ((x ^ (x >>> 16)) & 0xFFFF) / 65535f;
    }

    public static void stars(DrawContext c, int w, int h, int count, float time, float maxY) {
        for (int i = 0; i < count; i++) {
            int sx = (int) (hash(i * 3) * w);
            int sy = (int) (hash(i * 3 + 1) * h * maxY);
            float tw = (float) (Math.sin(time * (1 + hash(i * 3 + 2) * 3) + i) * 0.5 + 0.5);
            int a = (int) (60 + 195 * tw);
            int size = hash(i * 7) > 0.92f ? 2 : 1;
            c.fill(sx, sy, sx + size, sy + size, Colors.alpha(0xFFFFFF, a));
        }
    }

    public static void background(DrawContext c, int w, int h, String style) {
        float t = (System.currentTimeMillis() % 1_000_000L) / 1000f;
        switch (style) {
            case "Galaktyka" -> {
                gradientV(c, 0, 0, w, h, 0xFF05020F, 0xFF1A0B2E);
                stars(c, w, h, 260, t, 1f);
                auroraBands(c, w, h, t * 0.6f, 0.45f, 0xFFB44CFF, 0xFFFF5FA2, 0.18f);
            }
            case "Zachód" -> {
                gradientV(c, 0, 0, w, h / 2, 0xFF2B1055, 0xFFD53369);
                gradientV(c, 0, h / 2, w, h - h / 2, 0xFFD53369, 0xFFFFB25B);
                float sunR = h * 0.18f;
                for (int dy = (int) -sunR; dy <= 0; dy++) {
                    if (dy < -sunR * 0.4f || ((int) (dy + t * 6) & 4) != 0) {
                        int half = (int) Math.sqrt(sunR * sunR - dy * dy);
                        c.fill(w / 2 - half, (int) (h * 0.62f) + dy, w / 2 + half, (int) (h * 0.62f) + dy + 1,
                                Colors.lerp(0xFFFFE29F, 0xFFFF7A59, -dy / sunR < 0.5f ? 1 - (-dy / sunR) : 0.2f));
                    }
                }
                gradientV(c, 0, (int) (h * 0.62f), w, h - (int) (h * 0.62f), 0xFF3A0F44, 0xFF120318);
            }
            case "Ocean" -> {
                gradientV(c, 0, 0, w, h, 0xFF020B1F, 0xFF04476B);
                stars(c, w, h, 120, t, 0.5f);
                for (int layer = 0; layer < 5; layer++) {
                    int col = Colors.lerp(0xFF0A6E9E, 0xFF35E0FF, layer / 5f);
                    for (int x = 0; x < w; x += 2) {
                        double wy = h * (0.55 + layer * 0.09) + Math.sin(x * 0.015 + t * (0.8 + layer * 0.3) + layer) * 8;
                        c.fill(x, (int) wy, x + 2, h, Colors.alpha(col, 40));
                    }
                }
            }
            case "Neon" -> {
                gradientV(c, 0, 0, w, h / 2, 0xFF0B0022, 0xFF3B0A57);
                gradientV(c, 0, h / 2, w, h - h / 2, 0xFF12002A, 0xFF05000D);
                stars(c, w, h, 120, t, 0.45f);
                int hz = h / 2;
                for (int i = 0; i < 14; i++) {
                    float p = ((i + (t * 0.8f) % 1f) / 14f);
                    int y = hz + (int) (p * p * (h - hz));
                    c.fill(0, y, w, y + 1, Colors.alpha(0xFF2BD9, (int) (60 + 150 * p)));
                }
                for (int i = -16; i <= 16; i++) {
                    int xb = w / 2 + i * w / 10;
                    for (int y = hz; y < h; y += 2) {
                        float k = (y - hz) / (float) (h - hz);
                        int x = (int) (w / 2f + (xb - w / 2f) * k);
                        c.fill(x, y, x + 1, y + 2, Colors.alpha(0x2BF0FF, (int) (40 + 120 * k)));
                    }
                }
                c.fill(0, hz, w, hz + 1, 0xFFFF6BF3);
            }
            default -> { // Zorza
                gradientV(c, 0, 0, w, h, 0xFF020611, 0xFF0B1F2E);
                stars(c, w, h, 200, t, 0.9f);
                auroraBands(c, w, h, t, 0.32f, 0xFF35FFB0, 0xFF9B5CFF, 0.22f);
                auroraBands(c, w, h, t * 0.7f + 40, 0.45f, 0xFF4CC9FF, 0xFF4CFF8F, 0.14f);
                gradientV(c, 0, (int) (h * 0.8f), w, h - (int) (h * 0.8f), 0x00000000, 0xFF02040A);
            }
        }
    }

    /** pasy zorzy polarnej rysowane pionowymi paskami */
    public static void auroraBands(DrawContext c, int w, int h, float t, float centerY, int c1, int c2, float strength) {
        int step = 3;
        for (int x = 0; x < w; x += step) {
            double yc = h * centerY + Math.sin(x * 0.006 + t * 0.5) * h * 0.08 + Math.sin(x * 0.019 - t * 0.8) * h * 0.035;
            double bh = h * 0.22 * (0.55 + 0.45 * Math.sin(x * 0.011 + t * 0.9));
            float k = (float) (Math.sin(x * 0.004 + t * 0.3) * 0.5 + 0.5);
            int col = Colors.lerp(c1, c2, k);
            int a = (int) (255 * strength * (0.6 + 0.4 * Math.sin(x * 0.03 + t * 1.7)));
            c.fillGradient(x, (int) (yc - bh), x + step, (int) yc, Colors.alpha(col, 0), Colors.alpha(col, a));
            c.fillGradient(x, (int) yc, x + step, (int) (yc + bh * 0.25), Colors.alpha(col, a), Colors.alpha(col, 0));
        }
    }
}
