package dev.lumen.gui;

import dev.lumen.anim.Animation;
import dev.lumen.module.Category;
import dev.lumen.module.ModuleManager;
import dev.lumen.render.CustomRenderer;
import dev.lumen.render.IconManager;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.MinecraftClient;

/** Vertical navigation with an animated active indicator. */
public final class Sidebar {
    public static final float WIDTH = 152;
    private static final float ITEM_H = 26, STEP = 28, TOP = 70;

    private final MainWindow window;
    private final Animation indicator = new Animation(TOP, 16f);
    private final Animation indicatorH = new Animation(ITEM_H, 16f);
    private final Animation[] hover = new Animation[Category.values().length];
    private final Animation[] active = new Animation[Category.values().length];
    private final Animation hudHover = new Animation(0f, 18f);
    private final Animation logoSpin = new Animation(0f, 4f);
    private final float[] itemY = new float[Category.values().length];
    private float hudY;
    private String userName;
    private char userInitial;

    Sidebar(MainWindow window) {
        this.window = window;
        for (int i = 0; i < hover.length; i++) {
            hover[i] = new Animation(0f, 18f);
            active[i] = new Animation(0f, 14f);
        }
    }

    private float yFor(Category c) {
        if (c == Category.SETTINGS) return TOP + STEP * 6 + 20;
        return TOP + STEP * c.ordinal();
    }

    void render(float h, float mx, float my) {
        float r = ThemeManager.radius() + 2;
        CustomRenderer.round(0, 0, WIDTH, h, r, 0, 0, r, ThemeManager.sidebar());
        CustomRenderer.rect(WIDTH - 0.8f, 0, 0.8f, h, ThemeManager.overlay(0.05f));

        // logo
        float lx = 16, ly = 16, ls = 24;
        float spin = logoSpin.animate(CustomRenderer.inside(mx, my, 0, 0, WIDTH, 54) ? 1f : 0f);
        if (ThemeManager.glow()) CustomRenderer.glowH(lx, ly, ls, ls, 8, 9, ColorUtil.withAlpha(ThemeManager.accent(), 0.4f), ColorUtil.withAlpha(ThemeManager.accent2(), 0.4f));
        CustomRenderer.round4(lx, ly, ls, ls, 8, ThemeManager.accent(), ColorUtil.lerp(ThemeManager.accent(), ThemeManager.accent2(), 0.5f),
                ThemeManager.accent2(), ColorUtil.lerp(ThemeManager.accent(), ThemeManager.accent2(), 0.5f));
        CustomRenderer.pushRotation(lx + ls / 2, ly + ls / 2, spin * 90f);
        IconManager.draw("logo", lx + 5, ly + 5, ls - 10, ThemeManager.onAccent());
        CustomRenderer.pop();
        CustomRenderer.text("Lumen", lx + ls + 9, ly + 2.5f, ThemeManager.text(), 12f, true);
        CustomRenderer.text("Premium Client", lx + ls + 9, ly + 15.5f, ThemeManager.textDim(), 6.8f, false);

        Widgets.section("MODULES", 16, TOP - 13, WIDTH - 32);
        Widgets.section("SYSTEM", 16, yFor(Category.SETTINGS) - 13, WIDTH - 32);

        Category current = window.category();
        boolean searching = window.searching();
        float targetY = yFor(current);
        float iy = indicator.animate(targetY);
        // stretch the indicator a little while it travels
        float dist = Math.abs(targetY - iy);
        float ih = indicatorH.animate(ITEM_H + Math.min(10f, dist * 0.25f));
        float ia = searching ? 0.35f : 1f;
        float prev = CustomRenderer.alpha();
        CustomRenderer.setAlpha(prev * ia);
        float ir = Math.min(ThemeManager.radius(), 8);
        float pillY = iy + (ITEM_H - ih) / 2f;
        CustomRenderer.round4(10, pillY, WIDTH - 20, ih, ir,
                ColorUtil.withAlpha(ThemeManager.accent(), 0.17f), ColorUtil.withAlpha(ThemeManager.accent2(), 0.07f),
                ColorUtil.withAlpha(ThemeManager.accent2(), 0.05f), ColorUtil.withAlpha(ThemeManager.accent(), 0.13f));
        if (ThemeManager.glow()) CustomRenderer.glow(10, iy + ITEM_H / 2 - 7, 3, 14, 1.5f, 7, ColorUtil.withAlpha(ThemeManager.accent(), 0.55f));
        CustomRenderer.roundV(10, iy + ITEM_H / 2 - 7, 3, 14, 1.5f, ThemeManager.accent(), ThemeManager.accent2());
        CustomRenderer.setAlpha(prev);

        for (Category c : Category.values()) {
            int i = c.ordinal();
            float y = yFor(c);
            itemY[i] = y;
            boolean over = CustomRenderer.inside(mx, my, 10, y, WIDTH - 20, ITEM_H);
            float hv = hover[i].animate(over);
            float act = active[i].animate(c == current && !searching);
            if (hv > 0.01f && act < 0.99f) CustomRenderer.round(10, y, WIDTH - 20, ITEM_H, ir, ThemeManager.overlay(0.045f * hv * (1 - act)));
            float shift = hv * 2f + act * 2f;
            int iconC = ColorUtil.lerp(ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.text(), hv), ThemeManager.accent(), act);
            IconManager.draw(c.icon, 22 + shift, y + 7, 12, iconC);
            int textC = ColorUtil.lerp(ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.text(), hv), ThemeManager.text(), act);
            CustomRenderer.text(c.displayName, 42 + shift, CustomRenderer.centerY(y, ITEM_H, 8.5f), textC, 8.5f, act > 0.5f);
            if (c != Category.SETTINGS) {
                int n = ModuleManager.enabledCount(c);
                if (n > 0) {
                    String s = Integer.toString(n);
                    float bw = Math.max(14, CustomRenderer.width(s, 6.8f, true) + 8);
                    float bx = WIDTH - 18 - bw;
                    CustomRenderer.round(bx, y + 7, bw, 12, 6, ColorUtil.withAlpha(ThemeManager.accent(), 0.12f + 0.1f * act));
                    CustomRenderer.textCentered(s, bx + bw / 2, CustomRenderer.centerY(y + 7, 12, 6.8f), ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.accent(), 0.4f + 0.6f * act), 6.8f, true);
                }
            }
        }

        // HUD editor entry
        hudY = yFor(Category.SETTINGS) + STEP;
        boolean hudOver = CustomRenderer.inside(mx, my, 10, hudY, WIDTH - 20, ITEM_H);
        float hh = hudHover.animate(hudOver);
        if (hh > 0.01f) CustomRenderer.round(10, hudY, WIDTH - 20, ITEM_H, ir, ThemeManager.overlay(0.045f * hh));
        IconManager.draw("layout", 22 + hh * 2, hudY + 7, 12, ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.text(), hh));
        CustomRenderer.text("HUD Editor", 42 + hh * 2, CustomRenderer.centerY(hudY, ITEM_H, 8.5f), ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.text(), hh), 8.5f, false);
        IconManager.draw("chevron_right", WIDTH - 28 + hh * 2, hudY + 9, 8, ColorUtil.withAlpha(ThemeManager.textDim(), 0.4f + 0.6f * hh));

        // user card
        if (userName == null) {
            MinecraftClient mc = MinecraftClient.getInstance();
            userName = mc.getSession() != null ? mc.getSession().getUsername() : "Player";
            userInitial = userName.isEmpty() ? 'P' : Character.toUpperCase(userName.charAt(0));
            if (userName.length() > 14) userName = userName.substring(0, 13) + "…";
        }
        float uy = h - 44, ux = 10, uw = WIDTH - 20, uh = 34;
        CustomRenderer.round(ux, uy, uw, uh, ir, ThemeManager.overlay(0.04f));
        CustomRenderer.border(ux, uy, uw, uh, ir, 0.8f, ThemeManager.overlay(0.05f));
        float av = 22;
        CustomRenderer.round4(ux + 6, uy + 6, av, av, av / 2, ThemeManager.accent2(), ThemeManager.accent(), ColorUtil.shade(ThemeManager.accent(), -0.25f), ColorUtil.shade(ThemeManager.accent2(), -0.25f));
        CustomRenderer.textCentered(String.valueOf(userInitial), ux + 6 + av / 2, CustomRenderer.centerY(uy + 6, av, 9f), ThemeManager.onAccent(), 9f, true);
        CustomRenderer.circle(ux + 6 + av - 2, uy + 6 + av - 2, 3.6f, ThemeManager.sidebar() | 0xFF000000);
        CustomRenderer.circle(ux + 6 + av - 2, uy + 6 + av - 2, 2.5f, ThemeManager.success());
        CustomRenderer.text(userName, ux + 36, uy + 8, ThemeManager.text(), 8.5f, true);
        CustomRenderer.text("Lumen · v1.0", ux + 36, uy + 19.5f, ThemeManager.textDim(), 6.8f, false);
    }

    boolean isDragHandle(float mx, float my) {
        return CustomRenderer.inside(mx, my, 0, 0, WIDTH, 54);
    }

    boolean mouseClicked(float mx, float my, int button) {
        if (button != 0) return false;
        for (Category c : Category.values()) {
            if (CustomRenderer.inside(mx, my, 10, itemY[c.ordinal()], WIDTH - 20, ITEM_H)) {
                window.selectCategory(c);
                return true;
            }
        }
        if (CustomRenderer.inside(mx, my, 10, hudY, WIDTH - 20, ITEM_H)) {
            window.openHudEditor();
            return true;
        }
        return CustomRenderer.inside(mx, my, 0, 0, WIDTH, Float.MAX_VALUE);
    }
}
