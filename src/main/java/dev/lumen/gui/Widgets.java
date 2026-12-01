package dev.lumen.gui;

import dev.lumen.render.CustomRenderer;
import dev.lumen.render.IconManager;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;

/** Stateless drawing routines for recurring controls. Animation state is owned by the caller. */
public final class Widgets {
    private Widgets() {}

    public static final float SWITCH_W = 24, SWITCH_H = 13;

    public enum Style { PRIMARY, SECONDARY, DANGER, GHOST }

    /** Animated toggle switch. t = on-progress (0..1), hover = hover-progress. */
    public static void toggle(float x, float y, float t, float hover) {
        float w = SWITCH_W, h = SWITCH_H, r = h / 2f;
        int off = ColorUtil.lerp(ThemeManager.overlay(0.12f), ThemeManager.overlay(0.18f), hover);
        CustomRenderer.round(x, y, w, h, r, off);
        if (t > 0.01f) {
            float prev = CustomRenderer.alpha();
            CustomRenderer.setAlpha(prev * t);
            if (ThemeManager.glow()) CustomRenderer.glowH(x, y, w, h, r, 6, ColorUtil.withAlpha(ThemeManager.accent(), 0.35f), ColorUtil.withAlpha(ThemeManager.accent2(), 0.35f));
            CustomRenderer.roundH(x, y, w, h, r, ThemeManager.accent(), ThemeManager.accent2());
            CustomRenderer.setAlpha(prev);
        }
        float kr = 4.6f + hover * 0.4f;
        float kx = x + r + (w - 2 * r) * t;
        CustomRenderer.circle(kx, y + h / 2f + 0.6f, kr + 0.4f, 0x30000000);
        int onKnob = ThemeManager.onAccent() == 0xFFFFFFFF ? 0xFFFFFFFF : 0xFF1B1D22;
        int knob = ColorUtil.lerp(0xFFFFFFFF, onKnob, t);
        CustomRenderer.circle(kx, y + h / 2f, kr, knob);
    }

    public static void button(float x, float y, float w, float h, String label, String icon, Style style, float hover, float press) {
        float r = Math.min(ThemeManager.radius() * 0.75f, h / 2f);
        float s = 1f - press * 0.03f;
        CustomRenderer.pushScale(x + w / 2, y + h / 2, s);
        int textColor;
        switch (style) {
            case PRIMARY -> {
                if (ThemeManager.glow() && hover > 0) CustomRenderer.glowH(x, y, w, h, r, 8, ColorUtil.withAlpha(ThemeManager.accent(), 0.3f * hover), ColorUtil.withAlpha(ThemeManager.accent2(), 0.3f * hover));
                CustomRenderer.roundH(x, y, w, h, r, ColorUtil.shade(ThemeManager.accent(), hover * 0.08f), ColorUtil.shade(ThemeManager.accent2(), hover * 0.08f));
                textColor = ThemeManager.onAccent();
            }
            case DANGER -> {
                int d = ThemeManager.danger();
                CustomRenderer.round(x, y, w, h, r, ColorUtil.withAlpha(d, 0.12f + hover * 0.1f));
                CustomRenderer.border(x, y, w, h, r, 0.8f, ColorUtil.withAlpha(d, 0.35f + hover * 0.3f));
                textColor = ColorUtil.lerp(d, ColorUtil.shade(d, 0.3f), hover);
            }
            case GHOST -> {
                CustomRenderer.round(x, y, w, h, r, ThemeManager.overlay(0.05f * hover));
                textColor = ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.text(), hover);
            }
            default -> {
                CustomRenderer.round(x, y, w, h, r, ColorUtil.lerp(ThemeManager.overlay(0.05f), ThemeManager.overlay(0.09f), hover));
                CustomRenderer.border(x, y, w, h, r, 0.8f, ColorUtil.lerp(ThemeManager.border(), ColorUtil.withAlpha(ThemeManager.accent(), 0.6f), hover));
                textColor = ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.text(), 0.5f + hover * 0.5f);
            }
        }
        float size = 8f;
        float tw = CustomRenderer.width(label, size, true);
        float iconS = icon == null ? 0 : 10;
        float total = tw + (icon == null ? 0 : iconS + 5);
        float cx = x + (w - total) / 2f;
        if (icon != null) {
            IconManager.draw(icon, cx, y + (h - iconS) / 2f, iconS, textColor);
            cx += iconS + 5;
        }
        CustomRenderer.text(label, cx, CustomRenderer.centerY(y, h, size), textColor, size, true);
        CustomRenderer.pop();
    }

    /** Small square icon button. */
    public static void iconButton(float x, float y, float size, String icon, float hover, boolean active) {
        float r = Math.min(ThemeManager.radius() * 0.7f, size / 2f);
        int bg = active ? ColorUtil.withAlpha(ThemeManager.accent(), 0.16f) : ThemeManager.overlay(0.04f + 0.06f * hover);
        CustomRenderer.round(x, y, size, size, r, bg);
        int c = active ? ThemeManager.accent() : ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.text(), hover);
        float is = size * 0.55f;
        IconManager.draw(icon, x + (size - is) / 2f, y + (size - is) / 2f, is, c);
    }

    /** Uppercase section caption with a hairline. */
    public static void section(String text, float x, float y, float w) {
        float tw = CustomRenderer.text(text, x, y, ThemeManager.textMuted(), 6.8f, true);
        CustomRenderer.rect(x + tw + 6, y + 3, Math.max(0, w - tw - 6), 0.7f, ThemeManager.overlay(0.06f));
    }

    public static int mix(int a, int b, float t) { return ColorUtil.lerp(a, b, t); }
}
