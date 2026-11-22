package pruebano1.modid.entity;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Jugadoras de fútbol con camisa negra, shorts negros y cabello amarrado que patrullan
 * la cancha de La Cisterna acompañando al mini-jefe. Pueden patear balones de daño cómico
 * sin generar barra de jefe ni soltar el Pergamino del Abismo.
 */
public class NinaFutbolistaEntity extends HostileEntity implements GeoEntity {

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation SWIM_ANIM = RawAnimation.begin().thenLoop("swim");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int kickCooldown = 25;

    public NinaFutbolistaEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
        this.experiencePoints = 8;
    }

    public static DefaultAttributeContainer.Builder createNinaFutbolistaAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 26.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.28D)
                .add(EntityAttributes.ATTACK_DAMAGE, 2.0D)
                .add(EntityAttributes.ARMOR, 0.0D)
                .add(EntityAttributes.FOLLOW_RANGE, 34.0D)
                .add(EntityAttributes.STEP_HEIGHT, 1.0D);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(2, new MeleeAttackGoal(this, 1.06D, false));
        this.goalSelector.add(3, new WanderAroundFarGoal(this, 0.88D));
        this.goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 22.0F));
        this.goalSelector.add(5, new LookAroundGoal(this));

        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true, BossScalingHelper::isValidCombatTarget));
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);

        boolean bossCinematic = ActiveBossTracker.hasServerBoss(
                world, DamaDelAbismoEntity.class, this.getBlockPos(), 260.0D, DamaDelAbismoEntity::isInAnyCinematic
        );
        if (bossCinematic) {
            this.getNavigation().stop();
            this.setVelocity(Vec3d.ZERO);
            return;
        }

        LivingEntity target = this.getTarget();
        if (target == null || !BossScalingHelper.isValidCombatPlayer(target)) {
            this.setTarget(null);
            PlayerEntity nearest = BossScalingHelper.findClosestValidPlayer(world, this, 34.0D);
            if (nearest != null) {
                this.setTarget(nearest);
                target = nearest;
            } else {
                target = null;
            }
        }

        if (target == null || !target.isAlive()) {
            return;
        }

        if (this.kickCooldown > 0) {
            this.kickCooldown--;
        }

        double distSq = this.squaredDistanceTo(target);
        if (this.kickCooldown <= 0 && distSq >= 5.5D * 5.5D && distSq <= 24.0D * 24.0D && this.canSee(target)) {
            kickSoccerBall(world, target);
            this.kickCooldown = 42;
        }
    }

    private void kickSoccerBall(ServerWorld world, LivingEntity target) {
        SoccerBallProjectileEntity ball = new SoccerBallProjectileEntity(world, this);
        double dx = target.getX() - this.getX();
        double dy = target.getBodyY(0.5D) - (this.getY() + 0.6D);
        double dz = target.getZ() - this.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);
        ball.setPosition(this.getX(), this.getY() + 0.6D, this.getZ());
        ball.setVelocity(dx, dy + horiz * 0.14D, dz, 1.32F, 4.0F);
        world.spawnEntity(ball);

        this.triggerAnim("controller", "attack");
        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, SoundCategory.HOSTILE, 0.85F, 1.35F);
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
                || attacker instanceof NinaFubolitaEntity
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
        if (this.getWorld() instanceof ServerWorld serverWorld && serverWorld.random.nextInt(4) == 0) {
            this.dropStack(serverWorld, new ItemStack(ModItem.SOCCER_BALL, 1));
        }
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
        this.playSound(SoundEvents.ENTITY_ZOMBIE_STEP, 0.15F, 1.38F);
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
