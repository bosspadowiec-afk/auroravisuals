package pl.aurora.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Ustawienie modułu. Typy: Bool, Num, Hue (suwak koloru), Mode (lista trybów). */
public abstract class Setting<T> {
    public final String name;
    protected T value;
    public BooleanSupplier visible = () -> true;

    protected Setting(String name, T def) {
        this.name = name;
        this.value = def;
    }

    public T get() { return value; }
    public void set(T v) { value = v; }

    public Setting<T> visibleIf(BooleanSupplier s) { this.visible = s; return this; }

    public abstract JsonElement save();
    public abstract void load(JsonElement e);

    // ---------------------------------------------------------------

    public static class Bool extends Setting<Boolean> {
        public Bool(String name, boolean def) { super(name, def); }
        public boolean on() { return value; }
        public void toggle() { value = !value; }
        @Override public JsonElement save() { return new JsonPrimitive(value); }
        @Override public void load(JsonElement e) { value = e.getAsBoolean(); }
    }

    public static class Num extends Setting<Double> {
        public final double min, max, step;
        public Num(String name, double def, double min, double max, double step) {
            super(name, def);
            this.min = min; this.max = max; this.step = step;
        }
        public float f() { return value.floatValue(); }
        public int i() { return (int) Math.round(value); }
        @Override public void set(Double v) {
            double c = Math.max(min, Math.min(max, v));
            if (step > 0) c = Math.round(c / step) * step;
            value = Math.max(min, Math.min(max, c));
        }
        public String display() {
            return step >= 1 ? String.valueOf(i()) : String.format(java.util.Locale.ROOT, "%.2f", value);
        }
        @Override public JsonElement save() { return new JsonPrimitive(value); }
        @Override public void load(JsonElement e) { set(e.getAsDouble()); }
    }

    /** Suwak odcienia 0-360 (rysowany jako tęcza w GUI). */
    public static class Hue extends Num {
        public Hue(String name, double def) { super(name, def, 0, 360, 1); }
    }

    public static class Mode extends Setting<String> {
        public final List<String> modes;
        public Mode(String name, String def, String... modes) {
            super(name, def);
            this.modes = Arrays.asList(modes);
        }
        public boolean is(String s) { return value.equals(s); }
        public void next() { value = modes.get((modes.indexOf(value) + 1) % modes.size()); }
        public void prev() { value = modes.get((modes.indexOf(value) - 1 + modes.size()) % modes.size()); }
        @Override public JsonElement save() { return new JsonPrimitive(value); }
        @Override public void load(JsonElement e) { String s = e.getAsString(); if (modes.contains(s)) value = s; }
    }
}
