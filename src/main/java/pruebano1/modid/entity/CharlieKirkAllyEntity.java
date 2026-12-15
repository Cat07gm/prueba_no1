package pruebano1.modid.entity;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.mob.PhantomEntity;
import net.minecraft.entity.mob.ShulkerEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.passive.AllayEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModSounds;
import pruebano1.modid.network.CompanionMenuPayload;
import pruebano1.modid.world.DrafteaCasinoManager;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.StoryDialogueManager;
import pruebano1.modid.world.StoryNpcManager;
import pruebano1.modid.world.StoryProgressionState;
import pruebano1.modid.world.StoryProgressionState.StoryStep;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class CharlieKirkAllyEntity extends PathAwareEntity implements GeoEntity {

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");

    private static final TrackedData<Integer> MODE = DataTracker.registerData(
            CharlieKirkAllyEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Optional<UUID>> FOLLOWED_UUID = DataTracker.registerData(
            CharlieKirkAllyEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID
    );
    private static final TrackedData<String> FOLLOWED_NAME = DataTracker.registerData(
            CharlieKirkAllyEntity.class, TrackedDataHandlerRegistry.STRING
    );
    private static final TrackedData<Boolean> MOVING = DataTracker.registerData(
            CharlieKirkAllyEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    @Nullable
    private Vec3d anchorPos = null;
    private float anchorYaw = 0.0F;
    @Nullable
    private Vec3d wanderTarget = null;
    private int wanderCooldown = 40;
    private int attackCooldown = 0;
    private boolean uniqueWorldCompanion = false;

    public CharlieKirkAllyEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
        this.setPersistent();
    }

    public static DefaultAttributeContainer.Builder createCharlieAllyAttributes() {
        return PathAwareEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, 160.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.30D)
                .add(EntityAttributes.ARMOR, 12.0D)
                .add(EntityAttributes.ARMOR_TOUGHNESS, 4.0D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.70D)
                .add(EntityAttributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(MODE, ValiiUwuEntity.MODE_STAY);
        builder.add(FOLLOWED_UUID, Optional.empty());
        builder.add(FOLLOWED_NAME, "");
        builder.add(MOVING, false);
    }

    @Override
    protected void initGoals() {
    }

    public static boolean isFriendlyTarget(@Nullable Entity entity) {
        if (entity == null) {
            return true;
        }
        return entity instanceof PlayerEntity
                || entity instanceof VillagerEntity
                || entity instanceof IronGolemEntity
                || entity instanceof PibbleEntity
                || entity instanceof ValiiUwuEntity
                || entity instanceof RoqueEntity
                || entity instanceof ZioxEntity
                || entity instanceof ChurrumaisEntity
                || entity instanceof CharlieKirkAllyEntity
                || entity instanceof AmloAllyEntity
                || entity instanceof ChapitoEntity
                || entity instanceof WhiteHousePrisonerEntity
                || entity instanceof MaduroEntity
                || entity instanceof TonyCasinoNpcEntity
                || entity instanceof LonTerryMaskShrineEntity
                || (entity instanceof TameableEntity tame && tame.isTamed())
                || entity instanceof AllayEntity;
    }

    public static boolean isValidHostileTarget(@Nullable LivingEntity e) {
        if (e == null || !e.isAlive() || e.isInvulnerable() || isFriendlyTarget(e)) {
            return false;
        }
        if (e instanceof AntiLonTerryEntity anti
                && (anti.isInAnyCinematic() || anti.isIntroFrozen() || anti.isVanished() || anti.isDungeonSuspended())) {
            return false;
        }
        if (e instanceof DamaDelAbismoEntity dama && (dama.isDormant() || dama.isInAnyCinematic())) {
            return false;
        }
        if (e instanceof CharlieKirkEntity ck && (ck.isWaitingForPlayer() || ck.isInAnyCinematic())) {
            return false;
        }
        if (e instanceof JefriPensteinEntity jp && jp.isInAnyCinematic()) {
            return false;
        }
        if (e instanceof JoseTorresEntity jt && jt.isInAnyCinematic()) {
            return false;
        }
        if (e instanceof AmloEntity amlo && amlo.isInSpawnCinematic()) {
            return false;
        }
        return e instanceof HostileEntity
                || e instanceof SlimeEntity
                || e instanceof PhantomEntity
                || e instanceof ShulkerEntity;
    }

    public int getMode() {
        return this.dataTracker.get(MODE);
    }

    public void setMode(int mode) {
        this.dataTracker.set(MODE, MathHelper.clamp(mode, ValiiUwuEntity.MODE_STAY, ValiiUwuEntity.MODE_WANDER));
    }

    @Nullable
    public UUID getFollowedUuid() {
        return this.dataTracker.get(FOLLOWED_UUID).orElse(null);
    }

    public String getFollowedName() {
        return this.dataTracker.get(FOLLOWED_NAME);
    }

    public boolean isUniqueWorldCompanion() {
        return uniqueWorldCompanion;
    }

    public void setUniqueWorldCompanion(boolean uniqueWorldCompanion) {
        this.uniqueWorldCompanion = uniqueWorldCompanion;
    }

    public void anchorAt(Vec3d pos, float yaw, int mode) {
        this.anchorPos = pos;
        this.anchorYaw = yaw;
        this.setMode(mode);
        if (mode != ValiiUwuEntity.MODE_FOLLOW) {
            this.dataTracker.set(FOLLOWED_UUID, Optional.empty());
            this.dataTracker.set(FOLLOWED_NAME, "");
        }
        this.wanderTarget = null;
        this.getNavigation().stop();
        this.setVelocity(Vec3d.ZERO);
        this.refreshPositionAndAngles(pos.x, pos.y, pos.z, yaw, 0.0F);
        this.setBodyYaw(yaw);
        this.prevBodyYaw = yaw;
        this.setHeadYaw(yaw);
        this.prevHeadYaw = yaw;
        this.setPersistent();
    }

    public void startFollowing(ServerPlayerEntity player) {
        this.setMode(ValiiUwuEntity.MODE_FOLLOW);
        this.dataTracker.set(FOLLOWED_UUID, Optional.of(player.getUuid()));
        this.dataTracker.set(FOLLOWED_NAME, player.getName().getString());
        this.anchorPos = null;
        this.wanderTarget = null;
        this.setPersistent();
    }

    public void stayHere() {
        this.anchorPos = this.getPos();
        this.anchorYaw = this.getYaw();
        this.setMode(ValiiUwuEntity.MODE_STAY);
        this.dataTracker.set(FOLLOWED_UUID, Optional.empty());
        this.dataTracker.set(FOLLOWED_NAME, "");
        this.wanderTarget = null;
        this.getNavigation().stop();
    }

    public void startWandering() {
        this.anchorPos = this.getPos();
        this.anchorYaw = this.getYaw();
        this.setMode(ValiiUwuEntity.MODE_WANDER);
        this.dataTracker.set(FOLLOWED_UUID, Optional.empty());
        this.dataTracker.set(FOLLOWED_NAME, "");
        this.wanderTarget = null;
        this.wanderCooldown = 10;
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        if (this.attackCooldown > 0) {
            this.attackCooldown--;
        }

        if (this.age % 30 == 0 && this.getHealth() < this.getMaxHealth()) {
            this.heal(1.5F);
        }

        int mode = this.getMode();
        if (StoryNpcManager.isHeldInScene(this.getUuid(), world)) {
            this.getNavigation().stop();
            this.setTarget(null);
            this.setVelocity(Vec3d.ZERO);
            PlayerEntity nearest = world.getClosestPlayer(this, 16.0D);
            if (nearest != null && !nearest.isSpectator()) {
                this.getLookControl().lookAt(nearest, 28.0F, 28.0F);
            }
            this.dataTracker.set(MOVING, false);
            return;
        }
        ServerPlayerEntity followed = resolveFollowedPlayer(world);
        LivingEntity hostile = findCombatTarget(world, followed);

        if (hostile != null) {
            this.getLookControl().lookAt(hostile, 40.0F, 40.0F);
            double distSq = this.squaredDistanceTo(hostile);
            if (distSq > 15.0D * 15.0D) {
                if ((this.age + this.getId()) % 5 == 0 || this.getNavigation().isIdle()) {
                    this.getNavigation().startMovingTo(hostile, 1.12D);
                }
            } else {
                this.getNavigation().stop();
            }
            if (this.attackCooldown <= 0 && this.canSee(hostile)) {
                fireRangedBullet(world, hostile);
                this.attackCooldown = 18;
            }
        } else if (mode == ValiiUwuEntity.MODE_FOLLOW) {
            tickFollowMovement(world, followed);
        } else if (mode == ValiiUwuEntity.MODE_WANDER) {
            tickWanderMovement(world);
        } else {
            tickStayMovement(world);
        }

        boolean moving = this.getVelocity().horizontalLengthSquared() > 0.002D || !this.getNavigation().isIdle();
        this.dataTracker.set(MOVING, moving);
    }

    @Nullable
    private ServerPlayerEntity resolveFollowedPlayer(ServerWorld world) {
        UUID id = this.getFollowedUuid();
        MinecraftServer server = world.getServer();
        if (id == null || server == null) {
            return null;
        }
        ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
        if (p == null || !p.isAlive() || p.isSpectator()) {
            return null;
        }
        return p;
    }

    @Nullable
    private UUID cachedScanTargetUuid = null;

    @Nullable
    private LivingEntity findCombatTarget(ServerWorld world, @Nullable ServerPlayerEntity followed) {
        boolean inEnd = world.getRegistryKey() == World.END;
        double attackerRangeSq = inEnd ? (42.0D * 42.0D) : (28.0D * 28.0D);
        if (followed != null && followed.getServerWorld() == world) {
            LivingEntity attacker = followed.getAttacker();
            if (isValidHostileTarget(attacker) && this.squaredDistanceTo(attacker) <= attackerRangeSq) {
                this.cachedScanTargetUuid = attacker.getUuid();
                return attacker;
            }
        }
        LivingEntity selfAttacker = this.getAttacker();
        if (isValidHostileTarget(selfAttacker) && this.squaredDistanceTo(selfAttacker) <= attackerRangeSq) {
            this.cachedScanTargetUuid = selfAttacker.getUuid();
            return selfAttacker;
        }
        if ((this.age + this.getId()) % 10 != 0) {
            if (this.cachedScanTargetUuid != null) {
                Entity existing = world.getEntity(this.cachedScanTargetUuid);
                if (existing instanceof LivingEntity living
                        && isValidHostileTarget(living)
                        && this.squaredDistanceTo(living) <= attackerRangeSq) {
                    return living;
                }
                this.cachedScanTargetUuid = null;
            }
            return null;
        }
        double scanHoriz = inEnd ? 38.0D : 22.0D;
        double scanVert = inEnd ? 22.0D : 10.0D;
        Box box = this.getBoundingBox().expand(scanHoriz, scanVert, scanHoriz);
        List<LivingEntity> nearby = world.getEntitiesByClass(LivingEntity.class, box, CharlieKirkAllyEntity::isValidHostileTarget);
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity e : nearby) {
            double d = this.squaredDistanceTo(e);
            if (d < bestDist && this.canSee(e)) {
                bestDist = d;
                best = e;
            }
        }
        this.cachedScanTargetUuid = best != null ? best.getUuid() : null;
        return best;
    }

    private void fireRangedBullet(ServerWorld world, LivingEntity target) {
        this.triggerAnim("actionController", "attack");
        Vec3d start = this.getEyePos().add(0.0D, -0.15D, 0.0D);
        Vec3d aim = target.getBodyY(0.5D) > target.getY()
                ? new Vec3d(target.getX(), target.getBodyY(0.5D), target.getZ())
                : target.getPos();
        Vec3d dir = aim.subtract(start).normalize();

        GuardBulletProjectileEntity bullet = new GuardBulletProjectileEntity(world, this, 9.5F);
        bullet.setPosition(start.x + dir.x * 0.6D, start.y + dir.y * 0.6D, start.z + dir.z * 0.6D);
        bullet.setVelocity(dir.x, dir.y, dir.z, 1.85F, 1.5F);
        world.spawnEntity(bullet);

        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                ModSounds.GUARD_RIFLE_SHOT, SoundCategory.NEUTRAL, 0.75F, 1.04F);
        world.spawnParticles(ParticleTypes.SMOKE, start.x, start.y, start.z, 2, 0.05D, 0.05D, 0.05D, 0.01D);
    }

    private void tickFollowMovement(ServerWorld world, @Nullable ServerPlayerEntity followed) {
        if (followed == null) {
            this.getNavigation().stop();
            return;
        }
        if (followed.getServerWorld() != world) {
            ServerWorld targetWorld = followed.getServerWorld();
            BlockPos safe = findSafeSpotNear(targetWorld, followed.getBlockPos());
            Vec3d dest = safe != null
                    ? new Vec3d(safe.getX() + 0.5D, safe.getY(), safe.getZ() + 0.5D)
                    : followed.getPos();
            targetWorld.getChunk(MathHelper.floor(dest.x) >> 4, MathHelper.floor(dest.z) >> 4);
            UUID uuid = this.getUuid();
            this.getNavigation().stop();
            this.teleport(targetWorld, dest.x, dest.y, dest.z, Set.of(), followed.getYaw(), 0.0F, false);
            Entity moved = targetWorld.getEntity(uuid);
            CharlieKirkAllyEntity live = (moved instanceof CharlieKirkAllyEntity movedAlly && movedAlly.isAlive()) ? movedAlly : this;
            live.setVelocity(Vec3d.ZERO);
            live.fallDistance = 0.0F;
            StoryNpcManager.recordCharlieFollowTrack(live, followed.getUuid());
            return;
        }
        double distSq = this.squaredDistanceTo(followed);
        if (distSq > 26.0D * 26.0D) {
            BlockPos safe = findSafeSpotNear(world, followed.getBlockPos());
            if (safe != null) {
                this.getNavigation().stop();
                this.refreshPositionAfterTeleport(safe.getX() + 0.5D, safe.getY(), safe.getZ() + 0.5D);
                this.setVelocity(Vec3d.ZERO);
            }
        } else if (distSq > 4.5D * 4.5D) {
            if ((this.age + this.getId()) % 5 == 0 || this.getNavigation().isIdle()) {
                this.getNavigation().startMovingTo(followed, 1.15D);
            }
        } else {
            this.getNavigation().stop();
            this.getLookControl().lookAt(followed, 25.0F, 25.0F);
        }
    }

    private void tickWanderMovement(ServerWorld world) {
        if (this.anchorPos == null) {
            this.anchorPos = this.getPos();
        }
        if (this.wanderCooldown > 0) {
            this.wanderCooldown--;
        }
        if (this.wanderTarget == null || this.wanderCooldown <= 0 || this.squaredDistanceTo(this.wanderTarget) < 2.25D) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double rad = 2.5D + this.random.nextDouble() * 5.5D;
            BlockPos candidate = BlockPos.ofFloored(this.anchorPos.x + Math.cos(angle) * rad, this.anchorPos.y + 1.0D, this.anchorPos.z + Math.sin(angle) * rad);
            BlockPos safe = findSafeSpotNear(world, candidate);
            if (safe != null) {
                this.wanderTarget = Vec3d.ofBottomCenter(safe);
                this.getNavigation().startMovingTo(this.wanderTarget.x, this.wanderTarget.y, this.wanderTarget.z, 0.85D);
            }
            this.wanderCooldown = 60 + this.random.nextInt(60);
        }
    }

    private void tickStayMovement(ServerWorld world) {
        if (this.anchorPos == null) {
            this.anchorPos = this.getPos();
        }
        double distSq = this.squaredDistanceTo(this.anchorPos);
        if (distSq > 12.0D * 12.0D) {
            this.getNavigation().stop();
            this.refreshPositionAfterTeleport(this.anchorPos.x, this.anchorPos.y, this.anchorPos.z);
        } else if (distSq > 1.8D * 1.8D) {
            if ((this.age + this.getId()) % 5 == 0 || this.getNavigation().isIdle()) {
                this.getNavigation().startMovingTo(this.anchorPos.x, this.anchorPos.y, this.anchorPos.z, 0.95D);
            }
        } else {
            this.getNavigation().stop();
        }
        PlayerEntity nearest = world.getClosestPlayer(this, 10.0D);
        if (nearest != null && !nearest.isSpectator()) {
            this.getLookControl().lookAt(nearest, 26.0F, 26.0F);
        }
    }

    @Nullable
    public static BlockPos findSafeSpotNear(ServerWorld world, BlockPos center) {
        for (int dy = 2; dy >= -3; dy--) {
            for (int r = 0; r <= 3; r++) {
                int[][] offsets = r == 0 ? new int[][]{{0, 0}} : new int[][]{{r, 0}, {-r, 0}, {0, r}, {0, -r}};
                for (int[] off : offsets) {
                    BlockPos pos = center.add(off[0], dy, off[1]);
                    if (world.isChunkLoaded(pos)
                            && world.getBlockState(pos.down()).isSolidBlock(world, pos.down())
                            && world.getBlockState(pos).getCollisionShape(world, pos).isEmpty()
                            && world.getBlockState(pos.up()).getCollisionShape(world, pos.up()).isEmpty()) {
                        return pos;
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
        if (this.getWorld().isClient()) {
            return ActionResult.SUCCESS;
        }
        if (player instanceof ServerPlayerEntity serverPlayer) {
            DungeonProgressionState.recordEntityDiscoveredForPlayer(serverPlayer, "entity_charlie_kirk_ally");
            if (StoryDialogueManager.shouldRunStoryOrBlockMenu(serverPlayer, this, "charlie_kirk_ally", "Charlie Kirk")) {
                return ActionResult.SUCCESS;
            }
            boolean followingViewer = this.getMode() == ValiiUwuEntity.MODE_FOLLOW
                    && serverPlayer.getUuid().equals(this.getFollowedUuid());
            int allyLevel = pruebano1.modid.world.AllyProgressionManager.getAllyLevel(serverPlayer.getServer(), "charlie_kirk_ally");
            long aidCooldownSec = pruebano1.modid.world.AllyProgressionManager.getAidCooldownSecondsRemaining(
                    serverPlayer.getServer(), serverPlayer.getUuid(), "charlie_kirk_ally"
            );
            ServerPlayNetworking.send(serverPlayer, new CompanionMenuPayload(
                    this.getId(),
                    "charlie_kirk_ally",
                    "Charlie Kirk",
                    this.getMode(),
                    followingViewer,
                    this.getFollowedName(),
                    this.getHealth(),
                    this.getMaxHealth(),
                    0x4DA6FF,
                    allyLevel,
                    aidCooldownSec
            ));
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (source.isOf(DamageTypes.OUT_OF_WORLD) || source.isOf(DamageTypes.GENERIC_KILL)) {
            return super.damage(world, source, amount);
        }
        if (DrafteaCasinoManager.isInSafeZone(world, this.getBlockPos())) {
            return false;
        }
        Entity attacker = source.getAttacker();
        if (attacker == null && source.getSource() instanceof ProjectileEntity proj) {
            attacker = proj.getOwner();
        }
        if (attacker instanceof PlayerEntity p && !p.isCreative()) {
            return false;
        }
        if (attacker != null && !(attacker instanceof PlayerEntity) && isFriendlyTarget(attacker)) {
            return false;
        }
        return super.damage(world, source, amount);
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
        nbt.putInt("AllyMode", this.getMode());
        nbt.putBoolean("UniqueWorldCompanion", this.uniqueWorldCompanion);
        nbt.putFloat("AnchorYaw", this.anchorYaw);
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
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.setMode(nbt.getInt("AllyMode"));
        this.uniqueWorldCompanion = nbt.getBoolean("UniqueWorldCompanion");
        this.anchorYaw = nbt.getFloat("AnchorYaw");
        if (nbt.containsUuid("FollowedUuid")) {
            this.dataTracker.set(FOLLOWED_UUID, Optional.of(nbt.getUuid("FollowedUuid")));
            this.dataTracker.set(FOLLOWED_NAME, nbt.getString("FollowedName"));
        }
        if (nbt.getBoolean("HasAnchorPos")) {
            this.anchorPos = new Vec3d(nbt.getDouble("AnchorX"), nbt.getDouble("AnchorY"), nbt.getDouble("AnchorZ"));
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 4, state -> {
            if (this.dataTracker.get(MOVING) || state.isMoving()) {
                return state.setAndContinue(WALK_ANIM);
            }
            return state.setAndContinue(IDLE_ANIM);
        }));
        controllers.add(new AnimationController<>(this, "actionController", 2, state -> PlayState.STOP)
                .triggerableAnim("attack", ATTACK_ANIM));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
