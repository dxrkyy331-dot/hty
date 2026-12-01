package dev.lumen.gui.component;

import dev.lumen.anim.Animation;
import dev.lumen.gui.UI;
import dev.lumen.gui.Widgets;
import dev.lumen.render.CustomRenderer;
import dev.lumen.render.IconManager;
import dev.lumen.setting.ColorSetting;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;

/**
 * Expandable colour picker: saturation/value square, hue bar, optional alpha bar, per-channel RGB sliders,
 * HEX input and optional chroma (animated rainbow) toggle.
 */
public final class ColorPickerComponent extends SettingComponent<ColorSetting> {
    private enum Drag { NONE, SV, HUE, ALPHA, R, G, B }

    private boolean open;
    private final Animation expand = new Animation(0f, 15f);
    private final Animation chromaAnim;
    private final Animation swatchHover = new Animation(0f, 18f);
    private Drag drag = Drag.NONE;
    private float hue, sat, val, alpha;
    private int synced;
    private final float[] hsv = new float[3];
    private final TextField hex;
    private String hexText;
    private int hexFor;

    // layout cache for hit testing
    private float svY, svH = 74, hueY, alphaY, rgbY, hexY, barX, barW, contentW;
    private static final float ROW = 24, BAR = 8, RGB_ROW = 14;

    public ColorPickerComponent(ColorSetting s) {
        super(s);
        chromaAnim = new Animation(s.chroma() ? 1f : 0f, 15f);
        hex = new TextField().maxLength(s.allowAlpha() ? 9 : 7).placeholder("#RRGGBB").size(8f)
                .filter(c -> c == '#' || Character.digit(c, 16) >= 0)
                .onChange(t -> {
                    long v = ColorUtil.parseHex(t);
                    if (v >= 0) {
                        int c = (int) v;
                        if (!setting.allowAlpha()) c |= 0xFF000000;
                        setting.set(c);
                        syncFrom(setting.raw());
                    }
                });
        syncFrom(s.raw());
    }

    private void syncFrom(int c) {
        ColorUtil.toHsv(c, hsv);
        if (hsv[1] > 0.001f && hsv[2] > 0.001f) hue = hsv[0];
        sat = hsv[1];
        val = hsv[2];
        alpha = ColorUtil.alpha(c) / 255f;
        synced = c;
    }

    private void apply() {
        int c = ColorUtil.hsv(hue, sat, val, setting.allowAlpha() ? Math.round(alpha * 255) : 255);
        setting.set(c);
        synced = setting.raw();
    }

    private float contentHeight() {
        float h = 6 + svH + 8 + BAR;
        if (setting.allowAlpha()) h += 7 + BAR;
        h += 10 + RGB_ROW * 3 + 4 + 20 + 6;
        if (setting.allowChroma()) h += 0; // chroma toggle shares the hex row
        return h;
    }

    @Override
    public float render(float x, float y, float w, float mx, float my) {
        int c = setting.raw();
        if (c != synced && drag == Drag.NONE) syncFrom(c);
        if (drag != Drag.NONE && !UI.leftDown) drag = Drag.NONE;
        float hv = hover.animate(CustomRenderer.inside(mx, my, x, y, w, ROW));
        label(x, y, ROW, mx, my, hv);

        // header: hex value + swatch
        float sw = 24, sh = 14, sx = x + w - sw, sy = y + (ROW - sh) / 2;
        float shv = swatchHover.animate(CustomRenderer.inside(mx, my, sx - 60, y, sw + 60, ROW) || open);
        if (hexText == null || hexFor != c) {
            hexFor = c;
            hexText = ColorUtil.toHex(c, setting.allowAlpha() && ColorUtil.alpha(c) < 255);
        }
        int display = setting.color();
        CustomRenderer.textRight(setting.chroma() ? "Chroma" : hexText, sx - 6, CustomRenderer.centerY(y, ROW, 7.5f),
                ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.text(), shv), 7.5f, false);
        float r = 4;
        if (ColorUtil.alpha(display) < 255) {
            CustomRenderer.pushClip(sx, sy, sw, sh);
            CustomRenderer.checker(sx, sy, sw, sh, 3.5f, 0xFFFFFFFF, 0xFFC8C8C8);
            CustomRenderer.popClip();
        }
        if (ThemeManager.glow() && shv > 0.01f) CustomRenderer.glow(sx, sy, sw, sh, r, 5, ColorUtil.withAlpha(display, 0.35f * shv));
        CustomRenderer.round(sx, sy, sw, sh, r, display);
        CustomRenderer.border(sx, sy, sw, sh, r, 0.8f, ThemeManager.overlay(0.25f));

        float e = expand.animate(open);
        float full = contentHeight();
        float shown = full * e;
        if (shown > 0.5f) {
            CustomRenderer.pushClip(x - 6, y + ROW, w + 12, shown);
            float prev = CustomRenderer.alpha();
            CustomRenderer.setAlpha(prev * Math.min(1f, e * 1.3f));
            renderPicker(x, y + ROW, w, mx, my);
            CustomRenderer.setAlpha(prev);
            CustomRenderer.popClip();
        }
        float total = ROW + shown;
        bounds(x, y, w, total);
        return total;
    }

    private void renderPicker(float x, float y, float w, float mx, float my) {
        contentW = w;
        // dragging updates
        if (drag != Drag.NONE) handleDrag(mx, my);

        int hueColor = ColorUtil.hsv(hue, 1f, 1f, 255);
        svY = y + 6;
        CustomRenderer.gradientGrid(x, svY, w, svH, 0xFFFFFFFF, hueColor, 0xFF000000, 0xFF000000, 12);
        CustomRenderer.border(x, svY, w, svH, 2, 0.8f, ThemeManager.overlay(0.15f));
        float px = x + sat * w, py = svY + (1 - val) * svH;
        int cur = ColorUtil.hsv(hue, sat, val, 255);
        CustomRenderer.circle(px, py, 5.6f, 0x50000000);
        CustomRenderer.circle(px, py, 5f, 0xFFFFFFFF);
        CustomRenderer.circle(px, py, 3.6f, cur);

        hueY = svY + svH + 8;
        CustomRenderer.hueBar(x, hueY, w, BAR, BAR / 2);
        knob(x + hue * w, hueY + BAR / 2, hueColor);

        float ny = hueY + BAR;
        if (setting.allowAlpha()) {
            alphaY = ny + 7;
            CustomRenderer.pushClip(x, alphaY, w, BAR);
            CustomRenderer.checker(x, alphaY, w, BAR, 4, 0xFFFFFFFF, 0xFFC8C8C8);
            CustomRenderer.popClip();
            CustomRenderer.roundH(x, alphaY, w, BAR, BAR / 2, cur & 0x00FFFFFF, cur);
            knob(x + alpha * w, alphaY + BAR / 2, ColorUtil.withAlpha(cur, alpha));
            ny = alphaY + BAR;
        }

        rgbY = ny + 10;
        barX = x + 12;
        barW = w - 12 - 26;
        int rgb = setting.raw();
        channel("R", rgbY, ColorUtil.red(rgb), rgb & 0xFF00FFFF, rgb | 0x00FF0000, x, w);
        channel("G", rgbY + RGB_ROW, ColorUtil.green(rgb), rgb & 0xFFFF00FF, rgb | 0x0000FF00, x, w);
        channel("B", rgbY + RGB_ROW * 2, ColorUtil.blue(rgb), rgb & 0xFFFFFF00, rgb | 0x000000FF, x, w);

        hexY = rgbY + RGB_ROW * 3 + 4;
        if (!hex.focused()) {
            String t = ColorUtil.toHex(rgb, setting.allowAlpha() && ColorUtil.alpha(rgb) < 255);
            if (!t.equals(hex.text())) hex.setText(t);
        }
        float hexW = setting.allowChroma() ? Math.min(96, w * 0.48f) : w;
        hex.render(x, hexY, hexW, 20, mx, my, true);
        if (setting.allowChroma()) {
            float ca = chromaAnim.animate(setting.chroma());
            float tx = x + w - Widgets.SWITCH_W;
            CustomRenderer.textRight("Chroma", tx - 6, CustomRenderer.centerY(hexY, 20, 8f), ThemeManager.textDim(), 8f, false);
            Widgets.toggle(tx, hexY + (20 - Widgets.SWITCH_H) / 2, ca, 0);
        }
    }

    private void channel(String name, float cy, int value, int from, int to, float x, float w) {
        CustomRenderer.text(name, x, CustomRenderer.centerY(cy, RGB_ROW, 7.5f), ThemeManager.textDim(), 7.5f, true);
        float by = cy + (RGB_ROW - 5) / 2;
        CustomRenderer.roundH(barX, by, barW, 5, 2.5f, from | 0xFF000000, to | 0xFF000000);
        CustomRenderer.circle(barX + barW * value / 255f, by + 2.5f, 3.6f, 0xFFFFFFFF);
        CustomRenderer.textRight(Integer.toString(value), x + w, CustomRenderer.centerY(cy, RGB_ROW, 7.5f), ThemeManager.text(), 7.5f, false);
    }

    private static void knob(float cx, float cy, int color) {
        CustomRenderer.circle(cx, cy + 0.6f, 5.4f, 0x45000000);
        CustomRenderer.circle(cx, cy, 5f, 0xFFFFFFFF);
        CustomRenderer.circle(cx, cy, 3.4f, color | 0xFF000000);
    }

    private void handleDrag(float mx, float my) {
        float x = this.x;
        float fx = Math.max(0, Math.min(1, (mx - x) / contentW));
        switch (drag) {
            case SV -> {
                sat = fx;
                val = 1f - Math.max(0, Math.min(1, (my - svY) / svH));
                apply();
            }
            case HUE -> {
                hue = Math.min(0.9999f, fx);
                apply();
            }
            case ALPHA -> {
                alpha = fx;
                apply();
            }
            case R, G, B -> {
                int v = Math.round(Math.max(0, Math.min(1, (mx - barX) / barW)) * 255);
                int c = setting.raw();
                int nc = switch (drag) {
                    case R -> (c & 0xFF00FFFF) | (v << 16);
                    case G -> (c & 0xFFFF00FF) | (v << 8);
                    default -> (c & 0xFFFFFF00) | v;
                };
                setting.set(nc);
                float keepHue = hue;
                syncFrom(setting.raw());
                if (sat < 0.001f) hue = keepHue;
            }
            default -> {
            }
        }
    }

    @Override
    public boolean mouseClicked(float mx, float my, int button) {
        if (CustomRenderer.inside(mx, my, x, y, w, ROW)) {
            if (button == 1) {
                setting.reset();
                syncFrom(setting.raw());
            } else {
                open = !open;
                if (!open) hex.unfocus();
            }
            return true;
        }
        if (!open || expand.get() < 0.6f) return false;
        if (hex.mouseClicked(mx, my, button)) return true;
        if (CustomRenderer.inside(mx, my, x - 3, svY - 3, w + 6, svH + 6)) drag = Drag.SV;
        else if (CustomRenderer.inside(mx, my, x - 4, hueY - 4, w + 8, BAR + 8)) drag = Drag.HUE;
        else if (setting.allowAlpha() && CustomRenderer.inside(mx, my, x - 4, alphaY - 4, w + 8, BAR + 8)) drag = Drag.ALPHA;
        else if (CustomRenderer.inside(mx, my, x, rgbY, w, RGB_ROW)) drag = Drag.R;
        else if (CustomRenderer.inside(mx, my, x, rgbY + RGB_ROW, w, RGB_ROW)) drag = Drag.G;
        else if (CustomRenderer.inside(mx, my, x, rgbY + RGB_ROW * 2, w, RGB_ROW)) drag = Drag.B;
        else if (setting.allowChroma() && CustomRenderer.inside(mx, my, x + w * 0.5f, hexY, w * 0.5f, 20)) {
            setting.setChroma(!setting.chroma());
            return true;
        } else return CustomRenderer.inside(mx, my, x, y, w, h);
        if (button == 0) {
            UI.leftDown = true;
            handleDrag(mx, my);
        }
        return true;
    }

    @Override
    public void mouseReleased(float mx, float my, int button) {
        if (button == 0) drag = Drag.NONE;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) { return hex.keyPressed(key, scan, mods); }

    @Override
    public boolean charTyped(char c, int mods) { return hex.charTyped(c, mods); }

    @SuppressWarnings("unused")
    private static void icon(float x, float y) { IconManager.draw("palette", x, y, 10, ThemeManager.textDim()); }
}
