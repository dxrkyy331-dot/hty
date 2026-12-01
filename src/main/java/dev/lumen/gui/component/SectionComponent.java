package dev.lumen.gui.component;

import dev.lumen.gui.Widgets;

public final class SectionComponent extends Component {
    private final String text;

    public SectionComponent(String text) {
        this.text = text.toUpperCase();
    }

    @Override
    public float render(float x, float y, float w, float mx, float my) {
        bounds(x, y, w, 16);
        Widgets.section(text, x, y + 6, w);
        return 16;
    }
}
