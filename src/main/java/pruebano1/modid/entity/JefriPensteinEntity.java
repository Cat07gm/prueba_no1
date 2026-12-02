package pruebano1.modid.entity;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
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
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.ModParticles;
import pruebano1.modid.ModSounds;
import pruebano1.modid.item.Top1SpecialItemHelper;
import pruebano1.modid.world.AntiLonTerryDungeonManager;
import pruebano1.modid.world.StoryNpcManager;
import pruebano1.modid.world.StoryProgressionState;
import pruebano1.modid.world.StoryProgressionState.StoryStep;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.List;

/** Entidad personalizada del mod. */
public class JefriPensteinEntity extends HostileEntity implements GeoEntity {

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation DEVIL_IDLE_ANIM = RawAnimation.begin().thenLoop("devil_idle");
    private static final RawAnimation SPAWN_CINEMATIC_ANIM = RawAnimation.begin().thenPlay("spawn_cinematic");
    private static final RawAnimation SPECIAL_SUMMON_ANIM = RawAnimation.begin().thenPlay("special_summon");
    private static final RawAnimation SPECIAL_KOTEX_ANIM = RawAnimation.begin().thenPlay("special_kotex");
    private static final RawAnimation SPECIAL_TELEKINESIS_ANIM = RawAnimation.begin().thenPlay("special_telekinesis");
    private static final RawAnimation PUSH_WAVE_ANIM = RawAnimation.begin().thenPlay("push_wave");
    private static final RawAnimation DEVIL_TRANSFORM_ANIM = RawAnimation.begin().thenPlay("devil_transform");
    private static final RawAnimation DEATH_CAGE_ANIM = RawAnimation.begin().thenPlay("death_cage");

    private static final DustParticleEffect RED_AURA_DUST = new DustParticleEffect(0xFF1111, 1.45F);
    private static final DustParticleEffect ANTI_CYAN_DUST = new DustParticleEffect(0x00F5FF, 1.35F);
    private static final DustParticleEffect ANTI_PURPLE_DUST = new DustParticleEffect(0x9D1EFF, 1.35F);

    private static final TrackedData<Boolean> IN_COMBAT = DataTracker.registerData(
            JefriPensteinEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Boolean> DEVIL_MODE = DataTracker.registerData(
            JefriPensteinEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Integer> SPAWN_CINEMATIC_TICKS = DataTracker.registerData(
            JefriPensteinEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Boolean> DYING_CINEMATIC = DataTracker.registerData(
            JefriPensteinEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Boolean> ANTI_CLONE = DataTracker.registerData(
            JefriPensteinEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private final ServerBossBar bossBar = new ServerBossBar(
            Text.translatable("entity.prueba_no1.jefri_penstein"),
            BossBar.Color.RED,
            BossBar.Style.NOTCHED_10
    );

    private boolean spawnInitialized = false;
    private double anchorGroundY = 64.0D;

    // Control de aparición y oleadas
    private int activeSpecialType = 0;
    private int activeSpecialTicks = 0;
    private int specialCooldown = 70;
    private int lastSpecialUsed = 0;
    private int childrenToSummonCount = 5;

    // Lógica de combate y habilidades
    private int recentDamageWindowTicks = 0;
    private int groundDamageAccumTicks = 0;

    // Cinemática final de muerte en jaula
    private int deathCageTicks = 0;
    private boolean cageBlocksPlaced = false;
    private final List<BlockPos> placedCagePositions = new ArrayList<>();

    public JefriPensteinEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
        this.setPersistent();
        this.experiencePoints = 500;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(IN_COMBAT, false);
        builder.add(DEVIL_MODE, false);
        builder.add(SPAWN_CINEMATIC_TICKS, 0);
        builder.add(DYING_CINEMATIC, false);
        builder.add(ANTI_CLONE, false);
    }

    public boolean isAntiClone() {
        return this.dataTracker.get(ANTI_CLONE);
    }

    public void setAntiClone(boolean antiClone) {
        this.dataTracker.set(ANTI_CLONE, antiClone);
        if (antiClone) {
            this.spawnInitialized = true;
            this.experiencePoints = 0;
            this.bossBar.setColor(BossBar.Color.PURPLE);
            this.bossBar.setName(Text.literal("Anti Jefri Penstein").formatted(Formatting.DARK_PURPLE));
        }
    }

    public boolean isDevilMode() {
        return this.dataTracker.get(DEVIL_MODE);
    }

    /** Updates devil mode purely on the client preview entity (e.g. inside the encyclopedia 3D viewer). */
    public void setClientPreviewDevilMode(boolean devilMode) {
        if (this.getWorld().isClient()) {
            this.dataTracker.set(DEVIL_MODE, devilMode);
        }
    }

    public boolean isInSpawnCinematic() {
        int t = this.dataTracker.get(SPAWN_CINEMATIC_TICKS);
        return t > 0 && t <= 120;
    }

    public int getSpawnCinematicTicks() {
        return this.dataTracker.get(SPAWN_CINEMATIC_TICKS);
    }

    public boolean isDyingCinematic() {
        return this.dataTracker.get(DYING_CINEMATIC);
    }

    public boolean isInAnyCinematic() {
        return this.isInSpawnCinematic() || this.isDyingCinematic();
    }

    public boolean shouldPlayBossMusic() {
        return !this.isAntiClone() && !this.isDyingCinematic() && (this.isInSpawnCinematic() || this.dataTracker.get(IN_COMBAT));
    }

    private int scaledExtraPlayers = 0;

    public float getDamageMultiplier() {
        return (this.isDevilMode() ? 1.20F : 1.0F)
                * BossScalingHelper.damageMultiplierForExtraPlayers(this.scaledExtraPlayers);
    }

    public static DefaultAttributeContainer.Builder createJefriPensteinAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 500.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.28D)
                .add(EntityAttributes.ATTACK_DAMAGE, 10.0D)
                .add(EntityAttributes.ARMOR, 8.0D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.85D)
                .add(EntityAttributes.FOLLOW_RANGE, 56.0D)
                .add(EntityAttributes.STEP_HEIGHT, 1.0D);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(4, new WanderAroundFarGoal(this, 0.8D));
        this.goalSelector.add(5, new LookAtEntityGoal(this, PlayerEntity.class, 32.0F));
        this.goalSelector.add(6, new LookAroundGoal(this));

        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true, BossScalingHelper::isValidCombatTarget));
    }

    /** Procesa el evento o acción solicitada. */
    public void startSpawnCinematic(ServerWorld world, double groundX, double groundY, double groundZ) {
        this.spawnInitialized = true;
        this.anchorGroundY = groundY;
        this.dataTracker.set(SPAWN_CINEMATIC_TICKS, 1);
        this.dataTracker.set(IN_COMBAT, true);
        this.setNoGravity(true);
        this.refreshPositionAndAngles(groundX, groundY + 14.0D, groundZ, this.getYaw(), 0.0F);
        this.triggerAnim("actionController", "spawn_cinematic");

        world.playSound(
                null, groundX, groundY + 8.0D, groundZ,
                SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.HOSTILE, 2.0F, 0.85F
        );
        world.playSound(
                null, groundX, groundY + 8.0D, groundZ,
                SoundEvents.BLOCK_END_PORTAL_SPAWN, SoundCategory.HOSTILE, 1.6F, 1.1F
        );
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);

        this.bossBar.setPercent(Math.max(0.0F, this.getHealth() / this.getMaxHealth()));

        // Control de cámara y cinemática
        if (!this.spawnInitialized) {
            double groundY = findGroundY(world, this.getBlockPos());
            if (this.isAntiClone()) {
                this.spawnInitialized = true;
                this.anchorGroundY = groundY;
                this.dataTracker.set(IN_COMBAT, true);
            } else {
                startSpawnCinematic(world, this.getX(), groundY, this.getZ());
            }
        }
        if (this.isAntiClone() && this.age % 8 == 0) {
            world.spawnParticles(ANTI_CYAN_DUST, this.getX(), this.getBodyY(0.55D), this.getZ(), 2, 0.4D, 0.55D, 0.4D, 0.01D);
            world.spawnParticles(ANTI_PURPLE_DUST, this.getX(), this.getBodyY(0.55D), this.getZ(), 2, 0.4D, 0.55D, 0.4D, 0.01D);
        }

        // Gestión de audio
        if (this.isDyingCinematic()) {
            tickDeathCageCinematic(world);
            return;
        }

        if (this.isInSpawnCinematic()) {
            tickSpawnCinematic(world);
            return;
        }

        if (this.age % 20 == 0) {
            this.scaledExtraPlayers = BossScalingHelper.updateBossScaling(world, this, 60.0D);
        }

        if (!this.isDevilMode() && this.getHealth() <= this.getMaxHealth() * 0.25F) {
            activateDevilMode(world);
        }

        // Efectos de partículas
        if (this.isDevilMode() && this.age % 2 == 0) {
            world.spawnParticles(
                    RED_AURA_DUST,
                    this.getX(), this.getBodyY(0.5D), this.getZ(),
                    4, 0.45D, 0.65D, 0.45D, 0.01D
            );
            world.spawnParticles(
                    ParticleTypes.CRIMSON_SPORE,
                    this.getX(), this.getBodyY(0.5D), this.getZ(),
                    2, 0.35D, 0.55D, 0.35D, 0.02D
            );
        }

        // Lógica de combate y habilidades
        if (!this.isDevilMode() && this.activeSpecialType == 0) {
            if (this.recentDamageWindowTicks > 0) {
                this.recentDamageWindowTicks--;
                this.groundDamageAccumTicks++;
                if (this.groundDamageAccumTicks >= 240) {
                    this.groundDamageAccumTicks = 0;
                    triggerGroundPushWave(world);
                }
            }
        }

        LivingEntity target = this.getTarget();
        if (target == null || !BossScalingHelper.isValidCombatPlayer(target)) {
            this.setTarget(null);
            PlayerEntity nearestPlayer = BossScalingHelper.findClosestValidPlayer(world, this, 48.0D);
            if (nearestPlayer != null) {
                this.setTarget(nearestPlayer);
                target = nearestPlayer;
            } else {
                target = null;
            }
        }

        if (target == null || !target.isAlive()) {
            this.dataTracker.set(IN_COMBAT, false);
            if (this.isDevilMode()) {
                maintainHoverHeight(world, 10.0D, null);
            } else {
                this.setNoGravity(false);
            }
            return;
        }

        this.dataTracker.set(IN_COMBAT, true);
        this.getLookControl().lookAt(target, 30.0F, 30.0F);

        // Lógica de combate y habilidades
        if (this.activeSpecialType != 0) {
            tickActiveSpecialAttack(world, target);
            return;
        }

        // Fase 1
        if (this.isDevilMode()) {
            maintainHoverHeight(world, 10.0D, target);
        } else {
            this.setNoGravity(false);
            double distSq = this.squaredDistanceTo(target);
            if (distSq > 81.0D) {
                this.getNavigation().startMovingTo(target, 1.05D);
            } else if (distSq < 25.0D) {
                this.getNavigation().stop();
            }
        }

        if (this.specialCooldown > 0) {
            this.specialCooldown--;
        } else {
            startNextSpecialAttack(world, target);
        }
    }

    private static final String CINEMATIC_FROZEN_TAG = "jefri_cinematic_frozen";

    /** Procesa el evento o acción solicitada. */
    private void applyCinematicPlayerImmunityAndFreezeMobs(ServerWorld world) {
        Box area = this.getBoundingBox().expand(80.0D);

        // Inmunidad a los jugadores cercanos (sin daño por caída, fuego o ataques)
        List<PlayerEntity> players = world.getEntitiesByClass(PlayerEntity.class, area, PlayerEntity::isAlive);
        for (PlayerEntity player : players) {
            player.fallDistance = 0.0F;
            player.setFireTicks(0);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 10, 4, true, false, false));
        }

        // Control de cámara y cinemática
        List<MobEntity> mobs = world.getEntitiesByClass(
                MobEntity.class,
                area,
                mob -> mob != this && mob.isAlive()
        );
        for (MobEntity mob : mobs) {
            mob.getNavigation().stop();
            mob.setTarget(null);
            mob.setAttacker(null);
            mob.setVelocity(0.0D, Math.min(0.0D, mob.getVelocity().y), 0.0D);
            if (!mob.isAiDisabled()) {
                mob.setAiDisabled(true);
                mob.addCommandTag(CINEMATIC_FROZEN_TAG);
            }
        }
    }

    /** Método auxiliar del módulo. */
    private void releaseCinematicFrozenMobs(ServerWorld world) {
        Box area = this.getBoundingBox().expand(100.0D);
        List<MobEntity> frozenMobs = world.getEntitiesByClass(
                MobEntity.class,
                area,
                mob -> mob.getCommandTags().contains(CINEMATIC_FROZEN_TAG)
        );
        for (MobEntity mob : frozenMobs) {
            mob.setAiDisabled(false);
            mob.removeCommandTag(CINEMATIC_FROZEN_TAG);
        }
    }

    /** Ejecuta la actualización periódica. */
    private void tickSpawnCinematic(ServerWorld world) {
        int ticks = this.getSpawnCinematicTicks();
        this.getNavigation().stop();
        this.setNoGravity(true);
        applyCinematicPlayerImmunityAndFreezeMobs(world);

        PlayerEntity closest = world.getClosestPlayer(this, 48.0D);
        if (closest != null) {
            this.getLookControl().lookAt(closest, 30.0F, 30.0F);
        }

        if (ticks <= 70) {
            // Descenso lento y mágico desde 14 bloques de altura hasta el suelo
            double progress = (double) ticks / 70.0D;
            double currentY = this.anchorGroundY + (14.0D * (1.0D - progress));
            this.setPosition(this.getX(), currentY, this.getZ());
            this.setVelocity(0.0D, 0.0D, 0.0D);

            if (ticks % 3 == 0) {
                world.spawnParticles(
                        ParticleTypes.END_ROD,
                        this.getX(), this.getY() + 1.0D, this.getZ(),
                        5, 0.6D, 0.8D, 0.6D, 0.03D
                );
                world.spawnParticles(
                        ParticleTypes.PORTAL,
                        this.getX(), this.getY() + 0.5D, this.getZ(),
                        8, 0.8D, 0.8D, 0.8D, 0.1D
                );
            }

            if (ticks == 70) {
                // Sección auxiliar
                this.setPosition(this.getX(), this.anchorGroundY, this.getZ());
                world.spawnParticles(
                        ParticleTypes.EXPLOSION,
                        this.getX(), this.anchorGroundY + 0.2D, this.getZ(),
                        3, 0.8D, 0.1D, 0.8D, 0.02D
                );
                world.playSound(
                        null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.ENTITY_WARDEN_SONIC_CHARGE, SoundCategory.HOSTILE, 1.5F, 0.9F
                );
            }
        } else {
            this.setPosition(this.getX(), this.anchorGroundY, this.getZ());
            this.setVelocity(0.0D, 0.0D, 0.0D);
            if (ticks % 4 == 0) {
                world.spawnParticles(
                        ParticleTypes.SOUL_FIRE_FLAME,
                        this.getX(), this.getY() + 0.9D, this.getZ(),
                        4, 0.5D, 0.6D, 0.5D, 0.02D
                );
            }
        }

        if (ticks >= 120) {
            this.dataTracker.set(SPAWN_CINEMATIC_TICKS, 0);
            this.setNoGravity(false);
            this.specialCooldown = 40;
            releaseCinematicFrozenMobs(world);
        } else {
            this.dataTracker.set(SPAWN_CINEMATIC_TICKS, ticks + 1);
        }
    }

    /** Procesa el evento o acción solicitada. */
    private void triggerGroundPushWave(ServerWorld world) {
        this.triggerAnim("actionController", "push_wave");
        world.playSound(
                null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.4F, 1.2F
        );
        world.spawnParticles(
                ParticleTypes.GUST_EMITTER_LARGE,
                this.getX(), this.getY() + 1.0D, this.getZ(),
                1, 0.0D, 0.0D, 0.0D, 0.0D
        );

        List<LivingEntity> nearby = world.getEntitiesByClass(
                LivingEntity.class,
                this.getBoundingBox().expand(9.0D, 4.0D, 9.0D),
                e -> e != this && e.isAlive()
        );
        for (LivingEntity entity : nearby) {
            Vec3d dir = entity.getPos().subtract(this.getPos());
            Vec3d horiz = new Vec3d(dir.x, 0.0D, dir.z);
            if (horiz.lengthSquared() < 0.001D) {
                horiz = new Vec3d(1.0D, 0.0D, 0.0D);
            } else {
                horiz = horiz.normalize();
            }
            entity.setVelocity(horiz.x * 1.95D, 0.65D, horiz.z * 1.95D);
            entity.velocityModified = true;
            if (entity instanceof ServerPlayerEntity serverPlayer) {
                serverPlayer.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(serverPlayer));
            }
        }
    }

    /** Método auxiliar del módulo. */
    private void activateDevilMode(ServerWorld world) {
        this.dataTracker.set(DEVIL_MODE, true);
        this.bossBar.setColor(BossBar.Color.PURPLE);
        this.bossBar.setName(Text.literal(this.isAntiClone() ? "Anti Jefri penstein - Modo Diablo" : "Jefri penstein - Modo Diablo").formatted(Formatting.DARK_RED));
        this.triggerAnim("actionController", "devil_transform");

        world.playSound(
                null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 1.8F, 0.9F
        );
        world.spawnParticles(
                RED_AURA_DUST,
                this.getX(), this.getY() + 1.1D, this.getZ(),
                35, 1.0D, 1.2D, 1.0D, 0.08D
        );
    }

    private void startNextSpecialAttack(ServerWorld world, LivingEntity target) {
        // Sección auxiliar
        int nextAttack = 1 + this.random.nextInt(3);
        if (nextAttack == this.lastSpecialUsed) {
            nextAttack = (nextAttack % 3) + 1;
        }
        this.lastSpecialUsed = nextAttack;
        this.activeSpecialType = nextAttack;
        this.activeSpecialTicks = 0;
        this.anchorGroundY = findGroundY(world, this.getBlockPos());

        if (nextAttack == 1) {
            // Lógica de combate y habilidades
            this.childrenToSummonCount = 2 + this.random.nextInt(3) + Math.min(4, this.scaledExtraPlayers);
            this.triggerAnim("actionController", "special_summon");
            world.playSound(
                    null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.HOSTILE, 1.6F, 1.1F
            );
        } else if (nextAttack == 2) {
            this.triggerAnim("actionController", "special_kotex");
            spawnKotexBarrageInSky(world, target);
        } else {
            this.triggerAnim("actionController", "special_telekinesis");
            world.playSound(
                    null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.HOSTILE, 1.6F, 0.8F
            );
        }
    }

    private void tickActiveSpecialAttack(ServerWorld world, LivingEntity target) {
        this.activeSpecialTicks++;
        this.getNavigation().stop();

        if (this.activeSpecialType == 1) {
            double targetHeight = this.isDevilMode() ? 10.0D : 5.0D;
            maintainHoverHeight(world, targetHeight, target);

            // Efectos de partículas
            if (this.activeSpecialTicks % 2 == 0) {
                world.spawnParticles(
                        ModParticles.WEED_LEAF,
                        this.getX(), this.getY() + 1.5D, this.getZ(),
                        5, 1.4D, 0.6D, 1.4D, 0.04D
                );
            }

            // Invocar los 4 a 6 niños de manera escalonada entre los ticks 20 y 55
            int interval = Math.max(5, 36 / Math.max(1, this.childrenToSummonCount));
            if (this.activeSpecialTicks >= 20
                    && this.activeSpecialTicks < 20 + (this.childrenToSummonCount * interval)
                    && (this.activeSpecialTicks - 20) % interval == 0) {
                summonRandomChildAround(world, target);
            }

            if (this.activeSpecialTicks >= 70) {
                finishSpecialAttack();
            }
        } else if (this.activeSpecialType == 2) {
            // Lógica de combate y habilidades
            if (this.isDevilMode()) {
                maintainHoverHeight(world, 10.0D, target);
            } else {
                this.setVelocity(0.0D, this.getVelocity().y, 0.0D);
            }

            if (this.activeSpecialTicks >= 50) {
                finishSpecialAttack();
            }
        } else if (this.activeSpecialType == 3) {
            double hoverOffset = this.isDevilMode() ? 10.0D : 8.0D;
            maintainHoverHeight(world, hoverOffset, target);

            List<PlayerEntity> nearbyPlayers = world.getEntitiesByClass(
                    PlayerEntity.class,
                    this.getBoundingBox().expand(18.0D, 14.0D, 18.0D),
                    p -> BossScalingHelper.isValidCombatPlayer(p)
            );

            if (this.activeSpecialTicks < 36) {
                // Ticks 1 a 35: Levita a todos los jugadores cercanos a su misma altura
                double bossY = this.getY();
                for (PlayerEntity player : nearbyPlayers) {
                    double dy = (bossY - player.getY()) * 0.22D;
                    player.setVelocity(player.getVelocity().x * 0.3D, Math.clamp(dy, -0.4D, 0.65D), player.getVelocity().z * 0.3D);
                    player.fallDistance = 0.0F;
                    player.velocityModified = true;
                    if (player instanceof ServerPlayerEntity serverPlayer) {
                        serverPlayer.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(serverPlayer));
                    }
                    if (this.activeSpecialTicks % 3 == 0) {
                        world.spawnParticles(
                                ParticleTypes.WITCH,
                                player.getX(), player.getY() + 0.5D, player.getZ(),
                                3, 0.3D, 0.3D, 0.3D, 0.02D
                        );
                    }
                }
            } else if (this.activeSpecialTicks == 36) {
                // Definición de bloques
                world.playSound(
                        null, this.getX(), this.getY(), this.getZ(),
                        ModSounds.SONIDO_ATAQUE_ESPECIAL_1, SoundCategory.HOSTILE, 2.5F, 1.0F
                );
                world.spawnParticles(
                        ParticleTypes.GUST_EMITTER_LARGE,
                        this.getX(), this.getY() + 1.0D, this.getZ(),
                        1, 0.0D, 0.0D, 0.0D, 0.0D
                );

                double launchVy = 2.85D * this.getDamageMultiplier();
                for (PlayerEntity player : nearbyPlayers) {
                    player.setVelocity(player.getVelocity().x * 0.2D, launchVy, player.getVelocity().z * 0.2D);
                    player.velocityModified = true;
                    if (player instanceof ServerPlayerEntity serverPlayer) {
                        serverPlayer.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(serverPlayer));
                    }
                    world.spawnParticles(
                            ParticleTypes.SOUL_FIRE_FLAME,
                            player.getX(), player.getY(), player.getZ(),
                            10, 0.35D, 0.35D, 0.35D, 0.06D
                    );
                }
            }

            if (this.activeSpecialTicks >= 64) {
                finishSpecialAttack();
            }
        }
    }

    private void finishSpecialAttack() {
        this.activeSpecialType = 0;
        this.activeSpecialTicks = 0;
        this.specialCooldown = this.isDevilMode() ? 55 : 80;
        if (!this.isDevilMode()) {
            this.setNoGravity(false);
        }
    }

    private void summonRandomChildAround(ServerWorld world, LivingEntity target) {
        double angle = this.random.nextDouble() * Math.PI * 2.0D;
        double radius = 2.5D + this.random.nextDouble() * 3.5D;
        double sx = this.getX() + Math.cos(angle) * radius;
        double sz = this.getZ() + Math.sin(angle) * radius;
        double sy = findGroundY(world, BlockPos.ofFloored(sx, this.getY(), sz));

        HostileEntity child = switch (this.random.nextInt(4)) {
            case 0 -> ModEntities.YOSTIN_BIBER.create(world, SpawnReason.MOB_SUMMONED);
            case 1 -> ModEntities.VITOR_JUGO.create(world, SpawnReason.MOB_SUMMONED);
            case 2 -> ModEntities.FER_OVILLA.create(world, SpawnReason.MOB_SUMMONED);
            default -> ModEntities.VALENTINA_PRIETA.create(world, SpawnReason.MOB_SUMMONED);
        };

        if (child != null) {
            child.refreshPositionAndAngles(sx, sy, sz, this.random.nextFloat() * 360.0F, 0.0F);
            if (target != null) {
                child.setTarget(target);
            }
            world.spawnEntity(child);
            world.spawnParticles(
                    ModParticles.WEED_LEAF,
                    sx, sy + 0.6D, sz,
                    10, 0.35D, 0.4D, 0.35D, 0.05D
            );
            world.playSound(
                    null, sx, sy, sz,
                    SoundEvents.ENTITY_ILLUSIONER_CAST_SPELL, SoundCategory.HOSTILE, 1.0F, 1.2F
            );
        }
    }

    /** Método auxiliar del módulo. */
    private void spawnKotexBarrageInSky(ServerWorld world, LivingEntity target) {
        double centerX = target.getX();
        double centerZ = target.getZ();
        double skyY = findGroundY(world, target.getBlockPos()) + 12.0D;
        float dmg = 8.0F * this.getDamageMultiplier();

        world.playSound(
                null, centerX, skyY, centerZ,
                SoundEvents.ENTITY_ILLUSIONER_PREPARE_MIRROR, SoundCategory.HOSTILE, 1.8F, 1.1F
        );

        // Definición de bloques
        for (int gx = -4; gx <= 4; gx++) {
            for (int gz = -4; gz <= 4; gz++) {
                double px = centerX + (gx * 3.75D) + ((this.random.nextDouble() - 0.5D) * 1.4D);
                double pz = centerZ + (gz * 3.75D) + ((this.random.nextDouble() - 0.5D) * 1.4D);
                // Sección auxiliar
                boolean allowPickup = this.random.nextInt(7) == 0;
                KotexProjectileEntity kotex = new KotexProjectileEntity(world, this, px, skyY, pz, 22, dmg, allowPickup);
                world.spawnEntity(kotex);
            }
        }
    }

    private void maintainHoverHeight(ServerWorld world, double heightAboveGround, @Nullable LivingEntity target) {
        this.setNoGravity(true);
        double groundY = findGroundY(world, this.getBlockPos());
        double desiredY = groundY + heightAboveGround;
        double dy = (desiredY - this.getY()) * 0.18D;

        double vx = 0.0D;
        double vz = 0.0D;
        if (target != null) {
            double dx = target.getX() - this.getX();
            double dz = target.getZ() - this.getZ();
            double horizDistSq = dx * dx + dz * dz;
            if (horizDistSq > 100.0D) {
                double len = Math.sqrt(horizDistSq);
                vx = (dx / len) * 0.18D;
                vz = (dz / len) * 0.18D;
            }
        }
        this.setVelocity(vx, Math.clamp(dy, -0.35D, 0.35D), vz);
        this.fallDistance = 0.0F;
    }

    private double findGroundY(ServerWorld world, BlockPos pos) {
        int topY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
        return Math.max(world.getBottomY() + 1, topY);
    }

    @Override
    public boolean canTarget(LivingEntity target) {
        if (this.isAntiClone() && AntiLonTerryDungeonManager.isAntiTeam(target)) {
            return false;
        }
        return super.canTarget(target);
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.damage(world, source, amount);
        }
        if (this.isInSpawnCinematic() || this.isDyingCinematic()) {
            return false;
        }
        Entity attacker = source.getAttacker();
        if (attacker == null && source.getSource() instanceof net.minecraft.entity.projectile.ProjectileEntity proj) {
            attacker = proj.getOwner();
        }
        if (this.isAntiClone() && AntiLonTerryDungeonManager.isAntiTeam(attacker)) {
            return false;
        }

        // Lógica de combate y habilidades
        if (!this.isAntiClone() && this.getHealth() - amount <= 0.0F) {
            this.setHealth(1.0F);
            startDeathCageCinematic(world);
            return true;
        }

        boolean damaged = super.damage(world, source, amount);
        if (damaged && !this.isDevilMode()) {
            this.recentDamageWindowTicks = 100;
        }
        return damaged;
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        if (this.isAntiClone() && this.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(ANTI_CYAN_DUST, this.getX(), this.getBodyY(0.5D), this.getZ(), 26, 0.7D, 0.9D, 0.7D, 0.06D);
            serverWorld.spawnParticles(ANTI_PURPLE_DUST, this.getX(), this.getBodyY(0.5D), this.getZ(), 26, 0.7D, 0.9D, 0.7D, 0.06D);
            serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 1.4F, 0.95F);
            AntiLonTerryDungeonManager.onAntiCloneDefeated(serverWorld, this);
        }
        this.bossBar.clearPlayers();
        super.onDeath(damageSource);
    }

    private void startDeathCageCinematic(ServerWorld world) {
        this.activeSpecialType = 0;
        this.dataTracker.set(IN_COMBAT, false);
        this.dataTracker.set(DYING_CINEMATIC, true);
        this.deathCageTicks = 0;
        this.anchorGroundY = findGroundY(world, this.getBlockPos());
        this.setNoGravity(false);
        // Cae bruscamente al suelo
        this.setVelocity(0.0D, -1.8D, 0.0D);
        this.velocityModified = true;
        this.triggerAnim("actionController", "death_cage");

        world.playSound(
                null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_WITHER_BREAK_BLOCK, SoundCategory.HOSTILE, 1.8F, 0.75F
        );
    }

    private void tickDeathCageCinematic(ServerWorld world) {
        this.deathCageTicks++;
        this.getNavigation().stop();
        this.bossBar.setPercent(0.0F);
        applyCinematicPlayerImmunityAndFreezeMobs(world);

        // Caída brusca hasta el suelo en los primeros ticks
        if (this.getY() > this.anchorGroundY + 0.1D && this.deathCageTicks < 14) {
            this.setVelocity(0.0D, -1.8D, 0.0D);
        } else {
            this.setPosition(this.getX(), this.anchorGroundY, this.getZ());
            this.setVelocity(0.0D, 0.0D, 0.0D);
        }

        // En el tick 16 (0.8s): aparece encerrado tras rejas como una jaula
        if (this.deathCageTicks == 16 && !this.cageBlocksPlaced) {
            this.cageBlocksPlaced = true;
            placeTemporaryCageBars(world, this.getBlockPos());
            world.playSound(
                    null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.BLOCKS, 1.6F, 0.8F
            );
            world.playSound(
                    null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_IRON_DOOR_CLOSE, SoundCategory.BLOCKS, 2.0F, 0.7F
            );
        }

        // Gestión de audio
        if (this.deathCageTicks >= 100) {
            // Reglas de protección
            Box area = this.getBoundingBox().expand(80.0D);
            for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class, area, PlayerEntity::isAlive)) {
                player.fallDistance = 0.0F;
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 40, 4, true, false, false));
            }

            removeTemporaryCageBars(world);
            releaseCinematicFrozenMobs(world);
            world.spawnParticles(
                    ParticleTypes.POOF,
                    this.getX(), this.getY() + 1.0D, this.getZ(),
                    35, 0.6D, 0.8D, 0.6D, 0.05D
            );
            // Botín escalado para escuadrón (~4 jugadores)
            int extra = this.scaledExtraPlayers;
            int extraKotex = 6 * extra;
            this.dropStack(world, new ItemStack(ModItem.TOALLA_KOTEX, 16 + this.random.nextInt(9) + extraKotex));
            this.dropStack(world, new ItemStack(ModItem.SCARLET_INGOT, 4 + 3 * extra));
            this.dropStack(world, new ItemStack(ModItem.LONTOTEM, 1 + (extra + 1) / 2));
            this.dropStack(world, new ItemStack(ModItem.JOSE_TORRES_ACCORDION, 1));
            this.dropStack(world, new ItemStack(ModItem.JOTWILS_UPGRADE_SMITHING_TEMPLATE, 1 + extra));
            this.dropStack(world, new ItemStack(ModItem.MILOFANS, 1));
            net.minecraft.entity.ExperienceOrbEntity.spawn(world, this.getPos(), 500 + 180 * extra);
            pruebano1.modid.world.AllyProgressionManager.awardCombatXpNearby(world, this.getPos(), 40.0D, 25);
            pruebano1.modid.world.StoryDialogueManager.broadcastArenaDialogue(
                    world,
                    this,
                    "Jefri Penstein",
                    "Eh, no mamen... me tumbaron todo el changarro... ahí atrás está encerrado el carnal de Lon Terry...",
                    96.0D
            );
            StoryProgressionState story = StoryProgressionState.get(world.getServer());
            if (story != null) {
                story.recordSpecialObject(Top1SpecialItemHelper.KEY_MILOFANS);
                story.advancePast(StoryStep.DEFEAT_JEFRI_PENSTEIN);
                StoryProgressionState.broadcastToAll(world.getServer());
            }
            pruebano1.modid.world.DungeonProgressionState.recordBossDefeated(
                    world,
                    pruebano1.modid.world.DungeonProgressionState.DungeonStage.ISLA_PENSTEIN
            );
            StoryNpcManager.spawnZioxAtIslaPenstein(world, this.getPos());

            // Reproducir el sonido de pedo justo en el instante en que despawnea
            world.playSound(
                    null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.JEFRI_DEATH_FART, SoundCategory.HOSTILE, 2.5F, 1.0F
            );
            this.bossBar.clearPlayers();
            this.discard();
        }
    }

    private void placeTemporaryCageBars(ServerWorld world, BlockPos center) {
        BlockState bars = Blocks.IRON_BARS.getDefaultState();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                for (int dy = 0; dy <= 2; dy++) {
                    BlockPos p = center.add(dx, dy, dz);
                    if (world.getBlockState(p).isAir()) {
                        world.setBlockState(p, bars, 3);
                        this.placedCagePositions.add(p);
                    }
                }
            }
        }
    }

    private void removeTemporaryCageBars(ServerWorld world) {
        for (BlockPos p : this.placedCagePositions) {
            if (world.getBlockState(p).isOf(Blocks.IRON_BARS)) {
                world.setBlockState(p, Blocks.AIR.getDefaultState(), 3);
            }
        }
        this.placedCagePositions.clear();
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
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
    public void setCustomName(@Nullable Text name) {
        super.setCustomName(name);
        if (name != null) {
            this.bossBar.setName(name);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            removeTemporaryCageBars(serverWorld);
            releaseCinematicFrozenMobs(serverWorld);
        }
        this.bossBar.clearPlayers();
        super.remove(reason);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("DevilMode", this.isDevilMode());
        nbt.putDouble("AnchorGroundY", this.anchorGroundY);
        nbt.putBoolean("AntiClone", this.isAntiClone());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.spawnInitialized = true;
        if (nbt.contains("AnchorGroundY")) {
            this.anchorGroundY = nbt.getDouble("AnchorGroundY");
        }
        this.setAntiClone(nbt.getBoolean("AntiClone"));
        if (nbt.contains("DevilMode")) {
            boolean devilMode = nbt.getBoolean("DevilMode");
            this.dataTracker.set(DEVIL_MODE, devilMode);
            if (devilMode) {
                this.setNoGravity(true);
                this.bossBar.setColor(BossBar.Color.PURPLE);
                this.bossBar.setName(Text.literal(this.isAntiClone() ? "Anti Jefri penstein - Modo Diablo" : "Jefri penstein - Modo Diablo").formatted(Formatting.DARK_RED));
            }
        }
        if (this.hasCustomName()) {
            this.bossBar.setName(this.getDisplayName());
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
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            if (this.isDevilMode()) {
                return state.setAndContinue(DEVIL_IDLE_ANIM);
            }
            if (state.isMoving()) {
                return state.setAndContinue(WALK_ANIM);
            }
            return state.setAndContinue(IDLE_ANIM);
        }));

        controllers.add(
                new AnimationController<>(this, "actionController", 2, state -> software.bernie.geckolib.animation.PlayState.STOP)
                        .triggerableAnim("spawn_cinematic", SPAWN_CINEMATIC_ANIM)
                        .triggerableAnim("special_summon", SPECIAL_SUMMON_ANIM)
                        .triggerableAnim("special_kotex", SPECIAL_KOTEX_ANIM)
                        .triggerableAnim("special_telekinesis", SPECIAL_TELEKINESIS_ANIM)
                        .triggerableAnim("push_wave", PUSH_WAVE_ANIM)
                        .triggerableAnim("devil_transform", DEVIL_TRANSFORM_ANIM)
                        .triggerableAnim("death_cage", DEATH_CAGE_ANIM)
        );
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
