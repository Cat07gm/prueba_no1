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
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.DamageTypeTags;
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
import pruebano1.modid.ModEffects;
import pruebano1.modid.ModItem;
import pruebano1.modid.world.DrafteaCasinoManager;
import pruebano1.modid.world.DungeonProgressionState;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class AmloEntity extends HostileEntity implements GeoEntity {

    public static final int SPECIAL_NONE = 0;
    public static final int SPECIAL_MASACRES = 1;
    public static final int SPECIAL_ABRAZOS = 2;
    public static final int SPECIAL_BECAS = 3;
    public static final int SPECIAL_DESPENSA_DIF = 4;

    public static final int SPAWN_CINEMATIC_DURATION_TICKS = 140; // 7.0 s
    public static final int INTRO_SEQUENCE_TOTAL_TICKS = 185;
    public static final int LIMO_ARRIVE_START_TICK = 26;
    public static final int LIMO_PARK_TICK = 64;
    public static final int LIMO_DOOR_OPEN_TICK = 68;
    public static final int CACAHUATE_VOICE_TICK = 72;
    public static final int GRAB_PEANUT_ANIM_TICK = 112;
    public static final int PEANUT_PICKED_UP_TICK = 121;
    public static final int LIMO_DEPART_TICK = 125;

    public static final int VOICE_NONE = 0;
    public static final int VOICE_CACAHUATES = 1;
    public static final int VOICE_MASACRES = 2;

    private static final int ATTACK_GAP_TICKS = 40; // 2.0 s entre especiales
    private static final int MASACRES_CIRCLE_LOCK_TICKS = 24;
    private static final int MASACRES_DURATION_TICKS = 76;
    private static final double MASACRES_RADIUS = 4.5D;
    private static final int FISSURE_RESTORE_TICKS = 160;

    private static final int ABRAZOS_OPEN_TICKS = 20;
    private static final int ABRAZOS_END_HUG_TICK = 120;
    private static final int ABRAZOS_DURATION_TICKS = 132;
    private static final double ABRAZOS_PULL_RANGE = 50.0D;

    private static final int BECAS_DURATION_TICKS = 64;
    private static final int DESPENSA_FIRST_LAUNCH_TICK = 42;
    private static final int DESPENSA_SECOND_LAUNCH_TICK = 66;
    private static final int DESPENSA_DURATION_TICKS = 74;

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation SPAWN_INTRO_ANIM = RawAnimation.begin().thenPlay("spawn_intro");
    private static final RawAnimation CINEMATIC_GRAB_PEANUT_ANIM = RawAnimation.begin().thenPlay("cinematic_grab_peanut");
    private static final RawAnimation MASACRES_POINT_ANIM = RawAnimation.begin().thenPlay("masacres_point");
    private static final RawAnimation ABRAZOS_HUG_ANIM = RawAnimation.begin().thenPlay("abrazos_hug");
    private static final RawAnimation BECAS_CARDS_ANIM = RawAnimation.begin().thenPlay("becas_cards");
    private static final RawAnimation DESPENSA_DIF_ANIM = RawAnimation.begin().thenPlay("despensa_dif");

    private static final DustParticleEffect MASACRE_RED_DUST = new DustParticleEffect(0xDC2626, 1.45F);
    private static final DustParticleEffect MASACRE_AMBER_DUST = new DustParticleEffect(0xF59E0B, 1.35F);
    private static final DustParticleEffect ABRAZO_WARM_DUST = new DustParticleEffect(0xFBBF24, 1.25F);
    private static final DustParticleEffect DIF_MAGENTA_DUST = new DustParticleEffect(0xA21CAF, 1.55F);
    private static final DustParticleEffect DIF_WHITE_DUST = new DustParticleEffect(0xF8FAFC, 1.40F);

    private static final TrackedData<Boolean> MOVING = DataTracker.registerData(
            AmloEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Integer> ACTIVE_SPECIAL = DataTracker.registerData(
            AmloEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Integer> SPECIAL_TICKS = DataTracker.registerData(
            AmloEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Boolean> SHOWING_DESPENSA = DataTracker.registerData(
            AmloEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Integer> SPAWN_CINEMATIC_TICKS = DataTracker.registerData(
            AmloEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Integer> INTRO_SEQUENCE_TICKS = DataTracker.registerData(
            AmloEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Float> INTRO_ANCHOR_X = DataTracker.registerData(
            AmloEntity.class, TrackedDataHandlerRegistry.FLOAT
    );
    private static final TrackedData<Float> INTRO_ANCHOR_Y = DataTracker.registerData(
            AmloEntity.class, TrackedDataHandlerRegistry.FLOAT
    );
    private static final TrackedData<Float> INTRO_ANCHOR_Z = DataTracker.registerData(
            AmloEntity.class, TrackedDataHandlerRegistry.FLOAT
    );
    private static final TrackedData<Float> INTRO_YAW = DataTracker.registerData(
            AmloEntity.class, TrackedDataHandlerRegistry.FLOAT
    );
    private static final TrackedData<Integer> VOICE_SEQ = DataTracker.registerData(
            AmloEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Integer> VOICE_TYPE = DataTracker.registerData(
            AmloEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Integer> ESCAPE_SEQUENCE_TICKS = DataTracker.registerData(
            AmloEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Float> ESCAPE_LIMO_X = DataTracker.registerData(
            AmloEntity.class, TrackedDataHandlerRegistry.FLOAT
    );
    private static final TrackedData<Float> ESCAPE_LIMO_Y = DataTracker.registerData(
            AmloEntity.class, TrackedDataHandlerRegistry.FLOAT
    );
    private static final TrackedData<Float> ESCAPE_LIMO_Z = DataTracker.registerData(
            AmloEntity.class, TrackedDataHandlerRegistry.FLOAT
    );
    private static final TrackedData<Float> ESCAPE_YAW = DataTracker.registerData(
            AmloEntity.class, TrackedDataHandlerRegistry.FLOAT
    );

    private static final class SkyMissile {
        Vec3d pos;
        final Vec3d targetPos;
        final Vec3d velocity;
        int ticksLeft;

        SkyMissile(Vec3d pos, Vec3d targetPos, Vec3d velocity, int ticksLeft) {
            this.pos = pos;
            this.targetPos = targetPos;
            this.velocity = velocity;
            this.ticksLeft = ticksLeft;
        }
    }

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private final ServerBossBar bossBar = new ServerBossBar(
            Text.translatable("entity.prueba_no1.amlo"),
            BossBar.Color.YELLOW,
            BossBar.Style.NOTCHED_10
    );

    private int specialCooldown = 28;
    private int lastSpecialType = SPECIAL_NONE;
    private int scaledExtraPlayers = 0;
    private boolean spawnInitialized = false;

    // Estado de "Ahí están las masacres"
    @Nullable
    private Vec3d masacresCircleCenter = null;
    private final List<SkyMissile> activeSkyMissiles = new ArrayList<>();
    private final Map<BlockPos, BlockState> temporaryFissureBlocks = new HashMap<>();
    private int fissureRestoreTicks = 0;

    // Estado de "Abrazos no balazos"
    private final List<UUID> huggedPlayerUuids = new ArrayList<>();
    private double hugLookX = 0.0D;
    private double hugLookZ = 1.0D;

    // Estado de "Becas benito juarez"
    @Nullable
    private UUID becasTargetUuid = null;

    public AmloEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
        this.setPersistent();
        this.experiencePoints = 1200;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(MOVING, false);
        builder.add(ACTIVE_SPECIAL, SPECIAL_NONE);
        builder.add(SPECIAL_TICKS, 0);
        builder.add(SHOWING_DESPENSA, false);
        builder.add(SPAWN_CINEMATIC_TICKS, 0);
        builder.add(INTRO_SEQUENCE_TICKS, 0);
        builder.add(INTRO_ANCHOR_X, 0.0F);
        builder.add(INTRO_ANCHOR_Y, 0.0F);
        builder.add(INTRO_ANCHOR_Z, 0.0F);
        builder.add(INTRO_YAW, 0.0F);
        builder.add(VOICE_SEQ, 0);
        builder.add(VOICE_TYPE, VOICE_NONE);
        builder.add(ESCAPE_SEQUENCE_TICKS, 0);
        builder.add(ESCAPE_LIMO_X, 0.0F);
        builder.add(ESCAPE_LIMO_Y, 0.0F);
        builder.add(ESCAPE_LIMO_Z, 0.0F);
        builder.add(ESCAPE_YAW, 0.0F);
    }

    public static DefaultAttributeContainer.Builder createAmloAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 1100.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.28D)
                .add(EntityAttributes.ATTACK_DAMAGE, 0.0D)
                .add(EntityAttributes.ARMOR, 11.0D)
                .add(EntityAttributes.ARMOR_TOUGHNESS, 1.5D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.90D)
                .add(EntityAttributes.FOLLOW_RANGE, 64.0D)
                .add(EntityAttributes.STEP_HEIGHT, 1.2D);
    }

    @Override
    protected void initGoals() {
        // Sin MeleeAttackGoal: pelea únicamente con ataques especiales
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new LookAtEntityGoal(this, PlayerEntity.class, 48.0F));

        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true, BossScalingHelper::isValidCombatTarget));
    }

    @Override
    public boolean tryAttack(ServerWorld world, Entity target) {
        return false;
    }

    public int getActiveSpecial() {
        return this.dataTracker.get(ACTIVE_SPECIAL);
    }

    public boolean isShowingDespensa() {
        return this.dataTracker.get(SHOWING_DESPENSA);
    }

    public boolean isMovingClient() {
        return this.dataTracker.get(MOVING);
    }

    public boolean isInSpawnCinematic() {
        int ticks = this.dataTracker.get(SPAWN_CINEMATIC_TICKS);
        return ticks > 0 && ticks <= SPAWN_CINEMATIC_DURATION_TICKS;
    }

    public int getSpawnCinematicTicks() {
        return this.dataTracker.get(SPAWN_CINEMATIC_TICKS);
    }

    public boolean isIntroSequenceActive() {
        int ticks = this.dataTracker.get(INTRO_SEQUENCE_TICKS);
        return ticks > 0 && ticks <= INTRO_SEQUENCE_TOTAL_TICKS;
    }

    public int getIntroSequenceTicks() {
        return this.dataTracker.get(INTRO_SEQUENCE_TICKS);
    }

    public Vec3d getIntroAnchorPos() {
        return new Vec3d(
                this.dataTracker.get(INTRO_ANCHOR_X),
                this.dataTracker.get(INTRO_ANCHOR_Y),
                this.dataTracker.get(INTRO_ANCHOR_Z)
        );
    }

    public float getIntroYaw() {
        return this.dataTracker.get(INTRO_YAW);
    }

    public boolean isInEscapeCinematic() {
        int ticks = this.dataTracker.get(ESCAPE_SEQUENCE_TICKS);
        return ticks > 0 && ticks <= ESCAPE_TOTAL_TICKS;
    }

    public int getEscapeCinematicTicks() {
        return this.dataTracker.get(ESCAPE_SEQUENCE_TICKS);
    }

    public Vec3d getEscapeLimoPos() {
        return new Vec3d(
                this.dataTracker.get(ESCAPE_LIMO_X),
                this.dataTracker.get(ESCAPE_LIMO_Y),
                this.dataTracker.get(ESCAPE_LIMO_Z)
        );
    }

    public float getEscapeYaw() {
        return this.dataTracker.get(ESCAPE_YAW);
    }

    public int getVoiceSeq() {
        return this.dataTracker.get(VOICE_SEQ);
    }

    public int getVoiceType() {
        return this.dataTracker.get(VOICE_TYPE);
    }

    private void triggerVoice(int voiceType) {
        this.dataTracker.set(VOICE_TYPE, voiceType);
        this.dataTracker.set(VOICE_SEQ, this.dataTracker.get(VOICE_SEQ) + 1);
    }

    public void startEncounterIntro(ServerWorld world, double anchorX, double anchorY, double anchorZ) {
        this.spawnInitialized = true;
        float introYaw = MathHelper.wrapDegrees(this.getYaw());
        double yawRad = Math.toRadians(introYaw);
        double fx = -Math.sin(yawRad);
        double fz = Math.cos(yawRad);

        this.dataTracker.set(INTRO_ANCHOR_X, (float) anchorX);
        this.dataTracker.set(INTRO_ANCHOR_Y, (float) anchorY);
        this.dataTracker.set(INTRO_ANCHOR_Z, (float) anchorZ);
        this.dataTracker.set(INTRO_YAW, introYaw);
        this.dataTracker.set(SPAWN_CINEMATIC_TICKS, 1);
        this.dataTracker.set(INTRO_SEQUENCE_TICKS, 1);
        this.dataTracker.set(MOVING, false);

        this.bossBar.setVisible(false);
        this.specialCooldown = 28;
        this.getNavigation().stop();

        double amloStartX = anchorX - fx * 2.15D;
        double amloStartZ = anchorZ - fz * 2.15D;
        this.refreshPositionAndAngles(amloStartX, anchorY, amloStartZ, introYaw, 0.0F);
        this.setBodyYaw(introYaw);
        this.setHeadYaw(introYaw);
        this.setVelocity(Vec3d.ZERO);

        double pushX = anchorX + fx * 5.8D;
        double pushZ = anchorZ + fz * 5.8D;
        double pushY = findSurfaceY(world, MathHelper.floor(pushX), MathHelper.floor(anchorY), MathHelper.floor(pushZ));
        float lookYaw = MathHelper.wrapDegrees((float) (MathHelper.atan2(-fz, -fx) * (180.0D / Math.PI)) - 90.0F);
        for (ServerPlayerEntity sp : world.getPlayers(p ->
                BossScalingHelper.isValidCombatPlayer(p)
                        && p.squaredDistanceTo(anchorX, anchorY, anchorZ) <= 3.8D * 3.8D
        )) {
            sp.teleport(world, pushX, pushY, pushZ, Set.of(), lookYaw, 6.0F, true);
            sp.setVelocity(Vec3d.ZERO);
            sp.velocityModified = true;
        }

        world.playSound(null, anchorX, anchorY, anchorZ, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.HOSTILE, 0.7F, 1.5F);
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);

        if (!this.spawnInitialized) {
            double surfaceY = findSurfaceY(world, MathHelper.floor(this.getX()), MathHelper.floor(this.getY()), MathHelper.floor(this.getZ()));
            startEncounterIntro(world, this.getX(), surfaceY, this.getZ());
        }

        if (this.isInSpawnCinematic()) {
            tickSpawnCinematic(world);
            return;
        }

        if (this.escapeTicks > 0) {
            tickEscapeCinematic(world);
            return;
        }

        if (!this.bossBar.isVisible()) {
            this.bossBar.setVisible(true);
        }
        if (this.isIntroSequenceActive()) {
            tickDepartingLimoTrailer(world);
        }

        if (this.age % 20 == 0) {
            this.scaledExtraPlayers = BossScalingHelper.updateBossScaling(world, this, 68.0D);
        }

        this.bossBar.setPercent(Math.max(0.0F, this.getHealth() / this.getMaxHealth()));
        tickSkyMissiles(world);
        tickTemporaryFissureExpiry(world);

        LivingEntity target = resolveValidTarget(world);
        if (target == null) {
            this.dataTracker.set(MOVING, false);
            this.getNavigation().stop();
            if (this.getActiveSpecial() != SPECIAL_NONE) {
                endSpecialAttack();
            }
            return;
        }

        int active = this.getActiveSpecial();
        if (active == SPECIAL_NONE) {
            this.getLookControl().lookAt(target, 35.0F, 35.0F);
            updateTacticalMovement(target);
        } else {
            this.getNavigation().stop();
            if (active == SPECIAL_ABRAZOS) {
                float lockedYaw = (float) (MathHelper.atan2(this.hugLookZ, this.hugLookX) * (180.0D / Math.PI)) - 90.0F;
                this.setYaw(lockedYaw);
                this.setBodyYaw(lockedYaw);
                this.setHeadYaw(lockedYaw);
            } else {
                this.getLookControl().lookAt(target, 35.0F, 35.0F);
            }
        }

        boolean moved = this.getVelocity().horizontalLengthSquared() > 0.0025D || !this.getNavigation().isIdle();
        this.dataTracker.set(MOVING, active == SPECIAL_NONE && moved);

        tickSpecialAttacks(world, target);
    }

    private void tickSpawnCinematic(ServerWorld world) {
        int tick = this.getSpawnCinematicTicks();
        int seq = this.getIntroSequenceTicks();

        double anchorX = this.dataTracker.get(INTRO_ANCHOR_X);
        double anchorY = this.dataTracker.get(INTRO_ANCHOR_Y);
        double anchorZ = this.dataTracker.get(INTRO_ANCHOR_Z);
        float introYaw = this.dataTracker.get(INTRO_YAW);
        double yawRad = Math.toRadians(introYaw);
        double fx = -Math.sin(yawRad);
        double fz = Math.cos(yawRad);

        double startX = anchorX - fx * 2.15D;
        double startZ = anchorZ - fz * 2.15D;
        double grabX = anchorX - fx * 0.55D;
        double grabZ = anchorZ - fz * 0.55D;

        this.getNavigation().stop();
        this.setVelocity(Vec3d.ZERO);

        if (tick < LIMO_DOOR_OPEN_TICK) {
            this.setPosition(startX, anchorY, startZ);
            this.setYaw(introYaw);
            this.setBodyYaw(introYaw);
            this.setHeadYaw(introYaw);
            this.dataTracker.set(MOVING, false);

            if (tick == 58) {
                world.playSound(null, anchorX - fx * 3.15D, anchorY, anchorZ - fz * 3.15D,
                        SoundEvents.BLOCK_ANVIL_STEP, SoundCategory.HOSTILE, 0.7F, 0.6F);
                world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        anchorX - fx * 3.15D, anchorY + 0.15D, anchorZ - fz * 3.15D,
                        10, 1.1D, 0.08D, 0.5D, 0.02D);
            }
            if (tick == 66) {
                world.playSound(null, startX, anchorY + 0.6D, startZ,
                        SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN, SoundCategory.HOSTILE, 1.0F, 0.85F);
            }
        } else if (tick < CACAHUATE_VOICE_TICK) {
            this.setPosition(startX, anchorY, startZ);
            this.setYaw(introYaw);
            this.setBodyYaw(introYaw);
            this.setHeadYaw(introYaw);
            this.dataTracker.set(MOVING, false);
        } else if (tick <= 110) {
            if (tick == CACAHUATE_VOICE_TICK) {
                triggerVoice(VOICE_CACAHUATES);
            }
            double u = (tick - CACAHUATE_VOICE_TICK) / (double) (110 - CACAHUATE_VOICE_TICK);
            double curX = MathHelper.lerp(u, startX, grabX);
            double curZ = MathHelper.lerp(u, startZ, grabZ);
            this.setPosition(curX, anchorY, curZ);
            this.setYaw(introYaw);
            this.setBodyYaw(introYaw);
            this.setHeadYaw(introYaw);
            this.getLookControl().lookAt(anchorX, anchorY + 0.15D, anchorZ);
            this.dataTracker.set(MOVING, true);
        } else {
            this.setPosition(grabX, anchorY, grabZ);
            this.setYaw(introYaw);
            this.setBodyYaw(introYaw);
            this.setHeadYaw(introYaw);
            this.dataTracker.set(MOVING, false);

            if (tick == GRAB_PEANUT_ANIM_TICK) {
                this.triggerAnim("actionController", "cinematic_grab_peanut");
            }
            if (tick == PEANUT_PICKED_UP_TICK) {
                world.playSound(null, anchorX, anchorY + 0.2D, anchorZ,
                        SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.HOSTILE, 1.2F, 1.1F);
                world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, anchorX, anchorY + 0.2D, anchorZ, 10, 0.25D, 0.2D, 0.25D, 0.04D);
                world.spawnParticles(ABRAZO_WARM_DUST, anchorX, anchorY + 0.2D, anchorZ, 8, 0.22D, 0.15D, 0.22D, 0.02D);
            }
            if (tick == 122) {
                world.playSound(null, startX, anchorY + 0.6D, startZ,
                        SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.HOSTILE, 1.0F, 0.9F);
            }
            if (tick == LIMO_DEPART_TICK) {
                world.playSound(null, anchorX - fx * 3.15D, anchorY + 0.4D, anchorZ - fz * 3.15D,
                        SoundEvents.ENTITY_MINECART_RIDING, SoundCategory.HOSTILE, 1.1F, 1.2F);
            }
            if (tick >= LIMO_DEPART_TICK && tick % 2 == 0) {
                spawnLimoDepartureSmoke(world, seq > 0 ? seq : tick);
            }
        }

        if (tick >= SPAWN_CINEMATIC_DURATION_TICKS) {
            this.dataTracker.set(SPAWN_CINEMATIC_TICKS, 0);
            this.dataTracker.set(INTRO_SEQUENCE_TICKS, SPAWN_CINEMATIC_DURATION_TICKS + 1);
            this.dataTracker.set(MOVING, false);
            this.bossBar.setVisible(true);
            this.specialCooldown = 24;
        } else {
            this.dataTracker.set(SPAWN_CINEMATIC_TICKS, tick + 1);
            this.dataTracker.set(INTRO_SEQUENCE_TICKS, seq > 0 ? seq + 1 : tick + 1);
        }
    }

    private void tickDepartingLimoTrailer(ServerWorld world) {
        int seq = this.getIntroSequenceTicks();
        if (seq <= 0) {
            return;
        }
        if (seq >= LIMO_DEPART_TICK && seq <= INTRO_SEQUENCE_TOTAL_TICKS && seq % 2 == 0) {
            spawnLimoDepartureSmoke(world, seq);
        }
        if (seq >= INTRO_SEQUENCE_TOTAL_TICKS) {
            this.dataTracker.set(INTRO_SEQUENCE_TICKS, 0);
        } else {
            this.dataTracker.set(INTRO_SEQUENCE_TICKS, seq + 1);
        }
    }

    private void spawnLimoDepartureSmoke(ServerWorld world, int seqTick) {
        double anchorX = this.dataTracker.get(INTRO_ANCHOR_X);
        double anchorY = this.dataTracker.get(INTRO_ANCHOR_Y);
        double anchorZ = this.dataTracker.get(INTRO_ANCHOR_Z);
        double yawRad = Math.toRadians(this.dataTracker.get(INTRO_YAW));
        double fx = -Math.sin(yawRad);
        double fz = Math.cos(yawRad);
        double dirX = fz;
        double dirZ = -fx;

        double raw = MathHelper.clamp((seqTick - LIMO_DEPART_TICK) / (double) (INTRO_SEQUENCE_TOTAL_TICKS - LIMO_DEPART_TICK), 0.0D, 1.0D);
        double accel = raw * raw * (0.45D + 1.55D * raw);
        double s = 0.95D + accel * 23.0D;

        double bx = anchorX - fx * 3.15D + dirX * (s - 3.1D);
        double bz = anchorZ - fz * 3.15D + dirZ * (s - 3.1D);
        world.spawnParticles(ParticleTypes.SMOKE, bx, anchorY + 0.25D, bz, 3, 0.25D, 0.08D, 0.25D, 0.02D);
        if (seqTick <= LIMO_DEPART_TICK + 16) {
            world.spawnParticles(ParticleTypes.CLOUD, bx + dirX * 0.8D, anchorY + 0.12D, bz + dirZ * 0.8D, 2, 0.2D, 0.05D, 0.2D, 0.01D);
        }
    }

    @Nullable
    private LivingEntity resolveValidTarget(ServerWorld world) {
        LivingEntity target = this.getTarget();
        if (BossScalingHelper.isValidCombatPlayer(target)) {
            return target;
        }
        this.setTarget(null);
        PlayerEntity nearest = BossScalingHelper.findClosestValidPlayer(world, this, 64.0D);
        if (nearest != null) {
            this.setTarget(nearest);
            return nearest;
        }
        return null;
    }

    private List<ServerPlayerEntity> collectFightPlayers(ServerWorld world, double range) {
        double maxSq = range * range;
        return world.getPlayers(p ->
                BossScalingHelper.isValidCombatPlayer(p)
                        && p.squaredDistanceTo(this) <= maxSq
        );
    }

    private void updateTacticalMovement(LivingEntity target) {
        if ((this.age + this.getId()) % 5 != 0 && !this.getNavigation().isIdle()) {
            return;
        }
        double distSq = this.squaredDistanceTo(target);
        if (distSq > 14.0D * 14.0D) {
            this.getNavigation().startMovingTo(target, 1.05D);
        } else if (distSq < 5.0D * 5.0D) {
            Vec3d away = this.getPos().subtract(target.getPos());
            Vec3d horiz = new Vec3d(away.x, 0.0D, away.z);
            if (horiz.lengthSquared() < 0.01D) {
                horiz = new Vec3d(1.0D, 0.0D, 0.0D);
            } else {
                horiz = horiz.normalize();
            }
            this.getNavigation().startMovingTo(
                    this.getX() + horiz.x * 5.5D,
                    this.getY(),
                    this.getZ() + horiz.z * 5.5D,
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
                case SPECIAL_MASACRES -> startMasacresAttack(world, target);
                case SPECIAL_ABRAZOS -> startAbrazosAttack(world, target);
                case SPECIAL_BECAS -> startBecasAttack(world, target);
                default -> startDespensaAttack(world, target);
            }
            return;
        }

        if (active == SPECIAL_MASACRES) {
            tickMasacresAttack(world);
        } else if (active == SPECIAL_ABRAZOS) {
            tickAbrazosAttack(world);
        } else if (active == SPECIAL_BECAS) {
            tickBecasAttack(world);
        } else if (active == SPECIAL_DESPENSA_DIF) {
            tickDespensaAttack(world, target);
        }
    }

    private int chooseNextSpecial() {
        int[] candidates = {SPECIAL_MASACRES, SPECIAL_ABRAZOS, SPECIAL_BECAS, SPECIAL_DESPENSA_DIF};
        int start = this.random.nextInt(candidates.length);
        for (int i = 0; i < candidates.length; i++) {
            int pick = candidates[(start + i) % candidates.length];
            if (pick != this.lastSpecialType) {
                return pick;
            }
        }
        return SPECIAL_MASACRES;
    }

    private void endSpecialAttack() {
        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NONE);
        this.dataTracker.set(SPECIAL_TICKS, 0);
        this.dataTracker.set(SHOWING_DESPENSA, false);
        this.masacresCircleCenter = null;
        this.huggedPlayerUuids.clear();
        this.becasTargetUuid = null;
    }

    // ATAQUE ESPECIAL 1: "Ahí están las masacres"
    private void startMasacresAttack(ServerWorld world, LivingEntity fallbackTarget) {
        this.lastSpecialType = SPECIAL_MASACRES;
        List<ServerPlayerEntity> candidates = collectFightPlayers(world, 52.0D);
        LivingEntity chosen = candidates.isEmpty()
                ? fallbackTarget
                : candidates.get(this.random.nextInt(candidates.size()));

        int surfaceY = findSurfaceY(world, MathHelper.floor(chosen.getX()), MathHelper.floor(chosen.getY()), MathHelper.floor(chosen.getZ()));
        this.masacresCircleCenter = new Vec3d(chosen.getX(), surfaceY + 0.05D, chosen.getZ());

        this.getLookControl().lookAt(chosen, 90.0F, 45.0F);
        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_MASACRES);
        this.dataTracker.set(SPECIAL_TICKS, 1);
        this.dataTracker.set(SHOWING_DESPENSA, false);
        this.triggerAnim("actionController", "masacres_point");
        triggerVoice(VOICE_MASACRES);
    }

    private void tickMasacresAttack(ServerWorld world) {
        int ticks = this.dataTracker.get(SPECIAL_TICKS);
        Vec3d center = this.masacresCircleCenter;
        if (center == null) {
            endSpecialAttack();
            this.specialCooldown = ATTACK_GAP_TICKS;
            return;
        }

        if (ticks <= 65 && ticks % 2 == 0) {
            for (int i = 0; i < 18; i++) {
                double a = i * (Math.PI * 2.0D / 18.0D) + ticks * 0.12D;
                double px = center.x + Math.cos(a) * MASACRES_RADIUS;
                double pz = center.z + Math.sin(a) * MASACRES_RADIUS;
                world.spawnParticles(MASACRE_RED_DUST, px, center.y + 0.15D, pz, 1, 0.02D, 0.02D, 0.02D, 0.0D);
            }
            world.spawnParticles(MASACRE_AMBER_DUST, center.x, center.y + 0.2D, center.z, 2, 0.6D, 0.05D, 0.6D, 0.01D);
        }

        if (ticks == 25 || ticks == 37 || ticks == 49 || ticks == 61) {
            spawnMissileSalvo(world, center, 4);
        }

        if (ticks == 72) {
            createSmallGroundFissure(world, center);
        }

        if (ticks >= MASACRES_DURATION_TICKS) {
            endSpecialAttack();
            this.specialCooldown = ATTACK_GAP_TICKS;
        } else {
            this.dataTracker.set(SPECIAL_TICKS, ticks + 1);
        }
    }

    private void spawnMissileSalvo(ServerWorld world, Vec3d circleCenter, int count) {
        world.playSound(null, circleCenter.x, circleCenter.y + 8.0D, circleCenter.z,
                SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, SoundCategory.HOSTILE, 1.4F, 0.65F);
        for (int i = 0; i < count; i++) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double rad = Math.sqrt(this.random.nextDouble()) * (MASACRES_RADIUS - 0.5D);
            double tx = circleCenter.x + Math.cos(angle) * rad;
            double tz = circleCenter.z + Math.sin(angle) * rad;
            double ty = circleCenter.y;
            Vec3d targetPos = new Vec3d(tx, ty, tz);
            Vec3d startPos = new Vec3d(
                    tx + (this.random.nextDouble() - 0.5D) * 4.5D,
                    ty + 24.0D + this.random.nextDouble() * 4.0D,
                    tz + (this.random.nextDouble() - 0.5D) * 4.5D
            );
            int travelTicks = 10;
            Vec3d vel = targetPos.subtract(startPos).multiply(1.0D / travelTicks);
            this.activeSkyMissiles.add(new SkyMissile(startPos, targetPos, vel, travelTicks));
        }
    }

    private void tickSkyMissiles(ServerWorld world) {
        if (this.activeSkyMissiles.isEmpty()) {
            return;
        }
        float dmgMult = BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
        Iterator<SkyMissile> it = this.activeSkyMissiles.iterator();
        while (it.hasNext()) {
            SkyMissile missile = it.next();
            missile.pos = missile.pos.add(missile.velocity);
            missile.ticksLeft--;

            world.spawnParticles(ParticleTypes.FLAME, missile.pos.x, missile.pos.y, missile.pos.z, 4, 0.08D, 0.08D, 0.08D, 0.02D);
            world.spawnParticles(ParticleTypes.LARGE_SMOKE, missile.pos.x, missile.pos.y + 0.3D, missile.pos.z, 3, 0.1D, 0.1D, 0.1D, 0.02D);
            world.spawnParticles(MASACRE_AMBER_DUST, missile.pos.x, missile.pos.y, missile.pos.z, 2, 0.1D, 0.1D, 0.1D, 0.01D);

            if (missile.ticksLeft <= 0) {
                Vec3d impact = missile.targetPos;
                world.playSound(null, impact.x, impact.y, impact.z,
                        SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.35F, 0.90F);
                world.spawnParticles(ParticleTypes.EXPLOSION, impact.x, impact.y + 0.5D, impact.z, 2, 0.35D, 0.2D, 0.35D, 0.0D);
                world.spawnParticles(ParticleTypes.FLAME, impact.x, impact.y + 0.4D, impact.z, 18, 0.8D, 0.5D, 0.8D, 0.09D);
                world.spawnParticles(ParticleTypes.LARGE_SMOKE, impact.x, impact.y + 0.6D, impact.z, 10, 0.7D, 0.6D, 0.7D, 0.04D);

                for (ServerPlayerEntity player : collectFightPlayers(world, 64.0D)) {
                    double dist = Math.sqrt(player.squaredDistanceTo(impact.x, impact.y + 0.5D, impact.z));
                    if (dist > 3.2D) {
                        continue;
                    }
                    float falloff = (float) Math.max(0.50D, 1.0D - (dist / 3.8D));
                    player.damage(world, world.getDamageSources().mobAttack(this), 14.5F * falloff * dmgMult);
                    player.damage(world, world.getDamageSources().indirectMagic(this, this), 4.0F * falloff * dmgMult);

                    Vec3d diff = player.getPos().subtract(impact);
                    Vec3d horiz = new Vec3d(diff.x, 0.0D, diff.z);
                    horiz = horiz.lengthSquared() < 0.01D ? new Vec3d(1.0D, 0.0D, 0.0D) : horiz.normalize();
                    player.addVelocity(horiz.x * 0.75D * falloff, 0.38D * falloff, horiz.z * 0.75D * falloff);
                    player.velocityModified = true;
                    player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
                }
                it.remove();
            }
        }
    }

    private void createSmallGroundFissure(ServerWorld world, Vec3d center) {
        restoreTemporaryFissureBlocks(world);
        int cx = MathHelper.floor(center.x);
        int cz = MathHelper.floor(center.z);
        int approxY = MathHelper.floor(center.y) - 1;

        int[][] offsets = {
                {-2, -1}, {-1, -1}, {0, 0}, {1, 0}, {1, 1}, {2, 1}, {3, 2}
        };
        for (int i = 0; i < offsets.length; i++) {
            int bx = cx + offsets[i][0];
            int bz = cz + offsets[i][1];
            int topY = findSurfaceY(world, bx, approxY + 1, bz) - 1;
            BlockPos pos = new BlockPos(bx, topY, bz);
            if (!canMutateFissureBlock(world, pos)) {
                continue;
            }
            BlockState oldState = world.getBlockState(pos);
            BlockState crackedState = (i % 3 == 1)
                    ? Blocks.POLISHED_BLACKSTONE_SLAB.getDefaultState()
                    : Blocks.CRACKED_STONE_BRICKS.getDefaultState();
            if (world.setBlockState(pos, crackedState, Block.NOTIFY_ALL)) {
                this.temporaryFissureBlocks.put(pos.toImmutable(), oldState);
                world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, bx + 0.5D, topY + 1.1D, bz + 0.5D, 3, 0.2D, 0.15D, 0.2D, 0.02D);
            }
        }
        if (!this.temporaryFissureBlocks.isEmpty()) {
            this.fissureRestoreTicks = FISSURE_RESTORE_TICKS;
        }
    }

    private boolean canMutateFissureBlock(ServerWorld world, BlockPos pos) {
        if (!world.isChunkLoaded(pos) || DrafteaCasinoManager.isProtectedBlock(world, pos)) {
            return false;
        }
        if (world.getBlockEntity(pos) != null) {
            return false;
        }
        BlockState state = world.getBlockState(pos);
        if (state.isAir() || state.isLiquid() || state.getHardness(world, pos) < 0.0F) {
            return false;
        }
        return !state.isOf(ModBlocks.AMLO_STATUE)
                && !state.isOf(ModBlocks.CASILLA_ELECTORAL)
                && !state.isOf(ModBlocks.JEFRI_MAILBOX)
                && !state.isOf(ModBlocks.WHITE_HOUSE_MAILBOX)
                && !state.isOf(ModBlocks.PODCAST_CASSETTE);
    }

    private void tickTemporaryFissureExpiry(ServerWorld world) {
        if (this.temporaryFissureBlocks.isEmpty()) {
            this.fissureRestoreTicks = 0;
            return;
        }
        if (this.fissureRestoreTicks > 0) {
            this.fissureRestoreTicks--;
            return;
        }
        restoreTemporaryFissureBlocks(world);
    }

    private void restoreTemporaryFissureBlocks(ServerWorld world) {
        if (this.temporaryFissureBlocks.isEmpty()) {
            return;
        }
        for (Map.Entry<BlockPos, BlockState> entry : this.temporaryFissureBlocks.entrySet()) {
            BlockPos pos = entry.getKey();
            if (!world.isChunkLoaded(pos)) {
                continue;
            }
            BlockState current = world.getBlockState(pos);
            if (current.isOf(Blocks.CRACKED_STONE_BRICKS) || current.isOf(Blocks.POLISHED_BLACKSTONE_SLAB)) {
                world.setBlockState(pos, entry.getValue(), Block.NOTIFY_ALL);
            }
        }
        this.temporaryFissureBlocks.clear();
        this.fissureRestoreTicks = 0;
    }

    // ATAQUE ESPECIAL 2: "Abrazos no balazos"
    private void startAbrazosAttack(ServerWorld world, LivingEntity primaryTarget) {
        this.lastSpecialType = SPECIAL_ABRAZOS;
        this.huggedPlayerUuids.clear();

        Vec3d look = primaryTarget.getPos().subtract(this.getPos());
        Vec3d horiz = new Vec3d(look.x, 0.0D, look.z);
        if (horiz.lengthSquared() < 0.001D) {
            double yawRad = Math.toRadians(this.getYaw() + 90.0D);
            horiz = new Vec3d(Math.cos(yawRad), 0.0D, Math.sin(yawRad));
        } else {
            horiz = horiz.normalize();
        }
        this.hugLookX = horiz.x;
        this.hugLookZ = horiz.z;

        for (ServerPlayerEntity player : collectFightPlayers(world, ABRAZOS_PULL_RANGE)) {
            Vec3d toPlayer = player.getPos().subtract(this.getPos());
            Vec3d toPlayerHoriz = new Vec3d(toPlayer.x, 0.0D, toPlayer.z);
            double dist = toPlayerHoriz.length();
            if (dist <= 4.0D) {
                this.huggedPlayerUuids.add(player.getUuid());
                continue;
            }
            double dot = toPlayerHoriz.normalize().dotProduct(horiz);
            if (dot >= 0.25D) {
                this.huggedPlayerUuids.add(player.getUuid());
            }
        }
        if (this.huggedPlayerUuids.isEmpty() && primaryTarget instanceof ServerPlayerEntity sp) {
            this.huggedPlayerUuids.add(sp.getUuid());
        }

        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_ABRAZOS);
        this.dataTracker.set(SPECIAL_TICKS, 1);
        this.dataTracker.set(SHOWING_DESPENSA, false);
        this.triggerAnim("actionController", "abrazos_hug");

        world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, SoundCategory.HOSTILE, 1.35F, 1.0F);
    }

    private void tickAbrazosAttack(ServerWorld world) {
        int ticks = this.dataTracker.get(SPECIAL_TICKS);
        Vec3d hugCenter = new Vec3d(
                this.getX() + this.hugLookX * 1.65D,
                this.getY(),
                this.getZ() + this.hugLookZ * 1.65D
        );

        if (ticks <= ABRAZOS_END_HUG_TICK) {
            boolean huggingPhase = ticks > ABRAZOS_OPEN_TICKS;
            boolean hitTick = huggingPhase && ((ticks - ABRAZOS_OPEN_TICKS) % 6 == 3);
            float dmgMult = BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);

            for (UUID uuid : this.huggedPlayerUuids) {
                PlayerEntity raw = world.getPlayerByUuid(uuid);
                if (!(raw instanceof ServerPlayerEntity player) || !BossScalingHelper.isValidCombatPlayer(player)) {
                    continue;
                }

                Vec3d diff = hugCenter.subtract(player.getPos());
                double dist = diff.length();
                if (ticks <= ABRAZOS_OPEN_TICKS) {
                    // Atraer progresivamente hacia enfrente mientras abre los brazos
                    Vec3d pull = diff.multiply(0.18D);
                    player.setVelocity(
                            MathHelper.clamp(pull.x, -1.65D, 1.65D),
                            MathHelper.clamp(pull.y + 0.08D, -0.3D, 0.55D),
                            MathHelper.clamp(pull.z, -1.65D, 1.65D)
                    );
                } else {
                    if (dist > 2.2D) {
                        Vec3d pull = diff.multiply(0.32D);
                        player.setVelocity(
                                MathHelper.clamp(pull.x, -1.8D, 1.8D),
                                MathHelper.clamp(pull.y + 0.05D, -0.35D, 0.55D),
                                MathHelper.clamp(pull.z, -1.8D, 1.8D)
                        );
                    } else {
                        player.setVelocity(diff.x * 0.25D, 0.0D, diff.z * 0.25D);
                    }
                }
                player.fallDistance = 0.0F;
                player.velocityModified = true;
                player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));

                if (hitTick && dist <= 3.6D) {
                    // Limpiar i-frames para garantizar hits cada 0.3 s (6 ticks) durante 5 s
                    player.timeUntilRegen = 0;
                    player.hurtTime = 0;
                    player.damage(world, world.getDamageSources().mobAttack(this), 2.8F * dmgMult);
                    world.spawnParticles(ParticleTypes.HEART, player.getX(), player.getBodyY(0.75D), player.getZ(), 2, 0.3D, 0.3D, 0.3D, 0.02D);
                    world.spawnParticles(ABRAZO_WARM_DUST, player.getX(), player.getBodyY(0.5D), player.getZ(), 4, 0.3D, 0.3D, 0.3D, 0.02D);
                }
            }

            if (hitTick) {
                world.playSound(null, hugCenter.x, hugCenter.y + 1.0D, hugCenter.z,
                        SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, SoundCategory.HOSTILE, 0.9F, 1.15F);
            }
        } else if (ticks == ABRAZOS_END_HUG_TICK + 1) {
            for (UUID uuid : this.huggedPlayerUuids) {
                PlayerEntity raw = world.getPlayerByUuid(uuid);
                if (!(raw instanceof ServerPlayerEntity player) || !BossScalingHelper.isValidCombatPlayer(player)) {
                    continue;
                }
                player.addStatusEffect(new StatusEffectInstance(ModEffects.JE_JE_EFFECT, 20 * 15, 0, false, true, true), this);
                player.setVelocity(this.hugLookX * 0.95D, 0.35D, this.hugLookZ * 0.95D);
                player.velocityModified = true;
                player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
                world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getBodyY(0.7D), player.getZ(), 14, 0.45D, 0.5D, 0.45D, 0.05D);
            }
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_VILLAGER_YES, SoundCategory.HOSTILE, 1.4F, 0.95F);
        }

        if (ticks >= ABRAZOS_DURATION_TICKS) {
            endSpecialAttack();
            this.specialCooldown = ATTACK_GAP_TICKS;
        } else {
            this.dataTracker.set(SPECIAL_TICKS, ticks + 1);
        }
    }

    // ATAQUE ESPECIAL 3: "Becas benito juarez"
    private void startBecasAttack(ServerWorld world, LivingEntity fallbackTarget) {
        this.lastSpecialType = SPECIAL_BECAS;
        List<ServerPlayerEntity> candidates = collectFightPlayers(world, 56.0D);
        LivingEntity chosen = candidates.isEmpty()
                ? fallbackTarget
                : candidates.get(this.random.nextInt(candidates.size()));
        this.becasTargetUuid = chosen.getUuid();

        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_BECAS);
        this.dataTracker.set(SPECIAL_TICKS, 1);
        this.dataTracker.set(SHOWING_DESPENSA, false);
        this.triggerAnim("actionController", "becas_cards");

        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.HOSTILE, 1.4F, 0.95F);
    }

    private void tickBecasAttack(ServerWorld world) {
        int ticks = this.dataTracker.get(SPECIAL_TICKS);
        float dmgMult = BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);

        if (ticks == 10 || ticks == 16 || ticks == 22 || ticks == 28 || ticks == 34) {
            LivingEntity aim = resolveBecasTarget(world);
            if (aim != null) {
                fireTargetedBienestarSalvo(world, aim, 11.5F * dmgMult);
            }
        } else if (ticks == 44 || ticks == 56) {
            fireOmnidirectionalBienestarCards(world, 18, 11.5F * dmgMult);
        }

        if (ticks >= BECAS_DURATION_TICKS) {
            endSpecialAttack();
            this.specialCooldown = ATTACK_GAP_TICKS;
        } else {
            this.dataTracker.set(SPECIAL_TICKS, ticks + 1);
        }
    }

    @Nullable
    private LivingEntity resolveBecasTarget(ServerWorld world) {
        if (this.becasTargetUuid != null) {
            PlayerEntity p = world.getPlayerByUuid(this.becasTargetUuid);
            if (BossScalingHelper.isValidCombatPlayer(p)) {
                return p;
            }
        }
        return resolveValidTarget(world);
    }

    private void fireTargetedBienestarSalvo(ServerWorld world, LivingEntity aim, float damage) {
        Vec3d origin = new Vec3d(this.getX(), this.getBodyY(0.70D), this.getZ());
        Vec3d targetPos = new Vec3d(aim.getX(), aim.getBodyY(0.50D), aim.getZ());
        Vec3d dir = targetPos.subtract(origin).normalize();

        for (int spreadIdx = -1; spreadIdx <= 1; spreadIdx++) {
            double yawOffset = spreadIdx * 0.10D;
            double cos = Math.cos(yawOffset);
            double sin = Math.sin(yawOffset);
            Vec3d shotDir = new Vec3d(dir.x * cos - dir.z * sin, dir.y, dir.x * sin + dir.z * cos);

            BienestarCardProjectileEntity card = new BienestarCardProjectileEntity(
                    world, this, new ItemStack(ModItem.BIENESTAR_CARD), damage
            );
            card.setPosition(origin.x + shotDir.x * 0.8D, origin.y, origin.z + shotDir.z * 0.8D);
            card.setVelocity(shotDir.x, shotDir.y, shotDir.z, 1.85F, 1.5F);
            world.spawnEntity(card);
        }

        world.playSound(null, this.getX(), this.getY() + 1.2D, this.getZ(),
                SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.HOSTILE, 1.25F, 1.15F);
    }

    private void fireOmnidirectionalBienestarCards(ServerWorld world, int count, float damage) {
        Vec3d origin = new Vec3d(this.getX(), this.getBodyY(0.72D), this.getZ());
        double phase = (this.age % 2 == 0) ? 0.0D : (Math.PI / count);
        for (int i = 0; i < count; i++) {
            double angle = phase + i * ((Math.PI * 2.0D) / count);
            double dx = Math.cos(angle);
            double dz = Math.sin(angle);
            BienestarCardProjectileEntity card = new BienestarCardProjectileEntity(
                    world, this, new ItemStack(ModItem.BIENESTAR_CARD), damage
            );
            card.setPosition(origin.x + dx * 0.9D, origin.y, origin.z + dz * 0.9D);
            card.setVelocity(dx, 0.03D, dz, 1.65F, 0.5F);
            world.spawnEntity(card);
        }
        world.playSound(null, this.getX(), this.getY() + 1.2D, this.getZ(),
                SoundEvents.ENTITY_EVOKER_CAST_SPELL, SoundCategory.HOSTILE, 1.4F, 1.15F);
    }

    // ATAQUE ESPECIAL 4: "Despensa del DIF"
    private void startDespensaAttack(ServerWorld world, LivingEntity target) {
        this.lastSpecialType = SPECIAL_DESPENSA_DIF;
        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_DESPENSA_DIF);
        this.dataTracker.set(SPECIAL_TICKS, 1);
        this.dataTracker.set(SHOWING_DESPENSA, true);
        this.triggerAnim("actionController", "despensa_dif");

        world.playSound(null, this.getX(), this.getY() + 2.0D, this.getZ(),
                SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.HOSTILE, 1.5F, 0.95F);
    }

    private void tickDespensaAttack(ServerWorld world, LivingEntity target) {
        int ticks = this.dataTracker.get(SPECIAL_TICKS);

        boolean chargingSecond = ticks > DESPENSA_FIRST_LAUNCH_TICK && ticks < DESPENSA_SECOND_LAUNCH_TICK;
        boolean chargingFirst = ticks < DESPENSA_FIRST_LAUNCH_TICK;
        this.dataTracker.set(SHOWING_DESPENSA, chargingFirst || chargingSecond);

        if ((chargingFirst || chargingSecond) && ticks % 2 == 0) {
            world.spawnParticles(DIF_MAGENTA_DUST, this.getX(), this.getY() + 3.1D, this.getZ(), 5, 0.8D, 0.5D, 0.8D, 0.03D);
            world.spawnParticles(DIF_WHITE_DUST, this.getX(), this.getY() + 3.1D, this.getZ(), 4, 0.7D, 0.45D, 0.7D, 0.02D);
        }

        if (ticks == DESPENSA_FIRST_LAUNCH_TICK || ticks == DESPENSA_SECOND_LAUNCH_TICK) {
            launchDespensaDifProjectile(world, target);
            if (ticks == DESPENSA_FIRST_LAUNCH_TICK) {
                this.triggerAnim("actionController", "despensa_dif");
            }
        }

        if (ticks >= DESPENSA_DURATION_TICKS) {
            endSpecialAttack();
            this.specialCooldown = ATTACK_GAP_TICKS;
        } else {
            this.dataTracker.set(SPECIAL_TICKS, ticks + 1);
        }
    }

    private void launchDespensaDifProjectile(ServerWorld world, LivingEntity target) {
        double startX = this.getX();
        double startY = this.getY() + 2.9D;
        double startZ = this.getZ();

        float dmgMult = BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
        DespensaDifProjectileEntity boxProj = new DespensaDifProjectileEntity(world, this, 24.0F * dmgMult);
        boxProj.setPosition(startX, startY, startZ);

        double dx = target.getX() - startX;
        double dy = target.getBodyY(0.45D) - startY;
        double dz = target.getZ() - startZ;
        boxProj.setVelocity(dx, dy, dz, 1.75F, 0.0F);
        world.spawnEntity(boxProj);

        world.playSound(null, startX, startY, startZ,
                SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.HOSTILE, 1.6F, 0.90F);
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

    // Configuración de botín
    @Override
    public boolean canTarget(LivingEntity target) {
        if (target instanceof AmloEntity
                || target instanceof ClaudiaSheinbaumEntity
                || target instanceof PibbleEntity
                || target.getCommandTags().contains(ClaudiaSheinbaumEntity.CLAUDIA_SUMMON_TAG)) {
            return false;
        }
        return super.canTarget(target);
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.damage(world, source, amount);
        }
        if (this.isInSpawnCinematic() || this.escapeTicks > 0) {
            return false;
        }
        if (source.isOf(DamageTypes.FALL) || source.isOf(DamageTypes.IN_WALL)) {
            return false;
        }
        Entity attacker = source.getAttacker();
        if (attacker == null && source.getSource() instanceof ProjectileEntity projectile) {
            attacker = projectile.getOwner();
        }
        if (attacker instanceof AmloEntity
                || attacker instanceof ClaudiaSheinbaumEntity
                || (attacker != null && attacker.getCommandTags().contains(ClaudiaSheinbaumEntity.CLAUDIA_SUMMON_TAG))) {
            return false;
        }
        boolean hit = super.damage(world, source, amount);
        // En vez de morir, AMLO se queda con 1 de vida y huye en su limusina (cinemática de escape).
        if (this.isAlive() && this.getHealth() <= 1.0F && this.escapeTicks == 0) {
            startEscapeCinematic(world);
        }
        return hit;
    }

    @Override
    protected void applyDamage(ServerWorld world, DamageSource source, float amount) {
        if (!source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY) && this.escapeTicks == 0) {
            float hp = this.getHealth();
            // Nunca baja de 1 por daño normal: la "muerte" la reemplaza la huida.
            amount = Math.min(amount, Math.max(0.0F, hp - 1.0F) + this.getAbsorptionAmount());
        }
        super.applyDamage(world, source, amount);
    }

    // ===================== Cinemática de escape =====================

    public static final int ESCAPE_TOTAL_TICKS = 115;
    public static final int ESCAPE_LIMO_ARRIVE_START_TICK = 4;
    public static final int ESCAPE_LIMO_PARK_TICK = 28;
    public static final int ESCAPE_WALK_START_TICK = 32;
    public static final int ESCAPE_BOARD_TICK = 68;
    public static final int ESCAPE_LIMO_DEPART_TICK = 74;

    private int escapeTicks = 0;
    private boolean escapedSuccessfully = false;
    private Vec3d escapeStart = Vec3d.ZERO;
    private Vec3d escapeLimo = Vec3d.ZERO;
    private Vec3d escapeBoardPos = Vec3d.ZERO;
    private float escapeYaw = 0.0F;
    private float escapeWalkYaw = 0.0F;

    public boolean isEscaping() {
        return this.escapeTicks > 0;
    }

    private void startEscapeCinematic(ServerWorld world) {
        this.escapeTicks = 1;
        this.setHealth(1.0F);
        this.endSpecialAttack();
        this.activeSkyMissiles.clear();
        this.getNavigation().stop();
        this.setTarget(null);
        this.setVelocity(Vec3d.ZERO);
        this.bossBar.setVisible(false);

        // Huye en dirección contraria al jugador más cercano hacia su limusina presidencial.
        PlayerEntity nearest = world.getClosestPlayer(this, 48.0D);
        Vec3d away = nearest != null
                ? new Vec3d(this.getX() - nearest.getX(), 0.0D, this.getZ() - nearest.getZ())
                : new Vec3d(-Math.sin(Math.toRadians(this.getYaw())), 0.0D, Math.cos(Math.toRadians(this.getYaw())));
        if (away.lengthSquared() < 0.01D) {
            away = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        away = away.normalize();
        this.escapeStart = this.getPos();
        Vec3d limoRaw = this.escapeStart.add(away.multiply(5.2D));
        double limoY = findSurfaceY(world, MathHelper.floor(limoRaw.x), MathHelper.floor(this.getY()), MathHelper.floor(limoRaw.z));
        this.escapeLimo = new Vec3d(limoRaw.x, limoY, limoRaw.z);
        this.escapeBoardPos = new Vec3d(limoRaw.x - away.x * 1.15D, limoY, limoRaw.z - away.z * 1.15D);

        // La puerta (-X en el modelo) apunta hacia AMLO (-away), así que el frente (+Z) es perpendicular (-away.z, away.x).
        double carDirX = -away.z;
        double carDirZ = away.x;
        this.escapeYaw = MathHelper.wrapDegrees((float) (MathHelper.atan2(carDirX, carDirZ) * (180.0D / Math.PI)));
        this.escapeWalkYaw = MathHelper.wrapDegrees((float) (MathHelper.atan2(away.z, away.x) * (180.0D / Math.PI)) - 90.0F);

        this.dataTracker.set(ESCAPE_LIMO_X, (float) this.escapeLimo.x);
        this.dataTracker.set(ESCAPE_LIMO_Y, (float) this.escapeLimo.y);
        this.dataTracker.set(ESCAPE_LIMO_Z, (float) this.escapeLimo.z);
        this.dataTracker.set(ESCAPE_YAW, this.escapeYaw);
        this.dataTracker.set(ESCAPE_SEQUENCE_TICKS, 1);

        for (ServerPlayerEntity p : world.getPlayers(pl -> pl.squaredDistanceTo(this) <= 80.0D * 80.0D)) {
            p.sendMessage(Text.literal("AMLO: ").formatted(Formatting.GOLD, Formatting.BOLD)
                    .append(Text.literal("Ya me voy, me voy a La Chingada... abrazos, no balazos").formatted(Formatting.YELLOW)), false);
        }
        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_VILLAGER_HURT, SoundCategory.HOSTILE, 1.4F, 0.7F);
    }

    private void tickEscapeCinematic(ServerWorld world) {
        int t = this.escapeTicks;
        this.dataTracker.set(ESCAPE_SEQUENCE_TICKS, t);
        this.getNavigation().stop();
        this.setVelocity(Vec3d.ZERO);
        this.bossBar.setVisible(false);

        if (t < ESCAPE_WALK_START_TICK) {
            this.setPosition(this.escapeStart.x, this.escapeStart.y, this.escapeStart.z);
            this.dataTracker.set(MOVING, false);
            PlayerEntity nearest = world.getClosestPlayer(this, 48.0D);
            if (nearest != null) {
                this.getLookControl().lookAt(nearest, 30.0F, 30.0F);
            }
            if (t % 6 == 0) {
                world.spawnParticles(ParticleTypes.SPLASH, this.getX(), this.getEyeY() + 0.15D, this.getZ(), 5, 0.25D, 0.1D, 0.25D, 0.05D);
            }
            if (t == ESCAPE_LIMO_PARK_TICK) {
                world.playSound(null, this.escapeLimo.x, this.escapeLimo.y, this.escapeLimo.z,
                        SoundEvents.BLOCK_ANVIL_STEP, SoundCategory.HOSTILE, 0.9F, 0.65F);
                world.playSound(null, this.escapeBoardPos.x, this.escapeBoardPos.y + 0.6D, this.escapeBoardPos.z,
                        SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN, SoundCategory.HOSTILE, 1.1F, 0.85F);
                world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.escapeLimo.x, this.escapeLimo.y + 0.2D, this.escapeLimo.z,
                        12, 1.0D, 0.08D, 1.0D, 0.02D);
            }
        } else if (t < ESCAPE_BOARD_TICK) {
            double u = (t - ESCAPE_WALK_START_TICK) / (double) (ESCAPE_BOARD_TICK - ESCAPE_WALK_START_TICK);
            u = u * u * (3.0D - 2.0D * u);
            double x = MathHelper.lerp(u, this.escapeStart.x, this.escapeBoardPos.x);
            double y = MathHelper.lerp(u, this.escapeStart.y, this.escapeBoardPos.y);
            double z = MathHelper.lerp(u, this.escapeStart.z, this.escapeBoardPos.z);
            this.setPosition(x, y, z);
            this.setYaw(this.escapeWalkYaw);
            this.setBodyYaw(this.escapeWalkYaw);
            this.setHeadYaw(this.escapeWalkYaw);
            this.dataTracker.set(MOVING, true);
            if (t % 4 == 0) {
                world.spawnParticles(ParticleTypes.CLOUD, x, y + 0.1D, z, 2, 0.15D, 0.02D, 0.15D, 0.01D);
            }
        } else if (t < ESCAPE_LIMO_DEPART_TICK) {
            this.setPosition(this.escapeLimo.x, this.escapeLimo.y, this.escapeLimo.z);
            this.dataTracker.set(MOVING, false);
            if (t == ESCAPE_BOARD_TICK) {
                world.playSound(null, this.escapeLimo.x, this.escapeLimo.y + 0.6D, this.escapeLimo.z,
                        SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.HOSTILE, 1.15F, 0.9F);
                world.spawnParticles(ParticleTypes.POOF, this.escapeBoardPos.x, this.escapeBoardPos.y + 0.8D, this.escapeBoardPos.z, 10, 0.35D, 0.4D, 0.35D, 0.02D);
            }
        } else {
            this.dataTracker.set(MOVING, false);
            double yawRad = Math.toRadians(this.escapeYaw);
            Vec3d fwd = new Vec3d(Math.sin(yawRad), 0.0D, Math.cos(yawRad));
            float raw = MathHelper.clamp((t - ESCAPE_LIMO_DEPART_TICK) / (float) (ESCAPE_TOTAL_TICKS - ESCAPE_LIMO_DEPART_TICK), 0.0F, 1.0F);
            float accel = raw * raw * (0.45F + 1.55F * raw);
            Vec3d car = this.escapeLimo.add(fwd.multiply(accel * 26.0D));
            this.setPosition(car.x, car.y, car.z);
            Vec3d exhaust = car.subtract(fwd.multiply(3.15D));
            world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, exhaust.x, exhaust.y + 0.28D, exhaust.z, 2, 0.2D, 0.05D, 0.2D, 0.01D);
            if (t == ESCAPE_LIMO_DEPART_TICK + 2) {
                world.playSound(null, car.x, car.y, car.z,
                        SoundEvents.ENTITY_MINECART_RIDING, SoundCategory.HOSTILE, 1.4F, 1.2F);
            }
        }

        if (t >= ESCAPE_TOTAL_TICKS) {
            this.dataTracker.set(ESCAPE_SEQUENCE_TICKS, 0);
            this.escapedSuccessfully = true;
            for (ServerPlayerEntity p : world.getPlayers(pl -> pl.squaredDistanceTo(this.escapeStart) <= 80.0D * 80.0D)) {
                p.sendMessage(Text.literal("AMLO escapó en su limusina, pero dejó atrás su botín.")
                        .formatted(Formatting.GOLD), false);
            }
            this.setPosition(this.escapeStart.x, this.escapeStart.y, this.escapeStart.z);
            this.damage(world, world.getDamageSources().genericKill(), Float.MAX_VALUE);
            return;
        }
        this.escapeTicks = t + 1;
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            this.activeSkyMissiles.clear();
            restoreTemporaryFissureBlocks(serverWorld);

            if (!this.escapedSuccessfully) {
                serverWorld.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getBodyY(0.5D), this.getZ(), 1, 0.2D, 0.2D, 0.2D, 0.0D);
                serverWorld.spawnParticles(ParticleTypes.FIREWORK, this.getX(), this.getBodyY(0.6D), this.getZ(), 55, 1.0D, 0.9D, 1.0D, 0.18D);
            }
            serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.MASTER, 1.4F, 1.05F);

            int extra = this.scaledExtraPlayers;
            this.dropStack(serverWorld, new ItemStack(ModItem.INE, 1));
            if (this.random.nextFloat() < 0.60F) {
                this.dropStack(serverWorld, new ItemStack(ModItem.TECLATOTEM, 1));
            }
            this.dropStack(serverWorld, new ItemStack(ModItem.BIENESTAR_CARD, 16 + this.random.nextInt(9) + 6 * extra));
            this.dropStack(serverWorld, new ItemStack(ModItem.CHOCOLATE_DEL_BIENESTAR, 4 + this.random.nextInt(4) + 2 * extra));
            this.dropStack(serverWorld, new ItemStack(ModItem.REFINED_SCARLET_INGOT, 4 + this.random.nextInt(3) + 2 * extra));
            this.dropStack(serverWorld, new ItemStack(ModItem.TONY_COIN, 8 + this.random.nextInt(5) + 4 * extra));

            DungeonProgressionState.recordMiniBossDefeated(serverWorld, "entity_amlo");
        }
        this.bossBar.clearPlayers();
        super.onDeath(damageSource);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && this.getWorld() instanceof ServerWorld serverWorld) {
            restoreTemporaryFissureBlocks(serverWorld);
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
        nbt.putBoolean("SpawnInitialized", this.spawnInitialized);
        nbt.putInt("FissureRestoreTicks", this.fissureRestoreTicks);
        if (!this.temporaryFissureBlocks.isEmpty()) {
            NbtList list = new NbtList();
            for (Map.Entry<BlockPos, BlockState> entry : this.temporaryFissureBlocks.entrySet()) {
                NbtCompound tag = new NbtCompound();
                tag.putInt("x", entry.getKey().getX());
                tag.putInt("y", entry.getKey().getY());
                tag.putInt("z", entry.getKey().getZ());
                tag.put("state", NbtHelper.fromBlockState(entry.getValue()));
                list.add(tag);
            }
            nbt.put("FissureBlocks", list);
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.spawnInitialized = nbt.getBoolean("SpawnInitialized");
        this.fissureRestoreTicks = nbt.getInt("FissureRestoreTicks");
        this.temporaryFissureBlocks.clear();
        if (nbt.contains("FissureBlocks", NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList("FissureBlocks", NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound tag = list.getCompound(i);
                BlockPos pos = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
                BlockState state = NbtHelper.toBlockState(Registries.BLOCK, tag.getCompound("state"));
                this.temporaryFissureBlocks.put(pos, state);
            }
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
            if (this.isInSpawnCinematic() && this.getSpawnCinematicTicks() >= GRAB_PEANUT_ANIM_TICK) {
                return PlayState.STOP;
            }
            if (this.isMovingClient() || state.isMoving()) {
                return state.setAndContinue(WALK_ANIM);
            }
            return state.setAndContinue(IDLE_ANIM);
        }));

        controllers.add(
                new AnimationController<>(this, "actionController", 2, state -> PlayState.STOP)
                        .triggerableAnim("spawn_intro", SPAWN_INTRO_ANIM)
                        .triggerableAnim("cinematic_grab_peanut", CINEMATIC_GRAB_PEANUT_ANIM)
                        .triggerableAnim("masacres_point", MASACRES_POINT_ANIM)
                        .triggerableAnim("abrazos_hug", ABRAZOS_HUG_ANIM)
                        .triggerableAnim("becas_cards", BECAS_CARDS_ANIM)
                        .triggerableAnim("despensa_dif", DESPENSA_DIF_ANIM)
        );
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
