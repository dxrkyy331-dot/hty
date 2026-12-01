package dev.lumen.module;

public enum Category {
    COMBAT("Combat", "combat", "Combat information and PvP overlays"),
    VISUALS("Visuals", "visuals", "Interface and on-screen visuals"),
    MOVEMENT("Movement", "movement", "Movement helpers and readouts"),
    PLAYER("Player", "player", "Status of your character"),
    WORLD("World", "world", "Time and world information"),
    MISC("Misc", "misc", "Performance and utilities"),
    SETTINGS("Settings", "settings", "Appearance, themes and configuration");

    public final String displayName;
    public final String icon;
    public final String subtitle;
    public final String searchKey;

    Category(String displayName, String icon, String subtitle) {
        this.displayName = displayName;
        this.icon = icon;
        this.subtitle = subtitle;
        this.searchKey = displayName.toLowerCase();
    }
}
