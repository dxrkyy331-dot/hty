package dev.lumen.module.impl;

import dev.lumen.hud.HudModule;
import dev.lumen.module.Category;
import dev.lumen.setting.BooleanSetting;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class ClockModule extends HudModule {
    private static final DateTimeFormatter H24 = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter H24S = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter H12 = DateTimeFormatter.ofPattern("h:mm a");
    private static final DateTimeFormatter H12S = DateTimeFormatter.ofPattern("h:mm:ss a");
    public final BooleanSetting twelveHour = add(new BooleanSetting("12-Hour", "Use AM/PM time", false));
    public final BooleanSetting seconds = add(new BooleanSetting("Seconds", "Show seconds", false));
    private long lastSecond = -1;
    private boolean last12, lastSec;
    private String text = "";

    public ClockModule() {
        super("Clock", "Shows your real-world time", Category.WORLD, "clock", false, 0.992f, 0.93f);
    }

    @Override
    public void render(boolean preview) {
        long sec = System.currentTimeMillis() / 1000L;
        if (sec != lastSecond || last12 != twelveHour.on() || lastSec != seconds.on()) {
            lastSecond = sec;
            last12 = twelveHour.on();
            lastSec = seconds.on();
            DateTimeFormatter f = last12 ? (lastSec ? H12S : H12) : (lastSec ? H24S : H24);
            text = LocalTime.now().format(f);
        }
        labelValue("Time", text);
    }
}
