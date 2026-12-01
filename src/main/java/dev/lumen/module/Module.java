package dev.lumen.module;

import dev.lumen.notify.NotificationManager;
import dev.lumen.setting.KeybindSetting;
import dev.lumen.setting.Setting;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Module {
    private final String name;
    private final String description;
    private final Category category;
    private final String icon;
    private final boolean defaultEnabled;
    private boolean enabled;
    private final List<Setting<?>> settings = new ArrayList<>();
    private final List<Setting<?>> settingsView = Collections.unmodifiableList(settings);
    public final KeybindSetting keybind = new KeybindSetting("Keybind", "Key that toggles this module", -1);

    /** Lower-case copies used by search, computed once. */
    public final String searchName;
    public final String searchDescription;

    protected Module(String name, String description, Category category, String icon, boolean defaultEnabled) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.icon = icon;
        this.defaultEnabled = defaultEnabled;
        this.enabled = defaultEnabled;
        this.searchName = name.toLowerCase();
        this.searchDescription = description.toLowerCase();
    }

    protected <S extends Setting<?>> S add(S setting) {
        settings.add(setting);
        return setting;
    }

    public String name() { return name; }

    public String description() { return description; }

    public Category category() { return category; }

    public String icon() { return icon; }

    public List<Setting<?>> settings() { return settingsView; }

    public boolean enabled() { return enabled; }

    public void toggle() { setEnabled(!enabled, true); }

    public void setEnabled(boolean value, boolean notify) {
        if (value == enabled) return;
        enabled = value;
        if (value) onEnable();
        else onDisable();
        if (notify) NotificationManager.moduleToggled(this);
    }

    public void resetSettings() {
        for (Setting<?> s : settings) s.reset();
        keybind.reset();
    }

    public boolean defaultEnabled() { return defaultEnabled; }

    protected void onEnable() {}

    protected void onDisable() {}

    public void onTick(MinecraftClient mc) {}
}
