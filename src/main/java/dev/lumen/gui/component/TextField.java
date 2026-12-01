package dev.lumen.gui.component;

import dev.lumen.anim.Animation;
import dev.lumen.anim.AnimationManager;
import dev.lumen.gui.UI;
import dev.lumen.render.CustomRenderer;
import dev.lumen.render.IconManager;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;

/** Single-line text input with cursor, select-all, clipboard, word navigation and smooth focus styling. */
public final class TextField {
    public interface CharFilter {
        boolean allow(char c);
    }

    private String text = "";
    private int cursor;
    private boolean allSelected;
    private String placeholder = "";
    private String icon;
    private int maxLength = 64;
    private CharFilter filter = c -> true;
    private Consumer<String> onChange;
    private Runnable onSubmit;
    private boolean clearButton;
    private float size = 8.5f;

    private float x, y, w, h;
    private float scroll;
    private float cursorX;
    private boolean cursorDirty = true;
    private float lastTyped;
    private final Animation focusAnim = new Animation(0f, 16f);
    private final Animation hoverAnim = new Animation(0f, 18f);
    private final Animation clearAnim = new Animation(0f, 16f);
    private final Animation clearHover = new Animation(0f, 18f);

    public TextField placeholder(String p) { this.placeholder = p; return this; }

    public TextField icon(String i) { this.icon = i; return this; }

    public TextField maxLength(int m) { this.maxLength = m; return this; }

    public TextField filter(CharFilter f) { this.filter = f; return this; }

    public TextField onChange(Consumer<String> c) { this.onChange = c; return this; }

    public TextField onSubmit(Runnable r) { this.onSubmit = r; return this; }

    public TextField clearButton(boolean b) { this.clearButton = b; return this; }

    public TextField size(float s) { this.size = s; return this; }

    public String text() { return text; }

    public boolean focused() { return UI.focused == this; }

    public void focus() {
        UI.focused = this;
        cursor = text.length();
        cursorDirty = true;
    }

    public void unfocus() {
        if (UI.focused == this) UI.focused = null;
        allSelected = false;
    }

    /** Sets text without firing the change listener. */
    public void setText(String t) {
        if (t == null) t = "";
        if (t.length() > maxLength) t = t.substring(0, maxLength);
        text = t;
        cursor = Math.min(cursor, text.length());
        allSelected = false;
        cursorDirty = true;
    }

    private void changed(String t) {
        text = t;
        cursorDirty = true;
        lastTyped = AnimationManager.time();
        if (onChange != null) onChange.accept(text);
    }

    public float focusProgress() { return focusAnim.get(); }

    public void render(float x, float y, float w, float h, float mx, float my, boolean box) {
        this.x = x; this.y = y; this.w = w; this.h = h;
        boolean focused = focused();
        float f = focusAnim.animate(focused);
        float hv = hoverAnim.animate(CustomRenderer.inside(mx, my, x, y, w, h));
        float r = Math.min(ThemeManager.radius() * 0.75f, h / 2f);
        if (box) {
            if (ThemeManager.glow() && f > 0.01f) CustomRenderer.glow(x, y, w, h, r, 6, ColorUtil.withAlpha(ThemeManager.accent(), 0.22f * f));
            int bg = ColorUtil.lerp(ThemeManager.overlay(0.045f + hv * 0.02f), ThemeManager.overlay(0.07f), f);
            CustomRenderer.round(x, y, w, h, r, bg);
            CustomRenderer.border(x, y, w, h, r, 0.9f, ColorUtil.lerp(ThemeManager.border(), ColorUtil.withAlpha(ThemeManager.accent(), 0.85f), f));
        }
        float padL = 7, padR = 7;
        if (icon != null) {
            float is = Math.min(11, h - 8);
            IconManager.draw(icon, x + 7, y + (h - is) / 2f, is, ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.accent(), f));
            padL = 7 + is + 6;
        }
        float ca = clearAnim.animate(clearButton && !text.isEmpty());
        if (clearButton) padR = 7 + 12 * ca;
        float tx = x + padL, tw = w - padL - padR;
        if (cursorDirty) {
            cursorX = CustomRenderer.width(text.substring(0, Math.min(cursor, text.length())), size, false);
            cursorDirty = false;
        }
        if (cursorX - scroll > tw - 2) scroll = cursorX - tw + 2;
        if (cursorX - scroll < 0) scroll = cursorX;
        if (scroll < 0) scroll = 0;
        float ty = CustomRenderer.centerY(y, h, size);
        CustomRenderer.pushClip(tx - 1, y, tw + 2, h);
        if (text.isEmpty()) {
            CustomRenderer.text(placeholder, tx, ty, ColorUtil.mulAlpha(ThemeManager.textDim(), 0.75f), size, false);
        } else {
            if (allSelected && focused) {
                float sw = CustomRenderer.width(text, size, false);
                CustomRenderer.round(tx - scroll - 1, y + 4, sw + 2, h - 8, 2, ColorUtil.withAlpha(ThemeManager.accent(), 0.32f));
            }
            CustomRenderer.text(text, tx - scroll, ty, ThemeManager.text(), size, false);
        }
        if (focused) {
            float since = AnimationManager.time() - lastTyped;
            float blink = since < 0.5f ? 1f : (float) (Math.sin(AnimationManager.time() * 6.5) * 0.5 + 0.5);
            if (blink > 0.1f) CustomRenderer.rect(tx - scroll + cursorX, y + 4.5f, 0.9f, h - 9, ColorUtil.withAlpha(ThemeManager.accent(), blink));
        }
        CustomRenderer.popClip();
        if (clearButton && ca > 0.01f) {
            float cs = 10, cx = x + w - 7 - cs, cy = y + (h - cs) / 2f;
            float ch = clearHover.animate(CustomRenderer.inside(mx, my, cx - 2, cy - 2, cs + 4, cs + 4));
            float prev = CustomRenderer.alpha();
            CustomRenderer.setAlpha(prev * ca);
            CustomRenderer.circle(cx + cs / 2, cy + cs / 2, cs / 2 + 1, ThemeManager.overlay(0.08f + 0.08f * ch));
            IconManager.draw("close", cx + 2, cy + 2, cs - 4, ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.text(), ch));
            CustomRenderer.setAlpha(prev);
        }
    }

    public boolean mouseClicked(float mx, float my, int button) {
        if (clearButton && !text.isEmpty()) {
            float cs = 10, cx = x + w - 7 - cs, cy = y + (h - cs) / 2f;
            if (CustomRenderer.inside(mx, my, cx - 2, cy - 2, cs + 4, cs + 4)) {
                cursor = 0;
                scroll = 0;
                changed("");
                focus();
                return true;
            }
        }
        if (CustomRenderer.inside(mx, my, x, y, w, h)) {
            if (button == 1) {
                cursor = 0;
                changed("");
            }
            UI.focused = this;
            allSelected = false;
            float padL = icon != null ? 7 + Math.min(11, h - 8) + 6 : 7;
            float rel = mx - (x + padL) + scroll;
            int best = text.length();
            for (int i = 0; i <= text.length(); i++) {
                if (CustomRenderer.width(text.substring(0, i), size, false) >= rel) {
                    best = i;
                    if (i > 0) {
                        float a = CustomRenderer.width(text.substring(0, i - 1), size, false);
                        float b = CustomRenderer.width(text.substring(0, i), size, false);
                        if (rel - a < b - rel) best = i - 1;
                    }
                    break;
                }
            }
            cursor = best;
            cursorDirty = true;
            lastTyped = AnimationManager.time();
            return true;
        }
        if (focused()) unfocus();
        return false;
    }

    public boolean keyPressed(int key, int scan, int mods) {
        if (!focused()) return false;
        boolean ctrl = Screen.hasControlDown();
        switch (key) {
            case GLFW.GLFW_KEY_ESCAPE -> unfocus();
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                if (onSubmit != null) onSubmit.run();
            }
            case GLFW.GLFW_KEY_BACKSPACE -> {
                if (allSelected) {
                    allSelected = false;
                    cursor = 0;
                    changed("");
                } else if (cursor > 0) {
                    int from = ctrl ? wordLeft(cursor) : cursor - 1;
                    String t = text.substring(0, from) + text.substring(cursor);
                    cursor = from;
                    changed(t);
                }
            }
            case GLFW.GLFW_KEY_DELETE -> {
                if (allSelected) {
                    allSelected = false;
                    cursor = 0;
                    changed("");
                } else if (cursor < text.length()) {
                    int to = ctrl ? wordRight(cursor) : cursor + 1;
                    changed(text.substring(0, cursor) + text.substring(to));
                }
            }
            case GLFW.GLFW_KEY_LEFT -> move(ctrl ? wordLeft(cursor) : Math.max(0, cursor - 1));
            case GLFW.GLFW_KEY_RIGHT -> move(ctrl ? wordRight(cursor) : Math.min(text.length(), cursor + 1));
            case GLFW.GLFW_KEY_HOME -> move(0);
            case GLFW.GLFW_KEY_END -> move(text.length());
            case GLFW.GLFW_KEY_A -> {
                if (ctrl) {
                    allSelected = !text.isEmpty();
                    cursor = text.length();
                    cursorDirty = true;
                }
            }
            case GLFW.GLFW_KEY_C -> {
                if (ctrl && !text.isEmpty()) MinecraftClient.getInstance().keyboard.setClipboard(text);
            }
            case GLFW.GLFW_KEY_X -> {
                if (ctrl && !text.isEmpty()) {
                    MinecraftClient.getInstance().keyboard.setClipboard(text);
                    cursor = 0;
                    allSelected = false;
                    changed("");
                }
            }
            case GLFW.GLFW_KEY_V -> {
                if (ctrl) insert(MinecraftClient.getInstance().keyboard.getClipboard());
            }
            default -> {
            }
        }
        return true;
    }

    public boolean charTyped(char c, int mods) {
        if (!focused()) return false;
        if (c < 32 || c == 127 || !filter.allow(c)) return true;
        insert(String.valueOf(c));
        return true;
    }

    private void insert(String s) {
        if (s == null || s.isEmpty()) return;
        StringBuilder clean = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 32 && c != 127 && filter.allow(c)) clean.append(c);
        }
        String base = allSelected ? "" : text;
        int pos = allSelected ? 0 : cursor;
        allSelected = false;
        int room = maxLength - base.length();
        if (room <= 0) return;
        String add = clean.length() > room ? clean.substring(0, room) : clean.toString();
        String t = base.substring(0, pos) + add + base.substring(pos);
        cursor = pos + add.length();
        changed(t);
    }

    private void move(int to) {
        allSelected = false;
        cursor = to;
        cursorDirty = true;
        lastTyped = AnimationManager.time();
    }

    private int wordLeft(int from) {
        int i = from;
        while (i > 0 && text.charAt(i - 1) == ' ') i--;
        while (i > 0 && text.charAt(i - 1) != ' ') i--;
        return i;
    }

    private int wordRight(int from) {
        int i = from, n = text.length();
        while (i < n && text.charAt(i) == ' ') i++;
        while (i < n && text.charAt(i) != ' ') i++;
        return i;
    }
}
