package dev.lumen.gui;

import dev.lumen.HudBridge;
import dev.lumen.anim.Animation;
import dev.lumen.config.ConfigurationManager;
import dev.lumen.gui.component.ButtonComponent;
import dev.lumen.gui.component.ComponentList;
import dev.lumen.gui.component.Components;
import dev.lumen.gui.component.SectionComponent;
import dev.lumen.notify.NotificationManager;
import dev.lumen.render.CustomRenderer;
import dev.lumen.render.IconManager;
import dev.lumen.setting.Setting;
import dev.lumen.theme.Theme;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;

import java.util.List;

/** The Settings category: theme presets, interface options and full colour customisation. */
public final class AppearancePage {
    private final ComponentList left = new ComponentList().gap(5);
    private final ComponentList right = new ComponentList().gap(5);
    private final Animation[] presetHover = new Animation[ThemeManager.PRESETS.size()];
    private final Animation[] presetActive = new Animation[ThemeManager.PRESETS.size()];
    private final float[] px = new float[ThemeManager.PRESETS.size()], py = new float[ThemeManager.PRESETS.size()];
    private float pw, ph = 58;
    private float colX2, colW, colY;

    public AppearancePage() {
        for (int i = 0; i < presetHover.length; i++) {
            presetHover[i] = new Animation(0f, 16f);
            presetActive[i] = new Animation(0f, 12f);
        }
        left.add(new SectionComponent("Interface"));
        for (Setting<?> s : ThemeManager.INTERFACE) left.add(Components.create(s));
        left.add(new SectionComponent("Configuration"));
        left.add(new ButtonComponent("Open HUD Editor", "layout", Widgets.Style.PRIMARY, HudBridge::openHudEditor));
        left.add(new ButtonComponent("Save configuration", "save", Widgets.Style.SECONDARY, () -> {
            ConfigurationManager.save();
            NotificationManager.push("Configuration", "Saved to config/lumen", NotificationManager.Type.SUCCESS);
        }));
        left.add(new ButtonComponent("Reset appearance", "reset", Widgets.Style.DANGER, () ->
                ConfirmDialog.confirm("Reset appearance?", "Colours, font, scale and every interface option will return to the Midnight defaults.", "Reset", true, () -> {
                    ThemeManager.resetAll();
                    NotificationManager.push("Appearance", "Restored default theme", NotificationManager.Type.INFO);
                })));
        right.add(new SectionComponent("Colors"));
        for (int i = 0; i < ThemeManager.COUNT; i++) right.add(Components.create(ThemeManager.COLORS[i]));
    }

    /** Returns content height. */
    public float render(float x, float y, float w, float mx, float my) {
        Widgets.section("THEME PRESETS", x, y + 2, w);
        float gy = y + 16;
        int cols = w > 520 ? 4 : 3;
        float gap = 10;
        pw = (w - gap * (cols - 1)) / cols;
        List<Theme> presets = ThemeManager.PRESETS;
        for (int i = 0; i < presets.size(); i++) {
            float cx = x + (i % cols) * (pw + gap), cy = gy + (i / cols) * (ph + gap);
            px[i] = cx;
            py[i] = cy;
            drawPreset(presets.get(i), i, cx, cy, mx, my);
        }
        int rows = (presets.size() + cols - 1) / cols;
        colY = gy + rows * (ph + gap) + 6;
        colW = (w - 18) / 2f;
        colX2 = x + colW + 18;
        float lh = left.render(x, colY, colW, mx, my);
        float rh = right.render(colX2, colY, colW, mx, my);
        return colY - y + Math.max(lh, rh) + 6;
    }

    private void drawPreset(Theme t, int i, float x, float y, float mx, float my) {
        boolean over = CustomRenderer.inside(mx, my, x, y, pw, ph);
        float hv = presetHover[i].animate(over);
        boolean selected = t.name.equals(ThemeManager.presetName());
        float act = presetActive[i].animate(selected);
        float r = ThemeManager.radius();
        CustomRenderer.pushScale(x + pw / 2, y + ph / 2, 1f + hv * 0.02f);
        if (ThemeManager.glow() && act > 0.01f) CustomRenderer.glowH(x, y, pw, ph, r, 10, ColorUtil.withAlpha(t.color(ThemeManager.ACCENT), 0.35f * act), ColorUtil.withAlpha(t.color(ThemeManager.ACCENT2), 0.35f * act));
        // miniature window preview
        CustomRenderer.roundV(x, y, pw, ph, r, t.color(ThemeManager.BG), t.color(ThemeManager.BG2));
        float sbw = pw * 0.26f;
        CustomRenderer.round(x, y, sbw, ph, r, 0, 0, r, t.color(ThemeManager.SIDEBAR));
        CustomRenderer.roundH(x + 6, y + 9, sbw - 12, 5, 2.5f, t.color(ThemeManager.ACCENT), t.color(ThemeManager.ACCENT2));
        for (int k = 0; k < 3; k++) CustomRenderer.round(x + 6, y + 19 + k * 7, sbw - 14 - k * 3, 3, 1.5f, ColorUtil.withAlpha(t.color(ThemeManager.TEXT_DIM), 0.6f));
        float cx = x + sbw + 6, cw = pw - sbw - 12;
        CustomRenderer.round(cx, y + 8, cw * 0.55f, 4, 2, ColorUtil.withAlpha(t.color(ThemeManager.TEXT), 0.85f));
        float cardW = (cw - 4) / 2f;
        for (int k = 0; k < 2; k++) {
            float kx = cx + k * (cardW + 4);
            CustomRenderer.round(kx, y + 17, cardW, 16, 3, t.color(ThemeManager.PANEL));
            CustomRenderer.border(kx, y + 17, cardW, 16, 3, 0.6f, k == 0 ? t.color(ThemeManager.ACCENT) : t.color(ThemeManager.BORDER));
            CustomRenderer.round(kx + cardW - 9, y + 21, 6, 3.5f, 1.75f, k == 0 ? t.color(ThemeManager.ACCENT) : ColorUtil.withAlpha(t.color(ThemeManager.TEXT_DIM), 0.4f));
        }
        // label bar
        float ly = y + ph - 17;
        CustomRenderer.round(x, ly, pw, 17, 0, 0, r, r, ColorUtil.withAlpha(t.color(ThemeManager.SIDEBAR), 0.92f));
        CustomRenderer.text(t.name, x + 7, CustomRenderer.centerY(ly, 17, 7.5f), t.color(ThemeManager.TEXT), 7.5f, true);
        if (act > 0.01f) {
            float bs = 11, bx = x + pw - bs - 5, by = ly + 3;
            float prev = CustomRenderer.alpha();
            CustomRenderer.setAlpha(prev * act);
            CustomRenderer.circle(bx + bs / 2, by + bs / 2, bs / 2, t.color(ThemeManager.ACCENT));
            IconManager.draw("check", bx + 2, by + 2, bs - 4, ColorUtil.onColor(t.color(ThemeManager.ACCENT)));
            CustomRenderer.setAlpha(prev);
        }
        int border = ColorUtil.lerp(ColorUtil.lerp(t.color(ThemeManager.BORDER), ThemeManager.overlay(0.3f), hv * 0.6f), t.color(ThemeManager.ACCENT), act);
        CustomRenderer.border(x, y, pw, ph, r, act > 0.5f ? 1.4f : 1f, border);
        CustomRenderer.pop();
        if (over) UI.tooltip("Apply the " + t.name + " theme");
    }

    public boolean mouseClicked(float mx, float my, int button) {
        for (int i = 0; i < ThemeManager.PRESETS.size(); i++) {
            if (CustomRenderer.inside(mx, my, px[i], py[i], pw, ph)) {
                Theme t = ThemeManager.PRESETS.get(i);
                ThemeManager.applyPreset(t);
                NotificationManager.push("Theme", t.name + " applied", NotificationManager.Type.SUCCESS, 1.6f);
                return true;
            }
        }
        if (left.mouseClicked(mx, my, button)) return true;
        return right.mouseClicked(mx, my, button);
    }

    public void mouseReleased(float mx, float my, int button) {
        left.mouseReleased(mx, my, button);
        right.mouseReleased(mx, my, button);
    }

    public boolean keyPressed(int key, int scan, int mods) {
        return left.keyPressed(key, scan, mods) || right.keyPressed(key, scan, mods);
    }

    public boolean charTyped(char c, int mods) {
        return left.charTyped(c, mods) || right.charTyped(c, mods);
    }
}
