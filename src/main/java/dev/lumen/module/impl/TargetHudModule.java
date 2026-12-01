package dev.lumen.module.impl;

import dev.lumen.anim.Animation;
import dev.lumen.hud.HudModule;
import dev.lumen.module.Category;
import dev.lumen.render.CustomRenderer;
import dev.lumen.setting.BooleanSetting;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;

/** Information card about the entity you are looking at or last hit. */
public final class TargetHudModule extends HudModule {
    public final BooleanSetting showDistance = add(new BooleanSetting("Distance", "Show distance to the target", true));
    private final Animation health = new Animation(1f, 9f);
    private final Animation visible = new Animation(0f, 12f);
    private LivingEntity shown;
    private String name = "Opponent", hp = "20.0", dist = "";
    private int lastHpKey = -1, lastDistKey = -1;
    private char initial = 'O';

    public TargetHudModule() {
        super("Target HUD", "Health and distance of your current target", Category.COMBAT, "target", true, 0.5f + 0.02f, 0.53f);
    }

    @Override
    public void render(boolean preview) {
        MinecraftClient mc = MinecraftClient.getInstance();
        LivingEntity t = CombatTracker.lastTarget;
        boolean active = t != null && System.currentTimeMillis() - CombatTracker.lastTargetTime < 3000;
        float vis = visible.animate(active || preview);
        if (vis <= 0.01f) {
            width = 130;
            height = 38;
            return;
        }
        float hpNow = 15f, hpMax = 20f, distance = 3.1f;
        if (active) {
            if (t != shown) {
                shown = t;
                name = t.getName().getString();
                initial = name.isEmpty() ? '?' : Character.toUpperCase(name.charAt(0));
                lastHpKey = -1;
            }
            hpNow = t.getHealth();
            hpMax = Math.max(1f, t.getMaxHealth());
            distance = mc.player == null ? 0 : mc.player.distanceTo(t);
        } else if (shown == null) {
            name = "Opponent";
            initial = 'O';
        }
        int hpKey = Math.round(hpNow * 10);
        if (hpKey != lastHpKey) {
            lastHpKey = hpKey;
            hp = String.format("%.1f HP", hpNow);
        }
        int dk = Math.round(distance * 10);
        if (dk != lastDistKey) {
            lastDistKey = dk;
            dist = String.format("%.1fm", distance);
        }
        float w = 136, h = 40;
        float prev = CustomRenderer.alpha();
        CustomRenderer.setAlpha(prev * vis);
        CustomRenderer.pushScale(w / 2, h / 2, 0.92f + 0.08f * vis);
        panel(w, h);
        // avatar
        float ax = 7, ay = 7, as = 26;
        CustomRenderer.round4(ax, ay, as, as, Math.min(radius(), 6), ThemeManager.accent(), ThemeManager.accent2(),
                ColorUtil.shade(ThemeManager.accent2(), -0.2f), ColorUtil.shade(ThemeManager.accent(), -0.2f));
        CustomRenderer.textCentered(String.valueOf(initial), ax + as / 2, CustomRenderer.centerY(ay, as, 12f), ThemeManager.onAccent(), 12f, true);
        float tx = ax + as + 7;
        String nm = name.length() > 16 ? name.substring(0, 15) + "…" : name;
        CustomRenderer.text(nm, tx, 8, valueColor(), 8.5f, true);
        if (showDistance.on()) CustomRenderer.textRight(dist, w - 7, 8.5f, ColorUtil.mulAlpha(valueColor(), 0.6f), 7f, false);
        CustomRenderer.text(hp, tx, 19, ColorUtil.mulAlpha(valueColor(), 0.75f), 7f, false);
        float frac = health.animate(Math.max(0f, Math.min(1f, hpNow / hpMax)));
        float bw = w - tx - 7;
        CustomRenderer.round(tx, h - 10, bw, 3.5f, 1.75f, ThemeManager.overlay(0.1f));
        int lowC = ThemeManager.danger();
        int c1 = frac < 0.3f ? lowC : ThemeManager.accent();
        int c2 = frac < 0.3f ? ColorUtil.shade(lowC, 0.2f) : ThemeManager.accent2();
        if (frac > 0.01f) CustomRenderer.roundH(tx, h - 10, bw * frac, 3.5f, 1.75f, c1, c2);
        CustomRenderer.pop();
        CustomRenderer.setAlpha(prev);
        width = w;
        height = h;
    }
}
