package dev.lumen.module.impl;

import dev.lumen.anim.Animation;
import dev.lumen.hud.HudModule;
import dev.lumen.module.Category;
import dev.lumen.render.CustomRenderer;
import dev.lumen.setting.BooleanSetting;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;

public final class KeystrokesModule extends HudModule {
    public final BooleanSetting showMouse = add(new BooleanSetting("Mouse Buttons", "Show LMB / RMB with CPS", true));
    public final BooleanSetting showSpace = add(new BooleanSetting("Space Bar", "Show the jump key", true));

    private final Animation[] press = new Animation[7];
    private final long[] lmbClicks = new long[40];
    private final long[] rmbClicks = new long[40];
    private int lmbHead, rmbHead;
    private boolean lmbWas, rmbWas;
    private int lastL = -1, lastR = -1;
    private String lText = "0 CPS", rText = "0 CPS";

    public KeystrokesModule() {
        super("Keystrokes", "Shows movement keys and clicks per second", Category.VISUALS, "keyboard", false, 0.008f, 0.62f);
        for (int i = 0; i < press.length; i++) press[i] = new Animation(0f, 22f);
        background.set(false);
    }

    @Override
    public void render(boolean preview) {
        GameOptions o = MinecraftClient.getInstance().options;
        float k = 22, g = 2;
        float w = k * 3 + g * 2;
        key(o.forwardKey, "W", k + g, 0, k, k, 0);
        key(o.leftKey, "A", 0, k + g, k, k, 1);
        key(o.backKey, "S", k + g, k + g, k, k, 2);
        key(o.rightKey, "D", (k + g) * 2, k + g, k, k, 3);
        float y = (k + g) * 2;
        if (showMouse.on()) {
            long now = System.currentTimeMillis();
            boolean l = o.attackKey.isPressed(), r = o.useKey.isPressed();
            if (l && !lmbWas) { lmbClicks[lmbHead] = now; lmbHead = (lmbHead + 1) % lmbClicks.length; }
            if (r && !rmbWas) { rmbClicks[rmbHead] = now; rmbHead = (rmbHead + 1) % rmbClicks.length; }
            lmbWas = l;
            rmbWas = r;
            int lc = count(lmbClicks, now), rc = count(rmbClicks, now);
            if (lc != lastL) { lastL = lc; lText = lc + " CPS"; }
            if (rc != lastR) { lastR = rc; rText = rc + " CPS"; }
            float mw = (w - g) / 2f;
            mouse(o.attackKey, "LMB", lText, 0, y, mw, k, 4);
            mouse(o.useKey, "RMB", rText, mw + g, y, mw, k, 5);
            y += k + g;
        }
        if (showSpace.on()) {
            float a = press[6].animate(o.jumpKey.isPressed());
            box(0, y, w, 13, a);
            float bw = 24;
            CustomRenderer.round(w / 2 - bw / 2, y + 5.5f, bw, 2, 1, ColorUtil.lerp(valueColor(), ThemeManager.onAccent(), a));
            y += 13;
        }
        width = w;
        height = y;
    }

    private int count(long[] clicks, long now) {
        int n = 0;
        for (long c : clicks) if (now - c <= 1000) n++;
        return n;
    }

    private void box(float x, float y, float w, float h, float a) {
        float r = Math.min(radius(), 5f);
        int idle = ColorUtil.mulAlpha(ThemeManager.panel(), backgroundOpacity.getFloat());
        CustomRenderer.round(x, y, w, h, r, idle);
        if (a > 0.01f) CustomRenderer.roundV(x, y, w, h, r, ColorUtil.mulAlpha(ThemeManager.accent(), a), ColorUtil.mulAlpha(ThemeManager.accent2(), a));
        CustomRenderer.border(x, y, w, h, r, 0.8f, ColorUtil.mulAlpha(ThemeManager.border(), 0.8f));
    }

    private void key(KeyBinding kb, String label, float x, float y, float w, float h, int idx) {
        float a = press[idx].animate(kb.isPressed());
        CustomRenderer.pushScale(x + w / 2, y + h / 2, 1f - a * 0.06f);
        box(x, y, w, h, a);
        int c = ColorUtil.lerp(valueColor(), ThemeManager.onAccent(), a);
        CustomRenderer.textCentered(label, x + w / 2, CustomRenderer.centerY(y, h, 9f), c, 9f, true);
        CustomRenderer.pop();
    }

    private void mouse(KeyBinding kb, String label, String cps, float x, float y, float w, float h, int idx) {
        float a = press[idx].animate(kb.isPressed());
        CustomRenderer.pushScale(x + w / 2, y + h / 2, 1f - a * 0.05f);
        box(x, y, w, h, a);
        int c = ColorUtil.lerp(valueColor(), ThemeManager.onAccent(), a);
        CustomRenderer.textCentered(label, x + w / 2, y + 4, c, 8f, true);
        CustomRenderer.textCentered(cps, x + w / 2, y + 13.5f, ColorUtil.mulAlpha(c, 0.7f), 6f, false);
        CustomRenderer.pop();
    }
}
