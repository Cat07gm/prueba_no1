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
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModSounds;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.LobbyTowerManager;
import pruebano1.modid.world.StoryDialogueManager;
import pruebano1.modid.world.StoryProgressionState;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class RoqueEntity extends PathAwareEntity implements GeoEntity {

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");

    private static final TrackedData<Boolean> MOVING = DataTracker.registerData(
            RoqueEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final NpcCompanionMotor motor = new NpcCompanionMotor();

    @Nullable
    private Vec3d homePos = null;
    private float homeYaw = 0.0F;
    private boolean uniqueLobbyNpc = false;

    public RoqueEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
        this.setPersistent();
    }

    public static DefaultAttributeContainer.Builder createRoqueAttributes() {
        return PathAwareEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, 40.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.24D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(EntityAttributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(MOVING, false);
    }

    @Override
    protected void initGoals() {
    }

    @Nullable
    public Vec3d getHomePos() {
        return this.homePos;
    }

    public NpcCompanionMotor getMotor() {
        return this.motor;
    }

    public void anchorAt(Vec3d pos, float yaw, boolean uniqueLobbyNpc) {
        this.homePos = pos;
        this.homeYaw = yaw;
        this.uniqueLobbyNpc = uniqueLobbyNpc;
        this.motor.resetToDefaultHome(this.getUuid());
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

    public boolean isUniqueLobbyNpc() {
        return uniqueLobbyNpc;
    }

    public void setUniqueLobbyNpc(boolean uniqueLobbyNpc) {
        this.uniqueLobbyNpc = uniqueLobbyNpc;
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        if (this.motor.isActiveOverride()) {
            this.motor.tick(this, world);
            boolean moving = this.getVelocity().horizontalLengthSquared() > 0.002D || !this.getNavigation().isIdle();
            this.dataTracker.set(MOVING, moving);
            return;
        }
        if (this.homePos == null) {
            this.homePos = this.getPos();
            this.homeYaw = this.getYaw();
        }
        if (this.uniqueLobbyNpc && this.homePos != null) {
            BlockPos floorPos = BlockPos.ofFloored(this.homePos).down();
            if (world.isChunkLoaded(floorPos.getX() >> 4, floorPos.getZ() >> 4)
                    && world.getBlockState(floorPos).getCollisionShape(world, floorPos).isEmpty()) {
                LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(world.getServer());
                if (anchor != null) {
                    this.anchorAt(anchor.resolveSafeRoofPos(world, anchor.roqueHomePos()), this.homeYaw, true);
                }
            }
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

        PlayerEntity nearest = world.getClosestPlayer(this, 12.0D);
        if (nearest != null && !nearest.isSpectator()) {
            this.getLookControl().lookAt(nearest, 28.0F, 28.0F);
        } else if (this.age % 20 == 0) {
            float yaw = MathHelper.wrapDegrees(this.homeYaw);
            this.setYaw(yaw);
            this.setBodyYaw(yaw);
            this.setHeadYaw(yaw);
        }

        boolean moving = this.getVelocity().horizontalLengthSquared() > 0.002D || !this.getNavigation().isIdle();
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
        if (player instanceof ServerPlayerEntity serverPlayer) {
            DungeonProgressionState.recordEntityDiscoveredForPlayer(serverPlayer, "entity_roque");
            if (StoryDialogueManager.shouldRunStoryOrBlockMenu(serverPlayer, this, "roque", "Roque")) {
                return ActionResult.SUCCESS;
            }
            this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.PIBBLE_INTERACT, SoundCategory.NEUTRAL, 0.55F, 1.0F);
            boolean holdingKit = serverPlayer.getMainHandStack().isOf(pruebano1.modid.ModItem.KIT_TUNEO_MOTO)
                    || serverPlayer.getOffHandStack().isOf(pruebano1.modid.ModItem.KIT_TUNEO_MOTO);
            if ((serverPlayer.isSneaking() || holdingKit)
                    && pruebano1.modid.world.StorySideQuestManager.tryHandleRoqueSideQuest(serverPlayer, this)) {
                return ActionResult.SUCCESS;
            }
            pruebano1.modid.world.StoryNpcMenuManager.openMenuFor(serverPlayer, this, "roque");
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
        nbt.putBoolean("UniqueLobbyNpc", this.uniqueLobbyNpc);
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
        this.uniqueLobbyNpc = nbt.getBoolean("UniqueLobbyNpc");
        this.homeYaw = nbt.getFloat("HomeYaw");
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
