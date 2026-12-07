package pl.aurora.client.module;

import net.minecraft.client.gui.DrawContext;

/** Element HUD, który można przeciągać myszką w GUI (P). */
public abstract class HudModule extends Module {
    public float x, y;
    public int w = 10, h = 10;

    protected HudModule(String name, String description, float x, float y) {
        super(name, description, Category.HUD);
        this.x = x;
        this.y = y;
        this.listed = false;
    }

    /** rysuje element w (x, y); musi ustawić w i h */
    public abstract void draw(DrawContext ctx, float delta);

    @Override
    public final void onHud(DrawContext ctx, float delta) {
        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        x = Math.max(0, Math.min(x, sw - w));
        y = Math.max(0, Math.min(y, sh - h));
        draw(ctx, delta);
    }

    public boolean hovered(double mx, double my) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    protected int ix() { return Math.round(x); }
    protected int iy() { return Math.round(y); }
}
