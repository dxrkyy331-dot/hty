package dev.lumen.gui.component;

import dev.lumen.anim.Animation;
import dev.lumen.gui.Widgets;

public final class ButtonComponent extends Component {
    private final String label;
    private final String icon;
    private final Widgets.Style style;
    private final Runnable action;
    private final Animation hover = new Animation(0f, 18f);
    private final Animation press = new Animation(0f, 30f);
    private float flash;

    public ButtonComponent(String label, String icon, Widgets.Style style, Runnable action) {
        this.label = label;
        this.icon = icon;
        this.style = style;
        this.action = action;
    }

    @Override
    public float render(float x, float y, float w, float mx, float my) {
        float bh = 24;
        bounds(x, y, w, bh);
        float hv = hover.animate(hovered(mx, my));
        flash = Math.max(0, flash - 0.08f);
        float p = press.animate(flash > 0 ? 1f : 0f);
        Widgets.button(x, y, w, bh, label, icon, style, hv, p);
        return bh;
    }

    @Override
    public boolean mouseClicked(float mx, float my, int button) {
        if (button == 0 && hovered(mx, my)) {
            flash = 1f;
            action.run();
            return true;
        }
        return false;
    }
}
