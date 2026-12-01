package dev.lumen.hud;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.render.CustomRenderer;
import dev.lumen.render.FontManager;
import dev.lumen.setting.BooleanSetting;
import dev.lumen.setting.ColorSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;

/**
 * A module that draws an element on the in-game HUD. Positions are stored as fractions of the screen so layouts
 * survive resolution and GUI-scale changes. Elements on the right half of the screen anchor to their right edge, so
 * they grow toward the centre when their content gets wider.
 */
public abstract class HudModule extends Module {
    public float hx, hy;
    private final float defX, defY;
    protected float width = 40, height = 16;

    public final NumberSetting scale = add(new NumberSetting("Scale", "Size of this HUD element", 1.0, 0.5, 2.5, 0.05, "x"));
    public final BooleanSetting background = add(new BooleanSetting("Background", "Draw a panel behind the element", true));
    public final NumberSetting backgroundOpacity = add(new NumberSetting("Background Opacity", "Opacity of the panel", 0.78, 0.1, 1.0, 0.01))
            .visibleWhen(background::on);
    public final ColorSetting textColor = add(new ColorSetting("Text Color", "Colour of the element's values", 0xFFFFFFFF, true, true));
    public final BooleanSetting accentLabels = add(new BooleanSetting("Accent Labels", "Colour labels with the theme accent", true));
    public final ModeSetting font = add(new ModeSetting("Font", "Typeface for this element", "Theme", "Theme", "Inter", "Montserrat", "DM Sans", "Minecraft"));

    protected HudModule(String name, String description, Category category, String icon, boolean enabled, float defX, float defY) {
        super(name, description, category, icon, enabled);
        this.defX = defX;
        this.defY = defY;
        this.hx = defX;
        this.hy = defY;
    }

    /** Draw at local origin (0, 0) and update {@link #width}/{@link #height}. */
    public abstract void render(boolean preview);

    public float width() { return width; }

    public float height() { return height; }

    public float scaledWidth() { return width * scale.getFloat(); }

    public float scaledHeight() { return height * scale.getFloat(); }

    public boolean rightAnchored() { return hx > 0.5f; }

    public float screenX(float sw) {
        float w = scaledWidth();
        float x = rightAnchored() ? hx * sw - w : hx * sw;
        return Math.max(0, Math.min(sw - w, x));
    }

    public float screenY(float sh) {
        return Math.max(0, Math.min(sh - scaledHeight(), hy * sh));
    }

    public void setScreenPos(float x, float y, float sw, float sh) {
        float w = scaledWidth();
        float center = (x + w / 2f) / sw;
        hx = center > 0.5f ? (x + w) / sw : x / sw;
        hy = y / sh;
        hx = Math.max(0, Math.min(1, hx));
        hy = Math.max(0, Math.min(1, hy));
    }

    public void resetPosition() {
        hx = defX;
        hy = defY;
    }

    public FontManager.Family fontFamily() {
        if (font.is("Theme")) return null;
        return FontManager.Family.byName(font.get());
    }

    // ---- drawing helpers ------------------------------------------------------------------------------------------

    /** Text colour; the untouched default (white) follows the theme so light themes stay readable. */
    protected int valueColor() {
        if (!textColor.chroma() && textColor.raw() == 0xFFFFFFFF) return ThemeManager.text();
        return textColor.color();
    }

    protected int labelColor() { return accentLabels.on() ? ThemeManager.accent() : ColorUtil.mulAlpha(textColor.color(), 0.65f); }

    protected float radius() { return Math.min(ThemeManager.radius(), 7f); }

    protected void panel(float w, float h) {
        if (!background.on()) return;
        float r = radius();
        float a = backgroundOpacity.getFloat();
        CustomRenderer.roundV(0, 0, w, h, r, ColorUtil.mulAlpha(ThemeManager.panel(), a), ColorUtil.mulAlpha(ThemeManager.c(ThemeManager.BG), a));
        CustomRenderer.border(0, 0, w, h, r, 0.8f, ColorUtil.mulAlpha(ThemeManager.border(), a * 0.9f));
    }

    /** The standard "LABEL value" pill. */
    protected void labelValue(String label, String value) {
        float size = 8.5f;
        float lw = CustomRenderer.width(label, size, true);
        float vw = CustomRenderer.width(value, size, false);
        float pad = 6;
        float w = pad + lw + (label.isEmpty() ? 0 : 4) + vw + pad;
        float h = 16;
        panel(w, h);
        float ty = CustomRenderer.centerY(0, h, size);
        float x = pad;
        if (!label.isEmpty()) {
            CustomRenderer.text(label, x, ty, labelColor(), size, true);
            x += lw + 4;
        }
        CustomRenderer.text(value, x, ty, valueColor(), size, false);
        width = w;
        height = h;
    }
}
