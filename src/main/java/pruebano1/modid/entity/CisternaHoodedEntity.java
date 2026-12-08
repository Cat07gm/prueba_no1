package pruebano1.modid.entity;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.network.SprayPaintSplatterPayload;
import pruebano1.modid.world.CisternaStructure;
import pruebano1.modid.world.HordeMobHelper;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CisternaHoodedEntity extends HostileEntity implements GeoEntity {

    public enum Variant {
        MOLOTOV(52.0D, 10.0D, 0.23D, 11.0D, 0.068D),
        SIGN(60.0D, 13.0D, 0.24D, 12.5D, 0.075D),
        PEPPER_GAS(50.0D, 10.0D, 0.25D, 10.5D, 0.078D),
        BLOATED_BOMBER(44.0D, 7.0D, 0.08D, 2.0D, 0.038D),
        FEMINISTA(54.0D, 11.0D, 0.29D, 11.5D, 0.092D);

        final double baseHealth;
        final double baseArmor;
        final double moveSpeed;
        final double baseDamage;
        final double swimImpulse;

        Variant(double baseHealth, double baseArmor, double moveSpeed, double baseDamage, double swimImpulse) {
            this.baseHealth = baseHealth;
            this.baseArmor = baseArmor;
            this.moveSpeed = moveSpeed;
            this.baseDamage = baseDamage;
            this.swimImpulse = swimImpulse;
        }
    }

    private static final Identifier DEPTH_HEALTH_MOD = Identifier.of(Prueba_no1.MOD_ID, "cisterna_depth_hp");
    private static final Identifier DEPTH_DAMAGE_MOD = Identifier.of(Prueba_no1.MOD_ID, "cisterna_depth_dmg");
    private static final Identifier DEPTH_ARMOR_MOD = Identifier.of(Prueba_no1.MOD_ID, "cisterna_depth_armor");

    private static final Set<UUID> INSTAKILL_BYPASS_DOWNED = ConcurrentHashMap.newKeySet();

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation SWIM_ANIM = RawAnimation.begin().thenLoop("swim");
    private static final RawAnimation FLY_ANIM = RawAnimation.begin().thenLoop("fly");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");
    private static final DustParticleEffect GAS_PARTICLE = new DustParticleEffect(0xF97316, 1.35F);
    private static final DustParticleEffect SPRAY_PURPLE_PARTICLE = new DustParticleEffect(0xA855F7, 1.35F);
    private static final DustParticleEffect SPRAY_MAGENTA_PARTICLE = new DustParticleEffect(0xEC4899, 1.15F);

    private final Variant variant;
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private int depthTier = 0;
    private int specialCooldown = 40;
    private int feministaWhirlpoolCooldown = 30;
    private boolean detonated = false;

    public CisternaHoodedEntity(EntityType<? extends HostileEntity> entityType, World world, Variant variant) {
        super(entityType, world);
        this.variant = variant;
        this.experiencePoints = 10;
        if (variant == Variant.BLOATED_BOMBER) {
            this.setNoGravity(true);
        }
    }

    public static CisternaHoodedEntity createMolotov(EntityType<? extends HostileEntity> type, World world) {
        return new CisternaHoodedEntity(type, world, Variant.MOLOTOV);
    }

    public static CisternaHoodedEntity createSign(EntityType<? extends HostileEntity> type, World world) {
        return new CisternaHoodedEntity(type, world, Variant.SIGN);
    }

    public static CisternaHoodedEntity createPepperGas(EntityType<? extends HostileEntity> type, World world) {
        return new CisternaHoodedEntity(type, world, Variant.PEPPER_GAS);
    }

    public static CisternaHoodedEntity createBloated(EntityType<? extends HostileEntity> type, World world) {
        return new CisternaHoodedEntity(type, world, Variant.BLOATED_BOMBER);
    }

    public static CisternaHoodedEntity createFeminista(EntityType<? extends HostileEntity> type, World world) {
        return new CisternaHoodedEntity(type, world, Variant.FEMINISTA);
    }

    public static boolean isBypassingDownedState(PlayerEntity player) {
        return player != null && INSTAKILL_BYPASS_DOWNED.contains(player.getUuid());
    }

    public static void clearServerCaches() {
        INSTAKILL_BYPASS_DOWNED.clear();
    }

    public static void popTotemOrInstakillWithoutArmorDamage(
            ServerWorld world,
            LivingEntity attacker,
            PlayerEntity player,
            DamageSource shieldCheckSource,
            double knockbackHoriz
    ) {
        if (player.blockedByShield(shieldCheckSource)) {
            ItemStack activeShield = player.getActiveItem();
            if (!activeShield.isEmpty()) {
                activeShield.damage(8, player, getSlotForHand(player.getActiveHand()));
                player.disableShield(activeShield.copy());
            }
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ITEM_SHIELD_BLOCK, SoundCategory.PLAYERS, 1.2F, 0.85F);
            applyOutwardKnockback(attacker, player, knockbackHoriz, 0.35D);
            return;
        }

        DamageSource bypassArmorSrc = world.getDamageSources().sonicBoom(attacker);
        float lethalAmount = Math.max(250.0F, (player.getHealth() + player.getAbsorptionAmount()) * 8.0F + 50.0F);
        UUID uuid = player.getUuid();
        INSTAKILL_BYPASS_DOWNED.add(uuid);
        try {
            player.damage(world, bypassArmorSrc, lethalAmount);
        } finally {
            INSTAKILL_BYPASS_DOWNED.remove(uuid);
        }

        if (player.isAlive()) {
            applyOutwardKnockback(attacker, player, knockbackHoriz, 0.38D);
        }
    }

    public static void popTotemOrInstakillUnblockable(
            ServerWorld world,
            LivingEntity attacker,
            PlayerEntity player,
            double knockbackHoriz
    ) {
        if (player == null || !player.isAlive() || player.isCreative() || player.isSpectator()) {
            return;
        }
        player.timeUntilRegen = 0;
        DamageSource bypassSrc = world.getDamageSources().sonicBoom(attacker);
        float lethalAmount = Math.max(2000.0F, (player.getHealth() + player.getAbsorptionAmount() + player.getMaxHealth()) * 20.0F + 500.0F);
        UUID uuid = player.getUuid();
        INSTAKILL_BYPASS_DOWNED.add(uuid);
        try {
            player.damage(world, bypassSrc, lethalAmount);
        } finally {
            INSTAKILL_BYPASS_DOWNED.remove(uuid);
        }

        if (player.isAlive() && knockbackHoriz > 0.0D && attacker != null) {
            applyOutwardKnockback(attacker, player, knockbackHoriz, 0.38D);
        }
    }

    private static void applyOutwardKnockback(LivingEntity source, PlayerEntity player, double horizStrength, double vertY) {
        Vec3d away = player.getPos().subtract(source.getPos());
        Vec3d horiz = new Vec3d(away.x, 0.0D, away.z);
        if (horiz.lengthSquared() <= 1.0E-4D) {
            horiz = new Vec3d(0.0D, 0.0D, 1.0D);
        }
        Vec3d kb = horiz.normalize().multiply(horizStrength);
        player.addVelocity(kb.x, vertY, kb.z);
        if (player instanceof ServerPlayerEntity sp) {
            sp.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(sp));
        }
    }

    public Variant getVariant() {
        return this.variant;
    }

    public int getDepthTier() {
        return this.depthTier;
    }

    public void setDepthTier(int tier) {
        this.depthTier = MathHelper.clamp(tier, 0, 5);
        applyDepthScaling();
    }

    private void applyDepthScaling() {
        double mult = this.depthTier * 0.10D;
        EntityAttributeInstance hpAttr = this.getAttributeInstance(EntityAttributes.MAX_HEALTH);
        if (hpAttr != null) {
            hpAttr.removeModifier(DEPTH_HEALTH_MOD);
            if (mult > 0.0D) {
                hpAttr.addPersistentModifier(new EntityAttributeModifier(
                        DEPTH_HEALTH_MOD, mult, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE
                ));
            }
            this.setHealth(this.getMaxHealth());
        }
        EntityAttributeInstance dmgAttr = this.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE);
        if (dmgAttr != null) {
            dmgAttr.removeModifier(DEPTH_DAMAGE_MOD);
            if (mult > 0.0D) {
                dmgAttr.addPersistentModifier(new EntityAttributeModifier(
                        DEPTH_DAMAGE_MOD, mult, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE
                ));
            }
        }
        EntityAttributeInstance armorAttr = this.getAttributeInstance(EntityAttributes.ARMOR);
        if (armorAttr != null) {
            armorAttr.removeModifier(DEPTH_ARMOR_MOD);
            if (this.depthTier > 0) {
                armorAttr.addPersistentModifier(new EntityAttributeModifier(
                        DEPTH_ARMOR_MOD, this.depthTier, EntityAttributeModifier.Operation.ADD_VALUE
                ));
            }
        }
    }

    public static DefaultAttributeContainer.Builder createAttributes(Variant variant) {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, variant.baseHealth)
                .add(EntityAttributes.ARMOR, variant.baseArmor)
                .add(EntityAttributes.MOVEMENT_SPEED, variant.moveSpeed)
                .add(EntityAttributes.ATTACK_DAMAGE, variant.baseDamage)
                .add(EntityAttributes.FOLLOW_RANGE, 44.0D)
                .add(EntityAttributes.STEP_HEIGHT, 1.1D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, variant == Variant.BLOATED_BOMBER ? 0.85D : 0.20D);
    }

    @Override
    protected void initGoals() {
        if (this.variant != Variant.BLOATED_BOMBER && this.variant != Variant.MOLOTOV) {
            this.goalSelector.add(2, new MeleeAttackGoal(this, 1.08D, true));
        }
        if (this.variant != Variant.BLOATED_BOMBER) {
            this.goalSelector.add(3, new WanderAroundFarGoal(this, 0.85D));
        }
        this.goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 24.0F));
        this.goalSelector.add(5, new LookAroundGoal(this));

        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true, BossScalingHelper::isValidCombatTarget));
    }

    @Override
    public boolean canHaveStatusEffect(StatusEffectInstance effect) {
        if (effect.getEffectType() == StatusEffects.WITHER || effect.getEffectType() == StatusEffects.POISON) {
            return false;
        }
        return super.canHaveStatusEffect(effect);
    }

    @Override
    public boolean isPushedByFluids() {
        return false;
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        this.setAir(this.getMaxAir());

        boolean bossCinematic = ActiveBossTracker.hasServerBoss(
                world, DamaDelAbismoEntity.class, this.getBlockPos(), 260.0D, DamaDelAbismoEntity::isInAnyCinematic
        );
        if (bossCinematic) {
            this.getNavigation().stop();
            this.setVelocity(Vec3d.ZERO);
            return;
        }

        if (this.specialCooldown > 0) {
            this.specialCooldown--;
        }
        if (this.feministaWhirlpoolCooldown > 0) {
            this.feministaWhirlpoolCooldown--;
        }

        LivingEntity target = this.getTarget();
        if (target == null || !BossScalingHelper.isValidCombatPlayer(target)) {
            this.setTarget(null);
            PlayerEntity nearest = BossScalingHelper.findClosestValidPlayer(world, this, 42.0D);
            if (nearest != null) {
                this.setTarget(nearest);
                target = nearest;
            } else {
                target = null;
            }
        }

        if (target == null || !target.isAlive()) {
            if (this.variant == Variant.BLOATED_BOMBER) {
                this.setNoGravity(true);
                this.fallDistance = 0.0F;
                this.setVelocity(new Vec3d(0.0D, Math.sin((this.age + this.getId()) * 0.07D) * 0.012D, 0.0D));
                this.velocityModified = true;
            } else if (this.isSubmergedInWater()) {
                this.setVelocity(this.getVelocity().multiply(0.75D).add(0.0D, 0.025D, 0.0D));
                this.velocityModified = true;
            }
            return;
        }

        this.getLookControl().lookAt(target, 30.0F, 30.0F);
        double distSq = this.squaredDistanceTo(target);
        double scaledDmg = Math.max(this.variant.baseDamage, this.getAttributeValue(EntityAttributes.ATTACK_DAMAGE));
        if ((this.age + this.getId()) % 10 == 0 || this.cachedLosTargetId != target.getId()) {
            this.cachedLosTargetId = target.getId();
            this.cachedCanSee = this.canSee(target);
        }
        boolean los = this.cachedCanSee;

        if (this.isTouchingWater() && this.variant != Variant.BLOATED_BOMBER) {
            Vec3d toTarget = target.getPos().add(0.0D, 0.55D, 0.0D).subtract(this.getPos());
            Vec3d desiredImpulse = Vec3d.ZERO;
            if (toTarget.lengthSquared() > 0.16D) {
                Vec3d dir = toTarget.normalize();
                if (this.variant == Variant.MOLOTOV) {
                    if (distSq < 8.0D * 8.0D && los) {
                        desiredImpulse = dir.multiply(-this.variant.swimImpulse);
                    } else if (distSq > 13.5D * 13.5D || !los) {
                        desiredImpulse = dir.multiply(this.variant.swimImpulse);
                    } else {
                        desiredImpulse = new Vec3d(0.0D, Math.sin((this.age + this.getId()) * 0.1D) * 0.01D, 0.0D);
                    }
                } else if (distSq > 2.2D * 2.2D) {
                    desiredImpulse = dir.multiply(this.variant.swimImpulse);
                }
            }
            Vec3d nextVel = this.getVelocity().multiply(0.52D).add(desiredImpulse);
            double maxWaterSpeed = (this.variant == Variant.FEMINISTA) ? 0.20D : 0.17D;
            if (nextVel.lengthSquared() > maxWaterSpeed * maxWaterSpeed) {
                nextVel = nextVel.normalize().multiply(maxWaterSpeed);
            }
            this.setVelocity(nextVel);
            this.velocityModified = true;
        }

        switch (this.variant) {
            case BLOATED_BOMBER -> tickBloatedBomber(world, target, distSq);
            case MOLOTOV -> tickMolotov(world, target, distSq, los, (float) scaledDmg);
            case PEPPER_GAS -> tickPepperGas(world, target, distSq, los, (float) scaledDmg);
            case SIGN, FEMINISTA -> tickMeleeUnderwater(world, target, distSq);
        }
    }

    private void tickMeleeUnderwater(ServerWorld world, LivingEntity target, double distSq) {
        if (this.isTouchingWater() && distSq <= 6.25D && this.specialCooldown <= 0) {
            if (this.tryAttack(world, target)) {
                this.specialCooldown = (this.variant == Variant.FEMINISTA) ? 18 : 26;
            }
        }
        if (this.variant == Variant.FEMINISTA && this.isTouchingWater() && distSq <= 6.8D && this.feministaWhirlpoolCooldown <= 0) {
            this.feministaWhirlpoolCooldown = 40;
            world.spawnParticles(ParticleTypes.BUBBLE_COLUMN_UP, target.getX(), target.getY() + 0.5D, target.getZ(),
                    14, 0.45D, 0.4D, 0.45D, 0.04D);
            world.spawnParticles(ParticleTypes.CRIT, target.getX(), target.getBodyY(0.5D), target.getZ(),
                    8, 0.35D, 0.35D, 0.35D, 0.05D);
            if (target instanceof PlayerEntity p) {
                p.setAir(Math.max(-20, p.getAir() - 25));
                Vec3d tangent = target.getPos().subtract(this.getPos());
                Vec3d side = new Vec3d(-tangent.z, 0.0D, tangent.x);
                if (side.lengthSquared() > 1.0E-4D) {
                    Vec3d spinKb = side.normalize().multiply(0.45D);
                    p.addVelocity(spinKb.x, 0.05D, spinKb.z);
                    if (p instanceof ServerPlayerEntity sp) {
                        sp.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(sp));
                    }
                }
            }
        }
    }

    private int cachedLosTargetId = -1;
    private boolean cachedCanSee = false;

    private void tickMolotov(ServerWorld world, LivingEntity target, double distSq, boolean los, float damage) {
        if (!this.isTouchingWater()) {
            boolean repath = (this.age + this.getId()) % 5 == 0 || this.getNavigation().isIdle();
            if (distSq > 14.0D * 14.0D || !los) {
                if (repath) {
                    this.getNavigation().startMovingTo(target, 1.0D);
                }
            } else if (distSq < 8.5D * 8.5D && los) {
                if (repath) {
                    Vec3d away = this.getPos().subtract(target.getPos());
                    Vec3d horiz = new Vec3d(away.x, 0.0D, away.z);
                    if (horiz.lengthSquared() > 1.0E-4D) {
                        Vec3d dest = this.getPos().add(horiz.normalize().multiply(6.0D));
                        this.getNavigation().startMovingTo(dest.x, dest.y, dest.z, 1.12D);
                    }
                }
            } else {
                this.getNavigation().stop();
                double strafeSign = ((this.age / 50) % 2 == 0) ? 1.0D : -1.0D;
                Vec3d toward = target.getPos().subtract(this.getPos());
                Vec3d side = new Vec3d(-toward.z, 0.0D, toward.x);
                if (side.lengthSquared() > 1.0E-4D) {
                    Vec3d strafeDest = this.getPos().add(side.normalize().multiply(2.8D * strafeSign));
                    this.getMoveControl().moveTo(strafeDest.x, strafeDest.y, strafeDest.z, 0.72D);
                }
            }
        }

        if (this.specialCooldown <= 0 && distSq <= 22.0D * 22.0D && los) {
            boolean inWater = this.isTouchingWater() || target.isTouchingWater();
            MolotovProjectileEntity bottle = new MolotovProjectileEntity(world, this, damage);
            bottle.setUnderwaterChemical(inWater);
            double dx = target.getX() - this.getX();
            double dy = target.getBodyY(0.4D) - this.getEyeY();
            double dz = target.getZ() - this.getZ();
            double horiz = Math.sqrt(dx * dx + dz * dz);
            float speed = inWater ? 1.32F : 1.12F;
            bottle.setVelocity(dx, dy + horiz * (inWater ? 0.18D : 0.22D), dz, speed, 3.0F);
            world.spawnEntity(bottle);
            this.triggerAnim("controller", "attack");
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    inWater ? SoundEvents.ENTITY_WITCH_THROW : SoundEvents.ENTITY_SNOWBALL_THROW,
                    SoundCategory.HOSTILE, 1.0F, inWater ? 0.65F : 0.75F);
            this.specialCooldown = 160;
        }
    }

    private void tickPepperGas(ServerWorld world, LivingEntity target, double distSq, boolean los, float damage) {
        if (this.specialCooldown > 0 || distSq > 4.8D * 4.8D || !los) {
            return;
        }
        this.triggerAnim("controller", "attack");
        this.specialCooldown = 70;

        boolean inWater = this.isTouchingWater();
        Vec3d origin = this.getEyePos();
        Vec3d diff = target.getEyePos().subtract(origin);
        Vec3d forward = diff.lengthSquared() > 1.0E-4D ? diff.normalize() : new Vec3d(0.0D, 0.0D, 1.0D);

        if (inWater) {
            for (int i = 0; i < 20; i++) {
                double step = 0.4D + (i / 20.0D) * 3.4D;
                Vec3d p = origin.add(forward.multiply(step));
                world.spawnParticles(ParticleTypes.SQUID_INK, p.x, p.y, p.z, 2, 0.35D, 0.3D, 0.35D, 0.02D);
                world.spawnParticles(ParticleTypes.BUBBLE_POP, p.x, p.y, p.z, 2, 0.35D, 0.3D, 0.35D, 0.03D);
            }
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_GLOW_SQUID_SQUIRT, SoundCategory.HOSTILE, 1.0F, 0.72F);

            Box cloudBox = new Box(target.getBlockPos()).expand(2.6D);
            for (PlayerEntity p : world.getEntitiesByClass(PlayerEntity.class, cloudBox, BossScalingHelper::isValidCombatPlayer)) {
                if (p.squaredDistanceTo(this) <= 5.2D * 5.2D) {
                    p.damage(world, this.getDamageSources().mobAttack(this), damage * 0.85F);
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 100, 0));
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 0));
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 80, 0));
                    p.setAir(Math.max(-20, p.getAir() - 45));
                }
            }
        } else {
            for (int i = 0; i < 24; i++) {
                double step = 0.4D + (i / 24.0D) * 3.8D;
                Vec3d p = origin.add(forward.multiply(step));
                world.spawnParticles(
                        GAS_PARTICLE,
                        p.x + (this.random.nextDouble() - 0.5D) * 0.8D,
                        p.y + (this.random.nextDouble() - 0.5D) * 0.6D,
                        p.z + (this.random.nextDouble() - 0.5D) * 0.8D,
                        2, 0.1D, 0.1D, 0.1D, 0.02D
                );
            }
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_BREEZE_SHOOT, SoundCategory.HOSTILE, 0.9F, 1.35F);

            Box sprayBox = new Box(target.getBlockPos()).expand(2.6D);
            for (PlayerEntity p : world.getEntitiesByClass(PlayerEntity.class, sprayBox, BossScalingHelper::isValidCombatPlayer)) {
                if (p.squaredDistanceTo(this) <= 5.2D * 5.2D) {
                    p.damage(world, this.getDamageSources().mobAttack(this), damage);
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 100, 0));
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1));
                }
            }
        }
    }

    private void tickBloatedBomber(ServerWorld world, LivingEntity target, double distSq) {
        this.setNoGravity(true);
        this.fallDistance = 0.0F;

        boolean groundDirectlyBelow = !world.getBlockState(this.getBlockPos().down())
                .getCollisionShape(world, this.getBlockPos().down()).isEmpty();
        boolean lowCanopyOverhead = !this.isTouchingWater() && (
                !world.isSpaceEmpty(this, this.getBoundingBox().offset(0.0D, 0.75D, 0.0D))
                || !world.getBlockState(target.getBlockPos().up(2)).getCollisionShape(world, target.getBlockPos().up(2)).isEmpty()
                || !world.getBlockState(target.getBlockPos().up(3)).getCollisionShape(world, target.getBlockPos().up(3)).isEmpty()
        );
        double hoverOffset = lowCanopyOverhead ? 0.12D : (groundDirectlyBelow ? 1.15D : 0.75D);
        Vec3d desired = target.getPos().add(0.0D, hoverOffset, 0.0D);
        Vec3d toTarget = desired.subtract(this.getPos());

        if (toTarget.lengthSquared() > 0.01D) {
            double bob = Math.sin((this.age + this.getId()) * 0.07D) * 0.012D;
            double flySpeed = this.isTouchingWater() ? 0.038D : 0.048D;
            Vec3d vel = toTarget.normalize().multiply(flySpeed);
            this.setVelocity(vel.x, vel.y + bob, vel.z);
            this.velocityModified = true;
        }

        if (this.age % 8 == 0) {
            world.spawnParticles(
                    this.isTouchingWater() ? ParticleTypes.BUBBLE : ParticleTypes.SMOKE,
                    this.getX(), this.getBodyY(0.5D), this.getZ(),
                    2, 0.35D, 0.45D, 0.35D, 0.01D
            );
        }

        if (distSq <= 1.95D * 1.95D) {
            detonateBloatedBomber(world);
        }
    }

    private void detonateBloatedBomber(ServerWorld world) {
        if (this.detonated) {
            return;
        }
        this.detonated = true;

        if (this.isTouchingWater()) {
            world.spawnParticles(ParticleTypes.BUBBLE_POP, this.getX(), this.getBodyY(0.5D), this.getZ(), 35, 1.0D, 0.8D, 1.0D, 0.08D);
            world.spawnParticles(ParticleTypes.SQUID_INK, this.getX(), this.getBodyY(0.5D), this.getZ(), 16, 0.8D, 0.6D, 0.8D, 0.04D);
            world.spawnParticles(ParticleTypes.EXPLOSION, this.getX(), this.getBodyY(0.5D), this.getZ(), 6, 0.7D, 0.5D, 0.7D, 0.03D);
            world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 2.0F, 0.50F);
        } else {
            world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getBodyY(0.5D), this.getZ(), 2, 0.45D, 0.45D, 0.45D, 0.0D);
            world.spawnParticles(ParticleTypes.EXPLOSION, this.getX(), this.getBodyY(0.5D), this.getZ(), 8, 0.8D, 0.6D, 0.8D, 0.05D);
            world.spawnParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getBodyY(0.5D), this.getZ(), 14, 0.7D, 0.6D, 0.7D, 0.04D);
            world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 2.0F, 0.65F);
        }

        DamageSource shieldCheckSrc = world.getDamageSources().explosion(this, this);
        Box blastBox = this.getBoundingBox().expand(2.8D);
        for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class, blastBox, BossScalingHelper::isValidCombatPlayer)) {
            if (player.squaredDistanceTo(this) <= 3.1D * 3.1D) {
                popTotemOrInstakillWithoutArmorDamage(world, this, player, shieldCheckSrc, 1.05D);
            }
        }
        this.discard();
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
        if (attacker instanceof CisternaHoodedEntity
                || attacker instanceof BetitoEntity
                || attacker instanceof DamaDelAbismoEntity) {
            return false;
        }
        return super.damage(world, source, amount);
    }

    @Override
    public boolean tryAttack(ServerWorld world, Entity target) {
        boolean attacked = super.tryAttack(world, target);
        if (attacked) {
            this.triggerAnim("controller", "attack");
            if (this.variant == Variant.SIGN && target instanceof LivingEntity living) {
                Vec3d away = living.getPos().subtract(this.getPos());
                Vec3d horiz = new Vec3d(away.x, 0.0D, away.z);
                if (this.isTouchingWater()) {
                    if (horiz.lengthSquared() > 1.0E-4D) {
                        Vec3d drag = horiz.normalize().multiply(0.45D);
                        living.addVelocity(drag.x, -0.28D, drag.z);
                    } else {
                        living.addVelocity(0.0D, -0.28D, 0.0D);
                    }
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 45, 0));
                    world.spawnParticles(ParticleTypes.BUBBLE_POP, living.getX(), living.getBodyY(0.5D), living.getZ(),
                            10, 0.4D, 0.4D, 0.4D, 0.04D);
                    world.playSound(null, this.getX(), this.getY(), this.getZ(),
                            SoundEvents.ITEM_SHIELD_BLOCK, SoundCategory.HOSTILE, 1.0F, 0.55F);
                } else {
                    if (horiz.lengthSquared() > 1.0E-4D) {
                        Vec3d push = horiz.normalize().multiply(0.9D);
                        living.addVelocity(push.x, 0.25D, push.z);
                    }
                    world.playSound(null, this.getX(), this.getY(), this.getZ(),
                            SoundEvents.ITEM_SHIELD_BLOCK, SoundCategory.HOSTILE, 1.0F, 0.8F);
                }
                if (living instanceof ServerPlayerEntity sp) {
                    sp.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(sp));
                }
            } else if (this.variant == Variant.FEMINISTA && target instanceof LivingEntity living) {
                float pitchShift = world.random.nextFloat();
                world.playSound(
                        null,
                        this.getX(),
                        this.getEyeY(),
                        this.getZ(),
                        SoundEvents.BLOCK_FIRE_EXTINGUISH,
                        SoundCategory.HOSTILE,
                        0.90F,
                        1.85F + pitchShift * 0.20F
                );
                world.playSound(
                        null,
                        this.getX(),
                        this.getEyeY(),
                        this.getZ(),
                        SoundEvents.ENTITY_BREEZE_SHOOT,
                        SoundCategory.HOSTILE,
                        0.65F,
                        1.90F + pitchShift * 0.15F
                );

                Vec3d start = this.getEyePos();
                Vec3d end = living.getEyePos();
                Vec3d span = end.subtract(start);
                for (int i = 1; i <= 10; i++) {
                    double t = i / 10.0D;
                    double px = start.x + span.x * t + (world.random.nextDouble() - 0.5D) * 0.35D;
                    double py = start.y + span.y * t + (world.random.nextDouble() - 0.5D) * 0.28D;
                    double pz = start.z + span.z * t + (world.random.nextDouble() - 0.5D) * 0.35D;
                    world.spawnParticles(SPRAY_PURPLE_PARTICLE, px, py, pz, 1, 0.04D, 0.04D, 0.04D, 0.0D);
                    if (i % 2 == 0) {
                        world.spawnParticles(SPRAY_MAGENTA_PARTICLE, px, py, pz, 1, 0.05D, 0.05D, 0.05D, 0.0D);
                    }
                }
                if (this.isTouchingWater()) {
                    world.spawnParticles(ParticleTypes.BUBBLE_POP, living.getX(), living.getEyeY(), living.getZ(),
                            8, 0.35D, 0.3D, 0.35D, 0.03D);
                }

                if (living instanceof ServerPlayerEntity sp) {
                    ServerPlayNetworking.send(sp, new SprayPaintSplatterPayload(100, world.random.nextInt()));
                }
            }
        }
        return attacked;
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        if (this.variant == Variant.BLOATED_BOMBER) {
            return false;
        }
        return super.handleFallDamage(fallDistance, damageMultiplier, damageSource);
    }

    @Override
    protected void dropLoot(ServerWorld world, DamageSource damageSource, boolean causedByPlayer) {
        super.dropLoot(world, damageSource, causedByPlayer);
        boolean highDepthOrOutside = this.depthTier >= 4 || !CisternaStructure.isPosInCisterna(world, this.getBlockPos());
        if (highDepthOrOutside) {
            if (this.depthTier >= 5 || !CisternaStructure.isPosInCisterna(world, this.getBlockPos())) {
                this.dropStack(world, new ItemStack(ModItem.ESENCIA_BUSCADORA, 1 + this.random.nextInt(2)));
            } else if (this.random.nextFloat() < 0.80F) {
                this.dropStack(world, new ItemStack(ModItem.ESENCIA_BUSCADORA, 1));
            }
        }
        if (this.random.nextFloat() < 0.22F) {
            this.dropStack(world, new ItemStack(ModItem.KILO_DE_TORTILLAS, 1));
        }
        if (this.variant == Variant.MOLOTOV && this.random.nextFloat() < 0.18F) {
            this.dropStack(world, new ItemStack(ModItem.MOLOTOV_COCKTAIL, 1));
        }
        if (this.random.nextFloat() < 0.16F) {
            this.dropStack(world, new ItemStack(ModItem.TONY_COIN, 1));
        }
        if (this.getCommandTags().contains(HordeMobHelper.HORDE_ELITE_TAG)) {
            this.dropStack(world, new ItemStack(ModItem.TONY_COIN, 1 + this.random.nextInt(2)));
            if (this.random.nextFloat() < 0.45F) {
                this.dropStack(world, new ItemStack(ModItem.BOTIQUIN_TACTICO, 1));
            }
        }
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("DepthTier", this.depthTier);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("DepthTier")) {
            setDepthTier(nbt.getInt("DepthTier"));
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
        this.playSound(SoundEvents.ENTITY_ZOMBIE_STEP, 0.15F, 1.0F);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 4, state -> {
            if (this.variant == Variant.BLOATED_BOMBER) {
                return state.setAndContinue(this.isTouchingWater() ? SWIM_ANIM : FLY_ANIM);
            }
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
