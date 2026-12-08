package pruebano1.modid.entity;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.LootableContainerBlockEntity;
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
import net.minecraft.fluid.FluidState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.DamageTypeTags;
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
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.world.AntiLonTerryDungeonManager;
import pruebano1.modid.world.CisternaPiece;
import pruebano1.modid.world.CisternaStructure;
import pruebano1.modid.world.CisternaWorldState;
import pruebano1.modid.world.DrafteaCasinoManager;
import pruebano1.modid.world.HordeMobHelper;
import pruebano1.modid.world.WhiteHousePrisonManager;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

public class BetitoEntity extends HostileEntity implements GeoEntity {

    private static final Identifier DEPTH_HEALTH_MOD = Identifier.of(Prueba_no1.MOD_ID, "betito_depth_hp");
    private static final Identifier DEPTH_DAMAGE_MOD = Identifier.of(Prueba_no1.MOD_ID, "betito_depth_dmg");
    private static final Identifier DEPTH_ARMOR_MOD = Identifier.of(Prueba_no1.MOD_ID, "betito_depth_armor");
    private static final Identifier ELITE_HEALTH_MOD = Identifier.of(Prueba_no1.MOD_ID, "betito_elite_hp");
    private static final Identifier ELITE_DAMAGE_MOD = Identifier.of(Prueba_no1.MOD_ID, "betito_elite_dmg");
    private static final Identifier ELITE_ARMOR_MOD = Identifier.of(Prueba_no1.MOD_ID, "betito_elite_armor");
    private static final Identifier ELITE_SPEED_MOD = Identifier.of(Prueba_no1.MOD_ID, "betito_elite_speed");
    private static final Identifier ELITE_SCALE_MOD = Identifier.of(Prueba_no1.MOD_ID, "betito_elite_scale");

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation VOMIT_ANIM = RawAnimation.begin().thenPlay("vomit");
    private static final RawAnimation CONTACT_BURST_ANIM = RawAnimation.begin().thenPlay("contact_burst");

    private static final DustParticleEffect TOXIC_GREEN_DUST = new DustParticleEffect(0x84CC16, 1.65F);
    private static final DustParticleEffect ABYSS_PURPLE_DUST = new DustParticleEffect(0x9333EA, 1.55F);

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int depthTier = 0;
    private boolean elite = false;
    private int vomitCooldown = 50;
    private int contactBurstCooldown = 0;
    private int vomitPauseTicks = 0;

    public BetitoEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
        this.experiencePoints = 35;
    }

    public static DefaultAttributeContainer.Builder createBetitoAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 140.0D)
                .add(EntityAttributes.ARMOR, 14.0D)
                .add(EntityAttributes.ARMOR_TOUGHNESS, 2.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.11D)
                .add(EntityAttributes.ATTACK_DAMAGE, 14.0D)
                .add(EntityAttributes.FOLLOW_RANGE, 44.0D)
                .add(EntityAttributes.STEP_HEIGHT, 1.25D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.95D);
    }

    public int getDepthTier() {
        return this.depthTier;
    }

    public boolean isElite() {
        return this.elite;
    }

    public void setElite(boolean elite) {
        this.elite = elite;
        applyEliteModifiers(true);
    }

    public void setDepthTier(int tier) {
        this.depthTier = MathHelper.clamp(tier, 0, 5);
        applyDepthScaling();
        if (this.elite) {
            applyEliteModifiers(true);
        }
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

    private void applyEliteModifiers(boolean healToFull) {
        applyAttributeModifier(
                EntityAttributes.MAX_HEALTH,
                ELITE_HEALTH_MOD,
                this.elite ? 2.0D : 0.0D,
                EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE
        );
        applyAttributeModifier(
                EntityAttributes.ATTACK_DAMAGE,
                ELITE_DAMAGE_MOD,
                this.elite ? 0.25D : 0.0D,
                EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE
        );
        applyAttributeModifier(
                EntityAttributes.ARMOR,
                ELITE_ARMOR_MOD,
                this.elite ? 4.0D : 0.0D,
                EntityAttributeModifier.Operation.ADD_VALUE
        );
        applyAttributeModifier(
                EntityAttributes.MOVEMENT_SPEED,
                ELITE_SPEED_MOD,
                this.elite ? 0.15D : 0.0D,
                EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE
        );
        applyAttributeModifier(
                EntityAttributes.SCALE,
                ELITE_SCALE_MOD,
                this.elite ? 0.12D : 0.0D,
                EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE
        );

        if (this.elite) {
            this.experiencePoints = 120;
            this.addCommandTag(HordeMobHelper.HORDE_ELITE_TAG);
            if (healToFull) {
                this.setHealth(this.getMaxHealth());
            } else {
                this.setHealth(Math.min(this.getHealth(), this.getMaxHealth()));
            }
        } else {
            this.experiencePoints = 35;
            this.removeCommandTag(HordeMobHelper.HORDE_ELITE_TAG);
        }
    }

    private void applyAttributeModifier(
            net.minecraft.registry.entry.RegistryEntry<net.minecraft.entity.attribute.EntityAttribute> attribute,
            Identifier id,
            double value,
            EntityAttributeModifier.Operation operation
    ) {
        EntityAttributeInstance instance = this.getAttributeInstance(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(id);
        if (value > 0.0D) {
            instance.addPersistentModifier(new EntityAttributeModifier(id, value, operation));
        }
    }

    @Override
    protected void initGoals() {
        // Sin SwimGoal: Betito no puede nadar y permanece hundido
        this.goalSelector.add(2, new MeleeAttackGoal(this, 0.95D, true));
        this.goalSelector.add(3, new WanderAroundFarGoal(this, 0.70D));
        this.goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 26.0F));
        this.goalSelector.add(5, new LookAroundGoal(this));

        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true, BossScalingHelper::isValidCombatTarget));
    }

    @Override
    public boolean isPushedByFluids() {
        return false;
    }

    @Override
    public boolean canHaveStatusEffect(StatusEffectInstance effect) {
        if (effect.getEffectType() == StatusEffects.POISON
                || effect.getEffectType() == StatusEffects.WITHER
                || effect.getEffectType() == StatusEffects.NAUSEA) {
            return false;
        }
        return super.canHaveStatusEffect(effect);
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

        if (this.vomitCooldown > 0) {
            this.vomitCooldown--;
        }
        if (this.contactBurstCooldown > 0) {
            this.contactBurstCooldown--;
        }
        if (this.vomitPauseTicks > 0) {
            this.vomitPauseTicks--;
            this.getNavigation().stop();
        }

        LivingEntity target = this.getTarget();
        if (target == null || !BossScalingHelper.isValidCombatPlayer(target)) {
            this.setTarget(null);
            PlayerEntity nearest = BossScalingHelper.findClosestValidPlayer(world, this, 44.0D);
            if (nearest != null) {
                this.setTarget(nearest);
                target = nearest;
            } else {
                target = null;
            }
        }

        if (this.isTouchingWater()) {
            Vec3d v = this.getVelocity();
            double downY = this.isOnGround() ? -0.05D : Math.min(v.y - 0.05D, -0.14D);
            double moveX = v.x * 0.45D;
            double moveZ = v.z * 0.45D;
            if (target != null && target.isAlive() && this.vomitPauseTicks <= 0) {
                Vec3d horiz = new Vec3d(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
                if (horiz.lengthSquared() > 1.0D) {
                    Vec3d step = horiz.normalize().multiply(0.045D);
                    moveX = step.x;
                    moveZ = step.z;
                }
            }
            this.setVelocity(moveX, downY, moveZ);
            this.velocityModified = true;
        }

        if (target == null || !target.isAlive()) {
            return;
        }

        this.getLookControl().lookAt(target, 25.0F, 25.0F);
        double distSq = this.squaredDistanceTo(target);

        if (this.elite && (this.age + this.getId()) % 6 == 0 && (this.horizontalCollision || distSq > 2.2D * 2.2D)) {
            breakPathObstacles(world, target);
        }

        if (this.contactBurstCooldown <= 0) {
            Box touchBox = this.getBoundingBox().expand(0.95D);
            boolean hasContact = false;
            for (PlayerEntity p : world.getEntitiesByClass(PlayerEntity.class, touchBox, BossScalingHelper::isValidCombatPlayer)) {
                if (p.squaredDistanceTo(this) <= 2.65D * 2.65D) {
                    hasContact = true;
                    break;
                }
            }
            if (hasContact) {
                triggerContactTotemBurst(world);
                return;
            }
        }

        // Vómito tóxico de largo alcance
        if (this.vomitCooldown <= 0 && distSq >= 4.0D * 4.0D && distSq <= 24.0D * 24.0D && this.canSee(target)) {
            spitToxicVomit(world, target);
            this.vomitCooldown = 90;
            this.vomitPauseTicks = 12;
        }
    }

    private void spitToxicVomit(ServerWorld world, LivingEntity target) {
        double scale = this.getAttributeValue(EntityAttributes.ATTACK_DAMAGE) / 14.0D;
        float vomitDmg = (float) (12.5D * Math.max(0.5D, scale));
        this.triggerAnim("controller", "vomit");

        world.playSound(null, this.getX(), this.getEyeY(), this.getZ(),
                SoundEvents.ENTITY_PLAYER_BURP, SoundCategory.HOSTILE, 1.3F, 0.55F);
        world.playSound(null, this.getX(), this.getEyeY(), this.getZ(),
                SoundEvents.ENTITY_SLIME_JUMP, SoundCategory.HOSTILE, 1.0F, 0.60F);

        double dx = target.getX() - this.getX();
        double dy = target.getBodyY(0.45D) - this.getEyeY();
        double dz = target.getZ() - this.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float speed = this.isTouchingWater() ? 1.35F : 1.15F;

        for (int i = -1; i <= 1; i++) {
            float dmg = (i == 0) ? vomitDmg : vomitDmg * 0.6F;
            float spread = (i == 0) ? 1.5F : 7.0F;
            BetitoVomitEntity glob = new BetitoVomitEntity(world, this, dmg);
            glob.setPosition(this.getX(), this.getEyeY() - 0.15D, this.getZ());
            glob.setVelocity(dx, dy + horiz * 0.20D, dz, speed, spread);
            world.spawnEntity(glob);
        }
    }

    private void triggerContactTotemBurst(ServerWorld world) {
        this.contactBurstCooldown = 100;
        this.triggerAnim("controller", "contact_burst");

        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 2.0F, 0.55F);
        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_RAVAGER_ROAR, SoundCategory.HOSTILE, 1.4F, 0.65F);

        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getBodyY(0.5D), this.getZ(), 1, 0.3D, 0.3D, 0.3D, 0.0D);
        world.spawnParticles(ParticleTypes.ITEM_SLIME, this.getX(), this.getBodyY(0.5D), this.getZ(), 36, 2.2D, 0.9D, 2.2D, 0.08D);
        world.spawnParticles(TOXIC_GREEN_DUST, this.getX(), this.getBodyY(0.5D), this.getZ(), 28, 2.3D, 0.8D, 2.3D, 0.0D);
        world.spawnParticles(ABYSS_PURPLE_DUST, this.getX(), this.getBodyY(0.5D), this.getZ(), 18, 2.2D, 0.8D, 2.2D, 0.0D);

        DamageSource shieldCheckSrc = world.getDamageSources().explosion(this, this);
        Box aoeBox = new Box(this.getPos().add(-4.6D, -2.5D, -4.6D), this.getPos().add(4.6D, 3.2D, 4.6D));
        for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class, aoeBox, BossScalingHelper::isValidCombatPlayer)) {
            if (player.squaredDistanceTo(this) <= 4.5D * 4.5D) {
                CisternaHoodedEntity.popTotemOrInstakillWithoutArmorDamage(world, this, player, shieldCheckSrc, 1.35D);
            }
        }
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
        if (attacker instanceof BetitoEntity || attacker instanceof CisternaHoodedEntity || attacker instanceof DamaDelAbismoEntity) {
            return false;
        }
        return super.damage(world, source, amount);
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    private void breakPathObstacles(ServerWorld world, LivingEntity target) {
        Vec3d forward = new Vec3d(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
        if (forward.lengthSquared() < 1.0E-4D) {
            Vec3d look = this.getRotationVec(1.0F);
            forward = new Vec3d(look.x, 0.0D, look.z);
        }
        if (forward.lengthSquared() < 1.0E-4D) {
            return;
        }
        Vec3d dir = forward.normalize();
        Box sweep = this.getBoundingBox().expand(0.35D, 0.0D, 0.35D).offset(dir.x * 0.45D, 0.0D, dir.z * 0.45D);
        int minX = MathHelper.floor(sweep.minX);
        int maxX = MathHelper.floor(sweep.maxX);
        int minY = MathHelper.ceil(sweep.minY - 0.05D);
        int maxY = MathHelper.floor(sweep.maxY + 0.30D);
        int minZ = MathHelper.floor(sweep.minZ);
        int maxZ = MathHelper.floor(sweep.maxZ);

        CisternaStructure.CisternaAnchor anchor = CisternaStructure.getOrResolveUniqueAnchor(world);
        if (anchor != null
                && Math.abs(this.getBlockX() - anchor.centerX()) <= CisternaPiece.ESTATE_RADIUS
                && Math.abs(this.getBlockZ() - anchor.centerZ()) <= CisternaPiece.ESTATE_RADIUS
                && this.getY() >= anchor.baseY() + 0.5D) {
            minY = Math.max(minY, anchor.baseY() + 1);
        }
        if (minY > maxY) {
            return;
        }

        BlockPos.Mutable pos = new BlockPos.Mutable();
        BlockState lastBroken = null;
        BlockPos lastBrokenPos = null;
        int broken = 0;

        for (int y = maxY; y >= minY && broken < 6; y--) {
            for (int x = minX; x <= maxX && broken < 6; x++) {
                for (int z = minZ; z <= maxZ && broken < 6; z++) {
                    pos.set(x, y, z);
                    if (!world.isChunkLoaded(pos)) {
                        continue;
                    }
                    BlockState state = world.getBlockState(pos);
                    if (!canEliteBreakBlock(world, pos, state)) {
                        continue;
                    }
                    BlockPos immutablePos = pos.toImmutable();
                    BlockEntity be = world.getBlockEntity(immutablePos);
                    if (be != null || state.getBlock() instanceof ShulkerBoxBlock) {
                        world.breakBlock(immutablePos, true, this);
                    } else {
                        FluidState fluid = world.getFluidState(immutablePos);
                        world.setBlockState(immutablePos, fluid.isEmpty() ? Blocks.AIR.getDefaultState() : fluid.getBlockState(), Block.NOTIFY_LISTENERS);
                    }
                    lastBroken = state;
                    lastBrokenPos = immutablePos;
                    broken++;
                }
            }
        }

        if (broken > 0 && lastBroken != null && lastBrokenPos != null) {
            world.playSound(
                    null,
                    lastBrokenPos,
                    lastBroken.getSoundGroup().getBreakSound(),
                    SoundCategory.HOSTILE,
                    0.95F,
                    0.75F
            );
            world.spawnParticles(
                    new BlockStateParticleEffect(ParticleTypes.BLOCK, lastBroken),
                    lastBrokenPos.getX() + 0.5D,
                    lastBrokenPos.getY() + 0.5D,
                    lastBrokenPos.getZ() + 0.5D,
                    5,
                    0.3D,
                    0.3D,
                    0.3D,
                    0.05D
            );
        }
    }

    private static boolean canEliteBreakBlock(ServerWorld world, BlockPos pos, BlockState state) {
        if (state.isAir() || state.getCollisionShape(world, pos).isEmpty()) {
            return false;
        }
        if (state.isOf(Blocks.OBSIDIAN) || state.isOf(Blocks.CRYING_OBSIDIAN)) {
            return false;
        }
        if (state.getHardness(world, pos) < 0.0F || state.isIn(BlockTags.WITHER_IMMUNE)) {
            return false;
        }
        if (state.isOf(ModBlocks.SOCCER_BALL_BLOCK)
                || state.isOf(ModBlocks.FOREST_WALL_NOTICE)
                || state.isOf(ModBlocks.FOREST_GROUND_NOTICE)) {
            return false;
        }
        if ("waystones".equals(Registries.BLOCK.getId(state.getBlock()).getNamespace())) {
            return false;
        }
        if (DrafteaCasinoManager.isProtectedBlock(world, pos)
                || WhiteHousePrisonManager.isProtectedPrisonBlock(world, pos)
                || AntiLonTerryDungeonManager.isProtectedBlock(world, pos)) {
            return false;
        }
        if (CisternaWorldState.get(world).isChestStocked(pos)) {
            return false;
        }
        return !(world.getBlockEntity(pos) instanceof LootableContainerBlockEntity lc && lc.getLootTable() != null);
    }

    @Override
    protected void dropLoot(ServerWorld world, DamageSource damageSource, boolean causedByPlayer) {
        super.dropLoot(world, damageSource, causedByPlayer);
        if (this.elite) {
            this.dropStack(world, new ItemStack(ModItem.RESIDUO_BETITO, 2 + this.random.nextInt(2)));
            this.dropStack(world, new ItemStack(ModItem.BETITO_VOMIT, 4 + this.random.nextInt(4)));
            this.dropStack(world, new ItemStack(ModItem.BOTIQUIN_TACTICO, 2 + this.random.nextInt(2)));
            this.dropStack(world, new ItemStack(ModItem.TONY_COIN, 4 + this.random.nextInt(3)));
            this.dropStack(world, new ItemStack(ModItem.GOLDEN_KILO_DE_TORTILLAS, 1 + this.random.nextInt(2)));
            this.dropStack(world, new ItemStack(ModItem.KILO_DE_TORTILLAS, 2 + this.random.nextInt(2)));
            if (this.random.nextFloat() < 0.75F) {
                this.dropStack(world, new ItemStack(ModItem.RAW_ANORITA, 1 + this.random.nextInt(2)));
            }
            if (this.random.nextFloat() < 0.65F) {
                this.dropStack(world, new ItemStack(ModItem.SALARIO_IMPERIAL_INGOT, 1 + this.random.nextInt(2)));
            }
            if (this.random.nextFloat() < 0.50F) {
                this.dropStack(world, new ItemStack(ModItem.SIXTOTEM));
            }
            if (this.random.nextFloat() < 0.35F) {
                this.dropStack(world, new ItemStack(ModItem.ANORITA_UPGRADE_SMITHING_TEMPLATE));
            }
            return;
        }
        if (this.depthTier >= 4 || !CisternaStructure.isPosInCisterna(world, this.getBlockPos())) {
            this.dropStack(world, new ItemStack(ModItem.RESIDUO_BETITO, 1 + this.random.nextInt(2)));
            if (this.random.nextFloat() < 0.35F) {
                this.dropStack(world, new ItemStack(ModItem.ANORITA_SONIC_BOW));
            }
        }
        if (this.random.nextFloat() < 0.45F) {
            this.dropStack(world, new ItemStack(ModItem.KILO_DE_TORTILLAS, 1 + this.random.nextInt(2)));
        }
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("DepthTier", this.depthTier);
        nbt.putBoolean("Elite", this.elite);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("DepthTier")) {
            setDepthTier(nbt.getInt("DepthTier"));
        }
        if (nbt.contains("Elite")) {
            this.elite = nbt.getBoolean("Elite");
            applyEliteModifiers(!nbt.contains("Health"));
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_RAVAGER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.ENTITY_RAVAGER_STEP, 0.35F, 0.65F);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 5, state -> {
            if (state.isMoving()) {
                return state.setAndContinue(WALK_ANIM);
            }
            return state.setAndContinue(IDLE_ANIM);
        })
                .triggerableAnim("vomit", VOMIT_ANIM)
                .triggerableAnim("contact_burst", CONTACT_BURST_ANIM));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
