package pruebano1.modid.entity;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;
import pruebano1.modid.world.CisternaPiece;
import pruebano1.modid.world.CisternaStructure;
import pruebano1.modid.world.CisternaWorldState;
import pruebano1.modid.world.DungeonProgressionState;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

public class NinaFubolitaEntity extends HostileEntity implements GeoEntity {

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation SWIM_ANIM = RawAnimation.begin().thenLoop("swim");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");

    private static final TrackedData<Boolean> IN_COMBAT = DataTracker.registerData(
            NinaFubolitaEntity.class,
            TrackedDataHandlerRegistry.BOOLEAN
    );

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossBar bossBar = new ServerBossBar(
            Text.translatable("entity.prueba_no1.nina_fubolita"),
            BossBar.Color.GREEN,
            BossBar.Style.PROGRESS
    );

    private int kickCooldown = 20;
    private int scaledExtraPlayers = 0;

    public NinaFubolitaEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
        this.setPersistent();
        this.experiencePoints = 35;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(IN_COMBAT, false);
    }

    public boolean isInCombat() {
        return this.dataTracker.get(IN_COMBAT);
    }

    public boolean shouldPlayBossMusic() {
        return this.isAlive() && this.dataTracker.get(IN_COMBAT);
    }

    public static DefaultAttributeContainer.Builder createNinaFubolitaAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 450.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.27D)
                .add(EntityAttributes.ATTACK_DAMAGE, 11.0D)
                .add(EntityAttributes.ARMOR, 10.0D)
                .add(EntityAttributes.ARMOR_TOUGHNESS, 1.5D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.45D)
                .add(EntityAttributes.FOLLOW_RANGE, 36.0D);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(2, new MeleeAttackGoal(this, 1.05D, false));
        this.goalSelector.add(3, new WanderAroundFarGoal(this, 0.85D));
        this.goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 24.0F));
        this.goalSelector.add(5, new LookAroundGoal(this));

        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true, BossScalingHelper::isValidCombatTarget));
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        if (this.age % 20 == 0) {
            this.scaledExtraPlayers = BossScalingHelper.updateBossScaling(world, this, 44.0D);
        }
        this.bossBar.setPercent(Math.max(0.0F, this.getHealth() / this.getMaxHealth()));

        LivingEntity target = this.getTarget();
        if (target == null || !BossScalingHelper.isValidCombatPlayer(target)) {
            this.setTarget(null);
            PlayerEntity nearest = BossScalingHelper.findClosestValidPlayer(world, this, 36.0D);
            if (nearest != null) {
                this.setTarget(nearest);
                target = nearest;
            } else {
                target = null;
            }
        }

        boolean inCombat = target != null && target.isAlive() && this.squaredDistanceTo(target) <= 44.0D * 44.0D;
        this.bossBar.setVisible(inCombat);
        this.dataTracker.set(IN_COMBAT, inCombat);

        if (target == null || !target.isAlive()) {
            return;
        }

        if (this.kickCooldown > 0) {
            this.kickCooldown--;
        }

        double distSq = this.squaredDistanceTo(target);
        if (this.kickCooldown <= 0 && distSq >= 6.0D && distSq <= 26.0D * 26.0D && this.canSee(target)) {
            kickSoccerBall(world, target);
            this.kickCooldown = 34;
        }
    }

    private void kickSoccerBall(ServerWorld world, LivingEntity target) {
        SoccerBallProjectileEntity ball = new SoccerBallProjectileEntity(world, this);
        double dx = target.getX() - this.getX();
        double dy = target.getBodyY(0.5D) - (this.getY() + 0.6D);
        double dz = target.getZ() - this.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);
        ball.setPosition(this.getX(), this.getY() + 0.6D, this.getZ());
        ball.setCustomDamage(10.5F * BossScalingHelper.damageMultiplierForExtraPlayers(this.scaledExtraPlayers));
        ball.setVelocity(dx, dy + horiz * 0.14D, dz, 1.35F, 4.0F);
        world.spawnEntity(ball);

        this.triggerAnim("controller", "attack");
        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, SoundCategory.HOSTILE, 0.9F, 1.3F);
    }

    @Override
    public boolean tryAttack(ServerWorld world, Entity target) {
        boolean ok = super.tryAttack(world, target);
        if (ok) {
            this.triggerAnim("controller", "attack");
        }
        return ok;
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.damage(world, source, amount);
        }
        Entity attacker = source.getAttacker();
        if (attacker == null && source.getSource() instanceof ProjectileEntity proj) {
            attacker = proj.getOwner();
        }
        if (attacker instanceof NinaFutbolistaEntity
                || attacker instanceof CisternaHoodedEntity
                || attacker instanceof BetitoEntity
                || attacker instanceof DamaDelAbismoEntity) {
            return false;
        }
        return super.damage(world, source, amount);
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            this.dropStack(serverWorld, new ItemStack(ModItem.ABYSS_SCROLL, 1));
            this.dropStack(serverWorld, new ItemStack(ModItem.SIXTOTEM, 1));
            DungeonProgressionState.recordMiniBossDefeated(serverWorld, "entity_nina_fubolita");

            ServerWorld overworld = serverWorld.getServer() != null ? serverWorld.getServer().getOverworld() : serverWorld;
            CisternaStructure.CisternaAnchor anchor = CisternaStructure.getOrResolveUniqueAnchor(serverWorld);
            if (anchor != null && overworld != null) {
                double dx = this.getX() - anchor.centerX();
                double dz = this.getZ() - anchor.centerZ();
                if (dx * dx + dz * dz <= 160.0D * 160.0D) {
                    CisternaWorldState cState = CisternaWorldState.get(overworld);
                    cState.setHatchRevealed(true);
                    CisternaPiece.placeCenterHatch(overworld, anchor.centerX(), anchor.baseY(), anchor.centerZ(), cState.isHatchOpened());

                    double cx = anchor.centerX() + 0.5D;
                    double cy = anchor.baseY() + 1.0D;
                    double cz = anchor.centerZ() + 0.5D;
                    overworld.playSound(null, cx, cy, cz, SoundEvents.BLOCK_IRON_DOOR_OPEN, SoundCategory.BLOCKS, 1.5F, 0.65F);
                    overworld.playSound(null, cx, cy, cz, SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.BLOCKS, 1.3F, 1.1F);
                    overworld.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, cx, cy + 0.2D, cz, 45, 1.4D, 0.4D, 1.4D, 0.04D);
                }
            }
        }
        this.dataTracker.set(IN_COMBAT, false);
        this.bossBar.clearPlayers();
    }

    @Override
    public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        this.bossBar.addPlayer(player);
    }

    @Override
    public void onStoppedTrackingBy(ServerPlayerEntity player) {
        super.onStoppedTrackingBy(player);
        this.bossBar.removePlayer(player);
    }

    @Override
    public void setCustomName(Text name) {
        super.setCustomName(name);
        if (name != null) {
            this.bossBar.setName(name);
        }
    }

    @Override
    public boolean cannotDespawn() {
        return true;
    }

    @Override
    protected boolean isDisallowedInPeaceful() {
        return false;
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
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.ENTITY_ZOMBIE_STEP, 0.15F, 1.35F);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 4, state -> {
            if (this.isTouchingWater()) {
                return state.setAndContinue(SWIM_ANIM);
            }
            if (state.isMoving()) {
                return state.setAndContinue(WALK_ANIM);
            }
            return state.setAndContinue(IDLE_ANIM);
        }).triggerableAnim("attack", ATTACK_ANIM));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
