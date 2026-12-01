package dev.lumen.gui.component;

import dev.lumen.render.CustomRenderer;
import dev.lumen.setting.TextSetting;

public final class TextInputComponent extends SettingComponent<TextSetting> {
    private final TextField field;
    private String lastValue;

    public TextInputComponent(TextSetting s) {
        super(s);
        field = new TextField().maxLength(s.maxLength()).placeholder(s.defaultValue().isEmpty() ? "Type here..." : s.defaultValue())
                .onChange(s::set).clearButton(true);
        field.setText(s.get());
        lastValue = s.get();
    }

    @Override
    public float render(float x, float y, float w, float mx, float my) {
        if (!setting.get().equals(lastValue) && !field.focused()) field.setText(setting.get());
        lastValue = setting.get();
        float hv = hover.animate(CustomRenderer.inside(mx, my, x, y, w, 40));
        label(x, y, 14, mx, my, hv);
        field.render(x, y + 16, w, 20, mx, my, true);
        bounds(x, y, w, 36);
        return 36;
    }

    @Override
    public boolean mouseClicked(float mx, float my, int button) { return field.mouseClicked(mx, my, button); }

    @Override
    public boolean keyPressed(int key, int scan, int mods) { return field.keyPressed(key, scan, mods); }

    @Override
    public boolean charTyped(char c, int mods) { return field.charTyped(c, mods); }
}
