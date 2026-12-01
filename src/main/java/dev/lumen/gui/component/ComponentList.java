package dev.lumen.gui.component;

import dev.lumen.anim.Animation;
import dev.lumen.render.CustomRenderer;

import java.util.ArrayList;
import java.util.List;

/** Vertical stack of components; hidden components collapse and fade smoothly. */
public final class ComponentList {
    private final List<Component> items = new ArrayList<>();
    private final List<Animation> vis = new ArrayList<>();
    private final List<Float> lastH = new ArrayList<>();
    private float gap = 4;

    public ComponentList gap(float g) { this.gap = g; return this; }

    public void add(Component c) {
        items.add(c);
        vis.add(new Animation(c.visible() ? 1f : 0f, 16f));
        lastH.add(22f);
    }

    public void clear() {
        items.clear();
        vis.clear();
        lastH.clear();
    }

    public boolean isEmpty() { return items.isEmpty(); }

    public List<Component> items() { return items; }

    public float render(float x, float y, float w, float mx, float my) {
        float cy = y;
        for (int i = 0; i < items.size(); i++) {
            Component c = items.get(i);
            float v = vis.get(i).animate(c.visible());
            if (v <= 0.005f) continue;
            if (v < 0.999f) {
                float fullH = lastH.get(i);
                float shownH = (fullH + gap) * v;
                float prev = CustomRenderer.alpha();
                CustomRenderer.setAlpha(prev * v);
                CustomRenderer.pushClip(x - 8, cy, w + 16, shownH);
                float hh = c.render(x, cy, w, mx, my);
                CustomRenderer.popClip();
                CustomRenderer.setAlpha(prev);
                lastH.set(i, hh);
                cy += shownH;
            } else {
                float hh = c.render(x, cy, w, mx, my);
                lastH.set(i, hh);
                cy += hh + gap;
            }
        }
        return Math.max(0, cy - y - gap);
    }

    public boolean mouseClicked(float mx, float my, int button) {
        for (int i = 0; i < items.size(); i++) {
            Component c = items.get(i);
            if (c.visible() && c.mouseClicked(mx, my, button)) return true;
        }
        return false;
    }

    public void mouseReleased(float mx, float my, int button) {
        for (Component c : items) c.mouseReleased(mx, my, button);
    }

    public boolean keyPressed(int key, int scan, int mods) {
        for (Component c : items) if (c.visible() && c.keyPressed(key, scan, mods)) return true;
        return false;
    }

    public boolean charTyped(char ch, int mods) {
        for (Component c : items) if (c.visible() && c.charTyped(ch, mods)) return true;
        return false;
    }
}
