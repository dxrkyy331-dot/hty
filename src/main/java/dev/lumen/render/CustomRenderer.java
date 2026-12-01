package dev.lumen.render;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

/**
 * Immediate-mode 2D vector renderer for Minecraft 1.21.4.
 *
 * <p>Every shape is tessellated on the CPU into one shared POSITION_COLOR triangle batch, which is flushed only
 * when text has to be drawn on top, when the clip region changes, or at the end of the frame. Rounded rectangles are
 * built from vertical slices (exact for vertical and horizontal gradients) and get a one-physical-pixel feather ring
 * for anti-aliasing. The same contour code produces borders, glows and soft shadows.</p>
 *
 * <p>All scratch storage is preallocated; drawing allocates nothing per frame.</p>
 */
public final class CustomRenderer {
    private CustomRenderer() {}

    private static DrawContext ctx;
    private static BufferBuilder buffer;
    private static Matrix4f matrix;
    private static boolean textPending;

    /** Global opacity applied to everything drawn (used for fade in/out). */
    private static float globalAlpha = 1f;
    /** Physical pixels per local unit, and its inverse. */
    private static float density = 2f;
    private static float pixel = 0.5f;
    /** Local-to-GUI transform, mirrored from the MatrixStack so clip rectangles can be mapped to framebuffer pixels. */
    private static float tx, ty, ts = 1f;

    // ---- paint state ----------------------------------------------------------------------------------------------
    private static final int SOLID = 0, VERTICAL = 1, HORIZONTAL = 2, FOUR = 3, MULTI = 4;
    private static int mode;
    private static int pc1, pc2, pc3, pc4;
    private static float pX, pY, pW, pH;
    private static int[] stops;

    // ---- scratch ---------------------------------------------------------------------------------------------------
    private static final int MAX = 512;
    private static final float[] XS = new float[MAX];
    private static final float[] CX = new float[MAX], CY = new float[MAX], NX = new float[MAX], NY = new float[MAX];
    private static int contour;

    // ---- clipping --------------------------------------------------------------------------------------------------
    private static final int[][] CLIPS = new int[16][4];
    private static int clipDepth;

    private static final int[] HUE_STOPS = {
            0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000
    };

    // =================================================================================================================
    // Frame
    // =================================================================================================================

    public static void begin(DrawContext context) {
        ctx = context;
        globalAlpha = 1f;
        tx = 0; ty = 0; ts = 1f;
        clipDepth = 0;
        textPending = false;
        updateDensity();
    }

    public static void end() {
        while (clipDepth > 0) popClip();
        flush();
        if (ctx != null) ctx.draw();
        textPending = false;
        ctx = null;
    }

    public static DrawContext context() { return ctx; }

    public static MatrixStack matrices() { return ctx.getMatrices(); }

    public static TextRenderer textRenderer() { return MinecraftClient.getInstance().textRenderer; }

    /** Must mirror any translate/scale applied to the MatrixStack so clipping maps correctly. */
    public static void setTransform(float x, float y, float scale) {
        tx = x; ty = y; ts = scale;
        updateDensity();
    }

    private static void updateDensity() {
        density = (float) (MinecraftClient.getInstance().getWindow().getScaleFactor() * ts);
        if (density < 0.5f) density = 0.5f;
        pixel = 1f / density;
    }

    public static float pixel() { return pixel; }

    public static void setAlpha(float a) { globalAlpha = a < 0 ? 0 : Math.min(1f, a); }

    public static float alpha() { return globalAlpha; }

    private static int ga(int c) { return globalAlpha >= 1f ? c : ColorUtil.mulAlpha(c, globalAlpha); }

    // =================================================================================================================
    // Batching
    // =================================================================================================================

    private static void prepare() {
        if (buffer == null) {
            if (textPending) {
                ctx.draw();
                textPending = false;
            }
            buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        }
        matrix = ctx.getMatrices().peek().getPositionMatrix();
    }

    /** Draws all queued shapes now. */
    public static void flush() {
        if (buffer == null) return;
        BuiltBuffer built = buffer.endNullable();
        buffer = null;
        if (built == null) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        BufferRenderer.drawWithGlobalProgram(built);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    /** Flushes shapes and queued vanilla draws, e.g. before rendering items through DrawContext. */
    public static void flushAll() {
        flush();
        ctx.draw();
        textPending = false;
    }

    private static void vtx(float x, float y, int c) {
        buffer.vertex(matrix, x, y, 0f).color(c);
    }

    private static void tri(float x1, float y1, int c1, float x2, float y2, int c2, float x3, float y3, int c3) {
        vtx(x1, y1, c1);
        vtx(x2, y2, c2);
        vtx(x3, y3, c3);
    }

    private static void quad(float x1, float y1, int c1, float x2, float y2, int c2,
                             float x3, float y3, int c3, float x4, float y4, int c4) {
        vtx(x1, y1, c1); vtx(x2, y2, c2); vtx(x3, y3, c3);
        vtx(x1, y1, c1); vtx(x3, y3, c3); vtx(x4, y4, c4);
    }

    // =================================================================================================================
    // Paint
    // =================================================================================================================

    private static void solid(int c) { mode = SOLID; pc1 = ga(c); }

    private static void vertical(int top, int bottom, float y, float h) {
        mode = VERTICAL; pc1 = ga(top); pc2 = ga(bottom); pY = y; pH = Math.max(0.0001f, h);
    }

    private static void horizontal(int left, int right, float x, float w) {
        mode = HORIZONTAL; pc1 = ga(left); pc2 = ga(right); pX = x; pW = Math.max(0.0001f, w);
    }

    private static void four(int tl, int tr, int br, int bl, float x, float y, float w, float h) {
        mode = FOUR; pc1 = ga(tl); pc2 = ga(tr); pc3 = ga(br); pc4 = ga(bl);
        pX = x; pY = y; pW = Math.max(0.0001f, w); pH = Math.max(0.0001f, h);
    }

    private static void multi(int[] s, float x, float w) {
        mode = MULTI; stops = s; pX = x; pW = Math.max(0.0001f, w);
    }

    private static float clamp01(float v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }

    private static int colorAt(float x, float y) {
        switch (mode) {
            case VERTICAL:
                return ColorUtil.lerp(pc1, pc2, clamp01((y - pY) / pH));
            case HORIZONTAL:
                return ColorUtil.lerp(pc1, pc2, clamp01((x - pX) / pW));
            case FOUR: {
                float u = clamp01((x - pX) / pW), v = clamp01((y - pY) / pH);
                return ColorUtil.lerp(ColorUtil.lerp(pc1, pc2, u), ColorUtil.lerp(pc4, pc3, u), v);
            }
            case MULTI: {
                float t = clamp01((x - pX) / pW) * (stops.length - 1);
                int i = Math.min((int) t, stops.length - 2);
                return ga(ColorUtil.lerp(stops[i], stops[i + 1], t - i));
            }
            default:
                return pc1;
        }
    }

    // =================================================================================================================
    // Geometry core
    // =================================================================================================================

    private static int segments(float r) {
        if (r <= 0) return 1;
        int s = (int) (r * density * 0.42f) + 2;
        return Math.min(s, 28);
    }

    private static float cornerDy(float r, float d) {
        if (r <= 0 || d >= r) return 0;
        float u = r - d;
        return r - (float) Math.sqrt(Math.max(0f, r * r - u * u));
    }

    /** Fills a rounded rectangle with the current paint, as vertical slices. */
    private static void fillShape(float x, float y, float w, float h, float tl, float tr, float br, float bl, int mid) {
        float maxR = Math.min(w, h) * 0.5f;
        tl = Math.min(Math.max(tl, 0), maxR);
        tr = Math.min(Math.max(tr, 0), maxR);
        br = Math.min(Math.max(br, 0), maxR);
        bl = Math.min(Math.max(bl, 0), maxR);
        float left = Math.max(tl, bl), right = Math.max(tr, br);

        int n = 0;
        if (left > 0) {
            int s = segments(left);
            for (int i = 0; i <= s; i++) XS[n++] = x + left - (float) (left * Math.cos(Math.PI * 0.5 * i / s));
        } else {
            XS[n++] = x;
        }
        float m0 = x + left, m1 = x + w - right;
        for (int i = 1; i < mid; i++) XS[n++] = m0 + (m1 - m0) * i / mid;
        if (right > 0) {
            int s = segments(right);
            for (int i = 0; i <= s; i++) XS[n++] = x + w - right + (float) (right * Math.sin(Math.PI * 0.5 * i / s));
        } else {
            XS[n++] = x + w;
        }

        float bottom = y + h;
        float xa = XS[0];
        float ta = y + Math.max(cornerDy(tl, xa - x), cornerDy(tr, x + w - xa));
        float ba = bottom - Math.max(cornerDy(bl, xa - x), cornerDy(br, x + w - xa));
        int cta = colorAt(xa, ta), cba = colorAt(xa, ba);
        for (int i = 1; i < n; i++) {
            float xb = XS[i];
            if (xb <= xa) continue;
            float tb = y + Math.max(cornerDy(tl, xb - x), cornerDy(tr, x + w - xb));
            float bb = bottom - Math.max(cornerDy(bl, xb - x), cornerDy(br, x + w - xb));
            int ctb = colorAt(xb, tb), cbb = colorAt(xb, bb);
            quad(xa, ta, cta, xb, tb, ctb, xb, bb, cbb, xa, ba, cba);
            xa = xb; ta = tb; ba = bb; cta = ctb; cba = cbb;
        }
    }

    private static void buildContour(float x, float y, float w, float h, float tl, float tr, float br, float bl) {
        float maxR = Math.min(w, h) * 0.5f;
        contour = 0;
        corner(x + Math.min(tl, maxR), y + Math.min(tl, maxR), Math.min(tl, maxR), 180, 270);
        corner(x + w - Math.min(tr, maxR), y + Math.min(tr, maxR), Math.min(tr, maxR), 270, 360);
        corner(x + w - Math.min(br, maxR), y + h - Math.min(br, maxR), Math.min(br, maxR), 0, 90);
        corner(x + Math.min(bl, maxR), y + h - Math.min(bl, maxR), Math.min(bl, maxR), 90, 180);
    }

    private static void corner(float cx, float cy, float r, float a0, float a1) {
        int s = r > 0 ? segments(r) : 3;
        for (int i = 0; i <= s && contour < MAX; i++) {
            double a = Math.toRadians(a0 + (a1 - a0) * i / s);
            float c = (float) Math.cos(a), sn = (float) Math.sin(a);
            CX[contour] = cx + c * r;
            CY[contour] = cy + sn * r;
            NX[contour] = c;
            NY[contour] = sn;
            contour++;
        }
    }

    /** Strip between the contour offset by {@code in} and by {@code out}, colour sampled on the contour. */
    private static void ring(float in, float out, float aIn, float aOut) {
        int n = contour;
        for (int i = 0; i < n; i++) {
            int j = i + 1 == n ? 0 : i + 1;
            int ci = colorAt(CX[i], CY[i]), cj = colorAt(CX[j], CY[j]);
            quad(CX[i] + NX[i] * in, CY[i] + NY[i] * in, ColorUtil.mulAlpha(ci, aIn),
                    CX[j] + NX[j] * in, CY[j] + NY[j] * in, ColorUtil.mulAlpha(cj, aIn),
                    CX[j] + NX[j] * out, CY[j] + NY[j] * out, ColorUtil.mulAlpha(cj, aOut),
                    CX[i] + NX[i] * out, CY[i] + NY[i] * out, ColorUtil.mulAlpha(ci, aOut));
        }
    }

    private static void shape(float x, float y, float w, float h, float tl, float tr, float br, float bl, int mid) {
        if (w <= 0 || h <= 0 || ctx == null) return;
        prepare();
        fillShape(x, y, w, h, tl, tr, br, bl, mid);
        buildContour(x, y, w, h, tl, tr, br, bl);
        ring(0, pixel, 1f, 0f);
    }

    // =================================================================================================================
    // Public shapes
    // =================================================================================================================

    public static void rect(float x, float y, float w, float h, int color) {
        if (w <= 0 || h <= 0 || ctx == null || (color >>> 24) == 0) return;
        solid(color);
        prepare();
        int c = pc1;
        quad(x, y, c, x + w, y, c, x + w, y + h, c, x, y + h, c);
    }

    public static void rectV(float x, float y, float w, float h, int top, int bottom) {
        if (w <= 0 || h <= 0 || ctx == null) return;
        prepare();
        int a = ga(top), b = ga(bottom);
        quad(x, y, a, x + w, y, a, x + w, y + h, b, x, y + h, b);
    }

    public static void rectH(float x, float y, float w, float h, int left, int right) {
        if (w <= 0 || h <= 0 || ctx == null) return;
        prepare();
        int a = ga(left), b = ga(right);
        quad(x, y, a, x + w, y, b, x + w, y + h, b, x, y + h, a);
    }

    public static void round(float x, float y, float w, float h, float r, int color) {
        if ((color >>> 24) == 0) return;
        solid(color);
        shape(x, y, w, h, r, r, r, r, 1);
    }

    public static void round(float x, float y, float w, float h, float tl, float tr, float br, float bl, int color) {
        if ((color >>> 24) == 0) return;
        solid(color);
        shape(x, y, w, h, tl, tr, br, bl, 1);
    }

    public static void roundV(float x, float y, float w, float h, float r, int top, int bottom) {
        vertical(top, bottom, y, h);
        shape(x, y, w, h, r, r, r, r, 1);
    }

    public static void roundV(float x, float y, float w, float h, float tl, float tr, float br, float bl, int top, int bottom) {
        vertical(top, bottom, y, h);
        shape(x, y, w, h, tl, tr, br, bl, 1);
    }

    public static void roundH(float x, float y, float w, float h, float r, int left, int right) {
        horizontal(left, right, x, w);
        shape(x, y, w, h, r, r, r, r, 6);
    }

    public static void round4(float x, float y, float w, float h, float r, int tl, int tr, int br, int bl) {
        four(tl, tr, br, bl, x, y, w, h);
        shape(x, y, w, h, r, r, r, r, 8);
    }

    public static void circle(float cx, float cy, float radius, int color) {
        round(cx - radius, cy - radius, radius * 2, radius * 2, radius, color);
    }

    /** Inner border of the given thickness, anti-aliased on both edges. */
    public static void border(float x, float y, float w, float h, float r, float t, int color) {
        if (w <= 0 || h <= 0 || ctx == null || (color >>> 24) == 0) return;
        solid(color);
        prepare();
        buildContour(x, y, w, h, r, r, r, r);
        ring(-t, 0, 1f, 1f);
        ring(0, pixel, 1f, 0f);
        ring(-t - pixel, -t, 0f, 1f);
    }

    /** Border with a horizontal gradient (e.g. accent outline). */
    public static void borderH(float x, float y, float w, float h, float r, float t, int left, int right) {
        if (w <= 0 || h <= 0 || ctx == null) return;
        horizontal(left, right, x, w);
        prepare();
        buildContour(x, y, w, h, r, r, r, r);
        ring(-t, 0, 1f, 1f);
        ring(0, pixel, 1f, 0f);
        ring(-t - pixel, -t, 0f, 1f);
    }

    /** Soft drop shadow, roughly gaussian (two falloff bands). */
    public static void shadow(float x, float y, float w, float h, float r, float blur, int color) {
        if (w <= 0 || h <= 0 || ctx == null || (color >>> 24) == 0) return;
        solid(color);
        prepare();
        fillShape(x, y, w, h, r, r, r, r, 1);
        buildContour(x, y, w, h, r, r, r, r);
        ring(0, blur * 0.35f, 1f, 0.42f);
        ring(blur * 0.35f, blur, 0.42f, 0f);
    }

    /** Outer glow without filling the interior. */
    public static void glow(float x, float y, float w, float h, float r, float size, int color) {
        if (w <= 0 || h <= 0 || ctx == null || (color >>> 24) == 0) return;
        solid(color);
        prepare();
        buildContour(x, y, w, h, r, r, r, r);
        ring(0, size * 0.4f, 1f, 0.35f);
        ring(size * 0.4f, size, 0.35f, 0f);
    }

    public static void glowH(float x, float y, float w, float h, float r, float size, int left, int right) {
        if (w <= 0 || h <= 0 || ctx == null) return;
        horizontal(left, right, x, w);
        prepare();
        buildContour(x, y, w, h, r, r, r, r);
        ring(0, size * 0.4f, 1f, 0.35f);
        ring(size * 0.4f, size, 0.35f, 0f);
    }

    /** Anti-aliased line segment with optional round caps. */
    public static void line(float x1, float y1, float x2, float y2, float width, int color, boolean roundCaps) {
        if (ctx == null || (color >>> 24) == 0) return;
        float dx = x2 - x1, dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.0001f) return;
        solid(color);
        prepare();
        int c = pc1, t = c & 0xFFFFFF;
        float nx = -dy / len, ny = dx / len;
        float hw = Math.max(width * 0.5f - pixel * 0.5f, pixel * 0.25f);
        float fw = hw + pixel;
        quad(x1 + nx * hw, y1 + ny * hw, c, x2 + nx * hw, y2 + ny * hw, c, x2 - nx * hw, y2 - ny * hw, c, x1 - nx * hw, y1 - ny * hw, c);
        quad(x1 + nx * fw, y1 + ny * fw, t, x2 + nx * fw, y2 + ny * fw, t, x2 + nx * hw, y2 + ny * hw, c, x1 + nx * hw, y1 + ny * hw, c);
        quad(x1 - nx * hw, y1 - ny * hw, c, x2 - nx * hw, y2 - ny * hw, c, x2 - nx * fw, y2 - ny * fw, t, x1 - nx * fw, y1 - ny * fw, t);
        if (roundCaps) {
            float r = width * 0.5f;
            circle(x1, y1, r, color);
            circle(x2, y2, r, color);
        }
    }

    public static void line(float x1, float y1, float x2, float y2, float width, int color) {
        line(x1, y1, x2, y2, width, color, true);
    }

    /** Arc stroke. Angles in degrees, 0 = right, clockwise (screen space). */
    public static void arc(float cx, float cy, float radius, float startDeg, float sweepDeg, float width, int color) {
        if (ctx == null || (color >>> 24) == 0 || sweepDeg == 0) return;
        solid(color);
        prepare();
        int c = pc1, t = c & 0xFFFFFF;
        float hw = Math.max(width * 0.5f - pixel * 0.5f, pixel * 0.25f);
        float rIn = radius - hw, rOut = radius + hw;
        float fIn = rIn - pixel, fOut = rOut + pixel;
        int segs = Math.max(6, Math.min(96, (int) (Math.abs(sweepDeg) / 360f * radius * density * 1.2f) + 8));
        double a0 = Math.toRadians(startDeg);
        float pc = (float) Math.cos(a0), ps = (float) Math.sin(a0);
        for (int i = 1; i <= segs; i++) {
            double a = Math.toRadians(startDeg + sweepDeg * i / segs);
            float cc = (float) Math.cos(a), ss = (float) Math.sin(a);
            quad(cx + pc * rIn, cy + ps * rIn, c, cx + cc * rIn, cy + ss * rIn, c, cx + cc * rOut, cy + ss * rOut, c, cx + pc * rOut, cy + ps * rOut, c);
            quad(cx + pc * rOut, cy + ps * rOut, c, cx + cc * rOut, cy + ss * rOut, c, cx + cc * fOut, cy + ss * fOut, t, cx + pc * fOut, cy + ps * fOut, t);
            quad(cx + pc * fIn, cy + ps * fIn, t, cx + cc * fIn, cy + ss * fIn, t, cx + cc * rIn, cy + ss * rIn, c, cx + pc * rIn, cy + ps * rIn, c);
            pc = cc; ps = ss;
        }
    }

    /** Filled triangle (used for small icon details). */
    public static void triangle(float x1, float y1, float x2, float y2, float x3, float y3, int color) {
        if (ctx == null || (color >>> 24) == 0) return;
        solid(color);
        prepare();
        tri(x1, y1, pc1, x2, y2, pc1, x3, y3, pc1);
    }

    /** Bilinear colour grid, accurate for the saturation/value square of a colour picker. */
    public static void gradientGrid(float x, float y, float w, float h, int tl, int tr, int br, int bl, int div) {
        if (w <= 0 || h <= 0 || ctx == null) return;
        four(tl, tr, br, bl, x, y, w, h);
        prepare();
        float cw = w / div, ch = h / div;
        for (int i = 0; i < div; i++) {
            float x0 = x + i * cw, x1 = x0 + cw;
            for (int j = 0; j < div; j++) {
                float y0 = y + j * ch, y1 = y0 + ch;
                quad(x0, y0, colorAt(x0, y0), x1, y0, colorAt(x1, y0), x1, y1, colorAt(x1, y1), x0, y1, colorAt(x0, y1));
            }
        }
    }

    public static void hueBar(float x, float y, float w, float h, float r) {
        multi(HUE_STOPS, x, w);
        shape(x, y, w, h, r, r, r, r, 36);
    }

    /** Checkerboard used behind translucent colour swatches. */
    public static void checker(float x, float y, float w, float h, float cell, int c1, int c2) {
        if (w <= 0 || h <= 0 || ctx == null) return;
        rect(x, y, w, h, c1);
        int nx = (int) Math.ceil(w / cell), ny = (int) Math.ceil(h / cell);
        for (int i = 0; i < nx; i++) {
            for (int j = 0; j < ny; j++) {
                if (((i + j) & 1) == 0) continue;
                float cx = x + i * cell, cy = y + j * cell;
                rect(cx, cy, Math.min(cell, x + w - cx), Math.min(cell, y + h - cy), c2);
            }
        }
    }

    // =================================================================================================================
    // Text
    // =================================================================================================================

    /** Draws text with the active font. Returns its width. Size is the nominal glyph height (vanilla = 9). */
    public static float text(String s, float x, float y, int color, float size, boolean bold) {
        if (s == null || s.isEmpty() || ctx == null) return 0;
        Text t = FontManager.text(s, bold);
        return text(t, x, y, color, size);
    }

    public static float text(Text t, float x, float y, int color, float size) {
        TextRenderer tr = textRenderer();
        float sc = size / 9f;
        int c = ga(color);
        if ((c >>> 24) < 10) return tr.getWidth(t) * sc; // TextRenderer treats near-zero alpha as opaque
        flush();
        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate(x, y + FontManager.yOffset() * sc, 0f);
        m.scale(sc, sc, 1f);
        ctx.drawText(tr, t, 0, 0, c, false);
        m.pop();
        textPending = true;
        return tr.getWidth(t) * sc;
    }

    public static float textCentered(String s, float cx, float y, int color, float size, boolean bold) {
        float w = width(s, size, bold);
        text(s, cx - w / 2f, y, color, size, bold);
        return w;
    }

    public static float textRight(String s, float right, float y, int color, float size, boolean bold) {
        float w = width(s, size, bold);
        text(s, right - w, y, color, size, bold);
        return w;
    }

    public static float width(String s, float size, boolean bold) {
        if (s == null || s.isEmpty()) return 0;
        return textRenderer().getWidth(FontManager.text(s, bold)) * size / 9f;
    }

    /** Visual height of a line at the given size (cap height + descender space). */
    public static float lineHeight(float size) { return size * 0.9f; }

    /** Text y that vertically centres a line of the given size inside [y, y+h]. */
    public static float centerY(float y, float h, float size) {
        return y + (h - size * 0.78f) / 2f;
    }

    // =================================================================================================================
    // Transforms
    // =================================================================================================================

    public static void pushRotation(float cx, float cy, float degrees) {
        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate(cx, cy, 0f);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(degrees));
        m.translate(-cx, -cy, 0f);
    }

    public static void pushScale(float cx, float cy, float scale) {
        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate(cx, cy, 0f);
        m.scale(scale, scale, 1f);
        m.translate(-cx, -cy, 0f);
    }

    public static void pushTranslate(float x, float y) {
        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate(x, y, 0f);
    }

    public static void pop() {
        ctx.getMatrices().pop();
    }

    // =================================================================================================================
    // Clipping (scissor), in local coordinates, nested by intersection
    // =================================================================================================================

    public static void pushClip(float x, float y, float w, float h) {
        if (ctx == null) return;
        flushAll();
        double sf = MinecraftClient.getInstance().getWindow().getScaleFactor();
        int x1 = (int) Math.floor((tx + x * ts) * sf);
        int y1 = (int) Math.floor((ty + y * ts) * sf);
        int x2 = (int) Math.ceil((tx + (x + w) * ts) * sf);
        int y2 = (int) Math.ceil((ty + (y + h) * ts) * sf);
        if (clipDepth > 0) {
            int[] p = CLIPS[clipDepth - 1];
            x1 = Math.max(x1, p[0]); y1 = Math.max(y1, p[1]);
            x2 = Math.min(x2, p[2]); y2 = Math.min(y2, p[3]);
        }
        if (x2 < x1) x2 = x1;
        if (y2 < y1) y2 = y1;
        int[] c = CLIPS[Math.min(clipDepth, CLIPS.length - 1)];
        c[0] = x1; c[1] = y1; c[2] = x2; c[3] = y2;
        clipDepth = Math.min(clipDepth + 1, CLIPS.length);
        applyClip(c);
    }

    public static void popClip() {
        if (clipDepth <= 0) return;
        flushAll();
        clipDepth--;
        if (clipDepth > 0) applyClip(CLIPS[clipDepth - 1]);
        else RenderSystem.disableScissor();
    }

    private static void applyClip(int[] c) {
        int fbH = MinecraftClient.getInstance().getWindow().getFramebufferHeight();
        RenderSystem.enableScissor(c[0], fbH - c[3], Math.max(0, c[2] - c[0]), Math.max(0, c[3] - c[1]));
    }

    public static boolean inside(float mx, float my, float x, float y, float w, float h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }
}
