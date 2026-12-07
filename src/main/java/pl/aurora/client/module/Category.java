package pl.aurora.client.module;

public enum Category {
    HUD("HUD", "▣"),
    RENDER("Wizualne", "✦"),
    WORLD("Świat", "☀"),
    EFFECTS("Efekty", "✸"),
    OPTIMIZATION("Optymalizacja", "⚡"),
    CLIENT("Klient", "⚙");

    public final String title, icon;
    Category(String title, String icon) { this.title = title; this.icon = icon; }
}
