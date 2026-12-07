package pruebano1.modid.entity;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ProjectileDeflection;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

public class PalacioNacionalMobEntity extends HostileEntity implements GeoEntity {

    public enum Variant {
        ABANDERADO(44.0D, 9.0D, 0.265D, 9.5D, 0.30D, 10),
        SERVIDOR_NACION(40.0D, 8.0D, 0.250D, 8.0D, 0.22D, 10),
        VOCERO_MANANERA(42.0D, 9.0D, 0.240D, 8.5D, 0.28D, 11),
        GRANADERO(48.0D, 11.0D, 0.235D, 10.5D, 0.50D, 12);

        final double maxHealth;
        final double armor;
        final double moveSpeed;
        final double attackDamage;
        final double knockbackRes;
        final int xp;

        Variant(double maxHealth, double armor, double moveSpeed, double attackDamage, double knockbackRes, int xp) {
            this.maxHealth = maxHealth;
            this.armor = armor;
            this.moveSpeed = moveSpeed;
            this.attackDamage = attackDamage;
            this.knockbackRes = knockbackRes;
            this.xp = xp;
        }
    }

    private static final TrackedData<Boolean> SHIELDING_DATOS = DataTracker.registerData(
            PalacioNacionalMobEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");
    private static final RawAnimation SPECIAL_ANIM = RawAnimation.begin().thenPlay("special");
    private static final RawAnimation THROW_GAS_ANIM = RawAnimation.begin().thenPlay("throw_gas");
    private static final RawAnimation DATOS_GUARD_ANIM = RawAnimation.begin().thenLoop("datos_guard");

    private static final DustParticleEffect GUINDA_DUST = new DustParticleEffect(0x881337, 1.25F);
    private static final DustParticleEffect GOLD_DUST = new DustParticleEffect(0xFACC15, 1.15F);
    private static final DustParticleEffect WHITE_DUST = new DustParticleEffect(0xF8FAFC, 1.10F);

    private static final double RANGED_RETREAT_SQ = 6.0D * 6.0D;
    private static final double RANGED_IDEAL_MIN_SQ = 7.5D * 7.5D;
    private static final double RANGED_IDEAL_MAX_SQ = 15.5D * 15.5D;
    private static final double RANGED_MAX_RANGE_SQ = 18.0D * 18.0D;

    private final Variant variant;
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private int abilityCooldown;
    private int secondaryCooldown;
    private int windupTicks = -1;
    private int lungeTicksRemaining = 0;
    private boolean lungeHitLanded = false;
    private int cardShotCount = 0;

    // Estado de postura "Otros Datos" del Vocero
    private int datosShieldTicks = 0;
    private int datosCooldown = 80;

    // Onda acústica viajera del Vocero de la Mañanera
    private Vec3d wavePos = null;
    private Vec3d waveDir = null;
    private int waveTicksRemaining = 0;

    public PalacioNacionalMobEntity(EntityType<? extends HostileEntity> entityType, World world, Variant variant) {
        super(entityType, world);
        this.variant = variant;
        this.experiencePoints = variant.xp;
        this.abilityCooldown = switch (variant) {
            case ABANDERADO -> 45 + this.random.nextInt(35);
            case SERVIDOR_NACION -> 28 + this.random.nextInt(26);
            case VOCERO_MANANERA -> 32 + this.random.nextInt(28);
            case GRANADERO -> 60 + this.random.nextInt(50);
        };
        this.secondaryCooldown = 100 + this.random.nextInt(60);
    }

    public static PalacioNacionalMobEntity createAbanderado(EntityType<? extends HostileEntity> type, World world) {
        return new PalacioNacionalMobEntity(type, world, Variant.ABANDERADO);
    }

    public static PalacioNacionalMobEntity createServidorNacion(EntityType<? extends HostileEntity> type, World world) {
        return new PalacioNacionalMobEntity(type, world, Variant.SERVIDOR_NACION);
    }

    public static PalacioNacionalMobEntity createVoceroMananera(EntityType<? extends HostileEntity> type, World world) {
        return new PalacioNacionalMobEntity(type, world, Variant.VOCERO_MANANERA);
    }

    public static PalacioNacionalMobEntity createGranadero(EntityType<? extends HostileEntity> type, World world) {
        return new PalacioNacionalMobEntity(type, world, Variant.GRANADERO);
    }

    public Variant getVariant() {
        return this.variant;
    }

    public boolean isShieldingDatos() {
        return this.dataTracker.get(SHIELDING_DATOS);
    }

    private void setShieldingDatos(boolean active) {
        this.dataTracker.set(SHIELDING_DATOS, active);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(SHIELDING_DATOS, false);
    }

    public static DefaultAttributeContainer.Builder createAttributes(Variant variant) {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, variant.maxHealth)
                .add(EntityAttributes.ARMOR, variant.armor)
                .add(EntityAttributes.MOVEMENT_SPEED, variant.moveSpeed)
                .add(EntityAttributes.ATTACK_DAMAGE, variant.attackDamage)
                .add(EntityAttributes.FOLLOW_RANGE, 40.0D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, variant.knockbackRes);
    }

    private float getScaledSpecialDamage(float baseSpecialDamage) {
        double baseAttr = this.variant.attackDamage;
        if (baseAttr <= 0.0D) {
            return baseSpecialDamage;
        }
        double scale = this.getAttributeValue(EntityAttributes.ATTACK_DAMAGE) / baseAttr;
        return (float) (baseSpecialDamage * Math.max(0.5D, scale));
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        if (this.variant == Variant.ABANDERADO || this.variant == Variant.GRANADERO) {
            double speedMult = (this.variant == Variant.ABANDERADO) ? 1.06D : 1.00D;
            this.goalSelector.add(2, new MeleeAttackGoal(this, speedMult, false));
        }
        this.goalSelector.add(3, new WanderAroundFarGoal(this, 0.85D));
        this.goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 26.0F));
        this.goalSelector.add(5, new LookAroundGoal(this));

        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true, BossScalingHelper::isValidCombatTarget));
    }

    @Override
    public boolean canTarget(LivingEntity target) {
        if (isFriendlyAlly(target)) {
            return false;
        }
        return super.canTarget(target);
    }

    private boolean isFriendlyAlly(Entity entity) {
        if (entity == null || entity == this) {
            return true;
        }
        return entity instanceof PalacioNacionalMobEntity
                || entity instanceof AmloEntity
                || entity instanceof ClaudiaSheinbaumEntity
                || CharlieEpsteinSummonHelper.isEpsteinSummon(entity);
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        if (this.getCommandTags().contains(ClaudiaSheinbaumEntity.CLAUDIA_SUMMON_TAG)) {
            return false;
        }
        return distanceSquared > 180.0D * 180.0D;
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);

        if (ActiveBossTracker.isPlayerProtectedByBossCinematic(world, this.getBlockPos())) {
            this.getNavigation().stop();
            this.setVelocity(Vec3d.ZERO);
            this.windupTicks = -1;
            this.lungeTicksRemaining = 0;
            this.waveTicksRemaining = 0;
            this.wavePos = null;
            this.setShieldingDatos(false);
            return;
        }

        if (this.waveTicksRemaining > 0 && this.wavePos != null && this.waveDir != null) {
            tickVoceroWave(world);
        }

        if (this.variant == Variant.VOCERO_MANANERA) {
            if (this.datosCooldown > 0) {
                this.datosCooldown--;
            }
            if (this.datosShieldTicks > 0) {
                this.datosShieldTicks--;
                if (this.datosShieldTicks % 5 == 0) {
                    world.spawnParticles(GOLD_DUST, this.getX(), this.getBodyY(0.65D), this.getZ(),
                            3, 0.38D, 0.40D, 0.38D, 0.01D);
                }
                if (this.datosShieldTicks <= 0) {
                    this.setShieldingDatos(false);
                }
            }
        }

        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || !BossScalingHelper.isValidCombatTarget(target, world)) {
            if (target != null && !target.isAlive()) {
                this.setTarget(null);
            }
            this.windupTicks = -1;
            this.lungeTicksRemaining = 0;
            if (this.abilityCooldown > 0) {
                this.abilityCooldown--;
            }
            if (this.secondaryCooldown > 0) {
                this.secondaryCooldown--;
            }
            return;
        }

        this.getLookControl().lookAt(target, 32.0F, 32.0F);
        if (this.abilityCooldown > 0) {
            this.abilityCooldown--;
        }
        if (this.secondaryCooldown > 0) {
            this.secondaryCooldown--;
        }

        double distSq = this.squaredDistanceTo(target);
        if ((this.age + this.getId()) % 10 == 0 || this.cachedLosTargetId != target.getId()) {
            this.cachedLosTargetId = target.getId();
            this.cachedCanSee = this.canSee(target);
        }
        boolean canSeeTarget = this.cachedCanSee;

        switch (this.variant) {
            case ABANDERADO -> tickAbanderado(world, target, distSq, canSeeTarget);
            case SERVIDOR_NACION -> tickServidorNacion(world, target, distSq, canSeeTarget);
            case VOCERO_MANANERA -> tickVoceroMananera(world, target, distSq, canSeeTarget);
            case GRANADERO -> tickGranadero(world, target, distSq, canSeeTarget);
        }
    }

    // ABANDERADO (Militante de Morena: Embestida con asta + Arenga de mitin)
    private void tickAbanderado(ServerWorld world, LivingEntity target, double distSq, boolean canSeeTarget) {
        if (this.lungeTicksRemaining > 0) {
            this.lungeTicksRemaining--;
            if (this.age % 2 == 0) {
                world.spawnParticles(GUINDA_DUST, this.getX(), this.getBodyY(0.5D), this.getZ(), 2, 0.2D, 0.2D, 0.2D, 0.01D);
            }
            if (!this.lungeHitLanded && this.getBoundingBox().expand(0.75D).intersects(target.getBoundingBox())) {
                this.lungeHitLanded = true;
                target.damage(world, this.getDamageSources().mobAttack(this), getScaledSpecialDamage(11.0F));
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 0), this);
                pushTargetHorizontal(target, this.getPos(), 1.05D, 0.26D);
                world.playSound(null, target.getX(), target.getY(), target.getZ(),
                        SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.HOSTILE, 1.15F, 0.90F);
                world.spawnParticles(WHITE_DUST, target.getX(), target.getBodyY(0.6D), target.getZ(), 10, 0.35D, 0.35D, 0.35D, 0.03D);
            }
            return;
        }

        if (this.windupTicks >= 0) {
            this.getNavigation().stop();
            this.windupTicks++;
            if (this.windupTicks % 2 == 0) {
                world.spawnParticles(GUINDA_DUST, this.getX(), this.getEyeY() + 0.2D, this.getZ(), 2, 0.25D, 0.15D, 0.25D, 0.01D);
            }
            if (this.windupTicks >= 8) {
                this.windupTicks = -1;
                this.abilityCooldown = 110; // 5.5 s entre embestidas
                Vec3d dir = new Vec3d(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
                if (dir.lengthSquared() > 1.0E-4D) {
                    dir = dir.normalize().multiply(1.12D);
                    this.setVelocity(dir.x, 0.26D, dir.z);
                    this.velocityModified = true;
                }
                this.lungeTicksRemaining = 11;
                this.lungeHitLanded = false;
                this.triggerAnim("controller", "attack");
                world.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.HOSTILE, 1.05F, 1.15F);
            }
            return;
        }

        if (this.secondaryCooldown <= 0 && distSq <= 14.0D * 14.0D) {
            this.secondaryCooldown = 190; // 9.5 s
            this.triggerAnim("controller", "special");
            world.playSound(null, this.getX(), this.getY() + 0.8D, this.getZ(),
                    SoundEvents.ENTITY_EVOKER_CAST_SPELL, SoundCategory.HOSTILE, 1.2F, 1.12F);
            spawnRingParticles(world, this.getPos().add(0.0D, 0.9D, 0.0D), 2.8D, 20, GUINDA_DUST, WHITE_DUST);

            for (PalacioNacionalMobEntity ally : world.getEntitiesByClass(
                    PalacioNacionalMobEntity.class,
                    this.getBoundingBox().expand(8.5D, 4.0D, 8.5D),
                    LivingEntity::isAlive
            )) {
                ally.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 120, 0), this);
                ally.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 100, 0), this);
                world.spawnParticles(GUINDA_DUST, ally.getX(), ally.getBodyY(0.85D), ally.getZ(), 5, 0.3D, 0.3D, 0.3D, 0.02D);
            }
            return;
        }

        if (this.abilityCooldown <= 0 && distSq >= 4.5D * 4.5D && distSq <= 11.0D * 11.0D && canSeeTarget) {
            this.windupTicks = 0;
        }
    }

    private void tickServidorNacion(ServerWorld world, LivingEntity target, double distSq, boolean canSeeTarget) {
        if (this.windupTicks >= 0) {
            this.getNavigation().stop();
            this.windupTicks++;
            if (this.windupTicks == 7) {
                throwBienestarFan(world, target);
                this.windupTicks = -1;
                this.abilityCooldown = 54; // 2.7 s
            }
            return;
        }

        handleRangedPositioning(target, distSq, canSeeTarget, 1.04D);

        // Habilidad única: Censo / Auditoría con portapapeles
        if (this.secondaryCooldown <= 0 && distSq <= 16.0D * 16.0D && canSeeTarget) {
            this.secondaryCooldown = 190; // 9.5 s
            this.triggerAnim("controller", "special");
            performCensoAudit(world, target);
            return;
        }

        if (this.abilityCooldown <= 0 && distSq <= RANGED_MAX_RANGE_SQ && canSeeTarget) {
            this.windupTicks = 0;
            this.triggerAnim("controller", "attack");
        } else if (distSq <= 2.2D * 2.2D && this.abilityCooldown > 18 && this.age % 22 == 0) {
            this.tryAttack(world, target);
        }
    }

    private void throwBienestarFan(ServerWorld world, LivingEntity target) {
        this.cardShotCount++;
        int cards = (this.cardShotCount % 3 == 0) ? 3 : 2;
        Vec3d origin = new Vec3d(this.getX(), this.getEyeY() - 0.15D, this.getZ());
        Vec3d aim = new Vec3d(target.getX(), target.getBodyY(0.55D), target.getZ()).subtract(origin);
        if (aim.lengthSquared() < 1.0E-4D) {
            aim = this.getRotationVec(1.0F);
        }
        Vec3d baseDir = aim.normalize();

        for (int i = 0; i < cards; i++) {
            double yawOffset = (i - (cards - 1) * 0.5D) * 0.14D;
            double cos = Math.cos(yawOffset);
            double sin = Math.sin(yawOffset);
            Vec3d shotDir = new Vec3d(baseDir.x * cos - baseDir.z * sin, baseDir.y + 0.03D, baseDir.x * sin + baseDir.z * cos);

            BienestarCardProjectileEntity card = new BienestarCardProjectileEntity(
                    world, this, new ItemStack(ModItem.BIENESTAR_CARD), getScaledSpecialDamage(7.0F)
            );
            card.setPosition(origin.x + shotDir.x * 0.65D, origin.y, origin.z + shotDir.z * 0.65D);
            card.setVelocity(shotDir.x, shotDir.y, shotDir.z, 1.65F, 1.5F);
            world.spawnEntity(card);
        }

        world.playSound(null, origin.x, origin.y, origin.z,
                SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.HOSTILE, 1.0F, 1.35F);
    }

    private void performCensoAudit(ServerWorld world, LivingEntity target) {
        Vec3d start = new Vec3d(this.getX(), this.getEyeY() - 0.1D, this.getZ());
        Vec3d end = new Vec3d(target.getX(), target.getBodyY(0.55D), target.getZ());
        for (int step = 1; step <= 10; step++) {
            double t = step / 10.0D;
            Vec3d p = start.lerp(end, t);
            world.spawnParticles((step % 2 == 0) ? GOLD_DUST : GUINDA_DUST, p.x, p.y, p.z, 1, 0.05D, 0.05D, 0.05D, 0.01D);
        }

        boolean alreadyMarked = target.hasStatusEffect(StatusEffects.GLOWING);
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 90, 1), this);
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 90, 0), this);
        if (alreadyMarked) {
            target.damage(world, world.getDamageSources().indirectMagic(this, this), getScaledSpecialDamage(4.0F));
        }
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 120, 0), this);

        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.HOSTILE, 1.15F, 1.30F);
        world.spawnParticles(GOLD_DUST, target.getX(), target.getBodyY(0.6D), target.getZ(), 10, 0.35D, 0.45D, 0.35D, 0.03D);
    }

    // VOCERO DE LA MAÑANERA (Onda acústica + "¡Yo tengo otros datos!")
    private void tickVoceroMananera(ServerWorld world, LivingEntity target, double distSq, boolean canSeeTarget) {
        if (this.windupTicks >= 0) {
            this.getNavigation().stop();
            this.windupTicks++;
            if (this.windupTicks % 2 == 0) {
                world.spawnParticles(ParticleTypes.NOTE, this.getX(), this.getEyeY() + 0.15D, this.getZ(), 1, 0.25D, 0.15D, 0.25D, 1.0D);
            }
            if (this.windupTicks >= 9) {
                fireVoceroWave(world, target);
                this.windupTicks = -1;
                this.abilityCooldown = 62; // 3.1 s
            }
            return;
        }

        handleRangedPositioning(target, distSq, canSeeTarget, 1.00D);

        if (this.abilityCooldown <= 0 && distSq <= RANGED_MAX_RANGE_SQ && canSeeTarget) {
            this.windupTicks = 0;
            this.triggerAnim("controller", "attack");
        } else if (distSq <= 2.2D * 2.2D && this.abilityCooldown > 20 && this.age % 24 == 0) {
            this.tryAttack(world, target);
        }
    }

    private void fireVoceroWave(ServerWorld world, LivingEntity target) {
        Vec3d origin = new Vec3d(this.getX(), this.getEyeY() - 0.18D, this.getZ());
        Vec3d aim = new Vec3d(target.getX(), target.getBodyY(0.55D), target.getZ()).subtract(origin);
        if (aim.lengthSquared() < 1.0E-4D) {
            aim = this.getRotationVec(1.0F);
        }
        this.wavePos = origin;
        this.waveDir = aim.normalize();
        this.waveTicksRemaining = 12;

        world.playSound(null, origin.x, origin.y, origin.z,
                SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.HOSTILE, 1.4F, 0.85F);
        world.playSound(null, origin.x, origin.y, origin.z,
                SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.HOSTILE, 1.25F, 1.05F);
    }

    private void tickVoceroWave(ServerWorld world) {
        this.waveTicksRemaining--;
        double stepDistance = 1.30D;
        int subSteps = 2;
        Vec3d step = this.waveDir.multiply(stepDistance / subSteps);

        for (int i = 0; i < subSteps; i++) {
            Vec3d next = this.wavePos.add(step);
            var blockHit = world.raycast(new RaycastContext(
                    this.wavePos, next,
                    RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE,
                    this
            ));
            if (blockHit.getType() != net.minecraft.util.hit.HitResult.Type.MISS) {
                world.spawnParticles(GUINDA_DUST, blockHit.getPos().x, blockHit.getPos().y, blockHit.getPos().z,
                        8, 0.18D, 0.18D, 0.18D, 0.02D);
                this.waveTicksRemaining = 0;
                this.wavePos = null;
                return;
            }

            this.wavePos = next;
            world.spawnParticles(ParticleTypes.NOTE, next.x, next.y, next.z, 1, 0.08D, 0.08D, 0.08D, 1.0D);
            world.spawnParticles(GUINDA_DUST, next.x, next.y, next.z, 2, 0.14D, 0.14D, 0.14D, 0.0D);
            world.spawnParticles(GOLD_DUST, next.x, next.y, next.z, 1, 0.12D, 0.12D, 0.12D, 0.0D);

            Box hitBox = new Box(next.x - 0.60D, next.y - 0.60D, next.z - 0.60D,
                    next.x + 0.60D, next.y + 0.60D, next.z + 0.60D);
            List<LivingEntity> victims = world.getEntitiesByClass(
                    LivingEntity.class,
                    hitBox,
                    e -> !isFriendlyAlly(e) && e.isAlive() && !e.isSpectator()
            );
            if (!victims.isEmpty()) {
                LivingEntity victim = victims.get(0);
                victim.damage(world, world.getDamageSources().indirectMagic(this, this), getScaledSpecialDamage(9.5F));
                victim.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 0), this);
                pushTargetHorizontal(victim, this.getPos(), 0.58D, 0.18D);
                world.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                        SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.HOSTILE, 1.4F, 1.12F);
                world.spawnParticles(GUINDA_DUST, victim.getX(), victim.getBodyY(0.5D), victim.getZ(),
                        12, 0.35D, 0.35D, 0.35D, 0.03D);
                this.waveTicksRemaining = 0;
                this.wavePos = null;
                return;
            }
        }

        if (this.waveTicksRemaining <= 0) {
            this.wavePos = null;
        }
    }

    // GRANADERO DEL ZÓCALO (Inmune a proyectiles + Escudazo + Gas lacrimógeno ocasional)
    private void tickGranadero(ServerWorld world, LivingEntity target, double distSq, boolean canSeeTarget) {
        if (this.windupTicks >= 0) {
            this.getNavigation().stop();
            this.windupTicks++;
            if (this.windupTicks % 3 == 0) {
                world.spawnParticles(ParticleTypes.SMOKE, this.getX(), this.getBodyY(0.5D), this.getZ(), 2, 0.25D, 0.25D, 0.25D, 0.01D);
            }
            if (this.windupTicks >= 12) {
                this.windupTicks = -1;
                this.abilityCooldown = 150; // 7.5 s
                executeShieldBash(world);
            }
            return;
        }

        if (this.abilityCooldown <= 0 && distSq <= 4.2D * 4.2D && canSeeTarget) {
            this.windupTicks = 0;
            this.triggerAnim("controller", "special");
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ITEM_ARMOR_EQUIP_IRON.value(), SoundCategory.HOSTILE, 1.15F, 0.80F);
            return;
        }

        if (this.secondaryCooldown <= 0 && canSeeTarget && distSq >= 3.5D * 3.5D && distSq <= RANGED_MAX_RANGE_SQ) {
            if (this.random.nextFloat() < 0.35F) {
                this.secondaryCooldown = 190 + this.random.nextInt(90);
                launchTearGasCanister(world, target);
            } else {
                this.secondaryCooldown = 25;
            }
        }
    }

    private void launchTearGasCanister(ServerWorld world, LivingEntity target) {
        this.triggerAnim("controller", "throw_gas");
        Vec3d origin = new Vec3d(this.getX(), this.getEyeY() - 0.15D, this.getZ());
        Vec3d aimPos = new Vec3d(target.getX(), target.getY() + 0.35D, target.getZ());
        Vec3d delta = aimPos.subtract(origin);
        double horizDist = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        Vec3d launchVel = new Vec3d(delta.x, delta.y + horizDist * 0.24D, delta.z);

        TearGasProjectileEntity canister = new TearGasProjectileEntity(world, this);
        canister.setPosition(origin.x, origin.y, origin.z);
        canister.setVelocity(launchVel.x, launchVel.y, launchVel.z, 1.05F, 3.0F);
        world.spawnEntity(canister);

        world.playSound(null, origin.x, origin.y, origin.z,
                SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.HOSTILE, 1.1F, 0.68F);
        world.spawnParticles(ParticleTypes.SMOKE, origin.x, origin.y, origin.z, 5, 0.15D, 0.15D, 0.15D, 0.02D);
    }

    private void executeShieldBash(ServerWorld world) {
        Vec3d forward = new Vec3d(this.getRotationVec(1.0F).x, 0.0D, this.getRotationVec(1.0F).z);
        if (forward.lengthSquared() > 1.0E-4D) {
            forward = forward.normalize();
            this.setVelocity(forward.x * 0.52D, 0.16D, forward.z * 0.52D);
            this.velocityModified = true;
        }

        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, SoundCategory.HOSTILE, 1.35F, 0.85F);
        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.HOSTILE, 0.45F, 1.25F);
        world.spawnParticles(ParticleTypes.GUST, this.getX(), this.getBodyY(0.55D), this.getZ(), 4, 0.55D, 0.35D, 0.55D, 0.03D);

        DamageSource slamSource = this.getDamageSources().mobAttack(this);
        for (LivingEntity living : world.getEntitiesByClass(
                LivingEntity.class,
                this.getBoundingBox().expand(3.6D, 2.2D, 3.6D),
                e -> !isFriendlyAlly(e) && e.isAlive() && !e.isSpectator()
        )) {
            if (living instanceof PlayerEntity p && !BossScalingHelper.isValidCombatPlayer(p)) {
                continue;
            }
            if (this.squaredDistanceTo(living) > 3.6D * 3.6D) {
                continue;
            }

            if (living instanceof PlayerEntity player && player.blockedByShield(slamSource)) {
                ItemStack activeShield = player.getActiveItem();
                if (!activeShield.isEmpty()) {
                    activeShield.damage(8, player, LivingEntity.getSlotForHand(player.getActiveHand()));
                    player.disableShield(activeShield.copy());
                }
                player.damage(world, slamSource, getScaledSpecialDamage(6.0F));
                world.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ITEM_SHIELD_BREAK, SoundCategory.PLAYERS, 1.1F, 0.95F);
            } else {
                living.damage(world, slamSource, getScaledSpecialDamage(12.5F));
            }
            pushTargetHorizontal(living, this.getPos(), 1.25D, 0.36D);
        }
    }

    private int cachedLosTargetId = -1;
    private boolean cachedCanSee = false;

    private void handleRangedPositioning(LivingEntity target, double distSq, boolean canSeeTarget, double speed) {
        boolean repath = (this.age + this.getId()) % 5 == 0 || this.getNavigation().isIdle();
        if (distSq < RANGED_RETREAT_SQ && canSeeTarget) {
            if (repath) {
                Vec3d away = this.getPos().subtract(target.getPos());
                Vec3d horiz = new Vec3d(away.x, 0.0D, away.z);
                if (horiz.lengthSquared() > 1.0E-3D) {
                    Vec3d retreat = this.getPos().add(horiz.normalize().multiply(6.0D));
                    this.getNavigation().startMovingTo(retreat.x, retreat.y, retreat.z, speed * 1.04D);
                }
            }
        } else if (distSq > RANGED_IDEAL_MAX_SQ || !canSeeTarget) {
            if (repath) {
                this.getNavigation().startMovingTo(target, speed);
            }
        } else if (distSq >= RANGED_IDEAL_MIN_SQ) {
            this.getNavigation().stop();
        }
    }

    private static void pushTargetHorizontal(LivingEntity target, Vec3d origin, double horizSpeed, double yBoost) {
        Vec3d away = target.getPos().subtract(origin);
        Vec3d horiz = new Vec3d(away.x, 0.0D, away.z);
        if (horiz.lengthSquared() < 1.0E-4D) {
            horiz = new Vec3d(1.0D, 0.0D, 0.0D);
        } else {
            horiz = horiz.normalize();
        }
        target.addVelocity(horiz.x * horizSpeed, yBoost, horiz.z * horizSpeed);
        target.velocityModified = true;
        if (target instanceof ServerPlayerEntity sp) {
            sp.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(sp));
        }
    }

    private static void spawnRingParticles(
            ServerWorld world,
            Vec3d center,
            double radius,
            int count,
            DustParticleEffect primary,
            DustParticleEffect secondary
    ) {
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2.0D * i) / count;
            double px = center.x + Math.cos(angle) * radius;
            double pz = center.z + Math.sin(angle) * radius;
            world.spawnParticles((i % 2 == 0) ? primary : secondary, px, center.y, pz, 1, 0.06D, 0.12D, 0.06D, 0.02D);
        }
    }

    @Override
    public ProjectileDeflection getProjectileDeflection(ProjectileEntity projectile) {
        if (this.variant == Variant.GRANADERO) {
            if (this.getWorld() instanceof ServerWorld serverWorld) {
                serverWorld.playSound(null, this.getX(), this.getBodyY(0.5D), this.getZ(),
                        SoundEvents.ITEM_SHIELD_BLOCK, SoundCategory.HOSTILE, 0.95F, 0.95F);
                serverWorld.spawnParticles(ParticleTypes.CRIT, this.getX(), this.getBodyY(0.6D), this.getZ(),
                        5, 0.25D, 0.25D, 0.25D, 0.05D);
            }
            return ProjectileDeflection.SIMPLE;
        }
        return super.getProjectileDeflection(projectile);
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (!source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (this.variant == Variant.GRANADERO
                    && (source.isIn(DamageTypeTags.IS_PROJECTILE) || source.getSource() instanceof ProjectileEntity)) {
                world.playSound(null, this.getX(), this.getBodyY(0.5D), this.getZ(),
                        SoundEvents.ITEM_SHIELD_BLOCK, SoundCategory.HOSTILE, 0.95F, 0.95F);
                world.spawnParticles(ParticleTypes.CRIT, this.getX(), this.getBodyY(0.6D), this.getZ(),
                        6, 0.28D, 0.28D, 0.28D, 0.06D);
                return false;
            } else if (this.variant == Variant.VOCERO_MANANERA && this.isShieldingDatos()) {
                amount *= 0.40F;
                world.playSound(null, this.getX(), this.getBodyY(0.6D), this.getZ(),
                        SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.HOSTILE, 0.95F, 1.35F);
                if (source.getAttacker() instanceof LivingEntity attacker && attacker != this && this.squaredDistanceTo(attacker) <= 20.0D) {
                    pushTargetHorizontal(attacker, this.getPos(), 0.55D, 0.15D);
                }
            }
        }

        boolean damaged = super.damage(world, source, amount);

        if (damaged && this.isAlive() && this.variant == Variant.VOCERO_MANANERA
                && !this.isShieldingDatos()
                && this.datosCooldown <= 0
                && this.getHealth() <= this.getMaxHealth() * 0.80F) {
            this.setShieldingDatos(true);
            this.datosShieldTicks = 70; // 3.5 s
            this.datosCooldown = 220;   // 11.0 s
            this.heal(6.0F);
            this.triggerAnim("controller", "special");
            world.playSound(null, this.getX(), this.getY() + 1.0D, this.getZ(),
                    SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.HOSTILE, 1.35F, 1.10F);
            world.playSound(null, this.getX(), this.getY() + 1.0D, this.getZ(),
                    SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, SoundCategory.HOSTILE, 0.85F, 1.25F);
            spawnRingParticles(world, this.getPos().add(0.0D, 1.0D, 0.0D), 1.6D, 16, GOLD_DUST, GUINDA_DUST);
        }

        return damaged;
    }

    @Override
    public boolean tryAttack(ServerWorld world, Entity target) {
        boolean attacked = super.tryAttack(world, target);
        if (attacked) {
            this.triggerAnim("controller", "attack");
            if (this.variant == Variant.GRANADERO) {
                this.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 1.05F, 0.85F);
            } else {
                this.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.0F, 1.05F);
            }
        }
        return attacked;
    }

    @Override
    protected void dropLoot(ServerWorld world, DamageSource damageSource, boolean causedByPlayer) {
        super.dropLoot(world, damageSource, causedByPlayer);
        if (this.getCommandTags().contains(ClaudiaSheinbaumEntity.CLAUDIA_SUMMON_TAG)) {
            if (this.random.nextFloat() < 0.25F) {
                this.dropStack(world, new ItemStack(ModItem.CHOCOLATE_DEL_BIENESTAR, 1));
            }
            return;
        }
        switch (this.variant) {
            case ABANDERADO -> {
                if (this.random.nextFloat() < 0.25F) {
                    this.dropStack(world, new ItemStack(ModItem.CHOCOLATE_DEL_BIENESTAR, 1));
                }
                if (this.random.nextFloat() < 0.22F) {
                    this.dropStack(world, new ItemStack(ModItem.TONY_COIN, 1 + this.random.nextInt(2)));
                }
                if (this.random.nextFloat() < 0.25F) {
                    this.dropStack(world, new ItemStack(Items.GOLD_NUGGET, 2 + this.random.nextInt(3)));
                }
            }
            case SERVIDOR_NACION -> {
                if (this.random.nextFloat() < 0.55F) {
                    this.dropStack(world, new ItemStack(ModItem.BIENESTAR_CARD, 1 + this.random.nextInt(2)));
                }
                if (this.random.nextFloat() < 0.30F) {
                    this.dropStack(world, new ItemStack(ModItem.CHOCOLATE_DEL_BIENESTAR, 1));
                }
                if (this.random.nextFloat() < 0.20F) {
                    this.dropStack(world, new ItemStack(Items.EMERALD, 1));
                }
            }
            case VOCERO_MANANERA -> {
                if (this.random.nextFloat() < 0.30F) {
                    this.dropStack(world, new ItemStack(ModItem.BIENESTAR_CARD, 1 + this.random.nextInt(2)));
                }
                if (this.random.nextFloat() < 0.28F) {
                    this.dropStack(world, new ItemStack(ModItem.TONY_COIN, 1 + this.random.nextInt(2)));
                }
                if (this.random.nextFloat() < 0.22F) {
                    this.dropStack(world, new ItemStack(Items.GOLD_INGOT, 1));
                }
            }
            case GRANADERO -> {
                if (this.random.nextFloat() < 0.35F) {
                    this.dropStack(world, new ItemStack(ModItem.CHOCOLATE_DEL_BIENESTAR, 1));
                }
                if (this.random.nextFloat() < 0.28F) {
                    this.dropStack(world, new ItemStack(Items.IRON_INGOT, 1 + this.random.nextInt(2)));
                }
                if (this.random.nextFloat() < 0.22F) {
                    this.dropStack(world, new ItemStack(ModItem.TONY_COIN, 1 + this.random.nextInt(2)));
                }
            }
        }
    }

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
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.ENTITY_ZOMBIE_STEP, 0.18F, this.variant == Variant.GRANADERO ? 0.85F : 1.0F);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(
                new AnimationController<>(this, "controller", 4, state -> {
                    if (this.variant == Variant.VOCERO_MANANERA && this.isShieldingDatos()) {
                        return state.setAndContinue(DATOS_GUARD_ANIM);
                    }
                    if (state.isMoving()) {
                        return state.setAndContinue(WALK_ANIM);
                    }
                    return state.setAndContinue(IDLE_ANIM);
                })
                        .triggerableAnim("attack", ATTACK_ANIM)
                        .triggerableAnim("special", SPECIAL_ANIM)
                        .triggerableAnim("throw_gas", THROW_GAS_ANIM)
        );
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
