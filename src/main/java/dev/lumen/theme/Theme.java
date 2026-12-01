package dev.lumen.theme;

/** Immutable colour preset. Colour order follows the index constants in {@link ThemeManager}. */
public final class Theme {
    public final String name;
    final int[] colors;

    public Theme(String name, int bg, int bg2, int sidebar, int panel, int panelHover, int border,
                 int accent, int accent2, int text, int textDim) {
        this.name = name;
        this.colors = new int[]{bg, bg2, sidebar, panel, panelHover, border, accent, accent2, text, textDim};
    }

    public int color(int index) { return colors[index]; }
}
