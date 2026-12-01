package dev.lumen.hud;

import dev.lumen.module.ModuleManager;
import dev.lumen.notify.NotificationManager;
import dev.lumen.module.impl.NotificationsModule;
import dev.lumen.render.CustomRenderer;
import dev.lumen.render.FontManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

/** Draws enabled HUD modules and in-game notifications. */
public final class HudManager {
    private HudManager() {}

    /** Hook for Fabric's HudRenderCallback. */
    public static void renderInGame(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden) return;
        if (mc.currentScreen instanceof HudEditorScreen) return; // the editor draws its own preview
        boolean ownScreen = mc.currentScreen instanceof dev.lumen.gui.ClickGuiScreen;
        if (!ownScreen) {
            dev.lumen.anim.AnimationManager.frame();
            dev.lumen.theme.ThemeManager.update();
        }
        float sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        CustomRenderer.begin(ctx);
        if (!mc.getDebugHud().shouldShowDebugHud()) {
            for (HudModule m : ModuleManager.hud()) {
                if (m.enabled()) renderModule(m, sw, sh, false);
            }
        }
        NotificationsModule n = ModuleManager.get(NotificationsModule.class);
        if (!ownScreen && (n == null || n.inGame.on())) NotificationManager.render(sw, sh);
        CustomRenderer.end();
    }

    /** Draws one element at its stored position. CustomRenderer must be active. */
    public static void renderModule(HudModule m, float sw, float sh, boolean preview) {
        float x = m.screenX(sw), y = m.screenY(sh), s = m.scale.getFloat();
        MatrixStack ms = CustomRenderer.matrices();
        ms.push();
        ms.translate(x, y, 0f);
        ms.scale(s, s, 1f);
        CustomRenderer.setTransform(x, y, s);
        FontManager.setOverride(m.fontFamily());
        try {
            m.render(preview);
        } finally {
            FontManager.setOverride(null);
            CustomRenderer.flushAll();
            ms.pop();
            CustomRenderer.setTransform(0, 0, 1f);
        }
    }

    public static void resetPositions() {
        for (HudModule m : ModuleManager.hud()) {
            m.resetPosition();
            m.scale.reset();
        }
    }
}
