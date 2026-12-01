package dev.lumen.module.impl;

import dev.lumen.hud.HudModule;
import dev.lumen.module.Category;
import dev.lumen.setting.ModeSetting;
import net.minecraft.client.MinecraftClient;

public final class SpeedModule extends HudModule {
    public final ModeSetting unit = add(new ModeSetting("Unit", "Speed unit", "Blocks/s", "Blocks/s", "km/h"));
    private double prevX, prevZ, speed;
    private boolean has;
    private int lastShown = -1;
    private String unitShown = "";
    private String text = "0.00";

    public SpeedModule() {
        super("Speed", "Shows your horizontal movement speed", Category.MOVEMENT, "speed", false, 0.008f, 0.24f);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null) {
            has = false;
            return;
        }
        double x = mc.player.getX(), z = mc.player.getZ();
        if (has) {
            double dx = x - prevX, dz = z - prevZ;
            double bps = Math.sqrt(dx * dx + dz * dz) * 20.0;
            speed = speed + (bps - speed) * 0.5;
        }
        prevX = x;
        prevZ = z;
        has = true;
    }

    @Override
    public void render(boolean preview) {
        boolean kmh = unit.is("km/h");
        double v = kmh ? speed * 3.6 : speed;
        int key = (int) Math.round(v * 100);
        if (key != lastShown || !unitShown.equals(unit.get())) {
            lastShown = key;
            unitShown = unit.get();
            text = String.format("%.2f %s", v, kmh ? "km/h" : "b/s");
        }
        labelValue("Speed", text);
    }
}
