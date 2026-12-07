package pl.aurora.client.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import pl.aurora.client.setting.Setting;
import pl.aurora.client.util.Notifications;
import pl.aurora.client.util.World3D;

import java.util.ArrayList;
import java.util.List;

public abstract class Module {
    public final String name, description;
    public final Category category;
    public final List<Setting<?>> settings = new ArrayList<>();
    protected final MinecraftClient mc = MinecraftClient.getInstance();

    private boolean enabled;
    public int key = 0;
    /** czy pokazywać na liście modułów (ArrayList) */
    public boolean listed = true;
    /** czy da się wyłączyć kliknięciem (np. Theme jest zawsze aktywny) */
    public boolean toggleable = true;

    /** true podczas wczytywania configu – wtedy nie pokazujemy powiadomień */
    public static boolean silent = false;

    protected Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
    }

    protected <S extends Setting<?>> S add(S s) { settings.add(s); return s; }

    public boolean isEnabled() { return enabled; }
    public void toggle() { setEnabled(!enabled); }

    public void setEnabled(boolean e) {
        if (!toggleable && !e) return;
        if (e == enabled) return;
        enabled = e;
        try {
            if (e) onEnable(); else onDisable();
        } catch (Throwable t) {
            ModuleManager.report(this, t);
        }
        if (!silent && toggleable) Notifications.toggle(this);
    }

    // --- hooki -------------------------------------------------------
    public void onEnable() {}
    public void onDisable() {}
    public void onTick() {}
    public void onHud(DrawContext ctx, float delta) {}
    public void onWorld(World3D w) {}
    public void onAttack(LivingEntity target) {}
    public void onKill(LivingEntity victim) {}

    /** tekst obok nazwy na liście modułów, np. tryb */
    public String suffix() { return null; }
}
