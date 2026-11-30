package pruebano1.modid.entity;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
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
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.ModSounds;
import pruebano1.modid.world.AntiLonTerryDungeonManager;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Subjefe de La Casa Blanca: Donald Trump (corbata roja presidencial).
 * - Invocado por Charlie Kirk al entrar en su Fase 2 para pelear juntos.
 * - Usa exclusivamente 3 ataques especiales rápidos con animaciones propias:
 *   1. Muro Fronterizo
 *   2. Acabar con el Narco
 *   3. Arancel del Cien por Ciento
 */
public class DonaldTrumpEntity extends HostileEntity implements GeoEntity {

    public static final int SPECIAL_NONE = 0;
    public static final int SPECIAL_WALL = 1;
    public static final int SPECIAL_NARCO_STRIKE = 2;
    public static final int SPECIAL_TARIFF_DECREE = 3;

    private static final int SPECIAL_COOLDOWN_TICKS = 48; // 2.4 s entre ataques especiales
    private static final int INITIAL_SPAWN_DELAY_TICKS = 32;
    private static final int WALL_ATTACK_DURATION_TICKS = 44;
    private static final int WALL_ERUPT_TICK = 18;
    private static final int WALL_EXPIRE_TICKS = 130; // 6.5 s antes de retirarse limpio

    private static final int NARCO_ATTACK_DURATION_TICKS = 52;
    private static final int TARIFF_ATTACK_DURATION_TICKS = 46;

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation SPAWN_INTRO_ANIM = RawAnimation.begin().thenPlay("spawn_intro");
    private static final RawAnimation SUMMON_WALL_ANIM = RawAnimation.begin().thenPlay("summon_wall");
    private static final RawAnimation TACTICAL_STRIKE_ANIM = RawAnimation.begin().thenPlay("tactical_strike");
    private static final RawAnimation EXECUTIVE_DECREE_ANIM = RawAnimation.begin().thenPlay("executive_decree");

    private static final DustParticleEffect WALL_GOLD_DUST = new DustParticleEffect(0xD97706, 1.35F);
    private static final DustParticleEffect WALL_BRICK_DUST = new DustParticleEffect(0x9A3412, 1.25F);
    private static final DustParticleEffect STRIKE_RED_DUST = new DustParticleEffect(0xEF4444, 1.45F);
    private static final DustParticleEffect TARIFF_GOLD_DUST = new DustParticleEffect(0xFACC15, 1.30F);
    private static final DustParticleEffect TARIFF_CRIMSON_DUST = new DustParticleEffect(0xDC2626, 1.25F);
    private static final DustParticleEffect ANTI_CYAN_DUST = new DustParticleEffect(0x00F5FF, 1.35F);
    private static final DustParticleEffect ANTI_PURPLE_DUST = new DustParticleEffect(0x9D1EFF, 1.35F);

    private static final TrackedData<Boolean> MOVING = DataTracker.registerData(
            DonaldTrumpEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Integer> ACTIVE_SPECIAL = DataTracker.registerData(
            DonaldTrumpEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Integer> SPECIAL_TICKS = DataTracker.registerData(
            DonaldTrumpEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Boolean> ANTI_CLONE = DataTracker.registerData(
            DonaldTrumpEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );

    private static final class WallSpec {
        final double centerX;
        final double baseY;
        final double centerZ;
        final double tangentX;
        final double tangentZ;
        final double pushX;
        final double pushZ;
        final int halfSpan;

        WallSpec(double centerX, double baseY, double centerZ,
                 double tangentX, double tangentZ, double pushX, double pushZ, int halfSpan) {
            this.centerX = centerX;
            this.baseY = baseY;
            this.centerZ = centerZ;
            this.tangentX = tangentX;
            this.tangentZ = tangentZ;
            this.pushX = pushX;
            this.pushZ = pushZ;
            this.halfSpan = halfSpan;
        }
    }

    private static final class TariffBolt {
        Vec3d pos;
        Vec3d velocity;
        @Nullable
        final UUID targetUuid;
        int age = 0;

        TariffBolt(Vec3d pos, Vec3d velocity, @Nullable UUID targetUuid) {
            this.pos = pos;
            this.velocity = velocity;
            this.targetUuid = targetUuid;
        }
    }

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private final ServerBossBar bossBar = new ServerBossBar(
            Text.translatable("entity.prueba_no1.donald_trump"),
            BossBar.Color.RED,
            BossBar.Style.NOTCHED_10
    );

    @Nullable
    private UUID ownerCharlieUuid = null;
    private int specialCooldown = INITIAL_SPAWN_DELAY_TICKS;
    private int lastSpecialType = SPECIAL_TARIFF_DECREE;
    private int scaledExtraPlayers = 0;

    private final List<BlockPos> activeWallBlocks = new ArrayList<>();
    private int wallExpireTicks = 0;
    private final List<WallSpec> pendingWalls = new ArrayList<>();
    private final List<Vec3d> pendingStrikeZones = new ArrayList<>();
    private final List<TariffBolt> activeTariffBolts = new ArrayList<>();

    public DonaldTrumpEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
        this.setPersistent();
        this.experiencePoints = 450;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(MOVING, false);
        builder.add(ACTIVE_SPECIAL, SPECIAL_NONE);
        builder.add(SPECIAL_TICKS, 0);
        builder.add(ANTI_CLONE, false);
    }

    public boolean isAntiClone() {
        return this.dataTracker.get(ANTI_CLONE);
    }

    public void setAntiClone(boolean antiClone) {
        this.dataTracker.set(ANTI_CLONE, antiClone);
        if (antiClone) {
            this.experiencePoints = 0;
            this.bossBar.setColor(BossBar.Color.PURPLE);
            this.bossBar.setName(Text.literal("Anti Donald Trump").formatted(Formatting.DARK_PURPLE));
        }
    }

    public static DefaultAttributeContainer.Builder createDonaldTrumpAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 800.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.28D)
                .add(EntityAttributes.ATTACK_DAMAGE, 9.0D)
                .add(EntityAttributes.ARMOR, 9.0D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.85D)
                .add(EntityAttributes.FOLLOW_RANGE, 64.0D)
                .add(EntityAttributes.STEP_HEIGHT, 1.2D);
    }

    @Override
    protected void initGoals() {
        // Sin objetivo cuerpo a cuerpo: pelea exclusivamente mediante ataques especiales
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new LookAtEntityGoal(this, PlayerEntity.class, 48.0F));

        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true, BossScalingHelper::isValidCombatTarget));
    }

    public void playSpawnIntro(@Nullable UUID charlieUuid) {
        this.ownerCharlieUuid = charlieUuid;
        this.specialCooldown = INITIAL_SPAWN_DELAY_TICKS;
        this.triggerAnim("actionController", "spawn_intro");
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(
                    WALL_GOLD_DUST,
                    this.getX(), this.getBodyY(0.5D), this.getZ(),
                    22, 0.6D, 0.7D, 0.6D, 0.05D
            );
            serverWorld.spawnParticles(
                    ParticleTypes.END_ROD,
                    this.getX(), this.getBodyY(0.55D), this.getZ(),
                    16, 0.5D, 0.6D, 0.5D, 0.06D
            );
            serverWorld.playSound(
                    null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_BEACON_ACTIVATE,
                    SoundCategory.HOSTILE, 1.35F, 1.15F
            );
        }
    }

    @Nullable
    public UUID getOwnerCharlieUuid() {
        return this.ownerCharlieUuid;
    }

    public int getActiveSpecial() {
        return this.dataTracker.get(ACTIVE_SPECIAL);
    }

    public boolean isMovingClient() {
        return this.dataTracker.get(MOVING);
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);

        if (this.isAntiClone() && this.age % 8 == 0) {
            world.spawnParticles(ANTI_CYAN_DUST, this.getX(), this.getBodyY(0.55D), this.getZ(), 2, 0.4D, 0.55D, 0.4D, 0.01D);
            world.spawnParticles(ANTI_PURPLE_DUST, this.getX(), this.getBodyY(0.55D), this.getZ(), 2, 0.4D, 0.55D, 0.4D, 0.01D);
        }

        if (this.age % 20 == 0) {
            this.scaledExtraPlayers = BossScalingHelper.updateBossScaling(world, this, 64.0D);
        }

        this.bossBar.setPercent(Math.max(0.0F, this.getHealth() / this.getMaxHealth()));
        tickTemporaryWallExpiry(world);
        tickActiveTariffBolts(world);

        LivingEntity target = resolveValidTarget(world);
        if (target == null) {
            this.dataTracker.set(MOVING, false);
            this.getNavigation().stop();
            if (this.getActiveSpecial() != SPECIAL_NONE) {
                endSpecialAttack();
            }
            return;
        }

        this.getLookControl().lookAt(target, 35.0F, 35.0F);
        updateTacticalMovement(target);

        boolean movedFast = this.getVelocity().horizontalLengthSquared() > 0.0025D || !this.getNavigation().isIdle();
        this.dataTracker.set(MOVING, movedFast);

        tickSpecialAttacks(world, target);
    }

    @Nullable
    private LivingEntity resolveValidTarget(ServerWorld world) {
        LivingEntity target = this.getTarget();
        if (isValidPlayerTarget(target)) {
            return target;
        }
        this.setTarget(null);
        List<ServerPlayerEntity> nearby = collectFightPlayers(world, 60.0D);
        if (!nearby.isEmpty()) {
            ServerPlayerEntity chosen = nearby.get(0);
            this.setTarget(chosen);
            return chosen;
        }
        return null;
    }

    private static boolean isValidPlayerTarget(@Nullable LivingEntity entity) {
        return BossScalingHelper.isValidCombatPlayer(entity);
    }

    private List<ServerPlayerEntity> collectFightPlayers(ServerWorld world, double maxRange) {
        double maxDistSq = maxRange * maxRange;
        return world.getPlayers(p ->
                BossScalingHelper.isValidCombatPlayer(p)
                        && p.squaredDistanceTo(this) <= maxDistSq
        );
    }

    private void updateTacticalMovement(LivingEntity target) {
        if (this.getActiveSpecial() != SPECIAL_NONE) {
            this.getNavigation().stop();
            return;
        }
        double distSq = this.squaredDistanceTo(target);
        if (distSq > 13.5D * 13.5D) {
            this.getNavigation().startMovingTo(target, 1.05D);
        } else if (distSq < 4.5D * 4.5D) {
            Vec3d away = this.getPos().subtract(target.getPos());
            Vec3d horiz = new Vec3d(away.x, 0.0D, away.z);
            if (horiz.lengthSquared() < 0.01D) {
                horiz = new Vec3d(1.0D, 0.0D, 0.0D);
            } else {
                horiz = horiz.normalize();
            }
            this.getNavigation().startMovingTo(
                    this.getX() + horiz.x * 5.0D,
                    this.getY(),
                    this.getZ() + horiz.z * 5.0D,
                    1.0D
            );
        } else {
            this.getNavigation().stop();
        }
    }

    private void tickSpecialAttacks(ServerWorld world, LivingEntity target) {
        int active = this.getActiveSpecial();
        if (active == SPECIAL_NONE) {
            if (this.specialCooldown > 0) {
                this.specialCooldown--;
                return;
            }
            int next = chooseNextSpecial();
            switch (next) {
                case SPECIAL_WALL -> startWallAttack(world, target);
                case SPECIAL_NARCO_STRIKE -> startNarcoStrikeAttack(world);
                default -> startTariffDecreeAttack(world);
            }
            return;
        }

        if (active == SPECIAL_WALL) {
            tickWallAttack(world);
        } else if (active == SPECIAL_NARCO_STRIKE) {
            tickNarcoStrikeAttack(world);
        } else if (active == SPECIAL_TARIFF_DECREE) {
            tickTariffDecreeAttack(world);
        }
    }

    private int chooseNextSpecial() {
        int[] candidates = {SPECIAL_WALL, SPECIAL_NARCO_STRIKE, SPECIAL_TARIFF_DECREE};
        int start = this.random.nextInt(candidates.length);
        for (int i = 0; i < candidates.length; i++) {
            int pick = candidates[(start + i) % candidates.length];
            if (pick != this.lastSpecialType) {
                return pick;
            }
        }
        return SPECIAL_TARIFF_DECREE;
    }

    private void endSpecialAttack() {
        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NONE);
        this.dataTracker.set(SPECIAL_TICKS, 0);
        this.pendingWalls.clear();
        this.pendingStrikeZones.clear();
    }

    // -------------------------------------------------------------------------
    // ATAQUE ESPECIAL 1: MURO FRONTERIZO
    // -------------------------------------------------------------------------
    private void startWallAttack(ServerWorld world, LivingEntity primaryTarget) {
        this.lastSpecialType = SPECIAL_WALL;
        this.pendingWalls.clear();
        this.pendingWalls.add(buildWallSpecForTarget(world, primaryTarget, 4));

        // Si hay otro jugador combatiendo más lejos, también coloca un muro de flanco para presionarlo
        for (ServerPlayerEntity player : collectFightPlayers(world, 36.0D)) {
            if (player != primaryTarget && player.squaredDistanceTo(primaryTarget) > 25.0D) {
                this.pendingWalls.add(buildWallSpecForTarget(world, player, 2));
                break;
            }
        }

        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_WALL);
        this.dataTracker.set(SPECIAL_TICKS, 1);
        this.triggerAnim("actionController", "summon_wall");

        world.playSound(
                null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_EVOKER_PREPARE_ATTACK, SoundCategory.HOSTILE, 1.2F, 0.85F
        );
    }

    private WallSpec buildWallSpecForTarget(ServerWorld world, LivingEntity target, int halfSpan) {
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        double dirX = len > 0.05D ? dx / len : 0.0D;
        double dirZ = len > 0.05D ? dz / len : 1.0D;
        double tangentX = -dirZ;
        double tangentZ = dirX;

        double cx = target.getX() + dirX * 1.2D;
        double cz = target.getZ() + dirZ * 1.2D;
        int baseY = findSurfaceY(world, MathHelper.floor(cx), MathHelper.floor(target.getY()), MathHelper.floor(cz));
        return new WallSpec(cx, baseY, cz, tangentX, tangentZ, dirX, dirZ, halfSpan);
    }

    private void tickWallAttack(ServerWorld world) {
        int ticks = this.dataTracker.get(SPECIAL_TICKS);

        if (ticks < WALL_ERUPT_TICK) {
            if (ticks % 2 == 0) {
                for (WallSpec spec : this.pendingWalls) {
                    for (int offset = -spec.halfSpan; offset <= spec.halfSpan; offset++) {
                        double wx = spec.centerX + spec.tangentX * offset;
                        double wz = spec.centerZ + spec.tangentZ * offset;
                        world.spawnParticles(WALL_GOLD_DUST, wx, spec.baseY + 0.25D, wz, 2, 0.15D, 0.1D, 0.15D, 0.02D);
                        world.spawnParticles(WALL_BRICK_DUST, wx, spec.baseY + 0.45D, wz, 1, 0.12D, 0.2D, 0.12D, 0.01D);
                    }
                }
            }
        } else if (ticks == WALL_ERUPT_TICK) {
            eruptTemporaryWalls(world);
        }

        if (ticks >= WALL_ATTACK_DURATION_TICKS) {
            endSpecialAttack();
            this.specialCooldown = SPECIAL_COOLDOWN_TICKS;
        } else {
            this.dataTracker.set(SPECIAL_TICKS, ticks + 1);
        }
    }

    private void eruptTemporaryWalls(ServerWorld world) {
        clearTemporaryWallBlocks(world);

        List<BlockPos> columnsBase = new ArrayList<>();
        for (WallSpec spec : this.pendingWalls) {
            for (int offset = -spec.halfSpan; offset <= spec.halfSpan; offset++) {
                int bx = MathHelper.floor(spec.centerX + spec.tangentX * offset);
                int bz = MathHelper.floor(spec.centerZ + spec.tangentZ * offset);
                int by = findSurfaceY(world, bx, MathHelper.floor(spec.baseY), bz);
                BlockPos basePos = new BlockPos(bx, by, bz);
                columnsBase.add(basePos);

                for (int row = 0; row < 3; row++) {
                    BlockPos placePos = basePos.up(row);
                    if (world.isChunkLoaded(placePos)
                            && world.getBlockState(placePos).isAir()
                            && !pruebano1.modid.world.DrafteaCasinoManager.isProtectedBlock(world, placePos)
                            && !pruebano1.modid.world.PalacioNacionalStructure.isPosInPalacioNacional(world, placePos)
                            && !pruebano1.modid.world.CisternaStructure.isPosInCisterna(world, placePos)
                            && !pruebano1.modid.compat.WaystonesIntegration.isUnbreakableWaystone(world, placePos)) {
                        BlockState wallState;
                        if (row == 2) {
                            wallState = Blocks.IRON_BARS.getDefaultState();
                        } else {
                            wallState = ((Math.abs(offset) + row) % 2 == 0)
                                    ? Blocks.BRICKS.getDefaultState()
                                    : Blocks.STONE_BRICKS.getDefaultState();
                        }
                        if (world.setBlockState(placePos, wallState, Block.NOTIFY_ALL)) {
                            this.activeWallBlocks.add(placePos.toImmutable());
                        }
                    }
                }

                world.spawnParticles(
                        ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        bx + 0.5D, by + 1.4D, bz + 0.5D,
                        2, 0.2D, 0.6D, 0.2D, 0.03D
                );
            }

            world.playSound(
                    null, spec.centerX, spec.baseY, spec.centerZ,
                    SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.HOSTILE, 1.1F, 0.72F
            );
        }

        this.wallExpireTicks = WALL_EXPIRE_TICKS;

        // Golpear a jugadores cercanos a los pilares del muro al emerger
        for (ServerPlayerEntity player : collectFightPlayers(world, 42.0D)) {
            WallSpec nearestSpec = null;
            double bestDistSq = 999.0D;
            for (WallSpec spec : this.pendingWalls) {
                for (int offset = -spec.halfSpan; offset <= spec.halfSpan; offset++) {
                    double px = spec.centerX + spec.tangentX * offset;
                    double pz = spec.centerZ + spec.tangentZ * offset;
                    double dSq = player.squaredDistanceTo(px, spec.baseY + 1.0D, pz);
                    if (dSq < bestDistSq) {
                        bestDistSq = dSq;
                        nearestSpec = spec;
                    }
                }
            }
            if (nearestSpec != null && bestDistSq <= 2.35D * 2.35D) {
                float dmgMult = BossScalingHelper.damageMultiplierForExtraPlayers(this.scaledExtraPlayers);
                player.damage(world, world.getDamageSources().mobAttack(this), 10.5F * dmgMult);
                player.damage(world, world.getDamageSources().indirectMagic(this, this), 3.5F * dmgMult);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1, false, true, true));
                player.addVelocity(nearestSpec.pushX * 0.85D, 0.45D, nearestSpec.pushZ * 0.85D);
                player.velocityModified = true;
                player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
            }
        }
    }

    private void tickTemporaryWallExpiry(ServerWorld world) {
        if (this.activeWallBlocks.isEmpty()) {
            this.wallExpireTicks = 0;
            return;
        }
        if (this.wallExpireTicks > 0) {
            this.wallExpireTicks--;
            return;
        }
        clearTemporaryWallBlocks(world);
    }

    private void clearTemporaryWallBlocks(ServerWorld world) {
        if (this.activeWallBlocks.isEmpty()) {
            return;
        }
        for (BlockPos pos : this.activeWallBlocks) {
            if (!world.isChunkLoaded(pos)) {
                continue;
            }
            BlockState current = world.getBlockState(pos);
            if (current.isOf(Blocks.BRICKS) || current.isOf(Blocks.STONE_BRICKS) || current.isOf(Blocks.IRON_BARS)) {
                world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                world.spawnParticles(
                        ParticleTypes.POOF,
                        pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                        1, 0.15D, 0.15D, 0.15D, 0.01D
                );
            }
        }
        this.activeWallBlocks.clear();
        this.wallExpireTicks = 0;
    }

    // -------------------------------------------------------------------------
    // ATAQUE ESPECIAL 2: ACABAR CON EL NARCO (ataques tácticos en zona)
    // -------------------------------------------------------------------------
    private void startNarcoStrikeAttack(ServerWorld world) {
        this.lastSpecialType = SPECIAL_NARCO_STRIKE;
        this.pendingStrikeZones.clear();
        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NARCO_STRIKE);
        this.dataTracker.set(SPECIAL_TICKS, 1);
        this.triggerAnim("actionController", "tactical_strike");

        world.playSound(
                null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ITEM_SPYGLASS_USE, SoundCategory.HOSTILE, 1.25F, 0.85F
        );
    }

    private void tickNarcoStrikeAttack(ServerWorld world) {
        int ticks = this.dataTracker.get(SPECIAL_TICKS);

        if (ticks == 4 || ticks == 12 || ticks == 20) {
            List<ServerPlayerEntity> players = collectFightPlayers(world, 40.0D);
            int added = 0;
            int maxZones = 6 + Math.min(3, this.scaledExtraPlayers);
            for (ServerPlayerEntity p : players) {
                if (this.pendingStrikeZones.size() >= maxZones || added >= (2 + Math.min(2, this.scaledExtraPlayers))) {
                    break;
                }
                double spreadAngle = this.random.nextDouble() * (Math.PI * 2.0D);
                double spreadDist = (ticks == 4) ? 0.4D : (1.2D + this.random.nextDouble() * 1.6D);
                double sx = p.getX() + Math.cos(spreadAngle) * spreadDist + p.getVelocity().x * 5.0D;
                double sz = p.getZ() + Math.sin(spreadAngle) * spreadDist + p.getVelocity().z * 5.0D;
                int sy = findSurfaceY(world, MathHelper.floor(sx), MathHelper.floor(p.getY()), MathHelper.floor(sz));
                this.pendingStrikeZones.add(new Vec3d(sx, sy + 0.1D, sz));
                added++;
            }
        }

        if (ticks <= 30 && ticks % 2 == 0) {
            for (Vec3d zone : this.pendingStrikeZones) {
                for (int k = 0; k < 10; k++) {
                    double a = k * (Math.PI * 2.0D / 10.0D) + ticks * 0.15D;
                    world.spawnParticles(
                            STRIKE_RED_DUST,
                            zone.x + Math.cos(a) * 2.5D, zone.y + 0.15D, zone.z + Math.sin(a) * 2.5D,
                            1, 0.02D, 0.02D, 0.02D, 0.0D
                    );
                }
                world.spawnParticles(
                        ParticleTypes.END_ROD,
                        zone.x, zone.y + 2.2D, zone.z,
                        2, 0.05D, 1.8D, 0.05D, 0.01D
                );
            }
            if (ticks == 8 || ticks == 16 || ticks == 24 || ticks == 29) {
                world.playSound(
                        null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), SoundCategory.HOSTILE, 1.2F, 1.4F
                );
            }
        }

        if (ticks == 32) {
            detonateStrikeWave(world, 0);
        } else if (ticks == 38) {
            detonateStrikeWave(world, 1);
        } else if (ticks == 44) {
            detonateStrikeWave(world, 2);
        }

        if (ticks >= NARCO_ATTACK_DURATION_TICKS) {
            endSpecialAttack();
            this.specialCooldown = SPECIAL_COOLDOWN_TICKS;
        } else {
            this.dataTracker.set(SPECIAL_TICKS, ticks + 1);
        }
    }

    private void detonateStrikeWave(ServerWorld world, int waveIndex) {
        if (this.pendingStrikeZones.isEmpty()) {
            return;
        }
        int total = this.pendingStrikeZones.size();
        for (int i = 0; i < total; i++) {
            if (i % 3 != waveIndex) {
                continue;
            }
            Vec3d center = this.pendingStrikeZones.get(i);
            world.playSound(
                    null, center.x, center.y, center.z,
                    SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.35F, 1.05F
            );
            world.spawnParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.5D, center.z, 2, 0.4D, 0.3D, 0.4D, 0.0D);
            world.spawnParticles(ParticleTypes.FLAME, center.x, center.y + 0.4D, center.z, 22, 0.9D, 0.6D, 0.9D, 0.10D);
            world.spawnParticles(ParticleTypes.LARGE_SMOKE, center.x, center.y + 0.6D, center.z, 14, 0.8D, 0.7D, 0.8D, 0.05D);

            for (ServerPlayerEntity player : collectFightPlayers(world, 46.0D)) {
                double dist = Math.sqrt(player.squaredDistanceTo(center.x, center.y + 0.5D, center.z));
                if (dist > 3.05D) {
                    continue;
                }
                float falloff = (float) Math.max(0.45D, 1.0D - (dist / 3.6D));
                float dmgMult = BossScalingHelper.damageMultiplierForExtraPlayers(this.scaledExtraPlayers);
                player.damage(world, world.getDamageSources().mobAttack(this), 11.5F * falloff * dmgMult);
                player.damage(world, world.getDamageSources().indirectMagic(this, this), 3.5F * falloff * dmgMult);

                Vec3d diff = player.getPos().subtract(center);
                Vec3d horiz = new Vec3d(diff.x, 0.0D, diff.z);
                if (horiz.lengthSquared() < 0.01D) {
                    horiz = new Vec3d(1.0D, 0.0D, 0.0D);
                } else {
                    horiz = horiz.normalize();
                }
                player.addVelocity(horiz.x * 0.75D * falloff, 0.36D * falloff, horiz.z * 0.75D * falloff);
                player.velocityModified = true;
                player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
            }
        }
    }

    // -------------------------------------------------------------------------
    // ATAQUE ESPECIAL 3: ARANCEL DEL CIEN POR CIENTO (ráfagas doradas dirigidas)
    // -------------------------------------------------------------------------
    private void startTariffDecreeAttack(ServerWorld world) {
        this.lastSpecialType = SPECIAL_TARIFF_DECREE;
        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_TARIFF_DECREE);
        this.dataTracker.set(SPECIAL_TICKS, 1);
        this.triggerAnim("actionController", "executive_decree");

        world.playSound(
                null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundCategory.HOSTILE, 1.25F, 0.9F
        );
    }

    private void tickTariffDecreeAttack(ServerWorld world) {
        int ticks = this.dataTracker.get(SPECIAL_TICKS);

        if (ticks == 12 || ticks == 20 || ticks == 28 || ticks == 36) {
            List<ServerPlayerEntity> targets = collectFightPlayers(world, 44.0D);
            int launched = 0;
            for (ServerPlayerEntity p : targets) {
                if (launched >= 3) {
                    break;
                }
                Vec3d origin = new Vec3d(this.getX(), this.getBodyY(0.65D), this.getZ());
                Vec3d aimPos = new Vec3d(p.getX(), p.getBodyY(0.55D), p.getZ());
                Vec3d dir = aimPos.subtract(origin);
                if (dir.lengthSquared() < 0.01D) {
                    dir = new Vec3d(0.0D, 0.0D, 1.0D);
                } else {
                    dir = dir.normalize();
                }
                this.activeTariffBolts.add(new TariffBolt(origin, dir.multiply(1.30D), p.getUuid()));
                launched++;
            }
            if (launched > 0) {
                world.playSound(
                        null, this.getX(), this.getBodyY(0.6D), this.getZ(),
                        SoundEvents.ENTITY_SHULKER_SHOOT, SoundCategory.HOSTILE, 1.0F, 1.15F
                );
            }
        }

        if (ticks >= TARIFF_ATTACK_DURATION_TICKS) {
            endSpecialAttack();
            this.specialCooldown = SPECIAL_COOLDOWN_TICKS;
        } else {
            this.dataTracker.set(SPECIAL_TICKS, ticks + 1);
        }
    }

    private void tickActiveTariffBolts(ServerWorld world) {
        if (this.activeTariffBolts.isEmpty()) {
            return;
        }
        Iterator<TariffBolt> it = this.activeTariffBolts.iterator();
        while (it.hasNext()) {
            TariffBolt bolt = it.next();
            bolt.age++;
            if (bolt.age > 34) {
                it.remove();
                continue;
            }

            if (bolt.targetUuid != null && bolt.age <= 20) {
                PlayerEntity raw = world.getPlayerByUuid(bolt.targetUuid);
                if (isValidPlayerTarget(raw)) {
                    Vec3d toPlayer = new Vec3d(raw.getX(), raw.getBodyY(0.5D), raw.getZ()).subtract(bolt.pos);
                    if (toPlayer.lengthSquared() > 0.04D) {
                        Vec3d desired = toPlayer.normalize().multiply(1.30D);
                        bolt.velocity = bolt.velocity.multiply(0.86D).add(desired.multiply(0.14D));
                        if (bolt.velocity.lengthSquared() > 0.01D) {
                            bolt.velocity = bolt.velocity.normalize().multiply(1.30D);
                        }
                    }
                }
            }

            bolt.pos = bolt.pos.add(bolt.velocity);
            world.spawnParticles(TARIFF_GOLD_DUST, bolt.pos.x, bolt.pos.y, bolt.pos.z, 2, 0.06D, 0.06D, 0.06D, 0.01D);
            world.spawnParticles(TARIFF_CRIMSON_DUST, bolt.pos.x, bolt.pos.y, bolt.pos.z, 1, 0.06D, 0.06D, 0.06D, 0.01D);
            if (bolt.age % 2 == 0) {
                world.spawnParticles(ParticleTypes.CRIT, bolt.pos.x, bolt.pos.y, bolt.pos.z, 1, 0.04D, 0.04D, 0.04D, 0.01D);
            }

            boolean hitPlayer = false;
            for (ServerPlayerEntity player : collectFightPlayers(world, 48.0D)) {
                Vec3d playerCenter = new Vec3d(player.getX(), player.getBodyY(0.5D), player.getZ());
                if (playerCenter.squaredDistanceTo(bolt.pos) <= 1.35D * 1.35D) {
                    float dmgMult = BossScalingHelper.damageMultiplierForExtraPlayers(this.scaledExtraPlayers);
                    player.damage(world, world.getDamageSources().mobAttack(this), 8.5F * dmgMult);
                    player.damage(world, world.getDamageSources().indirectMagic(this, this), 3.0F * dmgMult);
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 80, 0, false, true, true));
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 50, 0, false, true, true));
                    world.playSound(
                            null, bolt.pos.x, bolt.pos.y, bolt.pos.z,
                            SoundEvents.ITEM_TRIDENT_RETURN, SoundCategory.HOSTILE, 0.9F, 0.95F
                    );
                    world.spawnParticles(ParticleTypes.FLASH, bolt.pos.x, bolt.pos.y, bolt.pos.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                    hitPlayer = true;
                    break;
                }
            }
            if (hitPlayer) {
                it.remove();
                continue;
            }

            BlockPos checkPos = BlockPos.ofFloored(bolt.pos);
            if (world.isChunkLoaded(checkPos) && !world.getBlockState(checkPos).getCollisionShape(world, checkPos).isEmpty()) {
                world.spawnParticles(TARIFF_GOLD_DUST, bolt.pos.x, bolt.pos.y, bolt.pos.z, 6, 0.15D, 0.15D, 0.15D, 0.04D);
                it.remove();
            }
        }
    }

    private int findSurfaceY(ServerWorld world, int x, int approxY, int z) {
        for (int dy = 4; dy >= -6; dy--) {
            BlockPos pos = new BlockPos(x, approxY + dy, z);
            if (!world.isChunkLoaded(pos)) {
                continue;
            }
            if (world.getBlockState(pos.down()).isSolidBlock(world, pos.down())
                    && world.getBlockState(pos).getCollisionShape(world, pos).isEmpty()) {
                return pos.getY();
            }
        }
        return approxY;
    }

    // -------------------------------------------------------------------------
    // INMUNIDADES, DROPS Y LIMPIEZA SEGURA
    // -------------------------------------------------------------------------
    @Override
    public boolean canTarget(LivingEntity target) {
        if (this.isAntiClone() && AntiLonTerryDungeonManager.isAntiTeam(target)) {
            return false;
        }
        if (target instanceof CharlieKirkEntity
                || target instanceof WhiteHouseGuardEntity
                || target instanceof PibbleEntity
                || CharlieEpsteinSummonHelper.isEpsteinSummon(target)) {
            return false;
        }
        return super.canTarget(target);
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (source.isOf(DamageTypes.FALL) || source.isOf(DamageTypes.IN_WALL)) {
            return false;
        }
        Entity attacker = source.getAttacker();
        if (attacker == null && source.getSource() instanceof ProjectileEntity projectile) {
            attacker = projectile.getOwner();
        }
        if (this.isAntiClone() && AntiLonTerryDungeonManager.isAntiTeam(attacker)) {
            return false;
        }
        if (attacker instanceof CharlieKirkEntity
                || attacker instanceof WhiteHouseGuardEntity
                || CharlieEpsteinSummonHelper.isEpsteinSummon(attacker)) {
            return false;
        }
        return super.damage(world, source, amount);
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            clearTemporaryWallBlocks(serverWorld);
            this.activeTariffBolts.clear();

            if (this.isAntiClone()) {
                serverWorld.spawnParticles(ANTI_CYAN_DUST, this.getX(), this.getBodyY(0.55D), this.getZ(), 26, 0.7D, 0.8D, 0.7D, 0.06D);
                serverWorld.spawnParticles(ANTI_PURPLE_DUST, this.getX(), this.getBodyY(0.55D), this.getZ(), 26, 0.7D, 0.8D, 0.7D, 0.06D);
                serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                        ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 1.4F, 0.95F);
                AntiLonTerryDungeonManager.onAntiCloneDefeated(serverWorld, this);
            } else {
                serverWorld.spawnParticles(
                        ParticleTypes.FIREWORK,
                        this.getX(), this.getBodyY(0.6D), this.getZ(),
                        45, 0.9D, 0.8D, 0.9D, 0.16D
                );
                serverWorld.playSound(
                        null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.ENTITY_WITHER_HURT, SoundCategory.HOSTILE, 1.3F, 0.85F
                );

                this.dropStack(serverWorld, new ItemStack(ModItem.SCARLET_INGOT, 4 + this.random.nextInt(4) + 2 * this.scaledExtraPlayers));
                this.dropStack(serverWorld, new ItemStack(ModItem.TONY_COIN, 6 + this.random.nextInt(5) + 4 * this.scaledExtraPlayers));
                this.dropStack(serverWorld, new ItemStack(ModItem.DOLAR_ESTADOUNIDENSE, 12 + this.random.nextInt(7) + 4 * this.scaledExtraPlayers));
                this.dropStack(serverWorld, new ItemStack(ModItem.BOLIVAR_VENEZOLANO, 10 + this.random.nextInt(7) + 3 * this.scaledExtraPlayers));
                this.dropStack(serverWorld, new ItemStack(ModItem.HAMBURGUESA, 3 + this.random.nextInt(3) + this.scaledExtraPlayers));
            }
        }
        this.bossBar.clearPlayers();
        super.onDeath(damageSource);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && this.getWorld() instanceof ServerWorld serverWorld) {
            clearTemporaryWallBlocks(serverWorld);
        }
        this.bossBar.clearPlayers();
        super.remove(reason);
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
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("AntiClone", this.isAntiClone());
        if (this.ownerCharlieUuid != null) {
            nbt.putUuid("OwnerCharlieUuid", this.ownerCharlieUuid);
        }
        nbt.putInt("WallExpireTicks", this.wallExpireTicks);
        if (!this.activeWallBlocks.isEmpty()) {
            int[] packed = new int[this.activeWallBlocks.size() * 3];
            for (int i = 0; i < this.activeWallBlocks.size(); i++) {
                BlockPos pos = this.activeWallBlocks.get(i);
                packed[i * 3] = pos.getX();
                packed[i * 3 + 1] = pos.getY();
                packed[i * 3 + 2] = pos.getZ();
            }
            nbt.putIntArray("ActiveWallBlocks", packed);
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.setAntiClone(nbt.getBoolean("AntiClone"));
        if (nbt.containsUuid("OwnerCharlieUuid")) {
            this.ownerCharlieUuid = nbt.getUuid("OwnerCharlieUuid");
        }
        this.wallExpireTicks = nbt.getInt("WallExpireTicks");
        this.activeWallBlocks.clear();
        int[] packed = nbt.getIntArray("ActiveWallBlocks");
        for (int i = 0; i + 2 < packed.length; i += 3) {
            this.activeWallBlocks.add(new BlockPos(packed[i], packed[i + 1], packed[i + 2]));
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
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            if (this.isMovingClient() || state.isMoving()) {
                return state.setAndContinue(WALK_ANIM);
            }
            return state.setAndContinue(IDLE_ANIM);
        }));

        controllers.add(
                new AnimationController<>(this, "actionController", 2, state -> PlayState.STOP)
                        .triggerableAnim("spawn_intro", SPAWN_INTRO_ANIM)
                        .triggerableAnim("summon_wall", SUMMON_WALL_ANIM)
                        .triggerableAnim("tactical_strike", TACTICAL_STRIKE_ANIM)
                        .triggerableAnim("executive_decree", EXECUTIVE_DECREE_ANIM)
        );
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
