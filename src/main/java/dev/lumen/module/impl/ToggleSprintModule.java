package dev.lumen.module.impl;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import net.minecraft.client.MinecraftClient;

/** Keeps the sprint key held so you sprint whenever you walk forward. */
public final class ToggleSprintModule extends Module {
    public ToggleSprintModule() {
        super("Toggle Sprint", "Automatically sprint whenever you walk forward", Category.MOVEMENT, "movement", false);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player != null) mc.options.sprintKey.setPressed(true);
    }

    @Override
    protected void onDisable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options != null) mc.options.sprintKey.setPressed(false);
    }
}
