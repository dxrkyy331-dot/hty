package dev.lumen.module.impl;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.BooleanSetting;
import dev.lumen.setting.NumberSetting;

/** Controls the toast notifications shown when modules change. */
public final class NotificationsModule extends Module {
    public final NumberSetting duration = add(new NumberSetting("Duration", "How long toasts stay on screen", 1.0, 0.5, 3.0, 0.1, "x"));
    public final BooleanSetting inGame = add(new BooleanSetting("Show In Game", "Display toasts while playing, not only in menus", true));

    public NotificationsModule() {
        super("Notifications", "Animated toasts when modules are toggled", Category.VISUALS, "bell", true);
    }

    public float durationMultiplier() { return duration.getFloat(); }
}
