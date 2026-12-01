package dev.lumen.gui.component;

import dev.lumen.anim.Animation;
import dev.lumen.gui.UI;
import dev.lumen.render.CustomRenderer;
import dev.lumen.setting.NumberSetting;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;

public final class SliderComponent extends SettingComponent<NumberSetting> {
    private boolean dragging;
    private final Animation fill;
    private final Animation knob = new Animation(0f, 18f);
    private float trackX, trackW;

    public SliderComponent(NumberSetting s) {
        super(s);
        fill = new Animation(s.fraction(), 20f);
    }

    @Override
    public float render(float x, float y, float w, float mx, float my) {
        float rh = 30;
        bounds(x, y, w, rh);
        float hv = hover.animate(hovered(mx, my) || dragging);
        label(x, y, 16, mx, my, hv);
        String v = setting.display();
        CustomRenderer.textRight(v, x + w, CustomRenderer.centerY(y, 16, 8f), ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.accent(), hv), 8f, true);
        trackX = x + 1;
        trackW = w - 2;
        if (dragging) {
            if (!UI.leftDown) dragging = false;
            else setting.setFraction((mx - trackX) / trackW);
        }
        float f = fill.animate(setting.fraction());
        float ty = y + 21, th = 4;
        CustomRenderer.round(trackX, ty, trackW, th, th / 2, ThemeManager.overlay(0.1f));
        float fw = Math.max(th, trackW * f);
        if (ThemeManager.glow() && hv > 0.01f) CustomRenderer.glowH(trackX, ty, fw, th, th / 2, 5, ColorUtil.withAlpha(ThemeManager.accent(), 0.3f * hv), ColorUtil.withAlpha(ThemeManager.accent2(), 0.3f * hv));
        CustomRenderer.roundH(trackX, ty, fw, th, th / 2, ThemeManager.accent(), ThemeManager.accent2());
        float k = knob.animate(dragging ? 1f : hv);
        float kx = trackX + trackW * f, kr = 4.2f + k * 1.3f;
        if (dragging && ThemeManager.glow()) CustomRenderer.circle(kx, ty + th / 2, kr + 4, ColorUtil.withAlpha(ThemeManager.accent(), 0.18f));
        CustomRenderer.circle(kx, ty + th / 2 + 0.7f, kr + 0.5f, 0x38000000);
        CustomRenderer.circle(kx, ty + th / 2, kr, 0xFFFFFFFF);
        CustomRenderer.circle(kx, ty + th / 2, kr * 0.42f, ColorUtil.lerp(ThemeManager.accent(), ThemeManager.accent2(), f));
        return rh;
    }

    @Override
    public boolean mouseClicked(float mx, float my, int button) {
        if (button == 0 && CustomRenderer.inside(mx, my, x - 3, y + 14, w + 6, 16)) {
            dragging = true;
            setting.setFraction((mx - trackX) / trackW);
            return true;
        }
        return false;
    }

    @Override
    public void mouseReleased(float mx, float my, int button) {
        if (button == 0) dragging = false;
    }
}
