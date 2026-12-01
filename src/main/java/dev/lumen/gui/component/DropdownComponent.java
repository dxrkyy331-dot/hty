package dev.lumen.gui.component;

import dev.lumen.anim.Animation;
import dev.lumen.render.CustomRenderer;
import dev.lumen.render.IconManager;
import dev.lumen.setting.ModeSetting;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;

import java.util.List;

/** Inline dropdown that expands smoothly beneath its header. */
public final class DropdownComponent extends SettingComponent<ModeSetting> {
    private boolean open;
    private final Animation expand = new Animation(0f, 16f);
    private final Animation boxHover = new Animation(0f, 18f);
    private final Animation[] optionHover;
    private float bx, by, bw, bh = 18;
    private static final float OPTION_H = 18;

    public DropdownComponent(ModeSetting s) {
        super(s);
        optionHover = new Animation[s.modes().size()];
        for (int i = 0; i < optionHover.length; i++) optionHover[i] = new Animation(0f, 20f);
    }

    @Override
    public float render(float x, float y, float w, float mx, float my) {
        float rh = 24;
        float hv = hover.animate(CustomRenderer.inside(mx, my, x, y, w, rh));
        label(x, y, rh, mx, my, hv);
        bw = Math.min(120, w * 0.52f);
        bx = x + w - bw;
        by = y + (rh - bh) / 2;
        float e = expand.animate(open);
        float r = Math.min(ThemeManager.radius() * 0.6f, 6);
        float bhv = boxHover.animate(CustomRenderer.inside(mx, my, bx, by, bw, bh) || open);
        CustomRenderer.round(bx, by, bw, bh, r, ColorUtil.lerp(ThemeManager.overlay(0.05f), ThemeManager.overlay(0.085f), bhv));
        CustomRenderer.border(bx, by, bw, bh, r, 0.8f, ColorUtil.lerp(ThemeManager.border(), ColorUtil.withAlpha(ThemeManager.accent(), 0.7f), e));
        float size = 8f;
        CustomRenderer.pushClip(bx + 4, by, bw - 22, bh);
        CustomRenderer.text(setting.get(), bx + 7, CustomRenderer.centerY(by, bh, size), ThemeManager.text(), size, false);
        CustomRenderer.popClip();
        float cs = 9, cx = bx + bw - cs - 6, cy = by + (bh - cs) / 2;
        CustomRenderer.pushRotation(cx + cs / 2, cy + cs / 2, 180f * e);
        IconManager.draw("chevron", cx, cy, cs, ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.accent(), e));
        CustomRenderer.pop();

        List<String> modes = setting.modes();
        float listH = modes.size() * OPTION_H + 6;
        float shown = listH * e;
        if (shown > 0.5f) {
            float lx = x, ly = y + rh + 2, lw = w;
            CustomRenderer.pushClip(lx - 2, ly - 1, lw + 4, shown + 2);
            float prev = CustomRenderer.alpha();
            CustomRenderer.setAlpha(prev * Math.min(1f, e * 1.4f));
            CustomRenderer.round(lx, ly, lw, listH, r, ColorUtil.lerp(ThemeManager.panel(), ThemeManager.c(ThemeManager.BG), 0.45f));
            CustomRenderer.border(lx, ly, lw, listH, r, 0.8f, ThemeManager.border());
            for (int i = 0; i < modes.size(); i++) {
                String m = modes.get(i);
                float oy = ly + 3 + i * OPTION_H;
                boolean sel = m.equals(setting.get());
                float oh = optionHover[i].animate(open && CustomRenderer.inside(mx, my, lx + 3, oy, lw - 6, OPTION_H));
                if (sel) CustomRenderer.round(lx + 3, oy, lw - 6, OPTION_H, r * 0.8f, ColorUtil.withAlpha(ThemeManager.accent(), 0.13f));
                else if (oh > 0.01f) CustomRenderer.round(lx + 3, oy, lw - 6, OPTION_H, r * 0.8f, ThemeManager.overlay(0.05f * oh));
                int tc = sel ? ThemeManager.accent() : ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.text(), oh);
                CustomRenderer.text(m, lx + 10 + oh * 2, CustomRenderer.centerY(oy, OPTION_H, size), tc, size, sel);
                if (sel) IconManager.draw("check", lx + lw - 18, oy + (OPTION_H - 9) / 2, 9, ThemeManager.accent());
            }
            CustomRenderer.setAlpha(prev);
            CustomRenderer.popClip();
        }
        float total = rh + (shown > 0.5f ? shown + 4 : 0);
        bounds(x, y, w, total);
        return total;
    }

    @Override
    public boolean mouseClicked(float mx, float my, int button) {
        if (CustomRenderer.inside(mx, my, bx, by, bw, bh) || (CustomRenderer.inside(mx, my, x, y, w, 24) && button == 0)) {
            if (button == 1) setting.cycle(1);
            else open = !open;
            return true;
        }
        if (open && expand.get() > 0.6f) {
            List<String> modes = setting.modes();
            float ly = y + 24 + 2;
            for (int i = 0; i < modes.size(); i++) {
                float oy = ly + 3 + i * OPTION_H;
                if (CustomRenderer.inside(mx, my, x + 3, oy, w - 6, OPTION_H)) {
                    setting.set(modes.get(i));
                    open = false;
                    return true;
                }
            }
            open = false;
        }
        return false;
    }
}
