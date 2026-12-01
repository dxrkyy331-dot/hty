package dev.lumen.gui.component;

import dev.lumen.render.CustomRenderer;

/** Base class for interactive GUI components laid out vertically. */
public abstract class Component {
    protected float x, y, w, h;

    /** Draws at (x, y) with width w and returns the height used this frame. */
    public abstract float render(float x, float y, float w, float mx, float my);

    public boolean mouseClicked(float mx, float my, int button) { return false; }

    public void mouseReleased(float mx, float my, int button) {}

    public boolean keyPressed(int key, int scan, int mods) { return false; }

    public boolean charTyped(char c, int mods) { return false; }

    public boolean visible() { return true; }

    protected boolean hovered(float mx, float my) {
        return CustomRenderer.inside(mx, my, x, y, w, h);
    }

    protected void bounds(float x, float y, float w, float h) {
        this.x = x; this.y = y; this.w = w; this.h = h;
    }
}
