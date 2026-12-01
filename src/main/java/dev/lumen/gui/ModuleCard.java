package dev.lumen.gui;

import dev.lumen.anim.Animation;
import dev.lumen.anim.AnimationManager;
import dev.lumen.anim.Easing;
import dev.lumen.module.Module;
import dev.lumen.render.CustomRenderer;
import dev.lumen.render.FontManager;
import dev.lumen.render.IconManager;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;
import org.lwjgl.glfw.GLFW;

/** A module tile: icon, name, description, animated switch, keybind chip and settings button. */
public final class ModuleCard implements UI.KeyCapture {
    public static final float HEIGHT = 80;

    final Module module;
    private final Animation hover = new Animation(0f, 16f);
    private final Animation enabled;
    private final Animation press = new Animation(0f, 28f);
    private final Animation gearHover = new Animation(0f, 18f);
    private final Animation chipHover = new Animation(0f, 18f);
    private final Animation listenAnim = new Animation(0f, 16f);
    private final Animation chipWidth = new Animation(50f, 18f);
    private final Animation posX = new Animation(0f, 15f);
    private final Animation posY = new Animation(0f, 15f);
    private boolean placed;
    boolean inList;
    boolean needsEnter;
    private float appear;
    private float delay;
    private float pressFlash;

    // caches (recomputed only when inputs change)
    private String desc;
    private float descFor = -1;
    private FontManager.Family descFamily;
    private String matchFor;
    private float matchX, matchW;
    private boolean matchName;

    // last layout for hit testing
    float x, y, w, h;
    private float gx, gy, cx, cy, cw;
    private static final float CHIP_H = 16, GEAR = 18;

    ModuleCard(Module module) {
        this.module = module;
        this.enabled = new Animation(module.enabled() ? 1f : 0f, 14f);
    }

    /** Restarts the staggered entrance animation and jumps to the given position. */
    void enter(float tx, float ty, int index) {
        posX.set(tx);
        posY.set(ty);
        placed = true;
        appear = 0f;
        delay = Math.min(index, 12) * 0.03f;
    }

    boolean listening() { return UI.keyCapture == this; }

    void render(float tx, float ty, float tw, float mx, float my, String query, boolean showCategory) {
        if (!placed) enter(tx, ty, 0);
        appear += AnimationManager.delta();
        float a = Easing.OUT_CUBIC.apply(Math.max(0f, Math.min(1f, (appear - delay) / 0.32f)));
        x = posX.animate(tx);
        y = posY.animate(ty) + (1f - a) * 10f;
        w = tw;
        h = HEIGHT;
        if (a <= 0.001f) return;

        boolean over = CustomRenderer.inside(mx, my, x, y, w, h);
        float hv = hover.animate(over);
        float en = enabled.animate(module.enabled());
        pressFlash = Math.max(0f, pressFlash - AnimationManager.delta() * 8f);
        float pr = press.animate(pressFlash > 0 ? 1f : 0f);
        float r = ThemeManager.radius();

        float prevAlpha = CustomRenderer.alpha();
        CustomRenderer.setAlpha(prevAlpha * a);
        CustomRenderer.pushScale(x + w / 2, y + h / 2, 1f + hv * 0.012f - pr * 0.025f);

        if (ThemeManager.shadows()) CustomRenderer.shadow(x, y + 3, w, h, r, 14, ColorUtil.mulAlpha(ThemeManager.shadowColor(), 0.28f + 0.25f * hv));
        if (ThemeManager.glow() && en > 0.01f) {
            CustomRenderer.glowH(x, y, w, h, r, 12, ColorUtil.withAlpha(ThemeManager.accent(), 0.22f * en), ColorUtil.withAlpha(ThemeManager.accent2(), 0.22f * en));
        }
        int base = ColorUtil.lerp(ThemeManager.panel(), ThemeManager.panelHover(), hv);
        int top = ThemeManager.GRADIENTS.on() ? ColorUtil.shade(base, ThemeManager.light() ? 0.0f : 0.025f) : base;
        int bottom = ThemeManager.GRADIENTS.on() ? ColorUtil.shade(base, ThemeManager.light() ? -0.015f : -0.02f) : base;
        CustomRenderer.roundV(x, y, w, h, r, top, bottom);
        // soft accent wash when enabled
        if (en > 0.01f) CustomRenderer.round4(x, y, w, h, r, ColorUtil.withAlpha(ThemeManager.accent(), 0.07f * en), ColorUtil.withAlpha(ThemeManager.accent2(), 0.02f * en), 0x00000000, 0x00000000);
        int borderColor = ColorUtil.lerp(ColorUtil.lerp(ThemeManager.border(), ColorUtil.shade(ThemeManager.border(), ThemeManager.light() ? -0.08f : 0.12f), hv),
                ColorUtil.withAlpha(ThemeManager.accent(), 0.55f), en);
        CustomRenderer.border(x, y, w, h, r, 1f, borderColor);

        // icon tile
        float is = 30, ix = x + 12, iy = y + 12, ir = Math.min(r, 9);
        CustomRenderer.round(ix, iy, is, is, ir, ColorUtil.lerp(ThemeManager.overlay(0.06f), ThemeManager.overlay(0.09f), hv));
        if (en > 0.01f) {
            float p2 = CustomRenderer.alpha();
            CustomRenderer.setAlpha(p2 * en);
            CustomRenderer.round4(ix, iy, is, is, ir, ThemeManager.accent(), ColorUtil.lerp(ThemeManager.accent(), ThemeManager.accent2(), 0.5f),
                    ThemeManager.accent2(), ColorUtil.lerp(ThemeManager.accent(), ThemeManager.accent2(), 0.5f));
            CustomRenderer.setAlpha(p2);
        }
        int iconColor = ColorUtil.lerp(ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.text(), hv), ThemeManager.onAccent(), en);
        IconManager.draw(module.icon(), ix + 8, iy + 8, 14, iconColor);

        // name + description
        float tx2 = x + 52;
        if (query != null && !query.isEmpty()) drawMatch(tx2, y + 13, query);
        CustomRenderer.text(module.name(), tx2, y + 14, ThemeManager.text(), 9.5f, true);
        float descW = w - 52 - 12;
        if (desc == null || descFor != descW || descFamily != FontManager.family()) {
            desc = TextUtil.ellipsize(module.description(), descW, 7.5f, false);
            descFor = descW;
            descFamily = FontManager.family();
        }
        CustomRenderer.text(desc, tx2, y + 28.5f, ThemeManager.textDim(), 7.5f, false);
        if (over && desc != null && !desc.equals(module.description()) && my < y + 44) UI.tooltip(module.description());

        // switch
        float sx = x + w - 12 - Widgets.SWITCH_W, sy = y + 13;
        Widgets.toggle(sx, sy, en, hv * 0.6f);

        // divider
        CustomRenderer.rect(x + 12, y + h - 30, w - 24, 0.7f, ThemeManager.overlay(0.055f));

        // keybind chip
        boolean l = listening();
        float la = listenAnim.animate(l);
        String keyText = l ? "Press a key…" : (module.keybind.bound() ? module.keybind.display() : "Bind");
        float chipTarget = CustomRenderer.width(keyText, 7.5f, true) + 26;
        cw = chipWidth.animate(chipTarget);
        cx = x + 12;
        cy = y + h - 22;
        boolean chipOver = CustomRenderer.inside(mx, my, cx, cy, cw, CHIP_H);
        float ch = chipHover.animate(chipOver);
        float cr = Math.min(r * 0.6f, 5);
        float pulse = l ? (float) (Math.sin(AnimationManager.time() * 6) * 0.5 + 0.5) : 0;
        CustomRenderer.round(cx, cy, cw, CHIP_H, cr, ColorUtil.lerp(ThemeManager.overlay(0.05f + 0.04f * ch), ColorUtil.withAlpha(ThemeManager.accent(), 0.15f), la));
        if (la > 0.01f) CustomRenderer.border(cx, cy, cw, CHIP_H, cr, 0.8f, ColorUtil.withAlpha(ThemeManager.accent(), (0.4f + 0.6f * pulse) * la));
        int kc = ColorUtil.lerp(module.keybind.bound() ? ThemeManager.text() : ThemeManager.textDim(), ThemeManager.accent(), la);
        IconManager.draw("keyboard", cx + 6, cy + 3.5f, 9, ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.accent(), Math.max(la, ch * 0.5f)));
        CustomRenderer.text(keyText, cx + 19, CustomRenderer.centerY(cy, CHIP_H, 7.5f), kc, 7.5f, true);
        if (chipOver && !l) UI.tooltip("Click to bind a key · right-click to clear");

        if (showCategory) {
            String cat = module.category().displayName;
            float catW = CustomRenderer.width(cat, 7f, false) + 12;
            float catX = cx + cw + 6;
            CustomRenderer.round(catX, cy, catW, CHIP_H, cr, ColorUtil.withAlpha(ThemeManager.accent2(), 0.1f));
            CustomRenderer.text(cat, catX + 6, CustomRenderer.centerY(cy, CHIP_H, 7f), ThemeManager.accent2(), 7f, false);
        }

        // settings button
        gx = x + w - 12 - GEAR;
        gy = y + h - 24;
        boolean gearOver = CustomRenderer.inside(mx, my, gx, gy, GEAR, GEAR);
        float gh = gearHover.animate(gearOver);
        Widgets.iconButton(gx, gy, GEAR, "settings", gh, false);
        if (gearOver) UI.tooltip("Settings");

        CustomRenderer.pop();
        CustomRenderer.setAlpha(prevAlpha);
    }

    private void drawMatch(float tx, float ty, String query) {
        if (!query.equals(matchFor)) {
            matchFor = query;
            int idx = module.searchName.indexOf(query);
            matchName = idx >= 0;
            if (matchName) {
                matchX = CustomRenderer.width(module.name().substring(0, idx), 9.5f, true);
                matchW = CustomRenderer.width(module.name().substring(idx, idx + query.length()), 9.5f, true);
            }
        }
        if (matchName) CustomRenderer.round(tx + matchX - 1.5f, ty - 0.5f, matchW + 3, 11, 2.5f, ColorUtil.withAlpha(ThemeManager.accent(), 0.3f));
    }

    /** Returns the click target: 0 none, 1 toggle, 2 settings, 3 keybind. */
    int click(float mx, float my, int button) {
        if (!CustomRenderer.inside(mx, my, x, y, w, h)) return 0;
        if (CustomRenderer.inside(mx, my, gx, gy, GEAR, GEAR)) return 2;
        if (CustomRenderer.inside(mx, my, cx, cy, cw, CHIP_H)) {
            if (button == 1) {
                module.keybind.set(-1);
                if (listening()) UI.keyCapture = null;
                return 4;
            }
            return 3;
        }
        if (button == 1) return 2;
        if (button == 2) return 3;
        pressFlash = 1f;
        return 1;
    }

    @Override
    public boolean capture(int key) {
        if (key == GLFW.GLFW_KEY_ESCAPE) return true;
        if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) module.keybind.set(-1);
        else module.keybind.set(key);
        return true;
    }
}
