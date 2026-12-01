package dev.lumen.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class NumberSetting extends Setting<Double> {
    private final double min, max, step;
    private final String suffix;
    private String cachedText;
    private double cachedFor = Double.NaN;

    public NumberSetting(String name, String description, double def, double min, double max, double step, String suffix) {
        super(name, description, def);
        this.min = min;
        this.max = max;
        this.step = step;
        this.suffix = suffix == null ? "" : suffix;
    }

    public NumberSetting(String name, String description, double def, double min, double max, double step) {
        this(name, description, def, min, max, step, "");
    }

    @Override
    protected Double sanitize(Double v) {
        if (v == null || v.isNaN()) return null;
        double c = Math.max(min, Math.min(max, v));
        if (step > 0) c = Math.round((c - min) / step) * step + min;
        c = Math.max(min, Math.min(max, c));
        return Math.round(c * 10000.0) / 10000.0;
    }

    public double min() { return min; }

    public double max() { return max; }

    public double step() { return step; }

    public float getFloat() { return value.floatValue(); }

    public int getInt() { return (int) Math.round(value); }

    /** Normalised position 0..1. */
    public float fraction() { return (float) ((value - min) / (max - min)); }

    public void setFraction(double f) { set(min + (max - min) * Math.max(0, Math.min(1, f))); }

    /** Formatted value, cached until the value changes. */
    public String display() {
        if (cachedText == null || cachedFor != value) {
            cachedFor = value;
            String num;
            if (step >= 1) num = Long.toString(Math.round(value));
            else if (step >= 0.1) num = String.format("%.1f", value);
            else num = String.format("%.2f", value);
            cachedText = num + suffix;
        }
        return cachedText;
    }

    @Override
    public JsonElement toJson() { return new JsonPrimitive(value); }

    @Override
    public void fromJson(JsonElement e) {
        if (e != null && e.isJsonPrimitive()) set(e.getAsDouble());
    }
}
