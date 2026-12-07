package pl.aurora.client.module;

import net.minecraft.client.option.SimpleOption;

import java.util.function.Function;
import java.util.function.Supplier;

/** Moduł, który po włączeniu zmienia opcję gry, a po wyłączeniu przywraca poprzednią wartość. */
public class OptionModule<T> extends Module {
    private final Function<net.minecraft.client.option.GameOptions, SimpleOption<T>> option;
    private final Supplier<T> value;
    private final boolean reloadWorld;
    private T previous;

    public OptionModule(String name, String desc, Category cat,
                        Function<net.minecraft.client.option.GameOptions, SimpleOption<T>> option,
                        Supplier<T> value, boolean reloadWorld) {
        super(name, desc, cat);
        this.option = option;
        this.value = value;
        this.reloadWorld = reloadWorld;
    }

    @Override public void onEnable() {
        if (mc.options == null) return;
        SimpleOption<T> o = option.apply(mc.options);
        previous = o.getValue();
        o.setValue(value.get());
        if (reloadWorld) reload();
    }

    @Override public void onDisable() {
        if (mc.options == null || previous == null) return;
        option.apply(mc.options).setValue(previous);
        previous = null;
        if (reloadWorld) reload();
    }

    /** ponowne zastosowanie, gdy zmieniła się wartość ustawienia */
    protected void reapply() {
        if (!isEnabled() || mc.options == null) return;
        SimpleOption<T> o = option.apply(mc.options);
        if (!o.getValue().equals(value.get())) { o.setValue(value.get()); if (reloadWorld) reload(); }
    }

    protected void reload() {
        if (mc.worldRenderer != null && mc.world != null) mc.worldRenderer.reload();
    }
}
