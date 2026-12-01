package dev.lumen.module.impl;

import dev.lumen.hud.HudModule;
import dev.lumen.module.Category;
import dev.lumen.render.CustomRenderer;
import dev.lumen.theme.ThemeManager;
import dev.lumen.anim.Animation;

public final class MemoryModule extends HudModule {
    private long lastCheck;
    private long used, max = 1;
    private String text = "";
    private final Animation bar = new Animation(0f, 6f);

    public MemoryModule() {
        super("Memory", "Shows Java heap usage", Category.MISC, "chip", false, 0.008f, 0.29f);
    }

    @Override
    public void render(boolean preview) {
        long now = System.currentTimeMillis();
        if (now - lastCheck > 500 || text.isEmpty()) {
            lastCheck = now;
            Runtime rt = Runtime.getRuntime();
            max = Math.max(1, rt.maxMemory());
            used = rt.totalMemory() - rt.freeMemory();
            text = (used >> 20) + " / " + (max >> 20) + " MB";
        }
        float size = 8.5f, pad = 6;
        float w = pad + CustomRenderer.width("RAM", size, true) + 4 + CustomRenderer.width(text, size, false) + pad;
        w = Math.max(w, 90);
        float h = 21;
        panel(w, h);
        CustomRenderer.text("RAM", pad, 4.5f, labelColor(), size, true);
        CustomRenderer.text(text, pad + CustomRenderer.width("RAM", size, true) + 4, 4.5f, valueColor(), size, false);
        float f = bar.animate((float) used / max);
        CustomRenderer.round(pad, h - 6, w - pad * 2, 2, 1, ThemeManager.overlay(0.1f));
        CustomRenderer.roundH(pad, h - 6, (w - pad * 2) * f, 2, 1, ThemeManager.accent(), ThemeManager.accent2());
        width = w;
        height = h;
    }
}
