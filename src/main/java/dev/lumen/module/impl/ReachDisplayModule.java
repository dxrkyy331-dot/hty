package dev.lumen.module.impl;

import dev.lumen.hud.HudModule;
import dev.lumen.module.Category;
import dev.lumen.setting.NumberSetting;

public final class ReachDisplayModule extends HudModule {
    public final NumberSetting decimals = add(new NumberSetting("Decimals", "Digits after the decimal point", 2, 1, 3, 1));
    private long lastKey = Long.MIN_VALUE;
    private String text = "--";

    public ReachDisplayModule() {
        super("Reach Display", "Distance of your last hit", Category.COMBAT, "ruler", false, 0.5f - 0.035f, 0.61f);
    }

    @Override
    public void render(boolean preview) {
        double r = CombatTracker.lastReach < 0 && preview ? 2.87 : CombatTracker.lastReach;
        int d = decimals.getInt();
        long key = r < 0 ? -1 : Math.round(r * Math.pow(10, d)) * 10 + d;
        if (key != lastKey) {
            lastKey = key;
            text = r < 0 ? "--" : String.format("%." + d + "f m", r);
        }
        labelValue("Reach", text);
    }
}
