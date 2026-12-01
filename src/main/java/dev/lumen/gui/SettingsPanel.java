package dev.lumen.gui;

import dev.lumen.anim.Animation;
import dev.lumen.anim.Easing;
import dev.lumen.anim.Tween;
import dev.lumen.gui.component.ButtonComponent;
import dev.lumen.gui.component.ComponentList;
import dev.lumen.gui.component.Components;
import dev.lumen.gui.component.KeybindComponent;
import dev.lumen.gui.component.SectionComponent;
import dev.lumen.gui.component.ToggleRow;
import dev.lumen.module.Module;
import dev.lumen.notify.NotificationManager;
import dev.lumen.render.CustomRenderer;
import dev.lumen.render.IconManager;
import dev.lumen.setting.Setting;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;

import java.util.List;

/** Floating sheet that slides in from the right with a module's settings. */
public final class SettingsPanel {
    public static final float WIDTH = 238;

    private Module module;
    private final Tween anim = new Tween(0.3f, Easing.OUT_QUINT);
    private final ComponentList list = new ComponentList().gap(5);
    private final Animation scroll = new Animation(0f, 16f);
    private final Animation closeHover = new Animation(0f, 18f);
    private final Animation enabledAnim = new Animation(0f, 14f);
    private float scrollTarget;
    private float contentH;
    private List<String> descLines;
    private float px, py, pw, ph, bodyY, bodyH, closeX, closeY;
    private boolean hasSettings;

    public SettingsPanel() {
        anim.reset(0f);
        anim.setDirection(false);
    }

    public void open(Module m) {
        if (module != m) {
            module = m;
            list.clear();
            list.add(new ToggleRow("Enabled", "Turn this module on or off", m::enabled, v -> m.setEnabled(v, true), () -> true).bold());
            list.add(new KeybindComponent(m.keybind));
            hasSettings = !m.settings().isEmpty();
            if (hasSettings) {
                list.add(new SectionComponent("Settings"));
                for (Setting<?> s : m.settings()) list.add(Components.create(s));
            }
            list.add(new SectionComponent("Actions"));
            list.add(new ButtonComponent("Reset to defaults", "reset", Widgets.Style.DANGER, () ->
                    ConfirmDialog.confirm("Reset " + m.name() + "?", "All settings and the keybind of this module will return to their default values.", "Reset", true, () -> {
                        m.resetSettings();
                        NotificationManager.push(m.name(), "Settings reset to defaults", NotificationManager.Type.INFO);
                    })));
            descLines = null;
            scroll.set(0);
            scrollTarget = 0;
            enabledAnim.set(m.enabled() ? 1f : 0f);
        }
        anim.setDirection(true);
    }

    public void close() {
        anim.setDirection(false);
        if (UI.focused != null) UI.focused = null;
        if (UI.keyCapture != null) UI.keyCapture = null;
    }

    public boolean isOpen() { return anim.forward(); }

    public boolean visible() { return anim.linear() > 0f; }

    public Module module() { return module; }

    /** Area = window rectangle in local coordinates. */
    public void render(float winW, float winH, float mx, float my) {
        float p = anim.update();
        if (anim.linear() <= 0f || module == null) return;
        float lin = anim.linear();
        float prev = CustomRenderer.alpha();
        // dim everything to the right of the sidebar
        CustomRenderer.setAlpha(prev * lin);
        float wr = ThemeManager.radius() + 2;
        CustomRenderer.round(Sidebar.WIDTH, 0, winW - Sidebar.WIDTH, winH, 0, wr, wr, 0, 0x59000000);
        CustomRenderer.setAlpha(prev);

        pw = WIDTH;
        ph = winH - 16;
        px = winW - pw - 8 + (1 - p) * (pw + 24);
        py = 8;
        float r = ThemeManager.radius() + 1;
        CustomRenderer.setAlpha(prev * Math.min(1f, lin * 1.6f));
        if (ThemeManager.shadows()) CustomRenderer.shadow(px, py + 4, pw, ph, r, 26, ThemeManager.shadowColor());
        CustomRenderer.roundV(px, py, pw, ph, r, ColorUtil.lerp(ThemeManager.panel(), ThemeManager.panelHover(), 0.4f), ThemeManager.panel());
        CustomRenderer.border(px, py, pw, ph, r, 1f, ThemeManager.border());

        // header
        float pad = 16;
        float en = enabledAnim.animate(module.enabled());
        float is = 32, ix = px + pad, iy = py + pad;
        CustomRenderer.round(ix, iy, is, is, Math.min(r, 9), ThemeManager.overlay(0.07f));
        if (en > 0.01f) {
            float a2 = CustomRenderer.alpha();
            CustomRenderer.setAlpha(a2 * en);
            CustomRenderer.round4(ix, iy, is, is, Math.min(r, 9), ThemeManager.accent(), ColorUtil.lerp(ThemeManager.accent(), ThemeManager.accent2(), 0.5f),
                    ThemeManager.accent2(), ColorUtil.lerp(ThemeManager.accent(), ThemeManager.accent2(), 0.5f));
            CustomRenderer.setAlpha(a2);
        }
        IconManager.draw(module.icon(), ix + 8, iy + 8, 16, ColorUtil.lerp(ThemeManager.text(), ThemeManager.onAccent(), en));
        CustomRenderer.text(module.name(), ix + is + 10, iy + 4, ThemeManager.text(), 11f, true);
        CustomRenderer.text(module.category().displayName + (module.enabled() ? "  ·  Enabled" : "  ·  Disabled"), ix + is + 10, iy + 19, ThemeManager.textDim(), 7.2f, false);
        closeX = px + pw - 12 - 20;
        closeY = py + 12;
        float ch = closeHover.animate(CustomRenderer.inside(mx, my, closeX, closeY, 20, 20));
        Widgets.iconButton(closeX, closeY, 20, "close", ch, false);

        float textW = pw - pad * 2;
        if (descLines == null) descLines = TextUtil.wrap(module.description(), textW, 8f, false);
        float dy = iy + is + 10;
        for (String l : descLines) {
            CustomRenderer.text(l, px + pad, dy, ThemeManager.textDim(), 8f, false);
            dy += 10.5f;
        }
        bodyY = dy + 8;
        CustomRenderer.rect(px + pad, bodyY - 4, textW, 0.7f, ThemeManager.overlay(0.06f));
        bodyH = py + ph - bodyY - 6;

        // body
        float maxScroll = Math.max(0, contentH - bodyH + 10);
        scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget));
        float s = scroll.animate(scrollTarget);
        boolean inBody = CustomRenderer.inside(mx, my, px, bodyY, pw, bodyH);
        float bmx = inBody ? mx : -10000, bmy = inBody ? my : -10000;
        CustomRenderer.pushClip(px + 1, bodyY, pw - 2, bodyH);
        contentH = list.render(px + pad, bodyY + 4 - s, textW, bmx, bmy) + 8;
        if (!hasSettings) {
            // list already shows enable + keybind; add a gentle hint
        }
        CustomRenderer.popClip();
        // fade edges when scrollable
        if (s > 1) CustomRenderer.rectV(px + 1, bodyY, pw - 2, 10, ColorUtil.withAlpha(ThemeManager.panel(), 0.9f), ColorUtil.withAlpha(ThemeManager.panel(), 0f));
        if (maxScroll > 1) {
            float trackH = bodyH - 8;
            float thumbH = Math.max(18, trackH * bodyH / contentH);
            float thumbY = bodyY + 4 + (trackH - thumbH) * (s / maxScroll);
            CustomRenderer.round(px + pw - 5, thumbY, 2.5f, thumbH, 1.25f, ThemeManager.overlay(0.18f));
        }
        CustomRenderer.setAlpha(prev);
    }

    public boolean contains(float mx, float my) {
        return CustomRenderer.inside(mx, my, px, py, pw, ph);
    }

    public boolean mouseClicked(float mx, float my, int button) {
        if (!isOpen()) return false;
        if (!contains(mx, my)) {
            close();
            return true;
        }
        if (CustomRenderer.inside(mx, my, closeX, closeY, 20, 20)) {
            close();
            return true;
        }
        if (CustomRenderer.inside(mx, my, px, bodyY, pw, bodyH)) list.mouseClicked(mx, my, button);
        else if (UI.focused != null) UI.focused = null;
        return true;
    }

    public void mouseReleased(float mx, float my, int button) {
        list.mouseReleased(mx, my, button);
    }

    public boolean scroll(float mx, float my, double amount) {
        if (!isOpen() || !contains(mx, my)) return false;
        scrollTarget -= (float) amount * 28f;
        return true;
    }

    public boolean keyPressed(int key, int scan, int mods) { return isOpen() && list.keyPressed(key, scan, mods); }

    public boolean charTyped(char c, int mods) { return isOpen() && list.charTyped(c, mods); }
}
