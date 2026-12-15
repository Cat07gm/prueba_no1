package pruebano1.modid.entity;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.passive.AllayEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.SimpleParticleType;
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
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModParticles;
import pruebano1.modid.network.ValiiUwuActionPayload;
import pruebano1.modid.network.ValiiUwuOpenMenuPayload;
import pruebano1.modid.world.StoryNpcManager;
import pruebano1.modid.world.DrafteaCasinoManager;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.LobbyTowerManager;
import pruebano1.modid.world.StoryDialogueManager;
import pruebano1.modid.world.StoryProgressionState;
import pruebano1.modid.world.ValiiUwuManager;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class ValiiUwuEntity extends PathAwareEntity implements GeoEntity {

    public static final int MODE_STAY = 0;
    public static final int MODE_FOLLOW = 1;
    public static final int MODE_WANDER = 2;

    public static final int FACE_NORMAL = 0;
    public static final int FACE_BLINK_RL = 1;
    public static final int FACE_BLINK_LR = 2;
    public static final int FACE_UWU = 3;

    private static final TrackedData<Integer> MODE = DataTracker.registerData(
            ValiiUwuEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Optional<UUID>> FOLLOWED_UUID = DataTracker.registerData(
            ValiiUwuEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID
    );
    private static final TrackedData<String> FOLLOWED_NAME = DataTracker.registerData(
            ValiiUwuEntity.class, TrackedDataHandlerRegistry.STRING
    );
    private static final TrackedData<Integer> FACE_STATE = DataTracker.registerData(
            ValiiUwuEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Boolean> SPINNING = DataTracker.registerData(
            ValiiUwuEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );

    private static final RawAnimation FLOAT_IDLE = RawAnimation.begin().thenLoop("float_idle");
    private static final RawAnimation FLOAT_FOLLOW = RawAnimation.begin().thenLoop("float_follow");
    private static final RawAnimation FAIRY_ATTACK = RawAnimation.begin().thenPlay("fairy_attack");
    private static final RawAnimation PLAY_SPIN_360 = RawAnimation.begin().thenPlayAndHold("play_spin_360");
    private static final RawAnimation SPIN_REST = RawAnimation.begin().thenLoop("spin_rest");
    private static final RawAnimation PLAY_SPIN_LIMBS = RawAnimation.begin().thenPlayAndHold("play_spin_limbs");
    private static final RawAnimation FACE_NORMAL_ANIM = RawAnimation.begin().thenLoop("face_normal");
    private static final RawAnimation BLINK_RL = RawAnimation.begin().thenPlayAndHold("blink_rl");
    private static final RawAnimation BLINK_LR = RawAnimation.begin().thenPlayAndHold("blink_lr");
    private static final RawAnimation UWU_EXPR = RawAnimation.begin().thenPlayAndHold("uwu_expr");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    @Nullable
    private Vec3d anchorPos;
    private float anchorYaw;
    private boolean hoverInitialized = false;
    private boolean uniqueWorldCompanion = false;
    private final BeeFollowHelper.State beeFollowState = new BeeFollowHelper.State();

    @Nullable
    private Vec3d wanderTarget;
    private int wanderWaitTicks = 0;
    private int wanderFlightTicks = 0;

    private int attackCooldown = 0;
    private int magicAttackCooldown = 0;
    private int targetScanCooldown = 0;
    private int targetUnreachableTicks = 0;
    private int ticksSinceLastHit = 200;

    private int faceTicksRemaining = 0;
    private int blinkCooldown;
    private int uwuCooldown;
    private int spinTicksRemaining = 0;
    private int spinCooldown;

    public ValiiUwuEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
        this.setNoGravity(true);
        this.setPersistent();
        this.experiencePoints = 0;
        this.blinkCooldown = 60 + this.random.nextInt(61);
        this.uwuCooldown = 240 + this.random.nextInt(161);
        this.spinCooldown = 300 + this.random.nextInt(201);
    }

    public static DefaultAttributeContainer.Builder createValiiUwuAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, 40.0D) // 20 corazones
                .add(EntityAttributes.ATTACK_DAMAGE, 3.0D) // 3 de daño
                .add(EntityAttributes.MOVEMENT_SPEED, 0.36D)
                .add(EntityAttributes.FLYING_SPEED, 0.62D)
                .add(EntityAttributes.FOLLOW_RANGE, 32.0D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.35D);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(MODE, MODE_STAY);
        builder.add(FOLLOWED_UUID, Optional.empty());
        builder.add(FOLLOWED_NAME, "");
        builder.add(FACE_STATE, FACE_NORMAL);
        builder.add(SPINNING, false);
    }

    @Override
    protected void initGoals() {
    }

    public int getMode() {
        return this.dataTracker.get(MODE);
    }

    public void setMode(int mode) {
        int clamped = (mode < MODE_STAY || mode > MODE_WANDER) ? MODE_STAY : mode;
        this.dataTracker.set(MODE, clamped);
    }

    @Nullable
    public UUID getFollowedUuid() {
        return this.dataTracker.get(FOLLOWED_UUID).orElse(null);
    }

    public String getFollowedName() {
        return this.dataTracker.get(FOLLOWED_NAME);
    }

    public int getFaceState() {
        return this.dataTracker.get(FACE_STATE);
    }

    private void setFaceState(int faceState) {
        this.dataTracker.set(FACE_STATE, faceState);
    }

    public boolean isSpinning() {
        return this.dataTracker.get(SPINNING);
    }

    private void setSpinning(boolean spinning) {
        this.dataTracker.set(SPINNING, spinning);
    }

    public void triggerHappyUwu() {
        this.setFaceState(FACE_UWU);
        this.faceTicksRemaining = 36;
        this.uwuCooldown = 240 + this.random.nextInt(161);
        this.blinkCooldown = 70 + this.random.nextInt(50);
    }

    public boolean isUniqueWorldCompanion() {
        return this.uniqueWorldCompanion;
    }

    public void setUniqueWorldCompanion(boolean uniqueWorldCompanion) {
        this.uniqueWorldCompanion = uniqueWorldCompanion;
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
        this.hoverInitialized = true;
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
        this.hoverInitialized = true;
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
        this.hoverInitialized = true;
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
        this.hoverInitialized = true;
        this.beeFollowState.reset();
        this.setPersistent();
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        this.setNoGravity(true);
        this.setAir(this.getMaxAir());
        this.fallDistance = 0.0F;

        this.ticksSinceLastHit++;
        if (this.ticksSinceLastHit >= 200
                && (this.age % 60) == 0
                && this.getHealth() > 0.0F
                && this.getHealth() < this.getMaxHealth()) {
            this.heal(1.0F);
        }

        if (!this.hoverInitialized) {
            ensureInitialHoverLift(world);
            this.hoverInitialized = true;
        }

        tickExpressionsAndSpin();

        int mode = this.getMode();
        if (StoryNpcManager.isHeldInScene(this.getUuid(), world)) {
            this.setVelocity(Vec3d.ZERO);
            this.setTarget(null);
            PlayerEntity nearest = findNearestVisiblePlayer(world, 20.0D);
            if (nearest != null) {
                faceTargetSmoothly(nearest, 18.0F);
            }
            if (this.uniqueWorldCompanion && this.isAlive() && this.age % 20 == 0) {
                ValiiUwuManager.updateTrackedLocation(world, this);
            }
            return;
        }
        LivingEntity combatTarget = updateCombatTarget(world, mode);
        if (combatTarget != null) {
            tickCombatMode(world, combatTarget);
        } else if (mode == MODE_FOLLOW) {
            tickFollowMode(world);
        } else if (mode == MODE_WANDER) {
            tickWanderMode(world);
        } else {
            tickHoverMode(world);
        }

        if (this.uniqueWorldCompanion && this.isAlive() && this.age % 20 == 0) {
            ValiiUwuManager.updateTrackedLocation(world, this);
        }
    }

    private void ensureInitialHoverLift(ServerWorld world) {
        BlockPos below = BlockPos.ofFloored(this.getX(), this.getY() - 0.35D, this.getZ());
        boolean restingOnBlock = !world.getBlockState(below).getCollisionShape(world, below).isEmpty();
        if (restingOnBlock && BeeFollowHelper.isFreeAirSpot(world, this.getX(), this.getY() + 0.95D, this.getZ())) {
            double liftedY = this.getY() + 0.95D;
            this.refreshPositionAndAngles(this.getX(), liftedY, this.getZ(), this.getYaw(), 0.0F);
            this.setVelocity(Vec3d.ZERO);
            this.anchorPos = new Vec3d(this.getX(), liftedY, this.getZ());
            this.anchorYaw = this.getYaw();
        } else if (this.anchorPos == null) {
            this.anchorPos = this.getPos();
            this.anchorYaw = this.getYaw();
        }
    }

    private void tickExpressionsAndSpin() {
        if (this.faceTicksRemaining > 0) {
            this.faceTicksRemaining--;
            if (this.faceTicksRemaining == 0) {
                this.setFaceState(FACE_NORMAL);
            }
        } else {
            this.uwuCooldown--;
            this.blinkCooldown--;
            if (this.uwuCooldown <= 0) {
                this.setFaceState(FACE_UWU);
                this.faceTicksRemaining = 36;
                this.uwuCooldown = 240 + this.random.nextInt(161);
                this.blinkCooldown = 70 + this.random.nextInt(50);
            } else if (this.blinkCooldown <= 0) {
                this.setFaceState(this.random.nextBoolean() ? FACE_BLINK_RL : FACE_BLINK_LR);
                this.faceTicksRemaining = 9;
                this.blinkCooldown = 60 + this.random.nextInt(61);
            }
        }

        if (this.isSpinning()) {
            this.spinTicksRemaining--;
            if (this.spinTicksRemaining <= 0) {
                this.setSpinning(false);
                this.spinCooldown = 300 + this.random.nextInt(201);
            }
        } else {
            this.spinCooldown--;
            if (this.spinCooldown <= 0) {
                this.setSpinning(true);
                this.spinTicksRemaining = 24;
            }
        }
    }

    @Nullable
    private LivingEntity updateCombatTarget(ServerWorld world, int mode) {
        if (ActiveBossTracker.isPlayerProtectedByBossCinematic(world, this.getBlockPos())) {
            this.setTarget(null);
            this.targetUnreachableTicks = 0;
            return null;
        }

        ServerPlayerEntity followed = null;
        if (mode == MODE_FOLLOW) {
            UUID targetId = this.getFollowedUuid();
            MinecraftServer server = world.getServer();
            followed = (targetId != null && server != null)
                    ? server.getPlayerManager().getPlayer(targetId)
                    : null;
            if (followed != null && (!followed.isAlive() || followed.isSpectator() || followed.getServerWorld() != world)) {
                this.setTarget(null);
                this.targetUnreachableTicks = 0;
                return null;
            }
        }

        Vec3d center;
        double scanRange;
        double leashRange;
        if (mode == MODE_FOLLOW && followed != null) {
            center = followed.getPos();
            scanRange = 14.0D;
            leashRange = 20.0D;
        } else if (mode == MODE_WANDER) {
            center = (this.anchorPos != null) ? this.anchorPos : this.getPos();
            scanRange = 12.0D;
            leashRange = 17.0D;
        } else {
            center = (this.anchorPos != null) ? this.anchorPos : this.getPos();
            if (world.getRegistryKey() == World.END && this.anchorPos != null) {
                scanRange = 36.0D;
                leashRange = 46.0D;
            } else {
                scanRange = 10.0D;
                leashRange = 14.0D;
            }
        }

        double leashSq = leashRange * leashRange;
        LivingEntity current = this.getTarget();
        if (current != null) {
            if (!isValidCombatTarget(current)
                    || current.squaredDistanceTo(center) > leashSq
                    || this.targetUnreachableTicks > 100) {
                this.setTarget(null);
                this.targetUnreachableTicks = 0;
                current = null;
            }
        }

        if (this.targetScanCooldown > 0) {
            this.targetScanCooldown--;
        }

        if (current == null) {
            LivingEntity urgent = null;
            if (followed != null) {
                LivingEntity attacker = followed.getAttacker();
                if (isValidCombatTarget(attacker) && attacker.squaredDistanceTo(center) <= leashSq) {
                    urgent = attacker;
                } else {
                    LivingEntity attacking = followed.getAttacking();
                    if (isValidCombatTarget(attacking) && attacking.squaredDistanceTo(center) <= leashSq) {
                        urgent = attacking;
                    }
                }
            }
            if (urgent == null) {
                LivingEntity selfAttacker = this.getAttacker();
                if (isValidCombatTarget(selfAttacker) && selfAttacker.squaredDistanceTo(center) <= leashSq) {
                    urgent = selfAttacker;
                }
            }
            if (urgent != null) {
                this.setTarget(urgent);
                this.targetUnreachableTicks = 0;
                return urgent;
            }
        }

        if (this.targetScanCooldown <= 0) {
            this.targetScanCooldown = (mode == MODE_STAY && current == null && LobbyTowerManager.isProtected(world, this.getBlockPos())) ? 24 : 10;
            LivingEntity best = findPriorityCombatTarget(world, followed, center, scanRange, leashSq);
            if (best != null && best != current) {
                this.setTarget(best);
                this.targetUnreachableTicks = 0;
                current = best;
            }
        }

        return current;
    }

    @Nullable
    private LivingEntity findPriorityCombatTarget(
            ServerWorld world,
            @Nullable ServerPlayerEntity followed,
            Vec3d center,
            double scanRange,
            double leashSq
    ) {
        if (followed != null) {
            LivingEntity attacker = followed.getAttacker();
            if (isValidCombatTarget(attacker) && attacker.squaredDistanceTo(center) <= leashSq) {
                return attacker;
            }
            LivingEntity attacking = followed.getAttacking();
            if (isValidCombatTarget(attacking) && attacking.squaredDistanceTo(center) <= leashSq) {
                return attacking;
            }
        }

        LivingEntity selfAttacker = this.getAttacker();
        if (isValidCombatTarget(selfAttacker) && selfAttacker.squaredDistanceTo(center) <= leashSq) {
            return selfAttacker;
        }

        double scanSq = scanRange * scanRange;
        Box searchBox = Box.of(center, scanRange * 2.0D, scanRange * 2.0D, scanRange * 2.0D);
        List<LivingEntity> candidates = world.getEntitiesByClass(
                LivingEntity.class,
                searchBox,
                this::isAutoHostileTarget
        );

        LivingEntity closest = null;
        double closestDistSq = Double.MAX_VALUE;
        for (LivingEntity candidate : candidates) {
            if (candidate.squaredDistanceTo(center) > scanSq) {
                continue;
            }
            if (!this.canSee(candidate)) {
                continue;
            }
            double distSq = this.squaredDistanceTo(candidate);
            if (distSq < closestDistSq) {
                closestDistSq = distSq;
                closest = candidate;
            }
        }
        return closest;
    }

    public static boolean isValidTargetForValii(@Nullable Entity entity) {
        if (!(entity instanceof LivingEntity living) || !living.isAlive() || living.isInvulnerable()) {
            return false;
        }
        if (living instanceof PlayerEntity) {
            return false;
        }
        if (living instanceof PibbleEntity
                || living instanceof ValiiUwuEntity
                || living instanceof RoqueEntity
                || living instanceof ZioxEntity
                || living instanceof ChurrumaisEntity
                || living instanceof CharlieKirkAllyEntity
                || living instanceof AmloAllyEntity
                || living instanceof ChapitoEntity
                || living instanceof WhiteHousePrisonerEntity
                || living instanceof MaduroEntity
                || living instanceof TonyCasinoNpcEntity
                || living instanceof MerchantEntity
                || living instanceof AllayEntity) {
            return false;
        }
        if (living instanceof AntiLonTerryEntity anti
                && (anti.isInAnyCinematic() || anti.isIntroFrozen() || anti.isVanished() || anti.isDungeonSuspended())) {
            return false;
        }
        if (living instanceof DamaDelAbismoEntity dama && (dama.isDormant() || dama.isInAnyCinematic())) {
            return false;
        }
        if (living instanceof CharlieKirkEntity ck && (ck.isWaitingForPlayer() || ck.isInAnyCinematic())) {
            return false;
        }
        if (living instanceof JefriPensteinEntity jp && jp.isInAnyCinematic()) {
            return false;
        }
        if (living instanceof JoseTorresEntity jt && jt.isInAnyCinematic()) {
            return false;
        }
        if (living instanceof AmloEntity amlo && amlo.isInSpawnCinematic()) {
            return false;
        }
        return !(living instanceof TameableEntity tameable && tameable.isTamed());
    }

    private boolean isValidCombatTarget(@Nullable LivingEntity entity) {
        return entity != this && isValidTargetForValii(entity);
    }

    private boolean isAutoHostileTarget(LivingEntity entity) {
        if (!isValidCombatTarget(entity)) {
            return false;
        }
        boolean isMonster = entity instanceof Monster || entity.getType().getSpawnGroup() == SpawnGroup.MONSTER;
        if (!isMonster) {
            return false;
        }
        if (entity instanceof Angerable angerable) {
            boolean targetingAlly = entity instanceof MobEntity mob
                    && (mob.getTarget() instanceof PlayerEntity || mob.getTarget() instanceof ValiiUwuEntity);
            return angerable.hasAngerTime() || targetingAlly;
        }
        return true;
    }

    private int cachedLosTargetId = -1;
    private boolean cachedCanSee = false;

    private void tickCombatMode(ServerWorld world, LivingEntity target) {
        if (this.isSpinning()) {
            this.setSpinning(false);
        }
        if (this.attackCooldown > 0) {
            this.attackCooldown--;
        }
        if (this.magicAttackCooldown > 0) {
            this.magicAttackCooldown--;
        }

        Vec3d aimPos = new Vec3d(target.getX(), target.getBodyY(0.62D), target.getZ());
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        double horizDist = Math.sqrt(dx * dx + dz * dz);
        double strikeReach = 0.5D * target.getWidth() + 1.35D;
        if ((this.age + this.getId()) % 10 == 0 || this.cachedLosTargetId != target.getId()) {
            this.cachedLosTargetId = target.getId();
            this.cachedCanSee = this.canSee(target);
        }
        boolean canSeeTarget = this.cachedCanSee;
        boolean rangedEngagement = canSeeTarget && horizDist > strikeReach + 0.6D;
        double standoff = rangedEngagement
                ? Math.min(7.0D, Math.max(4.2D, horizDist))
                : 0.5D * target.getWidth() + 0.55D;

        Vec3d desiredPos;
        if (horizDist > standoff && horizDist > 1.0E-4D) {
            desiredPos = new Vec3d(
                    target.getX() - (dx / horizDist) * standoff,
                    aimPos.y,
                    target.getZ() - (dz / horizDist) * standoff
            );
        } else {
            desiredPos = new Vec3d(this.getX(), aimPos.y, this.getZ());
        }

        Vec3d moveDelta = desiredPos.subtract(this.getPos());
        double moveDist = moveDelta.length();
        if (moveDist > 0.08D) {
            double speed = MathHelper.clamp(moveDist * 0.16D, 0.12D, 0.52D);
            Vec3d desiredVel = moveDelta.normalize().multiply(speed);
            if (this.horizontalCollision) {
                desiredVel = new Vec3d(desiredVel.x, Math.max(desiredVel.y, 0.16D), desiredVel.z);
            }
            this.setVelocity(this.getVelocity().lerp(desiredVel, 0.22D));
        } else {
            this.setVelocity(this.getVelocity().multiply(0.75D));
        }

        faceTargetSmoothly(target, 24.0F);

        boolean inReach = this.getBoundingBox().expand(0.95D, 0.75D, 0.95D).intersects(target.getBoundingBox())
                || this.squaredDistanceTo(aimPos) <= strikeReach * strikeReach;
        if (inReach) {
            this.targetUnreachableTicks = 0;
            if (this.attackCooldown <= 0 && canSeeTarget) {
                this.attackCooldown = 18;
                this.tryAttack(world, target);
            }
        } else if (rangedEngagement && this.squaredDistanceTo(aimPos) <= 18.0D * 18.0D) {
            this.targetUnreachableTicks = 0;
            if (this.magicAttackCooldown <= 0) {
                this.magicAttackCooldown = 34;
                this.attackCooldown = Math.max(this.attackCooldown, 12);
                shootMagicBolt(world, target);
            }
        } else if (this.horizontalCollision || this.getVelocity().lengthSquared() < 0.002D) {
            this.targetUnreachableTicks++;
        } else {
            this.targetUnreachableTicks = 0;
        }
    }

    private void shootMagicBolt(ServerWorld world, LivingEntity target) {
        double sx = this.getX();
        double sy = this.getBodyY(0.58D);
        double sz = this.getZ();
        Vec3d aimVec = new Vec3d(
                target.getX() - sx,
                target.getBodyY(0.50D) - sy,
                target.getZ() - sz
        );
        if (aimVec.lengthSquared() <= 1.0E-5D) {
            aimVec = this.getRotationVec(1.0F);
        }

        ValiiMagicProjectileEntity bolt = new ValiiMagicProjectileEntity(world, this, 8.0F);
        bolt.setPosition(sx, sy, sz);
        bolt.launchVelocity(aimVec.normalize().multiply(0.95D));
        world.spawnEntity(bolt);

        this.triggerAnim("body_controller", "attack");
        world.playSound(
                null,
                sx, sy, sz,
                SoundEvents.BLOCK_AMETHYST_CLUSTER_PLACE,
                SoundCategory.NEUTRAL,
                0.55F,
                1.55F
        );
        world.spawnParticles(ModParticles.VALII_PINK_PETAL, sx, sy, sz, 2, 0.14D, 0.14D, 0.14D, 0.02D);
    }

    @Override
    public boolean tryAttack(ServerWorld world, Entity target) {
        boolean hit = super.tryAttack(world, target);
        if (hit) {
            this.triggerAnim("body_controller", "attack");
            world.playSound(
                    null,
                    this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP,
                    SoundCategory.NEUTRAL,
                    0.45F,
                    1.55F
            );
            world.playSound(
                    null,
                    target.getX(), target.getY(), target.getZ(),
                    SoundEvents.BLOCK_AMETHYST_CLUSTER_HIT,
                    SoundCategory.NEUTRAL,
                    0.40F,
                    1.45F
            );
            double hitY = target.getBodyY(0.6D);
            world.spawnParticles(ModParticles.VALII_PINK_PETAL, target.getX(), hitY, target.getZ(), 2, 0.20D, 0.20D, 0.20D, 0.03D);
            world.spawnParticles(ModParticles.VALII_WHITE_FLOWER, target.getX(), hitY, target.getZ(), 1, 0.18D, 0.18D, 0.18D, 0.03D);
        }
        return hit;
    }

    private void tickFollowMode(ServerWorld world) {
        UUID targetId = this.getFollowedUuid();
        MinecraftServer server = world.getServer();
        ServerPlayerEntity followed = (targetId != null && server != null)
                ? server.getPlayerManager().getPlayer(targetId)
                : null;

        if (followed == null || !followed.isAlive() || followed.isSpectator()) {
            tickHoverMode(world);
            return;
        }

        ServerWorld targetWorld = followed.getServerWorld();
        BeeFollowHelper.tickBeeFollow(world, this, followed, this.beeFollowState, 1.45D, moved -> {
            if (moved instanceof ValiiUwuEntity mv && mv.isUniqueWorldCompanion()) {
                ValiiUwuManager.updateTrackedLocation(targetWorld, mv);
            }
        });
    }

    private void tickWanderMode(ServerWorld world) {
        if (this.anchorPos == null) {
            this.anchorPos = this.getPos();
            this.anchorYaw = this.getYaw();
        }

        if (this.squaredDistanceTo(this.anchorPos) > 32.0D * 32.0D) {
            this.setVelocity(Vec3d.ZERO);
            this.refreshPositionAfterTeleport(this.anchorPos.x, this.anchorPos.y, this.anchorPos.z);
            this.wanderTarget = null;
            this.wanderWaitTicks = 20;
            this.wanderFlightTicks = 0;
            return;
        }

        if (this.wanderWaitTicks > 0) {
            this.wanderWaitTicks--;
            double phase = (this.age + (this.getId() * 19)) * 0.11D;
            Vec3d curVel = this.getVelocity();
            this.setVelocity(curVel.x * 0.78D, Math.sin(phase) * 0.012D, curVel.z * 0.78D);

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
        if (dist <= 0.55D
                || this.wanderFlightTicks > 100
                || (this.horizontalCollision && this.wanderFlightTicks > 20)) {
            this.wanderTarget = null;
            this.wanderWaitTicks = 30 + this.random.nextInt(55);
            return;
        }

        double speed = MathHelper.clamp(dist * 0.14D, 0.08D, 0.36D);
        Vec3d desiredVel = delta.normalize().multiply(speed);
        if (this.horizontalCollision) {
            desiredVel = new Vec3d(desiredVel.x, Math.max(desiredVel.y, 0.12D), desiredVel.z);
        }
        this.setVelocity(this.getVelocity().lerp(desiredVel, 0.18D));

        Vec3d vel = this.getVelocity();
        if (vel.horizontalLengthSquared() > 0.0016D) {
            float travelYaw = (float) (MathHelper.atan2(vel.z, vel.x) * (180.0D / Math.PI)) - 90.0F;
            float nextYaw = stepYaw(this.getYaw(), travelYaw, 15.0F);
            applyLookRotation(nextYaw, 0.0F);
        }
    }

    private Vec3d pickWanderPoint(ServerWorld world, Vec3d anchor) {
        int startY = MathHelper.floor(anchor.y + 2.0D);
        for (int attempt = 0; attempt < 10; attempt++) {
            double angle = this.random.nextDouble() * MathHelper.TAU;
            double radius = 2.2D + this.random.nextDouble() * 6.3D;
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
                    ? groundY + 1.0D + this.random.nextDouble() * 1.3D
                    : anchor.y + (-0.8D + this.random.nextDouble() * 2.4D);

            BlockPos airPos = BlockPos.ofFloored(wx, wy, wz);
            if (BeeFollowHelper.isFreeAirSpot(world, wx, wy, wz) && world.getFluidState(airPos).isEmpty()) {
                return new Vec3d(wx, wy, wz);
            }
        }
        return anchor.add(0.0D, 0.3D, 0.0D);
    }

    private void tickHoverMode(ServerWorld world) {
        if (this.anchorPos == null) {
            this.anchorPos = this.getPos();
            this.anchorYaw = this.getYaw();
        }

        double distSq = this.squaredDistanceTo(this.anchorPos);
        if (distSq > 32.0D * 32.0D) {
            this.setVelocity(Vec3d.ZERO);
            this.refreshPositionAfterTeleport(this.anchorPos.x, this.anchorPos.y, this.anchorPos.z);
        } else if (distSq > 0.06D) {
            double dist = Math.sqrt(distSq);
            double speed = MathHelper.clamp(dist * 0.16D, 0.05D, 0.44D);
            Vec3d desired = this.anchorPos.subtract(this.getPos()).normalize().multiply(speed);
            if (this.horizontalCollision) {
                desired = new Vec3d(desired.x, Math.max(desired.y, 0.14D), desired.z);
            }
            this.setVelocity(this.getVelocity().lerp(desired, 0.20D));
        } else {
            this.setVelocity(Vec3d.ZERO);
        }

        if (distSq > 2.25D && this.getVelocity().horizontalLengthSquared() > 0.002D) {
            Vec3d vel = this.getVelocity();
            float travelYaw = (float) (MathHelper.atan2(vel.z, vel.x) * (180.0D / Math.PI)) - 90.0F;
            float nextYaw = stepYaw(this.getYaw(), travelYaw, 16.0F);
            applyLookRotation(nextYaw, 0.0F);
            return;
        }

        PlayerEntity nearest = findNearestVisiblePlayer(world, 20.0D);
        if (nearest != null) {
            faceTargetSmoothly(nearest, 18.0F);
        } else {
            float yaw = stepYaw(this.getYaw(), this.anchorYaw, 8.0F);
            applyLookRotation(yaw, 0.0F);
        }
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

    private void faceTargetSmoothly(LivingEntity target, float maxStepDeg) {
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
        if (this.getWorld().isClient()) {
            spawnFloralParticles();
        }
    }

    private void spawnFloralParticles() {
        World world = this.getWorld();
        if (!world.isPlayerInRange(this.getX(), this.getY(), this.getZ(), 28.0D)) {
            return;
        }
        if (this.isSpinning()) {
            if ((this.age % 5) == 0) {
                double angle = (this.age * 0.55D) + this.getId();
                double radius = 0.34D + this.random.nextDouble() * 0.10D;
                double py = this.getY() + 0.22D + this.random.nextDouble() * 0.28D;
                SimpleParticleType particleType = ((this.age / 5) % 2 == 0)
                        ? ModParticles.VALII_PINK_PETAL
                        : ModParticles.VALII_WHITE_FLOWER;

                double px = this.getX() + Math.cos(angle) * radius;
                double pz = this.getZ() + Math.sin(angle) * radius;
                world.addParticle(
                        particleType,
                        px, py, pz,
                        -Math.sin(angle) * 0.020D, 0.012D, Math.cos(angle) * 0.020D
                );
            }
            return;
        }

        if (((this.age + this.getId()) % 18) == 0) {
            SimpleParticleType particleType = (this.random.nextFloat() < 0.65F)
                    ? ModParticles.VALII_PINK_PETAL
                    : ModParticles.VALII_WHITE_FLOWER;
            double angle = this.random.nextDouble() * MathHelper.TAU;
            double radius = 0.24D + this.random.nextDouble() * 0.14D;
            double ox = Math.cos(angle) * radius;
            double oy = 0.16D + this.random.nextDouble() * 0.34D;
            double oz = Math.sin(angle) * radius;
            double vx = (this.random.nextDouble() - 0.5D) * 0.012D;
            double vy = -0.008D + (this.random.nextDouble() * 0.010D);
            double vz = (this.random.nextDouble() - 0.5D) * 0.012D;
            world.addParticle(particleType, this.getX() + ox, this.getY() + oy, this.getZ() + oz, vx, vy, vz);
        }
    }

    @Override
    public void travel(Vec3d movementInput) {
        if (this.isLogicalSideForUpdatingMovement()) {
            this.move(MovementType.SELF, this.getVelocity());
            this.setVelocity(this.getVelocity().multiply(0.90D));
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
        if (ActiveBossTracker.isPlayerProtectedByBossCinematic(world, this.getBlockPos())
                || LobbyTowerManager.isProtected(world, this.getBlockPos())
                || DrafteaCasinoManager.isProtectedBlock(world, this.getBlockPos())) {
            return false;
        }
        if (source.getAttacker() instanceof PlayerEntity player && !player.isCreative()) {
            return false;
        }
        boolean damaged = super.damage(world, source, amount);
        if (damaged) {
            this.ticksSinceLastHit = 0;
        }
        return damaged;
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
            DungeonProgressionState.recordEntityDiscoveredForPlayer(serverPlayer, "entity_valii_uwu");
            if (StoryDialogueManager.shouldRunStoryOrBlockMenu(serverPlayer, this, "valii_uwu", "Valii Uwu")) {
                return ActionResult.SUCCESS;
            }
            this.getWorld().playSound(
                    null,
                    this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                    SoundCategory.NEUTRAL,
                    0.55F,
                    1.35F
            );
            boolean followingViewer = this.getMode() == MODE_FOLLOW
                    && serverPlayer.getUuid().equals(this.getFollowedUuid());
            int allyLevel = pruebano1.modid.world.AllyProgressionManager.getAllyLevel(serverPlayer.getServer(), "valii_uwu");
            long cooldownSec = pruebano1.modid.world.AllyProgressionManager.getRescueCooldownTicksRemainingForPlayer(
                    serverPlayer.getServer(), serverPlayer.getUuid(), "valii_uwu") / 20L;
            long aidCooldownSec = pruebano1.modid.world.AllyProgressionManager.getAidCooldownSecondsRemaining(
                    serverPlayer.getServer(), serverPlayer.getUuid(), "valii_uwu");
            ServerPlayNetworking.send(serverPlayer, new ValiiUwuOpenMenuPayload(
                    this.getId(),
                    this.getMode(),
                    followingViewer,
                    this.getFollowedName(),
                    this.getHealth(),
                    this.getMaxHealth(),
                    allyLevel,
                    cooldownSec,
                    aidCooldownSec
            ));
        }
        return ActionResult.SUCCESS;
    }

    public static void handleAction(ServerPlayerEntity player, ValiiUwuActionPayload payload) {
        ServerWorld world = player.getServerWorld();
        Entity target = world.getEntityById(payload.entityId());
        if (!(target instanceof ValiiUwuEntity valii) || !valii.isAlive()) {
            return;
        }
        if (player.squaredDistanceTo(valii) > 12.0D * 12.0D) {
            return;
        }
        if (StoryDialogueManager.isPlayerInStoryBox(player)) {
            return;
        }

        switch (payload.action()) {
            case ValiiUwuActionPayload.ACTION_FOLLOW -> {
                valii.startFollowing(player);
                if (valii.isUniqueWorldCompanion()) {
                    ValiiUwuManager.updateTrackedLocation(world, valii);
                }
                valii.triggerHappyUwu();
                world.playSound(
                        null, valii.getX(), valii.getY(), valii.getZ(),
                        SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                        SoundCategory.NEUTRAL,
                        0.55F,
                        1.45F
                );
                player.sendMessage(
                        Text.literal("Valii Uwu ahora te está siguiendo.").formatted(Formatting.LIGHT_PURPLE),
                        true
                );
            }
            case ValiiUwuActionPayload.ACTION_STAY -> {
                valii.stayHere();
                if (valii.isUniqueWorldCompanion()) {
                    ValiiUwuManager.updateTrackedLocation(world, valii);
                }
                world.playSound(
                        null, valii.getX(), valii.getY(), valii.getZ(),
                        SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                        SoundCategory.NEUTRAL,
                        0.50F,
                        1.10F
                );
                player.sendMessage(
                        Text.literal("Valii Uwu esperará aquí.").formatted(Formatting.YELLOW),
                        true
                );
            }
            case ValiiUwuActionPayload.ACTION_WANDER -> {
                valii.startWandering();
                if (valii.isUniqueWorldCompanion()) {
                    ValiiUwuManager.updateTrackedLocation(world, valii);
                }
                world.playSound(
                        null, valii.getX(), valii.getY(), valii.getZ(),
                        SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                        SoundCategory.NEUTRAL,
                        0.55F,
                        1.25F
                );
                player.sendMessage(
                        Text.literal("Valii Uwu paseará por el área.").formatted(Formatting.GREEN),
                        true
                );
            }
            case ValiiUwuActionPayload.ACTION_RETURN_LOBBY -> {
                if (ValiiUwuManager.returnToLobby(valii, player.getServer())) {
                    player.sendMessage(
                            Text.literal("Valii Uwu regresó a la azotea del Lobby.").formatted(Formatting.LIGHT_PURPLE),
                            true
                    );
                }
            }
            case ValiiUwuActionPayload.ACTION_TALK -> {
                StoryDialogueManager.playProgressiveNpcChatFromMenu(player, valii, "valii_uwu");
            }
            case ValiiUwuActionPayload.ACTION_START_TOPIC -> {
                pruebano1.modid.world.NpcDialogueScripts.playTopicDialogue(player, valii, "valii_uwu", payload.topicId());
            }
            case ValiiUwuActionPayload.ACTION_UPGRADE_LEVEL -> {
                pruebano1.modid.world.AllyProgressionManager.tryUpgradeAllyByMenu(player, valii, "valii_uwu", "Valii Uwu");
            }
            case ValiiUwuActionPayload.ACTION_RECOVER_LOOT -> {
                pruebano1.modid.world.AllyProgressionManager.tryManualRecoverLostLoot(player, valii, "valii_uwu", "Valii Uwu");
            }
            case ValiiUwuActionPayload.ACTION_FAIRY_BLESSING -> {
                pruebano1.modid.world.NpcDialogueScripts.executeNpcAid(player, valii, "valii_uwu");
            }
            default -> {
            }
        }
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_ALLAY_HURT;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_ALLAY_DEATH;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("ValiiMode", this.getMode());
        nbt.putBoolean("HoverInitialized", this.hoverInitialized);
        nbt.putBoolean("UniqueWorldValii", this.uniqueWorldCompanion);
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
        this.setMode(nbt.getInt("ValiiMode"));
        this.hoverInitialized = nbt.getBoolean("HoverInitialized");
        this.uniqueWorldCompanion = nbt.getBoolean("UniqueWorldValii");
        if (nbt.containsUuid("FollowedUuid")) {
            this.dataTracker.set(FOLLOWED_UUID, Optional.of(nbt.getUuid("FollowedUuid")));
            this.dataTracker.set(FOLLOWED_NAME, nbt.getString("FollowedName"));
        } else {
            this.dataTracker.set(FOLLOWED_UUID, Optional.empty());
            this.dataTracker.set(FOLLOWED_NAME, "");
        }
        if (nbt.contains("HasAnchorPos") && nbt.getBoolean("HasAnchorPos")) {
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
        controllers.add(new AnimationController<>(this, "body_controller", 4, state -> {
            if (this.isSpinning()) {
                return state.setAndContinue(PLAY_SPIN_LIMBS);
            }
            if (this.getMode() == MODE_FOLLOW || this.getVelocity().horizontalLengthSquared() > 0.0025D) {
                return state.setAndContinue(FLOAT_FOLLOW);
            }
            return state.setAndContinue(FLOAT_IDLE);
        }).triggerableAnim("attack", FAIRY_ATTACK));

        controllers.add(new AnimationController<>(this, "spin_controller", 0, state ->
                state.setAndContinue(this.isSpinning() ? PLAY_SPIN_360 : SPIN_REST)
        ));

        controllers.add(new AnimationController<>(this, "face_controller", 0, state ->
                switch (this.getFaceState()) {
                    case FACE_BLINK_RL -> state.setAndContinue(BLINK_RL);
                    case FACE_BLINK_LR -> state.setAndContinue(BLINK_LR);
                    case FACE_UWU -> state.setAndContinue(UWU_EXPR);
                    default -> state.setAndContinue(FACE_NORMAL_ANIM);
                }
        ));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
