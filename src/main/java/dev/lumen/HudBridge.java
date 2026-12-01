package dev.lumen;

import dev.lumen.hud.HudEditorScreen;
import net.minecraft.client.MinecraftClient;

/** Small indirection so GUI code can open the HUD editor without a dependency cycle on the screen classes. */
public final class HudBridge {
    private HudBridge() {}

    public static void openHudEditor() {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.setScreen(new HudEditorScreen(LumenClient.clickGui()));
    }
}
