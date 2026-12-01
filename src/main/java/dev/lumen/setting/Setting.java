package dev.lumen.setting;

import com.google.gson.JsonElement;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** A typed, serialisable module or theme option. */
public abstract class Setting<T> {
    private final String name;
    private final String description;
    protected T value;
    protected final T defaultValue;
    private BooleanSupplier visibility = () -> true;
    private Consumer<T> listener;

    protected Setting(String name, String description, T defaultValue) {
        this.name = name;
        this.description = description;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public String name() { return name; }

    public String description() { return description; }

    public T get() { return value; }

    public T defaultValue() { return defaultValue; }

    public void set(T v) {
        T sanitized = sanitize(v);
        if (sanitized == null || sanitized.equals(value)) return;
        value = sanitized;
        if (listener != null) listener.accept(value);
    }

    protected T sanitize(T v) { return v; }

    public void reset() { set(defaultValue); }

    public boolean visible() { return visibility.getAsBoolean(); }

    @SuppressWarnings("unchecked")
    public <S extends Setting<T>> S visibleWhen(BooleanSupplier s) {
        this.visibility = s;
        return (S) this;
    }

    @SuppressWarnings("unchecked")
    public <S extends Setting<T>> S onChange(Consumer<T> l) {
        this.listener = l;
        return (S) this;
    }

    public abstract JsonElement toJson();

    public abstract void fromJson(JsonElement e);
}
