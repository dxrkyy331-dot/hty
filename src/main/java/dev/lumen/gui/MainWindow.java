package dev.lumen.gui;

import dev.lumen.HudBridge;
import dev.lumen.anim.Animation;
import dev.lumen.anim.Easing;
import dev.lumen.anim.Tween;
import dev.lumen.config.ConfigurationManager;
import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.module.ModuleManager;
import dev.lumen.render.CustomRenderer;
import dev.lumen.render.IconManager;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** The main ClickGUI window: frame, sidebar, top bar, scrollable content and the settings sheet. */
public final class MainWindow {
    private final ClickGuiScreen screen;
    final Sidebar sidebar;
    final TopBar topBar;
    final SettingsPanel settings = new SettingsPanel();
    private final AppearancePage appearance = new AppearancePage();
    private final Map<Module, ModuleCard> cards = new IdentityHashMap<>();
    private final List<ModuleCard> visible = new ArrayList<>();
    private Category category;
    private String query = "";
    private boolean dirty = true;
    private boolean stagger = true;
    private final Animation scroll = new Animation(0f, 15f);
    private float scrollTarget, contentH;
    private final Tween contentFade = new Tween(0.3f, Easing.OUT_CUBIC);
    private float w, h, cX, cY, cW, cH;
    private static final float GAP = 10;

    MainWindow(ClickGuiScreen screen) {
        this.screen = screen;
        Category c;
        try {
            c = Category.valueOf(ConfigurationManager.lastCategory);
        } catch (IllegalArgumentException e) {
            c = Category.COMBAT;
        }
        category = c;
        for (Module m : ModuleManager.all()) cards.put(m, new ModuleCard(m));
        sidebar = new Sidebar(this);
        topBar = new TopBar(this);
    }

    // ---- state ----------------------------------------------------------------------------------------------------

    public Category category() { return category; }

    public boolean searching() { return !query.isEmpty(); }

    public int resultCount() { return visible.size(); }

    void selectCategory(Category c) {
        boolean wasSearching = searching();
        if (wasSearching) {
            topBar.search.setText("");
            topBar.search.unfocus();
            query = "";
        }
        if (c == category && !wasSearching) return;
        category = c;
        ConfigurationManager.lastCategory = c.name();
        dirty = true;
        stagger = true;
        scrollTarget = 0;
        scroll.set(0);
        contentFade.reset(0f);
        contentFade.setDirection(true);
        settings.close();
    }

    void onSearch(String text) {
        String q = text.trim().toLowerCase();
        if (q.equals(query)) return;
        boolean entering = query.isEmpty() != q.isEmpty();
        query = q;
        dirty = true;
        scrollTarget = 0;
        if (entering) {
            stagger = true;
            contentFade.reset(0.2f);
            contentFade.setDirection(true);
        }
    }

    void requestClose() { screen.close(); }

    void openHudEditor() { HudBridge.openHudEditor(); }

    void onOpen() {
        contentFade.reset(0f);
        contentFade.setDirection(true);
        stagger = true;
        dirty = true;
    }

    private void rebuild() {
        for (ModuleCard c : visible) c.inList = false;
        List<ModuleCard> previous = new ArrayList<>(visible);
        visible.clear();
        if (searching()) {
            // ranked: name prefix, name contains, category, description
            for (Module m : ModuleManager.all()) if (m.searchName.startsWith(query)) add(m);
            for (Module m : ModuleManager.all()) if (m.searchName.contains(query)) add(m);
            for (Module m : ModuleManager.all()) if (m.category().searchKey.contains(query)) add(m);
            for (Module m : ModuleManager.all()) if (m.searchDescription.contains(query)) add(m);
        } else if (category != Category.SETTINGS) {
            for (Module m : ModuleManager.in(category)) add(m);
        }
        for (ModuleCard c : visible) c.needsEnter = stagger || !previous.contains(c);
        dirty = false;
    }

    private void add(Module m) {
        ModuleCard c = cards.get(m);
        if (!c.inList) {
            c.inList = true;
            visible.add(c);
        }
    }

    // ---- render ---------------------------------------------------------------------------------------------------

    private int bgAt(float y) {
        return ColorUtil.lerp(ThemeManager.bg(), ThemeManager.bg2(), Math.max(0, Math.min(1, y / h)));
    }

    void render(float w, float h, float mx, float my) {
        this.w = w;
        this.h = h;
        if (dirty) rebuild();
        float r = ThemeManager.radius() + 2;
        if (ThemeManager.shadows()) CustomRenderer.shadow(0, 8, w, h, r, 40, ThemeManager.shadowColor());
        CustomRenderer.roundV(0, 0, w, h, r, ThemeManager.bg(), ThemeManager.bg2());
        if (ThemeManager.GRADIENTS.on()) {
            // faint accent light in the top-right corner
            CustomRenderer.round4(Sidebar.WIDTH, 0, w - Sidebar.WIDTH, h * 0.6f, r, 0x00000000,
                    ColorUtil.withAlpha(ThemeManager.accent(), ThemeManager.light() ? 0.05f : 0.07f), 0x00000000, 0x00000000);
        }
        boolean panel = settings.isOpen();
        float smx = panel ? -10000 : mx, smy = panel ? -10000 : my;
        sidebar.render(h, smx, smy);

        cX = Sidebar.WIDTH + 16;
        cY = TopBar.HEIGHT + 12;
        cW = w - Sidebar.WIDTH - 32;
        cH = h - cY - 12;
        topBar.render(Sidebar.WIDTH, w - Sidebar.WIDTH, smx, smy);

        boolean inContent = !panel && !UI.modal() && CustomRenderer.inside(mx, my, cX - 4, cY - 4, cW + 8, cH + 8);
        float cmx = inContent ? mx : -10000, cmy = inContent ? my : -10000;
        float p = contentFade.update();
        float maxScroll = Math.max(0, contentH - cH);
        scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget));
        float s = scroll.animate(scrollTarget);
        float off = (1 - p) * 10;
        float prev = CustomRenderer.alpha();
        CustomRenderer.setAlpha(prev * (0.15f + 0.85f * p));
        CustomRenderer.pushClip(cX - 8, cY - 4, cW + 16, cH + 8);
        if (!searching() && category == Category.SETTINGS) {
            contentH = appearance.render(cX, cY - s + off, cW, cmx, cmy);
        } else {
            renderCards(s, off, cmx, cmy);
        }
        CustomRenderer.popClip();
        CustomRenderer.setAlpha(prev);

        // edge fades and scrollbar
        if (s > 1) CustomRenderer.rectV(cX - 8, cY - 4, cW + 16, 14, bgAt(cY), bgAt(cY) & 0x00FFFFFF);
        if (s < maxScroll - 1) CustomRenderer.rectV(cX - 8, cY + cH - 10, cW + 16, 14, bgAt(cY + cH) & 0x00FFFFFF, bgAt(cY + cH));
        if (maxScroll > 1) {
            float trackH = cH;
            float thumbH = Math.max(24, trackH * cH / contentH);
            float thumbY = cY + (trackH - thumbH) * (s / maxScroll);
            CustomRenderer.round(w - 9, thumbY, 3, thumbH, 1.5f, ThemeManager.overlay(inContent ? 0.2f : 0.1f));
        }

        settings.render(w, h, mx, my);
        CustomRenderer.border(0, 0, w, h, r, 1f, ThemeManager.border());
    }

    private void renderCards(float s, float off, float mx, float my) {
        int cols = cW > 560 ? 3 : 2;
        float cardW = (cW - GAP * (cols - 1)) / cols;
        String q = searching() ? query : null;
        for (int i = 0; i < visible.size(); i++) {
            ModuleCard c = visible.get(i);
            float tx = cX + (i % cols) * (cardW + GAP);
            float ty = cY + (i / cols) * (ModuleCard.HEIGHT + GAP) - s + off;
            if (c.needsEnter) {
                c.enter(tx, ty, i);
                c.needsEnter = false;
            }
            c.render(tx, ty, cardW, mx, my, q, searching());
        }
        stagger = false;
        int rows = (visible.size() + cols - 1) / cols;
        contentH = rows == 0 ? 0 : rows * (ModuleCard.HEIGHT + GAP) - GAP + 4;
        if (visible.isEmpty()) {
            float cy = cY + cH / 2 - 30;
            float cx = cX + cW / 2;
            CustomRenderer.circle(cx, cy, 20, ThemeManager.overlay(0.05f));
            IconManager.draw("search", cx - 9, cy - 9, 18, ThemeManager.textDim());
            CustomRenderer.textCentered("Nothing found", cx, cy + 30, ThemeManager.text(), 10f, true);
            CustomRenderer.textCentered("Try a module name, a description keyword or a category", cx, cy + 44, ThemeManager.textDim(), 7.5f, false);
        }
    }

    // ---- input ----------------------------------------------------------------------------------------------------

    boolean isDragHandle(float mx, float my) {
        if (settings.isOpen()) return false;
        return sidebar.isDragHandle(mx, my) || topBar.isDragHandle(mx, my, Sidebar.WIDTH, w - Sidebar.WIDTH);
    }

    boolean contains(float mx, float my) {
        return CustomRenderer.inside(mx, my, 0, 0, w, h);
    }

    void mouseClicked(float mx, float my, int button) {
        if (settings.isOpen()) {
            settings.mouseClicked(mx, my, button);
            return;
        }
        if (topBar.mouseClicked(mx, my, button)) return;
        if (sidebar.mouseClicked(mx, my, button)) return;
        if (!CustomRenderer.inside(mx, my, cX - 4, cY - 4, cW + 8, cH + 8)) return;
        if (!searching() && category == Category.SETTINGS) {
            appearance.mouseClicked(mx, my, button);
            return;
        }
        for (ModuleCard c : visible) {
            int res = c.click(mx, my, button);
            if (res == 0) continue;
            switch (res) {
                case 1 -> c.module.toggle();
                case 2 -> settings.open(c.module);
                case 3 -> UI.keyCapture = c;
                default -> {
                }
            }
            return;
        }
    }

    void mouseReleased(float mx, float my, int button) {
        appearance.mouseReleased(mx, my, button);
        settings.mouseReleased(mx, my, button);
    }

    void scroll(float mx, float my, double amount) {
        if (settings.scroll(mx, my, amount)) return;
        if (CustomRenderer.inside(mx, my, Sidebar.WIDTH, TopBar.HEIGHT, w - Sidebar.WIDTH, h - TopBar.HEIGHT)) scrollTarget -= (float) amount * 34f;
    }

    boolean keyPressed(int key, int scan, int mods) {
        if (settings.isOpen()) return settings.keyPressed(key, scan, mods);
        if (!searching() && category == Category.SETTINGS) return appearance.keyPressed(key, scan, mods);
        return false;
    }

    boolean charTyped(char c, int mods) {
        if (settings.isOpen()) return settings.charTyped(c, mods);
        if (!searching() && category == Category.SETTINGS) return appearance.charTyped(c, mods);
        return false;
    }
}
