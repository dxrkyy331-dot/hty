package dev.lumen.gui.component;

import dev.lumen.anim.Animation;
import dev.lumen.anim.AnimationManager;
import dev.lumen.gui.UI;
import dev.lumen.render.CustomRenderer;
import dev.lumen.render.IconManager;
import dev.lumen.setting.KeybindSetting;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;
import org.lwjgl.glfw.GLFW;

/** Click, then press a key. Escape cancels, Backspace/Delete unbinds. */
public final class KeybindComponent extends SettingComponent<KeybindSetting> implements UI.KeyCapture {
    private final Animation listen = new Animation(0f, 16f);
    private final Animation chipW = new Animation(40f, 18f);
    private float cx, cy, cw, ch = 18;

    public KeybindComponent(KeybindSetting s) {
        super(s);
    }

    public boolean listening() { return UI.keyCapture == this; }

    @Override
    public float render(float x, float y, float w, float mx, float my) {
        float rh = 22;
        bounds(x, y, w, rh);
        float hv = hover.animate(hovered(mx, my));
        label(x, y, rh, mx, my, hv);
        boolean l = listening();
        float la = listen.animate(l);
        String text = l ? "Press a key…" : setting.display();
        float size = 8f;
        float target = Math.max(44, CustomRenderer.width(text, size, true) + 30);
        cw = chipW.animate(target);
        cx = x + w - cw;
        cy = y + (rh - ch) / 2;
        float r = Math.min(ThemeManager.radius() * 0.6f, 6);
        float pulse = l ? (float) (Math.sin(AnimationManager.time() * 6) * 0.5 + 0.5) : 0;
        CustomRenderer.round(cx, cy, cw, ch, r, ColorUtil.lerp(ThemeManager.overlay(0.05f + 0.03f * hv), ColorUtil.withAlpha(ThemeManager.accent(), 0.14f), la));
        CustomRenderer.border(cx, cy, cw, ch, r, 0.8f, ColorUtil.lerp(ThemeManager.border(), ColorUtil.withAlpha(ThemeManager.accent(), 0.5f + 0.5f * pulse), la));
        IconManager.draw("keyboard", cx + 6, cy + (ch - 10) / 2, 10, ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.accent(), la));
        int tc = setting.bound() || l ? ThemeManager.text() : ThemeManager.textDim();
        CustomRenderer.text(text, cx + 21, CustomRenderer.centerY(cy, ch, size), tc, size, true);
        return rh;
    }

    @Override
    public boolean mouseClicked(float mx, float my, int button) {
        if (hovered(mx, my)) {
            if (button == 1) {
                setting.set(-1);
                if (listening()) UI.keyCapture = null;
            } else {
                UI.keyCapture = listening() ? null : this;
            }
            return true;
        }
        if (listening()) UI.keyCapture = null;
        return false;
    }

    @Override
    public boolean capture(int key) {
        if (key == GLFW.GLFW_KEY_ESCAPE) return true;
        if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) setting.set(-1);
        else setting.set(key);
        return true;
    }
}
