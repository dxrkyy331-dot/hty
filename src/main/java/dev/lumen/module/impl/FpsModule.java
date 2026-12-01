package dev.lumen.module.impl;

import dev.lumen.hud.HudModule;
import dev.lumen.module.Category;
import net.minecraft.client.MinecraftClient;

public final class FpsModule extends HudModule {
    private int last = -1;
    private String text = "0";

    public FpsModule() {
        super("FPS", "Shows your current frames per second", Category.MISC, "chart", true, 0.008f, 0.06f);
    }

    @Override
    public void render(boolean preview) {
        int fps = MinecraftClient.getInstance().getCurrentFps();
        if (fps != last) {
            last = fps;
            text = Integer.toString(fps);
        }
        labelValue("FPS", text);
    }
}
