package pruebano1.modid.entity;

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
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Entidad personalizada del mod. */
public class PiDidiEntity extends HostileEntity implements GeoEntity {

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");
    private static final RawAnimation SPECIAL_ANIM = RawAnimation.begin().thenPlay("special");

    // Comunicación de red
    private static final TrackedData<Boolean> IN_COMBAT = DataTracker.registerData(
            PiDidiEntity.class,
            TrackedDataHandlerRegistry.BOOLEAN
    );

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    // Barra de jefe del color de jefes menores (Amarillo)
    private final ServerBossBar bossBar = new ServerBossBar(
            Text.translatable("entity.prueba_no1.pi_didi"),
            BossBar.Color.YELLOW,
            BossBar.Style.NOTCHED_10
    );

    private int normalAttackCooldown = 30;
    private int normalAttackWindup = -1;

    private int specialCooldown = 300;
    private int specialChargeTicks = -1;
    private int scaledExtraPlayers = 0;

    public PiDidiEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
        this.setPersistent();
        this.experiencePoints = 160; // 9 niveles de experiencia
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(IN_COMBAT, false);
    }

    public boolean isInCombat() {
        return this.dataTracker.get(IN_COMBAT);
    }

    public void setInCombat(boolean inCombat) {
        this.dataTracker.set(IN_COMBAT, inCombat);
    }

    public static DefaultAttributeContainer.Builder createPiDidiAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 300.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.27D)
                .add(EntityAttributes.ATTACK_DAMAGE, 10.0D) // 5 corazones base
                .add(EntityAttributes.ARMOR, 6.0D) // 6 puntos de armadura
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.5D)
                .add(EntityAttributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(2, new WanderAroundFarGoal(this, 0.8D));
        this.goalSelector.add(3, new LookAtEntityGoal(this, PlayerEntity.class, 16.0F));
        this.goalSelector.add(4, new LookAroundGoal(this));

        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true, BossScalingHelper::isValidCombatTarget));
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);

        if (this.age % 20 == 0) {
            this.scaledExtraPlayers = BossScalingHelper.updateBossScaling(world, this, 48.0D);
        }

        // Actualizar barra de vida de jefe arriba de la pantalla
        this.bossBar.setPercent(this.getHealth() / this.getMaxHealth());

        LivingEntity target = this.getTarget();
        if (target == null || !BossScalingHelper.isValidCombatPlayer(target)) {
            this.setTarget(null);
            PlayerEntity next = BossScalingHelper.findClosestValidPlayer(world, this, 32.0D);
            if (next != null) {
                this.setTarget(next);
                target = next;
            } else {
                target = null;
            }
        }
        if (target == null || !target.isAlive()) {
            this.setInCombat(false);
            this.normalAttackWindup = -1;
            this.specialChargeTicks = -1;
            return;
        }

        this.setInCombat(true);

        this.getLookControl().lookAt(target, 30.0F, 30.0F);
        double distanceSq = this.squaredDistanceTo(target);

        // Lógica de combate y habilidades

        if (this.specialChargeTicks >= 0) {
            this.specialChargeTicks++;
            this.getNavigation().stop();

            // ticks 1 a 60: partículas verdes y sonido en el dinero_especial
            if (this.specialChargeTicks <= 60) {
                world.spawnParticles(
                        ParticleTypes.HAPPY_VILLAGER,
                        this.getX(), this.getY() + 2.5D, this.getZ(),
                        4, 0.4D, 0.4D, 0.4D, 0.05D
                );
                if (this.specialChargeTicks % 10 == 0) {
                    world.playSound(
                            null, this.getX(), this.getY(), this.getZ(),
                            SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.HOSTILE, 1.5F, 0.8F + (this.specialChargeTicks * 0.01F)
                    );
                }
            }

            // Actualización periódica
            if (this.specialChargeTicks == 68) {
                launchSpecialMoneyProjectile(world, target);
            }

            // Fin de la animación "special" (3.5s = 70 ticks)
            if (this.specialChargeTicks >= 70) {
                this.specialChargeTicks = -1;
                this.specialCooldown = 300;
            }
            return;
        }

        // Definición de bloques
        if (distanceSq > 36.0D) {
            this.getNavigation().startMovingTo(target, 1.15D);
        } else {
            this.getNavigation().stop();
        }

        // Contadores de recarga en combate
        if (this.specialCooldown > 0) {
            this.specialCooldown--;
        }
        if (this.normalAttackCooldown > 0) {
            this.normalAttackCooldown--;
        }

        // Lógica de combate y habilidades
        if (this.specialCooldown <= 0 && distanceSq <= 400.0D && this.normalAttackWindup < 0) {
            this.specialChargeTicks = 0;
            this.triggerAnim("controller", "special");
            world.playSound(
                    null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.HOSTILE, 1.6F, 1.2F
            );
            return;
        }

        if (this.normalAttackWindup >= 0) {
            this.normalAttackWindup++;

            // Actualización periódica
            if (this.normalAttackWindup == 18) {
                launchOilBottleAttack(world, target);
            }

            // Fin de la animación "attack" (1.5s = 30 ticks)
            if (this.normalAttackWindup >= 30) {
                this.normalAttackWindup = -1;
                this.normalAttackCooldown = 30;
            }
        } else if (this.normalAttackCooldown <= 0 && distanceSq <= 400.0D && this.canSee(target)) {
            // Alcance de 20 bloques o menos (20 * 20 = 400.0D)
            this.normalAttackWindup = 0;
            this.triggerAnim("controller", "attack");
        }
    }

    /** Método auxiliar del módulo. */
    private void launchOilBottleAttack(ServerWorld world, LivingEntity target) {
        world.playSound(
                null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_SPLASH_POTION_THROW, SoundCategory.HOSTILE, 1.2F, 0.9F
        );

        // Dibujar trayectoria de aceite entre Pi Didi y el jugador
        Vec3d start = this.getEyePos();
        Vec3d end = target.getBodyY(0.5D) > 0 ? new Vec3d(target.getX(), target.getBodyY(0.5D), target.getZ()) : target.getPos();
        Vec3d diff = end.subtract(start);
        int steps = 10;
        for (int i = 1; i <= steps; i++) {
            Vec3d p = start.add(diff.multiply((double) i / steps));
            world.spawnParticles(ParticleTypes.DRIPPING_HONEY, p.x, p.y, p.z, 2, 0.05D, 0.05D, 0.05D, 0.0D);
        }

        // Sección auxiliar
        float oilDmg = 10.0F * BossScalingHelper.damageMultiplierForExtraPlayers(this.scaledExtraPlayers);
        target.damage(world, this.getDamageSources().mobAttack(this), oilDmg);
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 3 * 20, 1), this);

        world.playSound(
                null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.ENTITY_SPLASH_POTION_BREAK, SoundCategory.HOSTILE, 1.2F, 1.0F
        );
        world.spawnParticles(
                ParticleTypes.SPLASH,
                target.getX(), target.getY() + 1.0D, target.getZ(),
                20, 0.3D, 0.4D, 0.3D, 0.1D
        );
    }

    /** Procesa el evento o acción solicitada. */
    private void launchSpecialMoneyProjectile(ServerWorld world, LivingEntity target) {
        // Sonido especial de disparo del dinero gigante
        world.playSound(
                null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.HOSTILE, 1.5F, 1.15F
        );
        world.playSound(
                null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.HOSTILE, 1.5F, 0.6F
        );

        // Lógica de combate y habilidades
        Vec3d start = new Vec3d(this.getX(), this.getY() + 2.4D, this.getZ());
        Vec3d end = new Vec3d(target.getX(), target.getBodyY(0.5D), target.getZ());
        Vec3d diff = end.subtract(start);
        int steps = 16;
        for (int i = 1; i <= steps; i++) {
            Vec3d p = start.add(diff.multiply((double) i / steps));
            world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, p.x, p.y, p.z, 5, 0.15D, 0.15D, 0.15D, 0.02D);
        }

        // Quitar 12 corazones base escalados
        float moneyDmg = 24.0F * BossScalingHelper.damageMultiplierForExtraPlayers(this.scaledExtraPlayers);
        target.damage(world, this.getDamageSources().mobAttack(this), moneyDmg);

        // Empujar fuerte hacia atrás y arriba
        Vec3d knockbackDir = target.getPos().subtract(this.getPos()).normalize();
        target.addVelocity(knockbackDir.x * 1.8D, 0.65D, knockbackDir.z * 1.8D);
        target.velocityModified = true;

        // Efectos de partículas
        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, end.x, end.y, end.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, end.x, end.y, end.z, 60, 1.2D, 1.2D, 1.2D, 0.15D);

        world.playSound(
                null, end.x, end.y, end.z,
                SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.5F, 0.85F
        );
        world.playSound(
                null, end.x, end.y, end.z,
                SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, SoundCategory.HOSTILE, 1.6F, 0.7F
        );
    }

    @Override
    protected void dropLoot(ServerWorld world, DamageSource damageSource, boolean causedByPlayer) {
        super.dropLoot(world, damageSource, causedByPlayer);
        // Control de aparición y oleadas
        this.dropItem(world, ModItem.ARREST_WARRANT);
        if (this.scaledExtraPlayers > 0) {
            this.dropStack(world, new ItemStack(ModItem.TONY_COIN, 2 * this.scaledExtraPlayers));
        }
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
    protected boolean isDisallowedInPeaceful() {
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        this.bossBar.clearPlayers();
        super.remove(reason);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(
                new AnimationController<>(this, "controller", 4, state -> {
                    if (state.isMoving()) {
                        return state.setAndContinue(WALK_ANIM);
                    }
                    return state.setAndContinue(IDLE_ANIM);
                })
                        .triggerableAnim("attack", ATTACK_ANIM)
                        .triggerableAnim("special", SPECIAL_ANIM)
        );
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
