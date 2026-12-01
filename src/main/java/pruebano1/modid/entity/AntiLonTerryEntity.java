package pruebano1.modid.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributeInstance;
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
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.ModParticles;
import pruebano1.modid.ModSounds;
import pruebano1.modid.item.Top1SpecialItemHelper;
import pruebano1.modid.network.AntiColossalAttackPayload;
import pruebano1.modid.network.AntiGlitchWavePayload;
import pruebano1.modid.world.AntiLonTerryDungeonManager;
import pruebano1.modid.world.AntiLonTerryDungeonPiece;
import pruebano1.modid.world.AntiLonTerryDungeonStructure;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.StoryDialogueManager;
import pruebano1.modid.world.StoryNpcManager;
import pruebano1.modid.world.StoryProgressionState;
import pruebano1.modid.world.StoryProgressionState.StoryStep;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Entidad personalizada del mod. */
public class AntiLonTerryEntity extends HostileEntity implements GeoEntity {

    public static final double PHASE_1_SCALE = 1.0D;
    public static final double PHASE_2_SCALE = 2.4D;
    public static final int TRANSITION_DURATION_TICKS = 40;

    public static final int SPECIAL_NONE = 0;
    public static final int SPECIAL_BLINK_STRIKE = 1;
    public static final int SPECIAL_GLITCH_BARRAGE = 2;
    public static final int SPECIAL_GIANT_SLAM = 3;
    public static final int SPECIAL_ERROR_PILLARS = 4;
    public static final int SPECIAL_COLOSSAL_CRUSH = 5;
    public static final int SPECIAL_HAND_GRAB = 6;

    public static final int COLOSSAL_CRUSH_TOTAL_TICKS = 76;
    public static final int COLOSSAL_SLAM_TICK = 48;
    public static final float COLOSSAL_CRUSH_RADIUS = 5.75F;
    public static final int HAND_GRAB_DURATION_TICKS = 160;
    public static final int HAND_GRAB_REQUIRED_TAPS = 28;
    private static final int HAND_GRAB_AFTERMATH_TICKS = 14;

    public static final int SIDE_NORTH = 0;
    public static final int SIDE_SOUTH = 1;
    public static final int SIDE_WEST = 2;
    public static final int SIDE_EAST = 3;
    public static final int PHASE3_TELEPORT_DURATION = 20;

    private static final Map<UUID, AntiLonTerryEntity> ACTIVE_GRAB_BY_PLAYER = new ConcurrentHashMap<>();

    public static final int GLITCH_NONE = 0;
    public static final int GLITCH_TYPE_CHROMATIC_SPLIT = 1;
    public static final int GLITCH_TYPE_SLICE_SHEAR = 2;
    public static final int GLITCH_TYPE_CORRUPTED_INVERT = 3;
    public static final int GLITCH_TYPE_PHANTOM_ECHO = 4;
    public static final int GLITCH_TYPE_STATIC_SCRAMBLE = 5;
    private static final int GLITCH_TYPE_COUNT = 5;

    private static final double ARENA_RANGE = 72.0D;

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");
    private static final RawAnimation BLINK_STRIKE_ANIM = RawAnimation.begin().thenPlay("blink_strike");
    private static final RawAnimation GLITCH_BARRAGE_ANIM = RawAnimation.begin().thenPlay("glitch_barrage");
    private static final RawAnimation GIANT_SLAM_ANIM = RawAnimation.begin().thenPlay("giant_slam");
    private static final RawAnimation PHASE_TRANSITION_ANIM = RawAnimation.begin().thenPlay("phase_transition");
    private static final RawAnimation CINEMATIC_SPAWN_INTRO_ANIM = RawAnimation.begin().thenPlay("cinematic_spawn_intro");
    private static final RawAnimation CINEMATIC_CONFISCATE_ANIM = RawAnimation.begin().thenLoop("cinematic_confiscate");
    private static final RawAnimation CINEMATIC_EXECUTE_SLASH_ANIM = RawAnimation.begin().thenPlay("cinematic_execute_slash");
    private static final RawAnimation CINEMATIC_KNEEL_OVERLOAD_ANIM = RawAnimation.begin().thenLoop("cinematic_kneel_overload");
    private static final RawAnimation CINEMATIC_RISE_LAUGH_ANIM = RawAnimation.begin().thenPlay("cinematic_rise_laugh");
    private static final RawAnimation CINEMATIC_METEOR_ARRIVAL_ANIM = RawAnimation.begin().thenPlay("cinematic_meteor_arrival");
    private static final RawAnimation CINEMATIC_ASCENSION_FLOAT_ANIM = RawAnimation.begin().thenLoop("cinematic_ascension_float");
    private static final RawAnimation CINEMATIC_CROWN_EQUIP_ANIM = RawAnimation.begin().thenPlay("cinematic_crown_equip");
    private static final RawAnimation CINEMATIC_DEATH_COLLAPSE_ANIM = RawAnimation.begin().thenPlay("cinematic_death_collapse");
    private static final RawAnimation CINEMATIC_DEATH_ASCEND_ANIM = RawAnimation.begin().thenLoop("cinematic_death_ascend");

    public static final int SCENE_NONE = 0;
    public static final int SCENE_ZONA_ANTI_INTRO = 1;
    public static final int SCENE_SPAWN_SHORT = 2;
    public static final int SCENE_PHASE1_DEFEAT = 3;
    public static final int SCENE_PHASE2_RETURN = 4;
    public static final int SCENE_PHASE2_DEFEAT = 5;
    public static final int SCENE_PHASE3_ASCENSION = 6;
    public static final int SCENE_FINAL_DEFEAT = 7;

    public static final int ZONA_ANTI_INTRO_DURATION_TICKS = 680;
    public static final int SPAWN_SHORT_DURATION_TICKS = 115;
    public static final int PHASE1_DEFEAT_DURATION_TICKS = 260;
    public static final int PHASE2_RETURN_DURATION_TICKS = 110;
    public static final int PHASE2_DEFEAT_DURATION_TICKS = 260;
    public static final int PHASE3_ASCENSION_DURATION_TICKS = 400;
    public static final int FINAL_DEFEAT_DISINTEGRATE_TICK = 365;
    public static final int FINAL_DEFEAT_TOTAL_TICKS = 560;

    public static final int MUSIC_NONE = 0;
    public static final int MUSIC_INTRO = 1;
    public static final int MUSIC_BOSS = 2;
    public static final int MUSIC_PHASE3 = 3;
    public static final int MUSIC_DEFEAT = 4;

    private static final DustParticleEffect CYAN_GLITCH_DUST = new DustParticleEffect(0x00F5FF, 1.35F);
    private static final DustParticleEffect PURPLE_GLITCH_DUST = new DustParticleEffect(0x9D1EFF, 1.45F);
    private static final DustParticleEffect GOLD_REYNOSA_DUST = new DustParticleEffect(0xF5B942, 1.50F);

    private static final TrackedData<Integer> PHASE = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Integer> TRANSITION_TICKS = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Integer> PHASE3_TICKS = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Boolean> MOVING = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Integer> ACTIVE_SPECIAL = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Integer> GLITCH_TYPE = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Integer> GLITCH_TICKS_REMAINING = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Integer> GLITCH_TOTAL_TICKS = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Integer> GLITCH_SEED = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Boolean> VANISHED = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Integer> PHASE3_SIDE = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Integer> PHASE3_TELEPORT_TICKS = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Boolean> DUNGEON_SUSPENDED = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Boolean> INTRO_FROZEN = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Boolean> DISINTEGRATING = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Integer> DISINTEGRATION_TICKS = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Integer> CINEMATIC_SCENE = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Integer> CINEMATIC_TICK = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Integer> ZIOX_ACTOR_ID = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<BlockPos> CINEMATIC_ANCHOR = DataTracker.registerData(
            AntiLonTerryEntity.class, TrackedDataHandlerRegistry.BLOCK_POS
    );

    public static final int DISINTEGRATION_DURATION_TICKS = 80;

    private static final class GlitchOrb {
        Vec3d pos;
        Vec3d vel;
        int ticksRemaining;
        float damage;

        GlitchOrb(Vec3d pos, Vec3d vel, int ticksRemaining, float damage) {
            this.pos = pos;
            this.vel = vel;
            this.ticksRemaining = ticksRemaining;
            this.damage = damage;
        }
    }

    private static final class ErrorPillar {
        final double x;
        final double y;
        final double z;
        int ticksElapsed;
        boolean erupted;
        final float damage;

        ErrorPillar(double x, double y, double z, float damage) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.damage = damage;
        }
    }

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private final ServerBossBar bossBar = new ServerBossBar(
            Text.translatable("entity.prueba_no1.anti_lon_terry"),
            BossBar.Color.BLUE,
            BossBar.Style.NOTCHED_12
    );

    private int clientPreviewPhase = 0;

    private int scaledExtraPlayers = 0;
    private int specialCooldown = 55;
    private int specialTicks = 0;
    private int glitchWaveCooldown = 25;
    private int lastSpecialUsed = SPECIAL_NONE;
    private int glitchCooldown = 40;
    private int lastGlitchType = GLITCH_NONE;
    private boolean slamWaveActive = false;
    private int slamWaveTicks = 0;
    private final Set<UUID> slamWaveHitPlayers = new HashSet<>();

    // Lógica de combate y habilidades
    private int colossalCrushCooldown = 140;
    private Vec3d colossalReturnPos = Vec3d.ZERO;
    private double arenaCenterX;
    private double arenaBaseY;
    private double arenaCenterZ;
    private double arenaHalfSpan = 28.0D;
    private double leftTargetX;
    private double leftTargetY;
    private double leftTargetZ;
    private double rightTargetX;
    private double rightTargetY;
    private double rightTargetZ;
    private boolean colossalSlamExecuted = false;

    // Estado del ataque Mano Gigante de Agarre (8 segundos)
    private int handGrabCooldown = 110;
    @Nullable
    private UUID activeGrabPlayerUuid = null;
    private Vec3d activeGrabPos = Vec3d.ZERO;
    private int activeGrabTicks = 0;
    private int activeGrabTaps = 0;
    private int activeGrabOutcome = AntiColossalAttackPayload.GRAB_OUTCOME_HOLDING;
    private int activeGrabAftermathTicks = 0;
    private long lastTapWorldTick = -1L;
    private int tapsInCurrentTick = 0;

    // Fase 3
    private boolean arenaAnchorLocked = false;
    private int phase3TeleportCooldown = 160;
    private final Set<UUID> handledHandProjectiles = new HashSet<>();
    private boolean dungeonControlled = false;
    private boolean finalRewardsDropped = false;
    private boolean awaitingPhase2Cinematic = false;
    private boolean awaitingPhase3Cinematic = false;
    private boolean autoSpawnCinematicChecked = false;

    private final List<GlitchOrb> activeOrbs = new ArrayList<>();
    private final List<ErrorPillar> activePillars = new ArrayList<>();

    public AntiLonTerryEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
        this.setPersistent();
        this.experiencePoints = 5000;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(PHASE, 1);
        builder.add(TRANSITION_TICKS, 0);
        builder.add(PHASE3_TICKS, 0);
        builder.add(MOVING, false);
        builder.add(ACTIVE_SPECIAL, SPECIAL_NONE);
        builder.add(GLITCH_TYPE, GLITCH_NONE);
        builder.add(GLITCH_TICKS_REMAINING, 0);
        builder.add(GLITCH_TOTAL_TICKS, 0);
        builder.add(GLITCH_SEED, 0);
        builder.add(VANISHED, false);
        builder.add(PHASE3_SIDE, -1);
        builder.add(PHASE3_TELEPORT_TICKS, 0);
        builder.add(DUNGEON_SUSPENDED, false);
        builder.add(INTRO_FROZEN, false);
        builder.add(DISINTEGRATING, false);
        builder.add(DISINTEGRATION_TICKS, 0);
        builder.add(CINEMATIC_SCENE, SCENE_NONE);
        builder.add(CINEMATIC_TICK, 0);
        builder.add(ZIOX_ACTOR_ID, -1);
        builder.add(CINEMATIC_ANCHOR, BlockPos.ORIGIN);
    }

    @Override
    public void onTrackedDataSet(TrackedData<?> data) {
        super.onTrackedDataSet(data);
        if (PHASE.equals(data)) {
            this.calculateDimensions();
        }
    }

    @Override
    protected EntityDimensions getBaseDimensions(EntityPose pose) {
        if (!this.isClientPreview() && this.getPhase() >= 3) {
            float s = Math.max(1.0F, this.getScaleFactor());
            return EntityDimensions.fixed(22.0F / s, 28.0F / s);
        }
        return super.getBaseDimensions(pose);
    }

    public static DefaultAttributeContainer.Builder createAntiLonTerryAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 2400.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.33D)
                .add(EntityAttributes.ATTACK_DAMAGE, 14.0D)
                .add(EntityAttributes.ARMOR, 12.0D)
                .add(EntityAttributes.ARMOR_TOUGHNESS, 4.0D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.80D)
                .add(EntityAttributes.FOLLOW_RANGE, ARENA_RANGE)
                .add(EntityAttributes.STEP_HEIGHT, 1.2D)
                .add(EntityAttributes.SCALE, PHASE_1_SCALE);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new MeleeAttackGoal(this, 1.12D, false));
        this.goalSelector.add(2, new WanderAroundFarGoal(this, 0.85D));
        this.goalSelector.add(3, new LookAtEntityGoal(this, PlayerEntity.class, 48.0F));
        this.goalSelector.add(4, new LookAroundGoal(this));

        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true,
                (entity, serverWorld) -> BossScalingHelper.isValidCombatTarget(entity, serverWorld) && !this.isGrabbedPlayer(entity)));
    }

    public int getPhase() {
        if (this.clientPreviewPhase > 0) {
            return this.clientPreviewPhase;
        }
        return this.dataTracker.get(PHASE);
    }

    public int getTransitionTicks() {
        return this.dataTracker.get(TRANSITION_TICKS);
    }

    public boolean isTransitioning() {
        return this.dataTracker.get(TRANSITION_TICKS) > 0;
    }

    public int getPhase3Ticks() {
        return this.dataTracker.get(PHASE3_TICKS);
    }

    public boolean isMovingClient() {
        return this.dataTracker.get(MOVING);
    }

    public boolean isClientPreview() {
        return this.clientPreviewPhase > 0;
    }

    public int getGlitchType() {
        if (this.isClientPreview()) {
            return GLITCH_NONE;
        }
        return this.dataTracker.get(GLITCH_TYPE);
    }

    public int getGlitchTicksRemaining() {
        return this.dataTracker.get(GLITCH_TICKS_REMAINING);
    }

    public int getGlitchTotalTicks() {
        return this.dataTracker.get(GLITCH_TOTAL_TICKS);
    }

    public int getGlitchSeed() {
        return this.dataTracker.get(GLITCH_SEED);
    }

    public boolean isGlitching() {
        return !this.isClientPreview()
                && this.isAlive()
                && this.deathTime == 0
                && this.getGlitchType() != GLITCH_NONE
                && this.getGlitchTicksRemaining() > 0;
    }

    public boolean isVanished() {
        return !this.isClientPreview() && (this.dataTracker.get(VANISHED) || this.dataTracker.get(DUNGEON_SUSPENDED));
    }

    public boolean isDungeonSuspended() {
        return !this.isClientPreview() && this.dataTracker.get(DUNGEON_SUSPENDED);
    }

    public boolean isIntroFrozen() {
        return !this.isClientPreview() && this.dataTracker.get(INTRO_FROZEN);
    }

    public boolean isDisintegrating() {
        return !this.isClientPreview() && this.dataTracker.get(DISINTEGRATING);
    }

    public int getDisintegrationTicks() {
        return this.dataTracker.get(DISINTEGRATION_TICKS);
    }

    public boolean isDungeonControlled() {
        return this.dungeonControlled;
    }

    public int getCinematicScene() {
        if (this.isClientPreview()) {
            return SCENE_NONE;
        }
        return this.dataTracker.get(CINEMATIC_SCENE);
    }

    public int getCinematicTick() {
        return this.dataTracker.get(CINEMATIC_TICK);
    }

    public int getZioxActorId() {
        return this.dataTracker.get(ZIOX_ACTOR_ID);
    }

    public BlockPos getCinematicAnchorPos() {
        return this.dataTracker.get(CINEMATIC_ANCHOR);
    }

    public boolean isInAnyCinematic() {
        return this.getCinematicScene() != SCENE_NONE;
    }

    public boolean isRenderingCenterPhase3Ascension() {
        return this.getCinematicScene() == SCENE_PHASE3_ASCENSION && this.getCinematicTick() < 250;
    }

    public int getDesiredMusicTrack() {
        if (this.isClientPreview() || this.isDungeonSuspended()) {
            return MUSIC_NONE;
        }
        int scene = this.getCinematicScene();
        if (scene == SCENE_FINAL_DEFEAT || this.isDisintegrating()) {
            return MUSIC_DEFEAT;
        }
        if (scene == SCENE_ZONA_ANTI_INTRO || scene == SCENE_SPAWN_SHORT) {
            return MUSIC_INTRO;
        }
        if (scene == SCENE_PHASE3_ASCENSION || this.getPhase() >= 3) {
            return MUSIC_PHASE3;
        }
        if (this.isAlive() && !this.isRemoved()) {
            return MUSIC_BOSS;
        }
        return MUSIC_NONE;
    }

    public int startZonaAntiIntroCinematic(ServerWorld world, int zioxEntityId, BlockPos spawnPos) {
        this.dataTracker.set(ZIOX_ACTOR_ID, zioxEntityId);
        this.dataTracker.set(CINEMATIC_ANCHOR, spawnPos != null ? spawnPos : this.getBlockPos());
        this.startCinematic(world, SCENE_ZONA_ANTI_INTRO);
        return ZONA_ANTI_INTRO_DURATION_TICKS;
    }

    public void startCinematic(ServerWorld world, int scene) {
        if (world == null || scene == SCENE_NONE) {
            return;
        }
        if (scene == SCENE_PHASE2_RETURN && this.getPhase() < 2) {
            beginPhase2Transition(world);
        } else if (scene == SCENE_PHASE3_ASCENSION && this.getPhase() < 3) {
            beginPhase3Transition(world);
        }

        resolveArenaCenterForSpecial(world);
        this.autoSpawnCinematicChecked = true;
        this.endSpecial();
        this.activeOrbs.clear();
        this.activePillars.clear();
        this.slamWaveActive = false;
        this.dataTracker.set(TRANSITION_TICKS, 0);
        this.dataTracker.set(GLITCH_TYPE, GLITCH_NONE);
        this.dataTracker.set(GLITCH_TICKS_REMAINING, 0);
        this.dataTracker.set(GLITCH_TOTAL_TICKS, 0);
        this.getNavigation().stop();
        this.setVelocity(Vec3d.ZERO);
        this.dataTracker.set(MOVING, false);

        BlockPos anchorBlock = BlockPos.ofFloored(this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ);
        this.dataTracker.set(CINEMATIC_ANCHOR, anchorBlock);

        if (scene == SCENE_FINAL_DEFEAT) {
            this.setHealth(1.0F);
            this.bossBar.setPercent(0.0F);
            this.dataTracker.set(INTRO_FROZEN, true);
            this.dataTracker.set(DUNGEON_SUSPENDED, false);
            this.dataTracker.set(VANISHED, false);
            this.setInvisible(false);
            this.setNoGravity(true);
            this.endColossalAndGrabCleanly(world);
            if (this.getPhase() >= 3 && this.getPhase3Side() >= 0) {
                this.dataTracker.set(CINEMATIC_TICK, 0);
            } else {
                this.dataTracker.set(PHASE3_SIDE, -1);
                this.broadcastForceClearColossal(world);
                this.teleport(world, this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ, Set.of(), 0.0F, 0.0F, false);
                this.setBodyYaw(0.0F);
                this.setHeadYaw(0.0F);
                this.dataTracker.set(CINEMATIC_TICK, 100);
            }
            this.dataTracker.set(CINEMATIC_SCENE, SCENE_FINAL_DEFEAT);
            return;
        }

        this.dataTracker.set(PHASE3_SIDE, -1);
        this.broadcastForceClearColossal(world);
        this.dataTracker.set(DUNGEON_SUSPENDED, false);
        this.dataTracker.set(VANISHED, false);
        this.setInvisible(false);
        this.dataTracker.set(INTRO_FROZEN, true);

        if (scene == SCENE_PHASE1_DEFEAT) {
            this.awaitingPhase2Cinematic = this.dungeonControlled;
            this.setNoGravity(false);
            this.teleport(world, this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ, Set.of(), 0.0F, 0.0F, false);
            this.setBodyYaw(0.0F);
            this.setHeadYaw(0.0F);
        } else if (scene == SCENE_PHASE2_RETURN) {
            this.awaitingPhase2Cinematic = false;
            this.dataTracker.set(PHASE, 2);
            this.setAttributeScale(PHASE_1_SCALE);
            this.setNoGravity(true);
            this.teleport(world, this.arenaCenterX, this.arenaBaseY + 14.0D, this.arenaCenterZ, Set.of(), 0.0F, 0.0F, false);
            this.setBodyYaw(0.0F);
            this.setHeadYaw(0.0F);
        } else if (scene == SCENE_PHASE2_DEFEAT) {
            this.awaitingPhase3Cinematic = this.dungeonControlled;
            this.setNoGravity(false);
            this.teleport(world, this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ, Set.of(), 0.0F, 0.0F, false);
            this.setBodyYaw(0.0F);
            this.setHeadYaw(0.0F);
        } else if (scene == SCENE_PHASE3_ASCENSION) {
            this.awaitingPhase3Cinematic = false;
            this.dataTracker.set(PHASE, 3);
            this.setAttributeScale(PHASE_2_SCALE);
            this.setNoGravity(true);
            this.teleport(world, this.arenaCenterX, this.arenaBaseY + 1.5D, this.arenaCenterZ, Set.of(), 0.0F, 0.0F, false);
            this.setBodyYaw(0.0F);
            this.setHeadYaw(0.0F);
        } else if (scene == SCENE_ZONA_ANTI_INTRO || scene == SCENE_SPAWN_SHORT) {
            this.setNoGravity(false);
            this.setBodyYaw(0.0F);
            this.setHeadYaw(0.0F);
        }

        this.dataTracker.set(CINEMATIC_TICK, 0);
        this.dataTracker.set(CINEMATIC_SCENE, scene);
    }

    private void tickCinematic(ServerWorld world) {
        int scene = this.getCinematicScene();
        int t = this.getCinematicTick() + 1;
        this.dataTracker.set(CINEMATIC_TICK, t);

        this.getNavigation().stop();
        this.setVelocity(Vec3d.ZERO);
        this.dataTracker.set(MOVING, false);
        this.bossBar.setVisible(scene != SCENE_ZONA_ANTI_INTRO && !this.isVanished() && !this.isDungeonSuspended());
        this.bossBar.setPercent(scene == SCENE_FINAL_DEFEAT
                ? 0.0F
                : Math.max(0.0F, this.getHealth() / Math.max(1.0F, this.getMaxHealth())));

        if (t % 10 == 1) {
            protectPlayersDuringCinematic(world);
        }

        switch (scene) {
            case SCENE_ZONA_ANTI_INTRO -> tickZonaAntiIntroCinematic(world, t);
            case SCENE_SPAWN_SHORT -> tickSpawnShortCinematic(world, t);
            case SCENE_PHASE1_DEFEAT, SCENE_PHASE2_DEFEAT -> tickPhaseDefeatCinematic(world, scene, t);
            case SCENE_PHASE2_RETURN -> tickPhase2ReturnCinematic(world, t);
            case SCENE_PHASE3_ASCENSION -> tickPhase3AscensionCinematic(world, t);
            case SCENE_FINAL_DEFEAT -> tickFinalDefeatCinematic(world, t);
            default -> finishCinematicAndResume(world);
        }
    }

    private void tickZonaAntiIntroCinematic(ServerWorld world, int t) {
        MinecraftServer server = world.getServer();
        if (t == 1) {
            spawnCosmeticBolt(world, this.getX(), this.getY(), this.getZ());
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 1.7F, 0.85F);
            spawnGlitchBurst(world, this.getX(), this.getBodyY(0.5D), this.getZ(), 24);
        } else if (t == 12 && server != null) {
            StoryDialogueManager.broadcastLineGroup(
                    server,
                    "Ziox",
                    this.getZioxActorId(),
                    "Ahí está el cabrón... mira nomás cómo tiene todo el lugar glitcheado.",
                    false
            );
        } else if (t == 105 && server != null) {
            StoryDialogueManager.broadcastLineGroup(
                    server,
                    "Anti Lon Terry",
                    this.getId(),
                    "Hasta que caen, Los MoMos. Qué buen paro me hicieron paseando cinco piezas del TOP 1 de Reynosa Tamaulipas por todo el mapa, porque aquí yo ya traigo el Token Pirata.",
                    false
            );
        } else if (t == 225) {
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.HOSTILE, 1.8F, 0.65F);
        } else if (t == 235 && server != null) {
            StoryProgressionState story = StoryProgressionState.get(server);
            if (story != null) {
                StoryDialogueManager.confiscateFiveObjectsFromPlayers(server, story);
            }
            spawnCosmeticBolt(world, this.getX(), this.getY(), this.getZ());
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 2.0F, 0.72F);
            spawnGlitchBurst(world, this.getX(), this.getBodyY(0.7D), this.getZ(), 32);
        } else if (t == 360 && server != null) {
            StoryDialogueManager.broadcastLineGroup(
                    server,
                    "Ziox",
                    this.getZioxActorId(),
                    "Pérame tantito, no te vas a pasar de lanza así nomás...",
                    false
            );
        } else if (t == 445 && server != null) {
            StoryDialogueManager.broadcastLineGroup(
                    server,
                    "Anti Lon Terry",
                    this.getId(),
                    "Tú siempre de metiche, carnal. Qué sarra verte aquí todavía.",
                    false
            );
        } else if (t == 532) {
            Entity ze = world.getEntityById(this.getZioxActorId());
            Vec3d zp = ze != null
                    ? ze.getPos()
                    : new Vec3d(this.arenaCenterX - 3.0D, this.arenaBaseY, this.arenaCenterZ + 8.0D);
            double sx = zp.x + 1.5D;
            double sz = zp.z - 1.6D;
            float slashYaw = MathHelper.wrapDegrees(
                    (float) (MathHelper.atan2(zp.z - sz, zp.x - sx) * (180.0D / Math.PI)) - 90.0F
            );
            this.teleport(world, sx, zp.y, sz, Set.of(), slashYaw, 0.0F, false);
            this.setBodyYaw(slashYaw);
            this.setHeadYaw(slashYaw);
            world.playSound(null, sx, zp.y, sz,
                    ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 1.8F, 1.2F);
            spawnGlitchBurst(world, sx, zp.y + 1.0D, sz, 20);
        } else if (t == 550) {
            Entity ze = world.getEntityById(this.getZioxActorId());
            if (ze instanceof ZioxEntity ziox && ziox.isAlive()) {
                spawnCosmeticBolt(world, ziox.getX(), ziox.getY(), ziox.getZ());
                StoryNpcManager.killZioxInZonaAntiIntro(world, ziox, this);
            }
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 2.0F, 0.7F);
        } else if (t == 588) {
            this.teleport(world, this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ, Set.of(), 0.0F, 0.0F, false);
            this.setBodyYaw(0.0F);
            this.setHeadYaw(0.0F);
            world.playSound(null, this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ,
                    SoundEvents.ENTITY_WITHER_AMBIENT, SoundCategory.HOSTILE, 1.9F, 0.68F);
        }

        if (t >= 588 && t < ZONA_ANTI_INTRO_DURATION_TICKS) {
            double floatProgress = MathHelper.clamp((t - 588) / 36.0D, 0.0D, 1.0D);
            double targetY = this.arenaBaseY + (1.0D - Math.pow(1.0D - floatProgress, 2.0D)) * 1.4D;
            this.setNoGravity(true);
            this.refreshPositionAndAngles(this.arenaCenterX, targetY, this.arenaCenterZ, 0.0F, 0.0F);
        }

        if (t >= ZONA_ANTI_INTRO_DURATION_TICKS) {
            this.setNoGravity(false);
            this.refreshPositionAndAngles(this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ, 0.0F, 0.0F);
            finishCinematicAndResume(world);
        }
    }

    private void tickSpawnShortCinematic(ServerWorld world, int t) {
        if (t == 1) {
            spawnCosmeticBolt(world, this.getX(), this.getY(), this.getZ());
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 1.8F, 0.85F);
        }
        if (t % 10 == 0) {
            spawnGlitchBurst(world, this.getX(), this.getBodyY(0.5D), this.getZ(), 14);
        }
        if (t >= SPAWN_SHORT_DURATION_TICKS) {
            finishCinematicAndResume(world);
        }
    }

    private void tickPhaseDefeatCinematic(ServerWorld world, int scene, int t) {
        MinecraftServer server = world.getServer();
        boolean phase1 = scene == SCENE_PHASE1_DEFEAT;
        if (t == 1) {
            world.playSound(null, this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ,
                    ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 2.0F, 0.72F);
            spawnGlitchBurst(world, this.arenaCenterX, this.getBodyY(0.5D), this.arenaCenterZ, 30);
        } else if (t == 15 && server != null) {
            StoryDialogueManager.broadcastLineGroup(
                    server,
                    "Anti Lon Terry",
                    this.getId(),
                    phase1
                            ? "¿Creen que con ese rasguño se me acaba el corrido? Aguántense el código roto..."
                            : "¡Puro error de sistema! Ni entre todos me tumban la señal...",
                    false
            );
        } else if (t == 100) {
            this.setNoGravity(true);
            world.playSound(null, this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ,
                    SoundEvents.ENTITY_WITHER_AMBIENT, SoundCategory.HOSTILE, 1.8F, 0.65F);
        } else if (t == 135 && server != null) {
            StoryDialogueManager.broadcastLineGroup(
                    server,
                    "Anti Lon Terry",
                    this.getId(),
                    phase1
                            ? "¡Salgan, copias chafas! Enséñenles quién manda en Zona Anti."
                            : "¡Segunda oleada! A ver si siguen tan bravos cuando el server se parta.",
                    false
            );
        }

        if (t >= 100 && t < 250) {
            double u = MathHelper.clamp((t - 100) / 50.0D, 0.0D, 1.0D);
            double lift = this.arenaBaseY + u * 2.4D;
            this.refreshPositionAndAngles(this.arenaCenterX, lift, this.arenaCenterZ, 0.0F, 0.0F);
        }

        if (t == 155 || t == 175 || t == 195 || t == 215 || t == 235) {
            double angle = ((t - 155) / 20.0D) * (Math.PI * 0.5D) + (phase1 ? 0.4D : 1.1D);
            double rx = this.arenaCenterX + Math.cos(angle) * 14.0D;
            double rz = this.arenaCenterZ + Math.sin(angle) * 14.0D;
            spawnCosmeticBolt(world, rx, this.arenaBaseY, rz);
            spawnGlitchBurst(world, rx, this.arenaBaseY + 1.2D, rz, 18);
        }

        if (t == 250) {
            world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER,
                    this.arenaCenterX, this.arenaBaseY + 2.5D, this.arenaCenterZ, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 2.0D, this.arenaCenterZ,
                    ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 2.0F, 0.78F);
            this.dataTracker.set(VANISHED, true);
            this.setInvisible(true);
        }

        if (t >= PHASE1_DEFEAT_DURATION_TICKS) {
            this.dataTracker.set(CINEMATIC_SCENE, SCENE_NONE);
            this.dataTracker.set(CINEMATIC_TICK, 0);
            this.dataTracker.set(INTRO_FROZEN, false);
            this.setNoGravity(false);
            this.refreshPositionAndAngles(this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ, 0.0F, 0.0F);
            if (phase1) {
                AntiLonTerryDungeonManager.onBossPhase1Complete(world, this);
            } else {
                AntiLonTerryDungeonManager.onBossPhase2Complete(world, this);
            }
        }
    }

    private void tickPhase2ReturnCinematic(ServerWorld world, int t) {
        MinecraftServer server = world.getServer();
        if (t <= 35) {
            double p = t / 35.0D;
            double y = this.arenaBaseY + 14.0D * (1.0D - p * p);
            double s = MathHelper.lerp(p, PHASE_1_SCALE, PHASE_2_SCALE);
            this.setAttributeScale(s);
            this.refreshPositionAndAngles(this.arenaCenterX, y, this.arenaCenterZ, 0.0F, 0.0F);
        }
        if (t == 20 && server != null) {
            StoryDialogueManager.broadcastLineGroup(
                    server,
                    "Anti Lon Terry",
                    this.getId(),
                    "Ya estuvo bueno de calentar el parche... ahora sí se vienen los madrazos de verdad.",
                    false
            );
        }
        if (t == 35) {
            this.setNoGravity(false);
            this.setAttributeScale(PHASE_2_SCALE);
            this.refreshPositionAndAngles(this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ, 0.0F, 0.0F);
            spawnCosmeticBolt(world, this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ);
            world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER,
                    this.arenaCenterX, this.arenaBaseY + 1.5D, this.arenaCenterZ, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            world.playSound(null, this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ,
                    ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 2.2F, 0.68F);
        }
        if (t >= PHASE2_RETURN_DURATION_TICKS) {
            this.setAttributeScale(PHASE_2_SCALE);
            finishCinematicAndResume(world);
        }
    }

    private void tickPhase3AscensionCinematic(ServerWorld world, int t) {
        MinecraftServer server = world.getServer();
        if (t < 180) {
            double u = MathHelper.clamp(t / 180.0D, 0.0D, 1.0D);
            double y = this.arenaBaseY + 1.5D + u * 4.5D;
            this.refreshPositionAndAngles(this.arenaCenterX, y, this.arenaCenterZ, 0.0F, 0.0F);
        }
        if (t == 20 && server != null) {
            StoryDialogueManager.broadcastLineGroup(
                    server,
                    "Anti Lon Terry",
                    this.getId(),
                    "Se acabó el juego, MoMos. Cinco piezas robadas más el Token Pirata...",
                    false
            );
        } else if (t == 160 && server != null) {
            StoryDialogueManager.broadcastLineGroup(
                    server,
                    "Anti Lon Terry",
                    this.getId(),
                    "¡Con el TOP 1 de Reynosa Tamaulipas en mis manos, yo soy el dueño de este mundo!",
                    false
            );
        } else if (t == 180) {
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 6.0D, this.arenaCenterZ,
                    SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.HOSTILE, 2.0F, 0.78F);
        } else if (t == 250) {
            int side = this.random.nextInt(4);
            this.dataTracker.set(PHASE3_SIDE, side);
            this.arenaAnchorLocked = true;
            this.broadcastPhase3Presence(world);
            for (int i = 0; i < 4; i++) {
                double a = i * (Math.PI * 0.5D) + 0.35D;
                spawnCosmeticBolt(world, this.arenaCenterX + Math.cos(a) * 18.0D, this.arenaBaseY, this.arenaCenterZ + Math.sin(a) * 18.0D);
            }
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 8.0D, this.arenaCenterZ,
                    SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 2.2F, 0.65F);
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 4.0D, this.arenaCenterZ,
                    ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 2.2F, 0.62F);
        } else if (t == 280 || t == 320 || t == 360) {
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 6.0D, this.arenaCenterZ,
                    SoundEvents.ENTITY_IRON_GOLEM_STEP, SoundCategory.HOSTILE, 2.2F, 0.52F);
        }

        if (t % 8 == 0 && t < 250) {
            spawnGlitchBurst(world, this.arenaCenterX, this.arenaBaseY + 5.5D, this.arenaCenterZ, 12);
        }

        if (t >= PHASE3_ASCENSION_DURATION_TICKS) {
            finishCinematicAndResume(world);
            this.setNoGravity(true);
            this.broadcastPhase3Presence(world);
        }
    }

    private void tickFinalDefeatCinematic(ServerWorld world, int t) {
        MinecraftServer server = world.getServer();
        if (t == 15 && server != null) {
            StoryDialogueManager.broadcastLineGroup(
                    server,
                    "Anti Lon Terry",
                    this.getId(),
                    "No... ¿cómo pudimos...? ¡Mi señal... el Token... se está borrando todo...!",
                    false
            );
        }
        if (t < 100 && t % 14 == 4 && this.getPhase3Side() >= 0) {
            double dist = Math.max(20.0D, this.arenaHalfSpan + 13.5D);
            int side = this.getPhase3Side();
            double ox = switch (side) {
                case SIDE_WEST -> -dist;
                case SIDE_EAST -> dist;
                default -> 0.0D;
            };
            double oz = switch (side) {
                case SIDE_SOUTH -> dist;
                case SIDE_NORTH -> -dist;
                default -> 0.0D;
            };
            spawnCosmeticBolt(world, this.arenaCenterX + ox, this.arenaBaseY + 12.0D, this.arenaCenterZ + oz);
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 6.0D, this.arenaCenterZ,
                    ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 1.9F, 0.68F);
        }
        if (t == 100) {
            this.dataTracker.set(PHASE3_SIDE, -1);
            this.broadcastForceClearColossal(world);
            this.dataTracker.set(VANISHED, false);
            this.setInvisible(false);
            this.setNoGravity(false);
            this.setAttributeScale(PHASE_2_SCALE);
            this.teleport(world, this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ, Set.of(), 0.0F, 0.0F, false);
            this.setBodyYaw(0.0F);
            this.setHeadYaw(0.0F);
            world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER,
                    this.arenaCenterX, this.arenaBaseY + 2.0D, this.arenaCenterZ, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 1.0D, this.arenaCenterZ,
                    SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 2.2F, 0.65F);
        }
        if (t > 100 && t < 260 && t % 6 == 0) {
            spawnGlitchBurst(world, this.arenaCenterX, this.arenaBaseY + 1.4D, this.arenaCenterZ, 14);
        }
        if (t == 260) {
            this.setNoGravity(true);
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 2.0D, this.arenaCenterZ,
                    SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.HOSTILE, 2.0F, 0.55F);
        }
        if (t >= 260 && t < FINAL_DEFEAT_DISINTEGRATE_TICK) {
            double u = (t - 260) / (double) (FINAL_DEFEAT_DISINTEGRATE_TICK - 260);
            this.refreshPositionAndAngles(this.arenaCenterX, this.arenaBaseY + u * 3.2D, this.arenaCenterZ, 0.0F, 0.0F);
        }
        if (t >= FINAL_DEFEAT_DISINTEGRATE_TICK && !this.isDisintegrating()) {
            this.startDisintegration(world);
        }
    }

    private void finishCinematicAndResume(ServerWorld world) {
        this.dataTracker.set(CINEMATIC_SCENE, SCENE_NONE);
        this.dataTracker.set(CINEMATIC_TICK, 0);
        this.dataTracker.set(ZIOX_ACTOR_ID, -1);
        this.dataTracker.set(INTRO_FROZEN, false);
    }

    private void setAttributeScale(double targetScale) {
        EntityAttributeInstance inst = this.getAttributeInstance(EntityAttributes.SCALE);
        if (inst != null) {
            inst.setBaseValue(targetScale);
        }
    }

    private void protectPlayersDuringCinematic(ServerWorld world) {
        for (ServerPlayerEntity p : world.getPlayers(
                sp -> sp.squaredDistanceTo(this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ) <= 165.0D * 165.0D)) {
            p.fallDistance = 0.0F;
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 30, 4, true, false, false));
        }
    }

    private void broadcastForceClearColossal(ServerWorld world) {
        AntiColossalAttackPayload payload = AntiColossalAttackPayload.clear(this.getId());
        for (ServerPlayerEntity p : world.getPlayers()) {
            ServerPlayNetworking.send(p, payload);
        }
    }

    private void spawnCosmeticBolt(ServerWorld world, double x, double y, double z) {
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world, SpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.refreshPositionAfterTeleport(x, y, z);
            bolt.setCosmetic(true);
            world.spawnEntity(bolt);
        }
    }

    public void setDungeonControlled(boolean controlled) {
        this.dungeonControlled = controlled;
    }

    public void setIntroFrozen(boolean frozen) {
        this.dataTracker.set(INTRO_FROZEN, frozen);
        if (frozen) {
            this.getNavigation().stop();
            this.setVelocity(Vec3d.ZERO);
        }
    }

    public void suspendForDungeonWave(ServerWorld world) {
        this.dataTracker.set(DUNGEON_SUSPENDED, true);
        this.dataTracker.set(VANISHED, true);
        this.setInvisible(true);
        this.setNoGravity(true);
        this.getNavigation().stop();
        this.setVelocity(Vec3d.ZERO);
        this.activeOrbs.clear();
        this.activePillars.clear();
        this.slamWaveActive = false;
        this.bossBar.setVisible(false);
        endSpecial();
        clearGrabState(world, false);
        broadcastClearSpecial(world);
    }

    public void resumeForDungeonPhase2(ServerWorld world, Vec3d pos) {
        this.dungeonControlled = true;
        this.dataTracker.set(DUNGEON_SUSPENDED, false);
        this.dataTracker.set(VANISHED, false);
        this.dataTracker.set(PHASE, 2);
        this.dataTracker.set(TRANSITION_TICKS, 0);
        this.setInvisible(false);
        this.setNoGravity(false);
        this.bossBar.setVisible(true);
        applyAttributeBase(EntityAttributes.SCALE, PHASE_2_SCALE);
        applyAttributeBase(EntityAttributes.STEP_HEIGHT, 2.2D);
        applyAttributeBase(EntityAttributes.KNOCKBACK_RESISTANCE, 0.95D);
        this.calculateDimensions();
        syncBossBarForPhase(2);
        this.setHealth(Math.max(1.0F, Math.min(this.getHealth(), this.getMaxHealth() * (2.0F / 3.0F))));
        this.requestTeleport(pos.x, pos.y, pos.z);
        this.specialCooldown = 45;
        triggerGlitchBurst(world, GLITCH_TYPE_CORRUPTED_INVERT);
        spawnGlitchBurst(world, pos.x, pos.y + 1.5D, pos.z, 30);
        world.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENTITY_WARDEN_ROAR, SoundCategory.HOSTILE, 1.5F, 0.85F);
    }

    public void resumeForDungeonPhase3(ServerWorld world) {
        this.dungeonControlled = true;
        this.dataTracker.set(DUNGEON_SUSPENDED, false);
        this.dataTracker.set(VANISHED, false);
        this.setInvisible(false);
        this.bossBar.setVisible(true);
        this.setHealth(Math.max(1.0F, Math.min(this.getHealth(), this.getMaxHealth() * (1.0F / 3.0F))));
        beginPhase3Transition(world);
    }

    public int getPhase3Side() {
        return this.isClientPreview() ? -1 : this.dataTracker.get(PHASE3_SIDE);
    }

    public int getPhase3TeleportTicks() {
        return this.isClientPreview() ? 0 : this.dataTracker.get(PHASE3_TELEPORT_TICKS);
    }

    public boolean isGrabbedPlayer(@Nullable Entity entity) {
        return entity != null && this.activeGrabPlayerUuid != null && this.activeGrabPlayerUuid.equals(entity.getUuid());
    }

    public static void handlePlayerGrabTap(ServerPlayerEntity player, int bossId) {
        if (player == null || !player.isAlive() || player.isSpectator()) {
            return;
        }
        AntiLonTerryEntity boss = ACTIVE_GRAB_BY_PLAYER.get(player.getUuid());
        if (boss == null || !boss.isAlive()) {
            ACTIVE_GRAB_BY_PLAYER.remove(player.getUuid());
            restoreGravityIfNotGrabbed(player);
            return;
        }
        if (bossId > 0 && boss.getId() != bossId) {
            return;
        }
        boss.onGrabbedPlayerTap(player);
    }

    public static void restoreGravityIfNotGrabbed(@Nullable ServerPlayerEntity player) {
        if (player == null || player.isSpectator() || player.isCreative()) {
            return;
        }
        if (!ACTIVE_GRAB_BY_PLAYER.containsKey(player.getUuid()) && player.hasNoGravity()) {
            player.setNoGravity(false);
            player.fallDistance = 0.0F;
        }
    }

    public static void onPlayerDisconnect(@Nullable ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        AntiLonTerryEntity boss = ACTIVE_GRAB_BY_PLAYER.remove(player.getUuid());
        if (player.hasNoGravity() && !player.isCreative() && !player.isSpectator()) {
            player.setNoGravity(false);
            player.fallDistance = 0.0F;
        }
        if (boss != null && boss.getWorld() instanceof ServerWorld sw) {
            boss.clearGrabState(sw, false);
        }
    }

    public static void clearServerCaches() {
        ACTIVE_GRAB_BY_PLAYER.clear();
    }

    /** Evalúa o resuelve información del estado actual. */
    public void setClientPreviewPhase(int phase) {
        if (this.getWorld().isClient()) {
            this.clientPreviewPhase = MathHelper.clamp(phase, 1, 3);
        }
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);

        if (!this.autoSpawnCinematicChecked && this.age >= 1) {
            this.autoSpawnCinematicChecked = true;
            if (!this.isDungeonSuspended()
                    && !this.isIntroFrozen()
                    && this.getCinematicScene() == SCENE_NONE
                    && this.getPhase() == 1
                    && !this.isDisintegrating()) {
                this.startCinematic(world, SCENE_SPAWN_SHORT);
                return;
            }
        }

        if (this.awaitingPhase2Cinematic && !this.isDungeonSuspended()) {
            this.awaitingPhase2Cinematic = false;
            this.startCinematic(world, SCENE_PHASE2_RETURN);
            return;
        }
        if (this.awaitingPhase3Cinematic && !this.isDungeonSuspended()) {
            this.awaitingPhase3Cinematic = false;
            this.startCinematic(world, SCENE_PHASE3_ASCENSION);
            return;
        }

        if (this.isDisintegrating()) {
            if (this.getCinematicScene() == SCENE_FINAL_DEFEAT) {
                this.dataTracker.set(CINEMATIC_TICK, this.getCinematicTick() + 1);
            }
            tickDisintegration(world);
            return;
        }
        if (this.getCinematicScene() != SCENE_NONE) {
            tickCinematic(world);
            return;
        }
        if (this.isIntroFrozen() || this.isDungeonSuspended()) {
            this.bossBar.setVisible(!this.isDungeonSuspended() && !this.isIntroFrozen());
            this.bossBar.setPercent(Math.max(0.0F, this.getHealth() / Math.max(1.0F, this.getMaxHealth())));
            this.getNavigation().stop();
            this.setVelocity(Vec3d.ZERO);
            this.dataTracker.set(MOVING, false);
            return;
        }
        this.bossBar.setVisible(true);

        if (this.age % 20 == 0) {
            this.scaledExtraPlayers = BossScalingHelper.updateBossScaling(world, this, ARENA_RANGE);
        }
        if (this.glitchWaveCooldown > 0) {
            this.glitchWaveCooldown--;
        }
        if (this.colossalCrushCooldown > 0) {
            this.colossalCrushCooldown--;
        }
        if (this.handGrabCooldown > 0) {
            this.handGrabCooldown--;
        }

        if (!this.isVanished()) {
            tickPeriodicGlitch(world);
        }

        if (!this.isVanished() && !this.isGlitching() && this.age % 16 == 0) {
            double scale = Math.max(1.0D, this.getScale());
            double spreadXZ = 0.45D * scale;
            double spreadY = this.getHeight() * 0.38D;
            world.spawnParticles(
                    (this.age & 16) == 0 ? CYAN_GLITCH_DUST : PURPLE_GLITCH_DUST,
                    this.getX(),
                    this.getBodyY(0.55D),
                    this.getZ(),
                    1,
                    spreadXZ,
                    spreadY,
                    spreadXZ,
                    0.008D
            );
            if (this.age % 32 == 0) {
                world.spawnParticles(
                        ParticleTypes.END_ROD,
                        this.getX() + (this.random.nextDouble() - 0.5D) * 1.2D * scale,
                        this.getY() + this.random.nextDouble() * this.getHeight(),
                        this.getZ() + (this.random.nextDouble() - 0.5D) * 1.2D * scale,
                        1,
                        0.0D,
                        0.02D,
                        0.0D,
                        0.004D
                );
            }
        }

        if (this.getPhase() >= 3) {
            int p3t = this.dataTracker.get(PHASE3_TICKS);
            if (p3t < 200) {
                this.dataTracker.set(PHASE3_TICKS, p3t + 1);
            }
        }

        this.bossBar.setPercent(Math.max(0.0F, this.getHealth() / Math.max(1.0F, this.getMaxHealth())));

        tickActiveOrbs(world);
        tickActivePillars(world);
        tickSlamWave(world);
        tickActiveHandGrab(world);

        if (this.getTransitionTicks() > 0) {
            tickPhaseTransition(world);
            this.dataTracker.set(MOVING, false);
            return;
        }

        checkPhaseTransitions(world);
        if (this.getTransitionTicks() > 0) {
            this.dataTracker.set(MOVING, false);
            return;
        }

        if (this.getPhase() >= 3) {
            tickPhase3ColossalMode(world);
        }

        if (this.dataTracker.get(ACTIVE_SPECIAL) == SPECIAL_COLOSSAL_CRUSH) {
            this.specialTicks++;
            this.dataTracker.set(MOVING, false);
            this.getNavigation().stop();
            runColossalCrush(world);
            return;
        }

        LivingEntity target = resolveValidTarget(world);
        if (target == null) {
            this.dataTracker.set(MOVING, false);
            this.getNavigation().stop();
            if (this.dataTracker.get(ACTIVE_SPECIAL) != SPECIAL_NONE) {
                endSpecial();
            }
            return;
        }

        boolean moved = this.getPhase() < 3 && (this.getVelocity().horizontalLengthSquared() > 0.0025D || !this.getNavigation().isIdle());
        this.dataTracker.set(MOVING, moved && this.dataTracker.get(ACTIVE_SPECIAL) == SPECIAL_NONE);

        tickSpecialAttacks(world, target);
    }

    private void checkPhaseTransitions(ServerWorld world) {
        if (this.isIntroFrozen() || this.isDungeonSuspended() || this.isDisintegrating()) {
            return;
        }
        int currentPhase = this.dataTracker.get(PHASE);
        float maxHp = Math.max(1.0F, this.getMaxHealth());
        float hp = this.getHealth();

        if (currentPhase == 1 && hp <= maxHp * (2.0F / 3.0F)) {
            this.setHealth(maxHp * (2.0F / 3.0F) + 1.0F);
            if (this.dungeonControlled && AntiLonTerryDungeonManager.isInBossPhase1Stage(world)) {
                this.awaitingPhase2Cinematic = true;
                this.startCinematic(world, SCENE_PHASE1_DEFEAT);
                return;
            }
            this.startCinematic(world, SCENE_PHASE2_RETURN);
            return;
        } else if (currentPhase == 2 && hp <= maxHp * (1.0F / 3.0F)) {
            this.setHealth(maxHp * (1.0F / 3.0F) + 1.0F);
            if (this.dungeonControlled) {
                this.awaitingPhase3Cinematic = true;
                this.startCinematic(world, SCENE_PHASE2_DEFEAT);
                return;
            }
            this.startCinematic(world, SCENE_PHASE3_ASCENSION);
            return;
        }
    }

    private void beginPhase2Transition(ServerWorld world) {
        this.dataTracker.set(PHASE, 2);
        this.dataTracker.set(TRANSITION_TICKS, 1);
        endColossalAndGrabCleanly(world);
        endSpecial();
        this.getNavigation().stop();
        this.triggerAnim("actionController", "phase_transition");

        applyAttributeBase(EntityAttributes.STEP_HEIGHT, 2.2D);
        applyAttributeBase(EntityAttributes.KNOCKBACK_RESISTANCE, 0.95D);
        syncBossBarForPhase(2);

        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                ModSounds.ANTI_GLITCH_WAVE, SoundCategory.HOSTILE, 1.6F, 0.92F);
        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_WARDEN_ROAR, SoundCategory.HOSTILE, 1.4F, 0.78F);
        triggerGlitchBurst(world, GLITCH_TYPE_CORRUPTED_INVERT);

        pushNearbyPlayersOutward(world, 6.0D, 0.95D, 0.42D);
        triggerArenaGlitchWave(world, true);
        broadcastPhaseMessage(world,
                Text.literal("Anti Lon Terry ").formatted(Formatting.DARK_PURPLE, Formatting.BOLD)
                        .append(Text.literal("ha liberado su Forma Colosal (Fase II)").formatted(Formatting.AQUA)));
    }

    private void beginPhase3Transition(ServerWorld world) {
        resolveArenaCenterForSpecial(world);
        this.dataTracker.set(PHASE, 3);
        this.dataTracker.set(TRANSITION_TICKS, 1);
        this.dataTracker.set(PHASE3_TICKS, 0);
        this.dataTracker.set(PHASE3_SIDE, SIDE_NORTH);
        this.dataTracker.set(PHASE3_TELEPORT_TICKS, 0);
        this.phase3TeleportCooldown = 160;
        endColossalAndGrabCleanly(world);
        endSpecial();
        this.getNavigation().stop();
        this.triggerAnim("actionController", "phase_transition");

        applyAttributeBase(EntityAttributes.SCALE, PHASE_2_SCALE);
        applyAttributeBase(EntityAttributes.STEP_HEIGHT, 2.4D);
        applyAttributeBase(EntityAttributes.KNOCKBACK_RESISTANCE, 1.0D);
        this.calculateDimensions();
        snapBossToPhase3Side(world, SIDE_NORTH);
        syncBossBarForPhase(3);

        LightningEntity lightning = EntityType.LIGHTNING_BOLT.create(world, SpawnReason.TRIGGERED);
        if (lightning != null) {
            lightning.refreshPositionAfterTeleport(this.arenaCenterX, this.arenaBaseY + 1.0D, this.arenaCenterZ);
            lightning.setCosmetic(true);
            world.spawnEntity(lightning);
        }

        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                ModSounds.ANTI_GLITCH_WAVE, SoundCategory.HOSTILE, 1.8F, 1.08F);
        world.playSound(null, this.arenaCenterX, this.arenaBaseY + 2.0D, this.arenaCenterZ,
                SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.HOSTILE, 1.5F, 0.95F);
        triggerGlitchBurst(world, GLITCH_TYPE_CHROMATIC_SPLIT);

        pushNearbyPlayersOutward(world, 7.5D, 1.15D, 0.48D);
        triggerArenaGlitchWave(world, true);
        broadcastPhase3Presence(world);
        broadcastPhaseMessage(world,
                Text.literal("#1 Reynosa Tamaulipas ").formatted(Formatting.GOLD, Formatting.BOLD)
                        .append(Text.literal("— ¡Anti Lon Terry crece al tamaño colosal fuera de la explanada! Solo puedes dañarlo a distancia.")
                                .formatted(Formatting.AQUA)));
    }

    private void tickPhaseTransition(ServerWorld world) {
        int t = this.dataTracker.get(TRANSITION_TICKS);
        this.getNavigation().stop();
        int phase = this.dataTracker.get(PHASE);
        if (phase >= 3) {
            int side = this.dataTracker.get(PHASE3_SIDE);
            if (side < SIDE_NORTH || side > SIDE_EAST) {
                side = SIDE_NORTH;
                this.dataTracker.set(PHASE3_SIDE, side);
            }
            snapBossToPhase3Side(world, side);
        } else {
            this.setVelocity(0.0D, this.getVelocity().y, 0.0D);
        }

        float progress = MathHelper.clamp(t / (float) TRANSITION_DURATION_TICKS, 0.0F, 1.0F);
        float smooth = progress * progress * (3.0F - 2.0F * progress);

        if (phase == 2) {
            double newScale = MathHelper.lerp(smooth, PHASE_1_SCALE, PHASE_2_SCALE);
            applyAttributeBase(EntityAttributes.SCALE, newScale);
        } else if (phase >= 3) {
            applyAttributeBase(EntityAttributes.SCALE, PHASE_2_SCALE);
        }

        double spread = 0.65D * Math.max(1.0D, this.getScale() * 0.75D);
        world.spawnParticles(CYAN_GLITCH_DUST, this.getX(), this.getBodyY(0.55D), this.getZ(),
                7, spread, 0.9D, spread, 0.05D);
        world.spawnParticles(PURPLE_GLITCH_DUST, this.getX(), this.getBodyY(0.55D), this.getZ(),
                7, spread, 0.9D, spread, 0.05D);
        if (phase >= 3) {
            world.spawnParticles(GOLD_REYNOSA_DUST, this.getX(), this.getY() + this.getHeight() + 0.55D, this.getZ(),
                    5, 0.9D, 0.25D, 0.9D, 0.03D);
            if (t % 4 == 0) {
                broadcastPhase3Presence(world);
            }
        }

        if (t >= TRANSITION_DURATION_TICKS) {
            this.dataTracker.set(TRANSITION_TICKS, 0);
            this.specialCooldown = 18;
            world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getBodyY(0.5D), this.getZ(),
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 1.5F, 0.85F);
            if (phase == 2 && this.dungeonControlled && AntiLonTerryDungeonManager.isInBossPhase1Stage(world)) {
                AntiLonTerryDungeonManager.onBossPhase1Complete(world, this);
                return;
            }
            if (phase >= 3) {
                broadcastPhase3Presence(world);
            }
        } else {
            this.dataTracker.set(TRANSITION_TICKS, t + 1);
        }
    }

    private void syncBossBarForPhase(int phase) {
        if (phase >= 3) {
            this.bossBar.setColor(BossBar.Color.YELLOW);
            this.bossBar.setName(Text.translatable("bossbar.prueba_no1.anti_lon_terry.phase3"));
        } else if (phase == 2) {
            this.bossBar.setColor(BossBar.Color.PURPLE);
            this.bossBar.setName(Text.translatable("bossbar.prueba_no1.anti_lon_terry.phase2"));
        } else {
            this.bossBar.setColor(BossBar.Color.BLUE);
            this.bossBar.setName(Text.translatable("entity.prueba_no1.anti_lon_terry"));
        }
    }

    private void tickSpecialAttacks(ServerWorld world, LivingEntity target) {
        int active = this.dataTracker.get(ACTIVE_SPECIAL);
        if (active == SPECIAL_NONE) {
            if (this.specialCooldown > 0) {
                this.specialCooldown--;
                return;
            }
            int nextSpecial = pickNextSpecial(world, target);
            this.dataTracker.set(ACTIVE_SPECIAL, nextSpecial);
            this.specialTicks = 0;
            this.lastSpecialUsed = nextSpecial;
            switch (nextSpecial) {
                case SPECIAL_BLINK_STRIKE -> this.triggerAnim("actionController", "blink_strike");
                case SPECIAL_GLITCH_BARRAGE, SPECIAL_ERROR_PILLARS, SPECIAL_HAND_GRAB ->
                        this.triggerAnim("actionController", "glitch_barrage");
                case SPECIAL_GIANT_SLAM, SPECIAL_COLOSSAL_CRUSH ->
                        this.triggerAnim("actionController", "giant_slam");
                default -> {
                }
            }
            return;
        }

        this.specialTicks++;
        this.getLookControl().lookAt(target, 42.0F, 42.0F);
        this.getNavigation().stop();

        switch (active) {
            case SPECIAL_BLINK_STRIKE -> runBlinkStrike(world, target);
            case SPECIAL_GLITCH_BARRAGE -> runGlitchBarrage(world, target);
            case SPECIAL_GIANT_SLAM -> runGiantSlam(world);
            case SPECIAL_ERROR_PILLARS -> runErrorPillars(world);
            case SPECIAL_COLOSSAL_CRUSH -> runColossalCrush(world);
            case SPECIAL_HAND_GRAB -> runHandGrabSummon(world);
            default -> endSpecial();
        }
    }

    private int pickNextSpecial(ServerWorld world, LivingEntity target) {
        int phase = this.getPhase();
        double distSq = this.squaredDistanceTo(target);
        boolean hasFreeGrabState = this.activeGrabPlayerUuid == null && this.activeGrabAftermathTicks == 0;

        if (phase >= 3) {
            List<Integer> p3Pool = new ArrayList<>();
            p3Pool.add(SPECIAL_GLITCH_BARRAGE);
            p3Pool.add(SPECIAL_ERROR_PILLARS);
            if (this.colossalCrushCooldown <= 0 && hasFreeGrabState) {
                p3Pool.add(SPECIAL_COLOSSAL_CRUSH);
                p3Pool.add(SPECIAL_COLOSSAL_CRUSH);
            }
            if (this.handGrabCooldown <= 0 && hasFreeGrabState && !findValidGrabCandidates(world).isEmpty()) {
                p3Pool.add(SPECIAL_HAND_GRAB);
                p3Pool.add(SPECIAL_HAND_GRAB);
            }
            p3Pool.remove(Integer.valueOf(this.lastSpecialUsed));
            if (p3Pool.isEmpty()) {
                return SPECIAL_GLITCH_BARRAGE;
            }
            return p3Pool.get(this.random.nextInt(p3Pool.size()));
        }

        List<Integer> pool = new ArrayList<>();
        pool.add(SPECIAL_BLINK_STRIKE);
        pool.add(SPECIAL_GLITCH_BARRAGE);
        if (phase >= 2) {
            pool.add(SPECIAL_GIANT_SLAM);
            pool.add(SPECIAL_ERROR_PILLARS);
            if (distSq > 10.0D * 10.0D) {
                pool.add(SPECIAL_GLITCH_BARRAGE);
            }
        }
        if (this.colossalCrushCooldown <= 0 && hasFreeGrabState) {
            pool.add(SPECIAL_COLOSSAL_CRUSH);
            pool.add(SPECIAL_COLOSSAL_CRUSH);
            if (phase >= 2) {
                pool.add(SPECIAL_COLOSSAL_CRUSH);
            }
        }
        if (this.handGrabCooldown <= 0 && hasFreeGrabState && !findValidGrabCandidates(world).isEmpty()) {
            pool.add(SPECIAL_HAND_GRAB);
            pool.add(SPECIAL_HAND_GRAB);
            if (phase >= 2) {
                pool.add(SPECIAL_HAND_GRAB);
            }
        }
        pool.remove(Integer.valueOf(this.lastSpecialUsed));
        if (pool.isEmpty()) {
            return SPECIAL_BLINK_STRIKE;
        }
        return pool.get(this.random.nextInt(pool.size()));
    }

    private void runBlinkStrike(ServerWorld world, LivingEntity target) {
        if (this.specialTicks == 4) {
            spawnGlitchBurst(world, this.getX(), this.getBodyY(0.5D), this.getZ(), 18);
            Vec3d toBoss = this.getPos().subtract(target.getPos());
            Vec3d horiz = new Vec3d(toBoss.x, 0.0D, toBoss.z);
            if (horiz.lengthSquared() < 0.05D) {
                horiz = new Vec3d(1.0D, 0.0D, 0.0D);
            } else {
                horiz = horiz.normalize();
            }
            double offsetDist = 1.9D + (this.getScale() * 0.7D);
            Vec3d dest = findSafeBlinkPos(world, target.getPos().subtract(horiz.multiply(offsetDist)), target.getBlockY());
            this.requestTeleport(dest.x, dest.y, dest.z);
            this.getLookControl().lookAt(target, 90.0F, 90.0F);
            spawnGlitchBurst(world, this.getX(), this.getBodyY(0.5D), this.getZ(), 24);
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 1.35F, 1.15F);
            triggerGlitchBurst(world, GLITCH_TYPE_PHANTOM_ECHO);
        } else if (this.specialTicks == 10) {
            float dmg = (this.getPhase() >= 3 ? 20.0F : (this.getPhase() == 2 ? 18.0F : 15.0F))
                    * BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
            double cleaveRadius = 3.2D + this.getScale() * 0.9D;
            for (ServerPlayerEntity player : world.getPlayers(p ->
                    BossScalingHelper.isValidCombatPlayer(p)
                            && !this.isGrabbedPlayer(p)
                            && p.squaredDistanceTo(this) <= cleaveRadius * cleaveRadius)) {
                player.damage(world, world.getDamageSources().mobAttack(this), dmg);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 50, 0, false, true, true));
                double kx = this.getX() - player.getX();
                double kz = this.getZ() - player.getZ();
                player.takeKnockback(0.65D, kx, kz);
                player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
            }
            spawnGlitchBurst(world, this.getX(), this.getBodyY(0.45D), this.getZ(), 20);
            triggerArenaGlitchWave(world, false);
        } else if (this.specialTicks >= 16) {
            endSpecial();
            this.specialCooldown = baseSpecialCooldown();
        }
    }

    private void runGlitchBarrage(ServerWorld world, LivingEntity target) {
        int phase = this.getPhase();
        int orbCount = phase >= 3 ? 9 : (phase == 2 ? 5 : 3);
        int fireInterval = phase >= 3 ? 3 : 4;
        if (this.specialTicks >= 4 && (this.specialTicks - 4) % fireInterval == 0) {
            int idx = (this.specialTicks - 4) / fireInterval;
            if (idx < orbCount) {
                Vec3d origin = (phase >= 3)
                        ? computePhase3OrbOrigin(this.dataTracker.get(PHASE3_SIDE))
                        : new Vec3d(this.getX(), this.getEyeY() - 0.15D, this.getZ());
                Vec3d aim = target.getEyePos().subtract(origin);
                if (aim.lengthSquared() < 0.01D) {
                    aim = new Vec3d(0.0D, 0.0D, 1.0D);
                }
                double spreadAngle = (idx - (orbCount - 1) / 2.0D) * 0.095D;
                Vec3d dir = rotateHorizontal(aim.normalize(), spreadAngle);
                float dmg = (phase >= 3 ? 16.0F : (phase == 2 ? 13.5F : 12.0F))
                        * BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
                double orbSpeed = (phase >= 3) ? 1.15D : 0.85D;
                int orbTicks = (phase >= 3) ? 95 : 55;
                this.activeOrbs.add(new GlitchOrb(origin, dir.multiply(orbSpeed), orbTicks, dmg));
                world.playSound(null, origin.x, origin.y, origin.z,
                        ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 1.1F, 1.22F + idx * 0.04F);
            }
        }
        if (this.specialTicks >= 8 + orbCount * fireInterval) {
            endSpecial();
            this.specialCooldown = baseSpecialCooldown();
        }
    }

    private void runGiantSlam(ServerWorld world) {
        if (this.specialTicks == 14) {
            this.slamWaveActive = true;
            this.slamWaveTicks = 0;
            this.slamWaveHitPlayers.clear();
            spawnGlitchBurst(world, this.getX(), this.getY() + 0.3D, this.getZ(), 32);
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.3F, 0.72F);
            triggerArenaGlitchWave(world, false);
        }
        if (this.specialTicks >= 24) {
            endSpecial();
            this.specialCooldown = baseSpecialCooldown();
        }
    }

    private void runErrorPillars(ServerWorld world) {
        if (this.specialTicks == 6) {
            int phase = this.getPhase();
            int count = phase >= 3 ? 6 : 3;
            double maxRangeSq = (phase >= 3 ? 96.0D : 42.0D);
            List<ServerPlayerEntity> candidates = world.getPlayers(p ->
                    BossScalingHelper.isValidCombatPlayer(p) && p.squaredDistanceTo(this) <= maxRangeSq * maxRangeSq);
            float dmg = (phase >= 3 ? 18.0F : 16.0F)
                    * BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
            for (int i = 0; i < count; i++) {
                double px;
                double py;
                double pz;
                if (!candidates.isEmpty()) {
                    ServerPlayerEntity chosen = candidates.get(i % candidates.size());
                    double jitter = (i >= candidates.size()) ? 2.6D : 0.9D;
                    px = chosen.getX() + (this.random.nextDouble() - 0.5D) * jitter * 2.0D;
                    py = chosen.getY();
                    pz = chosen.getZ() + (this.random.nextDouble() - 0.5D) * jitter * 2.0D;
                } else {
                    double angle = i * (Math.PI * 2.0D / count);
                    px = this.getX() + Math.cos(angle) * 5.0D;
                    py = this.getY();
                    pz = this.getZ() + Math.sin(angle) * 5.0D;
                }
                this.activePillars.add(new ErrorPillar(px, py, pz, dmg));
            }
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.ANTI_GLITCH_WAVE, SoundCategory.HOSTILE, 1.0F, 1.3F);
            triggerArenaGlitchWave(world, false);
        }
        if (this.specialTicks >= 18) {
            endSpecial();
            this.specialCooldown = baseSpecialCooldown();
        }
    }

    private void runColossalCrush(ServerWorld world) {
        if (this.specialTicks == 1) {
            resolveArenaCenterForSpecial(world);
            this.colossalReturnPos = this.getPos();
            this.colossalSlamExecuted = false;

            double margin = COLOSSAL_CRUSH_RADIUS + 0.75D;
            double usable = Math.max(6.5D, this.arenaHalfSpan - margin);

            double x1 = this.arenaCenterX + (this.random.nextDouble() * 2.0D - 1.0D) * usable;
            double z1 = this.arenaCenterZ + (this.random.nextDouble() * 2.0D - 1.0D) * usable;

            double x2 = x1;
            double z2 = z1;
            for (int attempt = 0; attempt < 24; attempt++) {
                double cx = this.arenaCenterX + (this.random.nextDouble() * 2.0D - 1.0D) * usable;
                double cz = this.arenaCenterZ + (this.random.nextDouble() * 2.0D - 1.0D) * usable;
                if (Math.hypot(cx - x1, cz - z1) >= 13.0D) {
                    x2 = cx;
                    z2 = cz;
                    break;
                }
            }
            if (Math.hypot(x2 - x1, z2 - z1) < 12.0D) {
                x1 = this.arenaCenterX - Math.min(11.0D, usable * 0.6D);
                x2 = this.arenaCenterX + Math.min(11.0D, usable * 0.6D);
            }

            // Sección auxiliar
            if (x1 <= x2) {
                this.leftTargetX = x1;
                this.leftTargetZ = z1;
                this.rightTargetX = x2;
                this.rightTargetZ = z2;
            } else {
                this.leftTargetX = x2;
                this.leftTargetZ = z2;
                this.rightTargetX = x1;
                this.rightTargetZ = z1;
            }
            this.leftTargetY = resolveSurfaceY(world, this.leftTargetX, this.arenaBaseY, this.leftTargetZ);
            this.rightTargetY = resolveSurfaceY(world, this.rightTargetX, this.arenaBaseY, this.rightTargetZ);

            spawnGlitchBurst(world, this.getX(), this.getBodyY(0.5D), this.getZ(), 28);
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 1.7F, 0.85F);
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 2.0D, this.arenaCenterZ,
                    ModSounds.ANTI_GLITCH_WAVE, SoundCategory.HOSTILE, 1.8F, 0.78F);

            if (this.getPhase() < 3) {
                this.dataTracker.set(VANISHED, true);
                this.setInvisible(true);
            }
            this.setNoGravity(true);
            this.setVelocity(Vec3d.ZERO);
            broadcastColossalState(world, AntiColossalAttackPayload.MODE_COLOSSAL_CRUSH, 1, COLOSSAL_CRUSH_TOTAL_TICKS);
            return;
        }

        this.setVelocity(Vec3d.ZERO);
        this.setNoGravity(true);

        if (this.specialTicks == 18) {
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 4.0D, this.arenaCenterZ,
                    SoundEvents.ENTITY_WARDEN_SONIC_CHARGE, SoundCategory.HOSTILE, 1.6F, 0.75F);
        }

        if (this.specialTicks == COLOSSAL_SLAM_TICK && !this.colossalSlamExecuted) {
            this.colossalSlamExecuted = true;
            executeColossalHandSlam(world);
        } else if (this.specialTicks % 4 == 0 && this.specialTicks < COLOSSAL_CRUSH_TOTAL_TICKS) {
            broadcastColossalState(world, AntiColossalAttackPayload.MODE_COLOSSAL_CRUSH, this.specialTicks, COLOSSAL_CRUSH_TOTAL_TICKS);
        }

        if (this.specialTicks >= COLOSSAL_CRUSH_TOTAL_TICKS) {
            endColossalVanishAndReturn(world);
            this.colossalCrushCooldown = (this.getPhase() >= 3) ? 185 : 235;
            endSpecial();
            this.specialCooldown = baseSpecialCooldown();
        }
    }

    private void executeColossalHandSlam(ServerWorld world) {
        broadcastColossalState(world, AntiColossalAttackPayload.MODE_COLOSSAL_CRUSH, COLOSSAL_SLAM_TICK, COLOSSAL_CRUSH_TOTAL_TICKS);
        double[][] spots = {
                {this.leftTargetX, this.leftTargetY, this.leftTargetZ},
                {this.rightTargetX, this.rightTargetY, this.rightTargetZ}
        };
        for (double[] s : spots) {
            world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, s[0], s[1] + 0.5D, s[2], 1, 0.0D, 0.0D, 0.0D, 0.0D);
            spawnGlitchBurst(world, s[0], s[1] + 0.8D, s[2], 24);
            world.playSound(null, s[0], s[1] + 0.5D, s[2],
                    SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, SoundCategory.HOSTILE, 2.2F, 0.72F);
            world.playSound(null, s[0], s[1] + 0.5D, s[2],
                    SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.8F, 0.65F);
            world.playSound(null, s[0], s[1] + 0.5D, s[2],
                    ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 1.7F, 0.78F);
        }
        triggerArenaGlitchWave(world, true);

        double hitHalf = COLOSSAL_CRUSH_RADIUS + 0.35D;
        for (ServerPlayerEntity player : world.getPlayers(p ->
                BossScalingHelper.isValidCombatPlayer(p) && !this.isGrabbedPlayer(p))) {
            boolean hitLeft = Math.abs(player.getX() - this.leftTargetX) <= hitHalf
                    && Math.abs(player.getZ() - this.leftTargetZ) <= hitHalf
                    && Math.abs(player.getY() - this.leftTargetY) <= 4.5D;
            boolean hitRight = Math.abs(player.getX() - this.rightTargetX) <= hitHalf
                    && Math.abs(player.getZ() - this.rightTargetZ) <= hitHalf
                    && Math.abs(player.getY() - this.rightTargetY) <= 4.5D;
            if (hitLeft || hitRight) {
                CisternaHoodedEntity.popTotemOrInstakillUnblockable(world, this, player, 0.85D);
            }
        }
    }

    private void endColossalVanishAndReturn(ServerWorld world) {
        if (this.getPhase() >= 3) {
            this.dataTracker.set(VANISHED, false);
            this.setInvisible(false);
            broadcastPhase3Presence(world);
            return;
        }
        if (this.dataTracker.get(VANISHED)) {
            this.dataTracker.set(VANISHED, false);
            this.setInvisible(false);
            this.setNoGravity(false);
            Vec3d back = findSafeBlinkPos(world, this.colossalReturnPos, MathHelper.floor(this.arenaBaseY));
            this.requestTeleport(back.x, back.y, back.z);
            spawnGlitchBurst(world, back.x, back.y + 1.2D, back.z, 26);
            world.playSound(null, back.x, back.y, back.z,
                    ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 1.45F, 1.08F);
        }
        broadcastClearSpecial(world);
    }

    private void runHandGrabSummon(ServerWorld world) {
        if (this.specialTicks == 6) {
            List<ServerPlayerEntity> candidates = findValidGrabCandidates(world);
            if (candidates.isEmpty() || this.activeGrabPlayerUuid != null) {
                endSpecial();
                this.specialCooldown = 25;
                return;
            }
            resolveArenaCenterForSpecial(world);
            ServerPlayerEntity chosen = candidates.get(this.random.nextInt(candidates.size()));
            double safeMargin = 3.2D;
            double minX = this.arenaCenterX - (this.arenaHalfSpan - safeMargin);
            double maxX = this.arenaCenterX + (this.arenaHalfSpan - safeMargin);
            double minZ = this.arenaCenterZ - (this.arenaHalfSpan - safeMargin);
            double maxZ = this.arenaCenterZ + (this.arenaHalfSpan - safeMargin);
            double gx = MathHelper.clamp(chosen.getX(), minX, maxX);
            double gz = MathHelper.clamp(chosen.getZ(), minZ, maxZ);
            double groundY = resolveSurfaceY(world, gx, Math.max(this.arenaBaseY, chosen.getY()), gz);
            double gy = groundY + 6.5D;
            if (world.getRegistryKey() == World.END && this.arenaHalfSpan >= 27.5D) {
                gy = MathHelper.clamp(gy, this.arenaBaseY + 5.5D, this.arenaBaseY + 11.5D);
            }

            this.activeGrabPlayerUuid = chosen.getUuid();
            this.activeGrabPos = new Vec3d(gx, gy, gz);
            this.activeGrabTicks = 0;
            this.activeGrabTaps = 0;
            this.activeGrabOutcome = AntiColossalAttackPayload.GRAB_OUTCOME_HOLDING;
            this.activeGrabAftermathTicks = 0;
            ACTIVE_GRAB_BY_PLAYER.put(chosen.getUuid(), this);

            chosen.stopRiding();
            chosen.stopUsingItem();
            chosen.fallDistance = 0.0F;
            chosen.setNoGravity(true);
            chosen.teleport(world, gx, gy, gz, Set.of(), chosen.getYaw(), chosen.getPitch(), true);
            chosen.setVelocity(Vec3d.ZERO);
            chosen.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(chosen));

            spawnGlitchBurst(world, gx, gy + 0.8D, gz, 24);
            world.playSound(null, gx, gy, gz, ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 1.7F, 0.90F);
            world.playSound(null, gx, gy, gz, SoundEvents.ENTITY_WARDEN_DIG, SoundCategory.HOSTILE, 1.4F, 1.25F);
            this.handGrabCooldown = (this.getPhase() >= 3) ? 200 : 250;
            broadcastGrabState(world);
        }
        if (this.specialTicks >= 12) {
            endSpecial();
            this.specialCooldown = baseSpecialCooldown();
        }
    }

    private void tickActiveHandGrab(ServerWorld world) {
        if (this.activeGrabAftermathTicks > 0) {
            this.activeGrabAftermathTicks--;
            if (this.activeGrabAftermathTicks == 0) {
                this.activeGrabOutcome = AntiColossalAttackPayload.GRAB_OUTCOME_HOLDING;
                broadcastClearSpecial(world);
            }
            return;
        }
        if (this.activeGrabPlayerUuid == null) {
            return;
        }

        ServerPlayerEntity held = world.getServer().getPlayerManager().getPlayer(this.activeGrabPlayerUuid);
        if (held == null || !held.isAlive() || held.isSpectator() || held.getServerWorld() != world) {
            clearGrabState(world, true);
            return;
        }

        // Sección auxiliar
        if (findValidGrabCandidates(world).isEmpty() && this.dataTracker.get(ACTIVE_SPECIAL) == SPECIAL_NONE) {
            this.specialCooldown = Math.max(this.specialCooldown, 20);
        }

        held.fallDistance = 0.0F;
        held.setNoGravity(true);
        held.setVelocity(Vec3d.ZERO);
        if (held.squaredDistanceTo(this.activeGrabPos) > 0.08D || (this.activeGrabTicks % 10 == 0)) {
            held.teleport(world, this.activeGrabPos.x, this.activeGrabPos.y, this.activeGrabPos.z,
                    Set.of(), held.getYaw(), held.getPitch(), false);
        }
        held.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(held));

        this.activeGrabTicks++;
        if (this.activeGrabTicks % 4 == 0) {
            broadcastGrabState(world);
        }

        if (this.activeGrabTicks >= HAND_GRAB_DURATION_TICKS) {
            executeHandGrabCrushFailure(world, held);
        }
    }

    private void onGrabbedPlayerTap(ServerPlayerEntity player) {
        if (!(this.getWorld() instanceof ServerWorld world)) {
            return;
        }
        if (this.activeGrabPlayerUuid == null || !this.activeGrabPlayerUuid.equals(player.getUuid())) {
            return;
        }
        if (this.activeGrabOutcome != AntiColossalAttackPayload.GRAB_OUTCOME_HOLDING) {
            return;
        }
        long now = world.getTime();
        if (now != this.lastTapWorldTick) {
            this.lastTapWorldTick = now;
            this.tapsInCurrentTick = 0;
        }
        if (this.tapsInCurrentTick >= 2) {
            return;
        }
        this.tapsInCurrentTick++;
        this.activeGrabTaps = Math.min(HAND_GRAB_REQUIRED_TAPS, this.activeGrabTaps + 1);

        float frac = this.activeGrabTaps / (float) HAND_GRAB_REQUIRED_TAPS;
        player.playSoundToPlayer(SoundEvents.BLOCK_AMETHYST_CLUSTER_HIT, SoundCategory.PLAYERS, 0.75F, 1.10F + frac * 0.65F);

        if (this.activeGrabTaps >= HAND_GRAB_REQUIRED_TAPS) {
            executeHandGrabEscapeSuccess(world, player);
        } else {
            broadcastGrabState(world);
        }
    }

    private void executeHandGrabEscapeSuccess(ServerWorld world, ServerPlayerEntity player) {
        ACTIVE_GRAB_BY_PLAYER.remove(player.getUuid());
        this.activeGrabPlayerUuid = null;
        this.activeGrabOutcome = AntiColossalAttackPayload.GRAB_OUTCOME_ESCAPED;
        this.activeGrabAftermathTicks = HAND_GRAB_AFTERMATH_TICKS;

        player.setNoGravity(false);
        player.fallDistance = 0.0F;
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 50, 0, false, false, true));
        player.setVelocity(0.0D, 0.28D, 0.0D);
        player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
        player.sendMessage(Text.literal("¡Te zafaste del agarre de Anti Lon Terry!").formatted(Formatting.AQUA, Formatting.BOLD), true);

        world.playSound(null, this.activeGrabPos.x, this.activeGrabPos.y, this.activeGrabPos.z,
                SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.HOSTILE, 1.5F, 0.75F);
        world.playSound(null, this.activeGrabPos.x, this.activeGrabPos.y, this.activeGrabPos.z,
                ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 1.4F, 1.35F);
        spawnGlitchBurst(world, this.activeGrabPos.x, this.activeGrabPos.y + 0.9D, this.activeGrabPos.z, 24);
        broadcastGrabState(world);
    }

    private void executeHandGrabCrushFailure(ServerWorld world, ServerPlayerEntity player) {
        ACTIVE_GRAB_BY_PLAYER.remove(player.getUuid());
        this.activeGrabPlayerUuid = null;
        this.activeGrabOutcome = AntiColossalAttackPayload.GRAB_OUTCOME_CRUSHED;
        this.activeGrabAftermathTicks = HAND_GRAB_AFTERMATH_TICKS;

        player.setNoGravity(false);
        player.fallDistance = 0.0F;
        player.sendMessage(Text.literal("¡La mano de Anti Lon Terry te apretó hasta aplastarte!").formatted(Formatting.RED, Formatting.BOLD), true);

        world.playSound(null, this.activeGrabPos.x, this.activeGrabPos.y, this.activeGrabPos.z,
                ModSounds.ANTI_HAND_CRUNCH, SoundCategory.HOSTILE, 1.9F, 0.95F);
        world.playSound(null, this.activeGrabPos.x, this.activeGrabPos.y, this.activeGrabPos.z,
                SoundEvents.ENTITY_TURTLE_EGG_BREAK, SoundCategory.HOSTILE, 1.8F, 0.52F);
        world.playSound(null, this.activeGrabPos.x, this.activeGrabPos.y, this.activeGrabPos.z,
                SoundEvents.BLOCK_BONE_BLOCK_BREAK, SoundCategory.HOSTILE, 1.8F, 0.56F);
        world.playSound(null, this.activeGrabPos.x, this.activeGrabPos.y, this.activeGrabPos.z,
                SoundEvents.ENTITY_WARDEN_ATTACK_IMPACT, SoundCategory.HOSTILE, 1.6F, 0.64F);
        player.playSoundToPlayer(ModSounds.ANTI_HAND_CRUNCH, SoundCategory.HOSTILE, 1.5F, 0.95F);
        player.playSoundToPlayer(SoundEvents.ENTITY_TURTLE_EGG_BREAK, SoundCategory.HOSTILE, 1.3F, 0.55F);

        spawnGlitchBurst(world, this.activeGrabPos.x, this.activeGrabPos.y + 0.8D, this.activeGrabPos.z, 30);
        broadcastGrabState(world);

        CisternaHoodedEntity.popTotemOrInstakillUnblockable(world, this, player, 0.0D);
    }

    private void clearGrabState(ServerWorld world, boolean sendClearPacket) {
        if (this.activeGrabPlayerUuid != null) {
            UUID prevUuid = this.activeGrabPlayerUuid;
            ACTIVE_GRAB_BY_PLAYER.remove(prevUuid);
            this.activeGrabPlayerUuid = null;
            if (world.getServer() != null) {
                ServerPlayerEntity p = world.getServer().getPlayerManager().getPlayer(prevUuid);
                if (p != null && !p.isCreative() && !p.isSpectator()) {
                    p.setNoGravity(false);
                    p.fallDistance = 0.0F;
                }
            }
        }
        this.activeGrabTicks = 0;
        this.activeGrabTaps = 0;
        this.activeGrabOutcome = AntiColossalAttackPayload.GRAB_OUTCOME_HOLDING;
        this.activeGrabAftermathTicks = 0;
        if (sendClearPacket) {
            if (this.getPhase() >= 3 && this.isAlive()) {
                broadcastPhase3Presence(world);
            } else {
                broadcastClearSpecial(world);
            }
        }
    }

    public void endColossalAndGrabCleanly(ServerWorld world) {
        if (this.dataTracker.get(VANISHED)) {
            this.dataTracker.set(VANISHED, false);
            this.setInvisible(false);
            this.setNoGravity(false);
            if (this.colossalReturnPos.lengthSquared() > 1.0D && this.getPhase() < 3) {
                Vec3d back = findSafeBlinkPos(world, this.colossalReturnPos, MathHelper.floor(this.arenaBaseY));
                this.requestTeleport(back.x, back.y, back.z);
            }
        }
        clearGrabState(world, false);
        if (!this.isAlive() || this.isRemoved()) {
            broadcastClearSpecial(world);
        } else if (this.getPhase() >= 3) {
            broadcastPhase3Presence(world);
        } else {
            broadcastClearSpecial(world);
        }
    }

    private List<ServerPlayerEntity> findValidGrabCandidates(ServerWorld world) {
        double maxR = (this.getPhase() >= 3) ? 105.0D : 48.0D;
        return world.getPlayers(p -> BossScalingHelper.isValidCombatPlayer(p)
                && !this.isGrabbedPlayer(p)
                && p.squaredDistanceTo(this) <= maxR * maxR);
    }

    private void resolveArenaCenterForSpecial(ServerWorld world) {
        if (this.arenaAnchorLocked && this.getPhase() >= 3) {
            return;
        }
        if (world.getRegistryKey() == World.END) {
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor = AntiLonTerryDungeonStructure.getOrResolveUniqueAnchor(world);
            if (anchor != null) {
                double cx = anchor.centerX() + 0.5D;
                double cz = anchor.centerZ() + 0.5D;
                if (Math.hypot(this.getX() - cx, this.getZ() - cz) <= 95.0D) {
                    this.arenaCenterX = cx;
                    this.arenaBaseY = anchor.baseY() + 1.0D;
                    this.arenaCenterZ = cz;
                    this.arenaHalfSpan = AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN;
                    this.arenaAnchorLocked = true;
                    return;
                }
            }
        }
        this.arenaCenterX = this.getX();
        this.arenaBaseY = this.getY();
        this.arenaCenterZ = this.getZ();
        this.arenaHalfSpan = 22.0D;
        this.arenaAnchorLocked = true;
    }

    private double resolveSurfaceY(ServerWorld world, double x, double referenceY, double z) {
        int bx = MathHelper.floor(x);
        int bz = MathHelper.floor(z);
        int startY = MathHelper.floor(referenceY) + 4;
        int minY = Math.max(world.getBottomY() + 1, MathHelper.floor(referenceY) - 6);
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int y = startY; y >= minY; y--) {
            pos.set(bx, y, bz);
            if (!world.isChunkLoaded(pos)) {
                break;
            }
            if (!world.getBlockState(pos).getCollisionShape(world, pos).isEmpty()
                    && world.getBlockState(pos.up()).getCollisionShape(world, pos.up()).isEmpty()) {
                return y + 1.0D;
            }
        }
        return referenceY;
    }

    private void tickPhase3ColossalMode(ServerWorld world) {
        resolveArenaCenterForSpecial(world);
        int side = this.dataTracker.get(PHASE3_SIDE);
        if (side < SIDE_NORTH || side > SIDE_EAST) {
            side = SIDE_NORTH;
            this.dataTracker.set(PHASE3_SIDE, side);
        }

        this.getNavigation().stop();
        snapBossToPhase3Side(world, side);

        if (this.age % 80 == 0 && this.handledHandProjectiles.size() > 64) {
            this.handledHandProjectiles.clear();
        }
        if (this.dataTracker.get(ACTIVE_SPECIAL) != SPECIAL_COLOSSAL_CRUSH) {
            checkPhase3SideHandProjectileHits(world, side);
        }

        int tpTicks = this.dataTracker.get(PHASE3_TELEPORT_TICKS);
        if (tpTicks > 0) {
            int nextTp = tpTicks + 1;
            if (nextTp == 10) {
                int nextSide = pickNextPhase3Side(side);
                this.dataTracker.set(PHASE3_SIDE, nextSide);
                snapBossToPhase3Side(world, nextSide);
                spawnGlitchBurst(world, this.getX(), this.arenaBaseY + 11.0D, this.getZ(), 40);
                world.playSound(null, this.getX(), this.arenaBaseY + 8.0D, this.getZ(),
                        ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 2.0F, 0.88F);
                triggerGlitchBurst(world, GLITCH_TYPE_CHROMATIC_SPLIT);
                triggerArenaGlitchWave(world, false);
            }
            if (nextTp > PHASE3_TELEPORT_DURATION) {
                this.dataTracker.set(PHASE3_TELEPORT_TICKS, 0);
                this.phase3TeleportCooldown = 145 + this.random.nextInt(65);
                broadcastPhase3Presence(world);
            } else {
                this.dataTracker.set(PHASE3_TELEPORT_TICKS, nextTp);
                if (nextTp % 2 == 0) {
                    broadcastPhase3Presence(world);
                }
            }
            return;
        }

        if (this.dataTracker.get(ACTIVE_SPECIAL) == SPECIAL_NONE) {
            if (this.phase3TeleportCooldown > 0) {
                this.phase3TeleportCooldown--;
            } else {
                this.dataTracker.set(PHASE3_TELEPORT_TICKS, 1);
                spawnGlitchBurst(world, this.getX(), this.arenaBaseY + 11.0D, this.getZ(), 32);
                world.playSound(null, this.getX(), this.arenaBaseY + 8.0D, this.getZ(),
                        ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 2.0F, 0.85F);
                world.playSound(null, this.arenaCenterX, this.arenaBaseY + 2.0D, this.arenaCenterZ,
                        ModSounds.ANTI_GLITCH_WAVE, SoundCategory.HOSTILE, 1.5F, 1.12F);
                broadcastPhase3Presence(world);
                return;
            }
        }

        if (this.age % 5 == 0
                && this.dataTracker.get(ACTIVE_SPECIAL) != SPECIAL_COLOSSAL_CRUSH
                && this.activeGrabPlayerUuid == null
                && this.activeGrabAftermathTicks == 0) {
            broadcastPhase3Presence(world);
        }
    }

    private int pickNextPhase3Side(int currentSide) {
        if (this.random.nextFloat() < 0.70F) {
            return currentSide ^ 1; // Lado opuesto de la explanada
        }
        int ortho = (currentSide <= SIDE_SOUTH)
                ? (this.random.nextBoolean() ? SIDE_WEST : SIDE_EAST)
                : (this.random.nextBoolean() ? SIDE_NORTH : SIDE_SOUTH);
        return ortho;
    }

    private Vec3d computePhase3SidePos(int side) {
        double dist = this.arenaHalfSpan + 13.5D;
        double y = this.arenaBaseY - 4.0D;
        return switch (side) {
            case SIDE_SOUTH -> new Vec3d(this.arenaCenterX, y, this.arenaCenterZ + dist);
            case SIDE_WEST -> new Vec3d(this.arenaCenterX - dist, y, this.arenaCenterZ);
            case SIDE_EAST -> new Vec3d(this.arenaCenterX + dist, y, this.arenaCenterZ);
            default -> new Vec3d(this.arenaCenterX, y, this.arenaCenterZ - dist);
        };
    }

    private static float getSideInwardYaw(int side) {
        return switch (side) {
            case SIDE_SOUTH -> 180.0F;
            case SIDE_WEST -> -90.0F;
            case SIDE_EAST -> 90.0F;
            default -> 0.0F;
        };
    }

    private void snapBossToPhase3Side(ServerWorld world, int side) {
        Vec3d pos = computePhase3SidePos(side);
        float yaw = getSideInwardYaw(side);
        this.setNoGravity(true);
        this.setVelocity(Vec3d.ZERO);
        this.fallDistance = 0.0F;
        if (this.squaredDistanceTo(pos) > 0.25D) {
            this.requestTeleport(pos.x, pos.y, pos.z);
        }
        this.setYaw(yaw);
        this.setBodyYaw(yaw);
        this.setHeadYaw(yaw);
    }

    private Vec3d computePhase3OrbOrigin(int side) {
        double d = this.arenaHalfSpan + 4.5D;
        double y = this.arenaBaseY + 12.5D;
        return switch (side) {
            case SIDE_SOUTH -> new Vec3d(this.arenaCenterX, y, this.arenaCenterZ + d);
            case SIDE_WEST -> new Vec3d(this.arenaCenterX - d, y, this.arenaCenterZ);
            case SIDE_EAST -> new Vec3d(this.arenaCenterX + d, y, this.arenaCenterZ);
            default -> new Vec3d(this.arenaCenterX, y, this.arenaCenterZ - d);
        };
    }

    private void checkPhase3SideHandProjectileHits(ServerWorld world, int side) {
        float yawRad = (float) Math.toRadians(getSideInwardYaw(side));
        double sin = Math.sin(yawRad);
        double cos = Math.cos(yawRad);
        double fwdX = -sin;
        double fwdZ = cos;
        double rightX = -cos;
        double rightZ = -sin;

        double handY = this.arenaBaseY + 6.5D;
        double torsoX = this.getX();
        double torsoZ = this.getZ();

        for (int s = -1; s <= 1; s += 2) {
            double hx = torsoX + rightX * (s * 18.5D) + fwdX * 7.5D;
            double hz = torsoZ + rightZ * (s * 18.5D) + fwdZ * 7.5D;
            Box handBox = new Box(hx - 5.2D, handY - 4.2D, hz - 5.2D,
                    hx + 5.2D, handY + 5.0D, hz + 5.2D);
            List<ProjectileEntity> projectiles = world.getEntitiesByClass(
                    ProjectileEntity.class,
                    handBox,
                    p -> p.isAlive() && p.age >= 1 && p.getOwner() instanceof PlayerEntity
            );
            for (ProjectileEntity proj : projectiles) {
                if (!this.handledHandProjectiles.add(proj.getUuid())) {
                    continue;
                }
                if (proj.isOnGround() || proj.getVelocity().lengthSquared() < 0.008D) {
                    continue;
                }
                Entity owner = proj.getOwner();
                float dmg = 12.0F;
                if (proj instanceof PersistentProjectileEntity ppe) {
                    dmg = (float) Math.max(5.0D, ppe.getDamage() * Math.max(1.0D, ppe.getVelocity().length()) * 1.45D);
                }
                DamageSource src = world.getDamageSources().thrown(proj, owner != null ? owner : proj);
                if (this.damage(world, src, dmg)) {
                    world.playSound(null, proj.getX(), proj.getY(), proj.getZ(),
                            ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 1.35F, 1.15F);
                    spawnGlitchBurst(world, proj.getX(), proj.getY(), proj.getZ(), 12);
                    if (proj instanceof TridentEntity || proj instanceof AnoritaTridentEntity) {
                        proj.setVelocity(proj.getVelocity().multiply(-0.35D, 0.25D, -0.35D));
                    } else {
                        proj.discard();
                    }
                }
            }
        }
    }

    private void broadcastPhase3Presence(ServerWorld world) {
        broadcastColossalState(world, AntiColossalAttackPayload.MODE_PHASE3_PRESENCE, this.age, 1);
    }

    private void broadcastColossalState(ServerWorld world, int mode, int elapsedTicks, int totalTicks) {
        AntiColossalAttackPayload payload = new AntiColossalAttackPayload(
                this.getId(),
                mode,
                elapsedTicks,
                totalTicks,
                this.arenaCenterX,
                this.arenaBaseY,
                this.arenaCenterZ,
                this.arenaHalfSpan,
                this.leftTargetX,
                this.leftTargetY,
                this.leftTargetZ,
                this.rightTargetX,
                this.rightTargetY,
                this.rightTargetZ,
                COLOSSAL_CRUSH_RADIUS,
                false,
                null,
                0.0D,
                0.0D,
                0.0D,
                0,
                HAND_GRAB_REQUIRED_TAPS,
                AntiColossalAttackPayload.GRAB_OUTCOME_HOLDING,
                this.getPhase3Side(),
                this.getPhase3TeleportTicks()
        );
        for (ServerPlayerEntity p : world.getPlayers(sp -> sp.squaredDistanceTo(this) <= 220.0D * 220.0D)) {
            ServerPlayNetworking.send(p, payload);
        }
    }

    private void broadcastGrabState(ServerWorld world) {
        AntiColossalAttackPayload payload = new AntiColossalAttackPayload(
                this.getId(),
                AntiColossalAttackPayload.MODE_HAND_GRAB,
                this.activeGrabTicks,
                HAND_GRAB_DURATION_TICKS,
                this.arenaCenterX,
                this.arenaBaseY,
                this.arenaCenterZ,
                this.arenaHalfSpan,
                0.0D, 0.0D, 0.0D,
                0.0D, 0.0D, 0.0D,
                COLOSSAL_CRUSH_RADIUS,
                this.activeGrabPlayerUuid != null,
                this.activeGrabPlayerUuid,
                this.activeGrabPos.x,
                this.activeGrabPos.y,
                this.activeGrabPos.z,
                this.activeGrabTaps,
                HAND_GRAB_REQUIRED_TAPS,
                this.activeGrabOutcome,
                this.getPhase3Side(),
                this.getPhase3TeleportTicks()
        );
        for (ServerPlayerEntity p : world.getPlayers(sp -> sp.squaredDistanceTo(this) <= 220.0D * 220.0D)) {
            ServerPlayNetworking.send(p, payload);
        }
    }

    private void broadcastClearSpecial(ServerWorld world) {
        if (this.getPhase() >= 3 && this.isAlive() && !this.isRemoved()) {
            broadcastPhase3Presence(world);
            return;
        }
        AntiColossalAttackPayload payload = AntiColossalAttackPayload.clear(this.getId());
        for (ServerPlayerEntity p : world.getPlayers()) {
            ServerPlayNetworking.send(p, payload);
        }
    }

    private void tickActiveOrbs(ServerWorld world) {
        if (this.activeOrbs.isEmpty()) {
            return;
        }
        Iterator<GlitchOrb> it = this.activeOrbs.iterator();
        while (it.hasNext()) {
            GlitchOrb orb = it.next();
            orb.pos = orb.pos.add(orb.vel);
            orb.ticksRemaining--;

            world.spawnParticles(CYAN_GLITCH_DUST, orb.pos.x, orb.pos.y, orb.pos.z, 2, 0.08D, 0.08D, 0.08D, 0.01D);
            world.spawnParticles(PURPLE_GLITCH_DUST, orb.pos.x, orb.pos.y, orb.pos.z, 1, 0.06D, 0.06D, 0.06D, 0.01D);
            if (orb.ticksRemaining % 3 == 0) {
                world.spawnParticles(ModParticles.ASTRALITA_STAR, orb.pos.x, orb.pos.y, orb.pos.z, 1, 0.05D, 0.05D, 0.05D, 0.01D);
            }

            boolean impacted = false;
            Box hitBox = new Box(orb.pos.x - 0.65D, orb.pos.y - 0.65D, orb.pos.z - 0.65D,
                    orb.pos.x + 0.65D, orb.pos.y + 0.65D, orb.pos.z + 0.65D);
            for (ServerPlayerEntity player : world.getPlayers(p ->
                    BossScalingHelper.isValidCombatPlayer(p)
                            && !this.isGrabbedPlayer(p)
                            && p.getBoundingBox().intersects(hitBox))) {
                player.damage(world, world.getDamageSources().indirectMagic(this, this), orb.damage);
                spawnGlitchBurst(world, orb.pos.x, orb.pos.y, orb.pos.z, 10);
                impacted = true;
                break;
            }

            BlockPos bp = BlockPos.ofFloored(orb.pos);
            if (!impacted && world.isChunkLoaded(bp) && !world.getBlockState(bp).getCollisionShape(world, bp).isEmpty()) {
                spawnGlitchBurst(world, orb.pos.x, orb.pos.y, orb.pos.z, 8);
                impacted = true;
            }

            if (impacted || orb.ticksRemaining <= 0) {
                it.remove();
            }
        }
    }

    private void tickActivePillars(ServerWorld world) {
        if (this.activePillars.isEmpty()) {
            return;
        }
        Iterator<ErrorPillar> it = this.activePillars.iterator();
        while (it.hasNext()) {
            ErrorPillar pillar = it.next();
            pillar.ticksElapsed++;
            if (pillar.ticksElapsed < 24) {
                if (pillar.ticksElapsed % 4 == 0) {
                    for (int k = 0; k < 4; k++) {
                        double a = k * (Math.PI / 2.0D) + pillar.ticksElapsed * 0.25D;
                        world.spawnParticles(CYAN_GLITCH_DUST,
                                pillar.x + Math.cos(a) * 1.45D,
                                pillar.y + 0.12D,
                                pillar.z + Math.sin(a) * 1.45D,
                                1, 0.02D, 0.02D, 0.02D, 0.0D);
                    }
                }
            } else if (!pillar.erupted) {
                pillar.erupted = true;
                world.spawnParticles(PURPLE_GLITCH_DUST, pillar.x, pillar.y + 2.4D, pillar.z, 14, 0.42D, 1.85D, 0.42D, 0.02D);
                world.spawnParticles(CYAN_GLITCH_DUST, pillar.x, pillar.y + 2.4D, pillar.z, 14, 0.42D, 1.85D, 0.42D, 0.02D);
                if (this.getPhase() >= 3) {
                    world.spawnParticles(GOLD_REYNOSA_DUST, pillar.x, pillar.y + 2.4D, pillar.z, 8, 0.35D, 1.80D, 0.35D, 0.02D);
                }
                world.playSound(null, pillar.x, pillar.y, pillar.z,
                        ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 1.15F, 0.85F);
                Box colBox = new Box(pillar.x - 1.65D, pillar.y - 1.0D, pillar.z - 1.65D,
                        pillar.x + 1.65D, pillar.y + 5.0D, pillar.z + 1.65D);
                for (ServerPlayerEntity player : world.getPlayers(p ->
                        BossScalingHelper.isValidCombatPlayer(p)
                                && !this.isGrabbedPlayer(p)
                                && p.getBoundingBox().intersects(colBox))) {
                    player.damage(world, world.getDamageSources().indirectMagic(this, this), pillar.damage);
                    player.addVelocity(0.0D, 0.58D, 0.0D);
                    player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
                }
            }
            if (pillar.ticksElapsed >= 30) {
                it.remove();
            }
        }
    }

    private void tickSlamWave(ServerWorld world) {
        if (!this.slamWaveActive) {
            return;
        }
        this.slamWaveTicks++;
        double radius = this.slamWaveTicks * 0.72D;
        if (this.slamWaveTicks % 2 == 0) {
            int ringPoints = 12;
            for (int i = 0; i < ringPoints; i++) {
                double a = i * ((Math.PI * 2.0D) / ringPoints);
                double px = this.getX() + Math.cos(a) * radius;
                double pz = this.getZ() + Math.sin(a) * radius;
                world.spawnParticles((i % 2 == 0) ? CYAN_GLITCH_DUST : PURPLE_GLITCH_DUST,
                        px, this.getY() + 0.2D, pz, 1, 0.08D, 0.08D, 0.08D, 0.01D);
            }
        }

        float dmg = (this.getPhase() >= 3 ? 19.0F : 16.0F)
                * BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
        for (ServerPlayerEntity player : world.getPlayers(p ->
                BossScalingHelper.isValidCombatPlayer(p) && !this.isGrabbedPlayer(p))) {
            if (this.slamWaveHitPlayers.contains(player.getUuid())) {
                continue;
            }
            double d = Math.hypot(player.getX() - this.getX(), player.getZ() - this.getZ());
            if (Math.abs(d - radius) <= 1.55D && Math.abs(player.getY() - this.getY()) <= 3.2D) {
                this.slamWaveHitPlayers.add(player.getUuid());
                player.damage(world, world.getDamageSources().mobAttack(this), dmg);
                player.addVelocity(0.0D, 0.62D, 0.0D);
                player.takeKnockback(0.85D, this.getX() - player.getX(), this.getZ() - player.getZ());
                player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
            }
        }

        if (this.slamWaveTicks >= 14) {
            this.slamWaveActive = false;
        }
    }

    private int baseSpecialCooldown() {
        return switch (this.getPhase()) {
            case 3 -> 48;
            case 2 -> 60;
            default -> 75;
        };
    }

    private void endSpecial() {
        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NONE);
        this.specialTicks = 0;
    }

    @Nullable
    private LivingEntity resolveValidTarget(ServerWorld world) {
        LivingEntity target = this.getTarget();
        if (BossScalingHelper.isValidCombatPlayer(target) && !this.isGrabbedPlayer(target)) {
            return target;
        }
        List<ServerPlayerEntity> freeCandidates = findValidGrabCandidates(world);
        if (!freeCandidates.isEmpty()) {
            PlayerEntity nearestFree = freeCandidates.get(0);
            double bestDist = nearestFree.squaredDistanceTo(this);
            for (int i = 1; i < freeCandidates.size(); i++) {
                double d = freeCandidates.get(i).squaredDistanceTo(this);
                if (d < bestDist) {
                    bestDist = d;
                    nearestFree = freeCandidates.get(i);
                }
            }
            this.setTarget(nearestFree);
            return nearestFree;
        }
        this.setTarget(null);
        double detectRange = (this.getPhase() >= 3) ? 105.0D : ARENA_RANGE;
        PlayerEntity nearest = BossScalingHelper.findClosestValidPlayer(world, this, detectRange);
        if (nearest != null) {
            this.setTarget(nearest);
            return nearest;
        }
        return null;
    }

    @Override
    public boolean tryAttack(ServerWorld world, Entity target) {
        if (this.isTransitioning() || this.isVanished() || this.getPhase() >= 3 || this.isGrabbedPlayer(target)) {
            return false;
        }
        this.triggerAnim("actionController", "attack");
        boolean hit = super.tryAttack(world, target);
        if (hit) {
            world.playSound(null, target.getX(), target.getY(), target.getZ(),
                    ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 0.95F, 1.0F);
            spawnGlitchBurst(world, target.getX(), target.getBodyY(0.5D), target.getZ(), 10);
        }
        return hit;
    }

    @Override
    public boolean canTarget(LivingEntity target) {
        if (this.isInAnyCinematic() || this.isIntroFrozen() || this.isDungeonSuspended() || this.isDisintegrating()
                || AntiLonTerryDungeonManager.isAntiTeam(target)) {
            return false;
        }
        return super.canTarget(target);
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (source.isOf(DamageTypes.FALL) || source.isOf(DamageTypes.IN_WALL)) {
            return false;
        }
        if ((this.isTransitioning() || this.isVanished() || this.isIntroFrozen()
                || this.isDungeonSuspended() || this.isDisintegrating() || this.isInAnyCinematic())
                && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        Entity attacker = source.getAttacker();
        if (attacker == null && source.getSource() instanceof ProjectileEntity proj) {
            attacker = proj.getOwner();
        }
        if (AntiLonTerryDungeonManager.isAntiTeam(attacker) && !(attacker instanceof PlayerEntity)) {
            return false;
        }
        if (this.getPhase() >= 3 && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            int tp = this.dataTracker.get(PHASE3_TELEPORT_TICKS);
            if (tp >= 6 && tp <= 13) {
                return false;
            }
            if (!isRangedPhase3Damage(source)) {
                world.playSound(null, this.getX(), this.arenaBaseY + 10.0D, this.getZ(),
                        ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 1.3F, 1.25F);
                world.playSound(null, this.getX(), this.arenaBaseY + 10.0D, this.getZ(),
                        SoundEvents.ITEM_SHIELD_BLOCK, SoundCategory.HOSTILE, 1.2F, 0.80F);
                if (source.getAttacker() instanceof ServerPlayerEntity sp) {
                    sp.sendMessage(
                            Text.literal("¡En la 3.ª etapa solo puedes dañarlo a distancia!").formatted(Formatting.AQUA, Formatting.BOLD),
                            true
                    );
                }
                return false;
            }
        }
        if (!source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY) && this.getHealth() - amount <= 0.0F) {
            if (this.dungeonControlled) {
                if (this.getPhase() == 1) {
                    this.setHealth(Math.max(1.0F, this.getMaxHealth() * (2.0F / 3.0F) + 1.0F));
                    checkPhaseTransitions(world);
                    return true;
                }
                if (this.getPhase() == 2) {
                    this.setHealth(Math.max(1.0F, this.getMaxHealth() * (1.0F / 3.0F) + 1.0F));
                    checkPhaseTransitions(world);
                    return true;
                }
            }
            this.setHealth(1.0F);
            this.startCinematic(world, SCENE_FINAL_DEFEAT);
            return true;
        }
        boolean damaged = super.damage(world, source, amount);
        if (damaged && this.isAlive() && !this.isTransitioning()) {
            if (this.getPhase() >= 3 && this.dataTracker.get(PHASE3_TELEPORT_TICKS) == 0) {
                this.phase3TeleportCooldown = Math.max(18, this.phase3TeleportCooldown - 10);
            }
            checkPhaseTransitions(world);
            if (!this.isTransitioning() && !this.isGlitching() && this.glitchCooldown > 16 && this.random.nextFloat() < 0.20F) {
                triggerGlitchBurst(world, pickNextGlitchType());
            }
        }
        return damaged;
    }

    private void startDisintegration(ServerWorld world) {
        resolveArenaCenterForSpecial(world);
        this.dataTracker.set(DISINTEGRATING, true);
        this.dataTracker.set(DISINTEGRATION_TICKS, 1);
        this.dataTracker.set(TRANSITION_TICKS, 0);
        this.dataTracker.set(PHASE3_SIDE, -1);
        this.dataTracker.set(PHASE3_TELEPORT_TICKS, 0);
        this.dataTracker.set(VANISHED, false);
        this.dataTracker.set(DUNGEON_SUSPENDED, false);
        this.setInvisible(false);
        this.setNoGravity(true);
        this.activeOrbs.clear();
        this.activePillars.clear();
        this.slamWaveActive = false;
        this.endSpecial();
        this.clearGrabState(world, false);
        this.broadcastClearSpecial(world);

        this.requestTeleport(this.arenaCenterX, this.arenaBaseY + 2.2D, this.arenaCenterZ);
        this.setVelocity(Vec3d.ZERO);
        this.bossBar.setPercent(0.0F);
        triggerGlitchBurst(world, GLITCH_TYPE_STATIC_SCRAMBLE);
        world.playSound(null, this.arenaCenterX, this.arenaBaseY + 2.0D, this.arenaCenterZ,
                ModSounds.ANTI_GLITCH_WAVE, SoundCategory.MASTER, 1.8F, 0.72F);
    }

    private void tickDisintegration(ServerWorld world) {
        int dt = this.dataTracker.get(DISINTEGRATION_TICKS);
        this.getNavigation().stop();
        this.setVelocity(Vec3d.ZERO);
        this.bossBar.setPercent(0.0F);
        this.setHealth(1.0F);

        if (dt % 6 == 0) {
            triggerGlitchBurst(world, pickNextGlitchType());
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 1.5F, 0.75F + (dt / 80.0F) * 0.5F);
        }
        spawnGlitchBurst(world, this.getX(), this.getBodyY(0.55D), this.getZ(), 10);
        if (dt % 3 == 0) {
            world.spawnParticles(GOLD_REYNOSA_DUST, this.getX(), this.getBodyY(0.65D), this.getZ(),
                    6, 1.1D, 1.1D, 1.1D, 0.06D);
        }

        if (dt >= DISINTEGRATION_DURATION_TICKS) {
            grantFinalRewardsAndMarkVictory(world);
            this.bossBar.clearPlayers();
            this.discard();
        } else {
            this.dataTracker.set(DISINTEGRATION_TICKS, dt + 1);
        }
    }

    private void grantFinalRewardsAndMarkVictory(ServerWorld serverWorld) {
        if (this.finalRewardsDropped) {
            return;
        }
        this.finalRewardsDropped = true;

        serverWorld.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getBodyY(0.5D), this.getZ(),
                2, 0.4D, 0.4D, 0.4D, 0.0D);
        spawnGlitchBurst(serverWorld, this.getX(), this.getBodyY(0.5D), this.getZ(), 50);
        serverWorld.spawnParticles(GOLD_REYNOSA_DUST, this.getX(), this.getBodyY(0.7D), this.getZ(),
                45, 1.5D, 1.2D, 1.5D, 0.09D);
        serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.MASTER, 1.6F, 1.0F);

        for (ServerPlayerEntity player : serverWorld.getPlayers(p -> p.squaredDistanceTo(this) <= 10000.0D)) {
            player.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 70, 20));
            player.networkHandler.sendPacket(new TitleS2CPacket(
                    Text.literal("Anti Lon Terry desintegrado").formatted(Formatting.AQUA, Formatting.BOLD)
            ));
            player.networkHandler.sendPacket(new SubtitleS2CPacket(
                    Text.literal("Título TOP 1 de Reynosa Tamaulipas recuperado").formatted(Formatting.GOLD)
            ));
        }

        resolveArenaCenterForSpecial(serverWorld);
        double dropX = this.arenaCenterX;
        double dropY = this.arenaBaseY + 0.55D;
        double dropZ = this.arenaCenterZ;

        int extra = this.scaledExtraPlayers;
        spawnCenteredRelicDrop(serverWorld, new ItemStack(ModItem.TITULO_TOP1_REYNOSA, 1), dropX, dropY + 0.15D, dropZ, true);
        ItemStack[] sixObjects = new ItemStack[]{
                new ItemStack(ModItem.MILOFANS, 1),
                new ItemStack(ModItem.GTA6_FISICO, 1),
                new ItemStack(ModItem.PORMHUB, 1),
                new ItemStack(ModItem.MOTO_DE_ROQUE, 1),
                new ItemStack(ModItem.SIXSEVEN, 1),
                new ItemStack(ModItem.TOKEN_PIRATA, 1)
        };
        for (int i = 0; i < sixObjects.length; i++) {
            double ang = (i / (double) sixObjects.length) * (Math.PI * 2.0D);
            spawnCenteredRelicDrop(serverWorld, sixObjects[i], dropX + Math.cos(ang) * 1.35D, dropY, dropZ + Math.sin(ang) * 1.35D, true);
        }

        spawnCenteredRelicDrop(serverWorld, new ItemStack(ModItem.LONTOTEM, 1), dropX, dropY, dropZ, false);
        spawnCenteredRelicDrop(serverWorld, new ItemStack(ModItem.ASTRALITA_CROMICA_INGOT, 4 + this.random.nextInt(5) + 2 * extra), dropX, dropY, dropZ, false);
        spawnCenteredRelicDrop(serverWorld, new ItemStack(ModBlocks.ANTI_ERROR_CORE, 2 + this.random.nextInt(3)), dropX, dropY, dropZ, false);
        spawnCenteredRelicDrop(serverWorld, new ItemStack(ModItem.TONY_COIN, 20 + this.random.nextInt(13) + 8 * extra), dropX, dropY, dropZ, false);

        StoryProgressionState story = StoryProgressionState.get(serverWorld.getServer());
        if (story != null) {
            story.recordSpecialObject(Top1SpecialItemHelper.KEY_MILOFANS);
            story.recordSpecialObject(Top1SpecialItemHelper.KEY_GTA6_FISICO);
            story.recordSpecialObject(Top1SpecialItemHelper.KEY_PORMHUB);
            story.recordSpecialObject(Top1SpecialItemHelper.KEY_MOTO_DE_ROQUE);
            story.recordSpecialObject(Top1SpecialItemHelper.KEY_SIXSEVEN);
            story.recordSpecialObject(Top1SpecialItemHelper.KEY_TOKEN_PIRATA);
            story.setObjectsTakenByAnti(false);
            story.setTop1TitleObtained(true);
            story.setCurrentStep(StoryStep.COMPLETED);
            StoryProgressionState.broadcastToAll(serverWorld.getServer());
        }
        DungeonProgressionState.recordBossDefeated(serverWorld, DungeonProgressionState.DungeonStage.ANTI_LON_TERRY);
        AntiLonTerryDungeonManager.onBossDefeatedInDungeon(serverWorld, this);
    }

    private void spawnCenteredRelicDrop(
            ServerWorld world,
            ItemStack stack,
            double x,
            double y,
            double z,
            boolean highlightRelic
    ) {
        if (stack.isEmpty()) {
            return;
        }
        ItemEntity drop = new ItemEntity(world, x, y, z, stack);
        drop.setVelocity(Vec3d.ZERO);
        drop.setPickupDelay(15);
        drop.setInvulnerable(true);
        if (highlightRelic) {
            drop.setGlowing(true);
            drop.setNeverDespawn();
        }
        world.spawnEntity(drop);
    }

    private boolean isRangedPhase3Damage(DamageSource source) {
        if (source.isIn(DamageTypeTags.IS_PROJECTILE)
                || source.getSource() instanceof ProjectileEntity
                || source.isIn(DamageTypeTags.IS_EXPLOSION)) {
            return true;
        }
        Entity attacker = source.getAttacker();
        return attacker != null
                && !source.isOf(DamageTypes.PLAYER_ATTACK)
                && !source.isOf(DamageTypes.MOB_ATTACK)
                && !source.isOf(DamageTypes.THORNS)
                && this.squaredDistanceTo(attacker) >= 8.5D * 8.5D;
    }

    @Override
    public boolean isPushable() {
        return !this.isVanished() && super.isPushable();
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    @Override
    public boolean canHaveStatusEffect(StatusEffectInstance effect) {
        if (effect.getEffectType() == StatusEffects.WITHER || effect.getEffectType() == StatusEffects.POISON) {
            return false;
        }
        return super.canHaveStatusEffect(effect);
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            if (this.getPhase() >= 3) {
                resolveArenaCenterForSpecial(serverWorld);
                this.setNoGravity(false);
                this.refreshPositionAndAngles(this.arenaCenterX, this.arenaBaseY + 1.0D, this.arenaCenterZ, 0.0F, 0.0F);
            }
            this.dataTracker.set(PHASE3_SIDE, -1);
            this.dataTracker.set(PHASE3_TELEPORT_TICKS, 0);
            endColossalAndGrabCleanly(serverWorld);
            this.activeOrbs.clear();
            this.activePillars.clear();
            this.slamWaveActive = false;
            this.dataTracker.set(GLITCH_TYPE, GLITCH_NONE);
            this.dataTracker.set(GLITCH_TICKS_REMAINING, 0);
            this.dataTracker.set(GLITCH_TOTAL_TICKS, 0);

            grantFinalRewardsAndMarkVictory(serverWorld);
        }
        this.bossBar.clearPlayers();
        super.onDeath(damageSource);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!this.getWorld().isClient() && this.getWorld() instanceof ServerWorld serverWorld) {
            endColossalAndGrabCleanly(serverWorld);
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
        nbt.putInt("Phase", this.dataTracker.get(PHASE));
        nbt.putInt("Phase3Ticks", this.dataTracker.get(PHASE3_TICKS));
        nbt.putInt("Phase3Side", this.dataTracker.get(PHASE3_SIDE));
        nbt.putBoolean("DungeonControlled", this.dungeonControlled);
        nbt.putBoolean("DungeonSuspended", this.isDungeonSuspended());
        if (this.arenaAnchorLocked) {
            nbt.putBoolean("ArenaAnchorLocked", true);
            nbt.putDouble("ArenaCenterX", this.arenaCenterX);
            nbt.putDouble("ArenaBaseY", this.arenaBaseY);
            nbt.putDouble("ArenaCenterZ", this.arenaCenterZ);
            nbt.putDouble("ArenaHalfSpan", this.arenaHalfSpan);
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        int phase = nbt.contains("Phase") ? MathHelper.clamp(nbt.getInt("Phase"), 1, 3) : 1;
        this.dataTracker.set(PHASE, phase);
        this.dataTracker.set(TRANSITION_TICKS, 0);
        this.dungeonControlled = nbt.getBoolean("DungeonControlled");
        boolean suspended = nbt.getBoolean("DungeonSuspended");
        this.dataTracker.set(DUNGEON_SUSPENDED, suspended);
        this.dataTracker.set(INTRO_FROZEN, false);
        this.dataTracker.set(DISINTEGRATING, false);
        this.dataTracker.set(DISINTEGRATION_TICKS, 0);
        this.dataTracker.set(VANISHED, suspended);
        this.dataTracker.set(PHASE3_TELEPORT_TICKS, 0);
        this.setInvisible(suspended);
        this.bossBar.setVisible(!suspended);
        this.dataTracker.set(PHASE3_TICKS, Math.max(0, nbt.getInt("Phase3Ticks")));

        if (nbt.getBoolean("ArenaAnchorLocked")) {
            this.arenaAnchorLocked = true;
            this.arenaCenterX = nbt.getDouble("ArenaCenterX");
            this.arenaBaseY = nbt.getDouble("ArenaBaseY");
            this.arenaCenterZ = nbt.getDouble("ArenaCenterZ");
            this.arenaHalfSpan = nbt.contains("ArenaHalfSpan") ? nbt.getDouble("ArenaHalfSpan") : 28.0D;
        }
        int savedSide = nbt.contains("Phase3Side") ? nbt.getInt("Phase3Side") : (phase >= 3 ? SIDE_NORTH : -1);
        this.dataTracker.set(PHASE3_SIDE, phase >= 3 ? MathHelper.clamp(savedSide, SIDE_NORTH, SIDE_EAST) : -1);
        this.setNoGravity(phase >= 3);

        if (phase >= 2) {
            applyAttributeBase(EntityAttributes.SCALE, PHASE_2_SCALE);
            applyAttributeBase(EntityAttributes.STEP_HEIGHT, phase >= 3 ? 2.4D : 2.2D);
            applyAttributeBase(EntityAttributes.KNOCKBACK_RESISTANCE, phase >= 3 ? 1.0D : 0.95D);
        } else {
            applyAttributeBase(EntityAttributes.SCALE, PHASE_1_SCALE);
            applyAttributeBase(EntityAttributes.STEP_HEIGHT, 1.2D);
            applyAttributeBase(EntityAttributes.KNOCKBACK_RESISTANCE, 0.80D);
        }
        this.calculateDimensions();
        syncBossBarForPhase(phase);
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
        return SoundEvents.ENTITY_WITHER_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 4, state -> {
            if (this.isInAnyCinematic()) {
                return PlayState.STOP;
            }
            if (this.isMovingClient() || state.isMoving()) {
                return state.setAndContinue(WALK_ANIM);
            }
            return state.setAndContinue(IDLE_ANIM);
        }));

        controllers.add(
                new AnimationController<>(this, "actionController", 2, state -> PlayState.STOP)
                        .triggerableAnim("attack", ATTACK_ANIM)
                        .triggerableAnim("blink_strike", BLINK_STRIKE_ANIM)
                        .triggerableAnim("glitch_barrage", GLITCH_BARRAGE_ANIM)
                        .triggerableAnim("giant_slam", GIANT_SLAM_ANIM)
                        .triggerableAnim("phase_transition", PHASE_TRANSITION_ANIM)
        );

        controllers.add(new AnimationController<>(this, "cinematicController", 3, state -> {
            if (!this.isInAnyCinematic()) {
                return PlayState.STOP;
            }
            int scene = this.getCinematicScene();
            int t = this.getCinematicTick();
            return switch (scene) {
                case SCENE_ZONA_ANTI_INTRO -> {
                    if (t < 110) yield state.setAndContinue(CINEMATIC_SPAWN_INTRO_ANIM);
                    if (t < 225) yield state.setAndContinue(IDLE_ANIM);
                    if (t < 365) yield state.setAndContinue(CINEMATIC_CONFISCATE_ANIM);
                    if (t < 532) yield state.setAndContinue(IDLE_ANIM);
                    if (t < 588) yield state.setAndContinue(CINEMATIC_EXECUTE_SLASH_ANIM);
                    yield state.setAndContinue(CINEMATIC_RISE_LAUGH_ANIM);
                }
                case SCENE_SPAWN_SHORT -> state.setAndContinue(CINEMATIC_SPAWN_INTRO_ANIM);
                case SCENE_PHASE1_DEFEAT, SCENE_PHASE2_DEFEAT ->
                        t < 100 ? state.setAndContinue(CINEMATIC_KNEEL_OVERLOAD_ANIM)
                                : state.setAndContinue(CINEMATIC_RISE_LAUGH_ANIM);
                case SCENE_PHASE2_RETURN ->
                        t < 82 ? state.setAndContinue(CINEMATIC_METEOR_ARRIVAL_ANIM)
                                : state.setAndContinue(IDLE_ANIM);
                case SCENE_PHASE3_ASCENSION ->
                        t < 180 ? state.setAndContinue(CINEMATIC_ASCENSION_FLOAT_ANIM)
                                : state.setAndContinue(CINEMATIC_CROWN_EQUIP_ANIM);
                case SCENE_FINAL_DEFEAT -> {
                    if (t < 100) yield state.setAndContinue(IDLE_ANIM);
                    if (t < 260) yield state.setAndContinue(CINEMATIC_DEATH_COLLAPSE_ANIM);
                    yield state.setAndContinue(CINEMATIC_DEATH_ASCEND_ANIM);
                }
                default -> PlayState.STOP;
            };
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    private void applyAttributeBase(net.minecraft.registry.entry.RegistryEntry<net.minecraft.entity.attribute.EntityAttribute> attr, double val) {
        EntityAttributeInstance instance = this.getAttributeInstance(attr);
        if (instance != null) {
            instance.setBaseValue(val);
        }
    }

    private void pushNearbyPlayersOutward(ServerWorld world, double radius, double pushStrength, double upwardBoost) {
        for (ServerPlayerEntity player : world.getPlayers(p ->
                BossScalingHelper.isValidCombatPlayer(p) && p.squaredDistanceTo(this) <= radius * radius)) {
            player.takeKnockback(pushStrength, this.getX() - player.getX(), this.getZ() - player.getZ());
            player.addVelocity(0.0D, upwardBoost, 0.0D);
            player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
        }
    }

    private void broadcastPhaseMessage(ServerWorld world, Text msg) {
        for (ServerPlayerEntity player : world.getPlayers(p -> p.squaredDistanceTo(this) <= 10000.0D)) {
            player.sendMessage(msg, false);
        }
    }

    private Vec3d findSafeBlinkPos(ServerWorld world, Vec3d idealPos, int fallbackY) {
        int bx = MathHelper.floor(idealPos.x);
        int bz = MathHelper.floor(idealPos.z);
        for (int dy = 2; dy >= -3; dy--) {
            BlockPos foot = new BlockPos(bx, fallbackY + dy, bz);
            if (!world.isChunkLoaded(foot)) {
                continue;
            }
            if (world.getBlockState(foot.down()).isSolidBlock(world, foot.down())
                    && world.getBlockState(foot).getCollisionShape(world, foot).isEmpty()
                    && world.getBlockState(foot.up()).getCollisionShape(world, foot.up()).isEmpty()) {
                return new Vec3d(bx + 0.5D, foot.getY(), bz + 0.5D);
            }
        }
        return this.getPos();
    }

    private static Vec3d rotateHorizontal(Vec3d v, double angleRad) {
        double cos = Math.cos(angleRad);
        double sin = Math.sin(angleRad);
        return new Vec3d(v.x * cos - v.z * sin, v.y, v.x * sin + v.z * cos).normalize();
    }

    private void tickPeriodicGlitch(ServerWorld world) {
        int remaining = this.dataTracker.get(GLITCH_TICKS_REMAINING);
        if (remaining > 0) {
            int next = remaining - 1;
            this.dataTracker.set(GLITCH_TICKS_REMAINING, next);
            if (next <= 0) {
                this.dataTracker.set(GLITCH_TYPE, GLITCH_NONE);
                this.dataTracker.set(GLITCH_TOTAL_TICKS, 0);
            }
            return;
        }

        if (this.glitchCooldown > 0) {
            this.glitchCooldown--;
            return;
        }

        triggerGlitchBurst(world, pickNextGlitchType());
    }

    private int pickNextGlitchType() {
        int candidate = 1 + this.random.nextInt(GLITCH_TYPE_COUNT);
        if (candidate == this.lastGlitchType) {
            candidate = (candidate % GLITCH_TYPE_COUNT) + 1;
        }
        return candidate;
    }

    private void triggerGlitchBurst(ServerWorld world, int type) {
        int clampedType = MathHelper.clamp(type, GLITCH_TYPE_CHROMATIC_SPLIT, GLITCH_TYPE_STATIC_SCRAMBLE);
        int duration = durationForGlitchType(clampedType);
        this.dataTracker.set(GLITCH_TYPE, clampedType);
        this.dataTracker.set(GLITCH_TICKS_REMAINING, duration);
        this.dataTracker.set(GLITCH_TOTAL_TICKS, duration);
        this.dataTracker.set(GLITCH_SEED, this.random.nextInt(1_000_000) + 1);
        this.lastGlitchType = clampedType;
        this.glitchCooldown = nextGlitchCooldown();

        float pitch = MathHelper.clamp(
                pitchForGlitchType(clampedType) + (this.random.nextFloat() - 0.5F) * 0.08F,
                0.86F,
                1.24F
        );
        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 1.55F, pitch);

        double scale = Math.max(1.0D, this.getScale());
        double spreadXZ = 0.55D * scale;
        double spreadY = this.getHeight() * 0.42D;
        world.spawnParticles(CYAN_GLITCH_DUST, this.getX(), this.getBodyY(0.5D), this.getZ(),
                5, spreadXZ, spreadY, spreadXZ, 0.03D);
        world.spawnParticles(PURPLE_GLITCH_DUST, this.getX(), this.getBodyY(0.5D), this.getZ(),
                5, spreadXZ, spreadY, spreadXZ, 0.03D);
    }

    private static int durationForGlitchType(int type) {
        return switch (type) {
            case GLITCH_TYPE_CHROMATIC_SPLIT -> 7;
            case GLITCH_TYPE_SLICE_SHEAR -> 8;
            case GLITCH_TYPE_CORRUPTED_INVERT -> 6;
            case GLITCH_TYPE_PHANTOM_ECHO -> 9;
            case GLITCH_TYPE_STATIC_SCRAMBLE -> 8;
            default -> 7;
        };
    }

    private int nextGlitchCooldown() {
        return switch (this.getPhase()) {
            case 3 -> 34 + this.random.nextInt(42);
            case 2 -> 46 + this.random.nextInt(52);
            default -> 60 + this.random.nextInt(65);
        };
    }

    private static float pitchForGlitchType(int type) {
        return switch (type) {
            case GLITCH_TYPE_CHROMATIC_SPLIT -> 1.14F;
            case GLITCH_TYPE_SLICE_SHEAR -> 1.00F;
            case GLITCH_TYPE_CORRUPTED_INVERT -> 0.88F;
            case GLITCH_TYPE_PHANTOM_ECHO -> 1.20F;
            case GLITCH_TYPE_STATIC_SCRAMBLE -> 0.94F;
            default -> 1.00F;
        };
    }

    private void triggerArenaGlitchWave(ServerWorld world, boolean ignoreCooldown) {
        if (!ignoreCooldown && this.glitchWaveCooldown > 0) {
            return;
        }
        this.glitchWaveCooldown = 95;
        AntiGlitchWavePayload payload = new AntiGlitchWavePayload(world.getTime(), this.getX(), this.getZ(), true);
        for (ServerPlayerEntity player : world.getPlayers(p -> p.squaredDistanceTo(this) <= 165.0D * 165.0D)) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    private static void spawnGlitchBurst(ServerWorld world, double x, double y, double z, int count) {
        int clamped = Math.min(count, 18);
        world.spawnParticles(CYAN_GLITCH_DUST, x, y, z, clamped, 0.65D, 0.8D, 0.65D, 0.05D);
        world.spawnParticles(PURPLE_GLITCH_DUST, x, y, z, clamped, 0.65D, 0.8D, 0.65D, 0.05D);
    }
}
