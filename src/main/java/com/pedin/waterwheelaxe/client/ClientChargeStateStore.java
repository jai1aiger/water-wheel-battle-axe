package com.pedin.waterwheelaxe.client;

import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientChargeStateStore {
    public static final int PHASE_IDLE = 0;
    public static final int PHASE_CHARGING = 1;
    public static final int PHASE_READY = 2;

    private static final long DOUBLE_CLICK_WINDOW_MS = 450L;
    private static final long LOCAL_COOLDOWN_MS = 5000L;

    public record Entry(int phase, float progress) {}

    public record SlamEntry(long startMs, int durationTicks) {}

    private static final Map<UUID, Entry> STATES = new ConcurrentHashMap<>();
    private static final Map<UUID, SlamEntry> SLAMS = new ConcurrentHashMap<>();
    private static long localLastQuickTapMs = 0L;
    private static long localSlamCooldownUntilMs = 0L;

    private ClientChargeStateStore() {}

    public static void update(UUID playerId, int phase, float progress) {
        if (phase == PHASE_IDLE) {
            STATES.remove(playerId);
        } else {
            STATES.put(playerId, new Entry(phase, progress));
        }
    }

    public static void updateSlam(UUID playerId, boolean active, int durationTicks) {
        if (!active || durationTicks <= 0) {
            SLAMS.remove(playerId);
            return;
        }
        long nowMs = System.currentTimeMillis();
        SlamEntry existing = SLAMS.get(playerId);
        // Keep predicted local slam running seamlessly if server confirms within ~200ms
        if (existing != null && (nowMs - existing.startMs()) < 220L) {
            return;
        }
        SLAMS.put(playerId, new SlamEntry(nowMs, durationTicks));
    }

    public static void recordLocalQuickTap() {
        localLastQuickTapMs = System.currentTimeMillis();
    }

    public static boolean consumeLocalDoubleClickForSlam(UUID playerId) {
        if (isReady(playerId) || isSlamActive(playerId)) {
            return false;
        }
        long nowMs = System.currentTimeMillis();
        if (nowMs - localLastQuickTapMs > DOUBLE_CLICK_WINDOW_MS) {
            return false;
        }
        localLastQuickTapMs = 0L;
        if (nowMs < localSlamCooldownUntilMs) {
            return false;
        }
        localSlamCooldownUntilMs = nowMs + LOCAL_COOLDOWN_MS;
        SLAMS.put(playerId, new SlamEntry(nowMs, 16));
        return true;
    }

    public static Entry get(UUID playerId) {
        return STATES.getOrDefault(playerId, new Entry(PHASE_IDLE, 0.0F));
    }

    public static boolean isWheelActive(UUID playerId) {
        int phase = get(playerId).phase();
        return phase == PHASE_CHARGING || phase == PHASE_READY;
    }

    public static boolean isReady(UUID playerId) {
        return get(playerId).phase() == PHASE_READY;
    }

    public static boolean isSlamActive(UUID playerId) {
        SlamEntry slam = SLAMS.get(playerId);
        if (slam == null) {
            return false;
        }
        float ageTicks = (System.currentTimeMillis() - slam.startMs()) / 50.0F;
        if (ageTicks >= slam.durationTicks()) {
            SLAMS.remove(playerId, slam);
            return false;
        }
        return true;
    }

    public static float getSlamAgeTicks(LivingEntity entity) {
        SlamEntry slam = SLAMS.get(entity.getUUID());
        if (slam == null) {
            return -1.0F;
        }
        float ageTicks = (System.currentTimeMillis() - slam.startMs()) / 50.0F;
        if (ageTicks >= slam.durationTicks()) {
            SLAMS.remove(entity.getUUID(), slam);
            return -1.0F;
        }
        return ageTicks;
    }

    public static void clear() {
        STATES.clear();
        SLAMS.clear();
        localLastQuickTapMs = 0L;
        localSlamCooldownUntilMs = 0L;
    }
}
