package dev.lumen.module.impl;

import dev.lumen.hud.HudModule;
import dev.lumen.module.Category;
import dev.lumen.render.CustomRenderer;
import dev.lumen.render.IconManager;
import dev.lumen.setting.BooleanSetting;
import dev.lumen.setting.TextSetting;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.MinecraftClient;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class WatermarkModule extends HudModule {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    public final TextSetting title = add(new TextSetting("Title", "Text shown in the watermark", "Lumen", 24));
    public final BooleanSetting showFps = add(new BooleanSetting("Show FPS", "Append the frame rate", true));
    public final BooleanSetting showTime = add(new BooleanSetting("Show Time", "Append the real-world time", true));
    private int lastFps = -1;
    private String fps = "";
    private long lastMinute = -1;
    private String time = "";

    public WatermarkModule() {
        super("Watermark", "Client logo with FPS and time", Category.VISUALS, "star", true, 0.008f, 0.012f);
    }

    @Override
    public void render(boolean preview) {
        int f = MinecraftClient.getInstance().getCurrentFps();
        if (f != lastFps) {
            lastFps = f;
            fps = f + " fps";
        }
        long minute = System.currentTimeMillis() / 60000L;
        if (minute != lastMinute) {
            lastMinute = minute;
            time = LocalTime.now().format(TIME);
        }
        float size = 9f, small = 8f, pad = 6, h = 20;
        String name = title.get().isEmpty() ? "Lumen" : title.get();
        float nameW = CustomRenderer.width(name, size, true);
        float w = pad + 12 + 5 + nameW + pad;
        float fpsW = showFps.on() ? CustomRenderer.width(fps, small, false) : 0;
        float timeW = showTime.on() ? CustomRenderer.width(time, small, false) : 0;
        if (showFps.on()) w += 9 + fpsW;
        if (showTime.on()) w += 9 + timeW;
        panel(w, h);
        int a1 = ThemeManager.accent(), a2 = ThemeManager.accent2();
        CustomRenderer.round4(pad, 4, 12, 12, 4, a1, ColorUtil.lerp(a1, a2, 0.5f), a2, ColorUtil.lerp(a1, a2, 0.5f));
        IconManager.draw("logo", pad + 2, 6, 8, ThemeManager.onAccent());
        float x = pad + 12 + 5;
        float ty = CustomRenderer.centerY(0, h, size);
        CustomRenderer.text(name, x, ty, valueColor(), size, true);
        x += nameW;
        float sty = CustomRenderer.centerY(0, h, small);
        int dim = ColorUtil.mulAlpha(valueColor(), 0.62f);
        if (showFps.on()) {
            CustomRenderer.rect(x + 4, 6, 0.8f, h - 12, ThemeManager.overlay(0.18f));
            CustomRenderer.text(fps, x + 9, sty, dim, small, false);
            x += 9 + fpsW;
        }
        if (showTime.on()) {
            CustomRenderer.rect(x + 4, 6, 0.8f, h - 12, ThemeManager.overlay(0.18f));
            CustomRenderer.text(time, x + 9, sty, dim, small, false);
        }
        width = w;
        height = h;
    }
}
