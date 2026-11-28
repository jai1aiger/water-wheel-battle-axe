package com.pedin.waterwheelaxe.ability;

import com.pedin.waterwheelaxe.entity.ThrownWaterAxeEntity;
import com.pedin.waterwheelaxe.network.ChargeStatePayload;
import com.pedin.waterwheelaxe.network.ImpactShakePayload;
import com.pedin.waterwheelaxe.network.ModNetworking;
import com.pedin.waterwheelaxe.network.SlamStatePayload;
import com.pedin.waterwheelaxe.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class WaterWheelStateManager {
    public static final int MAX_CHARGE_TICKS = 200; // 10 seconds at 20 TPS
    public static final int VISUAL_SYNC_DELAY_TICKS = 5;
    public static final int QUICK_TAP_MAX_CHARGE_TICKS = 6;
    public static final long DOUBLE_CLICK_WINDOW_MS = 450L;

    public static final double AURA_RADIUS = 4.0D;
    public static final double INNER_PUSH_RADIUS = 2.6D;
    public static final float AURA_DAMAGE = 2.0F; // 1 heart

    public static final int SLAM_DURATION_TICKS = 16;
    public static final int SLAM_IMPACT_TICK = 9;
    public static final int SLAM_COOLDOWN_TICKS = 100; // 5 seconds
    public static final double SLAM_RADIUS = 10.0D;
    public static final int SLAM_BLOCK_RADIUS = 3;
    public static final double SLAM_PUSH_HORIZONTAL = 1.66D; // ~15 blocks pushback
    public static final double SLAM_PUSH_VERTICAL = 0.74D;
    public static final float SLAM_DAMAGE = 10.0F; // Medium damage (5 hearts)
    public static final double SLAM_SHAKE_RADIUS = 32.0D;
    public static final long SLAM_CRACK_DURATION_TICKS = 35L;

    private static final DustParticleOptions EARTH_DUST = new DustParticleOptions(0x8C7355, 2.2F);
    private static final DustParticleOptions STONE_DUST = new DustParticleOptions(0xA69E92, 1.9F);

    public enum Phase {
        IDLE(0),
        CHARGING(1),
        READY_TO_THROW(2);

        public final int id;

        Phase(int id) {
            this.id = id;
        }
    }

    private record CrackedBlockEntry(int breakerId, BlockPos pos) {}

    private static final class PlayerState {
        Phase phase = Phase.IDLE;
        int chargeTicks = 0;
        InteractionHand hand = InteractionHand.MAIN_HAND;
        final Map<UUID, Long> lastDamageTick = new HashMap<>();
        final Map<UUID, Long> lastPushTick = new HashMap<>();
        UUID activeProjectileId = null;

        long lastQuickTapMs = 0L;
        boolean slamActive = false;
        int slamTicks = 0;
        boolean slamImpacted = false;
        long slamCooldownEndTick = -1000L;
        Vec3 lastImpactPos = Vec3.ZERO;
        Vec3 lastImpactForward = new Vec3(0.0D, 0.0D, 1.0D);
        final List<CrackedBlockEntry> crackedBlocks = new ArrayList<>();
        long clearCracksTick = -1L;

        final ServerBossEvent bossBar = new ServerBossEvent(
                UUID.randomUUID(),
                Component.literal("Charge"),
                BossEvent.BossBarColor.BLUE,
                BossEvent.BossBarOverlay.PROGRESS
        );

        PlayerState() {
            bossBar.setVisible(false);
        }
    }

    private static final Map<UUID, PlayerState> STATES = new ConcurrentHashMap<>();

    private WaterWheelStateManager() {}

    private static PlayerState getOrCreate(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new PlayerState());
    }

    public static boolean isHoldingAxe(Player player) {
        return player.getMainHandItem().is(ModItems.WATER_WHEEL_AXE)
                || player.getOffhandItem().is(ModItems.WATER_WHEEL_AXE);
    }

    public static boolean isReadyToThrow(ServerPlayer player) {
        PlayerState state = STATES.get(player.getUUID());
        return state != null && state.phase == Phase.READY_TO_THROW;
    }

    public static boolean isWheelActive(ServerPlayer player) {
        PlayerState state = STATES.get(player.getUUID());
        return state != null && (state.phase == Phase.CHARGING || state.phase == Phase.READY_TO_THROW);
    }

    public static boolean isSlamActive(ServerPlayer player) {
        PlayerState state = STATES.get(player.getUUID());
        return state != null && state.slamActive;
    }

    public static void recordQuickUseOnTap(ServerPlayer player) {
        PlayerState state = getOrCreate(player);
        state.lastQuickTapMs = System.currentTimeMillis();
    }

    public static boolean tryTriggerDoubleClickSlam(ServerPlayer player, InteractionHand hand) {
        PlayerState state = getOrCreate(player);
        if (state.phase == Phase.READY_TO_THROW || state.slamActive) {
            return false;
        }
        long nowMs = System.currentTimeMillis();
        if (nowMs - state.lastQuickTapMs > DOUBLE_CLICK_WINDOW_MS) {
            return false;
        }
        state.lastQuickTapMs = 0L;

        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }
        long gameTime = level.getGameTime();
        if (gameTime < state.slamCooldownEndTick) {
            long remTicks = state.slamCooldownEndTick - gameTime;
            double remSec = Math.max(0.1D, remTicks / 20.0D);
            player.sendSystemMessage(
                    Component.literal(String.format("Ground Chop Cooldown: %.1fs", remSec)),
                    true
            );
            return false;
        }

        if (state.phase != Phase.IDLE) {
            reset(player, state);
        }

        state.hand = hand;
        state.slamActive = true;
        state.slamTicks = 0;
        state.slamImpacted = false;
        state.slamCooldownEndTick = gameTime + SLAM_COOLDOWN_TICKS;

        Vec3 look = player.getLookAngle();
        double fx = look.x;
        double fz = look.z;
        double fLen = Math.hypot(fx, fz);
        if (fLen < 1.0E-4D) {
            double rad = Math.toRadians(player.getYRot());
            fx = -Math.sin(rad);
            fz = Math.cos(rad);
        } else {
            fx /= fLen;
            fz /= fLen;
        }
        state.lastImpactForward = new Vec3(fx, 0.0D, fz);

        level.playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_STRONG,
                SoundSource.PLAYERS,
                0.9F,
                0.75F
        );

        ModNetworking.broadcastToTrackingAndSelf(
                player,
                new SlamStatePayload(player.getUUID(), true, SLAM_DURATION_TICKS, SLAM_IMPACT_TICK)
        );
        return true;
    }

    public static void startCharging(ServerPlayer player, InteractionHand hand) {
        PlayerState state = getOrCreate(player);
        state.phase = Phase.CHARGING;
        state.chargeTicks = 0;
        state.hand = hand;
        state.lastDamageTick.clear();
        state.lastPushTick.clear();
    }

    public static void tickChargingUse(ServerPlayer player) {
        PlayerState state = STATES.get(player.getUUID());
        if (state == null || state.phase == Phase.IDLE || state.slamActive) {
            return;
        }
        if (state.phase == Phase.CHARGING) {
            if (state.chargeTicks < MAX_CHARGE_TICKS) {
                state.chargeTicks++;
            }
            if (state.chargeTicks < VISUAL_SYNC_DELAY_TICKS) {
                return;
            }
            if (state.chargeTicks == VISUAL_SYNC_DELAY_TICKS) {
                state.bossBar.setName(Component.literal("Charge"));
                state.bossBar.setColor(BossEvent.BossBarColor.BLUE);
                state.bossBar.setOverlay(BossEvent.BossBarOverlay.PROGRESS);
                state.bossBar.addPlayer(player);
                state.bossBar.setVisible(true);
                sync(player, state);
            }

            float progress = Math.min(1.0F, state.chargeTicks / (float) MAX_CHARGE_TICKS);
            state.bossBar.setProgress(progress);

            if (state.chargeTicks % 20 == 1) {
                player.level().playSound(
                        null,
                        player.getX(), player.getY(), player.getZ(),
                        SoundEvents.PLAYER_SPLASH,
                        SoundSource.PLAYERS,
                        0.45F,
                        0.9F + progress * 0.4F
                );
            }

            if (state.chargeTicks >= MAX_CHARGE_TICKS) {
                state.phase = Phase.READY_TO_THROW;
                state.bossBar.setProgress(1.0F);
                player.level().playSound(
                        null,
                        player.getX(), player.getY(), player.getZ(),
                        SoundEvents.TRIDENT_RETURN,
                        SoundSource.PLAYERS,
                        1.0F,
                        1.2F
                );
                sync(player, state);
            } else if (state.chargeTicks % 4 == 0) {
                sync(player, state);
            }
        }
    }

    public static void onReleaseUse(ServerPlayer player) {
        PlayerState state = STATES.get(player.getUUID());
        if (state == null) {
            return;
        }
        if (state.phase == Phase.CHARGING && state.chargeTicks < MAX_CHARGE_TICKS) {
            if (state.chargeTicks <= QUICK_TAP_MAX_CHARGE_TICKS) {
                state.lastQuickTapMs = System.currentTimeMillis();
            }
            reset(player, state);
        }
    }

    public static boolean consumeReadyThrow(ServerPlayer player, InteractionHand hand) {
        PlayerState state = STATES.get(player.getUUID());
        if (state == null || state.phase != Phase.READY_TO_THROW) {
            return false;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(ModItems.WATER_WHEEL_AXE)) {
            return false;
        }
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return false;
        }

        boolean offhand = hand == InteractionHand.OFF_HAND;
        int returnSlot = offhand ? -1 : player.getInventory().getSelectedSlot();
        ItemStack thrownCopy = stack.copy();

        reset(player, state);
        player.setItemInHand(hand, ItemStack.EMPTY);

        Vec3 look = player.getLookAngle().normalize();
        Vec3 spawnPos = player.getEyePosition().add(look.scale(0.9D));

        ThrownWaterAxeEntity projectile = new ThrownWaterAxeEntity(
                serverLevel,
                player,
                thrownCopy,
                returnSlot,
                offhand
        );
        projectile.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        projectile.setDeltaMovement(look.scale(2.15D));
        float yaw = (float) (Math.atan2(look.x, look.z) * (180.0D / Math.PI));
        projectile.setYRot(yaw);
        projectile.yRotO = yaw;
        serverLevel.addFreshEntity(projectile);
        state.activeProjectileId = projectile.getUUID();

        serverLevel.playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.TRIDENT_THROW.value(),
                SoundSource.PLAYERS,
                1.1F,
                0.95F
        );
        serverLevel.playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.TRIDENT_RIPTIDE_3.value(),
                SoundSource.PLAYERS,
                0.9F,
                1.15F
        );
        return true;
    }

    public static void tickServer(MinecraftServer server) {
        Iterator<Map.Entry<UUID, PlayerState>> it = STATES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, PlayerState> entry = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            PlayerState state = entry.getValue();

            if (player == null) {
                state.bossBar.removeAllPlayers();
                state.bossBar.setVisible(false);
                it.remove();
                continue;
            }

            tickBlockCrackCleanup(player, state);
            tickGroundChopSlam(player, state);

            if (state.phase == Phase.IDLE) {
                continue;
            }
            if (!player.isAlive() || !isHoldingAxe(player)) {
                reset(player, state);
                continue;
            }
            if (state.phase == Phase.CHARGING && !player.isUsingItem()) {
                if (state.chargeTicks <= QUICK_TAP_MAX_CHARGE_TICKS) {
                    state.lastQuickTapMs = System.currentTimeMillis();
                }
                reset(player, state);
                continue;
            }

            if (state.phase == Phase.READY_TO_THROW || state.chargeTicks >= VISUAL_SYNC_DELAY_TICKS) {
                applyHorizontalWaterWheelAura(player, state);
            }
        }
    }

    private static void tickBlockCrackCleanup(ServerPlayer player, PlayerState state) {
        if (state.crackedBlocks.isEmpty() || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (level.getGameTime() >= state.clearCracksTick) {
            clearCrackedBlocks(level, state);
        }
    }

    private static void clearCrackedBlocks(ServerLevel level, PlayerState state) {
        for (CrackedBlockEntry entry : state.crackedBlocks) {
            level.destroyBlockProgress(entry.breakerId(), entry.pos(), -1);
        }
        state.crackedBlocks.clear();
        state.clearCracksTick = -1L;
    }

    private static void tickGroundChopSlam(ServerPlayer player, PlayerState state) {
        if (!state.slamActive) {
            return;
        }
        if (!player.isAlive() || !isHoldingAxe(player)) {
            state.slamActive = false;
            ModNetworking.broadcastToTrackingAndSelf(
                    player,
                    new SlamStatePayload(player.getUUID(), false, 0, 0)
            );
            return;
        }

        state.slamTicks++;
        if (state.slamTicks == SLAM_IMPACT_TICK && !state.slamImpacted) {
            state.slamImpacted = true;
            executeGroundChopImpact(player, state);
        } else if (state.slamImpacted && state.slamTicks <= SLAM_IMPACT_TICK + 4) {
            spawnShockwaveRipple(player, state);
        }

        if (state.slamTicks >= SLAM_DURATION_TICKS) {
            state.slamActive = false;
            ModNetworking.broadcastToTrackingAndSelf(
                    player,
                    new SlamStatePayload(player.getUUID(), false, 0, 0)
            );
        }
    }

    private static void executeGroundChopImpact(ServerPlayer player, PlayerState state) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 fwd = state.lastImpactForward;
        double baseX = player.getX() + fwd.x * 1.35D;
        double baseZ = player.getZ() + fwd.z * 1.35D;
        BlockPos centerGround = findSurfacePos(level, baseX, player.getY(), baseZ);
        double impactY = centerGround != null ? centerGround.getY() + 1.0D : player.getY();
        Vec3 impactPos = new Vec3(baseX, impactY, baseZ);
        state.lastImpactPos = impactPos;

        // 1. Affect blocks within 3-block radius (fracture cracks + debris + dust pillars)
        clearCrackedBlocks(level, state);
        int centerBx = BlockPos.containing(baseX, player.getY(), baseZ).getX();
        int centerBz = BlockPos.containing(baseX, player.getY(), baseZ).getZ();
        int idx = 0;
        for (int dx = -SLAM_BLOCK_RADIUS; dx <= SLAM_BLOCK_RADIUS; dx++) {
            for (int dz = -SLAM_BLOCK_RADIUS; dz <= SLAM_BLOCK_RADIUS; dz++) {
                int distSq = dx * dx + dz * dz;
                if (distSq > SLAM_BLOCK_RADIUS * SLAM_BLOCK_RADIUS) {
                    continue;
                }
                BlockPos groundPos = findSurfacePos(level, centerBx + dx + 0.5D, player.getY(), centerBz + dz + 0.5D);
                if (groundPos == null) {
                    continue;
                }
                BlockState bs = level.getBlockState(groundPos);
                if (bs.isAir()) {
                    continue;
                }
                int stage = distSq <= 2 ? 8 : (distSq <= 5 ? 6 : 4);
                int breakerId = 0x40000000 | ((player.getId() * 67 + idx) & 0x0FFFFFFF);
                idx++;
                level.destroyBlockProgress(breakerId, groundPos, stage);
                state.crackedBlocks.add(new CrackedBlockEntry(breakerId, groundPos));

                double bx = groundPos.getX() + 0.5D;
                double by = groundPos.getY() + 1.05D;
                double bz = groundPos.getZ() + 0.5D;
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, bs), bx, by, bz, 8, 0.35, 0.25, 0.35, 0.22);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK_CRUMBLE, bs), bx, by + 0.1D, bz, 5, 0.25, 0.2, 0.25, 0.15);
                level.sendParticles(new BlockParticleOption(ParticleTypes.DUST_PILLAR, bs), bx, by, bz, 4, 0.2, 0.35, 0.2, 0.18);

                if ((dx == 0 && dz == 0) || (distSq >= 3 && distSq <= 5 && ((dx + dz) & 1) == 0)) {
                    level.levelEvent(null, 2001, groundPos, Block.getId(bs));
                }
            }
        }
        state.clearCracksTick = level.getGameTime() + SLAM_CRACK_DURATION_TICKS;

        // 2. Shockwave knockback (10-block radius -> ~15-block pushback) & medium damage
        AABB aoeBox = new AABB(impactPos, impactPos).inflate(SLAM_RADIUS + 1.0D, 5.5D, SLAM_RADIUS + 1.0D);
        List<Entity> victims = level.getEntities(player, aoeBox, target ->
                target.isAlive()
                        && target != player
                        && !target.isSpectator()
                        && !(target instanceof Projectile proj && proj.getOwner() == player)
        );

        for (Entity target : victims) {
            double dx = target.getX() - impactPos.x;
            double dz = target.getZ() - impactPos.z;
            double horizDist = Math.hypot(dx, dz);
            double vertDiff = Math.abs(target.getY() - impactPos.y);
            if (horizDist > SLAM_RADIUS || vertDiff > 5.5D) {
                continue;
            }

            if (target instanceof LivingEntity living) {
                living.hurtServer(level, level.damageSources().playerAttack(player), SLAM_DAMAGE);
            }

            double nx;
            double nz;
            if (horizDist > 0.05D) {
                nx = dx / horizDist;
                nz = dz / horizDist;
            } else {
                nx = fwd.x;
                nz = fwd.z;
            }

            Vec3 cur = target.getDeltaMovement();
            target.setDeltaMovement(
                    nx * SLAM_PUSH_HORIZONTAL,
                    Math.max(cur.y, SLAM_PUSH_VERTICAL),
                    nz * SLAM_PUSH_HORIZONTAL
            );
            target.hurtMarked = true;

            level.sendParticles(ParticleTypes.POOF, target.getX(), target.getY() + 0.5D, target.getZ(), 10, 0.3, 0.3, 0.3, 0.15);
            level.sendParticles(EARTH_DUST, target.getX(), target.getY() + 0.5D, target.getZ(), 12, 0.4, 0.4, 0.4, 0.08);
        }

        // 3. Heavy ground slam audio + dust shockwave + earthquake tremor
        level.playSound(null, impactPos.x, impactPos.y, impactPos.z, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 1.8F, 0.82F);
        level.playSound(null, impactPos.x, impactPos.y, impactPos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.4F, 0.72F);
        level.playSound(null, impactPos.x, impactPos.y, impactPos.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 1.6F, 0.65F);

        level.sendParticles(ParticleTypes.EXPLOSION, impactPos.x, impactPos.y + 0.35D, impactPos.z, 2, 0.35, 0.15, 0.35, 0.0);
        level.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, impactPos.x, impactPos.y + 0.25D, impactPos.z, 2, 0.2, 0.1, 0.2, 0.0);
        level.sendParticles(ParticleTypes.DUST_PLUME, impactPos.x, impactPos.y + 0.25D, impactPos.z, 36, 1.4, 0.5, 1.4, 0.18);
        level.sendParticles(ParticleTypes.CLOUD, impactPos.x, impactPos.y + 0.3D, impactPos.z, 32, 1.8, 0.35, 1.8, 0.14);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, impactPos.x, impactPos.y + 0.2D, impactPos.z, 24, 1.5, 0.25, 1.5, 0.09);
        level.sendParticles(EARTH_DUST, impactPos.x, impactPos.y + 0.3D, impactPos.z, 45, 2.2, 0.4, 2.2, 0.08);
        level.sendParticles(STONE_DUST, impactPos.x, impactPos.y + 0.3D, impactPos.z, 35, 2.0, 0.4, 2.0, 0.08);

        spawnDustRing(level, impactPos, 2.5D, 24);
        ModNetworking.broadcastAround(level, impactPos, SLAM_SHAKE_RADIUS, new ImpactShakePayload(impactPos.x, impactPos.y, impactPos.z, 1.55F, 28));
    }

    private static void spawnShockwaveRipple(ServerPlayer player, PlayerState state) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        int step = state.slamTicks - SLAM_IMPACT_TICK; // 1..4
        double radius = 2.5D + step * 1.875D; // 4.375 -> 6.25 -> 8.125 -> 10.0
        int count = 28 + step * 8;
        spawnDustRing(level, state.lastImpactPos, radius, count);
    }

    private static void spawnDustRing(ServerLevel level, Vec3 center, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double ang = i * (Math.PI * 2.0D / points);
            double px = center.x + Math.cos(ang) * radius;
            double pz = center.z + Math.sin(ang) * radius;
            double py = center.y + 0.22D;

            level.sendParticles(ParticleTypes.DUST_PLUME, px, py, pz, 2, 0.2, 0.15, 0.2, 0.06);
            level.sendParticles(ParticleTypes.CLOUD, px, py + 0.1D, pz, 1, 0.18, 0.1, 0.18, 0.05);
            level.sendParticles(i % 2 == 0 ? EARTH_DUST : STONE_DUST, px, py + 0.15D, pz, 3, 0.25, 0.2, 0.25, 0.04);

            BlockPos groundPos = findSurfacePos(level, px, center.y, pz);
            BlockState bs = groundPos != null ? level.getBlockState(groundPos) : Blocks.STONE.defaultBlockState();
            if (!bs.isAir()) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK_CRUMBLE, bs), px, py + 0.08D, pz, 2, 0.15, 0.15, 0.15, 0.1);
            }
        }
    }

    private static BlockPos findSurfacePos(ServerLevel level, double x, double refY, double z) {
        int bx = BlockPos.containing(x, refY, z).getX();
        int bz = BlockPos.containing(x, refY, z).getZ();
        int startY = BlockPos.containing(x, refY, z).getY() + 2;
        for (int dy = 0; dy <= 5; dy++) {
            BlockPos pos = new BlockPos(bx, startY - dy, bz);
            BlockState state = level.getBlockState(pos);
            BlockState above = level.getBlockState(pos.above());
            if (!state.isAir() && state.getFluidState().isEmpty() && above.getCollisionShape(level, pos.above()).isEmpty()) {
                return pos;
            }
        }
        return null;
    }

    private static void applyHorizontalWaterWheelAura(ServerPlayer player, PlayerState state) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();

        double baseAngle = (now * 0.45D) % (Math.PI * 2.0D);
        for (int i = 0; i < 6; i++) {
            double ang = baseAngle + i * (Math.PI / 3.0D);
            double px = player.getX() + Math.cos(ang) * AURA_RADIUS;
            double pz = player.getZ() + Math.sin(ang) * AURA_RADIUS;
            double py = player.getY() + 0.35D;
            level.sendParticles(ParticleTypes.SPLASH, px, py, pz, 2, 0.15, 0.1, 0.15, 0.05);
            if ((now + i) % 2 == 0) {
                level.sendParticles(ParticleTypes.BUBBLE_POP, px, py + 0.15D, pz, 1, 0.1, 0.05, 0.1, 0.02);
            }
        }

        AABB box = player.getBoundingBox().inflate(AURA_RADIUS + 0.5D, 2.5D, AURA_RADIUS + 0.5D);
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, box, target ->
                target.isAlive() && target != player && !target.isSpectator()
        );

        for (LivingEntity target : nearby) {
            double dx = target.getX() - player.getX();
            double dz = target.getZ() - player.getZ();
            double horizDist = Math.hypot(dx, dz);
            double vertDiff = Math.abs(target.getY() - player.getY());
            if (horizDist > AURA_RADIUS || vertDiff > 3.0D) {
                continue;
            }

            long prevDmg = state.lastDamageTick.getOrDefault(target.getUUID(), -100L);
            if (now - prevDmg >= 10L) {
                state.lastDamageTick.put(target.getUUID(), now);
                target.hurtServer(level, level.damageSources().playerAttack(player), AURA_DAMAGE);
            }

            if (horizDist <= INNER_PUSH_RADIUS) {
                long prevPush = state.lastPushTick.getOrDefault(target.getUUID(), -100L);
                if (now - prevPush >= 6L) {
                    state.lastPushTick.put(target.getUUID(), now);

                    double nx;
                    double nz;
                    if (horizDist > 0.01D) {
                        nx = dx / horizDist;
                        nz = dz / horizDist;
                    } else {
                        Vec3 look = player.getLookAngle();
                        double len = Math.hypot(look.x, look.z);
                        nx = len > 0.01D ? look.x / len : 1.0D;
                        nz = len > 0.01D ? look.z / len : 0.0D;
                    }

                    Vec3 cur = target.getDeltaMovement();
                    target.setDeltaMovement(nx * 1.95D, Math.max(cur.y, 0.44D), nz * 1.95D);
                    target.hurtMarked = true;

                    level.playSound(
                            null,
                            target.getX(), target.getY(), target.getZ(),
                            SoundEvents.PLAYER_SPLASH_HIGH_SPEED,
                            SoundSource.PLAYERS,
                            0.75F,
                            1.15F
                    );
                    level.sendParticles(ParticleTypes.SPLASH, target.getX(), target.getY() + 0.8D, target.getZ(), 16, 0.35, 0.35, 0.35, 0.2);
                }
            }
        }
    }

    public static void clearPlayer(ServerPlayer player) {
        PlayerState state = STATES.remove(player.getUUID());
        if (state != null) {
            if (player.level() instanceof ServerLevel serverLevel) {
                clearCrackedBlocks(serverLevel, state);
            }
            if (state.activeProjectileId != null && player.level() instanceof ServerLevel serverLevel) {
                var ent = serverLevel.getEntity(state.activeProjectileId);
                if (ent instanceof ThrownWaterAxeEntity thrown && !thrown.isRemoved()) {
                    thrown.forceImmediateReturnToPlayer(player);
                }
            }
            state.bossBar.removeAllPlayers();
            state.bossBar.setVisible(false);
            ModNetworking.broadcastToTrackingAndSelf(player, new ChargeStatePayload(player.getUUID(), Phase.IDLE.id, 0.0F));
            ModNetworking.broadcastToTrackingAndSelf(player, new SlamStatePayload(player.getUUID(), false, 0, 0));
        }
    }

    private static void reset(ServerPlayer player, PlayerState state) {
        state.phase = Phase.IDLE;
        state.chargeTicks = 0;
        state.lastDamageTick.clear();
        state.lastPushTick.clear();
        state.bossBar.setVisible(false);
        state.bossBar.removePlayer(player);
        sync(player, state);
    }

    private static void sync(ServerPlayer player, PlayerState state) {
        float progress = Math.min(1.0F, state.chargeTicks / (float) MAX_CHARGE_TICKS);
        ModNetworking.broadcastToTrackingAndSelf(player, new ChargeStatePayload(player.getUUID(), state.phase.id, progress));
    }
}
