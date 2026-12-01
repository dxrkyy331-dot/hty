package dev.lumen.gui;

import dev.lumen.anim.Animation;
import dev.lumen.anim.Easing;
import dev.lumen.anim.Tween;
import dev.lumen.gui.component.TextField;
import dev.lumen.render.CustomRenderer;
import dev.lumen.render.IconManager;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.function.Consumer;

/** Modal confirmation dialog, optionally with a text input (e.g. naming a layout). */
public final class ConfirmDialog {
    private final String title;
    private final String message;
    private final String confirmLabel;
    private final boolean danger;
    private final Runnable onConfirm;
    private Consumer<String> onInput;
    private TextField input;

    private final Tween anim = new Tween(0.22f, Easing.OUT_BACK);
    private boolean closing;
    private List<String> lines;
    private float x, y, w = 250, h;
    private float cbx, cby, bbx, bw = 78, bh = 22;
    private final Animation hoverConfirm = new Animation(0f, 18f);
    private final Animation hoverCancel = new Animation(0f, 18f);

    public ConfirmDialog(String title, String message, String confirmLabel, boolean danger, Runnable onConfirm) {
        this.title = title;
        this.message = message;
        this.confirmLabel = confirmLabel;
        this.danger = danger;
        this.onConfirm = onConfirm;
    }

    /** Adds a text field; the callback receives its value on confirm. */
    public ConfirmDialog withInput(String placeholder, String initial, Consumer<String> callback) {
        this.onInput = callback;
        this.input = new TextField().placeholder(placeholder).maxLength(32).onSubmit(this::confirm);
        this.input.setText(initial);
        return this;
    }

    void onOpen() {
        if (input != null) input.focus();
    }

    public static void confirm(String title, String message, String confirmLabel, boolean danger, Runnable action) {
        UI.openDialog(new ConfirmDialog(title, message, confirmLabel, danger, action));
    }

    public boolean finished() {
        return closing && anim.done();
    }

    private void close() {
        if (closing) return;
        closing = true;
        anim.setEasing(Easing.OUT_CUBIC);
        anim.setDuration(0.16f);
        anim.setDirection(false);
        if (input != null) input.unfocus();
    }

    private void confirm() {
        if (closing) return;
        if (input != null && onInput != null) onInput.accept(input.text());
        if (onConfirm != null) onConfirm.run();
        close();
    }

    public void render(float ax, float ay, float aw, float ah, float mx, float my) {
        float p = anim.update();
        float lin = anim.linear();
        float size = 8f;
        if (lines == null) lines = TextUtil.wrap(message, w - 32 - 26, size, false);
        h = 20 + 14 + lines.size() * 10 + (input != null ? 30 : 0) + 18 + bh + 16;
        x = ax + (aw - w) / 2f;
        y = ay + (ah - h) / 2f;
        float prev = CustomRenderer.alpha();
        CustomRenderer.setAlpha(prev * lin);
        CustomRenderer.rect(ax, ay, aw, ah, 0x73000000);
        CustomRenderer.pushScale(x + w / 2, y + h / 2, 0.9f + 0.1f * p);
        float r = Math.max(6, ThemeManager.radius());
        if (ThemeManager.shadows()) CustomRenderer.shadow(x, y + 6, w, h, r, 30, ThemeManager.shadowColor());
        CustomRenderer.roundV(x, y, w, h, r, ThemeManager.panel(), ColorUtil.lerp(ThemeManager.panel(), ThemeManager.c(ThemeManager.BG), 0.6f));
        CustomRenderer.border(x, y, w, h, r, 1f, ThemeManager.border());

        int accent = danger ? ThemeManager.danger() : ThemeManager.accent();
        float ix = x + 18, iy = y + 20;
        CustomRenderer.circle(ix + 10, iy + 10, 12, ColorUtil.withAlpha(accent, 0.14f));
        IconManager.draw(danger ? "warning" : (input != null ? "save" : "info"), ix + 3, iy + 3, 14, accent);
        float tx = ix + 32;
        CustomRenderer.text(title, tx, iy + 1, ThemeManager.text(), 10.5f, true);
        float ly = iy + 16;
        for (String l : lines) {
            CustomRenderer.text(l, tx, ly, ThemeManager.textDim(), size, false);
            ly += 10;
        }
        if (input != null) {
            input.render(tx, ly + 6, w - (tx - x) - 18, 22, mx, my, true);
            ly += 30;
        }
        cby = y + h - 16 - bh;
        cbx = x + w - 18 - bw;
        bbx = cbx - 8 - bw;
        float hc = hoverConfirm.animate(!closing && CustomRenderer.inside(mx, my, cbx, cby, bw, bh));
        float hb = hoverCancel.animate(!closing && CustomRenderer.inside(mx, my, bbx, cby, bw, bh));
        Widgets.button(bbx, cby, bw, bh, "Cancel", null, Widgets.Style.SECONDARY, hb, 0);
        Widgets.button(cbx, cby, bw, bh, confirmLabel, null, danger ? Widgets.Style.DANGER : Widgets.Style.PRIMARY, hc, 0);
        CustomRenderer.pop();
        CustomRenderer.setAlpha(prev);
    }

    public boolean mouseClicked(float mx, float my, int button) {
        if (closing) return true;
        if (input != null && input.mouseClicked(mx, my, button)) return true;
        if (CustomRenderer.inside(mx, my, cbx, cby, bw, bh)) {
            confirm();
        } else if (CustomRenderer.inside(mx, my, bbx, cby, bw, bh) || !CustomRenderer.inside(mx, my, x, y, w, h)) {
            close();
        }
        return true;
    }

    public boolean keyPressed(int key, int scan, int mods) {
        if (closing) return true;
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            close();
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            confirm();
            return true;
        }
        if (input != null) input.keyPressed(key, scan, mods);
        return true;
    }

    public boolean charTyped(char c, int mods) {
        if (input != null) input.charTyped(c, mods);
        return true;
    }
}
