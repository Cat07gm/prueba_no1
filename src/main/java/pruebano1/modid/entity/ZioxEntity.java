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
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModSounds;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.StoryDialogueManager;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class ZioxEntity extends PathAwareEntity implements GeoEntity {

    public static final int MODE_ISLA_CAPTIVE = 0;
    public static final int MODE_LOBBY_HOME = 1;
    public static final int MODE_ZONA_ANTI_ESCORT = 2;

    public static final int POSE_NONE = 0;
    public static final int POSE_GUARD = 1;
    public static final int POSE_CHARGE = 2;
    public static final int POSE_KNEEL = 3;
    public static final int POSE_FALL = 4;

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation GUARD_STANCE_ANIM = RawAnimation.begin().thenLoop("cinematic_guard_stance");
    private static final RawAnimation DEFIANT_CHARGE_ANIM = RawAnimation.begin().thenPlayAndHold("cinematic_defiant_charge");
    private static final RawAnimation IMPALED_KNEEL_ANIM = RawAnimation.begin().thenLoop("cinematic_impaled_kneel");
    private static final RawAnimation FINAL_FALL_ANIM = RawAnimation.begin().thenPlayAndHold("cinematic_final_fall");

    private static final TrackedData<Integer> MODE = DataTracker.registerData(
            ZioxEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Boolean> MOVING = DataTracker.registerData(
            ZioxEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Integer> CINEMATIC_POSE = DataTracker.registerData(
            ZioxEntity.class, TrackedDataHandlerRegistry.INTEGER
    );

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final NpcCompanionMotor motor = new NpcCompanionMotor();

    @Nullable
    private Vec3d homePos = null;
    private float homeYaw = 0.0F;
    private boolean uniqueStoryNpc = false;
    private boolean vulnerableForScriptedDeath = false;

    public ZioxEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
        this.setPersistent();
    }

    public static DefaultAttributeContainer.Builder createZioxAttributes() {
        return PathAwareEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, 80.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.28D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(EntityAttributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(MODE, MODE_ISLA_CAPTIVE);
        builder.add(MOVING, false);
        builder.add(CINEMATIC_POSE, POSE_NONE);
    }

    @Override
    protected void initGoals() {
    }

    public int getMode() {
        return this.dataTracker.get(MODE);
    }

    public void setMode(int mode) {
        this.dataTracker.set(MODE, MathHelper.clamp(mode, MODE_ISLA_CAPTIVE, MODE_ZONA_ANTI_ESCORT));
    }

    public int getCinematicPose() {
        return this.dataTracker.get(CINEMATIC_POSE);
    }

    public void setCinematicPose(int pose) {
        this.dataTracker.set(CINEMATIC_POSE, MathHelper.clamp(pose, POSE_NONE, POSE_FALL));
    }

    public boolean isUniqueStoryNpc() {
        return uniqueStoryNpc;
    }

    public void setUniqueStoryNpc(boolean uniqueStoryNpc) {
        this.uniqueStoryNpc = uniqueStoryNpc;
    }

    public void allowScriptedDeath() {
        this.vulnerableForScriptedDeath = true;
    }

    @Nullable
    public Vec3d getHomePos() {
        return this.homePos;
    }

    public NpcCompanionMotor getMotor() {
        return this.motor;
    }

    public void anchorAt(Vec3d pos, float yaw, int mode, boolean uniqueNpc) {
        this.homePos = pos;
        this.homeYaw = yaw;
        this.uniqueStoryNpc = uniqueNpc;
        this.setMode(mode);
        this.motor.resetToDefaultHome(this.getUuid());
        this.setCinematicPose(POSE_NONE);
        this.getNavigation().stop();
        this.setVelocity(Vec3d.ZERO);
        this.fallDistance = 0.0F;
        this.refreshPositionAndAngles(pos.x, pos.y, pos.z, yaw, 0.0F);
        this.setBodyYaw(yaw);
        this.prevBodyYaw = yaw;
        this.setHeadYaw(yaw);
        this.prevHeadYaw = yaw;
        this.setPersistent();
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        if (this.getMode() != MODE_ZONA_ANTI_ESCORT && this.motor.isActiveOverride()) {
            this.motor.tick(this, world);
            boolean moving = this.getVelocity().horizontalLengthSquared() > 0.002D || !this.getNavigation().isIdle();
            this.dataTracker.set(MOVING, moving);
            return;
        }
        if (this.getMode() != MODE_ZONA_ANTI_ESCORT) {
            if (this.homePos == null) {
                this.homePos = this.getPos();
                this.homeYaw = this.getYaw();
            }
            double distSq = this.squaredDistanceTo(this.homePos);
            if (distSq > 9.0D) {
                this.getNavigation().stop();
                this.refreshPositionAfterTeleport(this.homePos.x, this.homePos.y, this.homePos.z);
                this.setVelocity(Vec3d.ZERO);
                this.fallDistance = 0.0F;
            } else if (distSq > 0.35D) {
                if ((this.age + this.getId()) % 5 == 0 || this.getNavigation().isIdle()) {
                    this.getNavigation().startMovingTo(this.homePos.x, this.homePos.y, this.homePos.z, 0.95D);
                }
            } else {
                this.getNavigation().stop();
            }
        } else {
            this.getNavigation().stop();
            if (this.getCinematicPose() != POSE_NONE) {
                this.setVelocity(Vec3d.ZERO);
            }
        }

        if (this.getMode() != MODE_ZONA_ANTI_ESCORT || this.getCinematicPose() < POSE_CHARGE) {
            PlayerEntity nearest = world.getClosestPlayer(this, 18.0D);
            if (nearest != null && !nearest.isSpectator()) {
                this.getLookControl().lookAt(nearest, 30.0F, 30.0F);
            }
        }

        boolean moving = (this.getMode() != MODE_ZONA_ANTI_ESCORT || this.getCinematicPose() == POSE_NONE)
                && (this.getVelocity().horizontalLengthSquared() > 0.002D || !this.getNavigation().isIdle());
        this.dataTracker.set(MOVING, moving);
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND || !this.isAlive()) {
            return ActionResult.PASS;
        }
        if (this.getWorld().isClient()) {
            return ActionResult.SUCCESS;
        }
        if (this.getMode() == MODE_ZONA_ANTI_ESCORT) {
            return ActionResult.SUCCESS;
        }
        if (player instanceof ServerPlayerEntity serverPlayer) {
            DungeonProgressionState.recordEntityDiscoveredForPlayer(serverPlayer, "entity_ziox");
            if (StoryDialogueManager.shouldRunStoryOrBlockMenu(serverPlayer, this, "ziox", "Ziox")) {
                return ActionResult.SUCCESS;
            }
            this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.PIBBLE_INTERACT, SoundCategory.NEUTRAL, 0.55F, 0.95F);
            pruebano1.modid.world.StoryNpcMenuManager.openMenuFor(serverPlayer, this, "ziox");
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (this.vulnerableForScriptedDeath
                || source.isOf(DamageTypes.OUT_OF_WORLD)
                || source.isOf(DamageTypes.GENERIC_KILL)) {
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

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_PLAYER_DEATH;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("ZioxMode", this.getMode());
        nbt.putBoolean("UniqueStoryNpc", this.uniqueStoryNpc);
        nbt.putFloat("HomeYaw", this.homeYaw);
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
        this.setMode(nbt.getInt("ZioxMode"));
        this.uniqueStoryNpc = nbt.getBoolean("UniqueStoryNpc");
        this.homeYaw = nbt.getFloat("HomeYaw");
        if (nbt.getBoolean("HasHomePos")) {
            this.homePos = new Vec3d(nbt.getDouble("HomeX"), nbt.getDouble("HomeY"), nbt.getDouble("HomeZ"));
        }
        this.motor.readNbt(nbt);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 4, state -> {
            int pose = this.getCinematicPose();
            if (pose == POSE_GUARD) {
                return state.setAndContinue(GUARD_STANCE_ANIM);
            }
            if (pose == POSE_CHARGE) {
                return state.setAndContinue(DEFIANT_CHARGE_ANIM);
            }
            if (pose == POSE_KNEEL) {
                return state.setAndContinue(IMPALED_KNEEL_ANIM);
            }
            if (pose == POSE_FALL) {
                return state.setAndContinue(FINAL_FALL_ANIM);
            }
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
