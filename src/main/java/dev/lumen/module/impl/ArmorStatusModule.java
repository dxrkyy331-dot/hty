package dev.lumen.module.impl;

import dev.lumen.hud.HudModule;
import dev.lumen.module.Category;
import dev.lumen.render.CustomRenderer;
import dev.lumen.setting.BooleanSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public final class ArmorStatusModule extends HudModule {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
    public final ModeSetting layout = add(new ModeSetting("Layout", "Arrange items", "Vertical", "Vertical", "Horizontal"));
    public final ModeSetting durability = add(new ModeSetting("Durability", "How durability is shown", "Percent", "Percent", "Value", "None"));
    public final BooleanSetting mainHand = add(new BooleanSetting("Main Hand", "Include the held item", true));

    private ItemStack[] previewStacks;
    private final ItemStack[] stacks = new ItemStack[SLOTS.length];
    private final String[] labels = new String[SLOTS.length];
    private final int[] lastDamage = new int[SLOTS.length];
    private final int[] lastMode = new int[SLOTS.length];

    public ArmorStatusModule() {
        super("Armor Status", "Shows equipped armor and durability", Category.PLAYER, "armor", false, 0.992f, 0.42f);
    }

    @Override
    public void render(boolean preview) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int count = 0;
        for (int i = 0; i < SLOTS.length; i++) {
            if (i == 4 && !mainHand.on()) continue;
            ItemStack s = mc.player == null ? ItemStack.EMPTY : mc.player.getEquippedStack(SLOTS[i]);
            if (s.isEmpty() && preview) s = preview(i);
            if (s.isEmpty()) continue;
            stacks[count] = s;
            labels[count] = durabilityText(s, count);
            count++;
        }
        boolean vertical = layout.is("Vertical");
        float cell = 18, pad = 4;
        float textW = 0;
        if (!durability.is("None")) {
            for (int i = 0; i < count; i++) if (labels[i] != null) textW = Math.max(textW, CustomRenderer.width(labels[i], 7.5f, false));
        }
        float w, h;
        if (vertical) {
            w = pad + cell + (textW > 0 ? 3 + textW : 0) + pad;
            h = pad * 2 + Math.max(1, count) * cell;
        } else {
            w = pad * 2 + Math.max(1, count) * (cell + 2);
            h = pad + cell + (textW > 0 ? 9 : 0) + pad;
        }
        panel(w, h);
        DrawContext ctx = CustomRenderer.context();
        for (int i = 0; i < count; i++) {
            float ix = vertical ? pad + 1 : pad + i * (cell + 2) + 1;
            float iy = vertical ? pad + i * cell + 1 : pad + 1;
            CustomRenderer.flushAll();
            ctx.getMatrices().push();
            ctx.getMatrices().translate(ix, iy, 0f);
            ctx.drawItem(stacks[i], 0, 0);
            ctx.getMatrices().pop();
            if (labels[i] != null && textW > 0) {
                int c = durabilityColor(stacks[i]);
                if (vertical) CustomRenderer.text(labels[i], pad + cell + 3, iy + 4.5f, c, 7.5f, false);
                else CustomRenderer.textCentered(labels[i], ix + 8, pad + cell + 1, c, 6.5f, false);
            }
            stacks[i] = null;
        }
        width = w;
        height = h;
    }

    private ItemStack preview(int i) {
        if (previewStacks == null) {
            previewStacks = new ItemStack[]{new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE),
                    new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS), new ItemStack(Items.DIAMOND_SWORD)};
        }
        return previewStacks[i];
    }

    private String durabilityText(ItemStack s, int slot) {
        if (!s.isDamageable() || durability.is("None")) return null;
        int damage = s.getDamage();
        int mode = durability.index();
        if (damage == lastDamage[slot] && mode == lastMode[slot] && labels[slot] != null) return labels[slot];
        lastDamage[slot] = damage;
        lastMode[slot] = mode;
        int max = s.getMaxDamage();
        int left = max - damage;
        return durability.is("Percent") ? Math.round(left * 100f / max) + "%" : Integer.toString(left);
    }

    private int durabilityColor(ItemStack s) {
        if (!s.isDamageable()) return valueColor();
        float f = 1f - (float) s.getDamage() / s.getMaxDamage();
        if (f > 0.5f) return valueColor();
        return f > 0.2f ? ThemeManager.warning() : ThemeManager.danger();
    }

    @SuppressWarnings("unused")
    private static int dim(int c) { return ColorUtil.mulAlpha(c, 0.7f); }
}
