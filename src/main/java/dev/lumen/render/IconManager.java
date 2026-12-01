package dev.lumen.render;

import java.util.HashMap;
import java.util.Map;

/**
 * Resolution independent vector icons. Each icon is described on a 16x16 grid with a tiny path language and
 * parsed once into a float program, then drawn with the anti-aliased primitives of {@link CustomRenderer}.
 *
 * <pre>
 * L x1 y1 x2 y2            stroke line
 * P x1 y1 x2 y2 ...        stroke polyline
 * A cx cy r start sweep    stroke arc (degrees, clockwise)
 * O cx cy r                stroke circle
 * E cx cy rx ry            stroke ellipse
 * C cx cy r                filled circle
 * R x y w h r              filled rounded rectangle
 * B x y w h r              stroked rounded rectangle
 * T x1 y1 x2 y2 x3 y3      filled triangle
 * F x1 y1 ... xn yn        filled star-shaped polygon (fan from centroid)
 * G cx cy r1 r2 n          n radial strokes between r1 and r2
 * </pre>
 */
public final class IconManager {
    private IconManager() {}

    private static final Map<String, float[]> ICONS = new HashMap<>();
    private static final float STROKE = 1.55f;

    static {
        def("logo", "F 8 0.8 9.7 6.3 15.2 8 9.7 9.7 8 15.2 6.3 9.7 0.8 8 6.3 6.3");
        def("combat", "L 5 11 13.2 2.8; L 3.2 9.2 6.8 12.8; L 4.3 11.7 2.3 13.7");
        def("visuals", "A 8 11.39 6.89 209.5 121; A 8 4.61 6.89 29.5 121; C 8 8 2.1");
        def("movement", "P 3.5 3.8 7.7 8 3.5 12.2; P 8.6 3.8 12.8 8 8.6 12.2");
        def("player", "O 8 5.2 2.9; A 8 15.6 6.2 207 126");
        def("world", "O 8 8 6.2; E 8 8 2.7 6.2; L 1.9 8 14.1 8");
        def("misc", "R 2.2 2.2 5 5 1.6; R 8.8 2.2 5 5 1.6; R 2.2 8.8 5 5 1.6; B 8.8 8.8 5 5 1.6");
        def("settings", "L 2.4 4.6 13.6 4.6; L 2.4 11.4 13.6 11.4; C 10.2 4.6 2.2; C 5.8 11.4 2.2");
        def("search", "O 7 7 4.4; L 10.4 10.4 13.6 13.6");
        def("close", "L 4.6 4.6 11.4 11.4; L 11.4 4.6 4.6 11.4");
        def("chevron", "P 4.5 6.3 8 9.8 11.5 6.3");
        def("chevron_right", "P 6.3 4.5 9.8 8 6.3 11.5");
        def("check", "P 3.8 8.3 6.6 11.1 12.2 5.1");
        def("plus", "L 8 3.6 8 12.4; L 3.6 8 12.4 8");
        def("keyboard", "B 1.6 4 12.8 8.4 2.2; L 5 9.6 11 9.6; C 4.6 6.8 0.75; C 7 6.8 0.75; C 9.4 6.8 0.75; C 11.8 6.8 0.75");
        def("layout", "B 1.8 2.4 12.4 11.2 2.4; R 4 4.6 4.2 3.2 1; R 9.4 9 2.8 2.6 0.9; L 4.2 11.2 7.2 11.2");
        def("palette", "O 8 8 6.2; C 5.4 6.6 1.15; C 8.4 4.8 1.15; C 11 7 1.15; C 5.8 10.2 1.15");
        def("target", "O 8 8 6.1; O 8 8 3; C 8 8 1");
        def("crosshair", "L 8 1.6 8 5.4; L 8 10.6 8 14.4; L 1.6 8 5.4 8; L 10.6 8 14.4 8; C 8 8 1");
        def("bolt", "T 9.8 1.2 3.4 9.2 8.4 9.2; T 7.6 6.8 12.6 6.8 6.2 14.8");
        def("shield", "P 8 1.8 13 3.6 13 7.6 8 14.2 3 7.6 3 3.6 8 1.8; L 8 4.6 8 10.6");
        def("speed", "A 8 10.4 6 180 180; L 8 10.4 11.4 6.4; C 8 10.4 1.3; L 2 13.4 14 13.4");
        def("compass", "O 8 8 6.2; T 8 3.4 9.9 8 6.1 8; P 6.1 8 8 12.6 9.9 8");
        def("clock", "O 8 8 6.2; P 8 4.4 8 8 10.6 9.6");
        def("sun", "C 8 8 2.9; G 8 8 4.7 6.5 8");
        def("calendar", "B 2.4 3.4 11.2 10.4 2.2; L 2.4 6.6 13.6 6.6; L 5.6 1.8 5.6 4.6; L 10.4 1.8 10.4 4.6; C 5.8 9.8 0.85; C 8 9.8 0.85; C 10.2 9.8 0.85");
        def("chart", "L 3.4 13 3.4 9.2; L 6.5 13 6.5 5.2; L 9.6 13 9.6 7.6; L 12.7 13 12.7 3");
        def("chip", "B 4 4 8 8 1.8; R 6.4 6.4 3.2 3.2 0.7; L 6.2 1.8 6.2 4; L 9.8 1.8 9.8 4; L 6.2 12 6.2 14.2; L 9.8 12 9.8 14.2; L 1.8 6.2 4 6.2; L 1.8 9.8 4 9.8; L 12 6.2 14.2 6.2; L 12 9.8 14.2 9.8");
        def("timer", "O 8 9.2 5.4; L 8 9.2 8 6.2; L 6.4 1.8 9.6 1.8; L 12.2 4.8 13.3 3.7");
        def("list", "L 6 4.4 13.4 4.4; L 6 8 13.4 8; L 6 11.6 13.4 11.6; C 2.9 4.4 1; C 2.9 8 1; C 2.9 11.6 1");
        def("star", "F 8 1.4 9.6 6 14.4 6.1 10.6 9 12 13.6 8 10.9 4 13.6 5.4 9 1.6 6.1 6.4 6");
        def("bell", "A 8 7.6 4.4 180 180; L 3.6 7.6 3.6 11.2; L 12.4 7.6 12.4 11.2; L 2.4 11.6 13.6 11.6; C 8 13.8 1.3; L 8 1.8 8 3.2");
        def("flame", "F 8 1.2 11 4.8 12.8 8.6 12.2 11.8 10 14.2 8 14.8 6 14.2 3.8 11.8 3.2 8.6 4.6 5.6 6.4 7.6 6.6 4.4");
        def("ruler", "B 1.6 5.4 12.8 5.2 1.4; L 4.4 5.6 4.4 8.2; L 6.9 5.6 6.9 7.4; L 9.4 5.6 9.4 8.2; L 11.9 5.6 11.9 7.4");
        def("armor", "P 5.2 2 2.8 3.6 3 7.2 4.6 7.2 4.6 13.8 11.4 13.8 11.4 7.2 13 7.2 13.2 3.6 10.8 2 9.8 3.8 6.2 3.8 5.2 2");
        def("pin", "A 8 6.4 4.1 150 240; P 4.45 8.45 8 14.2 11.55 8.45; O 8 6.4 1.5");
        def("info", "O 8 8 6.2; L 8 7.4 8 11.2; C 8 4.9 0.95");
        def("warning", "P 8 1.8 14.4 13.4 1.6 13.4 8 1.8; L 8 6 8 9.2; C 8 11.4 0.9");
        def("trash", "L 2.8 4.4 13.2 4.4; P 4.4 4.4 5.2 13.8 10.8 13.8 11.6 4.4; L 6.4 2.2 9.6 2.2; L 6.8 7 6.8 11.2; L 9.2 7 9.2 11.2");
        def("save", "L 8 2.2 8 10; P 4.6 6.8 8 10.2 11.4 6.8; L 2.8 13.6 13.2 13.6");
        def("folder", "P 1.8 4 1.8 13 14.2 13 14.2 5.6 8 5.6 6.4 3.4 1.8 3.4 1.8 4");
        def("reset", "A 8 8.6 5.2 205 285; P 2.6 4.6 3.3 7.4 6.2 6.6");
        def("eye", "A 8 11.39 6.89 209.5 121; A 8 4.61 6.89 29.5 121; C 8 8 2.1");
        def("more", "C 3.4 8 1.35; C 8 8 1.35; C 12.6 8 1.35");
        def("gear", "O 8 8 4.1; C 8 8 1.6; G 8 8 4.9 6.7 8");
        def("drag", "C 6 4 1; C 10 4 1; C 6 8 1; C 10 8 1; C 6 12 1; C 10 12 1");
    }

    private static void def(String name, String program) {
        String[] cmds = program.split(";");
        int total = 0;
        float[][] parsed = new float[cmds.length][];
        for (int i = 0; i < cmds.length; i++) {
            String[] parts = cmds[i].trim().split("\\s+");
            float[] op = new float[parts.length + 1];
            op[0] = parts[0].charAt(0);
            op[1] = parts.length - 1;
            for (int j = 1; j < parts.length; j++) op[j + 1] = Float.parseFloat(parts[j]);
            parsed[i] = op;
            total += op.length;
        }
        float[] flat = new float[total];
        int k = 0;
        for (float[] op : parsed) {
            System.arraycopy(op, 0, flat, k, op.length);
            k += op.length;
        }
        ICONS.put(name, flat);
    }

    public static boolean has(String name) { return ICONS.containsKey(name); }

    /** Draws the icon inside a size x size box at (x, y). */
    public static void draw(String name, float x, float y, float size, int color) {
        float[] p = ICONS.get(name);
        if (p == null) p = ICONS.get("misc");
        float s = size / 16f;
        float w = Math.max(STROKE * s, CustomRenderer.pixel() * 1.2f);
        int i = 0;
        while (i < p.length) {
            char op = (char) p[i];
            int n = (int) p[i + 1];
            int a = i + 2;
            switch (op) {
                case 'L' -> CustomRenderer.line(x + p[a] * s, y + p[a + 1] * s, x + p[a + 2] * s, y + p[a + 3] * s, w, color, true);
                case 'P' -> {
                    for (int j = 0; j + 3 < n; j += 2) {
                        CustomRenderer.line(x + p[a + j] * s, y + p[a + j + 1] * s, x + p[a + j + 2] * s, y + p[a + j + 3] * s, w, color, false);
                    }
                    for (int j = 0; j + 1 < n; j += 2) CustomRenderer.circle(x + p[a + j] * s, y + p[a + j + 1] * s, w * 0.5f, color);
                }
                case 'A' -> {
                    CustomRenderer.arc(x + p[a] * s, y + p[a + 1] * s, p[a + 2] * s, p[a + 3], p[a + 4], w, color);
                    double a0 = Math.toRadians(p[a + 3]), a1 = Math.toRadians(p[a + 3] + p[a + 4]);
                    float r = p[a + 2] * s, cx = x + p[a] * s, cy = y + p[a + 1] * s;
                    CustomRenderer.circle(cx + (float) Math.cos(a0) * r, cy + (float) Math.sin(a0) * r, w * 0.5f, color);
                    CustomRenderer.circle(cx + (float) Math.cos(a1) * r, cy + (float) Math.sin(a1) * r, w * 0.5f, color);
                }
                case 'O' -> CustomRenderer.arc(x + p[a] * s, y + p[a + 1] * s, p[a + 2] * s, 0, 360, w, color);
                case 'E' -> ellipse(x + p[a] * s, y + p[a + 1] * s, p[a + 2] * s, p[a + 3] * s, w, color);
                case 'C' -> CustomRenderer.circle(x + p[a] * s, y + p[a + 1] * s, p[a + 2] * s, color);
                case 'R' -> CustomRenderer.round(x + p[a] * s, y + p[a + 1] * s, p[a + 2] * s, p[a + 3] * s, p[a + 4] * s, color);
                case 'B' -> CustomRenderer.border(x + p[a] * s - w * 0.5f, y + p[a + 1] * s - w * 0.5f, p[a + 2] * s + w, p[a + 3] * s + w, p[a + 4] * s + w * 0.5f, w, color);
                case 'T' -> CustomRenderer.triangle(x + p[a] * s, y + p[a + 1] * s, x + p[a + 2] * s, y + p[a + 3] * s, x + p[a + 4] * s, y + p[a + 5] * s, color);
                case 'F' -> fan(p, a, n, x, y, s, color);
                case 'G' -> {
                    float cx = x + p[a] * s, cy = y + p[a + 1] * s, r1 = p[a + 2] * s, r2 = p[a + 3] * s;
                    int count = (int) p[a + 4];
                    for (int j = 0; j < count; j++) {
                        double ang = Math.PI * 2 * j / count;
                        float c = (float) Math.cos(ang), sn = (float) Math.sin(ang);
                        CustomRenderer.line(cx + c * r1, cy + sn * r1, cx + c * r2, cy + sn * r2, w * 1.15f, color, true);
                    }
                }
                default -> {
                }
            }
            i += n + 2;
        }
    }

    private static void ellipse(float cx, float cy, float rx, float ry, float w, int color) {
        int segs = 28;
        float px = cx + rx, py = cy;
        for (int i = 1; i <= segs; i++) {
            double a = Math.PI * 2 * i / segs;
            float nx = cx + (float) Math.cos(a) * rx, ny = cy + (float) Math.sin(a) * ry;
            CustomRenderer.line(px, py, nx, ny, w, color, false);
            px = nx; py = ny;
        }
    }

    private static void fan(float[] p, int a, int n, float x, float y, float s, int color) {
        float mx = 0, my = 0;
        int pts = n / 2;
        for (int j = 0; j < pts; j++) { mx += p[a + j * 2]; my += p[a + j * 2 + 1]; }
        mx = x + mx / pts * s;
        my = y + my / pts * s;
        for (int j = 0; j < pts; j++) {
            int k = (j + 1) % pts;
            CustomRenderer.triangle(mx, my, x + p[a + j * 2] * s, y + p[a + j * 2 + 1] * s, x + p[a + k * 2] * s, y + p[a + k * 2 + 1] * s, color);
        }
    }
}
