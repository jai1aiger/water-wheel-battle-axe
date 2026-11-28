package com.pedin.waterwheelaxe.client;

import net.minecraft.client.Minecraft;

public final class ScreenShakeManager {
    private static int ticksRemaining = 0;
    private static int totalTicks = 1;
    private static float maxIntensity = 0.0F;
    private static float age = 0.0F;

    private ScreenShakeManager() {}

    public static void trigger(double x, double y, double z, float baseIntensity, int durationTicks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        double dist = Math.sqrt(mc.player.distanceToSqr(x, y, z));
        double maxRange = 32.0D;
        if (dist > maxRange) {
            return;
        }
        float atten = (float) Math.max(0.0D, 1.0D - (dist / maxRange));
        float effective = baseIntensity * (0.35F + 0.65F * atten);
        if (effective > maxIntensity || ticksRemaining <= 0) {
            maxIntensity = effective;
            totalTicks = Math.max(1, durationTicks);
            ticksRemaining = totalTicks;
        } else {
            ticksRemaining = Math.max(ticksRemaining, durationTicks);
        }
    }

    public static void tick() {
        if (ticksRemaining > 0) {
            ticksRemaining--;
            age += 1.0F;
            if (ticksRemaining == 0) {
                maxIntensity = 0.0F;
            }
        }
    }

    public static void clear() {
        ticksRemaining = 0;
        totalTicks = 1;
        maxIntensity = 0.0F;
        age = 0.0F;
    }

    public static boolean isActive() {
        return ticksRemaining > 0 && maxIntensity > 0.001F;
    }

    public static float currentStrength(float partialTick) {
        if (!isActive()) {
            return 0.0F;
        }
        float rem = Math.max(0.0F, ticksRemaining - partialTick);
        float progress = rem / (float) totalTicks;
        return maxIntensity * progress * progress;
    }

    public static float yawOffset(float partialTick) {
        float t = age + partialTick;
        return currentStrength(partialTick) * 3.8F * (float) (Math.sin(t * 2.9D) * Math.cos(t * 1.4D));
    }

    public static float pitchOffset(float partialTick) {
        float t = age + partialTick;
        return currentStrength(partialTick) * 3.4F * (float) (Math.cos(t * 3.3D) * Math.sin(t * 1.7D));
    }

    public static float verticalJolt(float partialTick) {
        float t = age + partialTick;
        return currentStrength(partialTick) * 0.20F * (float) Math.sin(t * 3.7D);
    }

    public static float lateralJolt(float partialTick) {
        float t = age + partialTick;
        return currentStrength(partialTick) * 0.14F * (float) Math.cos(t * 2.6D);
    }
}
