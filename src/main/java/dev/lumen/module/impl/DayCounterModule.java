package dev.lumen.module.impl;

import dev.lumen.hud.HudModule;
import dev.lumen.module.Category;
import dev.lumen.setting.BooleanSetting;
import net.minecraft.client.MinecraftClient;

public final class DayCounterModule extends HudModule {
    public final BooleanSetting gameTime = add(new BooleanSetting("Game Time", "Also show the in-game clock", true));
    private long lastKey = Long.MIN_VALUE;
    private String text = "";

    public DayCounterModule() {
        super("Day Counter", "Shows the current in-game day", Category.WORLD, "calendar", false, 0.992f, 0.875f);
    }

    @Override
    public void render(boolean preview) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long time = mc.world == null ? 6000L * 5 : mc.world.getTimeOfDay();
        long day = time / 24000L + 1;
        long tod = Math.floorMod(time, 24000L);
        int hours = (int) ((tod / 1000L + 6) % 24);
        int minutes = (int) ((tod % 1000L) * 60 / 1000L);
        long key = day * 10000 + hours * 100 + minutes + (gameTime.on() ? 1_000_000_000L : 0);
        if (key != lastKey) {
            lastKey = key;
            text = gameTime.on() ? String.format("%d  ·  %02d:%02d", day, hours, minutes) : Long.toString(day);
        }
        labelValue("Day", text);
    }
}
