package pl.aurora.client.util;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import org.joml.Matrix4f;

import java.util.Map;

/** Rysowanie 3D w świecie (kształty z kolorem, bez tekstur). Nie przenika przez ściany. */
public final class Render3D {
    private Render3D() {}

    public static void begin() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
    }

    public static void end() {
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    public static BufferBuilder quads() {
        return Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
    }

    public static BufferBuilder triangles() {
        return Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
    }

    public static BufferBuilder lines() {
        return Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
    }

    public static void draw(BufferBuilder b) {
        BuiltBuffer built = b.endNullable();
        if (built != null) BufferRenderer.drawWithGlobalProgram(built);
    }

    public static void v(BufferBuilder b, Matrix4f m, float x, float y, float z, int argb) {
        b.vertex(m, x, y, z).color(Colors.r(argb) / 255f, Colors.g(argb) / 255f, Colors.b(argb) / 255f, Colors.a(argb) / 255f);
    }

    // ---------------------------------------------------------------------

    /** pudełko: wypełnienie + krawędzie */
    public static void box(World3D w, Box bb, int fill, int line) {
        MatrixStack ms = w.at(bb.minX, bb.minY, bb.minZ);
        Matrix4f m = ms.peek().getPositionMatrix();
        float x2 = (float) (bb.maxX - bb.minX), y2 = (float) (bb.maxY - bb.minY), z2 = (float) (bb.maxZ - bb.minZ);
        if (Colors.a(fill) > 0) {
            BufferBuilder b = quads();
            // dół, góra
            v(b, m, 0, 0, 0, fill); v(b, m, x2, 0, 0, fill); v(b, m, x2, 0, z2, fill); v(b, m, 0, 0, z2, fill);
            v(b, m, 0, y2, 0, fill); v(b, m, 0, y2, z2, fill); v(b, m, x2, y2, z2, fill); v(b, m, x2, y2, 0, fill);
            // boki
            v(b, m, 0, 0, 0, fill); v(b, m, 0, y2, 0, fill); v(b, m, x2, y2, 0, fill); v(b, m, x2, 0, 0, fill);
            v(b, m, 0, 0, z2, fill); v(b, m, x2, 0, z2, fill); v(b, m, x2, y2, z2, fill); v(b, m, 0, y2, z2, fill);
            v(b, m, 0, 0, 0, fill); v(b, m, 0, 0, z2, fill); v(b, m, 0, y2, z2, fill); v(b, m, 0, y2, 0, fill);
            v(b, m, x2, 0, 0, fill); v(b, m, x2, y2, 0, fill); v(b, m, x2, y2, z2, fill); v(b, m, x2, 0, z2, fill);
            draw(b);
        }
        if (Colors.a(line) > 0) {
            BufferBuilder b = lines();
            float[][] e = {
                    {0, 0, 0, x2, 0, 0}, {x2, 0, 0, x2, 0, z2}, {x2, 0, z2, 0, 0, z2}, {0, 0, z2, 0, 0, 0},
                    {0, y2, 0, x2, y2, 0}, {x2, y2, 0, x2, y2, z2}, {x2, y2, z2, 0, y2, z2}, {0, y2, z2, 0, y2, 0},
                    {0, 0, 0, 0, y2, 0}, {x2, 0, 0, x2, y2, 0}, {x2, 0, z2, x2, y2, z2}, {0, 0, z2, 0, y2, z2}};
            for (float[] l : e) {
                v(b, m, l[0], l[1], l[2], line);
                v(b, m, l[3], l[4], l[5], line);
            }
            draw(b);
        }
    }

    /** świecąca kula (dysk z gradientem) zwrócona do kamery */
    public static void orb(World3D w, double x, double y, double z, float r, int color) {
        Matrix4f m = w.billboard(x, y, z).peek().getPositionMatrix();
        BufferBuilder b = triangles();
        int seg = 20;
        int edge = Colors.alpha(color, 0);
        for (int i = 0; i < seg; i++) {
            double a1 = Math.PI * 2 * i / seg, a2 = Math.PI * 2 * (i + 1) / seg;
            v(b, m, 0, 0, 0, color);
            v(b, m, (float) Math.cos(a1) * r, (float) Math.sin(a1) * r, 0, edge);
            v(b, m, (float) Math.cos(a2) * r, (float) Math.sin(a2) * r, 0, edge);
        }
        draw(b);
    }

    /** pierścień-ściana wokół punktu: dół pełny kolor, góra przezroczysta (dirUp = w którą stronę zanika) */
    public static void ringWall(World3D w, double x, double y, double z, float radius, float height, int seg, int colorOffset, float alpha) {
        Matrix4f m = w.at(x, y, z).peek().getPositionMatrix();
        BufferBuilder b = quads();
        for (int i = 0; i < seg; i++) {
            double a1 = Math.PI * 2 * i / seg, a2 = Math.PI * 2 * (i + 1) / seg;
            int c1 = Colors.theme(colorOffset + i * 24 / seg), c2 = Colors.theme(colorOffset + (i + 1) * 24 / seg);
            float x1 = (float) Math.cos(a1) * radius, z1 = (float) Math.sin(a1) * radius;
            float x2 = (float) Math.cos(a2) * radius, z2 = (float) Math.sin(a2) * radius;
            v(b, m, x1, 0, z1, Colors.alpha(c1, (int) (220 * alpha)));
            v(b, m, x2, 0, z2, Colors.alpha(c2, (int) (220 * alpha)));
            v(b, m, x2, height, z2, Colors.alpha(c2, 0));
            v(b, m, x1, height, z1, Colors.alpha(c1, 0));
        }
        draw(b);
    }

    /** płaski pierścień (np. jump circle / fala uderzeniowa) */
    public static void flatRing(World3D w, double x, double y, double z, float inner, float outer, int seg, int colorOffset, float alpha) {
        Matrix4f m = w.at(x, y, z).peek().getPositionMatrix();
        BufferBuilder b = quads();
        for (int i = 0; i < seg; i++) {
            double a1 = Math.PI * 2 * i / seg, a2 = Math.PI * 2 * (i + 1) / seg;
            int c1 = Colors.theme(colorOffset + i * 24 / seg), c2 = Colors.theme(colorOffset + (i + 1) * 24 / seg);
            int o1 = Colors.alpha(c1, (int) (230 * alpha)), o2 = Colors.alpha(c2, (int) (230 * alpha));
            float cos1 = (float) Math.cos(a1), sin1 = (float) Math.sin(a1), cos2 = (float) Math.cos(a2), sin2 = (float) Math.sin(a2);
            v(b, m, cos1 * inner, 0, sin1 * inner, Colors.alpha(c1, 0));
            v(b, m, cos2 * inner, 0, sin2 * inner, Colors.alpha(c2, 0));
            v(b, m, cos2 * outer, 0, sin2 * outer, o2);
            v(b, m, cos1 * outer, 0, sin1 * outer, o1);
        }
        draw(b);
    }

    /** obrazek pikselowy zwrócony do kamery; środek dołu w (0,0) macierzy */
    public static void sprite(MatrixStack ms, String[] rows, Map<Character, Integer> palette, float pixel, float alpha) {
        Matrix4f m = ms.peek().getPositionMatrix();
        BufferBuilder b = quads();
        int hgt = rows.length, wid = 0;
        for (String r : rows) wid = Math.max(wid, r.length());
        float ox = -wid * pixel / 2f;
        for (int row = 0; row < hgt; row++) {
            String line = rows[row];
            for (int col = 0; col < line.length(); col++) {
                Integer c = palette.get(line.charAt(col));
                if (c == null) continue;
                int color = Colors.alpha(c, alpha * (Colors.a(c) / 255f));
                float x = ox + col * pixel, y = (hgt - 1 - row) * pixel;
                v(b, m, x, y, 0, color);
                v(b, m, x + pixel, y, 0, color);
                v(b, m, x + pixel, y + pixel, 0, color);
                v(b, m, x, y + pixel, 0, color);
            }
        }
        draw(b);
    }

    /** łuk (np. cięcie kosy) w płaszczyźnie ekranu */
    public static void arc(MatrixStack ms, float radius, float thick, float fromDeg, float toDeg, int color, float alpha) {
        Matrix4f m = ms.peek().getPositionMatrix();
        BufferBuilder b = quads();
        int seg = 24;
        for (int i = 0; i < seg; i++) {
            float t1 = i / (float) seg, t2 = (i + 1) / (float) seg;
            double a1 = Math.toRadians(fromDeg + (toDeg - fromDeg) * t1), a2 = Math.toRadians(fromDeg + (toDeg - fromDeg) * t2);
            float w1 = thick * (float) Math.sin(Math.PI * t1), w2 = thick * (float) Math.sin(Math.PI * t2);
            int c1 = Colors.alpha(color, alpha * (float) Math.sin(Math.PI * t1)), c2 = Colors.alpha(color, alpha * (float) Math.sin(Math.PI * t2));
            v(b, m, (float) Math.cos(a1) * radius, (float) Math.sin(a1) * radius, 0, c1);
            v(b, m, (float) Math.cos(a2) * radius, (float) Math.sin(a2) * radius, 0, c2);
            v(b, m, (float) Math.cos(a2) * (radius - w2), (float) Math.sin(a2) * (radius - w2), 0, Colors.alpha(c2, 0));
            v(b, m, (float) Math.cos(a1) * (radius - w1), (float) Math.sin(a1) * (radius - w1), 0, Colors.alpha(c1, 0));
        }
        draw(b);
    }

    /** tekst w świecie zwrócony do kamery */
    public static void text(World3D w, String s, double x, double y, double z, float scale, int color) {
        MinecraftClient mc = MinecraftClient.getInstance();
        MatrixStack ms = w.billboard(x, y, z);
        ms.scale(scale, -scale, scale);
        VertexConsumerProvider.Immediate imm = mc.getBufferBuilders().getEntityVertexConsumers();
        float tx = -mc.textRenderer.getWidth(s) / 2f;
        mc.textRenderer.draw(s, tx, 0, color, true, ms.peek().getPositionMatrix(), imm,
                TextRenderer.TextLayerType.NORMAL, 0, LightmapTextureManager.MAX_LIGHT_COORDINATE);
        imm.draw();
    }
}
