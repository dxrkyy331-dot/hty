package dev.lumen.module.impl;

import dev.lumen.hud.HudModule;
import dev.lumen.module.Category;
import net.minecraft.client.MinecraftClient;

public final class SessionTimerModule extends HudModule {
    private long start;
    private long lastSec = -1;
    private String text = "00:00";

    public SessionTimerModule() {
        super("Session Timer", "Time since you joined the current world", Category.MISC, "timer", false, 0.008f, 0.34f);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.world == null) start = 0;
        else if (start == 0) start = System.currentTimeMillis();
    }

    @Override
    public void render(boolean preview) {
        long elapsed = start == 0 ? (preview ? 754_000L : 0) : System.currentTimeMillis() - start;
        long sec = elapsed / 1000;
        if (sec != lastSec) {
            lastSec = sec;
            long h = sec / 3600, m = (sec / 60) % 60, s = sec % 60;
            text = h > 0 ? String.format("%d:%02d:%02d", h, m, s) : String.format("%02d:%02d", m, s);
        }
        labelValue("Session", text);
    }
}
