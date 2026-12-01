package dev.lumen.gui;

import dev.lumen.anim.Animation;
import dev.lumen.gui.component.TextField;
import dev.lumen.module.Category;
import dev.lumen.module.ModuleManager;
import dev.lumen.render.CustomRenderer;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;

/** Category title, live counts, animated search field and window controls. */
public final class TopBar {
    public static final float HEIGHT = 52;

    private final MainWindow window;
    final TextField search;
    private final Animation searchW = new Animation(156f, 14f);
    private final Animation closeHover = new Animation(0f, 18f);
    private final Animation titleSwap = new Animation(1f, 12f);
    private String subtitle = "";
    private int subFor = -1;
    private String titleShown;
    private float sx, sy, sw, sh = 26, cx, cy, cs = 26;

    TopBar(MainWindow window) {
        this.window = window;
        this.search = new TextField().placeholder("Search modules…").icon("search").clearButton(true).maxLength(40)
                .onChange(window::onSearch);
    }

    void render(float x, float w, float mx, float my) {
        // title (cross-fades when the category changes)
        String title = window.searching() ? "Search" : window.category().displayName;
        if (!title.equals(titleShown)) {
            titleShown = title;
            titleSwap.set(0f);
        }
        float ts = titleSwap.animate(1f);
        float tx = x + 18;
        float prev = CustomRenderer.alpha();
        CustomRenderer.setAlpha(prev * ts);
        CustomRenderer.text(title, tx + (1 - ts) * 6, 13, ThemeManager.text(), 13f, true);
        CustomRenderer.text(subtitle(), tx + (1 - ts) * 6, 31, ThemeManager.textDim(), 7.5f, false);
        CustomRenderer.setAlpha(prev);

        // close button
        cx = x + w - 16 - cs;
        cy = (HEIGHT - cs) / 2f;
        float ch = closeHover.animate(CustomRenderer.inside(mx, my, cx, cy, cs, cs));
        float r = Math.min(ThemeManager.radius() * 0.75f, cs / 2);
        CustomRenderer.round(cx, cy, cs, cs, r, ColorUtil.lerp(ThemeManager.overlay(0.04f), ColorUtil.withAlpha(ThemeManager.danger(), 0.18f), ch));
        dev.lumen.render.IconManager.draw("close", cx + 8, cy + 8, 10, ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.danger(), ch));

        // search
        boolean wide = search.focused() || !search.text().isEmpty();
        sw = searchW.animate(wide ? Math.min(220, w * 0.42f) : Math.min(156, w * 0.32f));
        sx = cx - 8 - sw;
        sy = (HEIGHT - sh) / 2f;
        search.render(sx, sy, sw, sh, mx, my, true);
        if (!search.focused() && search.text().isEmpty() && sw > 120) {
            float kw = CustomRenderer.width("Ctrl F", 6.5f, true) + 8;
            float kx = sx + sw - kw - 6;
            CustomRenderer.round(kx, sy + 7, kw, 12, 3, ThemeManager.overlay(0.06f));
            CustomRenderer.text("Ctrl F", kx + 4, CustomRenderer.centerY(sy + 7, 12, 6.5f), ThemeManager.textMuted(), 6.5f, true);
        }
        CustomRenderer.rect(x + 16, HEIGHT - 0.5f, w - 32, 0.7f, ThemeManager.overlay(0.055f));
    }

    private String subtitle() {
        int key;
        if (window.searching()) {
            key = 100000 + window.resultCount();
            if (key != subFor) {
                subFor = key;
                int n = window.resultCount();
                subtitle = n == 0 ? "No modules match your search" : n + (n == 1 ? " result" : " results") + " across all categories";
            }
        } else if (window.category() == Category.SETTINGS) {
            key = 200000;
            if (key != subFor) {
                subFor = key;
                subtitle = Category.SETTINGS.subtitle;
            }
        } else {
            Category c = window.category();
            int total = ModuleManager.in(c).size(), on = ModuleManager.enabledCount(c);
            key = c.ordinal() * 10000 + total * 100 + on;
            if (key != subFor) {
                subFor = key;
                subtitle = total + " modules  ·  " + on + " enabled";
            }
        }
        return subtitle;
    }

    boolean isDragHandle(float mx, float my, float x, float w) {
        return CustomRenderer.inside(mx, my, x, 0, w, HEIGHT)
                && !CustomRenderer.inside(mx, my, sx, sy, sw, sh)
                && !CustomRenderer.inside(mx, my, cx, cy, cs, cs);
    }

    boolean mouseClicked(float mx, float my, int button) {
        if (CustomRenderer.inside(mx, my, cx, cy, cs, cs) && button == 0) {
            window.requestClose();
            return true;
        }
        return search.mouseClicked(mx, my, button);
    }
}
