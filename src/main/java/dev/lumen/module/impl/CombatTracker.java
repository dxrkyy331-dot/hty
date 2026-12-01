package dev.lumen.module.impl;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

/** Client-side bookkeeping of your own attacks, fed by Fabric's AttackEntityCallback. */
public final class CombatTracker {
    private CombatTracker() {}

    public static LivingEntity lastTarget;
    public static long lastTargetTime;
    public static int combo;
    public static long lastHitTime;
    public static double lastReach = -1;
    private static int lastHurtTime;

    public static void onAttack(Entity target) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();
        if (now - lastHitTime > 2500) combo = 0;
        combo++;
        lastHitTime = now;
        if (target instanceof LivingEntity living) {
            lastTarget = living;
            lastTargetTime = now;
        }
        if (mc.player != null) {
            HitResult hr = mc.crosshairTarget;
            if (hr instanceof EntityHitResult ehr && ehr.getEntity() == target) {
                lastReach = mc.player.getEyePos().distanceTo(ehr.getPos());
            } else {
                lastReach = mc.player.distanceTo(target);
            }
        }
    }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null) {
            combo = 0;
            lastTarget = null;
            return;
        }
        int ht = mc.player.hurtTime;
        if (ht > lastHurtTime) combo = 0; // you were hit: combo broken
        lastHurtTime = ht;
        if (System.currentTimeMillis() - lastHitTime > 2500) combo = 0;
        if (mc.targetedEntity instanceof LivingEntity living && living.isAlive()) {
            lastTarget = living;
            lastTargetTime = System.currentTimeMillis();
        }
        if (lastTarget != null && (!lastTarget.isAlive() || lastTarget.isRemoved())) {
            if (System.currentTimeMillis() - lastTargetTime > 1200) lastTarget = null;
        }
    }
}
