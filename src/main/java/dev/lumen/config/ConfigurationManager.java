package dev.lumen.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.lumen.LumenClient;
import dev.lumen.hud.HudModule;
import dev.lumen.module.Module;
import dev.lumen.module.ModuleManager;
import dev.lumen.render.FontManager;
import dev.lumen.setting.Setting;
import dev.lumen.theme.ThemeManager;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Persists modules, theme, GUI state and HUD layouts as JSON under .minecraft/config/lumen/.
 * Writes go to a temporary file first and are moved into place atomically.
 */
public final class ConfigurationManager {
    private ConfigurationManager() {}

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path dir;
    private static Path file;
    private static Path layouts;

    /** GUI state restored between sessions. */
    public static String lastCategory = "COMBAT";
    public static float windowOffsetX, windowOffsetY;

    public static void init() {
        dir = FabricLoader.getInstance().getConfigDir().resolve("lumen");
        file = dir.resolve("config.json");
        layouts = dir.resolve("layouts");
        try {
            Files.createDirectories(layouts);
        } catch (IOException e) {
            LumenClient.LOGGER.error("Could not create config directory", e);
        }
    }

    public static Path directory() { return dir; }

    // ---- main config ----------------------------------------------------------------------------------------------

    public static void save() {
        if (file == null) return;
        JsonObject root = new JsonObject();
        root.addProperty("version", 1);

        JsonObject modules = new JsonObject();
        for (Module m : ModuleManager.all()) modules.add(m.name(), writeModule(m, true));
        root.add("modules", modules);

        JsonObject theme = new JsonObject();
        theme.addProperty("preset", ThemeManager.presetName());
        JsonObject colors = new JsonObject();
        for (int i = 0; i < ThemeManager.COUNT; i++) colors.add(ThemeManager.COLORS[i].name(), ThemeManager.COLORS[i].toJson());
        theme.add("colors", colors);
        JsonObject iface = new JsonObject();
        for (Setting<?> s : ThemeManager.INTERFACE) iface.add(s.name(), s.toJson());
        theme.add("interface", iface);
        root.add("theme", theme);

        JsonObject gui = new JsonObject();
        gui.addProperty("category", lastCategory);
        gui.addProperty("offsetX", windowOffsetX);
        gui.addProperty("offsetY", windowOffsetY);
        root.add("gui", gui);
        write(file, root);
    }

    public static void load() {
        if (file == null || !Files.exists(file)) return;
        JsonObject root = read(file);
        if (root == null) return;
        try {
            if (root.has("modules")) {
                JsonObject modules = root.getAsJsonObject("modules");
                for (Module m : ModuleManager.all()) {
                    if (modules.has(m.name())) readModule(m, modules.getAsJsonObject(m.name()), true, true);
                }
            }
            if (root.has("theme")) {
                JsonObject theme = root.getAsJsonObject("theme");
                if (theme.has("colors")) {
                    JsonObject colors = theme.getAsJsonObject("colors");
                    for (int i = 0; i < ThemeManager.COUNT; i++) {
                        String n = ThemeManager.COLORS[i].name();
                        if (colors.has(n)) ThemeManager.COLORS[i].fromJson(colors.get(n));
                    }
                }
                if (theme.has("interface")) {
                    JsonObject iface = theme.getAsJsonObject("interface");
                    for (Setting<?> s : ThemeManager.INTERFACE) if (iface.has(s.name())) s.fromJson(iface.get(s.name()));
                }
                if (theme.has("preset")) ThemeManager.setPresetName(theme.get("preset").getAsString());
            }
            if (root.has("gui")) {
                JsonObject gui = root.getAsJsonObject("gui");
                if (gui.has("category")) lastCategory = gui.get("category").getAsString();
                if (gui.has("offsetX")) windowOffsetX = gui.get("offsetX").getAsFloat();
                if (gui.has("offsetY")) windowOffsetY = gui.get("offsetY").getAsFloat();
            }
        } catch (RuntimeException e) {
            LumenClient.LOGGER.error("Config is malformed, using defaults where needed", e);
        }
        FontManager.setFamily(FontManager.Family.byName(ThemeManager.FONT.get()));
        ThemeManager.snap();
    }

    private static JsonObject writeModule(Module m, boolean includeState) {
        JsonObject o = new JsonObject();
        if (includeState) {
            o.addProperty("enabled", m.enabled());
            o.addProperty("key", m.keybind.key());
        }
        JsonObject settings = new JsonObject();
        for (Setting<?> s : m.settings()) settings.add(s.name(), s.toJson());
        o.add("settings", settings);
        if (m instanceof HudModule h) {
            o.addProperty("x", h.hx);
            o.addProperty("y", h.hy);
        }
        return o;
    }

    private static void readModule(Module m, JsonObject o, boolean includeState, boolean includeSettings) {
        if (includeState) {
            if (o.has("enabled")) m.setEnabled(o.get("enabled").getAsBoolean(), false);
            if (o.has("key")) m.keybind.fromJson(o.get("key"));
        }
        if (includeSettings && o.has("settings")) {
            JsonObject settings = o.getAsJsonObject("settings");
            for (Setting<?> s : m.settings()) if (settings.has(s.name())) s.fromJson(settings.get(s.name()));
        }
        if (m instanceof HudModule h) {
            if (o.has("x")) h.hx = o.get("x").getAsFloat();
            if (o.has("y")) h.hy = o.get("y").getAsFloat();
        }
    }

    // ---- HUD layouts ----------------------------------------------------------------------------------------------

    public static List<String> listLayouts() {
        List<String> out = new ArrayList<>();
        if (layouts == null || !Files.isDirectory(layouts)) return out;
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(layouts, "*.json")) {
            for (Path p : ds) {
                String n = p.getFileName().toString();
                out.add(n.substring(0, n.length() - 5));
            }
        } catch (IOException e) {
            LumenClient.LOGGER.warn("Could not list layouts", e);
        }
        out.sort(String.CASE_INSENSITIVE_ORDER);
        return out;
    }

    public static String sanitizeName(String name) {
        String s = name.trim().replaceAll("[^A-Za-z0-9 _\\-]", "");
        if (s.length() > 32) s = s.substring(0, 32);
        return s.isEmpty() ? "Layout" : s;
    }

    public static boolean saveLayout(String name) {
        JsonObject root = new JsonObject();
        JsonObject elements = new JsonObject();
        for (HudModule h : ModuleManager.hud()) {
            JsonObject o = writeModule(h, false);
            o.addProperty("enabled", h.enabled());
            elements.add(h.name(), o);
        }
        root.add("elements", elements);
        return write(layouts.resolve(sanitizeName(name) + ".json"), root);
    }

    public static boolean loadLayout(String name) {
        Path p = layouts.resolve(sanitizeName(name) + ".json");
        JsonObject root = read(p);
        if (root == null || !root.has("elements")) return false;
        JsonObject elements = root.getAsJsonObject("elements");
        for (HudModule h : ModuleManager.hud()) {
            if (!elements.has(h.name())) continue;
            JsonObject o = elements.getAsJsonObject(h.name());
            readModule(h, o, false, true);
            if (o.has("enabled")) h.setEnabled(o.get("enabled").getAsBoolean(), false);
        }
        return true;
    }

    public static boolean deleteLayout(String name) {
        try {
            return Files.deleteIfExists(layouts.resolve(sanitizeName(name) + ".json"));
        } catch (IOException e) {
            LumenClient.LOGGER.warn("Could not delete layout {}", name, e);
            return false;
        }
    }

    // ---- io -------------------------------------------------------------------------------------------------------

    private static boolean write(Path target, JsonElement json) {
        try {
            Files.createDirectories(target.getParent());
            Path tmp = target.resolveSibling(target.getFileName().toString().toLowerCase(Locale.ROOT) + ".tmp");
            try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                GSON.toJson(json, w);
            }
            try {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicUnsupported) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) {
            LumenClient.LOGGER.error("Could not write {}", target, e);
            return false;
        }
    }

    private static JsonObject read(Path p) {
        if (!Files.exists(p)) return null;
        try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
            JsonElement e = JsonParser.parseReader(r);
            return e != null && e.isJsonObject() ? e.getAsJsonObject() : null;
        } catch (IOException | RuntimeException e) {
            LumenClient.LOGGER.error("Could not read {}", p, e);
            return null;
        }
    }
}
