package pruebano1.modid.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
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
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.StoryDialogueManager;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

/** Entidad personalizada del mod. */
public class TonyFase3Entity extends TonyCasinoNpcEntity {

    public static final int POSE_CROSSED = 0;
    public static final int POSE_ALERT = 1;
    public static final int POSE_HANDS_CLASPED = 2;

    private static final TrackedData<Integer> GUARD_POSE = DataTracker.registerData(
            TonyFase3Entity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Boolean> MOVING = DataTracker.registerData(
            TonyFase3Entity.class, TrackedDataHandlerRegistry.BOOLEAN
    );

    private static final RawAnimation GUARD_CROSSED_ANIM = RawAnimation.begin().thenLoop("guard_crossed");
    private static final RawAnimation GUARD_ALERT_ANIM = RawAnimation.begin().thenLoop("guard_alert");
    private static final RawAnimation GUARD_CLASPED_ANIM = RawAnimation.begin().thenLoop("guard_hands_clasped");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");

    private final NpcCompanionMotor motor = new NpcCompanionMotor();

    public TonyFase3Entity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
    }

    public static DefaultAttributeContainer.Builder createTonyFase3Attributes() {
        return createTonyNpcAttributes(false);
    }

    public NpcCompanionMotor getMotor() {
        return this.motor;
    }

    @Override
    protected boolean isStationaryNpc() {
        return !this.motor.isActiveOverride();
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(GUARD_POSE, POSE_CROSSED);
        builder.add(MOVING, false);
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        if (this.motor.isActiveOverride()) {
            this.motor.ensureMovementAttributes(this, 0.23D);
            this.motor.tick(this, world);
            boolean moving = this.getVelocity().horizontalLengthSquared() > 0.002D || !this.getNavigation().isIdle();
            this.dataTracker.set(MOVING, moving);
        } else {
            this.dataTracker.set(MOVING, false);
        }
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
    protected void initGoals() {
        // Guardias decorativos fijos en entrada e interior del casino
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
            DungeonProgressionState.recordEntityDiscoveredForPlayer(serverPlayer, "entity_tony_fase3");
            if (StoryDialogueManager.shouldRunStoryOrBlockMenu(serverPlayer, this, "guardia_tony", "Guardia Tony")) {
                return ActionResult.SUCCESS;
            }
            pruebano1.modid.world.StoryNpcMenuManager.openMenuFor(serverPlayer, this, "guardia_tony");
        }
        return ActionResult.SUCCESS;
    }

    public int getGuardPose() {
        return this.dataTracker.get(GUARD_POSE);
    }

    public void setGuardPose(int pose) {
        int clamped = (pose < POSE_CROSSED || pose > POSE_HANDS_CLASPED) ? POSE_CROSSED : pose;
        this.dataTracker.set(GUARD_POSE, clamped);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("GuardPose", this.getGuardPose());
        this.motor.writeNbt(nbt);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.setGuardPose(nbt.getInt("GuardPose"));
        this.motor.readNbt(nbt);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 5, state -> {
            if (this.dataTracker.get(MOVING) || state.isMoving()) {
                state.setAndContinue(WALK_ANIM);
                return PlayState.CONTINUE;
            }
            int pose = this.getGuardPose();
            if (pose == POSE_ALERT) {
                state.setAndContinue(GUARD_ALERT_ANIM);
            } else if (pose == POSE_HANDS_CLASPED) {
                state.setAndContinue(GUARD_CLASPED_ANIM);
            } else {
                state.setAndContinue(GUARD_CROSSED_ANIM);
            }
            return PlayState.CONTINUE;
        }));
    }
}
