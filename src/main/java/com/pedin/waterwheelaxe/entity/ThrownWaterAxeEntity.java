package com.pedin.waterwheelaxe.entity;

import com.pedin.waterwheelaxe.network.ImpactShakePayload;
import com.pedin.waterwheelaxe.network.ModNetworking;
import com.pedin.waterwheelaxe.registry.ModEntities;
import com.pedin.waterwheelaxe.registry.ModItems;
import com.pedin.waterwheelaxe.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class ThrownWaterAxeEntity extends Projectile {
    private static final EntityDataAccessor<Boolean> DATA_RETURNING =
            SynchedEntityData.defineId(ThrownWaterAxeEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> DATA_AXE_STACK =
            SynchedEntityData.defineId(ThrownWaterAxeEntity.class, EntityDataSerializers.ITEM_STACK);

    private static final int MAX_OUTBOUND_TICKS = 45;
    private static final double IMPACT_AOE_RADIUS = 8.0D;
    private static final float DIRECT_IMPACT_DAMAGE = 600.0F;
    private static final double MIN_RANDOM_FLING = 0.45D;
    private static final double MAX_EXTRA_FLING = 1.45D;

    private int outboundTicks = 0;
    private int returnTicks = 0;
    private int returnDuration = 28;
    private int returnSlot = -1;
    private boolean returnOffhand = false;
    private boolean itemReturned = false;

    private Vec3 returnStart = Vec3.ZERO;
    private Vec3 returnLateralOffset = Vec3.ZERO;
    private double returnApexBoost = 6.0D;
    private int groundTremorTicks = 0;
    private Vec3 impactPos = Vec3.ZERO;

    public ThrownWaterAxeEntity(EntityType<? extends ThrownWaterAxeEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public ThrownWaterAxeEntity(Level level, Player owner, ItemStack axeStack, int returnSlot, boolean returnOffhand) {
        this(ModEntities.THROWN_WATER_AXE, level);
        this.setOwner(owner);
        this.returnSlot = returnSlot;
        this.returnOffhand = returnOffhand;
        this.entityData.set(DATA_AXE_STACK, axeStack.copy());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_RETURNING, false);
        builder.define(DATA_AXE_STACK, new ItemStack(ModItems.WATER_WHEEL_AXE));
    }

    public boolean isReturning() {
        return this.entityData.get(DATA_RETURNING);
    }

    public ItemStack getAxeStack() {
        ItemStack stack = this.entityData.get(DATA_AXE_STACK);
        return stack.isEmpty() ? new ItemStack(ModItems.WATER_WHEEL_AXE) : stack;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSqr) {
        return distanceSqr < 16384.0D;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (this.groundTremorTicks > 0) {
            this.groundTremorTicks--;
            spawnGroundTremorBurst(serverLevel, this.impactPos);
        }

        if (!this.isReturning()) {
            tickOutbound(serverLevel);
        } else {
            tickParabolicReturn(serverLevel);
        }
    }

    private void tickOutbound(ServerLevel level) {
        this.outboundTicks++;
        Vec3 velocity = this.getDeltaMovement();
        // Tiny downward arc over long distances while staying responsive to aim
        velocity = velocity.add(0.0D, -0.012D, 0.0D);
        this.setDeltaMovement(velocity);

        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS) {
            onImpact(level, hit);
            return;
        }

        Vec3 next = this.position().add(velocity);
        this.setPos(next.x, next.y, next.z);
        updateYawFromVec(velocity);

        // Trailing vertical water wheel droplets in flight
        level.sendParticles(ParticleTypes.SPLASH, next.x, next.y + 0.3D, next.z, 5, 0.35, 0.45, 0.35, 0.12);
        level.sendParticles(ParticleTypes.BUBBLE_POP, next.x, next.y + 0.3D, next.z, 3, 0.25, 0.35, 0.25, 0.05);

        if (this.outboundTicks >= MAX_OUTBOUND_TICKS) {
            onImpactPos(level, next, null);
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        if (!super.canHitEntity(entity)) {
            return false;
        }
        return !(this.ownedBy(entity) && this.outboundTicks < 4);
    }

    private void onImpact(ServerLevel level, HitResult hit) {
        Entity directTarget = null;
        Vec3 pos = hit.getLocation();
        if (hit instanceof EntityHitResult ehr) {
            directTarget = ehr.getEntity();
            pos = directTarget.position().add(0.0D, directTarget.getBbHeight() * 0.5D, 0.0D);
        } else if (hit instanceof BlockHitResult bhr) {
            pos = bhr.getLocation();
        }
        onImpactPos(level, pos, directTarget);
    }

    private void onImpactPos(ServerLevel level, Vec3 pos, Entity directTarget) {
        this.impactPos = pos;
        this.groundTremorTicks = 5;

        Entity owner = this.getOwner();
        DamageSource directSource = owner instanceof Player p
                ? level.damageSources().playerAttack(p)
                : level.damageSources().thrown(this, owner);
        DamageSource blastSource = level.damageSources().explosion(this, owner);

        if (directTarget instanceof LivingEntity living && directTarget != owner) {
            living.hurtServer(level, directSource, DIRECT_IMPACT_DAMAGE);
        }

        // TNT-scaled impact damage & randomized radial-horizontal fling with no block breaking and no TNT sound
        AABB aoeBox = new AABB(pos, pos).inflate(IMPACT_AOE_RADIUS);
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, aoeBox, e ->
                e.isAlive() && e != owner && !e.isSpectator()
        );
        for (LivingEntity victim : victims) {
            double dist = Math.sqrt(victim.distanceToSqr(pos));
            if (dist <= IMPACT_AOE_RADIUS) {
                double distRatio = Math.min(1.0D, dist / IMPACT_AOE_RADIUS);
                double exposure = 1.0D - distRatio;
                float tntDamage = (float) (((exposure * exposure + exposure) * 0.5D) * 7.0D * IMPACT_AOE_RADIUS + 1.0D);

                if (victim != directTarget) {
                    if (!(victim instanceof Player) && dist <= 2.2D) {
                        victim.hurtServer(level, directSource, Math.max(tntDamage, DIRECT_IMPACT_DAMAGE));
                    } else {
                        victim.hurtServer(level, blastSource, tntDamage);
                    }
                }

                double randAngle = this.random.nextDouble() * Math.PI * 2.0D;
                double rx = Math.cos(randAngle);
                double rz = Math.sin(randAngle);
                double flingSpeed = MIN_RANDOM_FLING + exposure * MAX_EXTRA_FLING;
                double upwardLift = 0.38D + exposure * 0.52D;
                victim.setDeltaMovement(
                        rx * flingSpeed,
                        Math.max(victim.getDeltaMovement().y, upwardLift),
                        rz * flingSpeed
                );
                victim.hurtMarked = true;
            }
        }

        spawnBigWaterSlashEffects(level, pos);
        spawnGroundTremorBurst(level, pos);

        // Broadcast screen shake & ground rumble to players within 32 blocks
        ModNetworking.broadcastAround(level, pos, 32.0D, new ImpactShakePayload(pos.x, pos.y, pos.z, 1.0F, 18));

        // Transition into upward-then-curved parabolic return!
        beginParabolicReturn(pos, owner);
    }

    private void spawnBigWaterSlashEffects(ServerLevel level, Vec3 pos) {
        level.playSound(null, pos.x, pos.y, pos.z, ModSounds.WATER_BOMB, SoundSource.PLAYERS, 2.0F, 0.95F);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 1.3F, 0.85F);

        // Central hydro-boom + sweep slash wave
        level.sendParticles(ParticleTypes.SONIC_BOOM, pos.x, pos.y + 0.5D, pos.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.SPLASH, pos.x, pos.y + 0.6D, pos.z, 110, 2.2, 1.4, 2.2, 0.45);
        level.sendParticles(ParticleTypes.BUBBLE_POP, pos.x, pos.y + 0.5D, pos.z, 55, 2.0, 1.2, 2.0, 0.25);
        level.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y + 0.4D, pos.z, 28, 1.8, 0.6, 1.8, 0.14);

        // Slashing radial water arcs expanding outward
        for (int i = 0; i < 20; i++) {
            double ang = i * (Math.PI * 2.0D / 20.0D);
            double r = 2.6D;
            double sx = pos.x + Math.cos(ang) * r;
            double sz = pos.z + Math.sin(ang) * r;
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, sx, pos.y + 0.7D, sz, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.SPLASH, sx, pos.y + 0.9D, sz, 6, 0.3, 0.4, 0.3, 0.25);
        }
    }

    private void spawnGroundTremorBurst(ServerLevel level, Vec3 pos) {
        BlockPos base = BlockPos.containing(pos.x, pos.y - 0.5D, pos.z);
        for (int i = 0; i < 12; i++) {
            double ang = this.random.nextDouble() * Math.PI * 2.0D;
            double dist = 0.6D + this.random.nextDouble() * 3.4D;
            double gx = pos.x + Math.cos(ang) * dist;
            double gz = pos.z + Math.sin(ang) * dist;
            BlockPos probe = BlockPos.containing(gx, base.getY(), gz);
            BlockState bs = level.getBlockState(probe);
            if (bs.isAir()) {
                bs = level.getBlockState(probe.below());
            }
            if (bs.isAir()) {
                bs = Blocks.COBBLESTONE.defaultBlockState();
            }
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK_CRUMBLE, bs), gx, pos.y + 0.15D, gz, 3, 0.2, 0.15, 0.2, 0.12);
        }
    }

    private void beginParabolicReturn(Vec3 startPos, Entity owner) {
        this.entityData.set(DATA_RETURNING, true);
        this.noPhysics = true;
        this.returnTicks = 0;
        this.returnStart = startPos;

        if (owner == null) {
            this.returnDuration = 24;
            this.returnApexBoost = 5.0D;
            this.returnLateralOffset = new Vec3(2.5D, 0.0D, 0.0D);
            return;
        }

        Vec3 toOwner = owner.position().add(0.0D, 1.0D, 0.0D).subtract(startPos);
        double dist = toOwner.length();
        this.returnDuration = Math.max(22, Math.min(52, (int) (dist * 1.1D) + 16));
        this.returnApexBoost = 5.0D + Math.min(8.0D, dist * 0.28D);

        Vec3 horiz = new Vec3(toOwner.x, 0.0D, toOwner.z);
        if (horiz.lengthSqr() < 0.001D) {
            horiz = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            horiz = horiz.normalize();
        }
        // Stylish sideways sweep perpendicular to return path so it curves dramatically like a boomerang parabola
        Vec3 right = new Vec3(-horiz.z, 0.0D, horiz.x);
        double lateralMag = 2.6D + Math.min(4.0D, dist * 0.12D);
        this.returnLateralOffset = right.scale(lateralMag);
    }

    private void tickParabolicReturn(ServerLevel level) {
        Entity owner = this.getOwner();
        if (owner == null || !owner.isAlive() || owner.level() != level) {
            dropAxeAndDiscard(level);
            return;
        }

        this.returnTicks++;
        float t = Math.min(1.0F, this.returnTicks / (float) this.returnDuration);

        Vec3 handTarget = owner.position().add(0.0D, 1.05D, 0.0D);
        Vec3 mid = this.returnStart.lerp(handTarget, 0.5D);
        Vec3 apexControl = mid.add(0.0D, this.returnApexBoost, 0.0D).add(this.returnLateralOffset);

        // Quadratic Bezier parabola: B(t) = (1-t)^2 * P0 + 2*(1-t)*t * P_apex + t^2 * P_hand
        double u = 1.0D - t;
        Vec3 nextPos = this.returnStart.scale(u * u)
                .add(apexControl.scale(2.0D * u * t))
                .add(handTarget.scale(t * t));

        Vec3 stepVel = nextPos.subtract(this.position());
        this.setDeltaMovement(stepVel);
        this.setPos(nextPos.x, nextPos.y, nextPos.z);
        updateYawFromVec(stepVel);

        level.sendParticles(ParticleTypes.SPLASH, nextPos.x, nextPos.y + 0.3D, nextPos.z, 4, 0.25, 0.25, 0.25, 0.08);
        level.sendParticles(ParticleTypes.BUBBLE_POP, nextPos.x, nextPos.y + 0.3D, nextPos.z, 2, 0.2, 0.2, 0.2, 0.04);

        if (t >= 1.0F || (this.returnTicks >= 10 && nextPos.distanceToSqr(handTarget) < 1.6D)) {
            giveBackToOwner(level, owner);
        }
    }

    public void forceImmediateReturnToPlayer(Player player) {
        if (this.itemReturned || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        giveBackToOwner(serverLevel, player);
    }

    private void giveBackToOwner(ServerLevel level, Entity owner) {
        if (this.itemReturned) {
            this.discard();
            return;
        }
        this.itemReturned = true;
        ItemStack stack = getAxeStack().copy();

        if (owner instanceof Player player) {
            if (this.returnOffhand && player.getOffhandItem().isEmpty()) {
                player.setItemInHand(InteractionHand.OFF_HAND, stack);
            } else if (this.returnSlot >= 0 && this.returnSlot < 9 && player.getInventory().getItem(this.returnSlot).isEmpty()) {
                player.getInventory().setItem(this.returnSlot, stack);
            } else {
                player.getInventory().placeItemBackInInventory(stack);
            }
        } else {
            this.spawnAtLocation(level, stack);
        }

        level.playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.0F, 1.1F);
        this.discard();
    }

    private void dropAxeAndDiscard(ServerLevel level) {
        if (!this.itemReturned) {
            this.itemReturned = true;
            this.spawnAtLocation(level, getAxeStack().copy());
        }
        this.discard();
    }

    private void updateYawFromVec(Vec3 vec) {
        if (vec.lengthSqr() > 1.0E-5D) {
            float yaw = (float) (Math.atan2(vec.x, vec.z) * (180.0D / Math.PI));
            this.setYRot(yaw);
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putBoolean("Returning", this.isReturning());
        out.putInt("OutboundTicks", this.outboundTicks);
        out.putInt("ReturnTicks", this.returnTicks);
        out.putInt("ReturnDuration", this.returnDuration);
        out.putInt("ReturnSlot", this.returnSlot);
        out.putBoolean("ReturnOffhand", this.returnOffhand);
        out.putBoolean("ItemReturned", this.itemReturned);
        out.store("AxeStack", ItemStack.CODEC, getAxeStack());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        this.entityData.set(DATA_RETURNING, in.getBooleanOr("Returning", false));
        this.outboundTicks = in.getIntOr("OutboundTicks", 0);
        this.returnTicks = in.getIntOr("ReturnTicks", 0);
        this.returnDuration = in.getIntOr("ReturnDuration", 28);
        this.returnSlot = in.getIntOr("ReturnSlot", -1);
        this.returnOffhand = in.getBooleanOr("ReturnOffhand", false);
        this.itemReturned = in.getBooleanOr("ItemReturned", false);
        in.read("AxeStack", ItemStack.CODEC).ifPresent(s -> this.entityData.set(DATA_AXE_STACK, s));
    }
}
