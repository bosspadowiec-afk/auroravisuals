package pl.aurora.client.gui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import pl.aurora.client.AuroraClient;
import pl.aurora.client.module.Category;
import pl.aurora.client.module.HudModule;
import pl.aurora.client.module.Module;
import pl.aurora.client.module.ModuleManager;
import pl.aurora.client.modules.ClientModules;
import pl.aurora.client.modules.OptimizationModules;
import pl.aurora.client.modules.RenderModules;
import pl.aurora.client.setting.Setting;
import pl.aurora.client.util.Anim;
import pl.aurora.client.util.Colors;
import pl.aurora.client.util.Config;
import pl.aurora.client.util.Render2D;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;

/**
 * GUI pod klawiszem P.
 * LPM – włącz/wyłącz, PPM – ustawienia, ŚPM – przypisz klawisz, przeciąganie paneli i elementów HUD,
 * kółko – przewijanie, pisanie – wyszukiwanie.
 */
public class ClickGuiScreen extends Screen {
    private static final int PANEL_W = 118, HEADER_H = 18, ROW_H = 15, SET_H = 14;

    private static final class Panel {
        float x, y; boolean open = true;
        final Anim height = new Anim(0);
        Panel(float x, float y) { this.x = x; this.y = y; }
    }

    private static final Map<Category, Panel> PANELS = new EnumMap<>(Category.class);
    private static final Set<Module> EXPANDED = new HashSet<>();
    private static final Map<Module, Anim> ROW_ANIM = new HashMap<>();

    private record Hit(int x, int y, int w, int h, IntPredicate click) {
        boolean in(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private final List<Hit> hits = new ArrayList<>();
    private final Anim open = new Anim(0);
    private Panel dragPanel;
    private HudModule dragHud;
    private float dragOffX, dragOffY;
    private Setting.Num dragSlider;
    private int sliderX, sliderW;
    private Module binding;
    private String search = "";
    private String hoverDesc;
    private boolean closing;

    static {
        int i = 0;
        for (Category c : Category.values()) PANELS.put(c, new Panel(10 + i++ * (PANEL_W + 8), 40));
    }

    public ClickGuiScreen() { super(Text.literal("Aurora")); }

    @Override public boolean shouldPause() { return false; }

    @Override public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // tło rysujemy sami w render()
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        hits.clear();
        hoverDesc = null;
        float a = open.to(closing ? 0 : 1, 14);
        if (closing && a < 0.05f) { super.close(); return; }

        ClientModules.ClickGui cfg = ModuleManager.get(ClientModules.ClickGui.class);
        if (cfg != null && cfg.blurBg.on()) {
            RenderModules.MenuBackground bg = ModuleManager.get(RenderModules.MenuBackground.class);
            Render2D.background(c, width, height, bg == null ? "Zorza" : bg.style.get());
            c.fill(0, 0, width, height, Colors.alpha(0x000000, (int) (90 * a)));
        } else {
            int dim = cfg == null ? 120 : cfg.dim.i();
            c.fill(0, 0, width, height, Colors.alpha(0x05050A, (int) (dim * a)));
            c.fillGradient(0, height - 120, width, height, Colors.alpha(Colors.theme(0), 0), Colors.alpha(Colors.theme(0), (int) (50 * a)));
        }

        // ramki elementów HUD (edytor HUD)
        for (Module m : ModuleManager.MODULES) {
            if (m instanceof HudModule h && h.isEnabled()) {
                boolean hov = h.hovered(mx, my) || dragHud == h;
                Render2D.outline(c, Math.round(h.x) - 1, Math.round(h.y) - 1, h.w + 2, h.h + 2, hov ? Colors.theme(0) : 0x40FFFFFF);
            }
        }

        c.getMatrices().push();
        float s = 0.92f + 0.08f * a;
        c.getMatrices().translate(width / 2f, height / 2f, 0);
        c.getMatrices().scale(s, s, 1);
        c.getMatrices().translate(-width / 2f, -height / 2f, 0);

        int smx = (int) sx(mx), smy = (int) sy(my);
        topBar(c, smx, smy);
        for (Category cat : Category.values()) panel(c, cat, PANELS.get(cat), smx, smy);

        c.getMatrices().pop();

        if (hoverDesc != null && cfg != null && cfg.descriptions.on()) {
            int tw = Render2D.width(hoverDesc) + 10;
            int tx = Math.min(mx + 10, width - tw - 2), ty = my + 12;
            c.getMatrices().push();
            c.getMatrices().translate(0, 0, 300);
            Render2D.panel(c, tx, ty, tw, 14, 235);
            Render2D.text(c, hoverDesc, tx + 5, ty + 3, 0xFFD0D4E0);
            c.getMatrices().pop();
        }
    }

    // ------------------------------------------------------------------ górny pasek

    private void topBar(DrawContext c, int mx, int my) {
        int y = 8;
        String logo = "AURORA";
        int lw = Render2D.width(logo) * 2;
        int x = 10;
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(2, 2, 1);
        Render2D.gradientText(c, logo, 0, 0, 0);
        c.getMatrices().pop();
        Render2D.text(c, "client " + AuroraClient.VERSION, x + lw + 4, y + 8, 0xFF8088A0);

        // wyszukiwarka
        int sw = 150, sx = width / 2 - sw / 2;
        Render2D.panel(c, sx, y, sw, 18, 220);
        String shown = search.isEmpty() ? "§8Szukaj (pisz)..." : search + ((System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        Render2D.text(c, "⌕ " + shown, sx + 6, y + 5, 0xFFFFFFFF);

        // FPS BOOST
        OptimizationModules.FpsBoost boost = ModuleManager.get(OptimizationModules.FpsBoost.class);
        if (boost != null) {
            String t = "⚡ BOOST FPS: " + (boost.isEnabled() ? "WŁ" : "WYŁ");
            int bw = Render2D.width(t) + 16, bx = width - bw - 10;
            boolean hov = mx >= bx && mx < bx + bw && my >= y && my < y + 18;
            if (boost.isEnabled()) {
                Render2D.round(c, bx, y, bw, 18, Colors.theme(0), 3);
                Render2D.gradientH(c, bx + 2, y + 1, bw - 4, 16, Colors.theme(0), Colors.theme(8));
            } else Render2D.panel(c, bx, y, bw, 18, hov ? 255 : 220);
            Render2D.text(c, t, bx + 8, y + 5, boost.isEnabled() ? 0xFF0B0B12 : 0xFFFFFFFF);
            hits.add(new Hit(bx, y, bw, 18, b -> { boost.toggle(); return true; }));
            if (hov) hoverDesc = "Jedno kliknięcie: szybka grafika, bez chmur, mniej cząsteczek, czyszczenie RAM";
        }

        String help = "LPM włącz · PPM ustawienia · ŚPM klawisz · przeciągaj HUD · ESC/P zamknij";
        Render2D.text(c, help, width / 2 - Render2D.width(help) / 2, height - 12, 0x90FFFFFF);
    }

    // ------------------------------------------------------------------ panele

    private boolean matches(Module m) {
        return search.isEmpty() || m.name.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))
                || m.description.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT));
    }

    private void panel(DrawContext c, Category cat, Panel p, int mx, int my) {
        int x = Math.round(p.x), y = Math.round(p.y);
        List<Module> mods = new ArrayList<>();
        for (Module m : ModuleManager.byCategory(cat)) if (matches(m)) mods.add(m);
        if (mods.isEmpty() && !search.isEmpty()) return;

        // wysokość zawartości
        int content = 0;
        if (p.open) for (Module m : mods) content += ROW_H + settingsHeight(m);
        float hAnim = p.height.to(content, 16);
        int bodyH = Math.round(hAnim);

        Render2D.panel(c, x, y, PANEL_W, HEADER_H + bodyH + 3, 225);
        Render2D.round(c, x, y, PANEL_W, HEADER_H, Colors.alpha(0x161622, 255), 3);
        Render2D.gradientH(c, x + 2, y + HEADER_H - 1, PANEL_W - 4, 1, Colors.theme(0), Colors.theme(8));
        Render2D.gradientText(c, cat.icon, x + 6, y + 5, 0);
        Render2D.text(c, cat.title, x + 18, y + 5, 0xFFFFFFFF);
        String cnt = String.valueOf(mods.size());
        Render2D.text(c, cnt, x + PANEL_W - 6 - Render2D.width(cnt), y + 5, 0xFF6C7390);
        hits.add(new Hit(x, y, PANEL_W, HEADER_H, b -> {
            if (b == 0) { dragPanel = p; dragOffX = (float) (lastMx - p.x); dragOffY = (float) (lastMy - p.y); }
            else if (b == 1) p.open = !p.open;
            return true;
        }));

        if (bodyH <= 0) return;
        c.enableScissor(x, y + HEADER_H, x + PANEL_W, y + HEADER_H + bodyH + 2);
        int yy = y + HEADER_H;
        int i = 0;
        for (Module m : mods) {
            yy = moduleRow(c, m, x, yy, mx, my, i++);
            if (yy > y + HEADER_H + bodyH + 2) break;
        }
        c.disableScissor();
    }

    private int settingsHeight(Module m) {
        if (!EXPANDED.contains(m)) return 0;
        int h = 2;
        for (Setting<?> s : m.settings) if (s.visible.getAsBoolean()) h += s instanceof Setting.Num ? SET_H + 4 : SET_H;
        h += SET_H; // klawisz
        return h;
    }

    private int moduleRow(DrawContext c, Module m, int x, int y, int mx, int my, int index) {
        boolean hov = mx >= x && mx < x + PANEL_W && my >= y && my < y + ROW_H;
        float on = ROW_ANIM.computeIfAbsent(m, k -> new Anim(m.isEnabled() ? 1 : 0)).to(m.isEnabled() || !m.toggleable ? 1 : 0, 14);
        if (on > 0.01f) {
            int w = Math.round((PANEL_W - 4) * on);
            Render2D.gradientH(c, x + 2, y + 1, w, ROW_H - 2, Colors.theme(index, (int) (200 * on)), Colors.theme(index + 6, (int) (120 * on)));
        }
        if (hov) Render2D.rect(c, x + 2, y + 1, PANEL_W - 4, ROW_H - 2, 0x18FFFFFF);
        boolean match = !search.isEmpty() && matches(m);
        int tc = m.isEnabled() ? 0xFFFFFFFF : match ? 0xFFFFE07A : 0xFFB8BED0;
        Render2D.text(c, m.name, x + 6, y + 4, tc);
        String right = binding == m ? "[...]" : (m.key > 0 ? "[" + keyName(m.key) + "]" : "");
        if (!m.settings.isEmpty()) right += EXPANDED.contains(m) ? " −" : " +";
        Render2D.text(c, right, x + PANEL_W - 5 - Render2D.width(right), y + 4, 0xFF8088A0);
        if (hov) hoverDesc = m.description;
        hits.add(new Hit(x, y, PANEL_W, ROW_H, b -> {
            if (b == 0) m.toggle();
            else if (b == 1) { if (!EXPANDED.remove(m)) EXPANDED.add(m); }
            else if (b == 2) binding = m;
            return true;
        }));
        y += ROW_H;
        if (!EXPANDED.contains(m)) return y;

        y += 1;
        for (Setting<?> s : m.settings) {
            if (!s.visible.getAsBoolean()) continue;
            y = settingRow(c, s, x, y, mx, my);
        }
        // klawisz
        String kt = "Klawisz: " + (binding == m ? "naciśnij..." : m.key > 0 ? keyName(m.key) : "brak");
        Render2D.text(c, kt, x + 10, y + 3, 0xFF8088A0);
        hits.add(new Hit(x, y, PANEL_W, SET_H, b -> { binding = m; return true; }));
        y += SET_H + 1;
        Render2D.rect(c, x + 6, y - 1, PANEL_W - 12, 1, 0x20FFFFFF);
        return y;
    }

    private int settingRow(DrawContext c, Setting<?> s, int x, int y, int mx, int my) {
        int ix = x + 10, iw = PANEL_W - 20;
        if (s instanceof Setting.Bool b) {
            Render2D.text(c, s.name, ix, y + 3, 0xFFD0D4E0);
            int sx = x + PANEL_W - 24;
            Render2D.round(c, sx, y + 3, 16, 8, b.on() ? Colors.theme(0) : 0xFF2A2A38, 3);
            Render2D.round(c, b.on() ? sx + 9 : sx + 1, y + 4, 6, 6, 0xFFFFFFFF, 2);
            hits.add(new Hit(x, y, PANEL_W, SET_H, btn -> { b.toggle(); return true; }));
            return y + SET_H;
        }
        if (s instanceof Setting.Num n) {
            Render2D.text(c, s.name, ix, y + 2, 0xFFD0D4E0);
            String v = n instanceof Setting.Hue ? "" : n.display();
            Render2D.text(c, v, x + PANEL_W - 10 - Render2D.width(v), y + 2, 0xFF8088A0);
            int by = y + 13;
            float k = (float) ((n.get() - n.min) / (n.max - n.min));
            if (n instanceof Setting.Hue) {
                for (int i = 0; i < iw; i++) c.fill(ix + i, by, ix + i + 1, by + 3, Colors.hsv(i / (float) iw, 0.7f, 1f, 255));
                c.fill(ix + (int) (iw * k) - 1, by - 1, ix + (int) (iw * k) + 2, by + 4, 0xFFFFFFFF);
            } else {
                Render2D.round(c, ix, by, iw, 3, 0xFF2A2A38, 1);
                Render2D.gradientH(c, ix, by, (int) (iw * k), 3, Colors.theme(0), Colors.theme(6));
                Render2D.circle(c, ix + iw * k, by + 1.5f, 2.5f, 0xFFFFFFFF);
            }
            final int fx = ix, fw = iw;
            hits.add(new Hit(x, y, PANEL_W, SET_H + 4, btn -> {
                dragSlider = n; sliderX = fx; sliderW = fw;
                updateSlider(lastMx);
                return true;
            }));
            return y + SET_H + 4;
        }
        if (s instanceof Setting.Mode md) {
            Render2D.text(c, s.name, ix, y + 3, 0xFFD0D4E0);
            String v = "‹ " + md.get() + " ›";
            Render2D.text(c, v, x + PANEL_W - 8 - Render2D.width(v), y + 3, Colors.theme(0));
            hits.add(new Hit(x, y, PANEL_W, SET_H, btn -> { if (btn == 1) md.prev(); else md.next(); return true; }));
            return y + SET_H;
        }
        return y;
    }

    private static String keyName(int key) {
        try {
            String n = InputUtil.fromKeyCode(key, 0).getLocalizedText().getString();
            return n.length() > 6 ? n.substring(0, 6) : n.toUpperCase(Locale.ROOT);
        } catch (Exception e) {
            return "?";
        }
    }

    // ------------------------------------------------------------------ wejście

    private double lastMx, lastMy;

    private double sx(double mx) { float s = 0.92f + 0.08f * open.value; return (mx - width / 2.0) / s + width / 2.0; }
    private double sy(double my) { float s = 0.92f + 0.08f * open.value; return (my - height / 2.0) / s + height / 2.0; }

    private void updateSlider(double mx) {
        if (dragSlider == null) return;
        double k = Math.max(0, Math.min(1, (mx - sliderX) / sliderW));
        dragSlider.set(dragSlider.min + (dragSlider.max - dragSlider.min) * k);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double mx = sx(mouseX), my = sy(mouseY);
        lastMx = mx; lastMy = my;
        if (binding != null && button != 2) binding = null;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (h.in(mx, my) && h.click().test(button)) return true;
        }
        // przeciąganie HUD (współrzędne bez skali)
        if (button == 0) {
            for (int i = ModuleManager.MODULES.size() - 1; i >= 0; i--) {
                if (ModuleManager.MODULES.get(i) instanceof HudModule h && h.isEnabled() && h.hovered(mouseX, mouseY)) {
                    dragHud = h;
                    dragOffX = (float) (mouseX - h.x);
                    dragOffY = (float) (mouseY - h.y);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        double mx = sx(mouseX), my = sy(mouseY);
        lastMx = mx; lastMy = my;
        if (dragSlider != null) { updateSlider(mx); return true; }
        if (dragPanel != null) { dragPanel.x = (float) (mx - dragOffX); dragPanel.y = (float) (my - dragOffY); return true; }
        if (dragHud != null) {
            float nx = (float) (mouseX - dragOffX), ny = (float) (mouseY - dragOffY);
            // przyciąganie do krawędzi i środka
            int snap = 4;
            if (Math.abs(nx) < snap) nx = 0;
            if (Math.abs(ny) < snap) ny = 0;
            if (Math.abs(nx + dragHud.w - width) < snap) nx = width - dragHud.w;
            if (Math.abs(ny + dragHud.h - height) < snap) ny = height - dragHud.h;
            if (Math.abs(nx + dragHud.w / 2f - width / 2f) < snap) nx = width / 2f - dragHud.w / 2f;
            dragHud.x = nx; dragHud.y = ny;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragPanel = null; dragHud = null; dragSlider = null;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double h, double v) {
        for (Panel p : PANELS.values()) p.y += (float) (v * 14);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (binding != null) {
            binding.key = (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_DELETE || keyCode == GLFW.GLFW_KEY_BACKSPACE) ? 0 : keyCode;
            binding = null;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) { search = search.substring(0, search.length() - 1); return true; }
        if (search.isEmpty() && AuroraClient.GUI_KEY.matchesKey(keyCode, scanCode)) { close(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (binding != null) return true;
        if (Character.isLetterOrDigit(chr) || chr == ' ') {
            if (search.isEmpty() && Character.toLowerCase(chr) == 'p' && AuroraClient.GUI_KEY.isDefault()) return true;
            if (search.length() < 20) search += chr;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public void close() {
        Config.save();
        closing = true;
    }

    // ------------------------------------------------------------------ zapis stanu

    public static JsonElement saveState() {
        JsonObject o = new JsonObject();
        for (Map.Entry<Category, Panel> e : PANELS.entrySet()) {
            JsonObject p = new JsonObject();
            p.addProperty("x", e.getValue().x);
            p.addProperty("y", e.getValue().y);
            p.addProperty("open", e.getValue().open);
            o.add(e.getKey().name(), p);
        }
        return o;
    }

    public static void loadState(JsonObject o) {
        for (Map.Entry<Category, Panel> e : PANELS.entrySet()) {
            if (!o.has(e.getKey().name())) continue;
            JsonObject p = o.getAsJsonObject(e.getKey().name());
            e.getValue().x = p.get("x").getAsFloat();
            e.getValue().y = p.get("y").getAsFloat();
            e.getValue().open = p.get("open").getAsBoolean();
        }
    }
}
