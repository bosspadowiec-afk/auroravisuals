package pl.aurora.client.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import pl.aurora.client.module.Module;
import pl.aurora.client.module.ModuleManager;
import pl.aurora.client.modules.ClientModules;

import java.util.ArrayList;
import java.util.List;

/** Powiadomienia w prawym dolnym rogu. */
public final class Notifications {
    private Notifications() {}

    private static final class Note {
        final String title, text; final boolean good; final long start = System.currentTimeMillis();
        final Anim slide = new Anim(0); final Anim yAnim = new Anim(-1);
        Note(String title, String text, boolean good) { this.title = title; this.text = text; this.good = good; }
    }

    private static final List<Note> NOTES = new ArrayList<>();
    private static final long LIFE = 2600;

    public static void push(String title, String text, boolean good) {
        ClientModules.NotificationsModule m = ModuleManager.get(ClientModules.NotificationsModule.class);
        if (m == null || !m.isEnabled()) return;
        NOTES.add(new Note(title, text, good));
        if (NOTES.size() > 6) NOTES.remove(0);
    }

    public static void toggle(Module m) {
        ClientModules.NotificationsModule n = ModuleManager.get(ClientModules.NotificationsModule.class);
        if (n == null || !n.toggles.on()) return;
        push(m.name, m.isEnabled() ? "włączony" : "wyłączony", m.isEnabled());
    }

    public static void render(DrawContext c) {
        if (NOTES.isEmpty()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        long now = System.currentTimeMillis();
        NOTES.removeIf(n -> now - n.start > LIFE + 400);
        int y = sh - 8;
        for (int i = NOTES.size() - 1; i >= 0; i--) {
            Note n = NOTES.get(i);
            boolean leaving = now - n.start > LIFE;
            float s = n.slide.to(leaving ? 0 : 1, 14);
            int w = Math.max(Render2D.width(n.title), Render2D.width(n.text)) + 30;
            int h = 26;
            y -= h + 4;
            if (n.yAnim.value < 0) n.yAnim.value = y;
            int yy = Math.round(n.yAnim.to(y, 16));
            int x = sw - (int) ((w + 8) * s);
            Render2D.panel(c, x, yy, w, h, 220);
            int col = n.good ? Colors.theme(i) : 0xFFFF5470;
            Render2D.rect(c, x, yy + 3, 2, h - 6, col);
            Render2D.circle(c, x + 12, yy + 13, 4, Colors.alpha(col, 200));
            Render2D.text(c, n.title, x + 21, yy + 4, 0xFFFFFFFF);
            Render2D.text(c, n.text, x + 21, yy + 14, 0xFFAAB0C0);
            float life = Math.min(1, (now - n.start) / (float) LIFE);
            Render2D.rect(c, x + 2, yy + h - 1, (int) ((w - 4) * (1 - life)), 1, Colors.alpha(col, 180));
        }
    }
}
