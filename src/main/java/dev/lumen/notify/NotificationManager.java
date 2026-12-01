package dev.lumen.notify;

import dev.lumen.anim.AnimationManager;
import dev.lumen.anim.Animation;
import dev.lumen.anim.Easing;
import dev.lumen.module.Module;
import dev.lumen.module.impl.NotificationsModule;
import dev.lumen.module.ModuleManager;
import dev.lumen.render.CustomRenderer;
import dev.lumen.render.IconManager;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;

import java.util.ArrayList;
import java.util.List;

/** Animated toast notifications, stacked in the bottom-right corner. */
public final class NotificationManager {
    private NotificationManager() {}

    public enum Type { INFO, SUCCESS, WARNING, ENABLED, DISABLED }

    private static final class Notification {
        final String title;
        final String message;
        final Type type;
        final float duration;
        float age;
        final Animation y = new Animation(-1f, 16f);

        Notification(String title, String message, Type type, float duration) {
            this.title = title;
            this.message = message;
            this.type = type;
            this.duration = duration;
        }
    }

    private static final List<Notification> ACTIVE = new ArrayList<>();
    private static final int MAX = 5;
    private static final float W = 178, H = 40, GAP = 6;

    public static void push(String title, String message, Type type) {
        push(title, message, type, 2.6f);
    }

    public static void push(String title, String message, Type type, float seconds) {
        NotificationsModule settings = ModuleManager.get(NotificationsModule.class);
        if (settings != null && !settings.enabled() && type != Type.WARNING) return;
        if (settings != null) seconds *= settings.durationMultiplier();
        // collapse rapid repeats of the same title (e.g. toggling a module twice)
        for (Notification n : ACTIVE) {
            if (n.title.equals(title) && n.age < n.duration - 0.3f) {
                n.age = n.duration; // fade the old one out
            }
        }
        ACTIVE.add(new Notification(title, message, type, seconds));
        while (ACTIVE.size() > MAX + 3) ACTIVE.remove(0);
    }

    public static void moduleToggled(Module m) {
        push(m.name(), m.enabled() ? "Module enabled" : "Module disabled", m.enabled() ? Type.ENABLED : Type.DISABLED, 1.8f);
    }

    /** Renders in GUI-space; call between CustomRenderer.begin/end. */
    public static void render(float screenW, float screenH) {
        if (ACTIVE.isEmpty()) return;
        float dt = AnimationManager.delta();
        float baseY = screenH - 10;
        int visibleIndex = 0;
        for (int i = ACTIVE.size() - 1; i >= 0; i--) {
            Notification n = ACTIVE.get(i);
            n.age += dt;
            float fadeOut = n.duration + 0.35f;
            if (n.age >= fadeOut) {
                ACTIVE.remove(i);
                continue;
            }
            float targetY = baseY - H - visibleIndex * (H + GAP);
            if (n.y.get() < 0) n.y.set(targetY + 10);
            float y = n.y.animate(targetY);
            float in = Easing.OUT_BACK.apply(Math.min(1f, n.age / 0.38f));
            float out = n.age > n.duration ? Easing.OUT_CUBIC.apply(Math.min(1f, (n.age - n.duration) / 0.35f)) : 0f;
            float slide = (1f - in) * (W + 20) + out * (W + 20);
            float x = screenW - 10 - W + slide;
            float alpha = Math.min(1f, n.age / 0.18f) * (1f - out);
            draw(n, x, y, alpha);
            visibleIndex++;
            if (visibleIndex >= MAX) break;
        }
    }

    private static int color(Type t) {
        return switch (t) {
            case SUCCESS, ENABLED -> ThemeManager.accent();
            case DISABLED -> ThemeManager.textDim();
            case WARNING -> ThemeManager.warning();
            default -> ThemeManager.accent2();
        };
    }

    private static String icon(Type t) {
        return switch (t) {
            case ENABLED, SUCCESS -> "check";
            case DISABLED -> "close";
            case WARNING -> "warning";
            default -> "info";
        };
    }

    private static void draw(Notification n, float x, float y, float alpha) {
        float prev = CustomRenderer.alpha();
        CustomRenderer.setAlpha(prev * alpha);
        float r = Math.min(ThemeManager.radius(), 10);
        int accent = color(n.type);
        if (ThemeManager.shadows()) CustomRenderer.shadow(x, y + 2, W, H, r, 14, ColorUtil.mulAlpha(ThemeManager.shadowColor(), 0.8f));
        CustomRenderer.roundV(x, y, W, H, r, ColorUtil.withAlpha(ThemeManager.panel(), 0.97f), ColorUtil.withAlpha(ThemeManager.c(ThemeManager.BG), 0.97f));
        CustomRenderer.border(x, y, W, H, r, 1f, ColorUtil.withAlpha(ThemeManager.border(), 0.9f));
        // icon badge
        float bx = x + 9, by = y + 9;
        CustomRenderer.round(bx, by, 22, 22, 7, ColorUtil.withAlpha(accent, 0.16f));
        IconManager.draw(icon(n.type), bx + 5, by + 5, 12, accent);
        CustomRenderer.text(n.title, x + 39, y + 9, ThemeManager.text(), 9f, true);
        CustomRenderer.text(n.message, x + 39, y + 21, ThemeManager.textDim(), 7.5f, false);
        // progress
        float p = 1f - Math.min(1f, n.age / n.duration);
        float pw = (W - 2 * r) * p;
        CustomRenderer.round(x + r, y + H - 3, W - 2 * r, 1.6f, 0.8f, ThemeManager.overlay(0.06f));
        if (pw > 0.5f) CustomRenderer.roundH(x + r, y + H - 3, pw, 1.6f, 0.8f, accent, ThemeManager.accent2());
        CustomRenderer.setAlpha(prev);
    }
}
