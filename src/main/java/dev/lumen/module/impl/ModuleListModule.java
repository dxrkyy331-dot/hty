package dev.lumen.module.impl;

import dev.lumen.anim.Animation;
import dev.lumen.hud.HudModule;
import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.module.ModuleManager;
import dev.lumen.render.CustomRenderer;
import dev.lumen.setting.BooleanSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Animated list of enabled modules, sorted by width. */
public final class ModuleListModule extends HudModule {
    public final ModeSetting colorMode = add(new ModeSetting("Color Mode", "How lines are coloured", "Gradient", "Gradient", "Accent", "Text", "Rainbow"));
    public final BooleanSetting sideBar = add(new BooleanSetting("Side Bar", "Accent bar next to each line", true));
    public final BooleanSetting hideHud = add(new BooleanSetting("Hide HUD Modules", "Only list modules that are not HUD elements", false));

    private final List<Module> order = new ArrayList<>();
    private final Map<Module, Animation> anims = new IdentityHashMap<>();
    private final float[] widths = new float[64];

    public ModuleListModule() {
        super("Module List", "List of enabled modules on screen", Category.VISUALS, "list", true, 0.992f, 0.012f);
    }

    @Override
    public void render(boolean preview) {
        if (order.isEmpty()) {
            for (Module m : ModuleManager.all()) {
                if (m == this) continue;
                order.add(m);
                anims.put(m, new Animation(m.enabled() ? 1f : 0f, 14f));
            }
        }
        float size = 8.5f, lineH = 13f, padX = 5;
        // insertion sort by current text width (stable, no allocation)
        for (int i = 0; i < order.size(); i++) widths[i] = CustomRenderer.width(order.get(i).name(), size, false);
        for (int i = 1; i < order.size(); i++) {
            Module m = order.get(i);
            float w = widths[i];
            int j = i - 1;
            while (j >= 0 && widths[j] < w) {
                order.set(j + 1, order.get(j));
                widths[j + 1] = widths[j];
                j--;
            }
            order.set(j + 1, m);
            widths[j + 1] = w;
        }
        float maxW = 60;
        for (int i = 0; i < order.size(); i++) maxW = Math.max(maxW, widths[i] + padX * 2 + 3);
        boolean right = rightAnchored();
        float y = 0;
        int index = 0;
        for (int i = 0; i < order.size(); i++) {
            Module m = order.get(i);
            boolean show = m.enabled() && !(hideHud.on() && m instanceof HudModule);
            float a = anims.get(m).animate(show);
            if (a <= 0.01f) continue;
            float lw = widths[i] + padX * 2 + (sideBar.on() ? 2 : 0);
            float x = right ? maxW - lw + (1 - a) * (lw + 6) : -(1 - a) * (lw + 6);
            float h = lineH * a;
            int c = lineColor(index);
            float prev = CustomRenderer.alpha();
            CustomRenderer.setAlpha(prev * a);
            if (background.on()) CustomRenderer.rect(x, y, lw, h, ColorUtil.mulAlpha(ThemeManager.panel(), backgroundOpacity.getFloat()));
            if (sideBar.on()) CustomRenderer.rect(right ? x + lw - 2 : x, y, 2, h, c);
            CustomRenderer.text(m.name(), x + padX + (right || !sideBar.on() ? 0 : 2), y + (h - size * 0.78f) / 2f, c, size, false);
            CustomRenderer.setAlpha(prev);
            y += h;
            index++;
        }
        width = maxW;
        height = Math.max(y, 13);
    }

    private int lineColor(int index) {
        float t = index * 0.09f;
        return switch (colorMode.get()) {
            case "Accent" -> ThemeManager.accent();
            case "Text" -> valueColor();
            case "Rainbow" -> ColorUtil.hsv((dev.lumen.anim.AnimationManager.time() * 0.15f + t) % 1f, 0.6f, 1f, 255);
            default -> {
                float w = (float) (Math.sin(dev.lumen.anim.AnimationManager.time() * 2.0 - index * 0.45) * 0.5 + 0.5);
                yield ColorUtil.lerp(ThemeManager.accent(), ThemeManager.accent2(), w);
            }
        };
    }
}
