package dev.lumen.gui.component;

import dev.lumen.setting.BooleanSetting;
import dev.lumen.setting.ColorSetting;
import dev.lumen.setting.KeybindSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.setting.Setting;
import dev.lumen.setting.TextSetting;

/** Creates the right editor component for a setting. */
public final class Components {
    private Components() {}

    public static Component create(Setting<?> s) {
        if (s instanceof BooleanSetting b) return new ToggleRow(b.name(), b.description(), b::on, b::set, b::visible);
        if (s instanceof NumberSetting n) return new SliderComponent(n);
        if (s instanceof ModeSetting m) return new DropdownComponent(m);
        if (s instanceof ColorSetting c) return new ColorPickerComponent(c);
        if (s instanceof TextSetting t) return new TextInputComponent(t);
        if (s instanceof KeybindSetting k) return new KeybindComponent(k);
        throw new IllegalArgumentException("No component for " + s.getClass().getSimpleName());
    }
}
