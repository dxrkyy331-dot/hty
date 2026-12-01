package dev.lumen.module.impl;

import dev.lumen.hud.HudModule;
import dev.lumen.module.Category;
import dev.lumen.render.CustomRenderer;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.MinecraftClient;

/** A scrolling compass strip. */
public final class DirectionModule extends HudModule {
    private static final String[] LABELS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
    private int lastDeg = Integer.MIN_VALUE;
    private String degText = "0";

    public DirectionModule() {
        super("Direction", "Compass strip showing where you are facing", Category.MOVEMENT, "compass", false, 0.5f - 0.08f, 0.012f);
    }

    @Override
    public void render(boolean preview) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float yaw = mc.player == null ? 180f : mc.player.getYaw();
        yaw = ((yaw % 360f) + 360f) % 360f; // 0 = south, 90 = west, 180 = north
        float w = 150, h = 22;
        panel(w, h);
        float center = w / 2f;
        float pxPerDeg = 1.4f;
        CustomRenderer.pushClip(2, 0, w - 4, h);
        for (int i = 0; i < 360; i += 15) {
            float d = i - yaw;
            if (d > 180) d -= 360;
            if (d < -180) d += 360;
            float x = center + d * pxPerDeg;
            if (x < -10 || x > w + 10) continue;
            float fade = 1f - Math.min(1f, Math.abs(d) * pxPerDeg / (w / 2f));
            if (i % 45 == 0) {
                String label = LABELS[i / 45];
                boolean cardinal = label.length() == 1;
                int c = ColorUtil.mulAlpha(cardinal ? valueColor() : ColorUtil.mulAlpha(valueColor(), 0.7f), fade);
                CustomRenderer.textCentered(label, x, 4, c, cardinal ? 8.5f : 7f, cardinal);
            } else {
                CustomRenderer.rect(x - 0.4f, 6, 0.8f, 4, ColorUtil.mulAlpha(valueColor(), 0.35f * fade));
            }
        }
        CustomRenderer.popClip();
        CustomRenderer.triangle(center - 3, h, center + 3, h, center, h - 4, ThemeManager.accent());
        int deg = Math.round(((yaw + 180f) % 360f));
        if (deg != lastDeg) {
            lastDeg = deg;
            degText = deg + "°";
        }
        CustomRenderer.textCentered(degText, center, 13.5f, ColorUtil.mulAlpha(valueColor(), 0.6f), 6.5f, false);
        width = w;
        height = h;
    }
}
