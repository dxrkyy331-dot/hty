package dev.lumen.gui;

import dev.lumen.anim.Animation;
import dev.lumen.anim.AnimationManager;
import dev.lumen.gui.component.TextField;
import dev.lumen.render.CustomRenderer;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;

import java.util.List;

/** Interaction state shared by the ClickGUI and the HUD editor: focus, key capture, dialogs and tooltips. */
public final class UI {
    private UI() {}

    /** Receives the next key press (keybind editors). Return true when the capture is finished. */
    public interface KeyCapture {
        boolean capture(int key);
    }

    public static TextField focused;
    public static KeyCapture keyCapture;
    public static ConfirmDialog dialog;
    public static boolean leftDown;

    private static String candidate;
    private static String shown;
    private static float hoverTime;
    private static final Animation TIP = new Animation(0f, 16f);
    private static List<String> tipLines;
    private static String tipLinesFor;
    private static float tipW;

    public static void beginFrame() {
        candidate = null;
    }

    public static void tooltip(String text) {
        if (text != null && !text.isEmpty()) candidate = text;
    }

    public static boolean modal() {
        return dialog != null;
    }

    public static void openDialog(ConfirmDialog d) {
        focused = null;
        keyCapture = null;
        dialog = d;
        d.onOpen();
    }

    public static void reset() {
        focused = null;
        keyCapture = null;
        dialog = null;
        leftDown = false;
        TIP.set(0f);
        shown = null;
    }

    /** Draws tooltip and dialog on top of everything (local coordinates of the given area). */
    public static void renderOverlays(float areaX, float areaY, float areaW, float areaH, float mx, float my) {
        renderTooltip(areaX, areaY, areaW, areaH, mx, my);
        if (dialog != null) {
            dialog.render(areaX, areaY, areaW, areaH, mx, my);
            if (dialog != null && dialog.finished()) dialog = null;
        }
    }

    private static void renderTooltip(float areaX, float areaY, float areaW, float areaH, float mx, float my) {
        if (dialog != null) candidate = null;
        if (candidate != null && candidate.equals(shown)) hoverTime += AnimationManager.rawDelta();
        else if (candidate != null) {
            if (TIP.get() < 0.05f) {
                shown = candidate;
                hoverTime = 0;
            } else if (!candidate.equals(shown)) {
                shown = candidate;
                hoverTime = 0.5f; // already showing a tooltip: switch instantly
            }
        } else {
            hoverTime = 0;
        }
        float a = TIP.animate(candidate != null && hoverTime > 0.45f);
        if (a <= 0.01f || shown == null) return;
        float size = 7.5f, pad = 6;
        if (!shown.equals(tipLinesFor)) {
            tipLinesFor = shown;
            tipLines = TextUtil.wrap(shown, 170, size, false);
            tipW = 0;
            for (String l : tipLines) tipW = Math.max(tipW, CustomRenderer.width(l, size, false));
        }
        float w = tipW + pad * 2, h = tipLines.size() * 10 + pad * 2 - 2;
        float x = mx + 10, y = my + 12;
        if (x + w > areaX + areaW - 4) x = mx - w - 6;
        if (y + h > areaY + areaH - 4) y = my - h - 6;
        float prev = CustomRenderer.alpha();
        CustomRenderer.setAlpha(prev * a);
        y += (1 - a) * 4;
        float r = Math.min(6, ThemeManager.radius());
        if (ThemeManager.shadows()) CustomRenderer.shadow(x, y + 2, w, h, r, 10, ColorUtil.mulAlpha(ThemeManager.shadowColor(), 0.7f));
        CustomRenderer.round(x, y, w, h, r, ColorUtil.lerp(ThemeManager.panelHover(), ThemeManager.c(ThemeManager.BG), 0.2f));
        CustomRenderer.border(x, y, w, h, r, 0.8f, ThemeManager.border());
        for (int i = 0; i < tipLines.size(); i++) {
            CustomRenderer.text(tipLines.get(i), x + pad, y + pad + i * 10, ThemeManager.text(), size, false);
        }
        CustomRenderer.setAlpha(prev);
    }
}
