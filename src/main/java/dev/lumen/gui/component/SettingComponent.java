package dev.lumen.gui.component;

import dev.lumen.anim.Animation;
import dev.lumen.gui.UI;
import dev.lumen.render.CustomRenderer;
import dev.lumen.setting.Setting;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;

/** Component bound to a {@link Setting}: label, tooltip, hover state. */
public abstract class SettingComponent<S extends Setting<?>> extends Component {
    protected final S setting;
    protected final Animation hover = new Animation(0f, 18f);

    protected SettingComponent(S setting) {
        this.setting = setting;
    }

    @Override
    public boolean visible() { return setting.visible(); }

    protected void label(float x, float y, float rowH, float mx, float my, float hv) {
        float size = 8.5f;
        float ty = CustomRenderer.centerY(y, rowH, size);
        float lw = CustomRenderer.text(setting.name(), x, ty, ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.text(), 0.55f + 0.45f * hv), size, false);
        if (CustomRenderer.inside(mx, my, x, y, lw + 4, rowH)) UI.tooltip(setting.description());
    }
}
