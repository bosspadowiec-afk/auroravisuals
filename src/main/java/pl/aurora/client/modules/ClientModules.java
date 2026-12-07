package pl.aurora.client.modules;

import pl.aurora.client.module.Category;
import pl.aurora.client.module.Module;
import pl.aurora.client.module.ModuleManager;
import pl.aurora.client.setting.Setting;
import pl.aurora.client.util.Colors;

/** 4 moduły klienta: GUI, motyw kolorów, powiadomienia, tytuł okna. */
public final class ClientModules {
    private ClientModules() {}

    public static void register() {
        ModuleManager.add(new ClickGui());
        ModuleManager.add(new Theme());
        ModuleManager.add(new NotificationsModule());
        ModuleManager.add(new WindowTitle());
    }

    public static class ClickGui extends Module {
        public final Setting.Bool blurBg = add(new Setting.Bool("Animowane tło", false));
        public final Setting.Num dim = add(new Setting.Num("Przyciemnienie", 120, 0, 220, 5));
        public final Setting.Bool descriptions = add(new Setting.Bool("Opisy", true));
        public ClickGui() {
            super("ClickGUI", "Ustawienia GUI (otwierasz klawiszem P)", Category.CLIENT);
            this.toggleable = false;
            this.listed = false;
        }
    }

    public static class Theme extends Module {
        public final Setting.Mode mode = add(new Setting.Mode("Motyw", "Zorza", "Zorza", "Ocean", "Zachód", "Neon", "Krwisty", "Miętowy", "Tęcza", "Własny"));
        public final Setting.Num speed = add(new Setting.Num("Prędkość", 1.0, 0.1, 4.0, 0.1));
        public final Setting.Hue hue1 = add(new Setting.Hue("Kolor 1", 150));
        public final Setting.Hue hue2 = add(new Setting.Hue("Kolor 2", 270));
        public Theme() {
            super("Theme", "Kolory całego klienta", Category.CLIENT);
            this.toggleable = false;
            this.listed = false;
            hue1.visibleIf(() -> mode.is("Własny"));
            hue2.visibleIf(() -> mode.is("Własny"));
        }
        @Override public String suffix() { return mode.get(); }

        public int[] pair() {
            return switch (mode.get()) {
                case "Ocean" -> new int[]{0xFF00C6FF, 0xFF0059FF};
                case "Zachód" -> new int[]{0xFFFF7E5F, 0xFFFFC371};
                case "Neon" -> new int[]{0xFFFF2BD6, 0xFF2BF0FF};
                case "Krwisty" -> new int[]{0xFFFF1E3C, 0xFFFF7A59};
                case "Miętowy" -> new int[]{0xFF7CFFCB, 0xFF2EC4B6};
                case "Własny" -> new int[]{Colors.hsv(hue1.f() / 360f, 0.7f, 1f, 255), Colors.hsv(hue2.f() / 360f, 0.7f, 1f, 255)};
                case "Tęcza" -> new int[]{Colors.rainbow(0, speed.f()), Colors.rainbow(8, speed.f())};
                default -> new int[]{0xFF3BFFB0, 0xFFA45CFF};
            };
        }
    }

    public static class NotificationsModule extends Module {
        public final Setting.Bool toggles = add(new Setting.Bool("Przy przełączaniu", true));
        public NotificationsModule() { super("Notifications", "Powiadomienia w rogu ekranu", Category.CLIENT); this.listed = false; }
    }

    public static class WindowTitle extends Module {
        private int timer;
        public WindowTitle() { super("WindowTitle", "Tytuł okna: Aurora Client", Category.CLIENT); this.listed = false; }
        @Override public void onTick() {
            if (++timer % 40 != 0) return;
            String where = mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address : mc.world != null ? "Singleplayer" : "Menu";
            mc.getWindow().setTitle("Aurora Client 1.21.4 | " + where);
        }
        @Override public void onDisable() { mc.updateWindowTitle(); }
    }
}
