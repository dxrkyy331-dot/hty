package dev.lumen.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.lumen.anim.AnimationManager;
import dev.lumen.util.ColorUtil;

/** ARGB colour with optional alpha channel and optional animated "chroma" (rainbow) mode. */
public final class ColorSetting extends Setting<Integer> {
    private final boolean allowAlpha;
    private final boolean allowChroma;
    private boolean chroma;

    public ColorSetting(String name, String description, int def, boolean allowAlpha, boolean allowChroma) {
        super(name, description, def);
        this.allowAlpha = allowAlpha;
        this.allowChroma = allowChroma;
    }

    public ColorSetting(String name, String description, int def) {
        this(name, description, def, false, false);
    }

    @Override
    protected Integer sanitize(Integer v) {
        if (v == null) return null;
        return allowAlpha ? v : (v | 0xFF000000);
    }

    /** Stored colour (without chroma). */
    public int raw() { return value; }

    /** Colour to render with, chroma applied. */
    public int color() { return color(0f); }

    public int color(float offset) {
        if (!chroma) return value;
        float[] hsv = HSV;
        ColorUtil.toHsv(value, hsv);
        float hue = (AnimationManager.time() * 0.12f + offset) % 1f;
        return ColorUtil.hsv(hue, Math.max(0.55f, hsv[1]), Math.max(0.85f, hsv[2]), ColorUtil.alpha(value));
    }

    private static final float[] HSV = new float[3];

    public boolean allowAlpha() { return allowAlpha; }

    public boolean allowChroma() { return allowChroma; }

    public boolean chroma() { return chroma; }

    public void setChroma(boolean c) { this.chroma = allowChroma && c; }

    @Override
    public void reset() {
        super.reset();
        chroma = false;
    }

    @Override
    public JsonElement toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("hex", ColorUtil.toHex(value, true));
        if (allowChroma) o.addProperty("chroma", chroma);
        return o;
    }

    @Override
    public void fromJson(JsonElement e) {
        if (e == null) return;
        if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            if (o.has("hex")) {
                long v = ColorUtil.parseHex(o.get("hex").getAsString());
                if (v >= 0) set((int) v);
            }
            if (o.has("chroma")) setChroma(o.get("chroma").getAsBoolean());
        } else if (e.isJsonPrimitive()) {
            long v = ColorUtil.parseHex(e.getAsString());
            if (v >= 0) set((int) v);
        }
    }
}
