package dev.lumen.gui.component;

import dev.lumen.anim.Animation;
import dev.lumen.gui.UI;
import dev.lumen.gui.Widgets;
import dev.lumen.render.CustomRenderer;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Label with an animated toggle switch. Used for boolean settings and the module enable row. */
public final class ToggleRow extends Component {
    private final String label;
    private final String description;
    private final BooleanSupplier getter;
    private final Consumer<Boolean> setter;
    private final BooleanSupplier visibility;
    private final Animation on;
    private final Animation hover = new Animation(0f, 18f);
    private boolean bold;

    public ToggleRow(String label, String description, BooleanSupplier getter, Consumer<Boolean> setter, BooleanSupplier visibility) {
        this.label = label;
        this.description = description;
        this.getter = getter;
        this.setter = setter;
        this.visibility = visibility;
        this.on = new Animation(getter.getAsBoolean() ? 1f : 0f, 15f);
    }

    public ToggleRow bold() { this.bold = true; return this; }

    @Override
    public boolean visible() { return visibility.getAsBoolean(); }

    @Override
    public float render(float x, float y, float w, float mx, float my) {
        float rh = 22;
        bounds(x, y, w, rh);
        float hv = hover.animate(hovered(mx, my));
        float t = on.animate(getter.getAsBoolean());
        float size = 8.5f;
        float ty = CustomRenderer.centerY(y, rh, size);
        float lw = CustomRenderer.text(label, x, ty, ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.text(), bold ? 1f : 0.55f + 0.45f * hv), size, bold);
        if (description != null && CustomRenderer.inside(mx, my, x, y, lw + 4, rh)) UI.tooltip(description);
        Widgets.toggle(x + w - Widgets.SWITCH_W, y + (rh - Widgets.SWITCH_H) / 2f, t, hv);
        return rh;
    }

    @Override
    public boolean mouseClicked(float mx, float my, int button) {
        if (button == 0 && hovered(mx, my)) {
            setter.accept(!getter.getAsBoolean());
            return true;
        }
        return false;
    }
}
