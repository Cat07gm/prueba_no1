package pruebano1.modid.entity;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModSounds;
import pruebano1.modid.world.PibbleManager;
import pruebano1.modid.world.StoryNpcManager;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Optional;
import java.util.UUID;

/** Entidad personalizada del mod. */
public class PibbleEntity extends PathAwareEntity implements GeoEntity {

    public static final int MODE_LOBBY_WAIT = 0;
    public static final int MODE_FOLLOW = 1;
    public static final int MODE_STAY = 2;
    public static final int MODE_WANDER = 3;

    private static final TrackedData<Integer> MODE = DataTracker.registerData(
            PibbleEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Optional<UUID>> FOLLOWED_UUID = DataTracker.registerData(
            PibbleEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID
    );
    private static final TrackedData<String> FOLLOWED_NAME = DataTracker.registerData(
            PibbleEntity.class, TrackedDataHandlerRegistry.STRING
    );

    private static final RawAnimation FLOAT_IDLE = RawAnimation.begin().thenLoop("float_idle");
    private static final RawAnimation FLOAT_FOLLOW = RawAnimation.begin().thenLoop("float_follow");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    @Nullable
    private Vec3d anchorPos;
    private float anchorYaw;
    private boolean uniqueWorldGuide = false;
    private final BeeFollowHelper.State beeFollowState = new BeeFollowHelper.State();
    @Nullable
    private Vec3d wanderTarget;
    private int wanderWaitTicks = 0;
    private int wanderFlightTicks = 0;

    public PibbleEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
        this.setNoGravity(true);
        this.setPersistent();
        this.experiencePoints = 0;
    }

    public static DefaultAttributeContainer.Builder createPibbleAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, 40.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.28D)
                .add(EntityAttributes.FLYING_SPEED, 0.45D)
                .add(EntityAttributes.FOLLOW_RANGE, 32.0D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(MODE, MODE_LOBBY_WAIT);
        builder.add(FOLLOWED_UUID, Optional.empty());
        builder.add(FOLLOWED_NAME, "");
    }

    @Override
    protected void initGoals() {
        // Sección auxiliar
    }

    public int getMode() {
        return this.dataTracker.get(MODE);
    }

    public void setMode(int mode) {
        int clamped = (mode < MODE_LOBBY_WAIT || mode > MODE_WANDER) ? MODE_LOBBY_WAIT : mode;
        this.dataTracker.set(MODE, clamped);
    }

    @Nullable
    public UUID getFollowedUuid() {
        return this.dataTracker.get(FOLLOWED_UUID).orElse(null);
    }

    public String getFollowedName() {
        return this.dataTracker.get(FOLLOWED_NAME);
    }

    public boolean isUniqueWorldGuide() {
        return this.uniqueWorldGuide;
    }

    public void setUniqueWorldGuide(boolean uniqueWorldGuide) {
        this.uniqueWorldGuide = uniqueWorldGuide;
    }

    public void anchorAt(Vec3d pos, float yaw, int mode) {
        this.anchorPos = pos;
        this.anchorYaw = yaw;
        this.setMode(mode);
        if (mode != MODE_FOLLOW) {
            this.dataTracker.set(FOLLOWED_UUID, Optional.empty());
            this.dataTracker.set(FOLLOWED_NAME, "");
        }
        this.wanderTarget = null;
        this.wanderWaitTicks = 0;
        this.wanderFlightTicks = 0;
        this.beeFollowState.reset();
        this.setVelocity(Vec3d.ZERO);
        this.refreshPositionAndAngles(pos.x, pos.y, pos.z, yaw, 0.0F);
        this.setBodyYaw(yaw);
        this.prevBodyYaw = yaw;
        this.setHeadYaw(yaw);
        this.prevHeadYaw = yaw;
        this.setPersistent();
    }

    public void startFollowing(ServerPlayerEntity player) {
        this.setMode(MODE_FOLLOW);
        this.dataTracker.set(FOLLOWED_UUID, Optional.of(player.getUuid()));
        this.dataTracker.set(FOLLOWED_NAME, player.getName().getString());
        this.anchorPos = null;
        this.wanderTarget = null;
        this.beeFollowState.reset();
        this.setPersistent();
    }

    public void stayHere() {
        this.anchorPos = this.getPos();
        this.anchorYaw = this.getYaw();
        this.setMode(MODE_STAY);
        this.dataTracker.set(FOLLOWED_UUID, Optional.empty());
        this.dataTracker.set(FOLLOWED_NAME, "");
        this.wanderTarget = null;
        this.setVelocity(Vec3d.ZERO);
        this.beeFollowState.reset();
        this.setPersistent();
    }

    public void startWandering() {
        this.anchorPos = this.getPos();
        this.anchorYaw = this.getYaw();
        this.setMode(MODE_WANDER);
        this.dataTracker.set(FOLLOWED_UUID, Optional.empty());
        this.dataTracker.set(FOLLOWED_NAME, "");
        this.wanderTarget = null;
        this.wanderWaitTicks = 8;
        this.wanderFlightTicks = 0;
        this.beeFollowState.reset();
        this.setPersistent();
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        this.setNoGravity(true);
        this.setAir(this.getMaxAir());
        this.setHealth(this.getMaxHealth());
        this.fallDistance = 0.0F;
        if (this.isOnFire()) {
            this.extinguish();
        }

        int mode = this.getMode();
        if (StoryNpcManager.isHeldInScene(this.getUuid(), world)) {
            this.setVelocity(Vec3d.ZERO);
            PlayerEntity nearest = findNearestVisiblePlayer(world, 20.0D);
            if (nearest != null) {
                faceTargetSmoothly(nearest, 18.0F);
            }
            if (this.uniqueWorldGuide) {
                PibbleManager.updateTrackedLocation(world, this);
            }
            return;
        }
        if (mode == MODE_FOLLOW) {
            tickFollowMode(world);
        } else if (mode == MODE_WANDER) {
            tickWanderMode(world);
        } else {
            tickHoverMode(world);
        }

        if (this.uniqueWorldGuide) {
            PibbleManager.updateTrackedLocation(world, this);
        }
    }

    private void tickWanderMode(ServerWorld world) {
        if (this.anchorPos == null) {
            this.anchorPos = this.getPos();
            this.anchorYaw = this.getYaw();
        }
        if (this.squaredDistanceTo(this.anchorPos) > 28.0D * 28.0D) {
            this.setVelocity(Vec3d.ZERO);
            this.refreshPositionAfterTeleport(this.anchorPos.x, this.anchorPos.y, this.anchorPos.z);
            this.wanderTarget = null;
            this.wanderWaitTicks = 20;
            this.wanderFlightTicks = 0;
            return;
        }
        if (this.wanderWaitTicks > 0) {
            this.wanderWaitTicks--;
            double phase = (this.age + (this.getId() * 17)) * 0.11D;
            Vec3d curVel = this.getVelocity();
            this.setVelocity(curVel.x * 0.78D, Math.sin(phase) * 0.010D, curVel.z * 0.78D);
            PlayerEntity nearest = findNearestVisiblePlayer(world, 12.0D);
            if (nearest != null) {
                faceTargetSmoothly(nearest, 14.0F);
            }
            if (this.wanderWaitTicks == 0) {
                this.wanderTarget = pickWanderPoint(world, this.anchorPos);
                this.wanderFlightTicks = 0;
            }
            return;
        }
        if (this.wanderTarget == null) {
            this.wanderTarget = pickWanderPoint(world, this.anchorPos);
            this.wanderFlightTicks = 0;
        }
        this.wanderFlightTicks++;
        Vec3d delta = this.wanderTarget.subtract(this.getPos());
        double dist = delta.length();
        if (dist <= 0.55D || this.wanderFlightTicks > 90 || (this.horizontalCollision && this.wanderFlightTicks > 18)) {
            this.wanderTarget = null;
            this.wanderWaitTicks = 28 + this.random.nextInt(48);
            return;
        }
        double speed = MathHelper.clamp(dist * 0.14D, 0.08D, 0.30D);
        Vec3d desiredVel = delta.normalize().multiply(speed);
        if (this.horizontalCollision) {
            desiredVel = new Vec3d(desiredVel.x, Math.max(desiredVel.y, 0.12D), desiredVel.z);
        }
        this.setVelocity(this.getVelocity().lerp(desiredVel, 0.18D));
        Vec3d vel = this.getVelocity();
        if (vel.horizontalLengthSquared() > 0.0016D) {
            float travelYaw = (float) (MathHelper.atan2(vel.z, vel.x) * (180.0D / Math.PI)) - 90.0F;
            applyLookRotation(stepYaw(this.getYaw(), travelYaw, 14.0F), 0.0F);
        }
    }

    private Vec3d pickWanderPoint(ServerWorld world, Vec3d anchor) {
        int startY = MathHelper.floor(anchor.y + 2.0D);
        for (int attempt = 0; attempt < 10; attempt++) {
            double angle = this.random.nextDouble() * MathHelper.TAU;
            double radius = 1.8D + this.random.nextDouble() * 4.2D;
            double wx = anchor.x + Math.cos(angle) * radius;
            double wz = anchor.z + Math.sin(angle) * radius;
            int bx = MathHelper.floor(wx);
            int bz = MathHelper.floor(wz);
            Integer groundY = null;
            for (int y = startY; y >= startY - 5; y--) {
                BlockPos check = new BlockPos(bx, y, bz);
                if (!world.getBlockState(check).getCollisionShape(world, check).isEmpty()) {
                    groundY = y + 1;
                    break;
                }
            }
            double wy = (groundY != null)
                    ? groundY + 0.9D + this.random.nextDouble() * 1.1D
                    : anchor.y + (-0.6D + this.random.nextDouble() * 1.8D);
            BlockPos airPos = BlockPos.ofFloored(wx, wy, wz);
            if (BeeFollowHelper.isFreeAirSpot(world, wx, wy, wz) && world.getFluidState(airPos).isEmpty()) {
                return new Vec3d(wx, wy, wz);
            }
        }
        return anchor.add(0.0D, 0.25D, 0.0D);
    }

    private void tickFollowMode(ServerWorld world) {
        UUID targetId = this.getFollowedUuid();
        MinecraftServer server = world.getServer();
        ServerPlayerEntity followed = (targetId != null && server != null)
                ? server.getPlayerManager().getPlayer(targetId)
                : null;

        if (followed == null || !followed.isAlive() || followed.isSpectator()) {
            // Sección auxiliar
            tickHoverMode(world);
            return;
        }

        ServerWorld targetWorld = followed.getServerWorld();
        BeeFollowHelper.tickBeeFollow(world, this, followed, this.beeFollowState, moved -> {
            if (moved instanceof PibbleEntity mp && mp.isUniqueWorldGuide()) {
                PibbleManager.updateTrackedLocation(targetWorld, mp);
            }
        });
    }

    private void tickHoverMode(ServerWorld world) {
        if (this.anchorPos == null) {
            this.anchorPos = this.getPos();
            this.anchorYaw = this.getYaw();
        }

        double distSq = this.squaredDistanceTo(this.anchorPos);
        if (distSq > 9.0D) {
            this.setVelocity(Vec3d.ZERO);
            this.refreshPositionAfterTeleport(this.anchorPos.x, this.anchorPos.y, this.anchorPos.z);
        } else if (distSq > 0.004D) {
            Vec3d pull = this.anchorPos.subtract(this.getPos()).multiply(0.28D);
            this.setVelocity(pull);
        } else {
            this.setVelocity(Vec3d.ZERO);
        }

        PlayerEntity nearest = findNearestVisiblePlayer(world, 20.0D);
        if (nearest != null) {
            faceTargetSmoothly(nearest, 18.0F);
        } else {
            float yaw = stepYaw(this.getYaw(), this.anchorYaw, 8.0F);
            applyLookRotation(yaw, 0.0F);
        }
    }

    public static Vec3d computeShoulderTarget(ServerWorld world, ServerPlayerEntity player) {
        return BeeFollowHelper.computeNaturalFollowSpot(world, player, null);
    }

    @Nullable
    private PlayerEntity findNearestVisiblePlayer(ServerWorld world, double maxRange) {
        double bestDistSq = maxRange * maxRange;
        PlayerEntity best = null;
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (!player.isAlive() || player.isSpectator()) {
                continue;
            }
            double d = this.squaredDistanceTo(player);
            if (d < bestDistSq) {
                bestDistSq = d;
                best = player;
            }
        }
        return best;
    }

    private void faceTargetSmoothly(PlayerEntity target, float maxStepDeg) {
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        if (dx * dx + dz * dz < 1.0E-4D) {
            return;
        }
        float desiredYaw = (float) (MathHelper.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        double dy = (target.getEyeY() - 0.18D) - this.getEyeY();
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float desiredPitch = MathHelper.clamp((float) (-(MathHelper.atan2(dy, horiz) * (180.0D / Math.PI))), -12.0F, 12.0F);

        float nextYaw = stepYaw(this.getYaw(), desiredYaw, maxStepDeg);
        float nextPitch = stepYaw(this.getPitch(), desiredPitch, 6.0F);
        applyLookRotation(nextYaw, nextPitch);
    }

    private static float stepYaw(float current, float target, float maxStep) {
        float diff = MathHelper.wrapDegrees(target - current);
        if (diff > maxStep) diff = maxStep;
        if (diff < -maxStep) diff = -maxStep;
        return current + diff;
    }

    private void applyLookRotation(float yaw, float pitch) {
        this.setYaw(yaw);
        this.setBodyYaw(yaw);
        this.setHeadYaw(yaw);
        this.setPitch(pitch);
    }

    @Override
    public void tickMovement() {
        super.tickMovement();
        if (this.age > 0) {
            this.bodyYaw = this.getYaw();
            this.headYaw = this.getYaw();
        }
    }

    @Override
    public void travel(Vec3d movementInput) {
        if (this.isLogicalSideForUpdatingMovement()) {
            this.move(MovementType.SELF, this.getVelocity());
            this.setVelocity(this.getVelocity().multiply(0.86D));
        }
    }

    @Override
    protected void fall(double heightDifference, boolean onGround, BlockState state, BlockPos landedPosition) {
        // Flota en el aire: sin daño ni efectos de caída
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    @Override
    public boolean isFireImmune() {
        return true;
    }

    @Override
    public boolean isImmuneToExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public boolean isPushedByFluids() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean collidesWith(Entity other) {
        return false;
    }

    @Override
    protected void pushAway(Entity entity) {
    }

    @Override
    public void pushAwayFrom(Entity entity) {
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    public boolean cannotDespawn() {
        return true;
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (source.isOf(DamageTypes.OUT_OF_WORLD) || source.isOf(DamageTypes.GENERIC_KILL)) {
            return super.damage(world, source, amount);
        }
        return false;
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND || !this.isAlive()) {
            return ActionResult.PASS;
        }
        if (this.getWorld().isClient()) {
            return ActionResult.SUCCESS;
        }
        if (player instanceof ServerPlayerEntity serverPlayer) {
            this.getWorld().playSound(
                    null,
                    this.getX(), this.getY(), this.getZ(),
                    ModSounds.PIBBLE_INTERACT,
                    SoundCategory.NEUTRAL,
                    0.65F,
                    1.0F
            );
            PibbleManager.openMenuFor(serverPlayer, this);
        }
        return ActionResult.SUCCESS;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return null;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("PibbleMode", this.getMode());
        nbt.putBoolean("UniqueWorldGuide", this.uniqueWorldGuide);
        UUID followed = this.getFollowedUuid();
        if (followed != null) {
            nbt.putUuid("FollowedUuid", followed);
            nbt.putString("FollowedName", this.getFollowedName());
        }
        if (this.anchorPos != null) {
            nbt.putBoolean("HasAnchorPos", true);
            nbt.putDouble("AnchorX", this.anchorPos.x);
            nbt.putDouble("AnchorY", this.anchorPos.y);
            nbt.putDouble("AnchorZ", this.anchorPos.z);
            nbt.putFloat("AnchorYaw", this.anchorYaw);
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.setMode(nbt.getInt("PibbleMode"));
        this.uniqueWorldGuide = nbt.getBoolean("UniqueWorldGuide");
        if (nbt.containsUuid("FollowedUuid")) {
            this.dataTracker.set(FOLLOWED_UUID, Optional.of(nbt.getUuid("FollowedUuid")));
            this.dataTracker.set(FOLLOWED_NAME, nbt.getString("FollowedName"));
        } else {
            this.dataTracker.set(FOLLOWED_UUID, Optional.empty());
            this.dataTracker.set(FOLLOWED_NAME, "");
        }
        if (nbt.getBoolean("HasAnchorPos")) {
            this.anchorPos = new Vec3d(
                    nbt.getDouble("AnchorX"),
                    nbt.getDouble("AnchorY"),
                    nbt.getDouble("AnchorZ")
            );
            this.anchorYaw = nbt.getFloat("AnchorYaw");
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 4, state -> {
            if (this.getMode() == MODE_FOLLOW) {
                state.setAndContinue(FLOAT_FOLLOW);
            } else {
                state.setAndContinue(FLOAT_IDLE);
            }
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
