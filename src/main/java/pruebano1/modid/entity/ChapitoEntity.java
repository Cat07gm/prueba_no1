package pruebano1.modid.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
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
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Entidad personalizada del mod. */
public class ChapitoEntity extends PathAwareEntity implements GeoEntity {

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");

    private static final TrackedData<Boolean> MOVING = DataTracker.registerData(
            ChapitoEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final NpcCompanionMotor motor = new NpcCompanionMotor();
    private int dialogueCooldownTicks = 0;

    public ChapitoEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
        this.setPersistent();
        this.experiencePoints = 0;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(MOVING, false);
    }

    public NpcCompanionMotor getMotor() {
        return this.motor;
    }

    public static DefaultAttributeContainer.Builder createChapitoAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, 40.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.22D)
                .add(EntityAttributes.FOLLOW_RANGE, 16.0D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(1, new WanderAroundFarGoal(this, 0.45D) {
            @Override
            public boolean canStart() {
                return !ChapitoEntity.this.motor.isActiveOverride() && super.canStart();
            }

            @Override
            public boolean shouldContinue() {
                return !ChapitoEntity.this.motor.isActiveOverride() && super.shouldContinue();
            }
        });
        this.goalSelector.add(2, new LookAroundGoal(this));
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        if (this.dialogueCooldownTicks > 0) {
            this.dialogueCooldownTicks--;
        }
        if (this.motor.isActiveOverride()) {
            this.motor.tick(this, world);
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
        if (player instanceof ServerPlayerEntity serverPlayer && this.dialogueCooldownTicks <= 0) {
            this.dialogueCooldownTicks = 12;
            pruebano1.modid.world.DungeonProgressionState.recordNpcDiscoveredForPlayer(serverPlayer, "entity_chapito");
            if (pruebano1.modid.world.StoryDialogueManager.isPlayerInStoryBox(serverPlayer)) {
                return ActionResult.SUCCESS;
            }
            if (pruebano1.modid.world.WhiteHousePrisonManager.tryBlockPrisonerInteraction(serverPlayer, "El Chapito")) {
                return ActionResult.SUCCESS;
            }
            pruebano1.modid.world.StoryProgressionState story =
                    pruebano1.modid.world.StoryProgressionState.get(serverPlayer.getServer());
            if (story == null || !story.isChapitoQuestAccepted()) {
                pruebano1.modid.world.StorySideQuestManager.handleChapitoInteract(serverPlayer, this);
                return ActionResult.SUCCESS;
            }
            boolean holdingMercancia = serverPlayer.getMainHandStack().isOf(pruebano1.modid.ModBlocks.MERCANCIA.asItem())
                    || serverPlayer.getOffHandStack().isOf(pruebano1.modid.ModBlocks.MERCANCIA.asItem());
            if (serverPlayer.isSneaking() || holdingMercancia) {
                pruebano1.modid.world.StorySideQuestManager.handleChapitoInteract(serverPlayer, this);
                return ActionResult.SUCCESS;
            }
            pruebano1.modid.world.StoryNpcMenuManager.openMenuFor(serverPlayer, this, "chapito");
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public boolean cannotDespawn() {
        return true;
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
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
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (source.isOf(DamageTypes.OUT_OF_WORLD) || source.isOf(DamageTypes.GENERIC_KILL)) {
            return super.damage(world, source, amount);
        }
        return false;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        this.motor.writeNbt(nbt);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.motor.readNbt(nbt);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main_controller", 4, state -> {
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
