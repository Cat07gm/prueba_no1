package pruebano1.modid.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.StoryDialogueManager;
import pruebano1.modid.world.StoryNpcManager;
import pruebano1.modid.world.StoryProgressionState;
import pruebano1.modid.world.StoryProgressionState.StoryStep;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class ChurrumaisEntity extends PathAwareEntity implements GeoEntity {

    public static final int MODE_VILLAGE_WAIT = 0;
    public static final int MODE_ESCORT_FOLLOW = 1;
    public static final int MODE_DRAFTEA_HOME = 2;

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");

    private static final TrackedData<Integer> MODE = DataTracker.registerData(
            ChurrumaisEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Optional<UUID>> FOLLOWED_UUID = DataTracker.registerData(
            ChurrumaisEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID
    );
    private static final TrackedData<Boolean> MOVING = DataTracker.registerData(
            ChurrumaisEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final NpcCompanionMotor motor = new NpcCompanionMotor();

    @Nullable
    private Vec3d homePos = null;
    private float homeYaw = 0.0F;
    private boolean uniqueWorldDog = false;

    public ChurrumaisEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
        this.setPersistent();
        this.setNoGravity(false);
    }

    public static DefaultAttributeContainer.Builder createChurrumaisAttributes() {
        return PathAwareEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, 30.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.14D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(EntityAttributes.STEP_HEIGHT, 1.0D)
                .add(EntityAttributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(MODE, MODE_VILLAGE_WAIT);
        builder.add(FOLLOWED_UUID, Optional.empty());
        builder.add(MOVING, false);
    }

    @Override
    protected void initGoals() {
    }

    public int getMode() {
        return this.dataTracker.get(MODE);
    }

    public void setMode(int mode) {
        int clamped = (mode < MODE_VILLAGE_WAIT || mode > MODE_DRAFTEA_HOME) ? MODE_VILLAGE_WAIT : mode;
        this.dataTracker.set(MODE, clamped);
    }

    @Nullable
    public UUID getFollowedUuid() {
        return this.dataTracker.get(FOLLOWED_UUID).orElse(null);
    }

    public boolean isUniqueWorldDog() {
        return uniqueWorldDog;
    }

    public void setUniqueWorldDog(boolean uniqueWorldDog) {
        this.uniqueWorldDog = uniqueWorldDog;
    }

    public NpcCompanionMotor getMotor() {
        return this.motor;
    }

    public void anchorAt(Vec3d pos, float yaw, int mode, boolean uniqueDog) {
        this.homePos = pos;
        this.homeYaw = yaw;
        this.uniqueWorldDog = uniqueDog;
        this.setMode(mode);
        this.motor.resetToDefaultHome(this.getUuid());
        if (mode != MODE_ESCORT_FOLLOW) {
            this.dataTracker.set(FOLLOWED_UUID, Optional.empty());
        }
        this.getNavigation().stop();
        this.setNoGravity(false);
        this.refreshPositionAndAngles(pos.x, pos.y, pos.z, yaw, 0.0F);
        this.setBodyYaw(yaw);
        this.prevBodyYaw = yaw;
        this.setHeadYaw(yaw);
        this.prevHeadYaw = yaw;
        this.setPersistent();
    }

    public void startEscortFollow(ServerPlayerEntity player) {
        this.setMode(MODE_ESCORT_FOLLOW);
        this.dataTracker.set(FOLLOWED_UUID, Optional.of(player.getUuid()));
        this.homePos = null;
        this.setNoGravity(false);
        this.setPersistent();
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        this.setNoGravity(false);

        if (this.motor.isActiveOverride()) {
            if (this.hasStatusEffect(StatusEffects.GLOWING)) {
                this.removeStatusEffect(StatusEffects.GLOWING);
            }
            this.motor.tick(this, world);
            boolean moving = this.getVelocity().horizontalLengthSquared() > 0.0005D || !this.getNavigation().isIdle();
            this.dataTracker.set(MOVING, moving);
            return;
        }

        int mode = this.getMode();
        if (mode == MODE_VILLAGE_WAIT) {
            if (!this.hasCustomName()) {
                this.setCustomName(Text.literal("Churrumais").formatted(Formatting.GOLD));
            }
            this.setCustomNameVisible(true);
            if (this.age % 20 == 0 && world.getClosestPlayer(this, 64.0D) != null) {
                this.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 40, 0, false, false, false));
            }
            if (this.age % 60 == 0 && world.getClosestPlayer(this, 36.0D) != null) {
                world.spawnParticles(ParticleTypes.NOTE, this.getX(), this.getY() + 0.75D, this.getZ(), 2, 0.2D, 0.15D, 0.2D, 0.02D);
            }
        } else if (this.hasStatusEffect(StatusEffects.GLOWING)) {
            this.removeStatusEffect(StatusEffects.GLOWING);
        }

        if (mode == MODE_ESCORT_FOLLOW) {
            tickEscortFollow(world);
        } else {
            if (this.homePos == null) {
                this.homePos = this.getPos();
                this.homeYaw = this.getYaw();
            }
            double distSq = this.squaredDistanceTo(this.homePos);
            double maxRadiusSq = mode == MODE_VILLAGE_WAIT ? 25.0D : 4.0D;
            if (distSq > 144.0D) {
                if (mode == MODE_DRAFTEA_HOME) {
                    this.getNavigation().stop();
                    this.refreshPositionAfterTeleport(this.homePos.x, this.homePos.y, this.homePos.z);
                    this.setVelocity(Vec3d.ZERO);
                } else {
                    this.homePos = this.getPos();
                }
            } else if (distSq > maxRadiusSq) {
                if ((this.age + this.getId()) % 5 == 0 || this.getNavigation().isIdle()) {
                    this.getNavigation().startMovingTo(this.homePos.x, this.homePos.y, this.homePos.z, 0.90D);
                }
            } else if (distSq < 1.2D) {
                this.getNavigation().stop();
            }
            PlayerEntity nearest = world.getClosestPlayer(this, 10.0D);
            if (nearest != null && !nearest.isSpectator()) {
                this.getLookControl().lookAt(nearest, 26.0F, 26.0F);
            }
        }

        boolean moving = this.getVelocity().horizontalLengthSquared() > 0.0005D || !this.getNavigation().isIdle();
        this.dataTracker.set(MOVING, moving);
    }

    private void tickEscortFollow(ServerWorld world) {
        MinecraftServer server = world.getServer();
        UUID leaderId = this.getFollowedUuid();
        ServerPlayerEntity leader = (server != null && leaderId != null)
                ? server.getPlayerManager().getPlayer(leaderId)
                : null;
        if (leader == null || !leader.isAlive() || leader.isSpectator()) {
            PlayerEntity fallback = world.getClosestPlayer(this, 24.0D);
            if (fallback instanceof ServerPlayerEntity sp && !sp.isSpectator()) {
                this.dataTracker.set(FOLLOWED_UUID, Optional.of(sp.getUuid()));
                leader = sp;
            } else {
                this.getNavigation().stop();
                return;
            }
        }

        if (StoryNpcManager.isHeldInScene(this.getUuid(), world)) {
            this.getNavigation().stop();
            this.setVelocity(Vec3d.ZERO);
            PlayerEntity nearest = world.getClosestPlayer(this, 16.0D);
            if (nearest != null && !nearest.isSpectator()) {
                this.getLookControl().lookAt(nearest, 26.0F, 26.0F);
            }
            return;
        }

        StoryNpcManager.recordChurrumaisEscortTrack(this, leader.getUuid());

        if (leader.getServerWorld() != world) {
            ServerWorld targetWorld = leader.getServerWorld();
            BlockPos safe = findSafeGroundNear(targetWorld, leader.getBlockPos());
            if (safe == null) {
                safe = CharlieKirkAllyEntity.findSafeSpotNear(targetWorld, leader.getBlockPos());
            }
            Vec3d dest = safe != null
                    ? new Vec3d(safe.getX() + 0.5D, safe.getY(), safe.getZ() + 0.5D)
                    : leader.getPos();
            targetWorld.getChunk(MathHelper.floor(dest.x) >> 4, MathHelper.floor(dest.z) >> 4);
            UUID uuid = this.getUuid();
            this.getNavigation().stop();
            this.teleport(targetWorld, dest.x, dest.y, dest.z, Set.of(), leader.getYaw(), 0.0F, false);
            Entity moved = targetWorld.getEntity(uuid);
            ChurrumaisEntity live = (moved instanceof ChurrumaisEntity movedDog && movedDog.isAlive()) ? movedDog : this;
            live.setVelocity(Vec3d.ZERO);
            live.fallDistance = 0.0F;
            StoryNpcManager.recordChurrumaisEscortTrack(live, leader.getUuid());
            return;
        }

        this.getLookControl().lookAt(leader, 26.0F, 26.0F);
        double distSq = this.squaredDistanceTo(leader);
        if (distSq > 22.0D * 22.0D) {
            BlockPos safe = findSafeGroundNear(world, leader.getBlockPos());
            if (safe != null) {
                this.getNavigation().stop();
                this.refreshPositionAfterTeleport(safe.getX() + 0.5D, safe.getY(), safe.getZ() + 0.5D);
                this.setVelocity(Vec3d.ZERO);
            }
        } else if (distSq > 3.2D * 3.2D) {
            if ((this.age + this.getId()) % 5 == 0 || this.getNavigation().isIdle()) {
                this.getNavigation().startMovingTo(leader, 0.92D);
            }
        } else {
            this.getNavigation().stop();
        }
    }

    @Nullable
    private static BlockPos findSafeGroundNear(ServerWorld world, BlockPos center) {
        for (int r = 2; r <= 4; r++) {
            for (int dx = -r; dx <= r; dx += 2) {
                for (int dz = -r; dz <= r; dz += 2) {
                    for (int dy = 2; dy >= -2; dy--) {
                        BlockPos pos = center.add(dx, dy, dz);
                        if (world.isChunkLoaded(pos)
                                && world.getBlockState(pos.down()).isSolidBlock(world, pos.down())
                                && world.getBlockState(pos).getCollisionShape(world, pos).isEmpty()
                                && world.getBlockState(pos.up()).getCollisionShape(world, pos.up()).isEmpty()) {
                            return pos;
                        }
                    }
                }
            }
        }
        return null;
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND || !this.isAlive()) {
            return ActionResult.PASS;
        }
        if (player.isSneaking() && player.getMainHandStack().isEmpty() && player.getOffHandStack().isEmpty()) {
            return ActionResult.PASS;
        }
        if (this.getWorld().isClient()) {
            return ActionResult.SUCCESS;
        }
        if (player instanceof ServerPlayerEntity serverPlayer) {
            DungeonProgressionState.recordEntityDiscoveredForPlayer(serverPlayer, "entity_churrumais");
            if (StoryDialogueManager.shouldRunStoryOrBlockMenu(serverPlayer, this, "churrumais", "Churrumais")) {
                return ActionResult.SUCCESS;
            }
            serverPlayer.getServerWorld().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_WOLF_AMBIENT, SoundCategory.NEUTRAL, 0.75F, 1.25F);
            pruebano1.modid.world.StoryNpcMenuManager.openMenuFor(serverPlayer, this, "churrumais");
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (source.isOf(DamageTypes.OUT_OF_WORLD) || source.isOf(DamageTypes.GENERIC_KILL)) {
            return super.damage(world, source, amount);
        }
        if (source.getAttacker() instanceof PlayerEntity player && player.isCreative()) {
            return super.damage(world, source, amount);
        }
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushAway(Entity entity) {
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    public boolean cannotDespawn() {
        return true;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return this.random.nextInt(3) == 0 ? SoundEvents.ENTITY_WOLF_WHINE : SoundEvents.ENTITY_WOLF_PANT;
    }

    @Override
    public float getSoundPitch() {
        return 1.35F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_WOLF_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_WOLF_DEATH;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("ChurrumaisMode", this.getMode());
        nbt.putBoolean("UniqueWorldDog", this.uniqueWorldDog);
        nbt.putFloat("HomeYaw", this.homeYaw);
        UUID followed = this.getFollowedUuid();
        if (followed != null) {
            nbt.putUuid("FollowedUuid", followed);
        }
        if (this.homePos != null) {
            nbt.putBoolean("HasHomePos", true);
            nbt.putDouble("HomeX", this.homePos.x);
            nbt.putDouble("HomeY", this.homePos.y);
            nbt.putDouble("HomeZ", this.homePos.z);
        }
        this.motor.writeNbt(nbt);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.setMode(nbt.getInt("ChurrumaisMode"));
        this.uniqueWorldDog = nbt.getBoolean("UniqueWorldDog");
        this.homeYaw = nbt.getFloat("HomeYaw");
        if (nbt.containsUuid("FollowedUuid")) {
            this.dataTracker.set(FOLLOWED_UUID, Optional.of(nbt.getUuid("FollowedUuid")));
        }
        if (nbt.getBoolean("HasHomePos")) {
            this.homePos = new Vec3d(nbt.getDouble("HomeX"), nbt.getDouble("HomeY"), nbt.getDouble("HomeZ"));
        }
        this.motor.readNbt(nbt);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 4, state -> {
            if (this.dataTracker.get(MOVING) || state.isMoving()) {
                return state.setAndContinue(WALK_ANIM);
            }
            return state.setAndContinue(IDLE_ANIM);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
