package dev.lumen.module;

import dev.lumen.hud.HudModule;
import dev.lumen.module.impl.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ModuleManager {
    private ModuleManager() {}

    private static final List<Module> MODULES = new ArrayList<>();
    private static final List<HudModule> HUD = new ArrayList<>();
    private static final Map<Category, List<Module>> BY_CATEGORY = new EnumMap<>(Category.class);
    private static final boolean[] KEY_STATE = new boolean[GLFW.GLFW_KEY_LAST + 1];

    public static void init() {
        for (Category c : Category.values()) BY_CATEGORY.put(c, new ArrayList<>());
        // Combat
        register(new TargetHudModule());
        register(new ComboCounterModule());
        register(new ReachDisplayModule());
        // Visuals
        register(new WatermarkModule());
        register(new ModuleListModule());
        register(new KeystrokesModule());
        register(new NotificationsModule());
        // Movement
        register(new ToggleSprintModule());
        register(new SpeedModule());
        register(new DirectionModule());
        // Player
        register(new CoordinatesModule());
        register(new ArmorStatusModule());
        // World
        register(new ClockModule());
        register(new DayCounterModule());
        // Misc
        register(new FpsModule());
        register(new MemoryModule());
        register(new SessionTimerModule());
    }

    private static void register(Module m) {
        MODULES.add(m);
        BY_CATEGORY.get(m.category()).add(m);
        if (m instanceof HudModule h) HUD.add(h);
    }

    public static List<Module> all() { return MODULES; }

    public static List<HudModule> hud() { return HUD; }

    public static List<Module> in(Category c) { return BY_CATEGORY.getOrDefault(c, Collections.emptyList()); }

    public static int enabledCount(Category c) {
        int n = 0;
        for (Module m : in(c)) if (m.enabled()) n++;
        return n;
    }

    public static Module byName(String name) {
        for (Module m : MODULES) if (m.name().equalsIgnoreCase(name)) return m;
        return null;
    }

    @SuppressWarnings("unchecked")
    public static <T extends Module> T get(Class<T> type) {
        for (Module m : MODULES) if (type.isInstance(m)) return (T) m;
        return null;
    }

    public static void tick(MinecraftClient mc) {
        for (Module m : MODULES) {
            if (m.enabled()) m.onTick(mc);
        }
        if (mc.currentScreen == null && mc.player != null) handleKeys(mc);
        else clearKeys(mc);
    }

    /** Edge-triggered module keybinds while no screen is open. */
    private static void handleKeys(MinecraftClient mc) {
        long window = mc.getWindow().getHandle();
        for (Module m : MODULES) {
            int key = m.keybind.key();
            if (key < 0 || key > GLFW.GLFW_KEY_LAST) continue;
            boolean down = InputUtil.isKeyPressed(window, key);
            if (down && !KEY_STATE[key]) m.toggle();
        }
        for (Module m : MODULES) {
            int key = m.keybind.key();
            if (key >= 0 && key <= GLFW.GLFW_KEY_LAST) KEY_STATE[key] = InputUtil.isKeyPressed(window, key);
        }
    }

    /** While a screen is open, remember held keys so closing the GUI doesn't fire a toggle. */
    private static void clearKeys(MinecraftClient mc) {
        if (mc.getWindow() == null) return;
        long window = mc.getWindow().getHandle();
        for (Module m : MODULES) {
            int key = m.keybind.key();
            if (key >= 0 && key <= GLFW.GLFW_KEY_LAST) KEY_STATE[key] = InputUtil.isKeyPressed(window, key);
        }
    }
}
