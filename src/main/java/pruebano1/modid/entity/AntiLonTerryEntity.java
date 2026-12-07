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
import pruebano1.modid.item.DungeonBowItem;
import pruebano1.modid.item.Top1SpecialItemHelper;
import pruebano1.modid.network.AntiColossalAttackPayload;
import pruebano1.modid.network.AntiGlitchWavePayload;
import pruebano1.modid.world.AntiLonTerryDungeonManager;
import pruebano1.modid.world.AntiLonTerryDungeonPiece;
import pruebano1.modid.world.AntiLonTerryDungeonStructure;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.StoryDialogueManager;
import pruebano1.modid.world.StoryDialogueRegistry;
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
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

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
    public static final int SPECIAL_VOID_VORTEX_SLASH = 7;
    public static final int SPECIAL_PHANTOM_CLONE_AMBUSH = 8;
    public static final int SPECIAL_CHROMATIC_LASER_SWEEP = 9;
    public static final int SPECIAL_REYNOSA_METEOR_RINGS = 10;
    /** Mirada Corrupta: quien lo esté mirando cuando se abre recibe el golpe. Hay que darle la espalda. */
    public static final int SPECIAL_CORRUPT_GAZE = 11;
    /** Enlace de Datos: une a 2 jugadores al azar; si se separan demasiado, el enlace revienta. */
    public static final int SPECIAL_DATA_TETHER = 12;
    /** Virus de Datos: un jugador carga un virus y debe llevarlo al Puerto de Descarga antes de que explote. */
    public static final int SPECIAL_DATA_VIRUS = 13;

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
    private static final float PHASE3_DAMAGE_MULTIPLIER = 0.58F;
    private static final float PHASE3_SOFT_CAP = 13.0F;
    private static final float PHASE3_HARD_CAP = 19.0F;
    private static final float PHASE3_SQUAD_DR_PER_PLAYER = 0.14F;
    private static final int PHASE3_MULTI_HIT_COOLDOWN_TICKS = 5;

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
    private static final RawAnimation IDLE_COLOSSAL_ANIM = RawAnimation.begin().thenLoop("idle_colossal");
    private static final RawAnimation WALK_COLOSSAL_ANIM = RawAnimation.begin().thenLoop("walk_colossal");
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
    private static final RawAnimation VOID_SPIN_SLASH_ANIM = RawAnimation.begin().thenPlay("void_spin_slash");
    private static final RawAnimation PHANTOM_SUMMON_ANIM = RawAnimation.begin().thenPlay("phantom_summon");
    private static final RawAnimation CHROMATIC_BEAM_CAST_ANIM = RawAnimation.begin().thenPlay("chromatic_beam_cast");
    private static final RawAnimation SKY_JUDGMENT_ANIM = RawAnimation.begin().thenPlay("sky_judgment");

    public static final int SCENE_NONE = 0;
    public static final int SCENE_ZONA_ANTI_INTRO = 1;
    public static final int SCENE_SPAWN_SHORT = 2;
    public static final int SCENE_PHASE1_DEFEAT = 3;
    public static final int SCENE_PHASE2_RETURN = 4;
    public static final int SCENE_PHASE2_DEFEAT = 5;
    public static final int SCENE_PHASE3_ASCENSION = 6;
    public static final int SCENE_FINAL_DEFEAT = 7;

    public static final int ZONA_ANTI_INTRO_DURATION_TICKS = 1240;
    public static final int SPAWN_SHORT_DURATION_TICKS = 115;
    public static final int PHASE1_DEFEAT_DURATION_TICKS = 330;
    public static final int PHASE2_RETURN_DURATION_TICKS = 190;
    public static final int PHASE2_DEFEAT_DURATION_TICKS = 330;
    public static final int PHASE3_ASCENSION_DURATION_TICKS = 560;
    public static final int FINAL_DEFEAT_DISINTEGRATE_TICK = 500;
    public static final int FINAL_DEFEAT_TOTAL_TICKS = 740;

    public static final int MUSIC_NONE = 0;
    public static final int MUSIC_INTRO = 1;
    public static final int MUSIC_BOSS = 2;
    public static final int MUSIC_PHASE3 = 3;
    public static final int MUSIC_DEFEAT = 4;
    /** Música de las oleadas de clones Anti invocados por Anti Lon Terry. */
    public static final int MUSIC_CLONES = 5;

    private static final DustParticleEffect CYAN_GLITCH_DUST = new DustParticleEffect(0x00F5FF, 1.35F);
    private static final DustParticleEffect PURPLE_GLITCH_DUST = new DustParticleEffect(0x9D1EFF, 1.45F);
    private static final DustParticleEffect GOLD_REYNOSA_DUST = new DustParticleEffect(0xF5B942, 1.50F);
    private static final DustParticleEffect CRIMSON_SLASH_DUST = new DustParticleEffect(0xFF2848, 1.45F);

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

    public static final int DISINTEGRATION_DURATION_TICKS = 110;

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

    private static final class ShockwaveRing {
        final double x;
        final double y;
        final double z;
        double radius;
        final double maxRadius;
        final double speedPerTick;
        final float damage;
        final Set<UUID> hitPlayers = new HashSet<>();

        ShockwaveRing(double x, double y, double z, double startRadius, double maxRadius, double speedPerTick, float damage) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.radius = startRadius;
            this.maxRadius = maxRadius;
            this.speedPerTick = speedPerTick;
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

    // Estado del ataque Mano Gigante de Agarre (8 segundos, 1 o 2 jugadores)
    private static final class ActiveGrab {
        @Nullable UUID playerUuid;
        final Vec3d pos;
        final float handYawRad;
        final boolean leftHand;
        int ticks = 0;
        int taps = 0;
        int outcome = AntiColossalAttackPayload.GRAB_OUTCOME_HOLDING;
        int aftermathTicks = 0;
        long lastTapWorldTick = -1L;
        int tapsInCurrentTick = 0;

        ActiveGrab(UUID playerUuid, Vec3d pos, float handYawRad, boolean leftHand) {
            this.playerUuid = playerUuid;
            this.pos = pos;
            this.handYawRad = handYawRad;
            this.leftHand = leftHand;
        }
    }

    private int handGrabCooldown = 110;
    private final List<ActiveGrab> activeGrabs = new ArrayList<>(2);

    // Fase 3 y ataques avanzados
    private boolean arenaAnchorLocked = false;
    private int phase3TeleportCooldown = 160;
    private final Map<UUID, Long> handledProjExpiry = new HashMap<>();
    private int lastPhase3ProjHitTick = -100;
    private boolean applyingManualColossalHit = false;
    private boolean dungeonControlled = false;
    private boolean finalRewardsDropped = false;
    private boolean awaitingPhase2Cinematic = false;
    private boolean awaitingPhase3Cinematic = false;
    private boolean autoSpawnCinematicChecked = false;

    private final List<GlitchOrb> activeOrbs = new ArrayList<>();
    private final List<ErrorPillar> activePillars = new ArrayList<>();
    private final List<ShockwaveRing> activeShockwaveRings = new ArrayList<>();
    private final List<Vec3d> phantomSpotPositions = new ArrayList<>(4);
    private boolean phantomAmbushInterrupted = false;
    private final double[] meteorTargetX = new double[3];
    private final double[] meteorTargetZ = new double[3];
    private final boolean[] meteorLocked = new boolean[3];
    private final Map<UUID, Integer> laserLastHitByPlayer = new HashMap<>();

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
            return EntityDimensions.fixed(22.0F / s, 38.0F / s);
        }
        return super.getBaseDimensions(pose);
    }

    public static DefaultAttributeContainer.Builder createAntiLonTerryAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 4200.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.33D)
                .add(EntityAttributes.ATTACK_DAMAGE, 18.0D)
                .add(EntityAttributes.ARMOR, 25.0D)
                .add(EntityAttributes.ARMOR_TOUGHNESS, 6.0D)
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
        return this.getCinematicScene() == SCENE_PHASE3_ASCENSION && this.getCinematicTick() < 360;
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
            return MUSIC_BOSS;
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

    public void finishCinematicForAdminSkip(ServerWorld world) {
        this.dataTracker.set(CINEMATIC_SCENE, SCENE_NONE);
        this.dataTracker.set(CINEMATIC_TICK, 0);
        this.dataTracker.set(ZIOX_ACTOR_ID, -1);
        this.dataTracker.set(INTRO_FROZEN, false);
        this.dataTracker.set(VANISHED, false);
        this.setInvisible(false);
        this.setNoGravity(false);
        if (this.arenaCenterX != 0.0D || this.arenaCenterZ != 0.0D) {
            this.teleport(world, this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ, Set.of(), 0.0F, 0.0F, false);
        }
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
        clearUniqueHazards();
        this.activeShockwaveRings.clear();
        this.phantomSpotPositions.clear();
        this.phantomAmbushInterrupted = false;
        Arrays.fill(this.meteorLocked, false);
        this.laserLastHitByPlayer.clear();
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
                this.dataTracker.set(CINEMATIC_TICK, 135);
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

    private void broadcastIntroLine(MinecraftServer server, int lineIndex, int speakerId, String fallbackSpeaker, String fallbackText) {
        if (server == null) {
            return;
        }
        List<StoryDialogueRegistry.StoredLine> stored = StoryDialogueRegistry.getLines("scene:zona_anti_intro");
        String speaker = fallbackSpeaker;
        String text = fallbackText;
        if (lineIndex >= 0 && lineIndex < stored.size()) {
            speaker = stored.get(lineIndex).speaker();
            text = stored.get(lineIndex).text();
        }
        int resolvedId = speakerId;
        String castKey = StoryDialogueRegistry.resolveSpeakerKey(speaker);
        if ("anti_boss".equals(castKey)) {
            resolvedId = this.getId();
        } else if ("ziox".equals(castKey)) {
            resolvedId = this.getZioxActorId() > 0 ? this.getZioxActorId() : speakerId;
        } else if (!castKey.isEmpty()) {
            LivingEntity actor = StoryNpcManager.findNpcByKey(server, castKey);
            if (actor != null) {
                resolvedId = actor.getId();
            }
        }
        StoryDialogueManager.broadcastLineGroup(server, speaker, resolvedId, text, false);
    }

    private void tickZonaAntiIntroCinematic(ServerWorld world, int t) {
        MinecraftServer server = world.getServer();
        Entity ze = world.getEntityById(this.getZioxActorId());
        ZioxEntity ziox = ze instanceof ZioxEntity z && z.isAlive() ? z : null;

        if (t == 1) {
            spawnCosmeticBolt(world, this.getX(), this.getY(), this.getZ());
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 1.8F, 0.85F);
            spawnGlitchBurst(world, this.getX(), this.getBodyY(0.5D), this.getZ(), 26);
        } else if (t == 35) {
            broadcastIntroLine(server, 0, this.getZioxActorId(), "Ziox",
                    "Ahí está el cabrón... háganse tantito atrás MoMos, mira nomás cómo tiene todo el núcleo del End glitcheado.");
        } else if (t == 155) {
            broadcastIntroLine(server, 1, this.getId(), "Anti Lon Terry",
                    "Hasta que caen, Los MoMos. Qué buen paro me hicieron paseando cinco piezas del TOP 1 de Reynosa Tamaulipas por todo el mapa, porque aquí yo ya traigo el Token Pirata.");
        } else if (t == 235) {
            broadcastIntroLine(server, 2, this.getId(), "Anti Lon Terry",
                    "Con las seis juntas me los voy a chingar a todos y yo quedo como el único TOP 1 de Reynosa Tamaulipas.");
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_BEACON_AMBIENT, SoundCategory.HOSTILE, 1.6F, 0.72F);
        } else if (t == 315) {
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.HOSTILE, 1.8F, 0.65F);
        } else if (t == 325) {
            broadcastIntroLine(server, 3, this.getId(), "Anti Lon Terry",
                    "Suéltense de sus baratijas, pendejos... esas reliquias nunca fueron suyas, ¡ahora vienen directo al vacío!");
        } else if (t == 345 && server != null) {
            StoryProgressionState story = StoryProgressionState.get(server);
            if (story != null) {
                StoryDialogueManager.confiscateFiveObjectsFromPlayers(server, story);
            }
            spawnCosmeticBolt(world, this.getX(), this.getY(), this.getZ());
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 2.0F, 0.72F);
            spawnGlitchBurst(world, this.getX(), this.getBodyY(0.7D), this.getZ(), 32);
        } else if (t == 455) {
            if (ziox != null) {
                ziox.setCinematicPose(ZioxEntity.POSE_GUARD);
                ziox.refreshPositionAndAngles(this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ + 11.5D, 180.0F, 0.0F);
                ziox.setBodyYaw(180.0F);
                ziox.setHeadYaw(180.0F);
            }
            broadcastIntroLine(server, 4, this.getZioxActorId(), "Ziox",
                    "Pérame tantito cabrón, ya encerraste a mi hermano en el vacío una vez, no te vas a pasar de lanza así nomás con ellos.");
        } else if (t == 525) {
            broadcastIntroLine(server, 5, this.getZioxActorId(), "Ziox",
                    "¡No se queden parados, MoMos! ¡Yo le rompo el escudo primero— prepárense para partirle la madre entre todos!");
        } else if (t == 625) {
            if (ziox != null) {
                ziox.setCinematicPose(ZioxEntity.POSE_CHARGE);
            }
            world.playSound(null, this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ + 11.0D,
                    SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.5F, 0.85F);
        } else if (t == 635) {
            this.teleport(world, this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ + 2.0D, Set.of(), 0.0F, 0.0F, false);
            this.setBodyYaw(0.0F);
            this.setHeadYaw(0.0F);
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 1.8F, 1.2F);
            spawnGlitchBurst(world, this.getX(), this.getY() + 1.1D, this.getZ(), 20);
        } else if (t == 670) {
            spawnCosmeticBolt(world, this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ + 5.2D);
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 1.0D, this.arenaCenterZ + 5.2D,
                    SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.HOSTILE, 2.0F, 0.78F);
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 1.0D, this.arenaCenterZ + 5.2D,
                    SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.HOSTILE, 1.9F, 0.90F);
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 1.0D, this.arenaCenterZ + 5.2D,
                    ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 2.1F, 0.68F);
            world.spawnParticles(CRIMSON_SLASH_DUST, this.arenaCenterX, this.arenaBaseY + 1.35D, this.arenaCenterZ + 5.2D,
                    26, 0.9D, 0.9D, 0.9D, 0.05D);
            world.spawnParticles(PURPLE_GLITCH_DUST, this.arenaCenterX, this.arenaBaseY + 1.35D, this.arenaCenterZ + 5.2D,
                    20, 0.8D, 0.8D, 0.8D, 0.05D);
        } else if (t == 682) {
            broadcastIntroLine(server, 6, this.getId(), "Anti Lon Terry",
                    "Tú siempre de metiche, carnal. Qué sarra ver que ni muriendo entiendes quién manda aquí.");
        } else if (t == 694) {
            if (ziox != null) {
                ziox.setCinematicPose(ZioxEntity.POSE_KNEEL);
            }
        } else if (t == 745) {
            broadcastIntroLine(server, 7, this.getZioxActorId(), "Ziox",
                    "Agh... perdón cabrones... este pinche corte sí me caló hasta el hueso... no alcancé a bajarle el núcleo.");
        } else if (t == 830) {
            broadcastIntroLine(server, 8, this.getZioxActorId(), "Ziox",
                    "Díganle a Pibble... a Valii y a Roque... que cumplieron. Recuperen las piezas, salven a mi hermano... y quédense con Reynosa...");
        } else if (t == 915) {
            if (ziox != null) {
                ziox.setCinematicPose(ZioxEntity.POSE_FALL);
            }
            this.teleport(world, this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ, Set.of(), 0.0F, 0.0F, false);
            this.setBodyYaw(0.0F);
            this.setHeadYaw(0.0F);
        } else if (t == 965) {
            StoryNpcManager.handleZioxZonaAntiSacrifice(world, ziox, this);
        } else if (t == 1040) {
            world.playSound(null, this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ,
                    SoundEvents.ENTITY_WITHER_AMBIENT, SoundCategory.HOSTILE, 1.9F, 0.68F);
        } else if (t == 1055) {
            broadcastIntroLine(server, 9, this.getId(), "Anti Lon Terry",
                    "Qué pinche escena tan patética... Ahora sí se quedan encerrados conmigo aquí en Zona Anti. ¡Que empiece su funeral!");
        } else if (t == 1070) {
            triggerArenaGlitchWave(world, true);
            spawnGlitchBurst(world, this.arenaCenterX, this.arenaBaseY + 1.4D, this.arenaCenterZ, 28);
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 1.4D, this.arenaCenterZ,
                    ModSounds.ANTI_GLITCH_WAVE, SoundCategory.HOSTILE, 1.8F, 0.90F);
        } else if (t == 1145 && server != null) {
            List<StoryDialogueRegistry.StoredLine> stored = StoryDialogueRegistry.getLines("scene:zona_anti_intro");
            if (stored.size() > 10) {
                LivingEntity churrumais = StoryNpcManager.findNpcByKey(server, "churrumais");
                int fallbackId = churrumais != null ? churrumais.getId() : this.getId();
                broadcastIntroLine(server, 10, fallbackId, "Churrumais", "lo dijo lo dijo");
                if (churrumais != null) {
                    world.playSound(null, churrumais.getX(), churrumais.getY(), churrumais.getZ(),
                            SoundEvents.ENTITY_WOLF_AMBIENT, SoundCategory.NEUTRAL, 0.95F, 1.15F);
                }
            }
        }

        // Coreografía de posición para Ziox durante carga, retroceso e hincado
        if (ziox != null) {
            if (t >= 625 && t <= 668) {
                double u = MathHelper.clamp((t - 625) / 43.0D, 0.0D, 1.0D);
                double zz = MathHelper.lerp(u, this.arenaCenterZ + 11.5D, this.arenaCenterZ + 4.2D);
                ziox.refreshPositionAndAngles(this.arenaCenterX, this.arenaBaseY, zz, 180.0F, 0.0F);
                ziox.setBodyYaw(180.0F);
                ziox.setHeadYaw(180.0F);
                if (t % 3 == 0) {
                    world.spawnParticles(ParticleTypes.END_ROD, ziox.getX(), ziox.getY() + 0.9D, zz, 2, 0.2D, 0.3D, 0.2D, 0.02D);
                    world.spawnParticles(ParticleTypes.FLAME, ziox.getX(), ziox.getY() + 0.5D, zz, 2, 0.18D, 0.2D, 0.18D, 0.01D);
                }
            } else if (t >= 671 && t <= 694) {
                double u = MathHelper.clamp((t - 671) / 23.0D, 0.0D, 1.0D);
                double zz = MathHelper.lerp(u, this.arenaCenterZ + 4.2D, this.arenaCenterZ + 7.2D);
                ziox.refreshPositionAndAngles(this.arenaCenterX, this.arenaBaseY, zz, 180.0F, 0.0F);
                ziox.setBodyYaw(180.0F);
                ziox.setHeadYaw(180.0F);
            } else if (t > 694 && t < 965) {
                ziox.refreshPositionAndAngles(this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ + 7.2D, 180.0F, 0.0F);
                ziox.setBodyYaw(180.0F);
                ziox.setHeadYaw(180.0F);
                if (t % 8 == 0) {
                    world.spawnParticles(GOLD_REYNOSA_DUST, ziox.getX(), ziox.getY() + 0.7D, ziox.getZ(), 2, 0.3D, 0.3D, 0.3D, 0.01D);
                    world.spawnParticles(CRIMSON_SLASH_DUST, ziox.getX(), ziox.getY() + 0.5D, ziox.getZ(), 2, 0.25D, 0.25D, 0.25D, 0.01D);
                }
            }
        }

        if (t >= 1040 && t < ZONA_ANTI_INTRO_DURATION_TICKS) {
            double floatProgress = MathHelper.clamp((t - 1040) / 48.0D, 0.0D, 1.0D);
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
        } else if (t == 18 && server != null) {
            StoryDialogueManager.broadcastLineGroup(
                    server,
                    "Anti Lon Terry",
                    this.getId(),
                    phase1
                            ? "Nambe, ni se emocionen tan rápido. Con ese rasguño ni me hacen cosquillas, aguántense el código roto..."
                            : "Ps ya aguantaron más de lo que pensé, pero ni entre todos me tumban la señal todavía...",
                    false
            );
        } else if (t == 130) {
            this.setNoGravity(true);
            world.playSound(null, this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ,
                    SoundEvents.ENTITY_WITHER_AMBIENT, SoundCategory.HOSTILE, 1.8F, 0.65F);
        } else if (t == 165 && server != null) {
            StoryDialogueManager.broadcastLineGroup(
                    server,
                    "Anti Lon Terry",
                    this.getId(),
                    phase1
                            ? "Primero límpiense a los clones Anti de los antiguos portadores si de verdad se sienten tan vrgs."
                            : "Todavía faltan otros dos clones, a ver si siguen tan vrgs cuando se les avienten juntos.",
                    false
            );
        }

        if (t > 1 && t < 130 && t % 8 == 0) {
            world.spawnParticles(PURPLE_GLITCH_DUST, this.arenaCenterX, this.arenaBaseY + 1.0D, this.arenaCenterZ,
                    6, 0.7D, 0.6D, 0.7D, 0.03D);
        }

        if (t >= 130 && t < 315) {
            double u = MathHelper.clamp((t - 130) / 60.0D, 0.0D, 1.0D);
            double lift = this.arenaBaseY + u * 2.8D;
            this.refreshPositionAndAngles(this.arenaCenterX, lift, this.arenaCenterZ, 0.0F, 0.0F);
        }

        if (t == 190 || t == 215 || t == 240 || t == 265 || t == 290) {
            double angle = ((t - 190) / 25.0D) * (Math.PI * 0.5D) + (phase1 ? 0.4D : 1.1D);
            double rx = this.arenaCenterX + Math.cos(angle) * 14.0D;
            double rz = this.arenaCenterZ + Math.sin(angle) * 14.0D;
            spawnCosmeticBolt(world, rx, this.arenaBaseY, rz);
            spawnGlitchBurst(world, rx, this.arenaBaseY + 1.2D, rz, 18);
        }

        if (t == 315) {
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
        if (t == 1 || t == 18 || t == 34) {
            double ang = t * 0.35D;
            spawnCosmeticBolt(world, this.arenaCenterX + Math.cos(ang) * 9.0D, this.arenaBaseY, this.arenaCenterZ + Math.sin(ang) * 9.0D);
        }
        if (t <= 55) {
            double p = t / 55.0D;
            double y = this.arenaBaseY + 14.0D * (1.0D - p * p);
            double s = MathHelper.lerp(p, PHASE_1_SCALE, PHASE_2_SCALE);
            this.setAttributeScale(s);
            this.refreshPositionAndAngles(this.arenaCenterX, y, this.arenaCenterZ, 0.0F, 0.0F);
            if (t % 5 == 0) {
                spawnGlitchBurst(world, this.arenaCenterX, y + 1.0D, this.arenaCenterZ, 8);
            }
        }
        if (t == 28 && server != null) {
            StoryDialogueManager.broadcastLineGroup(
                    server,
                    "Anti Lon Terry",
                    this.getId(),
                    "Ya estuvo bueno de calentar weyes... ahora sí se vienen los madrazos de verdad.",
                    false
            );
        }
        if (t == 55) {
            this.setNoGravity(false);
            this.setAttributeScale(PHASE_2_SCALE);
            this.refreshPositionAndAngles(this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ, 0.0F, 0.0F);
            spawnCosmeticBolt(world, this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ);
            world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER,
                    this.arenaCenterX, this.arenaBaseY + 1.5D, this.arenaCenterZ, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            world.playSound(null, this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ,
                    ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 2.2F, 0.68F);
            triggerArenaGlitchWave(world, true);
        }
        if (t >= PHASE2_RETURN_DURATION_TICKS) {
            this.setAttributeScale(PHASE_2_SCALE);
            finishCinematicAndResume(world);
        }
    }

    private void tickPhase3AscensionCinematic(ServerWorld world, int t) {
        MinecraftServer server = world.getServer();
        if (t < 275) {
            double u = MathHelper.clamp(t / 275.0D, 0.0D, 1.0D);
            double y = this.arenaBaseY + 1.5D + u * 5.2D;
            this.refreshPositionAndAngles(this.arenaCenterX, y, this.arenaCenterZ, 0.0F, 0.0F);
        }
        if (t == 25 && server != null) {
            StoryDialogueManager.broadcastLineGroup(
                    server,
                    "Anti Lon Terry",
                    this.getId(),
                    "Ya junté los seis. Cinco piezas robadas más mi Token Pirata...",
                    false
            );
        } else if (t == 180) {
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 6.0D, this.arenaCenterZ,
                    SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.HOSTILE, 2.0F, 0.78F);
        } else if (t == 220 && server != null) {
            StoryDialogueManager.broadcastLineGroup(
                    server,
                    "Anti Lon Terry",
                    this.getId(),
                    "Ahora sí vénganse de a uno o todos juntos, porque de aquí salgo como el único TOP 1 de Reynosa Tamaulipas.",
                    false
            );
        } else if (t == 275) {
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 7.0D, this.arenaCenterZ,
                    SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.HOSTILE, 2.0F, 0.72F);
        } else if (t == 360) {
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
        } else if (t == 395 || t == 440 || t == 485 || t == 525) {
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 6.0D, this.arenaCenterZ,
                    SoundEvents.ENTITY_IRON_GOLEM_STEP, SoundCategory.HOSTILE, 2.2F, 0.52F);
        }

        if (t >= 225) {
            this.dataTracker.set(PHASE3_TICKS, t - 224);
        }
        if (t >= 360 && t % 10 == 0) {
            this.broadcastPhase3Presence(world);
        }
        if (t % 8 == 0 && t < 360) {
            spawnGlitchBurst(world, this.arenaCenterX, this.arenaBaseY + 6.0D, this.arenaCenterZ, 12);
        }

        if (t >= PHASE3_ASCENSION_DURATION_TICKS) {
            finishCinematicAndResume(world);
            this.setNoGravity(true);
            this.broadcastPhase3Presence(world);
        }
    }

    private void tickFinalDefeatCinematic(ServerWorld world, int t) {
        MinecraftServer server = world.getServer();
        if (t == 18 && server != null) {
            StoryDialogueManager.broadcastLineGroup(
                    server,
                    "Anti Lon Terry",
                    this.getId(),
                    "No mamen... cómo vergas me tumbaron... mi señal... el Token... se está borrando todo...",
                    false
            );
        }
        if (t < 135 && this.getPhase3Side() >= 0 && t % 10 == 1) {
            this.broadcastPhase3Presence(world);
        }
        if (t < 135 && t % 14 == 4 && this.getPhase3Side() >= 0) {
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
        if (t == 135) {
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
        if (t > 135 && t < 340 && t % 6 == 0) {
            spawnGlitchBurst(world, this.arenaCenterX, this.arenaBaseY + 1.4D, this.arenaCenterZ, 14);
        }
        if (t == 260) {
            for (ServerPlayerEntity p : world.getPlayers(sp ->
                    sp.squaredDistanceTo(this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ) <= 165.0D * 165.0D)) {
                p.sendMessage(Text.literal("✦ Ziox... finalmente cerramos el Efecto Terry ✦").formatted(Formatting.GOLD), true);
            }
        }
        if (t == 340) {
            this.setNoGravity(true);
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 2.0D, this.arenaCenterZ,
                    SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.HOSTILE, 2.0F, 0.55F);
        }
        if (t >= 340 && t < FINAL_DEFEAT_DISINTEGRATE_TICK) {
            double u = (t - 340) / (double) (FINAL_DEFEAT_DISINTEGRATE_TICK - 340);
            this.refreshPositionAndAngles(this.arenaCenterX, this.arenaBaseY + u * 3.6D, this.arenaCenterZ, 0.0F, 0.0F);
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
        clearUniqueHazards();
        this.activeShockwaveRings.clear();
        this.phantomSpotPositions.clear();
        this.phantomAmbushInterrupted = false;
        Arrays.fill(this.meteorLocked, false);
        this.laserLastHitByPlayer.clear();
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
        applyAttributeBase(EntityAttributes.MOVEMENT_SPEED, 0.355D);
        applyAttributeBase(EntityAttributes.ATTACK_DAMAGE, 21.0D);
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
        if (entity == null || this.activeGrabs.isEmpty()) {
            return false;
        }
        UUID id = entity.getUuid();
        for (ActiveGrab g : this.activeGrabs) {
            if (g.outcome == AntiColossalAttackPayload.GRAB_OUTCOME_HOLDING && id.equals(g.playerUuid)) {
                return true;
            }
        }
        return false;
    }

    public static void handlePlayerGrabTap(ServerPlayerEntity player, int bossId) {
        if (player == null || !player.isAlive() || player.isSpectator()) {
            return;
        }
        if (bossId < 0 || pruebano1.modid.world.AntiGlitchOverworldAttackManager.isPlayerGrabbed(player.getUuid())) {
            pruebano1.modid.world.AntiGlitchOverworldAttackManager.handleGrabTap(player, bossId);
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
        if (!ACTIVE_GRAB_BY_PLAYER.containsKey(player.getUuid())
                && !pruebano1.modid.world.AntiGlitchOverworldAttackManager.isPlayerGrabbed(player.getUuid())
                && player.hasNoGravity()) {
            player.setNoGravity(false);
            player.fallDistance = 0.0F;
        }
    }

    public static boolean isPlayerCurrentlyGrabbed(@Nullable ServerPlayerEntity player) {
        return player != null && ACTIVE_GRAB_BY_PLAYER.containsKey(player.getUuid());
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
            boss.releaseSingleGrab(sw, player.getUuid(), true);
        }
    }

    public static void clearServerCaches() {
        ACTIVE_GRAB_BY_PLAYER.clear();
    }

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

        // Solo reanudar cuando NO hay cinemática en curso: antes esto abortaba la cinemática de derrota
        // de Fase 1/2 al tick siguiente, saltándose la oleada de clones Anti y el descanso.
        boolean noScene = this.getCinematicScene() == SCENE_NONE;
        if (noScene && this.awaitingPhase2Cinematic && !this.isDungeonSuspended()
                && !AntiLonTerryDungeonManager.shouldBossStayAbsent(world)) {
            this.awaitingPhase2Cinematic = false;
            this.startCinematic(world, SCENE_PHASE2_RETURN);
            return;
        }
        if (noScene && this.awaitingPhase3Cinematic && !this.isDungeonSuspended()
                && !AntiLonTerryDungeonManager.shouldBossStayAbsent(world)) {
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
            double scalingRange = (this.getPhase() >= 3) ? 115.0D : ARENA_RANGE;
            this.scaledExtraPlayers = BossScalingHelper.updateBossScaling(world, this, scalingRange);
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
        tickUniqueHazards(world);
        tickSlamWave(world);
        tickShockwaveRings(world);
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
            int curSpec = this.dataTracker.get(ACTIVE_SPECIAL);
            if (curSpec != SPECIAL_NONE) {
                if (curSpec == SPECIAL_CHROMATIC_LASER_SWEEP) {
                    broadcastClearSpecial(world);
                }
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
            if (this.dungeonControlled && AntiLonTerryDungeonManager.isInBossPhase2Stage(world)) {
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

        applyAttributeBase(EntityAttributes.MOVEMENT_SPEED, 0.355D);
        applyAttributeBase(EntityAttributes.ATTACK_DAMAGE, 21.0D);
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
        this.dataTracker.set(CINEMATIC_ANCHOR, BlockPos.ofFloored(this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ));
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
                Text.literal("#1 Reynosa Tamaulipas: ").formatted(Formatting.GOLD, Formatting.BOLD)
                        .append(Text.literal("Anti Lon Terry creció al tamaño colosal fuera de la explanada. Solo le puedes pegar a distancia.")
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
                case SPECIAL_VOID_VORTEX_SLASH -> this.triggerAnim("actionController", "void_spin_slash");
                case SPECIAL_PHANTOM_CLONE_AMBUSH -> this.triggerAnim("actionController", "phantom_summon");
                case SPECIAL_CHROMATIC_LASER_SWEEP -> this.triggerAnim("actionController", "chromatic_beam_cast");
                case SPECIAL_REYNOSA_METEOR_RINGS -> this.triggerAnim("actionController", "sky_judgment");
                case SPECIAL_CORRUPT_GAZE -> this.triggerAnim("actionController", "chromatic_beam_cast");
                case SPECIAL_DATA_TETHER -> this.triggerAnim("actionController", "phantom_summon");
                case SPECIAL_DATA_VIRUS -> this.triggerAnim("actionController", "glitch_barrage");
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
            case SPECIAL_VOID_VORTEX_SLASH -> runVoidVortexSlash(world);
            case SPECIAL_PHANTOM_CLONE_AMBUSH -> runPhantomCloneAmbush(world);
            case SPECIAL_CHROMATIC_LASER_SWEEP -> runChromaticLaserSweep(world, target);
            case SPECIAL_REYNOSA_METEOR_RINGS -> runReynosaMeteorRings(world);
            case SPECIAL_CORRUPT_GAZE -> runCorruptGaze(world);
            case SPECIAL_DATA_TETHER -> runDataTether(world);
            case SPECIAL_DATA_VIRUS -> runDataVirus(world);
            default -> endSpecial();
        }
    }

    private int pickNextSpecial(ServerWorld world, LivingEntity target) {
        int phase = this.getPhase();
        double distSq = this.squaredDistanceTo(target);
        boolean hasFreeGrabState = this.activeGrabs.isEmpty();

        if (phase >= 3) {
            List<Integer> p3Pool = new ArrayList<>();
            p3Pool.add(SPECIAL_GLITCH_BARRAGE);
            p3Pool.add(SPECIAL_ERROR_PILLARS);
            if (hasFreeGrabState) {
                p3Pool.add(SPECIAL_CHROMATIC_LASER_SWEEP);
                p3Pool.add(SPECIAL_CHROMATIC_LASER_SWEEP);
            }
            p3Pool.add(SPECIAL_REYNOSA_METEOR_RINGS);
            p3Pool.add(SPECIAL_REYNOSA_METEOR_RINGS);
            if (this.colossalCrushCooldown <= 0 && hasFreeGrabState) {
                p3Pool.add(SPECIAL_COLOSSAL_CRUSH);
                p3Pool.add(SPECIAL_COLOSSAL_CRUSH);
            }
            if (this.handGrabCooldown <= 0 && hasFreeGrabState && !findValidGrabCandidates(world).isEmpty()) {
                p3Pool.add(SPECIAL_HAND_GRAB);
                p3Pool.add(SPECIAL_HAND_GRAB);
            }
            p3Pool.removeIf(id -> id == this.lastSpecialUsed);
            addUniqueMechanicsToPool(world, p3Pool, 3);
            if (p3Pool.isEmpty()) {
                return SPECIAL_GLITCH_BARRAGE;
            }
            return p3Pool.get(this.random.nextInt(p3Pool.size()));
        }

        List<Integer> pool = new ArrayList<>();
        pool.add(SPECIAL_BLINK_STRIKE);
        pool.add(SPECIAL_GLITCH_BARRAGE);
        pool.add(SPECIAL_VOID_VORTEX_SLASH);
        pool.add(SPECIAL_PHANTOM_CLONE_AMBUSH);
        if (phase >= 2) {
            pool.add(SPECIAL_GIANT_SLAM);
            pool.add(SPECIAL_ERROR_PILLARS);
            if (hasFreeGrabState) {
                pool.add(SPECIAL_CHROMATIC_LASER_SWEEP);
            }
            pool.add(SPECIAL_REYNOSA_METEOR_RINGS);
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
        pool.removeIf(id -> id == this.lastSpecialUsed);
        addUniqueMechanicsToPool(world, pool, phase);
        if (pool.isEmpty()) {
            return SPECIAL_BLINK_STRIKE;
        }
        return pool.get(this.random.nextInt(pool.size()));
    }

    // Mecánicas únicas: Mirada Corrupta, Enlace de Datos y Virus de Datos

    private static final int GAZE_CHARGE_TICKS = 50;
    private static final int TETHER_DURATION_TICKS = 160;
    private static final double TETHER_MAX_DIST = 7.0D;
    private static final int VIRUS_DURATION_TICKS = 170;

    /** Enlace entre dos jugadores (b == null: enlazado a un ancla fija). */
    private static final class DataTether {
        final UUID a;
        @Nullable final UUID b;
        final Vec3d anchor;
        int ticksLeft;

        DataTether(UUID a, @Nullable UUID b, Vec3d anchor, int ticksLeft) {
            this.a = a;
            this.b = b;
            this.anchor = anchor;
            this.ticksLeft = ticksLeft;
        }
    }

    private final List<DataTether> activeTethers = new ArrayList<>();
    @Nullable private UUID virusCarrier = null;
    @Nullable private Vec3d virusPad = null;
    private int virusTicksLeft = 0;
    private int dataTetherCooldown = 0;
    private int dataVirusCooldown = 0;
    private int corruptGazeCooldown = 0;
    private boolean lastHadMechanicHud = false;

    private boolean hasAnyMechanicHudActive() {
        boolean gazeActive = this.dataTracker.get(ACTIVE_SPECIAL) == SPECIAL_CORRUPT_GAZE
                && this.specialTicks > 0
                && this.specialTicks <= GAZE_CHARGE_TICKS;
        boolean virusActive = this.virusCarrier != null && this.virusPad != null && this.virusTicksLeft > 0;
        return gazeActive || !this.activeTethers.isEmpty() || virusActive;
    }

    private AntiColossalAttackPayload.MechanicHudState buildMechanicHudFor(ServerWorld world, ServerPlayerEntity player) {
        int gazeLeft = 0;
        int gazeTotal = GAZE_CHARGE_TICKS;
        if (this.dataTracker.get(ACTIVE_SPECIAL) == SPECIAL_CORRUPT_GAZE
                && this.specialTicks > 0
                && this.specialTicks <= GAZE_CHARGE_TICKS) {
            gazeLeft = Math.max(1, GAZE_CHARGE_TICKS - this.specialTicks + 1);
        }

        boolean tetherActive = false;
        int tetherTicksLeft = 0;
        float tetherDistance = 0.0F;
        MinecraftServer server = world.getServer();
        UUID pid = player.getUuid();
        for (DataTether t : this.activeTethers) {
            if (pid.equals(t.a) || pid.equals(t.b)) {
                ServerPlayerEntity a = server != null ? server.getPlayerManager().getPlayer(t.a) : null;
                ServerPlayerEntity b = (server != null && t.b != null) ? server.getPlayerManager().getPlayer(t.b) : null;
                if (a != null && a.isAlive() && a.getServerWorld() == world
                        && (t.b == null || (b != null && b.isAlive() && b.getServerWorld() == world))) {
                    Vec3d pa = a.getPos().add(0.0D, 1.0D, 0.0D);
                    Vec3d pb = b != null ? b.getPos().add(0.0D, 1.0D, 0.0D) : t.anchor.add(0.0D, 1.0D, 0.0D);
                    tetherActive = true;
                    tetherTicksLeft = Math.max(0, t.ticksLeft);
                    tetherDistance = (float) pa.distanceTo(pb);
                    break;
                }
            }
        }

        boolean virusActive = this.virusCarrier != null && this.virusPad != null && this.virusTicksLeft > 0;
        boolean virusIsCarrier = virusActive && pid.equals(this.virusCarrier);
        double padX = virusActive ? this.virusPad.x : 0.0D;
        double padY = virusActive ? this.virusPad.y : 0.0D;
        double padZ = virusActive ? this.virusPad.z : 0.0D;

        return new AntiColossalAttackPayload.MechanicHudState(
                gazeLeft, gazeTotal,
                tetherActive, tetherTicksLeft, tetherDistance, (float) TETHER_MAX_DIST,
                virusActive, virusIsCarrier, Math.max(0, this.virusTicksLeft),
                padX, padY, padZ
        );
    }

    private void broadcastMechanicHudIfNeeded(ServerWorld world) {
        boolean active = hasAnyMechanicHudActive();
        int special = this.dataTracker.get(ACTIVE_SPECIAL);
        boolean dedicatedColossalMode = !this.activeGrabs.isEmpty()
                || this.getPhase() >= 3
                || special == SPECIAL_COLOSSAL_CRUSH
                || special == SPECIAL_CHROMATIC_LASER_SWEEP;
        if (active) {
            this.lastHadMechanicHud = true;
            if (!dedicatedColossalMode) {
                broadcastColossalState(world, AntiColossalAttackPayload.MODE_MECHANIC_HUD, this.age, 1);
            }
        } else if (this.lastHadMechanicHud) {
            this.lastHadMechanicHud = false;
            if (!dedicatedColossalMode) {
                broadcastClearSpecial(world);
            }
        }
    }

    private void clearUniqueHazards() {
        this.activeTethers.clear();
        this.virusCarrier = null;
        this.virusPad = null;
        this.virusTicksLeft = 0;
    }

    private List<ServerPlayerEntity> uniqueMechanicTargets(ServerWorld world) {
        return world.getPlayers(p -> BossScalingHelper.isValidCombatPlayer(p)
                && !this.isGrabbedPlayer(p)
                && p.squaredDistanceTo(this) <= ARENA_RANGE * ARENA_RANGE);
    }

    private void addUniqueMechanicsToPool(ServerWorld world, List<Integer> pool, int phase) {
        if (this.corruptGazeCooldown <= 0 && this.lastSpecialUsed != SPECIAL_CORRUPT_GAZE) {
            pool.add(SPECIAL_CORRUPT_GAZE);
        }
        if (phase >= 2 && this.dataTetherCooldown <= 0 && this.activeTethers.isEmpty()
                && this.lastSpecialUsed != SPECIAL_DATA_TETHER && !uniqueMechanicTargets(world).isEmpty()) {
            pool.add(SPECIAL_DATA_TETHER);
        }
        if (phase >= 2 && this.dataVirusCooldown <= 0 && this.virusCarrier == null
                && this.lastSpecialUsed != SPECIAL_DATA_VIRUS && !uniqueMechanicTargets(world).isEmpty()) {
            pool.add(SPECIAL_DATA_VIRUS);
        }
    }

    private float uniqueDamage(float base) {
        return base * BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
    }

    /** Mirada Corrupta: aviso, carga de 2.5 s y castigo a quien tenga la vista puesta en el jefe. */
    private void runCorruptGaze(ServerWorld world) {
        Vec3d eye = new Vec3d(this.getX(), this.getEyeY(), this.getZ());
        if (this.specialTicks == 1) {
            for (ServerPlayerEntity p : uniqueMechanicTargets(world)) {
                p.sendMessage(Text.literal("Mirada Corrupta: dale la espalda a Anti Lon Terry")
                        .formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD), true);
            }
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, SoundCategory.HOSTILE, 1.6F, 0.6F);
            broadcastMechanicHudIfNeeded(world);
        }
        if (this.specialTicks < GAZE_CHARGE_TICKS) {
            if (this.specialTicks % 3 == 0) {
                double r = 1.0D + (this.specialTicks / (double) GAZE_CHARGE_TICKS) * 2.5D;
                for (int i = 0; i < 10; i++) {
                    double a = (Math.PI * 2.0D * i / 10.0D) + this.specialTicks * 0.2D;
                    world.spawnParticles(i % 2 == 0 ? CYAN_GLITCH_DUST : CRIMSON_SLASH_DUST,
                            eye.x + Math.cos(a) * r, eye.y, eye.z + Math.sin(a) * r, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
            }
            if (this.specialTicks % 10 == 0) {
                world.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.BLOCK_BEACON_AMBIENT, SoundCategory.HOSTILE, 1.4F,
                        0.8F + this.specialTicks / (float) GAZE_CHARGE_TICKS);
            }
            return;
        }
        if (this.specialTicks == GAZE_CHARGE_TICKS) {
            float dmg = uniqueDamage(this.getPhase() >= 3 ? 25.0F : 21.0F);
            for (ServerPlayerEntity p : uniqueMechanicTargets(world)) {
                Vec3d toBoss = eye.subtract(p.getEyePos());
                if (toBoss.lengthSquared() < 0.01D) {
                    continue;
                }
                double dot = p.getRotationVec(1.0F).dotProduct(toBoss.normalize());
                if (dot > 0.45D) {
                    p.damage(world, world.getDamageSources().indirectMagic(this, this), dmg);
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 70, 0, false, true, true));
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 2, false, true, true));
                    world.spawnParticles(CRIMSON_SLASH_DUST, p.getX(), p.getEyeY(), p.getZ(), 20, 0.3D, 0.3D, 0.3D, 0.02D);
                    p.sendMessage(Text.literal("Te atrapó la Mirada Corrupta").formatted(Formatting.DARK_RED), true);
                } else {
                    p.sendMessage(Text.literal("Esquivaste la Mirada Corrupta").formatted(Formatting.AQUA), true);
                }
            }
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 2.0F, 0.6F);
            spawnGlitchBurst(world, eye.x, eye.y, eye.z, 40);
            triggerGlitchBurst(world, GLITCH_TYPE_CORRUPTED_INVERT);
        }
        if (this.specialTicks >= GAZE_CHARGE_TICKS + 8) {
            this.corruptGazeCooldown = 420;
            endSpecial();
            this.specialCooldown = baseSpecialCooldown();
        }
    }

    /** Enlace de Datos: une a dos jugadores al azar (o a uno con un ancla si va solo). */
    private void runDataTether(ServerWorld world) {
        if (this.specialTicks == 8) {
            List<ServerPlayerEntity> targets = new ArrayList<>(uniqueMechanicTargets(world));
            java.util.Collections.shuffle(targets, new java.util.Random(this.random.nextLong()));
            if (targets.size() >= 2) {
                ServerPlayerEntity a = targets.get(0);
                ServerPlayerEntity b = targets.get(1);
                this.activeTethers.add(new DataTether(a.getUuid(), b.getUuid(), Vec3d.ZERO, TETHER_DURATION_TICKS));
                Text msg = Text.literal("Enlace de Datos: no te alejes más de 7 bloques de tu compañero")
                        .formatted(Formatting.AQUA, Formatting.BOLD);
                a.sendMessage(msg, true);
                b.sendMessage(msg, true);
            } else if (targets.size() == 1) {
                ServerPlayerEntity a = targets.get(0);
                this.activeTethers.add(new DataTether(a.getUuid(), null, a.getPos(), TETHER_DURATION_TICKS));
                a.sendMessage(Text.literal("Enlace de Datos: quédate cerca del nodo glitch (7 bloques)")
                        .formatted(Formatting.AQUA, Formatting.BOLD), true);
            }
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE, SoundCategory.HOSTILE, 1.5F, 0.7F);
            broadcastMechanicHudIfNeeded(world);
        }
        if (this.specialTicks >= 18) {
            this.dataTetherCooldown = 460;
            endSpecial();
            this.specialCooldown = baseSpecialCooldown();
        }
    }

    /** Virus de Datos: marca a un portador y genera un Puerto de Descarga a donde debe llevarlo. */
    private void runDataVirus(ServerWorld world) {
        if (this.specialTicks == 8) {
            List<ServerPlayerEntity> targets = uniqueMechanicTargets(world);
            if (!targets.isEmpty()) {
                ServerPlayerEntity carrier = targets.get(this.random.nextInt(targets.size()));
                resolveArenaCenterForSpecial(world);
                double half = Math.max(6.0D, this.arenaHalfSpan - 3.0D);
                Vec3d pad = null;
                for (int i = 0; i < 12 && pad == null; i++) {
                    double ang = this.random.nextDouble() * Math.PI * 2.0D;
                    double dist = 11.0D + this.random.nextDouble() * 6.0D;
                    double px = MathHelper.clamp(carrier.getX() + Math.cos(ang) * dist, this.arenaCenterX - half, this.arenaCenterX + half);
                    double pz = MathHelper.clamp(carrier.getZ() + Math.sin(ang) * dist, this.arenaCenterZ - half, this.arenaCenterZ + half);
                    if (Math.hypot(px - carrier.getX(), pz - carrier.getZ()) >= 8.0D) {
                        pad = new Vec3d(px, resolveSurfaceY(world, px, carrier.getY(), pz), pz);
                    }
                }
                if (pad == null) {
                    pad = new Vec3d(this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ);
                }
                this.virusCarrier = carrier.getUuid();
                this.virusPad = pad;
                this.virusTicksLeft = VIRUS_DURATION_TICKS;
                carrier.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, VIRUS_DURATION_TICKS, 0, false, false, true));
                for (ServerPlayerEntity p : targets) {
                    p.sendMessage(Text.literal(p == carrier
                                    ? "Cargas el Virus de Datos: llévalo al Puerto de Descarga dorado"
                                    : carrier.getName().getString() + " carga el Virus de Datos: aléjense de él")
                            .formatted(Formatting.GOLD, Formatting.BOLD), true);
                }
                world.playSound(null, carrier.getX(), carrier.getY(), carrier.getZ(),
                        SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.HOSTILE, 2.0F, 1.2F);
                broadcastMechanicHudIfNeeded(world);
            }
        }
        if (this.specialTicks >= 18) {
            this.dataVirusCooldown = 520;
            endSpecial();
            this.specialCooldown = baseSpecialCooldown();
        }
    }

    private void tickUniqueHazards(ServerWorld world) {
        if (this.corruptGazeCooldown > 0) {
            this.corruptGazeCooldown--;
        }
        if (this.dataTetherCooldown > 0) {
            this.dataTetherCooldown--;
        }
        if (this.dataVirusCooldown > 0) {
            this.dataVirusCooldown--;
        }
        tickDataTethers(world);
        tickDataVirus(world);
        if (this.age % 4 == 0 || (this.lastHadMechanicHud && !hasAnyMechanicHudActive())) {
            broadcastMechanicHudIfNeeded(world);
        }
    }

    private void tickDataTethers(ServerWorld world) {
        if (this.activeTethers.isEmpty()) {
            return;
        }
        MinecraftServer server = world.getServer();
        java.util.Iterator<DataTether> it = this.activeTethers.iterator();
        while (it.hasNext()) {
            DataTether t = it.next();
            t.ticksLeft--;
            ServerPlayerEntity a = server.getPlayerManager().getPlayer(t.a);
            ServerPlayerEntity b = t.b != null ? server.getPlayerManager().getPlayer(t.b) : null;
            if (a == null || !a.isAlive() || a.getServerWorld() != world || (t.b != null && (b == null || !b.isAlive() || b.getServerWorld() != world))) {
                it.remove();
                continue;
            }
            Vec3d pa = a.getPos().add(0.0D, 1.0D, 0.0D);
            Vec3d pb = b != null ? b.getPos().add(0.0D, 1.0D, 0.0D) : t.anchor.add(0.0D, 1.0D, 0.0D);
            double dist = pa.distanceTo(pb);

            if (t.ticksLeft % 2 == 0) {
                int steps = Math.max(4, (int) (dist * 1.5D));
                boolean strained = dist > TETHER_MAX_DIST * 0.72D;
                for (int i = 0; i <= steps; i += 2) {
                    Vec3d p = pa.lerp(pb, i / (double) steps);
                    world.spawnParticles(strained ? CRIMSON_SLASH_DUST : CYAN_GLITCH_DUST, p.x, p.y, p.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
                }
            }
            if (t.ticksLeft % 20 == 0 && t.ticksLeft > 0) {
                Text bar = Text.literal(String.format("Enlace de Datos %ds · Distancia %.1f / %.0f",
                        t.ticksLeft / 20, dist, TETHER_MAX_DIST)).formatted(dist > TETHER_MAX_DIST * 0.75D ? Formatting.RED : Formatting.AQUA);
                a.sendMessage(bar, true);
                if (b != null) {
                    b.sendMessage(bar, true);
                }
            }

            if (dist > TETHER_MAX_DIST) {
                float dmg = uniqueDamage(this.getPhase() >= 3 ? 23.0F : 19.0F);
                for (ServerPlayerEntity victim : b != null ? List.of(a, b) : List.of(a)) {
                    victim.damage(world, world.getDamageSources().indirectMagic(this, this), dmg);
                    victim.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 25, 1, false, true, true));
                    victim.sendMessage(Text.literal("El Enlace de Datos se reventó").formatted(Formatting.DARK_RED), true);
                    world.spawnParticles(CRIMSON_SLASH_DUST, victim.getX(), victim.getBodyY(0.5D), victim.getZ(), 24, 0.4D, 0.6D, 0.4D, 0.05D);
                }
                world.playSound(null, a.getX(), a.getY(), a.getZ(),
                        SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.2F, 1.4F);
                it.remove();
                broadcastMechanicHudIfNeeded(world);
                continue;
            }
            if (t.ticksLeft <= 0) {
                Text ok = Text.literal("Enlace de Datos estabilizado").formatted(Formatting.GREEN);
                a.sendMessage(ok, true);
                if (b != null) {
                    b.sendMessage(ok, true);
                }
                world.playSound(null, a.getX(), a.getY(), a.getZ(),
                        SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.HOSTILE, 1.0F, 1.5F);
                it.remove();
                broadcastMechanicHudIfNeeded(world);
            }
        }
    }

    private void tickDataVirus(ServerWorld world) {
        if (this.virusCarrier == null || this.virusPad == null) {
            return;
        }
        ServerPlayerEntity carrier = world.getServer().getPlayerManager().getPlayer(this.virusCarrier);
        Vec3d pad = this.virusPad;
        this.virusTicksLeft--;

        // Puerto de Descarga (anillo dorado + columna)
        if (this.virusTicksLeft % 3 == 0) {
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * 2.0D * i / 16.0D + this.virusTicksLeft * 0.08D;
                world.spawnParticles(GOLD_REYNOSA_DUST, pad.x + Math.cos(a) * 1.6D, pad.y + 0.15D, pad.z + Math.sin(a) * 1.6D,
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            world.spawnParticles(ParticleTypes.END_ROD, pad.x, pad.y + 1.0D, pad.z, 2, 0.1D, 1.2D, 0.1D, 0.01D);
        }

        boolean carrierGone = carrier == null || !carrier.isAlive() || carrier.getServerWorld() != world;
        if (!carrierGone) {
            if (this.virusTicksLeft % 4 == 0) {
                world.spawnParticles(PURPLE_GLITCH_DUST, carrier.getX(), carrier.getBodyY(0.6D), carrier.getZ(), 4, 0.35D, 0.5D, 0.35D, 0.01D);
            }
            if (this.virusTicksLeft % 20 == 0) {
                carrier.sendMessage(Text.literal(String.format("Virus de Datos: %ds para llegar al Puerto de Descarga",
                        Math.max(0, this.virusTicksLeft / 20))).formatted(Formatting.GOLD), true);
                world.playSound(null, carrier.getX(), carrier.getY(), carrier.getZ(),
                        SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), SoundCategory.HOSTILE, 1.2F,
                        0.6F + (1.0F - this.virusTicksLeft / (float) VIRUS_DURATION_TICKS));
            }
            double dx = carrier.getX() - pad.x;
            double dz = carrier.getZ() - pad.z;
            if (dx * dx + dz * dz <= 1.9D * 1.9D && Math.abs(carrier.getY() - pad.y) <= 3.0D) {
                // Descarga exitosa: el virus se vuelve contra el jefe.
                carrier.removeStatusEffect(StatusEffects.GLOWING);
                carrier.sendMessage(Text.literal("Virus descargado: Anti Lon Terry se corrompe").formatted(Formatting.GREEN, Formatting.BOLD), true);
                float hit = this.getMaxHealth() * (this.getPhase() >= 3 ? 0.012F : 0.025F);
                this.setHealth(Math.max(1.0F, this.getHealth() - hit));
                this.specialCooldown = Math.max(this.specialCooldown, 50);
                spawnGlitchBurst(world, this.getX(), this.getBodyY(0.5D), this.getZ(), 40);
                world.spawnParticles(ParticleTypes.FIREWORK, pad.x, pad.y + 1.0D, pad.z, 40, 0.5D, 1.0D, 0.5D, 0.15D);
                world.playSound(null, pad.x, pad.y, pad.z,
                        SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.HOSTILE, 1.2F, 1.4F);
                this.virusCarrier = null;
                this.virusPad = null;
                return;
            }
        }

        if (carrierGone || this.virusTicksLeft <= 0) {
            Vec3d blast = carrierGone ? pad : carrier.getPos();
            float dmg = uniqueDamage(this.getPhase() >= 3 ? 28.0F : 24.0F);
            for (ServerPlayerEntity p : uniqueMechanicTargets(world)) {
                if (p.squaredDistanceTo(blast) <= 6.0D * 6.0D) {
                    p.damage(world, world.getDamageSources().indirectMagic(this, this), dmg);
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 60, 1, false, true, true));
                }
            }
            if (!carrierGone) {
                carrier.removeStatusEffect(StatusEffects.GLOWING);
            }
            world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, blast.x, blast.y + 1.0D, blast.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            spawnGlitchBurst(world, blast.x, blast.y + 1.0D, blast.z, 50);
            world.playSound(null, blast.x, blast.y, blast.z,
                    SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.8F, 0.6F);
            this.virusCarrier = null;
            this.virusPad = null;
        }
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
            float dmg = (this.getPhase() >= 3 ? 24.0F : (this.getPhase() == 2 ? 21.0F : 18.0F))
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
                float dmg = (phase >= 3 ? 19.0F : (phase == 2 ? 16.0F : 14.0F))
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
            float dmg = (phase >= 3 ? 22.0F : 19.0F)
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

    private void runVoidVortexSlash(ServerWorld world) {
        if (this.specialTicks == 1) {
            resolveArenaCenterForSpecial(world);
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_WARDEN_SONIC_CHARGE, SoundCategory.HOSTILE, 1.5F, 1.05F);
            spawnGlitchBurst(world, this.getX(), this.getBodyY(0.5D), this.getZ(), 20);
        }

        if (this.specialTicks >= 2 && this.specialTicks <= 14) {
            // Atracción gravitacional y anillo de advertencia (radio 7.0)
            for (ServerPlayerEntity player : world.getPlayers(p ->
                    BossScalingHelper.isValidCombatPlayer(p)
                            && !this.isGrabbedPlayer(p)
                            && p.squaredDistanceTo(this) <= 16.5D * 16.5D)) {
                Vec3d pull = new Vec3d(this.getX() - player.getX(), 0.0D, this.getZ() - player.getZ());
                if (pull.lengthSquared() > 1.2D * 1.2D) {
                    player.addVelocity(pull.normalize().multiply(0.085D));
                    if (this.specialTicks % 2 == 0) {
                        player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
                    }
                }
            }
            if (this.specialTicks % 2 == 0) {
                for (int i = 0; i < 16; i++) {
                    double a = i * (Math.PI * 2.0D / 16.0D) + this.specialTicks * 0.2D;
                    world.spawnParticles(ParticleTypes.PORTAL,
                            this.getX() + Math.cos(a) * 7.0D,
                            this.getY() + 0.35D,
                            this.getZ() + Math.sin(a) * 7.0D,
                            1, 0.05D, 0.12D, 0.05D, 0.01D);
                }
            }
        }

        if (this.specialTicks == 15 || this.specialTicks == 23) {
            float slashDmg = (this.getPhase() >= 2 ? 21.0F : 17.0F)
                    * BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
            double rSq = 7.2D * 7.2D;
            boolean pushOut = (this.specialTicks == 23);
            for (ServerPlayerEntity player : world.getPlayers(p ->
                    BossScalingHelper.isValidCombatPlayer(p)
                            && !this.isGrabbedPlayer(p)
                            && p.squaredDistanceTo(this) <= rSq)) {
                player.damage(world, world.getDamageSources().mobAttack(this), slashDmg);
                if (pushOut) {
                    player.takeKnockback(1.05D, this.getX() - player.getX(), this.getZ() - player.getZ());
                    player.addVelocity(0.0D, 0.36D, 0.0D);
                    player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
                }
            }
            for (int i = 0; i < 20; i++) {
                double a = i * (Math.PI * 2.0D / 20.0D);
                world.spawnParticles(CYAN_GLITCH_DUST, this.getX() + Math.cos(a) * 4.8D, this.getBodyY(0.45D), this.getZ() + Math.sin(a) * 4.8D,
                        2, 0.2D, 0.2D, 0.2D, 0.04D);
                world.spawnParticles(PURPLE_GLITCH_DUST, this.getX() + Math.cos(a) * 6.5D, this.getBodyY(0.45D), this.getZ() + Math.sin(a) * 6.5D,
                        2, 0.2D, 0.2D, 0.2D, 0.04D);
            }
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.HOSTILE, 1.8F, 0.72F + (pushOut ? 0.18F : 0.0F));
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 1.5F, 1.05F);
        }

        if (this.specialTicks == 23) {
            // 8 orbes rasantes en espiral saliendo hacia el suelo
            float orbDmg = (this.getPhase() >= 2 ? 16.0F : 13.0F)
                    * BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
            double baseAngle = this.random.nextDouble() * Math.PI * 2.0D;
            for (int i = 0; i < 8; i++) {
                double ang = baseAngle + i * (Math.PI * 2.0D / 8.0D);
                Vec3d vel = new Vec3d(Math.cos(ang), 0.0D, Math.sin(ang)).multiply(0.78D);
                this.activeOrbs.add(new GlitchOrb(new Vec3d(this.getX(), this.getY() + 0.9D, this.getZ()), vel, 42, orbDmg));
            }
            triggerArenaGlitchWave(world, false);
        }

        if (this.specialTicks >= 36) {
            endSpecial();
            this.specialCooldown = baseSpecialCooldown();
        }
    }

    private void runPhantomCloneAmbush(ServerWorld world) {
        if (this.specialTicks == 1) {
            resolveArenaCenterForSpecial(world);
            this.phantomAmbushInterrupted = false;
            this.phantomSpotPositions.clear();
            int realIdx = this.random.nextInt(4);
            double ringR = Math.min(14.0D, Math.max(8.0D, this.arenaHalfSpan - 5.0D));
            Vec3d[] cardinals = new Vec3d[4];
            for (int i = 0; i < 4; i++) {
                double a = i * (Math.PI * 0.5D);
                double sx = this.arenaCenterX + Math.cos(a) * ringR;
                double sz = this.arenaCenterZ + Math.sin(a) * ringR;
                double sy = resolveSurfaceY(world, sx, this.arenaBaseY, sz);
                cardinals[i] = new Vec3d(sx, sy, sz);
            }
            // Índice 0 siempre es el jefe real; 1..3 son los espejismos morados
            this.phantomSpotPositions.add(cardinals[realIdx]);
            for (int i = 1; i < 4; i++) {
                this.phantomSpotPositions.add(cardinals[(realIdx + i) % 4]);
            }
            Vec3d realPos = this.phantomSpotPositions.get(0);
            float faceYaw = MathHelper.wrapDegrees((float) (MathHelper.atan2(
                    this.arenaCenterZ - realPos.z, this.arenaCenterX - realPos.x) * (180.0D / Math.PI)) - 90.0F);
            this.requestTeleport(realPos.x, realPos.y, realPos.z);
            this.setBodyYaw(faceYaw);
            this.setHeadYaw(faceYaw);
            spawnGlitchBurst(world, realPos.x, realPos.y + 1.2D, realPos.z, 24);
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 1.5D, this.arenaCenterZ,
                    ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 1.8F, 1.15F);
            for (ServerPlayerEntity p : world.getPlayers(sp -> sp.squaredDistanceTo(this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ) <= 95.0D * 95.0D)) {
                p.sendMessage(
                        Text.literal("✦ ¡Espejismos Fantasma! ¡Golpea al Anti Lon Terry que brilla en DORADO para interrumpirlo! ✦")
                                .formatted(Formatting.GOLD),
                        true
                );
            }
        }

        if (this.phantomAmbushInterrupted) {
            this.phantomSpotPositions.clear();
            endSpecial();
            return;
        }

        if (this.specialTicks >= 2 && this.specialTicks <= 26 && this.specialTicks % 2 == 0) {
            if (!this.phantomSpotPositions.isEmpty()) {
                // El jefe real brilla intensamente con chispas doradas
                Vec3d real = this.phantomSpotPositions.get(0);
                world.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, real.x, real.y + 1.4D, real.z, 7, 0.45D, 0.8D, 0.45D, 0.06D);
                world.spawnParticles(ParticleTypes.END_ROD, real.x, real.y + 1.5D, real.z, 4, 0.35D, 0.7D, 0.35D, 0.03D);
                world.spawnParticles(GOLD_REYNOSA_DUST, real.x, real.y + 1.2D, real.z, 5, 0.45D, 0.7D, 0.45D, 0.02D);
                // Los 3 espejismos se ven morados con línea de mira al centro
                for (int i = 1; i < this.phantomSpotPositions.size(); i++) {
                    Vec3d dec = this.phantomSpotPositions.get(i);
                    world.spawnParticles(ParticleTypes.WITCH, dec.x, dec.y + 1.3D, dec.z, 6, 0.4D, 0.85D, 0.4D, 0.02D);
                    world.spawnParticles(ParticleTypes.PORTAL, dec.x, dec.y + 1.2D, dec.z, 6, 0.35D, 0.7D, 0.35D, 0.03D);
                    world.spawnParticles(PURPLE_GLITCH_DUST, dec.x, dec.y + 1.3D, dec.z, 5, 0.4D, 0.85D, 0.4D, 0.02D);
                    for (int s = 1; s <= 4; s++) {
                        double frac = s / 5.0D;
                        double lx = MathHelper.lerp(frac, dec.x, this.arenaCenterX);
                        double lz = MathHelper.lerp(frac, dec.z, this.arenaCenterZ);
                        world.spawnParticles(PURPLE_GLITCH_DUST, lx, this.arenaBaseY + 0.9D, lz, 1, 0.04D, 0.04D, 0.04D, 0.0D);
                    }
                }
            }
        }

        if (this.specialTicks >= 27 && this.specialTicks <= 35 && this.specialTicks % 2 == 1) {
            if (this.specialTicks == 27) {
                world.playSound(null, this.arenaCenterX, this.arenaBaseY + 1.5D, this.arenaCenterZ,
                        SoundEvents.ENTITY_GUARDIAN_ATTACK, SoundCategory.HOSTILE, 1.9F, 0.75F);
                world.playSound(null, this.arenaCenterX, this.arenaBaseY + 1.5D, this.arenaCenterZ,
                        ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 1.8F, 0.85F);
            }
            float beamDmg = (this.getPhase() >= 2 ? 20.0F : 16.0F)
                    * BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
            Vec3d centerVec = new Vec3d(this.arenaCenterX, this.arenaBaseY + 1.1D, this.arenaCenterZ);
            for (Vec3d spot : this.phantomSpotPositions) {
                Vec3d beamOrigin = new Vec3d(spot.x, this.arenaBaseY + 1.1D, spot.z);
                for (int k = 0; k <= 10; k++) {
                    double u = k / 10.0D;
                    double bx = MathHelper.lerp(u, beamOrigin.x, centerVec.x);
                    double bz = MathHelper.lerp(u, beamOrigin.z, centerVec.z);
                    world.spawnParticles(CRIMSON_SLASH_DUST, bx, this.arenaBaseY + 1.05D, bz, 2, 0.08D, 0.08D, 0.08D, 0.01D);
                    world.spawnParticles(CYAN_GLITCH_DUST, bx, this.arenaBaseY + 1.05D, bz, 1, 0.08D, 0.08D, 0.08D, 0.01D);
                }
                for (ServerPlayerEntity player : world.getPlayers(p ->
                        BossScalingHelper.isValidCombatPlayer(p) && !this.isGrabbedPlayer(p))) {
                    if (player.getY() <= this.arenaBaseY + 2.4D && player.getY() >= this.arenaBaseY - 1.5D) {
                        double dSqXZ = distanceSqPointToSegment2D(player.getX(), player.getZ(), beamOrigin.x, beamOrigin.z, centerVec.x, centerVec.z);
                        if (dSqXZ <= 1.55D * 1.55D) {
                            player.damage(world, world.getDamageSources().indirectMagic(this, this), beamDmg);
                        }
                    }
                }
            }
        }

        if (this.specialTicks >= 46) {
            this.phantomSpotPositions.clear();
            endSpecial();
            this.specialCooldown = baseSpecialCooldown();
        }
    }

    private void runChromaticLaserSweep(ServerWorld world, LivingEntity target) {
        if (this.specialTicks == 1) {
            resolveArenaCenterForSpecial(world);
            this.laserLastHitByPlayer.clear();
            double margin = Math.max(8.0D, this.arenaHalfSpan - 3.0D);

            double dirX;
            double dirZ;
            if (this.getPhase() >= 3) {
                Vec3d sidePos = computePhase3SidePos(this.dataTracker.get(PHASE3_SIDE));
                dirX = this.arenaCenterX - sidePos.x;
                dirZ = this.arenaCenterZ - sidePos.z;
            } else {
                dirX = target.getX() - this.getX();
                dirZ = target.getZ() - this.getZ();
            }
            double len = Math.hypot(dirX, dirZ);
            if (len < 0.1D) {
                dirX = 0.0D;
                dirZ = 1.0D;
            } else {
                dirX /= len;
                dirZ /= len;
            }
            double perpX = -dirZ;
            double perpZ = dirX;
            double sweepDepth = (this.getPhase() >= 3) ? margin * 0.45D : Math.min(margin * 0.85D, Math.max(4.0D, Math.hypot(target.getX() - this.arenaCenterX, target.getZ() - this.arenaCenterZ) + 4.0D));
            double midX = (this.getPhase() >= 3) ? this.arenaCenterX - dirX * (margin * 0.25D) : MathHelper.clamp(target.getX(), this.arenaCenterX - margin * 0.6D, this.arenaCenterX + margin * 0.6D);
            double midZ = (this.getPhase() >= 3) ? this.arenaCenterZ - dirZ * (margin * 0.25D) : MathHelper.clamp(target.getZ(), this.arenaCenterZ - margin * 0.6D, this.arenaCenterZ + margin * 0.6D);
            double sweepSpan = Math.min(23.0D, margin);
            boolean flip = this.random.nextBoolean();
            double sign = flip ? -1.0D : 1.0D;

            this.leftTargetX = MathHelper.clamp(midX - perpX * sweepSpan * sign + dirX * sweepDepth * 0.2D, this.arenaCenterX - margin, this.arenaCenterX + margin);
            this.leftTargetZ = MathHelper.clamp(midZ - perpZ * sweepSpan * sign + dirZ * sweepDepth * 0.2D, this.arenaCenterZ - margin, this.arenaCenterZ + margin);
            this.leftTargetY = this.arenaBaseY;
            this.rightTargetX = MathHelper.clamp(midX + perpX * sweepSpan * sign + dirX * sweepDepth * 0.2D, this.arenaCenterX - margin, this.arenaCenterX + margin);
            this.rightTargetZ = MathHelper.clamp(midZ + perpZ * sweepSpan * sign + dirZ * sweepDepth * 0.2D, this.arenaCenterZ - margin, this.arenaCenterZ + margin);
            this.rightTargetY = this.arenaBaseY;

            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 2.0D, this.arenaCenterZ,
                    SoundEvents.ENTITY_WARDEN_SONIC_CHARGE, SoundCategory.HOSTILE, 1.8F, 0.88F);
            world.playSound(null, this.arenaCenterX, this.arenaBaseY + 2.0D, this.arenaCenterZ,
                    ModSounds.ANTI_GLITCH_WAVE, SoundCategory.HOSTILE, 1.7F, 1.15F);
            broadcastColossalState(world, AntiColossalAttackPayload.MODE_LASER_SWEEP, 1, 76);

            for (ServerPlayerEntity p : world.getPlayers(sp -> sp.squaredDistanceTo(this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ) <= 105.0D * 105.0D)) {
                p.sendMessage(
                        Text.literal("⚠ ¡Láser Crómico Rasante! ¡Salta o planea con Alas Scarty! ⚠")
                                .formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD),
                        true
                );
            }
            return;
        }

        if (this.specialTicks < 26) {
            if (this.specialTicks % 4 == 0) {
                broadcastColossalState(world, AntiColossalAttackPayload.MODE_LASER_SWEEP, this.specialTicks, 76);
            }
        } else if (this.specialTicks <= 74) {
            if (this.specialTicks == 26) {
                world.playSound(null, this.arenaCenterX, this.arenaBaseY + 2.0D, this.arenaCenterZ,
                        SoundEvents.ENTITY_GUARDIAN_ATTACK, SoundCategory.HOSTILE, 2.0F, 0.65F);
                world.playSound(null, this.arenaCenterX, this.arenaBaseY + 2.0D, this.arenaCenterZ,
                        SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.HOSTILE, 1.6F, 1.25F);
            }
            if (this.specialTicks % 2 == 0) {
                broadcastColossalState(world, AntiColossalAttackPayload.MODE_LASER_SWEEP, this.specialTicks, 76);
            }
            double sweepFrac = MathHelper.clamp((this.specialTicks - 26) / 48.0D, 0.0D, 1.0D);
            double ix = MathHelper.lerp(sweepFrac, this.leftTargetX, this.rightTargetX);
            double iz = MathHelper.lerp(sweepFrac, this.leftTargetZ, this.rightTargetZ);
            Vec3d beamEnd = new Vec3d(ix, this.arenaBaseY + 0.45D, iz);
            Vec3d beamOrigin = computeLaserSweepOrigin();

            if (this.specialTicks % 2 == 0) {
                world.spawnParticles(GOLD_REYNOSA_DUST, ix, this.arenaBaseY + 0.55D, iz, 4, 0.35D, 0.25D, 0.35D, 0.04D);
                world.spawnParticles(CYAN_GLITCH_DUST, ix, this.arenaBaseY + 0.55D, iz, 4, 0.35D, 0.25D, 0.35D, 0.04D);
            }

            float laserDmg = (this.getPhase() >= 3 ? 25.0F : 20.0F)
                    * BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
            for (ServerPlayerEntity player : world.getPlayers(p ->
                    BossScalingHelper.isValidCombatPlayer(p) && !this.isGrabbedPlayer(p))) {
                // Saltar eleva +1.25 bloques por encima de arenaBaseY, evadiendo limpio el barrido
                if (player.getY() >= this.arenaBaseY + 0.90D || player.getY() < this.arenaBaseY - 1.5D) {
                    continue;
                }
                int lastHit = this.laserLastHitByPlayer.getOrDefault(player.getUuid(), -100);
                if (this.specialTicks - lastHit < 10) {
                    continue;
                }
                double distImpactXZ = Math.hypot(player.getX() - beamEnd.x, player.getZ() - beamEnd.z);
                double distBeam3DSq = distanceSqPointToSegment3D(player.getX(), player.getY() + 0.45D, player.getZ(), beamOrigin, beamEnd);
                if (distImpactXZ <= 1.65D || distBeam3DSq <= 1.25D * 1.25D) {
                    this.laserLastHitByPlayer.put(player.getUuid(), this.specialTicks);
                    player.damage(world, world.getDamageSources().indirectMagic(this, this), laserDmg);
                    player.setOnFireFor(2.0F);
                    player.addVelocity(0.0D, 0.38D, 0.0D);
                    player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
                }
            }
        }

        if (this.specialTicks >= 76) {
            broadcastClearSpecial(world);
            endSpecial();
            this.specialCooldown = baseSpecialCooldown();
        }
    }

    private Vec3d computeLaserSweepOrigin() {
        if (this.getPhase() >= 3) {
            double dist = this.arenaHalfSpan + 13.5D;
            double sideX = this.arenaCenterX;
            double sideZ = this.arenaCenterZ;
            switch (this.dataTracker.get(PHASE3_SIDE)) {
                case SIDE_SOUTH -> sideZ += dist;
                case SIDE_WEST -> sideX -= dist;
                case SIDE_EAST -> sideX += dist;
                default -> sideZ -= dist;
            }
            double inX = this.arenaCenterX - sideX;
            double inZ = this.arenaCenterZ - sideZ;
            double inLen = Math.max(1.0D, Math.hypot(inX, inZ));
            return new Vec3d(sideX + (inX / inLen) * 14.5D, this.arenaBaseY + 14.5D, sideZ + (inZ / inLen) * 14.5D);
        }
        return new Vec3d(this.getX(), this.getY() + 1.65D * Math.max(1.0D, this.getScale()), this.getZ());
    }

    private void runReynosaMeteorRings(ServerWorld world) {
        if (this.specialTicks == 1) {
            resolveArenaCenterForSpecial(world);
            Arrays.fill(this.meteorLocked, false);
        }

        int[] lockTicks = {8, 30, 52};
        int[] impactTicks = {30, 52, 74};
        List<ServerPlayerEntity> candidates = world.getPlayers(p ->
                BossScalingHelper.isValidCombatPlayer(p)
                        && !this.isGrabbedPlayer(p)
                        && p.squaredDistanceTo(this.arenaCenterX, this.arenaBaseY, this.arenaCenterZ) <= 95.0D * 95.0D);

        for (int m = 0; m < 3; m++) {
            if (this.specialTicks == lockTicks[m]) {
                double margin = Math.max(5.0D, this.arenaHalfSpan - 3.5D);
                double tx = this.arenaCenterX + (this.random.nextDouble() - 0.5D) * margin * 1.4D;
                double tz = this.arenaCenterZ + (this.random.nextDouble() - 0.5D) * margin * 1.4D;
                if (!candidates.isEmpty()) {
                    ServerPlayerEntity chosen = candidates.get(m % candidates.size());
                    tx = MathHelper.clamp(chosen.getX() + (this.random.nextDouble() - 0.5D) * 2.5D,
                            this.arenaCenterX - margin, this.arenaCenterX + margin);
                    tz = MathHelper.clamp(chosen.getZ() + (this.random.nextDouble() - 0.5D) * 2.5D,
                            this.arenaCenterZ - margin, this.arenaCenterZ + margin);
                }
                this.meteorTargetX[m] = tx;
                this.meteorTargetZ[m] = tz;
                this.meteorLocked[m] = true;
                world.playSound(null, tx, this.arenaBaseY + 1.0D, tz,
                        SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.HOSTILE, 1.5F, 0.85F + m * 0.15F);
            }

            if (this.meteorLocked[m] && this.specialTicks > lockTicks[m] && this.specialTicks < impactTicks[m]) {
                double tx = this.meteorTargetX[m];
                double tz = this.meteorTargetZ[m];
                double progress = (this.specialTicks - lockTicks[m]) / 22.0D;
                if (this.specialTicks % 2 == 0) {
                    for (int k = 0; k < 12; k++) {
                        double a = k * (Math.PI * 2.0D / 12.0D);
                        world.spawnParticles(CRIMSON_SLASH_DUST,
                                tx + Math.cos(a) * 4.0D, this.arenaBaseY + 0.18D, tz + Math.sin(a) * 4.0D,
                                1, 0.02D, 0.02D, 0.02D, 0.0D);
                    }
                    double cometY = this.arenaBaseY + (1.0D - progress) * 24.0D;
                    world.spawnParticles(ModParticles.ASTRALITA_STAR, tx, cometY, tz, 4, 0.3D, 0.5D, 0.3D, 0.02D);
                    world.spawnParticles(GOLD_REYNOSA_DUST, tx, cometY, tz, 4, 0.3D, 0.5D, 0.3D, 0.02D);
                }
            }

            if (this.meteorLocked[m] && this.specialTicks == impactTicks[m]) {
                this.meteorLocked[m] = false;
                double tx = this.meteorTargetX[m];
                double tz = this.meteorTargetZ[m];
                spawnCosmeticBolt(world, tx, this.arenaBaseY, tz);
                world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, tx, this.arenaBaseY + 0.5D, tz, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                spawnGlitchBurst(world, tx, this.arenaBaseY + 1.0D, tz, 22);
                world.playSound(null, tx, this.arenaBaseY + 1.0D, tz,
                        SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.8F, 0.78F);

                float meteorDmg = (this.getPhase() >= 3 ? 25.0F : 21.0F)
                        * BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
                for (ServerPlayerEntity player : world.getPlayers(p ->
                        BossScalingHelper.isValidCombatPlayer(p) && !this.isGrabbedPlayer(p))) {
                    if (Math.hypot(player.getX() - tx, player.getZ() - tz) <= 4.2D && Math.abs(player.getY() - this.arenaBaseY) <= 4.0D) {
                        player.damage(world, world.getDamageSources().indirectMagic(this, this), meteorDmg);
                        player.addVelocity(0.0D, 0.45D, 0.0D);
                        player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
                    }
                }
                float ringDmg = (this.getPhase() >= 3 ? 20.0F : 16.0F)
                        * BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
                this.activeShockwaveRings.add(new ShockwaveRing(tx, this.arenaBaseY, tz, 2.5D, 24.0D, 0.78D, ringDmg));
            }
        }

        if (this.specialTicks >= 96) {
            Arrays.fill(this.meteorLocked, false);
            endSpecial();
            this.specialCooldown = baseSpecialCooldown();
        }
    }

    private static double distanceSqPointToSegment2D(double px, double pz, double ax, double az, double bx, double bz) {
        double vx = bx - ax;
        double vz = bz - az;
        double lenSq = vx * vx + vz * vz;
        if (lenSq < 1.0E-6D) {
            return (px - ax) * (px - ax) + (pz - az) * (pz - az);
        }
        double t = MathHelper.clamp(((px - ax) * vx + (pz - az) * vz) / lenSq, 0.0D, 1.0D);
        double cx = ax + vx * t;
        double cz = az + vz * t;
        return (px - cx) * (px - cx) + (pz - cz) * (pz - cz);
    }

    private static double distanceSqPointToSegment3D(double px, double py, double pz, Vec3d a, Vec3d b) {
        double vx = b.x - a.x;
        double vy = b.y - a.y;
        double vz = b.z - a.z;
        double lenSq = vx * vx + vy * vy + vz * vz;
        if (lenSq < 1.0E-6D) {
            return (px - a.x) * (px - a.x) + (py - a.y) * (py - a.y) + (pz - a.z) * (pz - a.z);
        }
        double t = MathHelper.clamp(((px - a.x) * vx + (py - a.y) * vy + (pz - a.z) * vz) / lenSq, 0.0D, 1.0D);
        double cx = a.x + vx * t;
        double cy = a.y + vy * t;
        double cz = a.z + vz * t;
        return (px - cx) * (px - cx) + (py - cy) * (py - cy) + (pz - cz) * (pz - cz);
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
            List<ServerPlayerEntity> candidates = new ArrayList<>(findValidGrabCandidates(world));
            if (candidates.isEmpty() || !this.activeGrabs.isEmpty()) {
                endSpecial();
                this.specialCooldown = 25;
                return;
            }
            Collections.shuffle(candidates, new Random(this.random.nextLong()));
            resolveArenaCenterForSpecial(world);

            int grabCount = 1;
            if (candidates.size() >= 2) {
                float chanceForTwo = (this.getPhase() >= 2) ? 0.75F : 0.50F;
                if (this.random.nextFloat() < chanceForTwo) {
                    grabCount = 2;
                }
            }

            double safeMargin = 3.2D;
            double minX = this.arenaCenterX - (this.arenaHalfSpan - safeMargin);
            double maxX = this.arenaCenterX + (this.arenaHalfSpan - safeMargin);
            double minZ = this.arenaCenterZ - (this.arenaHalfSpan - safeMargin);
            double maxZ = this.arenaCenterZ + (this.arenaHalfSpan - safeMargin);

            Vec3d firstSlotPos = null;
            for (int i = 0; i < grabCount; i++) {
                ServerPlayerEntity chosen = candidates.get(i);
                double gx = MathHelper.clamp(chosen.getX(), minX, maxX);
                double gz = MathHelper.clamp(chosen.getZ(), minZ, maxZ);

                if (i == 1 && firstSlotPos != null) {
                    double ddx = gx - firstSlotPos.x;
                    double ddz = gz - firstSlotPos.z;
                    double dist = Math.hypot(ddx, ddz);
                    if (dist < 4.2D) {
                        double ux = dist > 0.05D ? (ddx / dist) : 1.0D;
                        double uz = dist > 0.05D ? (ddz / dist) : 0.0D;
                        gx = MathHelper.clamp(firstSlotPos.x + ux * 4.2D, minX, maxX);
                        gz = MathHelper.clamp(firstSlotPos.z + uz * 4.2D, minZ, maxZ);
                        // Si se atascó en una esquina, empujar al otro lado
                        if (Math.hypot(gx - firstSlotPos.x, gz - firstSlotPos.z) < 3.6D) {
                            gx = MathHelper.clamp(firstSlotPos.x - ux * 4.2D, minX, maxX);
                            gz = MathHelper.clamp(firstSlotPos.z - uz * 4.2D, minZ, maxZ);
                        }
                    }
                }

                double groundY = resolveSurfaceY(world, gx, Math.max(this.arenaBaseY, chosen.getY()), gz);
                double gy = groundY + 6.5D;
                if (world.getRegistryKey() == World.END && this.arenaHalfSpan >= 27.5D) {
                    gy = MathHelper.clamp(gy, this.arenaBaseY + 5.5D, this.arenaBaseY + 11.5D);
                }

                Vec3d grabPos = new Vec3d(gx, gy, gz);
                if (i == 0) {
                    firstSlotPos = grabPos;
                }

                float handYawRad;
                if (this.getPhase() >= 3 && this.getPhase3Side() >= 0) {
                    handYawRad = (float) Math.toRadians(getSideInwardYaw(this.getPhase3Side()));
                } else {
                    double dx = this.arenaCenterX - gx;
                    double dz = this.arenaCenterZ - gz;
                    if (dx * dx + dz * dz < 1.0D) {
                        dx = gx - this.getX();
                        dz = gz - this.getZ();
                    }
                    handYawRad = (float) Math.atan2(dx, dz);
                }
                boolean leftHand = (grabCount == 2) ? (i == 1) : this.random.nextBoolean();

                ActiveGrab grab = new ActiveGrab(chosen.getUuid(), grabPos, handYawRad, leftHand);
                this.activeGrabs.add(grab);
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
            }

            this.handGrabCooldown = (this.getPhase() >= 3) ? 200 : 250;
            broadcastGrabState(world);
        }
        if (this.specialTicks >= 12) {
            endSpecial();
            this.specialCooldown = baseSpecialCooldown();
        }
    }

    private void tickActiveHandGrab(ServerWorld world) {
        if (this.activeGrabs.isEmpty()) {
            return;
        }
        boolean changed = false;
        Iterator<ActiveGrab> it = this.activeGrabs.iterator();
        while (it.hasNext()) {
            ActiveGrab g = it.next();
            if (g.aftermathTicks > 0) {
                g.aftermathTicks--;
                if (g.aftermathTicks <= 0) {
                    it.remove();
                    changed = true;
                }
                continue;
            }
            if (g.playerUuid == null) {
                it.remove();
                changed = true;
                continue;
            }
            ServerPlayerEntity held = world.getServer() != null
                    ? world.getServer().getPlayerManager().getPlayer(g.playerUuid)
                    : null;
            if (held == null || !held.isAlive() || held.isSpectator() || held.getServerWorld() != world) {
                ACTIVE_GRAB_BY_PLAYER.remove(g.playerUuid);
                if (held != null && !held.isCreative() && !held.isSpectator()) {
                    held.setNoGravity(false);
                    held.fallDistance = 0.0F;
                }
                it.remove();
                changed = true;
                continue;
            }

            held.fallDistance = 0.0F;
            held.setNoGravity(true);
            held.setVelocity(Vec3d.ZERO);
            if (held.squaredDistanceTo(g.pos) > 0.08D || (g.ticks % 10 == 0)) {
                held.teleport(world, g.pos.x, g.pos.y, g.pos.z,
                        Set.of(), held.getYaw(), held.getPitch(), false);
            }
            held.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(held));

            if (checkGrabHandProjectileHits(world, g, held)) {
                if (g.taps >= HAND_GRAB_REQUIRED_TAPS) {
                    executeHandGrabEscapeSuccess(world, g, held);
                    changed = true;
                    continue;
                }
                changed = true;
            }

            g.ticks++;
            if (g.ticks >= HAND_GRAB_DURATION_TICKS) {
                executeHandGrabCrushFailure(world, g, held);
                changed = true;
            }
        }

        if (this.activeGrabs.isEmpty()) {
            if (changed) {
                broadcastClearSpecial(world);
            }
            return;
        }

        if (findValidGrabCandidates(world).isEmpty() && this.dataTracker.get(ACTIVE_SPECIAL) == SPECIAL_NONE) {
            this.specialCooldown = Math.max(this.specialCooldown, 20);
        }
        if (changed || (this.age % 4 == 0)) {
            broadcastGrabState(world);
        }
    }

    private void onGrabbedPlayerTap(ServerPlayerEntity player) {
        if (!(this.getWorld() instanceof ServerWorld world)) {
            return;
        }
        ActiveGrab targetGrab = null;
        UUID pid = player.getUuid();
        for (ActiveGrab g : this.activeGrabs) {
            if (g.outcome == AntiColossalAttackPayload.GRAB_OUTCOME_HOLDING && pid.equals(g.playerUuid)) {
                targetGrab = g;
                break;
            }
        }
        if (targetGrab == null) {
            return;
        }
        long now = world.getTime();
        if (now != targetGrab.lastTapWorldTick) {
            targetGrab.lastTapWorldTick = now;
            targetGrab.tapsInCurrentTick = 0;
        }
        if (targetGrab.tapsInCurrentTick >= 2) {
            return;
        }
        targetGrab.tapsInCurrentTick++;
        targetGrab.taps = Math.min(HAND_GRAB_REQUIRED_TAPS, targetGrab.taps + 1);

        float frac = targetGrab.taps / (float) HAND_GRAB_REQUIRED_TAPS;
        player.playSoundToPlayer(SoundEvents.BLOCK_AMETHYST_CLUSTER_HIT, SoundCategory.PLAYERS, 0.75F, 1.10F + frac * 0.65F);

        if (targetGrab.taps >= HAND_GRAB_REQUIRED_TAPS) {
            executeHandGrabEscapeSuccess(world, targetGrab, player);
        } else {
            broadcastGrabState(world);
        }
    }

    private boolean checkGrabHandProjectileHits(ServerWorld world, ActiveGrab g, ServerPlayerEntity held) {
        if (this.age % 80 == 0 && !this.handledProjExpiry.isEmpty()) {
            long nowCleanup = world.getTime();
            this.handledProjExpiry.entrySet().removeIf(entry -> entry.getValue() < nowCleanup);
        }
        Box searchBox = new Box(
                g.pos.x - 3.5D, g.pos.y - 2.0D, g.pos.z - 3.5D,
                g.pos.x + 3.5D, g.pos.y + 4.0D, g.pos.z + 3.5D
        );
        Box handHitBox = new Box(
                g.pos.x - 1.5D, g.pos.y - 0.8D, g.pos.z - 1.5D,
                g.pos.x + 1.5D, g.pos.y + 2.4D, g.pos.z + 1.5D
        );
        List<ProjectileEntity> projectiles = world.getEntitiesByClass(
                ProjectileEntity.class,
                searchBox,
                p -> p.isAlive()
                        && !p.isRemoved()
                        && p.getOwner() instanceof ServerPlayerEntity shooter
                        && !shooter.getUuid().equals(g.playerUuid)
                        && !(p instanceof PersistentProjectileEntity ppe && ppe.isOnGround())
                        && p.getVelocity().lengthSquared() >= 0.008D
        );
        if (projectiles.isEmpty()) {
            return false;
        }
        long now = world.getTime();
        boolean anyHit = false;
        int bonusTaps = Math.max(1, pruebano1.modid.ModConfig.get().antiGrabCoopArrowBonusTaps);
        for (ProjectileEntity proj : projectiles) {
            UUID projId = proj.getUuid();
            Long prevExp = this.handledProjExpiry.get(projId);
            if (prevExp != null && prevExp >= now) {
                continue;
            }
            Vec3d prev = new Vec3d(proj.prevX, proj.prevY, proj.prevZ);
            Vec3d cur = proj.getPos();
            Vec3d next = cur.add(proj.getVelocity());
            if (!hitsSweptBox(handHitBox, prev, cur, next)) {
                continue;
            }
            this.handledProjExpiry.put(projId, now + 100L);
            g.taps = Math.min(HAND_GRAB_REQUIRED_TAPS, g.taps + bonusTaps);
            anyHit = true;

            if (proj.getOwner() instanceof ServerPlayerEntity shooter) {
                pruebano1.modid.world.ModAdvancements.grant(shooter, "coop_rescue");
                shooter.sendMessage(Text.literal("✦ ¡Disparo a la mano! +" + bonusTaps + " progreso de rescate")
                        .formatted(Formatting.AQUA, Formatting.BOLD), true);
                held.sendMessage(Text.literal("✦ ¡" + shooter.getName().getString() + " debilitó el agarre!")
                        .formatted(Formatting.GREEN, Formatting.BOLD), true);
            }
            world.spawnParticles(ParticleTypes.CRIT, proj.getX(), proj.getY(), proj.getZ(), 14, 0.35D, 0.35D, 0.35D, 0.12D);
            world.spawnParticles(ParticleTypes.END_ROD, proj.getX(), proj.getY(), proj.getZ(), 8, 0.25D, 0.25D, 0.25D, 0.06D);
            float frac = g.taps / (float) HAND_GRAB_REQUIRED_TAPS;
            world.playSound(null, g.pos.x, g.pos.y + 0.8D, g.pos.z,
                    SoundEvents.BLOCK_AMETHYST_CLUSTER_HIT, SoundCategory.PLAYERS, 1.35F, 1.05F + frac * 0.6F);

            if (proj instanceof TridentEntity || proj instanceof AnoritaTridentEntity) {
                proj.setVelocity(proj.getVelocity().multiply(-0.35D, 0.25D, -0.35D));
            } else if (!(proj instanceof PersistentProjectileEntity ppe) || ppe.getPierceLevel() <= 0) {
                proj.discard();
            }

            if (g.taps >= HAND_GRAB_REQUIRED_TAPS) {
                break;
            }
        }
        return anyHit;
    }

    private void executeHandGrabEscapeSuccess(ServerWorld world, ActiveGrab g, ServerPlayerEntity player) {
        ACTIVE_GRAB_BY_PLAYER.remove(player.getUuid());
        g.playerUuid = null;
        g.outcome = AntiColossalAttackPayload.GRAB_OUTCOME_ESCAPED;
        g.aftermathTicks = HAND_GRAB_AFTERMATH_TICKS;

        player.setNoGravity(false);
        player.fallDistance = 0.0F;
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 50, 0, false, false, true));
        player.setVelocity(0.0D, 0.28D, 0.0D);
        player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
        player.sendMessage(Text.literal("Te safaste del agarre de Anti Lon Terry").formatted(Formatting.AQUA, Formatting.BOLD), true);

        world.playSound(null, g.pos.x, g.pos.y, g.pos.z,
                SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.HOSTILE, 1.5F, 0.75F);
        world.playSound(null, g.pos.x, g.pos.y, g.pos.z,
                ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 1.4F, 1.35F);
        spawnGlitchBurst(world, g.pos.x, g.pos.y + 0.9D, g.pos.z, 24);
        broadcastGrabState(world);
    }

    private void executeHandGrabCrushFailure(ServerWorld world, ActiveGrab g, ServerPlayerEntity player) {
        ACTIVE_GRAB_BY_PLAYER.remove(player.getUuid());
        g.playerUuid = null;
        g.outcome = AntiColossalAttackPayload.GRAB_OUTCOME_CRUSHED;
        g.aftermathTicks = HAND_GRAB_AFTERMATH_TICKS;

        player.setNoGravity(false);
        player.fallDistance = 0.0F;
        player.sendMessage(Text.literal("La mano de Anti Lon Terry te aplastó").formatted(Formatting.RED, Formatting.BOLD), true);

        world.playSound(null, g.pos.x, g.pos.y, g.pos.z,
                ModSounds.ANTI_HAND_CRUNCH, SoundCategory.HOSTILE, 1.9F, 0.95F);
        world.playSound(null, g.pos.x, g.pos.y, g.pos.z,
                SoundEvents.ENTITY_TURTLE_EGG_BREAK, SoundCategory.HOSTILE, 1.8F, 0.52F);
        world.playSound(null, g.pos.x, g.pos.y, g.pos.z,
                SoundEvents.BLOCK_BONE_BLOCK_BREAK, SoundCategory.HOSTILE, 1.8F, 0.56F);
        world.playSound(null, g.pos.x, g.pos.y, g.pos.z,
                SoundEvents.ENTITY_WARDEN_ATTACK_IMPACT, SoundCategory.HOSTILE, 1.6F, 0.64F);
        player.playSoundToPlayer(ModSounds.ANTI_HAND_CRUNCH, SoundCategory.HOSTILE, 1.5F, 0.95F);
        player.playSoundToPlayer(SoundEvents.ENTITY_TURTLE_EGG_BREAK, SoundCategory.HOSTILE, 1.3F, 0.55F);

        spawnGlitchBurst(world, g.pos.x, g.pos.y + 0.8D, g.pos.z, 30);
        broadcastGrabState(world);

        CisternaHoodedEntity.popTotemOrInstakillUnblockable(world, this, player, 0.0D);
    }

    private void releaseSingleGrab(ServerWorld world, UUID playerUuid, boolean syncClients) {
        boolean removed = false;
        Iterator<ActiveGrab> it = this.activeGrabs.iterator();
        while (it.hasNext()) {
            ActiveGrab g = it.next();
            if (playerUuid.equals(g.playerUuid)) {
                ACTIVE_GRAB_BY_PLAYER.remove(playerUuid);
                it.remove();
                removed = true;
            }
        }
        if (removed && syncClients) {
            if (this.activeGrabs.isEmpty()) {
                broadcastClearSpecial(world);
            } else {
                broadcastGrabState(world);
            }
        }
    }

    private void clearGrabState(ServerWorld world, boolean sendClearPacket) {
        if (!this.activeGrabs.isEmpty()) {
            for (ActiveGrab g : this.activeGrabs) {
                if (g.playerUuid != null) {
                    UUID prevUuid = g.playerUuid;
                    ACTIVE_GRAB_BY_PLAYER.remove(prevUuid);
                    if (world.getServer() != null) {
                        ServerPlayerEntity p = world.getServer().getPlayerManager().getPlayer(prevUuid);
                        if (p != null && !p.isCreative() && !p.isSpectator()) {
                            p.setNoGravity(false);
                            p.fallDistance = 0.0F;
                        }
                    }
                }
            }
            this.activeGrabs.clear();
        }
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

        if (this.age % 80 == 0 && !this.handledProjExpiry.isEmpty()) {
            long now = world.getTime();
            this.handledProjExpiry.entrySet().removeIf(entry -> entry.getValue() < now);
        }

        int tpTicks = this.dataTracker.get(PHASE3_TELEPORT_TICKS);
        if (this.getCinematicScene() == SCENE_NONE && !(tpTicks >= 6 && tpTicks <= 13)) {
            checkPhase3ColossalProjectileHits(world, side);
        }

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
                && this.dataTracker.get(ACTIVE_SPECIAL) != SPECIAL_CHROMATIC_LASER_SWEEP
                && this.activeGrabs.isEmpty()) {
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
        double y = this.arenaBaseY;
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
            case SIDE_WEST -> 90.0F;
            case SIDE_EAST -> -90.0F;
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

    private void checkPhase3ColossalProjectileHits(ServerWorld world, int side) {
        Vec3d sidePos = computePhase3SidePos(side);
        double sideX = sidePos.x;
        double baseY = this.arenaBaseY;
        double sideZ = sidePos.z;

        double inX = this.arenaCenterX - sideX;
        double inZ = this.arenaCenterZ - sideZ;
        double inLen = Math.max(1.0D, Math.hypot(inX, inZ));
        inX /= inLen;
        inZ /= inLen;
        double latX = -inZ;
        double latZ = inX;

        // Cajas 3D alineadas exactamente con AntiColossalAttackRenderer
        Box headBox = new Box(
                sideX - 11.5D, baseY + 14.5D, sideZ - 11.5D,
                sideX + 11.5D, baseY + 37.5D, sideZ + 11.5D
        );
        double torsoHalfX = Math.abs(latX) * 10.5D + Math.abs(inX) * 6.0D;
        double torsoHalfZ = Math.abs(latZ) * 10.5D + Math.abs(inZ) * 6.0D;
        Box torsoBox = new Box(
                sideX - torsoHalfX, baseY - 9.0D, sideZ - torsoHalfZ,
                sideX + torsoHalfX, baseY + 17.0D, sideZ + torsoHalfZ
        );

        int activeSpec = this.dataTracker.get(ACTIVE_SPECIAL);
        boolean hasRestingArms = activeSpec != SPECIAL_COLOSSAL_CRUSH && activeSpec != SPECIAL_CHROMATIC_LASER_SWEEP;
        Box leftArmBox = null;
        Box rightArmBox = null;
        if (hasRestingArms) {
            double lx = sideX + latX * 16.3D + inX * 5.0D;
            double lz = sideZ + latZ * 16.3D + inZ * 5.0D;
            double rx = sideX - latX * 16.3D + inX * 5.0D;
            double rz = sideZ - latZ * 16.3D + inZ * 5.0D;
            leftArmBox = new Box(lx - 6.2D, baseY - 2.0D, lz - 6.2D, lx + 6.2D, baseY + 23.0D, lz + 6.2D);
            rightArmBox = new Box(rx - 6.2D, baseY - 2.0D, rz - 6.2D, rx + 6.2D, baseY + 23.0D, rz + 6.2D);
        }

        Box crushLeftBox = null;
        Box crushRightBox = null;
        if (activeSpec == SPECIAL_COLOSSAL_CRUSH && this.specialTicks >= 8) {
            float t = this.specialTicks;
            double handOffset;
            if (t < 37.0F) handOffset = 16.5D;
            else if (t < 43.0F) handOffset = 18.5D;
            else if (t < 58.0F) handOffset = 0.08D;
            else handOffset = Math.min(9.0D, (t - 58.0F) * 0.52D);
            double ly = this.leftTargetY + handOffset;
            double ry = this.rightTargetY + handOffset;
            crushLeftBox = new Box(this.leftTargetX - 6.0D, ly, this.leftTargetZ - 6.0D,
                    this.leftTargetX + 6.0D, ly + 28.0D, this.leftTargetZ + 6.0D);
            crushRightBox = new Box(this.rightTargetX - 6.0D, ry, this.rightTargetZ - 6.0D,
                    this.rightTargetX + 6.0D, ry + 28.0D, this.rightTargetZ + 6.0D);
        }

        // Búsqueda amplia independiente de secciones de chunk (corrige proyectiles altos hacia torso/cabeza)
        Box arenaQuery = new Box(
                this.arenaCenterX - this.arenaHalfSpan - 32.0D,
                baseY - 14.0D,
                this.arenaCenterZ - this.arenaHalfSpan - 32.0D,
                this.arenaCenterX + this.arenaHalfSpan + 32.0D,
                baseY + 48.0D,
                this.arenaCenterZ + this.arenaHalfSpan + 32.0D
        );
        List<ProjectileEntity> projectiles = world.getEntitiesByClass(
                ProjectileEntity.class,
                arenaQuery,
                p -> p.isAlive()
                        && !p.isRemoved()
                        && p.getOwner() != this
                        && (p.getOwner() instanceof PlayerEntity)
                        && !(p instanceof PersistentProjectileEntity ppe && ppe.isOnGround())
                        && p.getVelocity().lengthSquared() >= 0.008D
        );

        long now = world.getTime();
        for (ProjectileEntity proj : projectiles) {
            UUID projId = proj.getUuid();
            Long prevExp = this.handledProjExpiry.get(projId);
            if (prevExp != null && prevExp >= now) {
                continue;
            }
            Vec3d prev = new Vec3d(proj.prevX, proj.prevY, proj.prevZ);
            Vec3d cur = proj.getPos();
            Vec3d next = cur.add(proj.getVelocity());

            boolean headshot = hitsSweptBox(headBox, prev, cur, next);
            boolean bodyHit = headshot
                    || hitsSweptBox(torsoBox, prev, cur, next)
                    || (leftArmBox != null && hitsSweptBox(leftArmBox, prev, cur, next))
                    || (rightArmBox != null && hitsSweptBox(rightArmBox, prev, cur, next))
                    || (crushLeftBox != null && hitsSweptBox(crushLeftBox, prev, cur, next))
                    || (crushRightBox != null && hitsSweptBox(crushRightBox, prev, cur, next));

            if (!bodyHit) {
                continue;
            }
            this.handledProjExpiry.put(projId, now + 100L);
            applyColossalProjectileImpact(world, proj, headshot);
        }
    }

    private static boolean hitsSweptBox(Box box, Vec3d prev, Vec3d cur, Vec3d next) {
        Box expanded = box.expand(0.65D);
        return expanded.contains(prev)
                || expanded.contains(cur)
                || expanded.raycast(prev, next).isPresent();
    }

    private void applyColossalProjectileImpact(ServerWorld world, ProjectileEntity proj, boolean headshot) {
        Entity owner = proj.getOwner();
        PersistentProjectileEntity ppe = proj instanceof PersistentProjectileEntity pp ? pp : null;

        double dmg = 12.0D;
        DungeonBowItem usedBow = null;
        if (ppe != null) {
            double speed = Math.max(1.2D, ppe.getVelocity().length());
            dmg = ppe.getDamage() * speed;
            if (ppe.isCritical()) {
                dmg *= 1.25D;
            }
            ItemStack weapon = ppe.getWeaponStack();
            if (weapon != null && weapon.getItem() instanceof DungeonBowItem bow) {
                usedBow = bow;
                dmg *= bow.getTargetDamageMultiplier(ppe, this);
            }
        }
        if (headshot) {
            dmg *= 1.30D;
        }
        float finalDmg = (float) Math.max(4.0D, dmg);

        DamageSource src = ppe != null
                ? world.getDamageSources().arrow(ppe, owner != null ? owner : ppe)
                : world.getDamageSources().thrown(proj, owner != null ? owner : proj);

        // Permite impactos casi simultáneos de varios jugadores sin saturar por tick
        if (this.age - this.lastPhase3ProjHitTick >= pruebano1.modid.ModConfig.get().antiPhase3MultiHitCooldownTicks) {
            this.timeUntilRegen = 0;
        }

        boolean damaged;
        this.applyingManualColossalHit = true;
        try {
            damaged = this.damage(world, src, finalDmg);
        } finally {
            this.applyingManualColossalHit = false;
        }

        if (damaged) {
            this.lastPhase3ProjHitTick = this.age;
            if (usedBow != null && ppe != null) {
                usedBow.onArrowHitLiving(world, ppe, this);
            }
            if (headshot) {
                world.spawnParticles(ParticleTypes.CRIT, proj.getX(), proj.getY(), proj.getZ(),
                        16, 0.45D, 0.45D, 0.45D, 0.14D);
                world.spawnParticles(ParticleTypes.END_ROD, proj.getX(), proj.getY(), proj.getZ(),
                        10, 0.35D, 0.35D, 0.35D, 0.08D);
                world.playSound(null, proj.getX(), proj.getY(), proj.getZ(),
                        SoundEvents.BLOCK_AMETHYST_CLUSTER_HIT, SoundCategory.HOSTILE, 1.55F, 1.55F);
            } else {
                world.playSound(null, proj.getX(), proj.getY(), proj.getZ(),
                        ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 1.35F, 1.15F);
            }
            spawnGlitchBurst(world, proj.getX(), proj.getY(), proj.getZ(), headshot ? 16 : 12);

            if (proj instanceof TridentEntity || proj instanceof AnoritaTridentEntity) {
                proj.setVelocity(proj.getVelocity().multiply(-0.35D, 0.25D, -0.35D));
            } else if (ppe == null || ppe.getPierceLevel() <= 0) {
                proj.discard();
            }
        }
    }

    private void broadcastPhase3Presence(ServerWorld world) {
        broadcastColossalState(world, AntiColossalAttackPayload.MODE_PHASE3_PRESENCE, this.age, 1);
    }

    private List<AntiColossalAttackPayload.GrabEntry> buildGrabEntries() {
        if (this.activeGrabs.isEmpty()) {
            return List.of();
        }
        List<AntiColossalAttackPayload.GrabEntry> list = new ArrayList<>(this.activeGrabs.size());
        for (ActiveGrab g : this.activeGrabs) {
            list.add(new AntiColossalAttackPayload.GrabEntry(
                    g.playerUuid,
                    g.pos.x,
                    g.pos.y,
                    g.pos.z,
                    g.ticks,
                    g.taps,
                    HAND_GRAB_REQUIRED_TAPS,
                    g.outcome,
                    g.handYawRad,
                    g.leftHand
            ));
        }
        return List.copyOf(list);
    }

    private List<AntiColossalAttackPayload.TetherEntry> buildTetherEntries() {
        if (this.activeTethers.isEmpty()) {
            return List.of();
        }
        List<AntiColossalAttackPayload.TetherEntry> list = new ArrayList<>(this.activeTethers.size());
        for (DataTether t : this.activeTethers) {
            list.add(new AntiColossalAttackPayload.TetherEntry(
                    t.a,
                    t.b,
                    t.anchor.x,
                    t.anchor.y,
                    t.anchor.z,
                    Math.max(0, t.ticksLeft),
                    TETHER_DURATION_TICKS,
                    (float) TETHER_MAX_DIST
            ));
        }
        return List.copyOf(list);
    }

    private void broadcastColossalState(ServerWorld world, int mode, int elapsedTicks, int totalTicks) {
        List<AntiColossalAttackPayload.GrabEntry> grabEntries = buildGrabEntries();
        List<AntiColossalAttackPayload.TetherEntry> tetherEntries = buildTetherEntries();
        int phase3Side = this.getPhase3Side();
        int phase3Tp = this.getPhase3TeleportTicks();
        for (ServerPlayerEntity p : world.getPlayers(sp -> sp.squaredDistanceTo(this) <= 220.0D * 220.0D)) {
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
                    grabEntries,
                    phase3Side,
                    phase3Tp,
                    buildMechanicHudFor(world, p),
                    tetherEntries
            );
            ServerPlayNetworking.send(p, payload);
        }
    }

    private void broadcastGrabState(ServerWorld world) {
        int maxTicks = 0;
        for (ActiveGrab g : this.activeGrabs) {
            if (g.ticks > maxTicks) {
                maxTicks = g.ticks;
            }
        }
        List<AntiColossalAttackPayload.GrabEntry> grabEntries = buildGrabEntries();
        List<AntiColossalAttackPayload.TetherEntry> tetherEntries = buildTetherEntries();
        int phase3Side = this.getPhase3Side();
        int phase3Tp = this.getPhase3TeleportTicks();
        for (ServerPlayerEntity p : world.getPlayers(sp -> sp.squaredDistanceTo(this) <= 220.0D * 220.0D)) {
            AntiColossalAttackPayload payload = new AntiColossalAttackPayload(
                    this.getId(),
                    AntiColossalAttackPayload.MODE_HAND_GRAB,
                    maxTicks,
                    HAND_GRAB_DURATION_TICKS,
                    this.arenaCenterX,
                    this.arenaBaseY,
                    this.arenaCenterZ,
                    this.arenaHalfSpan,
                    0.0D, 0.0D, 0.0D,
                    0.0D, 0.0D, 0.0D,
                    COLOSSAL_CRUSH_RADIUS,
                    grabEntries,
                    phase3Side,
                    phase3Tp,
                    buildMechanicHudFor(world, p),
                    tetherEntries
            );
            ServerPlayNetworking.send(p, payload);
        }
    }

    private void broadcastClearSpecial(ServerWorld world) {
        if (this.getPhase() >= 3 && this.isAlive() && !this.isRemoved()) {
            broadcastPhase3Presence(world);
            return;
        }
        if (!this.activeGrabs.isEmpty() && this.isAlive() && !this.isRemoved()) {
            broadcastGrabState(world);
            return;
        }
        if (hasAnyMechanicHudActive() && this.isAlive() && !this.isRemoved()) {
            broadcastColossalState(world, AntiColossalAttackPayload.MODE_MECHANIC_HUD, this.age, 1);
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

        float dmg = (this.getPhase() >= 3 ? 23.0F : 19.0F)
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

    private void tickShockwaveRings(ServerWorld world) {
        if (this.activeShockwaveRings.isEmpty()) {
            return;
        }
        Iterator<ShockwaveRing> it = this.activeShockwaveRings.iterator();
        while (it.hasNext()) {
            ShockwaveRing ring = it.next();
            ring.radius += ring.speedPerTick;
            if ((this.age & 1) == 0) {
                int pts = Math.min(48, Math.max(12, (int) Math.round(ring.radius * 2.0D)));
                for (int i = 0; i < pts; i++) {
                    double a = i * (Math.PI * 2.0D / pts);
                    double px = ring.x + Math.cos(a) * ring.radius;
                    double pz = ring.z + Math.sin(a) * ring.radius;
                    world.spawnParticles((i & 1) == 0 ? GOLD_REYNOSA_DUST : CYAN_GLITCH_DUST,
                            px, ring.y + 0.35D, pz, 1, 0.04D, 0.05D, 0.04D, 0.0D);
                }
            }
            for (ServerPlayerEntity player : world.getPlayers(p ->
                    BossScalingHelper.isValidCombatPlayer(p) && !this.isGrabbedPlayer(p))) {
                if (ring.hitPlayers.contains(player.getUuid())) {
                    continue;
                }
                double d = Math.hypot(player.getX() - ring.x, player.getZ() - ring.z);
                if (Math.abs(d - ring.radius) <= 1.15D && player.getY() < ring.y + 0.90D && player.getY() >= ring.y - 1.5D) {
                    ring.hitPlayers.add(player.getUuid());
                    player.damage(world, world.getDamageSources().indirectMagic(this, this), ring.damage);
                    player.addVelocity(0.0D, 0.42D, 0.0D);
                    player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
                }
            }
            if (ring.radius >= ring.maxRadius) {
                it.remove();
            }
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
        this.phantomSpotPositions.clear();
        this.phantomAmbushInterrupted = false;
        Arrays.fill(this.meteorLocked, false);
        this.laserLastHitByPlayer.clear();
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
                            Text.literal("En la tercera fase solo le puedes pegar a distancia").formatted(Formatting.AQUA, Formatting.BOLD),
                            true
                    );
                }
                return false;
            }
            if (!this.applyingManualColossalHit && source.getSource() instanceof ProjectileEntity proj) {
                long now = world.getTime();
                Long prevExp = this.handledProjExpiry.put(proj.getUuid(), now + 100L);
                if (prevExp != null && prevExp >= now) {
                    return false;
                }
            }
            if (!this.applyingManualColossalHit && this.age - this.lastPhase3ProjHitTick >= pruebano1.modid.ModConfig.get().antiPhase3MultiHitCooldownTicks) {
                this.timeUntilRegen = 0;
            }
            // Coraza Colosal de Fase 3: evita que arcos rotos o escuadrones derritan el final en pocos segundos
            pruebano1.modid.ModConfig cfg = pruebano1.modid.ModConfig.get();
            float scaled = amount * cfg.antiPhase3DamageMultiplier;
            if (scaled > cfg.antiPhase3SoftCap) {
                scaled = cfg.antiPhase3SoftCap + (scaled - cfg.antiPhase3SoftCap) * 0.35F;
            }
            scaled = Math.min(cfg.antiPhase3HardCap, scaled);
            if (this.scaledExtraPlayers > 0) {
                scaled /= (1.0F + cfg.antiPhase3SquadDrPerPlayer * Math.min(4, this.scaledExtraPlayers));
            }
            amount = Math.max(1.5F, scaled);
        }
        // Ventana de contraataque / interrupción en Espejismos Fantasma
        if (this.getPhase() < 3
                && this.dataTracker.get(ACTIVE_SPECIAL) == SPECIAL_PHANTOM_CLONE_AMBUSH
                && !this.phantomAmbushInterrupted
                && this.specialTicks >= 2
                && this.specialTicks <= 26
                && attacker instanceof PlayerEntity
                && amount >= 4.0F) {
            this.phantomAmbushInterrupted = true;
            this.endSpecial();
            this.specialCooldown = baseSpecialCooldown() + 30;
            this.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 55, 3, false, true, true));
            amount += 35.0F;
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.HOSTILE, 1.8F, 0.75F);
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ITEM_TOTEM_USE, SoundCategory.HOSTILE, 1.3F, 1.15F);
            world.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, this.getX(), this.getBodyY(0.6D), this.getZ(),
                    32, 0.75D, 0.9D, 0.75D, 0.12D);
            for (ServerPlayerEntity p : world.getPlayers(sp -> sp.squaredDistanceTo(this) <= 95.0D * 95.0D)) {
                p.sendMessage(
                        Text.literal("✦ ¡Espejismo interrumpido! ¡Anti Lon Terry queda expuesto (+35 daño)! ✦")
                                .formatted(Formatting.GOLD, Formatting.BOLD),
                        true
                );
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
                this.phase3TeleportCooldown = Math.max(35, this.phase3TeleportCooldown - 6);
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
        clearUniqueHazards();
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
                    Text.literal("Por Ziox y Los MoMos · Título TOP 1 de Reynosa Tamaulipas").formatted(Formatting.GOLD)
            ));
        }

        resolveArenaCenterForSpecial(serverWorld);
        double dropX = this.arenaCenterX;
        double dropY = this.arenaBaseY + 0.55D;
        double dropZ = this.arenaCenterZ;

        int extra = this.scaledExtraPlayers;
        List<ServerPlayerEntity> squadWinners = serverWorld.getServer() != null
                ? serverWorld.getServer().getPlayerManager().getPlayerList().stream()
                        .filter(p -> !p.isSpectator())
                        .toList()
                : List.of();
        if (squadWinners.size() > 1) {
            for (ServerPlayerEntity winner : squadWinners) {
                ItemStack personalCrown = new ItemStack(ModItem.TITULO_TOP1_REYNOSA, 1);
                if (!winner.getInventory().insertStack(personalCrown)) {
                    spawnCenteredRelicDrop(serverWorld, personalCrown, dropX, dropY + 0.15D, dropZ, true);
                } else {
                    winner.sendMessage(
                            Text.literal("Recibiste tu Corona del Título TOP 1 de Reynosa Tamaulipas")
                                    .formatted(Formatting.GOLD, Formatting.BOLD),
                            false
                    );
                }
            }
        } else {
            spawnCenteredRelicDrop(serverWorld, new ItemStack(ModItem.TITULO_TOP1_REYNOSA, 1), dropX, dropY + 0.15D, dropZ, true);
        }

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

        spawnCenteredRelicDrop(serverWorld, new ItemStack(ModItem.LONTOTEM, 1 + extra), dropX, dropY, dropZ, false);
        spawnCenteredRelicDrop(serverWorld, new ItemStack(ModItem.ASTRALITA_CROMICA_INGOT, 4 + this.random.nextInt(5) + 3 * extra), dropX, dropY, dropZ, false);
        spawnCenteredRelicDrop(serverWorld, new ItemStack(ModBlocks.ANTI_ERROR_CORE, 2 + this.random.nextInt(3) + extra), dropX, dropY, dropZ, false);
        spawnCenteredRelicDrop(serverWorld, new ItemStack(ModItem.TONY_COIN, 20 + this.random.nextInt(13) + 10 * extra), dropX, dropY, dropZ, false);
        net.minecraft.entity.ExperienceOrbEntity.spawn(serverWorld, this.getPos(), 5000 + 1200 * extra);
        pruebano1.modid.world.AllyProgressionManager.awardCombatXpNearby(serverWorld, this.getPos(), 64.0D, 60);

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
            story.setCurrentStep(StoryStep.TALK_PIBBLE_EPILOGUE);
            StoryProgressionState.broadcastToAll(serverWorld.getServer());
        }
        if (serverWorld.getServer() != null) {
            Text epilogueMsg = Text.literal("Epílogo: ").formatted(Formatting.GOLD)
                    .append(Text.literal("Ganaron Los MoMos. Regresen juntos a la azotea del Lobby y hablen con Pibble para cerrar la historia.")
                            .formatted(Formatting.AQUA));
            for (ServerPlayerEntity sp : serverWorld.getServer().getPlayerManager().getPlayerList()) {
                sp.sendMessage(epilogueMsg, false);
            }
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
                || source.isIn(DamageTypeTags.IS_EXPLOSION)
                || source.isOf(DamageTypes.INDIRECT_MAGIC)
                || source.isOf(DamageTypes.MAGIC)
                || source.isOf(DamageTypes.ARROW)
                || source.isOf(DamageTypes.TRIDENT)
                || source.isOf(DamageTypes.FIREWORKS)
                || source.isOf(DamageTypes.THROWN)) {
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
        clearUniqueHazards();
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
            boolean colossal = this.getPhase() >= 2;
            if (this.isMovingClient() || state.isMoving()) {
                return state.setAndContinue(colossal ? WALK_COLOSSAL_ANIM : WALK_ANIM);
            }
            return state.setAndContinue(colossal ? IDLE_COLOSSAL_ANIM : IDLE_ANIM);
        }));

        controllers.add(
                new AnimationController<>(this, "actionController", 2, state -> PlayState.STOP)
                        .triggerableAnim("attack", ATTACK_ANIM)
                        .triggerableAnim("blink_strike", BLINK_STRIKE_ANIM)
                        .triggerableAnim("glitch_barrage", GLITCH_BARRAGE_ANIM)
                        .triggerableAnim("giant_slam", GIANT_SLAM_ANIM)
                        .triggerableAnim("phase_transition", PHASE_TRANSITION_ANIM)
                        .triggerableAnim("void_spin_slash", VOID_SPIN_SLASH_ANIM)
                        .triggerableAnim("phantom_summon", PHANTOM_SUMMON_ANIM)
                        .triggerableAnim("chromatic_beam_cast", CHROMATIC_BEAM_CAST_ANIM)
                        .triggerableAnim("sky_judgment", SKY_JUDGMENT_ANIM)
        );

        controllers.add(new AnimationController<>(this, "cinematicController", 3, state -> {
            if (!this.isInAnyCinematic()) {
                return PlayState.STOP;
            }
            int scene = this.getCinematicScene();
            int t = this.getCinematicTick();
            return switch (scene) {
                case SCENE_ZONA_ANTI_INTRO -> {
                    if (t < 150) yield state.setAndContinue(CINEMATIC_SPAWN_INTRO_ANIM);
                    if (t < 300) yield state.setAndContinue(IDLE_ANIM);
                    if (t < 470) yield state.setAndContinue(CINEMATIC_CONFISCATE_ANIM);
                    if (t < 635) yield state.setAndContinue(IDLE_ANIM);
                    if (t < 705) yield state.setAndContinue(CINEMATIC_EXECUTE_SLASH_ANIM);
                    if (t < 1040) yield state.setAndContinue(IDLE_ANIM);
                    yield state.setAndContinue(CINEMATIC_RISE_LAUGH_ANIM);
                }
                case SCENE_SPAWN_SHORT -> state.setAndContinue(CINEMATIC_SPAWN_INTRO_ANIM);
                case SCENE_PHASE1_DEFEAT, SCENE_PHASE2_DEFEAT ->
                        t < 130 ? state.setAndContinue(CINEMATIC_KNEEL_OVERLOAD_ANIM)
                                : state.setAndContinue(CINEMATIC_RISE_LAUGH_ANIM);
                case SCENE_PHASE2_RETURN ->
                        t < 120 ? state.setAndContinue(CINEMATIC_METEOR_ARRIVAL_ANIM)
                                : state.setAndContinue(IDLE_ANIM);
                case SCENE_PHASE3_ASCENSION ->
                        t < 275 ? state.setAndContinue(CINEMATIC_ASCENSION_FLOAT_ANIM)
                                : state.setAndContinue(CINEMATIC_CROWN_EQUIP_ANIM);
                case SCENE_FINAL_DEFEAT -> {
                    if (t < 135) yield state.setAndContinue(IDLE_ANIM);
                    if (t < 340) yield state.setAndContinue(CINEMATIC_DEATH_COLLAPSE_ANIM);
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
