package pl.aurora.client.modules;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.MathHelper;
import pl.aurora.client.gui.ClickGuiScreen;
import pl.aurora.client.module.HudModule;
import pl.aurora.client.module.Module;
import pl.aurora.client.module.ModuleManager;
import pl.aurora.client.setting.Setting;
import pl.aurora.client.util.Anim;
import pl.aurora.client.util.Colors;
import pl.aurora.client.util.Combat;
import pl.aurora.client.util.Render2D;
import pl.aurora.client.util.SpotifyWatcher;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 21 elementów HUD – wszystkie można przesuwać w GUI (P). */
public final class HudModules {
    private HudModules() {}

    public static void register() {
        ModuleManager.add(new Watermark());
        ModuleManager.add(new ModuleList());
        ModuleManager.add(new Coords());
        ModuleManager.add(new Fps());
        ModuleManager.add(new Ping());
        ModuleManager.add(new Cps());
        ModuleManager.add(new Speed());
        ModuleManager.add(new Armor());
        ModuleManager.add(new Potions());
        ModuleManager.add(new TargetHud());
        ModuleManager.add(new Spotify());
        ModuleManager.add(new Keystrokes());
        ModuleManager.add(new Clock());
        ModuleManager.add(new Compass());
        ModuleManager.add(new Session());
        ModuleManager.add(new Inventory());
        ModuleManager.add(new ServerIp());
        ModuleManager.add(new Totems());
        ModuleManager.add(new Combo());
        ModuleManager.add(new Durability());
        ModuleManager.add(new Memory());
    }

    // ---------------------------------------------------------------- helpery

    /** prosty element: panel z etykietą i wartością */
    abstract static class LabelHud extends HudModule {
        protected final Setting.Bool background = add(new Setting.Bool("Tło", true));
        LabelHud(String name, String desc, float x, float y) { super(name, desc, x, y); }
        abstract String label();
        abstract String value();
        @Override public void draw(DrawContext c, float d) {
            String l = label(), v = value();
            int lw = l.isEmpty() ? 0 : Render2D.width(l + " ");
            w = lw + Render2D.width(v) + 8;
            h = 14;
            if (background.on()) Render2D.panel(c, ix(), iy(), w, h, 170);
            if (!l.isEmpty()) Render2D.gradientText(c, l, ix() + 4, iy() + 3, 0);
            Render2D.text(c, v, ix() + 4 + lw, iy() + 3, 0xFFFFFFFF);
        }
    }

    static boolean preview() { return mc().currentScreen instanceof ClickGuiScreen; }
    static net.minecraft.client.MinecraftClient mc() { return net.minecraft.client.MinecraftClient.getInstance(); }

    static void item(DrawContext c, ItemStack s, int x, int y) {
        if (s == null || s.isEmpty()) return;
        c.drawItem(s, x, y);
        c.getMatrices().push();
        c.getMatrices().translate(0, 0, 200);
        if (s.isItemBarVisible()) {
            int bw = s.getItemBarStep();
            c.fill(x + 2, y + 13, x + 15, y + 15, 0xFF000000);
            c.fill(x + 2, y + 13, x + 2 + bw, y + 14, 0xFF000000 | s.getItemBarColor());
        }
        if (s.getCount() > 1) {
            String n = String.valueOf(s.getCount());
            Render2D.text(c, n, x + 17 - Render2D.width(n), y + 9, 0xFFFFFFFF);
        }
        c.getMatrices().pop();
    }

    // ================================================================= moduły

    public static class Watermark extends HudModule {
        final Setting.Mode style = add(new Setting.Mode("Styl", "Pełny", "Pełny", "Mały"));
        public Watermark() { super("Watermark", "Logo klienta z FPS, pingiem i godziną", 4, 4); }
        @Override public void draw(DrawContext c, float d) {
            String logo = "Aurora";
            String info = style.is("Pełny")
                    ? " | " + mc().getCurrentFps() + " fps | " + Ping.ping() + "ms | " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
                    : "";
            w = Render2D.width(logo + info) + 12;
            h = 16;
            Render2D.panelAccent(c, ix(), iy(), w, h, 200);
            int nx = Render2D.gradientText(c, logo, ix() + 6, iy() + 4, 0);
            Render2D.text(c, info, nx, iy() + 4, 0xFFC8CCD8);
        }
    }

    public static class ModuleList extends HudModule {
        final Setting.Bool bg = add(new Setting.Bool("Tło", true));
        final Setting.Bool bar = add(new Setting.Bool("Pasek", true));
        final Setting.Bool suffixes = add(new Setting.Bool("Tryby", true));
        final Setting.Bool showHud = add(new Setting.Bool("Pokaż HUD", false));
        private final Map<Module, Anim> anims = new HashMap<>();
        public ModuleList() { super("ArrayList", "Lista włączonych modułów", 9999, 2); }

        private String text(Module m) {
            String s = m.suffix();
            return suffixes.on() && s != null ? m.name + " §7" + s : m.name;
        }

        @Override public void draw(DrawContext c, float d) {
            List<Module> list = new ArrayList<>();
            for (Module m : ModuleManager.MODULES) {
                if (!m.listed && !(showHud.on() && m instanceof HudModule)) continue;
                if (!m.toggleable) continue;
                Anim a = anims.computeIfAbsent(m, k -> new Anim(0));
                a.to(m.isEnabled() ? 1 : 0, 12);
                if (a.value > 0.02f) list.add(m);
            }
            list.sort((a, b) -> Render2D.width(text(b)) - Render2D.width(text(a)));
            int maxW = 40;
            for (Module m : list) maxW = Math.max(maxW, Render2D.width(text(m)) + 8);
            w = maxW;
            int sw = mc().getWindow().getScaledWidth();
            boolean right = x + w / 2f > sw / 2f;
            int yy = iy();
            int i = 0;
            for (Module m : list) {
                float a = anims.get(m).value;
                String t = text(m);
                int tw = Render2D.width(t) + 8;
                int lh = (int) (11 * a);
                int lx = right ? ix() + w - (int) (tw * a) : ix() - tw + (int) (tw * a);
                int col = Colors.theme(i * 2);
                if (bg.on()) Render2D.rect(c, lx, yy, tw, lh, Colors.alpha(0x0B0B12, (int) (150 * a)));
                if (bar.on()) Render2D.rect(c, right ? lx + tw - 1 : lx, yy, 1, lh, col);
                if (a > 0.5f) Render2D.text(c, t, lx + 4, yy + 2, Colors.alpha(col, (int) (255 * a)));
                yy += lh;
                i++;
            }
            h = Math.max(12, yy - iy());
        }
    }

    public static class Coords extends LabelHud {
        final Setting.Bool nether = add(new Setting.Bool("Nether", true));
        public Coords() { super("Coords", "Twoje koordynaty", 4, 200); }
        @Override String label() { return "XYZ"; }
        @Override String value() {
            if (mc().player == null) return "0 0 0";
            var p = mc().player;
            String s = String.format(Locale.ROOT, "%.0f %.0f %.0f", p.getX(), p.getY(), p.getZ());
            if (nether.on()) {
                boolean inNether = p.getWorld().getRegistryKey() == net.minecraft.world.World.NETHER;
                double k = inNether ? 8 : 1 / 8.0;
                s += String.format(Locale.ROOT, " §7[%.0f %.0f]", p.getX() * k, p.getZ() * k);
            }
            return s;
        }
    }

    public static class Fps extends LabelHud {
        public Fps() { super("FPS", "Licznik klatek", 4, 216); }
        @Override String label() { return "FPS"; }
        @Override String value() { return String.valueOf(mc().getCurrentFps()); }
    }

    public static class Ping extends LabelHud {
        public Ping() { super("Ping", "Twój ping do serwera", 4, 232); }
        static int ping() {
            var mc = mc();
            if (mc.player == null || mc.getNetworkHandler() == null) return 0;
            PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            return e == null ? 0 : e.getLatency();
        }
        @Override String label() { return "Ping"; }
        @Override String value() { return ping() + "ms"; }
    }

    public static class Cps extends LabelHud {
        private static final Deque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
        public Cps() { super("CPS", "Kliknięcia na sekundę", 4, 248); }
        /** wywoływane z MouseMixin */
        public static void click(int button) {
            long now = System.currentTimeMillis();
            if (button == 0) LEFT.add(now); else if (button == 1) RIGHT.add(now);
        }
        public static int left() { clean(LEFT); return LEFT.size(); }
        public static int right() { clean(RIGHT); return RIGHT.size(); }
        private static void clean(Deque<Long> q) { long now = System.currentTimeMillis(); while (!q.isEmpty() && now - q.peekFirst() > 1000) q.pollFirst(); }
        @Override String label() { return "CPS"; }
        @Override String value() { return left() + " | " + right(); }
    }

    public static class Speed extends LabelHud {
        private double lx, lz, bps;
        public Speed() { super("Speed", "Prędkość w blokach/s", 4, 264); }
        @Override public void onTick() {
            if (mc().player == null) return;
            double dx = mc().player.getX() - lx, dz = mc().player.getZ() - lz;
            lx = mc().player.getX(); lz = mc().player.getZ();
            double now = Math.sqrt(dx * dx + dz * dz) * 20;
            bps = now > 100 ? 0 : bps + (now - bps) * 0.5;
        }
        @Override String label() { return "Speed"; }
        @Override String value() { return String.format(Locale.ROOT, "%.2f b/s", bps); }
    }

    public static class Armor extends HudModule {
        final Setting.Bool vertical = add(new Setting.Bool("Pionowo", false));
        final Setting.Bool hands = add(new Setting.Bool("Ręce", true));
        public Armor() { super("ArmorHUD", "Twoja zbroja i wytrzymałość", 9999, 9999); }
        @Override public void draw(DrawContext c, float d) {
            var p = mc().player;
            List<ItemStack> items = new ArrayList<>();
            if (p != null) {
                if (hands.on()) items.add(p.getMainHandStack());
                items.add(p.getEquippedStack(EquipmentSlot.HEAD));
                items.add(p.getEquippedStack(EquipmentSlot.CHEST));
                items.add(p.getEquippedStack(EquipmentSlot.LEGS));
                items.add(p.getEquippedStack(EquipmentSlot.FEET));
                if (hands.on()) items.add(p.getOffHandStack());
            }
            int n = Math.max(1, items.size());
            w = vertical.on() ? 22 : n * 18 + 4;
            h = vertical.on() ? n * 18 + 4 : 22;
            Render2D.panel(c, ix(), iy(), w, h, 150);
            for (int i = 0; i < items.size(); i++) {
                int ox = vertical.on() ? 3 : 3 + i * 18, oy = vertical.on() ? 3 + i * 18 : 3;
                item(c, items.get(i), ix() + ox, iy() + oy);
            }
        }
    }

    public static class Potions extends HudModule {
        public Potions() { super("PotionHUD", "Aktywne efekty mikstur", 4, 130); }
        @Override public void draw(DrawContext c, float d) {
            var p = mc().player;
            Collection<StatusEffectInstance> effects = p == null ? List.of() : p.getStatusEffects();
            List<String[]> rows = new ArrayList<>();
            List<Integer> cols = new ArrayList<>();
            boolean fb = ModuleManager.on(RenderModules.Fullbright.class);
            for (StatusEffectInstance e : effects) {
                if (fb && e.getEffectType() == StatusEffects.NIGHT_VISION && !e.shouldShowIcon()) continue;
                String name = e.getEffectType().value().getName().getString() + (e.getAmplifier() > 0 ? " " + roman(e.getAmplifier() + 1) : "");
                String time = e.isInfinite() ? "∞" : String.format("%d:%02d", e.getDuration() / 1200, (e.getDuration() / 20) % 60);
                rows.add(new String[]{name, time});
                cols.add(0xFF000000 | e.getEffectType().value().getColor());
            }
            if (rows.isEmpty() && preview()) { rows.add(new String[]{"Siła II", "1:30"}); cols.add(0xFFFFC72C); }
            int mw = 60;
            for (String[] r : rows) mw = Math.max(mw, Render2D.width(r[0] + "  " + r[1]) + 12);
            w = mw;
            h = Math.max(12, rows.size() * 12 + 4);
            if (rows.isEmpty()) return;
            Render2D.panel(c, ix(), iy(), w, h, 160);
            for (int i = 0; i < rows.size(); i++) {
                int yy = iy() + 3 + i * 12;
                Render2D.rect(c, ix() + 2, yy, 2, 9, cols.get(i));
                Render2D.text(c, rows.get(i)[0], ix() + 7, yy + 1, 0xFFFFFFFF);
                Render2D.text(c, rows.get(i)[1], ix() + w - 4 - Render2D.width(rows.get(i)[1]), yy + 1, 0xFFA0A6B8);
            }
        }
        static String roman(int n) { return switch (n) { case 2 -> "II"; case 3 -> "III"; case 4 -> "IV"; case 5 -> "V"; default -> String.valueOf(n); }; }
    }

    public static class TargetHud extends HudModule {
        private final Anim hp = new Anim(0), appear = new Anim(0);
        private LivingEntity last;
        public TargetHud() { super("TargetHUD", "Panel z życiem przeciwnika", 9999, 9999); }
        @Override public void draw(DrawContext c, float d) {
            LivingEntity t = Combat.target();
            if (t == null && preview()) t = mc().player;
            if (t != null) last = t;
            float a = appear.to(t != null ? 1 : 0, 10);
            w = 130; h = 40;
            if (a < 0.03f || last == null) return;
            LivingEntity e = last;
            c.getMatrices().push();
            float cx = ix() + w / 2f, cy = iy() + h / 2f;
            c.getMatrices().translate(cx, cy, 0);
            c.getMatrices().scale(0.85f + 0.15f * a, 0.85f + 0.15f * a, 1);
            c.getMatrices().translate(-cx, -cy, 0);
            Render2D.panelAccent(c, ix(), iy(), w, h, (int) (220 * a));
            if (e instanceof AbstractClientPlayerEntity pl) {
                PlayerSkinDrawer.draw(c, pl.getSkinTextures(), ix() + 5, iy() + 6, 28);
            } else {
                Render2D.round(c, ix() + 5, iy() + 6, 28, 28, 0xFF22222E, 2);
                String l = e.getName().getString().substring(0, 1);
                Render2D.text(c, l, ix() + 19 - Render2D.width(l) / 2, iy() + 16, Colors.theme(0));
            }
            if (e.hurtTime > 0) Render2D.rect(c, ix() + 5, iy() + 6, 28, 28, Colors.alpha(0xFF2020, e.hurtTime * 12));
            String name = e.getName().getString();
            if (Render2D.width(name) > 88) name = mc().textRenderer.trimToWidth(name, 84) + "…";
            Render2D.text(c, name, ix() + 38, iy() + 5, 0xFFFFFFFF);
            float health = e.getHealth() + e.getAbsorptionAmount();
            float max = Math.max(1, e.getMaxHealth());
            float shown = hp.to(health, 8);
            int barW = w - 43;
            Render2D.round(c, ix() + 38, iy() + 18, barW, 6, 0xFF1C1C28, 2);
            int fill = (int) (barW * MathHelper.clamp(shown / max, 0, 1));
            Render2D.gradientH(c, ix() + 38, iy() + 18, fill, 6, Colors.theme(0), Colors.theme(8));
            String hpText = String.format(Locale.ROOT, "%.1f ❤", health);
            Render2D.text(c, hpText, ix() + 38, iy() + 27, 0xFFFF5D73);
            if (mc().player != null && e != mc().player) {
                float mine = mc().player.getHealth() + mc().player.getAbsorptionAmount();
                String st = mine > health ? "§aWygrywasz" : mine < health ? "§cPrzegrywasz" : "§eRemis";
                Render2D.text(c, st, ix() + w - 5 - Render2D.width(st), iy() + 27, 0xFFFFFFFF);
            }
            c.getMatrices().pop();
        }
    }

    public static class Spotify extends HudModule {
        final Setting.Bool hideIdle = add(new Setting.Bool("Ukryj gdy cisza", false));
        final Setting.Num width = add(new Setting.Num("Szerokość", 150, 90, 260, 1));
        private long scrollStart = System.currentTimeMillis();
        private String lastTrack;
        public Spotify() { super("Spotify", "Pokazuje utwór grający na Spotify", 4, 100); }
        @Override public void draw(DrawContext c, float d) {
            String tr = SpotifyWatcher.track();
            if (tr == null && hideIdle.on() && !preview()) { w = 10; h = 10; return; }
            if (tr != null && !tr.equals(lastTrack)) { lastTrack = tr; scrollStart = System.currentTimeMillis(); }
            String artist = "", title = "Nic nie gra";
            if (tr != null) {
                int i = tr.indexOf(" - ");
                artist = i > 0 ? tr.substring(0, i) : "";
                title = i > 0 ? tr.substring(i + 3) : tr;
            }
            w = width.i(); h = 30;
            Render2D.panel(c, ix(), iy(), w, h, 200);
            // ikonka nutki + "korektor"
            Render2D.round(c, ix() + 4, iy() + 4, 22, 22, 0xFF1DB954, 3);
            long t = System.currentTimeMillis();
            for (int b = 0; b < 4; b++) {
                int bh = tr == null ? 3 : 3 + (int) ((Math.sin(t / 140.0 + b * 1.7) * 0.5 + 0.5) * 11);
                Render2D.rect(c, ix() + 8 + b * 4, iy() + 22 - bh, 2, bh, 0xFF0B0B12);
            }
            int tx = ix() + 30, tw = w - 34;
            c.enableScissor(tx, iy(), tx + tw, iy() + h);
            int titleW = Render2D.width(title);
            int off = 0;
            if (titleW > tw) {
                long el = (System.currentTimeMillis() - scrollStart) / 35 % (titleW + 40);
                off = (int) el;
            }
            Render2D.text(c, title, tx - off, iy() + 5, 0xFFFFFFFF);
            if (titleW > tw) Render2D.text(c, title, tx - off + titleW + 40, iy() + 5, 0xFFFFFFFF);
            Render2D.text(c, artist.isEmpty() ? "Spotify" : artist, tx, iy() + 16, 0xFF1DB954);
            c.disableScissor();
        }
    }

    public static class Keystrokes extends HudModule {
        private final Map<String, Anim> anims = new HashMap<>();
        final Setting.Bool mouse = add(new Setting.Bool("Myszka", true));
        final Setting.Bool space = add(new Setting.Bool("Spacja", true));
        public Keystrokes() { super("Keystrokes", "Pokazuje wciskane klawisze", 4, 290); }
        private void key(DrawContext c, String id, String label, KeyBinding kb, int x, int y, int kw, int kh) {
            float a = anims.computeIfAbsent(id, k -> new Anim(0)).to(kb.isPressed() ? 1 : 0, 18);
            Render2D.round(c, x, y, kw, kh, Colors.lerp(0xA00B0B12, Colors.theme(x / 6, 220), a), 2);
            Render2D.text(c, label, x + kw / 2 - Render2D.width(label) / 2, y + kh / 2 - 4, Colors.lerp(0xFFFFFFFF, 0xFF0B0B12, a * 0.8f));
        }
        @Override public void draw(DrawContext c, float d) {
            var o = mc().options;
            int s = 20, g = 2, x0 = ix(), y0 = iy();
            key(c, "w", "W", o.forwardKey, x0 + s + g, y0, s, s);
            key(c, "a", "A", o.leftKey, x0, y0 + s + g, s, s);
            key(c, "s", "S", o.backKey, x0 + s + g, y0 + s + g, s, s);
            key(c, "d", "D", o.rightKey, x0 + (s + g) * 2, y0 + s + g, s, s);
            int yy = y0 + (s + g) * 2;
            int full = s * 3 + g * 2;
            if (mouse.on()) {
                key(c, "l", "LPM " + Cps.left(), o.attackKey, x0, yy, (full - g) / 2, 16);
                key(c, "r", "PPM " + Cps.right(), o.useKey, x0 + (full - g) / 2 + g, yy, (full - g) / 2, 16);
                yy += 18;
            }
            if (space.on()) { key(c, "sp", "▬▬▬", o.jumpKey, x0, yy, full, 12); yy += 14; }
            w = full; h = yy - y0;
        }
    }

    public static class Clock extends LabelHud {
        final Setting.Bool seconds = add(new Setting.Bool("Sekundy", true));
        public Clock() { super("Clock", "Aktualna godzina", 4, 360); }
        @Override String label() { return "⌚"; }
        @Override String value() { return LocalTime.now().format(DateTimeFormatter.ofPattern(seconds.on() ? "HH:mm:ss" : "HH:mm")); }
    }

    public static class Compass extends HudModule {
        public Compass() { super("Compass", "Kompas u góry ekranu", 9999, 4); }
        @Override public void draw(DrawContext c, float d) {
            w = 160; h = 18;
            Render2D.panel(c, ix(), iy(), w, h, 150);
            float yaw = mc().player == null ? 0 : MathHelper.wrapDegrees(mc().player.getYaw(d));
            String[] dirs = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
            c.enableScissor(ix(), iy(), ix() + w, iy() + h);
            float pxPerDeg = 1.2f;
            for (int deg = -180; deg < 540; deg += 15) {
                float diff = MathHelper.wrapDegrees(deg - yaw);
                int px = (int) (ix() + w / 2f + diff * pxPerDeg);
                if (px < ix() - 10 || px > ix() + w + 10) continue;
                if (deg % 45 == 0) {
                    String l = dirs[Math.floorMod(deg / 45, 8)];
                    int col = l.equals("N") ? 0xFFFF5D73 : (l.length() == 1 ? 0xFFFFFFFF : 0xFFA0A6B8);
                    Render2D.text(c, l, px - Render2D.width(l) / 2, iy() + 5, col);
                } else Render2D.rect(c, px, iy() + 7, 1, 4, 0x80FFFFFF);
            }
            c.disableScissor();
            Render2D.rect(c, ix() + w / 2, iy() + h - 3, 1, 3, Colors.theme(0));
        }
    }

    public static class Session extends HudModule {
        public Session() { super("SessionInfo", "Czas gry, zabójstwa, śmierci, seria", 4, 400); }
        @Override public void draw(DrawContext c, float d) {
            long s = (System.currentTimeMillis() - Combat.sessionStart) / 1000;
            String[] lines = {
                    "Czas: §f" + String.format("%d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60),
                    "Zabójstwa: §f" + Combat.kills,
                    "Śmierci: §f" + Combat.deaths,
                    "K/D: §f" + String.format(Locale.ROOT, "%.2f", Combat.kills / (double) Math.max(1, Combat.deaths)),
                    "Seria: §f" + Combat.streak + " §7(max " + Combat.bestStreak + ")"};
            int mw = 0;
            for (String l : lines) mw = Math.max(mw, Render2D.width(l));
            w = mw + 10; h = lines.length * 11 + 16;
            Render2D.panelAccent(c, ix(), iy(), w, h, 190);
            Render2D.gradientText(c, "Sesja", ix() + 5, iy() + 4, 0);
            for (int i = 0; i < lines.length; i++) Render2D.text(c, lines[i], ix() + 5, iy() + 16 + i * 11, 0xFFA0A6B8);
        }
    }

    public static class Inventory extends HudModule {
        public Inventory() { super("InventoryHUD", "Podgląd ekwipunku", 9999, 300); }
        @Override public void draw(DrawContext c, float d) {
            w = 9 * 18 + 6; h = 3 * 18 + 6;
            Render2D.panel(c, ix(), iy(), w, h, 150);
            if (mc().player == null) return;
            for (int i = 0; i < 27; i++) {
                int sx = ix() + 3 + (i % 9) * 18, sy = iy() + 3 + (i / 9) * 18;
                Render2D.rect(c, sx, sy, 16, 16, 0x30FFFFFF);
                item(c, mc().player.getInventory().getStack(9 + i), sx, sy);
            }
        }
    }

    public static class ServerIp extends LabelHud {
        public ServerIp() { super("ServerIP", "Adres serwera", 4, 376); }
        @Override String label() { return "IP"; }
        @Override String value() { var e = mc().getCurrentServerEntry(); return e == null ? "Singleplayer" : e.address; }
    }

    public static class Totems extends HudModule {
        public Totems() { super("TotemCounter", "Ile masz totemów", 9999, 200); }
        @Override public void draw(DrawContext c, float d) {
            int n = mc().player == null ? 0 : mc().player.getInventory().count(Items.TOTEM_OF_UNDYING);
            String t = "x" + n;
            w = 22 + Render2D.width(t) + 4; h = 20;
            Render2D.panel(c, ix(), iy(), w, h, 160);
            c.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), ix() + 2, iy() + 2);
            Render2D.text(c, t, ix() + 21, iy() + 6, n == 0 ? 0xFFFF5D73 : 0xFFFFE07A);
        }
    }

    public static class Combo extends HudModule {
        private final Anim pop = new Anim(1);
        private int last;
        public Combo() { super("ComboCounter", "Ile hitów z rzędu", 9999, 150); }
        @Override public void draw(DrawContext c, float d) {
            int combo = Combat.combo;
            if (combo != last) { if (combo > last) pop.value = 1.5f; last = combo; }
            float s = pop.to(1, 10);
            String t = combo + " COMBO";
            w = Render2D.width(t) + 10; h = 16;
            if (combo == 0 && !preview()) return;
            Render2D.panel(c, ix(), iy(), w, h, 170);
            c.getMatrices().push();
            c.getMatrices().translate(ix() + w / 2f, iy() + h / 2f, 0);
            c.getMatrices().scale(s, s, 1);
            Render2D.gradientText(c, t, -Render2D.width(t) / 2, -4, 0);
            c.getMatrices().pop();
        }
    }

    public static class Durability extends LabelHud {
        public Durability() { super("Durability", "Wytrzymałość trzymanego przedmiotu", 4, 420); }
        @Override String label() { return "Wytrz."; }
        @Override String value() {
            if (mc().player == null) return "-";
            ItemStack s = mc().player.getMainHandStack();
            if (!s.isDamageable()) return "-";
            int left = s.getMaxDamage() - s.getDamage();
            float k = left / (float) s.getMaxDamage();
            return (k > 0.5f ? "§a" : k > 0.2f ? "§e" : "§c") + left + "§7/" + s.getMaxDamage();
        }
    }

    public static class Memory extends HudModule {
        public Memory() { super("Memory", "Zużycie RAM przez grę", 4, 440); }
        @Override public void draw(DrawContext c, float d) {
            Runtime r = Runtime.getRuntime();
            long used = (r.totalMemory() - r.freeMemory()) / 1048576, max = r.maxMemory() / 1048576;
            String t = "RAM " + used + "/" + max + " MB";
            w = Math.max(90, Render2D.width(t) + 8); h = 20;
            Render2D.panel(c, ix(), iy(), w, h, 160);
            Render2D.text(c, t, ix() + 4, iy() + 3, 0xFFFFFFFF);
            float k = used / (float) Math.max(1, max);
            Render2D.rect(c, ix() + 4, iy() + 14, w - 8, 2, 0xFF1C1C28);
            Render2D.gradientH(c, ix() + 4, iy() + 14, (int) ((w - 8) * k), 2, Colors.theme(0), k > 0.85f ? 0xFFFF4060 : Colors.theme(6));
        }
    }
}
