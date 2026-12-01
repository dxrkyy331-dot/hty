package dev.lumen.module.impl;

import dev.lumen.hud.HudModule;
import dev.lumen.module.Category;
import dev.lumen.render.CustomRenderer;
import dev.lumen.setting.BooleanSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.world.World;

public final class CoordinatesModule extends HudModule {
    public final BooleanSetting netherCoords = add(new BooleanSetting("Dimension Coords", "Show the matching Overworld/Nether position", true));
    private int lx = Integer.MIN_VALUE, ly, lz;
    private boolean lastNether;
    private String x = "0", y = "64", z = "0", other = "";

    public CoordinatesModule() {
        super("Coordinates", "Shows your XYZ position", Category.PLAYER, "pin", true, 0.008f, 0.105f);
    }

    @Override
    public void render(boolean preview) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        int px = p == null ? 128 : (int) Math.floor(p.getX());
        int py = p == null ? 64 : (int) Math.floor(p.getY());
        int pz = p == null ? -256 : (int) Math.floor(p.getZ());
        boolean nether = mc.world != null && mc.world.getRegistryKey() == World.NETHER;
        if (px != lx || py != ly || pz != lz || nether != lastNether) {
            lx = px; ly = py; lz = pz; lastNether = nether;
            x = Integer.toString(px);
            y = Integer.toString(py);
            z = Integer.toString(pz);
            other = nether ? "Overworld " + (px * 8) + ", " + (pz * 8) : "Nether " + (px / 8) + ", " + (pz / 8);
        }
        float size = 8.5f, pad = 6, row = 11;
        boolean showOther = netherCoords.on();
        float w1 = Math.max(CustomRenderer.width(x, size, false), Math.max(CustomRenderer.width(y, size, false), CustomRenderer.width(z, size, false)));
        float w = pad + 10 + w1 + pad;
        if (showOther) w = Math.max(w, pad + CustomRenderer.width(other, 7f, false) + pad);
        float h = pad + row * 3 + (showOther ? 10 : 0) + pad - 3;
        w = Math.max(w, 64);
        panel(w, h);
        float ty = pad;
        CustomRenderer.text("X", pad, ty, labelColor(), size, true);
        CustomRenderer.text(x, pad + 10, ty, valueColor(), size, false);
        CustomRenderer.text("Y", pad, ty + row, labelColor(), size, true);
        CustomRenderer.text(y, pad + 10, ty + row, valueColor(), size, false);
        CustomRenderer.text("Z", pad, ty + row * 2, labelColor(), size, true);
        CustomRenderer.text(z, pad + 10, ty + row * 2, valueColor(), size, false);
        if (showOther) CustomRenderer.text(other, pad, ty + row * 3 + 1, dev.lumen.util.ColorUtil.mulAlpha(valueColor(), 0.6f), 7f, false);
        width = w;
        height = h;
    }
}
