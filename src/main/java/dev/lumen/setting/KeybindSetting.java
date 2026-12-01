package dev.lumen.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.lumen.util.KeyNames;

/** GLFW key code, -1 when unbound. */
public final class KeybindSetting extends Setting<Integer> {
    public KeybindSetting(String name, String description, int def) {
        super(name, description, def);
    }

    public int key() { return value; }

    public boolean bound() { return value >= 0; }

    public String display() { return KeyNames.name(value); }

    @Override
    public JsonElement toJson() { return new JsonPrimitive(value); }

    @Override
    public void fromJson(JsonElement e) {
        if (e != null && e.isJsonPrimitive()) set(e.getAsInt());
    }
}
