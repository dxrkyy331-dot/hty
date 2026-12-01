package dev.lumen.module.impl;

import dev.lumen.hud.HudModule;
import dev.lumen.module.Category;

public final class ComboCounterModule extends HudModule {
    private int last = -1;
    private String text = "0 hits";

    public ComboCounterModule() {
        super("Combo Counter", "Counts consecutive hits without taking damage", Category.COMBAT, "flame", false, 0.5f - 0.035f, 0.56f);
    }

    @Override
    public void render(boolean preview) {
        int c = preview && CombatTracker.combo == 0 ? 3 : CombatTracker.combo;
        if (c != last) {
            last = c;
            text = c + (c == 1 ? " hit" : " hits");
        }
        labelValue("Combo", text);
    }
}
