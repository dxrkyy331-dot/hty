package dev.lumen.theme;

import dev.lumen.anim.AnimationManager;
import dev.lumen.render.FontManager;
import dev.lumen.setting.BooleanSetting;
import dev.lumen.setting.ColorSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.setting.Setting;
import dev.lumen.util.ColorUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * Holds the user's appearance settings and the animated "live" palette that the GUI actually draws with.
 * Changing a colour or preset is applied instantly, and the live palette eases toward it so switches feel smooth.
 */
public final class ThemeManager {
    private ThemeManager() {}

    public static final int BG = 0, BG2 = 1, SIDEBAR = 2, PANEL = 3, PANEL_HOVER = 4, BORDER = 5,
            ACCENT = 6, ACCENT2 = 7, TEXT = 8, TEXT_DIM = 9, COUNT = 10;

    private static final String[] COLOR_NAMES = {
            "Background", "Background Gradient", "Sidebar", "Panel", "Panel Hover", "Border",
            "Accent", "Accent Secondary", "Text", "Text Secondary"
    };
    private static final String[] COLOR_DESCRIPTIONS = {
            "Main window background (top of the gradient)",
            "Bottom colour of the window gradient",
            "Navigation sidebar background",
            "Module cards and inner panels",
            "Cards while hovered",
            "Outlines and dividers",
            "Primary highlight colour",
            "Second colour of accent gradients",
            "Primary text colour",
            "Descriptions and secondary labels"
    };

    public static final List<Theme> PRESETS = List.of(
            new Theme("Midnight", 0xFF0E1020, 0xFF14172B, 0xFF0B0D1A, 0xFF181B30, 0xFF1F2340, 0xFF272B47, 0xFF7C5CFF, 0xFF4FC3FF, 0xFFF2F3FA, 0xFF8A8FB0),
            new Theme("Obsidian", 0xFF0C0C0E, 0xFF131316, 0xFF09090B, 0xFF17171B, 0xFF1E1E24, 0xFF27272E, 0xFFFF4D6D, 0xFFFF9E57, 0xFFF4F4F6, 0xFF8C8C96),
            new Theme("Aurora", 0xFF08151A, 0xFF0D1F24, 0xFF061115, 0xFF10252B, 0xFF153039, 0xFF1D3B43, 0xFF2EE6A6, 0xFF3BA7FF, 0xFFEAFBF7, 0xFF7FA6A3),
            new Theme("Sakura", 0xFF160E18, 0xFF1F1322, 0xFF120B14, 0xFF241628, 0xFF2D1C32, 0xFF3A2540, 0xFFFF7AC6, 0xFFB48CFF, 0xFFFBEFFA, 0xFFA88BA8),
            new Theme("Ember", 0xFF140E0A, 0xFF1C140E, 0xFF100B08, 0xFF221810, 0xFF2B1F15, 0xFF3A2A1C, 0xFFFFB020, 0xFFFF5E3A, 0xFFFFF6EC, 0xFFA8927E),
            new Theme("Arctic", 0xFFF4F6FB, 0xFFE8ECF5, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFF0F3F9, 0xFFDCE1EC, 0xFF3B82F6, 0xFF06B6D4, 0xFF141824, 0xFF6B7385),
            new Theme("Mono", 0xFF101113, 0xFF16171A, 0xFF0C0D0F, 0xFF1A1B1F, 0xFF212227, 0xFF2B2C32, 0xFFE5E7EB, 0xFF9CA3AF, 0xFFF5F5F5, 0xFF8B8D93)
    );

    public static final ColorSetting[] COLORS = new ColorSetting[COUNT];
    public static final ModeSetting FONT;
    public static final NumberSetting SCALE;
    public static final NumberSetting OPACITY;
    public static final NumberSetting RADIUS;
    public static final NumberSetting ANIMATION_SPEED;
    public static final BooleanSetting GRADIENTS;
    public static final BooleanSetting GLOW;
    public static final BooleanSetting DIM_BACKGROUND;
    public static final BooleanSetting SHADOWS;

    /** Settings shown in the "Interface" column of the appearance page. */
    public static final List<Setting<?>> INTERFACE = new ArrayList<>();

    private static String preset = "Midnight";
    private static final int[] LIVE = new int[COUNT];
    private static float liveScale = 1f;

    static {
        Theme def = PRESETS.get(0);
        for (int i = 0; i < COUNT; i++) {
            COLORS[i] = new ColorSetting(COLOR_NAMES[i], COLOR_DESCRIPTIONS[i], def.colors[i], false, false)
                    .onChange(v -> markCustom());
            LIVE[i] = def.colors[i];
        }
        String[] fonts = new String[FontManager.Family.values().length];
        for (int i = 0; i < fonts.length; i++) fonts[i] = FontManager.Family.values()[i].displayName;
        FONT = new ModeSetting("Font", "Typeface used across the interface", "Inter", fonts)
                .onChange(v -> FontManager.setFamily(FontManager.Family.byName(v)));
        SCALE = new NumberSetting("GUI Scale", "Size of the ClickGUI window", 1.0, 0.75, 1.5, 0.05, "x");
        OPACITY = new NumberSetting("Transparency", "Opacity of the window background", 0.96, 0.55, 1.0, 0.01);
        RADIUS = new NumberSetting("Corner Radius", "Roundness of panels and cards", 10, 0, 18, 1, "px");
        ANIMATION_SPEED = new NumberSetting("Animation Speed", "Multiplier for every interface animation", 1.0, 0.5, 2.0, 0.1, "x")
                .onChange(v -> AnimationManager.setSpeed(v.floatValue()));
        GRADIENTS = new BooleanSetting("Gradients", "Use subtle gradients on surfaces and accents", true);
        GLOW = new BooleanSetting("Accent Glow", "Soft glow around enabled elements", true);
        SHADOWS = new BooleanSetting("Shadows", "Drop shadows under the window and popups", true);
        DIM_BACKGROUND = new BooleanSetting("Dim Background", "Darken the game behind the ClickGUI", true);
        INTERFACE.add(FONT);
        INTERFACE.add(SCALE);
        INTERFACE.add(OPACITY);
        INTERFACE.add(RADIUS);
        INTERFACE.add(ANIMATION_SPEED);
        INTERFACE.add(GRADIENTS);
        INTERFACE.add(GLOW);
        INTERFACE.add(SHADOWS);
        INTERFACE.add(DIM_BACKGROUND);
    }

    private static boolean applying;

    public static void applyPreset(Theme t) {
        applying = true;
        preset = t.name;
        for (int i = 0; i < COUNT; i++) COLORS[i].set(t.colors[i]);
        applying = false;
    }

    public static String presetName() { return preset; }

    public static void setPresetName(String p) { preset = p; }

    /** Marks the palette as customised once a colour no longer matches its preset. */
    public static void markCustom() {
        if (applying) return;
        Theme t = preset(preset);
        if (t == null) return;
        for (int i = 0; i < COUNT; i++) {
            if (COLORS[i].get() != t.colors[i]) {
                preset = "Custom";
                return;
            }
        }
    }

    public static Theme preset(String name) {
        for (Theme t : PRESETS) if (t.name.equalsIgnoreCase(name)) return t;
        return null;
    }

    public static void resetAll() {
        applyPreset(PRESETS.get(0));
        for (Setting<?> s : INTERFACE) s.reset();
    }

    /** Eases the live palette toward the configured colours. Call once per frame. */
    public static void update() {
        float k = 1f - (float) Math.exp(-14f * AnimationManager.rawDelta());
        for (int i = 0; i < COUNT; i++) {
            int target = COLORS[i].get();
            if (LIVE[i] != target) {
                int next = ColorUtil.lerp(LIVE[i], target, k);
                LIVE[i] = next == LIVE[i] ? target : next;
            }
        }
        float s = SCALE.getFloat();
        liveScale += (s - liveScale) * k;
        if (Math.abs(liveScale - s) < 0.001f) liveScale = s;
    }

    public static void snap() {
        for (int i = 0; i < COUNT; i++) LIVE[i] = COLORS[i].get();
        liveScale = SCALE.getFloat();
    }

    // ---- accessors used by the renderer ---------------------------------------------------------------------------

    public static int c(int idx) { return LIVE[idx]; }

    public static int bg() { return ColorUtil.mulAlpha(LIVE[BG], OPACITY.getFloat()); }

    public static int bg2() { return ColorUtil.mulAlpha(GRADIENTS.on() ? LIVE[BG2] : LIVE[BG], OPACITY.getFloat()); }

    public static int sidebar() { return ColorUtil.mulAlpha(LIVE[SIDEBAR], Math.min(1f, OPACITY.getFloat() + 0.02f)); }

    public static int panel() { return LIVE[PANEL]; }

    public static int panelHover() { return LIVE[PANEL_HOVER]; }

    public static int border() { return LIVE[BORDER]; }

    public static int accent() { return LIVE[ACCENT]; }

    public static int accent2() { return GRADIENTS.on() ? LIVE[ACCENT2] : LIVE[ACCENT]; }

    public static int text() { return LIVE[TEXT]; }

    public static int textDim() { return LIVE[TEXT_DIM]; }

    /** Very subtle text, e.g. section labels. */
    public static int textMuted() { return ColorUtil.lerp(LIVE[TEXT_DIM], LIVE[PANEL], 0.35f); }

    /** Translucent overlay that works on both light and dark themes. */
    public static int overlay(float alpha) { return ColorUtil.withAlpha(LIVE[TEXT], alpha); }

    /** Readable foreground for content drawn on the accent colour. */
    public static int onAccent() { return ColorUtil.onColor(LIVE[ACCENT]); }

    public static boolean light() { return ColorUtil.luminance(LIVE[BG]) > 0.6f; }

    public static float radius() { return RADIUS.getFloat(); }

    public static float scale() { return liveScale; }

    public static boolean glow() { return GLOW.on(); }

    public static boolean shadows() { return SHADOWS.on(); }

    public static int danger() { return 0xFFFF5C6C; }

    public static int success() { return 0xFF34D399; }

    public static int warning() { return 0xFFFFC24B; }

    public static int shadowColor() { return light() ? 0x33202840 : 0x99000000; }
}
