package dev.lumen.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.List;

public final class ModeSetting extends Setting<String> {
    private final List<String> modes;

    public ModeSetting(String name, String description, String def, String... modes) {
        super(name, description, def);
        this.modes = List.of(modes);
    }

    public List<String> modes() { return modes; }

    public boolean is(String mode) { return value.equalsIgnoreCase(mode); }

    public int index() { return Math.max(0, modes.indexOf(value)); }

    public void cycle(int dir) {
        int i = (index() + dir + modes.size()) % modes.size();
        set(modes.get(i));
    }

    @Override
    protected String sanitize(String v) {
        if (v == null) return null;
        for (String m : modes) if (m.equalsIgnoreCase(v)) return m;
        return null;
    }

    @Override
    public JsonElement toJson() { return new JsonPrimitive(value); }

    @Override
    public void fromJson(JsonElement e) {
        if (e != null && e.isJsonPrimitive()) set(e.getAsString());
    }
}
