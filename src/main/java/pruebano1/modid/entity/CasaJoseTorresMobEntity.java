package pruebano1.modid.entity;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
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
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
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
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

/**
 * Integrantes hostiles de la 2.ª Dungeon "La Casa de José Torres" (dificultad intermedia entre Isla Penstein y La Casa Blanca):
 * - GUSGRI: podcaster a media distancia; dispara ondas acústicas que ralentizan.
 * - TIA_KARI: luchadora cuerpo a cuerpo de soporte; su regaño debilita al jugador e inspira a los aliados cercanos.
 * - CARLITA: escaramuzadora ágil; lanza mangos a media distancia y entra cuerpo a cuerpo si te acercas.
 * - GRUPO_FIRME: luchador pesado con sombrero y micrófono; ejecuta gritos de concierto en área.
 */
public class CasaJoseTorresMobEntity extends HostileEntity implements GeoEntity {

    public enum Member {
        GUSGRI(26.0D, 0.235D, 6.0D, 0.12D, 6),
        TIA_KARI(28.0D, 0.245D, 7.5D, 0.15D, 7),
        CARLITA(26.0D, 0.265D, 6.5D, 0.10D, 6),
        GRUPO_FIRME(30.0D, 0.23D, 8.0D, 0.20D, 7);

        final double maxHealth;
        final double moveSpeed;
        final double attackDamage;
        final double knockbackRes;
        final int xp;

        Member(double maxHealth, double moveSpeed, double attackDamage, double knockbackRes, int xp) {
            this.maxHealth = maxHealth;
            this.moveSpeed = moveSpeed;
            this.attackDamage = attackDamage;
            this.knockbackRes = knockbackRes;
            this.xp = xp;
        }
    }

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");
    private static final RawAnimation SPECIAL_ANIM = RawAnimation.begin().thenPlay("special");

    private static final DustParticleEffect PODCAST_CYAN_DUST = new DustParticleEffect(0x00E5FF, 1.15F);
    private static final DustParticleEffect PODCAST_BLUE_DUST = new DustParticleEffect(0x2563EB, 1.05F);

    private static final double GUSGRI_RETREAT_SQ = 5.5D * 5.5D;
    private static final double GUSGRI_IDEAL_MIN_SQ = 6.5D * 6.5D;
    private static final double GUSGRI_IDEAL_MAX_SQ = 15.5D * 15.5D;
    private static final double GUSGRI_RANGE_SQ = 17.5D * 17.5D;

    private final Member member;
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private int abilityCooldown;
    private int windupTicks = -1;

    // Estado de onda acústica viajera para Gusgri (1.25 bloques/tick hasta 17 bloques)
    private Vec3d wavePos = null;
    private Vec3d waveDir = null;
    private int waveTicksRemaining = 0;

    public CasaJoseTorresMobEntity(EntityType<? extends HostileEntity> entityType, World world, Member member) {
        super(entityType, world);
        this.member = member;
        this.experiencePoints = member.xp;
        this.abilityCooldown = switch (member) {
            case GUSGRI -> 30 + this.random.nextInt(30);
            case TIA_KARI -> 90 + this.random.nextInt(60);
            case CARLITA -> 35 + this.random.nextInt(30);
            case GRUPO_FIRME -> 100 + this.random.nextInt(70);
        };
    }

    public static CasaJoseTorresMobEntity createGusgri(EntityType<? extends HostileEntity> type, World world) {
        return new CasaJoseTorresMobEntity(type, world, Member.GUSGRI);
    }

    public static CasaJoseTorresMobEntity createTiaKari(EntityType<? extends HostileEntity> type, World world) {
        return new CasaJoseTorresMobEntity(type, world, Member.TIA_KARI);
    }

    public static CasaJoseTorresMobEntity createCarlita(EntityType<? extends HostileEntity> type, World world) {
        return new CasaJoseTorresMobEntity(type, world, Member.CARLITA);
    }

    public static CasaJoseTorresMobEntity createGrupoFirme(EntityType<? extends HostileEntity> type, World world) {
        return new CasaJoseTorresMobEntity(type, world, Member.GRUPO_FIRME);
    }

    public Member getMember() {
        return this.member;
    }

    private float getScaledSpecialDamage(float baseSpecialDamage) {
        double baseAttr = this.member.attackDamage;
        if (baseAttr <= 0.0D) {
            return baseSpecialDamage;
        }
        double scale = this.getAttributeValue(EntityAttributes.ATTACK_DAMAGE) / baseAttr;
        return (float) (baseSpecialDamage * scale);
    }

    public static DefaultAttributeContainer.Builder createAttributes(Member member) {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, member.maxHealth)
                .add(EntityAttributes.MOVEMENT_SPEED, member.moveSpeed)
                .add(EntityAttributes.ATTACK_DAMAGE, member.attackDamage)
                .add(EntityAttributes.ARMOR, 4.0D)
                .add(EntityAttributes.FOLLOW_RANGE, 36.0D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, member.knockbackRes);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        if (this.member != Member.GUSGRI) {
            double chaseMult = this.member == Member.CARLITA ? 1.08D : (this.member == Member.TIA_KARI ? 1.05D : 1.0D);
            this.goalSelector.add(2, new MeleeAttackGoal(this, chaseMult, false));
        }
        this.goalSelector.add(3, new WanderAroundFarGoal(this, 0.85D));
        this.goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 24.0F));
        this.goalSelector.add(5, new LookAroundGoal(this));

        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true, BossScalingHelper::isValidCombatTarget));
    }

    @Override
    public boolean canTarget(LivingEntity target) {
        if (target instanceof JoseTorresEntity
                || target instanceof CasaJoseTorresMobEntity
                || CharlieEpsteinSummonHelper.isEpsteinSummon(target)) {
            return false;
        }
        return super.canTarget(target);
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return distanceSquared > 180.0D * 180.0D;
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);

        boolean joseInCinematic = ActiveBossTracker.hasServerBoss(
                world,
                JoseTorresEntity.class,
                this.getBlockPos(),
                220.0D,
                JoseTorresEntity::isInAnyCinematic
        );
        if (joseInCinematic) {
            this.getNavigation().stop();
            this.setVelocity(Vec3d.ZERO);
            this.windupTicks = -1;
            this.waveTicksRemaining = 0;
            this.wavePos = null;
            return;
        }

        if (this.waveTicksRemaining > 0 && this.wavePos != null && this.waveDir != null) {
            tickPodcastWave(world);
        }

        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || !BossScalingHelper.isValidCombatTarget(target, world)) {
            if (target != null && !target.isAlive()) {
                this.setTarget(null);
            }
            this.windupTicks = -1;
            if (this.abilityCooldown > 0) {
                this.abilityCooldown--;
            }
            return;
        }

        this.getLookControl().lookAt(target, 30.0F, 30.0F);
        if (this.abilityCooldown > 0) {
            this.abilityCooldown--;
        }

        double distSq = this.squaredDistanceTo(target);
        boolean canSeeTarget = this.canSee(target);

        switch (this.member) {
            case GUSGRI -> tickGusgri(world, target, distSq, canSeeTarget);
            case TIA_KARI -> tickTiaKari(world, distSq);
            case CARLITA -> tickCarlita(world, target, distSq, canSeeTarget);
            case GRUPO_FIRME -> tickGrupoFirme(world, distSq);
        }
    }

    private void tickGusgri(ServerWorld world, LivingEntity target, double distSq, boolean canSeeTarget) {
        if (this.windupTicks >= 0) {
            this.getNavigation().stop();
            this.windupTicks++;
            if (this.windupTicks % 2 == 0) {
                world.spawnParticles(
                        ParticleTypes.NOTE,
                        this.getX(), this.getEyeY() + 0.15D, this.getZ(),
                        1, 0.25D, 0.15D, 0.25D, 1.0D
                );
            }
            if (this.windupTicks >= 10) {
                firePodcastWave(world, target);
                this.windupTicks = -1;
                this.abilityCooldown = 66;
            }
            return;
        }

        if (distSq < GUSGRI_RETREAT_SQ && canSeeTarget) {
            Vec3d away = this.getPos().subtract(target.getPos());
            Vec3d horiz = new Vec3d(away.x, 0.0D, away.z);
            if (horiz.lengthSquared() > 0.001D) {
                Vec3d retreatPos = this.getPos().add(horiz.normalize().multiply(6.0D));
                this.getNavigation().startMovingTo(retreatPos.x, retreatPos.y, retreatPos.z, 1.05D);
            }
        } else if (distSq > GUSGRI_IDEAL_MAX_SQ || !canSeeTarget) {
            this.getNavigation().startMovingTo(target, 1.02D);
        } else if (distSq >= GUSGRI_IDEAL_MIN_SQ) {
            this.getNavigation().stop();
        }

        if (this.abilityCooldown <= 0 && distSq <= GUSGRI_RANGE_SQ && canSeeTarget) {
            this.windupTicks = 0;
            this.triggerAnim("controller", "attack");
        }
    }

    private void firePodcastWave(ServerWorld world, LivingEntity target) {
        Vec3d origin = new Vec3d(this.getX(), this.getEyeY() - 0.2D, this.getZ());
        Vec3d aim = new Vec3d(target.getX(), target.getBodyY(0.55D), target.getZ()).subtract(origin);
        if (aim.lengthSquared() < 1.0E-4D) {
            aim = this.getRotationVec(1.0F);
        }
        this.wavePos = origin;
        this.waveDir = aim.normalize();
        this.waveTicksRemaining = 14; // 14 * 1.25 = 17.5 bloques máximo

        world.playSound(
                null, origin.x, origin.y, origin.z,
                SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.HOSTILE,
                1.35F, 0.88F
        );
    }

    private void tickPodcastWave(ServerWorld world) {
        this.waveTicksRemaining--;
        double stepDistance = 1.25D;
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
                world.spawnParticles(PODCAST_CYAN_DUST, blockHit.getPos().x, blockHit.getPos().y, blockHit.getPos().z,
                        6, 0.15D, 0.15D, 0.15D, 0.02D);
                this.waveTicksRemaining = 0;
                this.wavePos = null;
                return;
            }

            this.wavePos = next;
            world.spawnParticles(ParticleTypes.NOTE, next.x, next.y, next.z, 1, 0.08D, 0.08D, 0.08D, 1.0D);
            world.spawnParticles(PODCAST_CYAN_DUST, next.x, next.y, next.z, 2, 0.12D, 0.12D, 0.12D, 0.0D);
            world.spawnParticles(PODCAST_BLUE_DUST, next.x, next.y, next.z, 1, 0.10D, 0.10D, 0.10D, 0.0D);

            Box hitBox = new Box(next.x - 0.55D, next.y - 0.55D, next.z - 0.55D,
                    next.x + 0.55D, next.y + 0.55D, next.z + 0.55D);
            List<LivingEntity> victims = world.getEntitiesByClass(
                    LivingEntity.class,
                    hitBox,
                    e -> e != this && e.isAlive() && !e.isSpectator()
                            && !(e instanceof CasaJoseTorresMobEntity)
                            && !(e instanceof JoseTorresEntity)
                            && !CharlieEpsteinSummonHelper.isEpsteinSummon(e)
            );
            if (!victims.isEmpty()) {
                LivingEntity victim = victims.get(0);
                victim.damage(world, this.getDamageSources().mobAttack(this), getScaledSpecialDamage(8.0F));
                victim.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 50, 0), this);
                Vec3d kb = new Vec3d(this.waveDir.x, 0.0D, this.waveDir.z);
                if (kb.lengthSquared() > 1.0E-4D) {
                    kb = kb.normalize().multiply(0.45D);
                    victim.addVelocity(kb.x, 0.14D, kb.z);
                    if (victim instanceof ServerPlayerEntity sp) {
                        sp.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(sp));
                    }
                }
                world.playSound(
                        null, victim.getX(), victim.getY(), victim.getZ(),
                        SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.HOSTILE,
                        1.4F, 1.18F
                );
                world.spawnParticles(PODCAST_CYAN_DUST, victim.getX(), victim.getBodyY(0.5D), victim.getZ(),
                        12, 0.35D, 0.35D, 0.35D, 0.02D);
                this.waveTicksRemaining = 0;
                this.wavePos = null;
                return;
            }
        }

        if (this.waveTicksRemaining <= 0) {
            this.wavePos = null;
        }
    }

    private void tickTiaKari(ServerWorld world, double distSq) {
        if (this.abilityCooldown <= 0 && distSq <= 7.5D * 7.5D) {
            this.abilityCooldown = 180; // 9.0 segundos
            this.triggerAnim("controller", "special");
            world.playSound(
                    null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.HOSTILE,
                    1.45F, 1.05F
            );
            world.spawnParticles(
                    ParticleTypes.ANGRY_VILLAGER,
                    this.getX(), this.getEyeY() + 0.3D, this.getZ(),
                    8, 0.55D, 0.3D, 0.55D, 0.02D
            );

            for (PlayerEntity player : world.getEntitiesByClass(
                    PlayerEntity.class,
                    this.getBoundingBox().expand(6.5D, 3.0D, 6.5D),
                    p -> p.isAlive() && !p.isCreative() && !p.isSpectator()
            )) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 80, 0), this);
            }

            for (CasaJoseTorresMobEntity ally : world.getEntitiesByClass(
                    CasaJoseTorresMobEntity.class,
                    this.getBoundingBox().expand(10.0D, 4.0D, 10.0D),
                    LivingEntity::isAlive
            )) {
                ally.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 80, 0), this);
                world.spawnParticles(
                        ParticleTypes.HAPPY_VILLAGER,
                        ally.getX(), ally.getBodyY(0.85D), ally.getZ(),
                        4, 0.3D, 0.3D, 0.3D, 0.02D
                );
            }
        }
    }

    private void tickCarlita(ServerWorld world, LivingEntity target, double distSq, boolean canSeeTarget) {
        if (this.windupTicks >= 0) {
            this.getNavigation().stop();
            this.windupTicks++;
            if (this.windupTicks >= 8) {
                throwMango(world, target);
                this.windupTicks = -1;
                this.abilityCooldown = 70; // 3.5 segundos
            }
            return;
        }

        if (this.abilityCooldown <= 0 && distSq >= 36.0D && distSq <= 256.0D && canSeeTarget) {
            this.windupTicks = 0;
            this.triggerAnim("controller", "attack");
        }
    }

    private void throwMango(ServerWorld world, LivingEntity target) {
        MangoProjectileEntity mango = new MangoProjectileEntity(
                world,
                this,
                getScaledSpecialDamage(MangoProjectileEntity.DEFAULT_DAMAGE)
        );
        double dx = target.getX() - this.getX();
        double dy = target.getBodyY(0.55D) - mango.getY();
        double dz = target.getZ() - this.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);
        mango.setVelocity(dx, dy + horiz * 0.11D, dz, 1.45F, 2.0F);
        world.spawnEntity(mango);

        world.playSound(
                null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.HOSTILE,
                1.0F, 0.95F
        );
    }

    private void tickGrupoFirme(ServerWorld world, double distSq) {
        if (this.abilityCooldown <= 0 && distSq <= 6.0D * 6.0D) {
            this.abilityCooldown = 200; // 10.0 segundos
            this.triggerAnim("controller", "special");

            world.playSound(
                    null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_NOTE_BLOCK_GUITAR.value(), SoundCategory.HOSTILE,
                    1.65F, 0.92F
            );
            world.playSound(
                    null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_NOTE_BLOCK_BASEDRUM.value(), SoundCategory.HOSTILE,
                    1.65F, 0.85F
            );
            world.spawnParticles(ParticleTypes.GUST, this.getX(), this.getY() + 1.0D, this.getZ(), 6, 0.9D, 0.4D, 0.9D, 0.05D);
            world.spawnParticles(ParticleTypes.NOTE, this.getX(), this.getEyeY() + 0.2D, this.getZ(), 14, 1.4D, 0.5D, 1.4D, 1.0D);

            for (LivingEntity living : world.getEntitiesByClass(
                    LivingEntity.class,
                    this.getBoundingBox().expand(5.2D, 3.0D, 5.2D),
                    e -> e != this && e.isAlive() && !e.isSpectator()
                            && !(e instanceof CasaJoseTorresMobEntity)
                            && !(e instanceof JoseTorresEntity)
                            && !CharlieEpsteinSummonHelper.isEpsteinSummon(e)
            )) {
                if (living instanceof PlayerEntity player && !BossScalingHelper.isValidCombatPlayer(player)) {
                    continue;
                }
                if (this.squaredDistanceTo(living) > 5.2D * 5.2D) {
                    continue;
                }
                living.damage(world, this.getDamageSources().mobAttack(this), getScaledSpecialDamage(8.5F));
                Vec3d away = living.getPos().subtract(this.getPos());
                Vec3d horiz = new Vec3d(away.x, 0.0D, away.z);
                if (horiz.lengthSquared() < 1.0E-4D) {
                    horiz = new Vec3d(1.0D, 0.0D, 0.0D);
                } else {
                    horiz = horiz.normalize();
                }
                living.addVelocity(horiz.x * 0.85D, 0.30D, horiz.z * 0.85D);
                if (living instanceof ServerPlayerEntity sp) {
                    sp.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(sp));
                }
            }
        }
    }

    @Override
    public boolean tryAttack(ServerWorld world, Entity target) {
        boolean attacked = super.tryAttack(world, target);
        if (attacked) {
            this.triggerAnim("controller", "attack");
            if (this.member == Member.TIA_KARI) {
                Vec3d away = target.getPos().subtract(this.getPos());
                Vec3d horiz = new Vec3d(away.x, 0.0D, away.z);
                if (horiz.lengthSquared() > 1.0E-4D) {
                    horiz = horiz.normalize().multiply(0.35D);
                    target.addVelocity(horiz.x, 0.14D, horiz.z);
                    if (target instanceof ServerPlayerEntity sp) {
                        sp.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(sp));
                    }
                }
                this.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.0F, 1.05F);
            } else if (this.member == Member.GRUPO_FIRME) {
                this.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 1.0F, 0.82F);
                this.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 0.9F, 0.95F);
            } else {
                this.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 0.95F, 1.15F);
            }
        }
        return attacked;
    }

    @Override
    protected void dropLoot(ServerWorld world, DamageSource damageSource, boolean causedByPlayer) {
        super.dropLoot(world, damageSource, causedByPlayer);
        switch (this.member) {
            case GUSGRI -> {
                if (this.random.nextFloat() < 0.07F) {
                    this.dropStack(world, new ItemStack(ModItem.PODCAST_HEADPHONES));
                }
                if (this.random.nextFloat() < 0.07F) {
                    this.dropStack(world, new ItemStack(ModBlocks.PODCAST_MICROPHONE));
                }
                if (this.random.nextFloat() < 0.32F) {
                    this.dropStack(world, new ItemStack(ModItem.MANGO, 1 + this.random.nextInt(2)));
                }
                if (this.random.nextFloat() < 0.25F) {
                    this.dropStack(world, new ItemStack(Items.GOLD_NUGGET, 1 + this.random.nextInt(3)));
                }
            }
            case TIA_KARI -> {
                if (this.random.nextFloat() < 0.08F) {
                    this.dropStack(world, new ItemStack(ModItem.MEXICO_GREEN_SHIRT));
                }
                if (this.random.nextFloat() < 0.35F) {
                    this.dropStack(world, new ItemStack(ModItem.MANGO, 1 + this.random.nextInt(2)));
                }
                if (this.random.nextFloat() < 0.15F) {
                    this.dropStack(world, new ItemStack(Items.EMERALD, 1));
                }
            }
            case CARLITA -> {
                if (this.random.nextFloat() < 0.08F) {
                    this.dropStack(world, new ItemStack(ModItem.MEXICO_WHITE_SHIRT));
                }
                if (this.random.nextFloat() < 0.55F) {
                    this.dropStack(world, new ItemStack(ModItem.MANGO, 1 + this.random.nextInt(2)));
                }
                if (this.random.nextFloat() < 0.25F) {
                    this.dropStack(world, new ItemStack(Items.GOLD_NUGGET, 1 + this.random.nextInt(3)));
                }
            }
            case GRUPO_FIRME -> {
                if (this.random.nextFloat() < 0.08F) {
                    this.dropStack(world, new ItemStack(ModItem.GRUPO_FIRME_HAT));
                }
                if (this.random.nextFloat() < 0.05F) {
                    this.dropStack(world, new ItemStack(ModBlocks.PODCAST_MICROPHONE));
                }
                if (this.random.nextFloat() < 0.08F) {
                    this.dropStack(world, new ItemStack(ModItem.KILO_DE_TORTILLAS, 1));
                }
                if (this.random.nextFloat() < 0.32F) {
                    this.dropStack(world, new ItemStack(ModItem.MANGO, 1 + this.random.nextInt(2)));
                }
                if (this.random.nextFloat() < 0.12F) {
                    this.dropStack(world, new ItemStack(Items.GOLD_INGOT, 1));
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
        this.playSound(SoundEvents.ENTITY_ZOMBIE_STEP, 0.16F, 1.0F);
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
