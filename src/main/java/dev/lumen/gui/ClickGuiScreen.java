package dev.lumen.gui;

import dev.lumen.LumenClient;
import dev.lumen.anim.AnimationManager;
import dev.lumen.anim.Easing;
import dev.lumen.anim.Tween;
import dev.lumen.config.ConfigurationManager;
import dev.lumen.notify.NotificationManager;
import dev.lumen.render.CustomRenderer;
import dev.lumen.theme.ThemeManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Screen hosting the ClickGUI. Handles open/close animation, scaling, window dragging and input routing. */
public final class ClickGuiScreen extends Screen {
    private final MainWindow window;
    private final Tween open = new Tween(0.32f, Easing.OUT_BACK);
    private boolean closing;
    private boolean dragging;
    private float dragMouseX, dragMouseY, dragOffX, dragOffY;
    private float offX, offY;
    private float winW = 640, winH = 400, scale = 1f, tx, ty;

    public ClickGuiScreen() {
        super(Text.literal("Lumen ClickGUI"));
        window = new MainWindow(this);
        offX = ConfigurationManager.windowOffsetX;
        offY = ConfigurationManager.windowOffsetY;
    }

    public void prepareOpen() {
        closing = false;
        dragging = false;
        open.setEasing(Easing.OUT_BACK);
        open.setDuration(0.32f);
        open.reset(0f);
        open.setDirection(true);
        UI.reset();
        window.onOpen();
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // drawn in render() so it can fade with the window
    }

    private void layout() {
        float base = ThemeManager.scale();
        winW = Math.max(600, Math.min(720, width / base * 0.86f));
        winH = Math.max(360, Math.min(440, height / base * 0.84f));
        float fit = Math.min(1f, Math.min(width * 0.97f / (winW * base), height * 0.95f / (winH * base)));
        scale = base * fit;
    }

    private float lx(double mx) { return (float) ((mx - tx) / currentScale()); }

    private float ly(double my) { return (float) ((my - ty) / currentScale()); }

    private float currentScale = 1f;

    private float currentScale() { return currentScale; }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        AnimationManager.frame();
        ThemeManager.update();
        UI.beginFrame();
        float p = open.update();
        float lin = open.linear();
        layout();

        CustomRenderer.begin(ctx);
        if (ThemeManager.DIM_BACKGROUND.on()) {
            CustomRenderer.rectV(0, 0, width, height, (int) (0x70 * lin) << 24, (int) (0xA0 * lin) << 24);
        }

        if (dragging) {
            offX = dragOffX + (mouseX - dragMouseX);
            offY = dragOffY + (mouseY - dragMouseY);
        }
        float maxX = Math.max(0, (width - winW * scale) / 2f), maxY = Math.max(0, (height - winH * scale) / 2f);
        offX = Math.max(-maxX, Math.min(maxX, offX));
        offY = Math.max(-maxY, Math.min(maxY, offY));

        float sc = scale * (0.9f + 0.1f * p);
        currentScale = sc;
        float cx = width / 2f + offX, cy = height / 2f + offY + (1 - lin) * 12f;
        tx = cx - winW * sc / 2f;
        ty = cy - winH * sc / 2f;

        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate(tx, ty, 0f);
        m.scale(sc, sc, 1f);
        CustomRenderer.setTransform(tx, ty, sc);
        CustomRenderer.setAlpha(lin);
        float lmx = lx(mouseX), lmy = ly(mouseY);
        window.render(winW, winH, lmx, lmy);
        UI.renderOverlays(0, 0, winW, winH, lmx, lmy);
        CustomRenderer.flushAll();
        m.pop();
        CustomRenderer.setTransform(0, 0, 1f);
        CustomRenderer.setAlpha(1f);
        NotificationManager.render(width, height);
        CustomRenderer.end();
    }

    @Override
    public void tick() {
        if (closing && open.done() && client != null) client.setScreen(null);
    }

    @Override
    public void close() {
        if (closing) return;
        closing = true;
        dragging = false;
        open.setEasing(Easing.OUT_CUBIC);
        open.setDuration(0.18f);
        open.setDirection(false);
        UI.reset();
        persist();
    }

    @Override
    public void removed() {
        persist();
        UI.reset();
    }

    private void persist() {
        ConfigurationManager.windowOffsetX = offX;
        ConfigurationManager.windowOffsetY = offY;
        ConfigurationManager.save();
    }

    // ---- input ----------------------------------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (closing) return true;
        float mx = lx(mouseX), my = ly(mouseY);
        if (button == 0) UI.leftDown = true;
        UI.keyCapture = null;
        if (UI.dialog != null) {
            UI.dialog.mouseClicked(mx, my, button);
            return true;
        }
        if (button == 0 && window.isDragHandle(mx, my)) {
            dragging = true;
            dragMouseX = (float) mouseX;
            dragMouseY = (float) mouseY;
            dragOffX = offX;
            dragOffY = offY;
            if (UI.focused != null) UI.focused.unfocus();
            return true;
        }
        if (!window.contains(mx, my)) {
            if (UI.focused != null) UI.focused.unfocus();
            return true;
        }
        window.mouseClicked(mx, my, button);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            UI.leftDown = false;
            dragging = false;
        }
        window.mouseReleased(lx(mouseX), ly(mouseY), button);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (closing || UI.dialog != null) return true;
        window.scroll(lx(mouseX), ly(mouseY), verticalAmount);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (closing) return true;
        if (UI.keyCapture != null) {
            UI.KeyCapture capture = UI.keyCapture;
            if (capture.capture(keyCode)) UI.keyCapture = null;
            return true;
        }
        if (UI.dialog != null) return UI.dialog.keyPressed(keyCode, scanCode, modifiers);
        if (UI.focused != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                UI.focused.unfocus();
                return true;
            }
            UI.focused.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_F && hasControlDown()) {
            window.topBar.search.focus();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (window.settings.isOpen()) window.settings.close();
            else close();
            return true;
        }
        if (LumenClient.openGuiKey != null && LumenClient.openGuiKey.matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        window.keyPressed(keyCode, scanCode, modifiers);
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (closing) return true;
        if (UI.dialog != null) return UI.dialog.charTyped(chr, modifiers);
        if (UI.focused != null) return UI.focused.charTyped(chr, modifiers);
        if (window.charTyped(chr, modifiers)) return true;
        if (!window.settings.isOpen() && Character.isLetterOrDigit(chr)) {
            window.topBar.search.focus();
            window.topBar.search.charTyped(chr, modifiers);
        }
        return true;
    }
}
