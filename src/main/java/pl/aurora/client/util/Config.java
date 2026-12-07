package pl.aurora.client.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import pl.aurora.client.gui.ClickGuiScreen;
import pl.aurora.client.module.HudModule;
import pl.aurora.client.module.Module;
import pl.aurora.client.module.ModuleManager;
import pl.aurora.client.setting.Setting;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Zapis/odczyt ustawień do config/auroraclient.json */
public final class Config {
    private Config() {}

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static boolean loaded;

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("auroraclient.json"); }

    public static void load() {
        loaded = true;
        Module.silent = true;
        try {
            if (!Files.exists(file())) {
                ModuleManager.enableDefaults();
                return;
            }
            JsonObject root = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), JsonObject.class);
            JsonObject mods = root.getAsJsonObject("modules");
            for (Module m : ModuleManager.MODULES) {
                if (mods == null || !mods.has(m.name)) continue;
                JsonObject o = mods.getAsJsonObject(m.name);
                try {
                    if (o.has("settings")) {
                        JsonObject s = o.getAsJsonObject("settings");
                        for (Setting<?> st : m.settings) if (s.has(st.name)) { try { st.load(s.get(st.name)); } catch (Exception ignored) {} }
                    }
                    if (o.has("key")) m.key = o.get("key").getAsInt();
                    if (m instanceof HudModule h && o.has("x")) { h.x = o.get("x").getAsFloat(); h.y = o.get("y").getAsFloat(); }
                    if (o.has("enabled")) m.setEnabled(o.get("enabled").getAsBoolean());
                } catch (Exception e) {
                    System.err.println("[Aurora] Błąd configu modułu " + m.name + ": " + e);
                }
            }
            if (root.has("gui")) ClickGuiScreen.loadState(root.getAsJsonObject("gui"));
        } catch (Exception e) {
            System.err.println("[Aurora] Nie udało się wczytać configu: " + e);
        } finally {
            Module.silent = false;
        }
    }

    public static void save() {
        if (!loaded) return;
        try {
            JsonObject root = new JsonObject();
            JsonObject mods = new JsonObject();
            for (Module m : ModuleManager.MODULES) {
                JsonObject o = new JsonObject();
                o.addProperty("enabled", m.isEnabled());
                o.addProperty("key", m.key);
                if (m instanceof HudModule h) { o.addProperty("x", h.x); o.addProperty("y", h.y); }
                JsonObject s = new JsonObject();
                for (Setting<?> st : m.settings) s.add(st.name, st.save());
                o.add("settings", s);
                mods.add(m.name, o);
            }
            root.add("modules", mods);
            JsonElement gui = ClickGuiScreen.saveState();
            root.add("gui", gui);
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[Aurora] Nie udało się zapisać configu: " + e);
        }
    }
}
