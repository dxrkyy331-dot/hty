package dev.lumen.util;

/** Allocation-free ARGB colour helpers. */
public final class ColorUtil {
    private ColorUtil() {}

    public static int alpha(int c) { return c >>> 24; }
    public static int red(int c) { return (c >> 16) & 0xFF; }
    public static int green(int c) { return (c >> 8) & 0xFF; }
    public static int blue(int c) { return c & 0xFF; }

    public static int argb(int a, int r, int g, int b) {
        return (clamp255(a) << 24) | (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
    }

    public static int clamp255(int v) { return v < 0 ? 0 : (v > 255 ? 255 : v); }

    public static int withAlpha(int c, int a) { return (clamp255(a) << 24) | (c & 0xFFFFFF); }

    public static int withAlpha(int c, float a) { return withAlpha(c, (int) (a * 255f + 0.5f)); }

    public static int mulAlpha(int c, float m) {
        if (m >= 1f) return c;
        if (m <= 0f) return c & 0xFFFFFF;
        return withAlpha(c, (int) ((c >>> 24) * m + 0.5f));
    }

    public static int lerp(int c1, int c2, float t) {
        if (t <= 0f) return c1;
        if (t >= 1f) return c2;
        int a = (int) ((c1 >>> 24) + ((c2 >>> 24) - (c1 >>> 24)) * t);
        int r = (int) (red(c1) + (red(c2) - red(c1)) * t);
        int g = (int) (green(c1) + (green(c2) - green(c1)) * t);
        int b = (int) (blue(c1) + (blue(c2) - blue(c1)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Mixes the colour toward white (amount &gt; 0) or black (amount &lt; 0), keeping alpha. */
    public static int shade(int c, float amount) {
        int target = amount >= 0 ? (c & 0xFF000000) | 0xFFFFFF : (c & 0xFF000000);
        return lerp(c, target, Math.abs(amount));
    }

    public static float luminance(int c) {
        return (0.2126f * red(c) + 0.7152f * green(c) + 0.0722f * blue(c)) / 255f;
    }

    public static int hsv(float h, float s, float v, int alpha) {
        h = h - (float) Math.floor(h);
        float r, g, b;
        float hh = h * 6f;
        int i = (int) hh;
        float f = hh - i;
        float p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
        switch (i) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return argb(alpha, (int) (r * 255 + 0.5f), (int) (g * 255 + 0.5f), (int) (b * 255 + 0.5f));
    }

    /** Writes hue, saturation, value (0..1) into out. */
    public static void toHsv(int c, float[] out) {
        float r = red(c) / 255f, g = green(c) / 255f, b = blue(c) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        float d = max - min;
        float h;
        if (d == 0) h = 0;
        else if (max == r) h = ((g - b) / d) % 6f;
        else if (max == g) h = (b - r) / d + 2f;
        else h = (r - g) / d + 4f;
        h /= 6f;
        if (h < 0) h += 1f;
        out[0] = h;
        out[1] = max == 0 ? 0 : d / max;
        out[2] = max;
    }

    public static String toHex(int c, boolean withAlpha) {
        return withAlpha ? String.format("#%08X", c) : String.format("#%06X", c & 0xFFFFFF);
    }

    /** Parses #RGB, #RRGGBB or #AARRGGBB. Returns -1L when invalid. */
    public static long parseHex(String s) {
        if (s == null) return -1L;
        String h = s.trim();
        if (h.startsWith("#")) h = h.substring(1);
        try {
            if (h.length() == 3) {
                int r = Character.digit(h.charAt(0), 16), g = Character.digit(h.charAt(1), 16), b = Character.digit(h.charAt(2), 16);
                if (r < 0 || g < 0 || b < 0) return -1L;
                return 0xFF000000L | ((long) (r * 17) << 16) | ((long) (g * 17) << 8) | (b * 17L);
            }
            if (h.length() == 6) return 0xFF000000L | Long.parseLong(h, 16);
            if (h.length() == 8) return Long.parseLong(h, 16);
        } catch (NumberFormatException ignored) {
        }
        return -1L;
    }

    /** Contrasting foreground for text drawn on top of the given colour. */
    public static int onColor(int c) {
        return luminance(c) > 0.62f ? 0xFF111318 : 0xFFFFFFFF;
    }
}
