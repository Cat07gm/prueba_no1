package pruebano1.modid.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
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
import net.minecraft.entity.mob.MobEntity;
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
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.ModSounds;
import pruebano1.modid.item.Top1SpecialItemHelper;
import pruebano1.modid.network.BossAttackVfxPayload;
import pruebano1.modid.world.AntiLonTerryDungeonManager;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.PalacioNacionalHordeManager;
import pruebano1.modid.world.PalacioNacionalStructure;
import pruebano1.modid.world.StoryNpcManager;
import pruebano1.modid.world.StoryProgressionState;
import pruebano1.modid.world.StoryProgressionState.StoryStep;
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
import java.util.Set;
import java.util.UUID;

public class ClaudiaSheinbaumEntity extends HostileEntity implements GeoEntity {

    public static final String CLAUDIA_SUMMON_TAG = "claudia_investigacion_summon";

    public static final int SPECIAL_NONE = 0;
    public static final int SPECIAL_NO_RESPONDER = 1;
    public static final int SPECIAL_FUTBOL_CARPETA = 2;
    public static final int SPECIAL_ABRIR_CARPETA = 3;
    public static final int SPECIAL_RAFAGA_TARJETAS = 4;
    public static final int SPECIAL_SELLOS_GUINDA = 5;
    public static final int SPECIAL_PASO_RELAMPAGO = 6;

    private static final int ATTACK_GAP_PHASE1_TICKS = 68;
    private static final int ATTACK_GAP_PHASE2_TICKS = 52;

    private static final int NO_RESPONDER_LAUNCH_TICK = 18;
    private static final int NO_RESPONDER_DURATION_TICKS = 40;

    private static final int FUTBOL_CARPETA_APPEAR_TICK = 48;
    private static final int FUTBOL_CARPETA_STRIKE_TICK = 72;
    private static final int FUTBOL_CARPETA_DURATION_TICKS = 96;

    private static final int ABRIR_CARPETA_OPEN_END_TICK = 26;
    private static final int ABRIR_CARPETA_DROP_TICK = 68;
    private static final int ABRIR_CARPETA_DURATION_TICKS = 82;

    private static final int RAFAGA_TARJETAS_DURATION_TICKS = 44;
    private static final int SELLOS_GUINDA_DURATION_TICKS = 38;
    private static final int PASO_RELAMPAGO_DASH_TICK = 10;
    private static final int PASO_RELAMPAGO_SLASH_TICK = 20;
    private static final int PASO_RELAMPAGO_DURATION_TICKS = 36;

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation SPAWN_INTRO_ANIM = RawAnimation.begin().thenPlay("spawn_intro");
    private static final RawAnimation NO_RESPONDER_ANIM = RawAnimation.begin().thenPlay("no_responder_point");
    private static final RawAnimation FUTBOL_CARPETA_ANIM = RawAnimation.begin().thenPlay("estamos_hablando_futbol");
    private static final RawAnimation ABRIR_CARPETA_ANIM = RawAnimation.begin().thenPlay("abrir_carpeta_levitar");
    private static final RawAnimation RAFAGA_TARJETAS_ANIM = RawAnimation.begin().thenPlay("rafaga_tarjetas");
    private static final RawAnimation SELLOS_GUINDA_ANIM = RawAnimation.begin().thenPlay("sellos_guinda");
    private static final RawAnimation PASO_RELAMPAGO_ANIM = RawAnimation.begin().thenPlay("paso_relampago");

    private static final DustParticleEffect GUINDA_DUST = new DustParticleEffect(0x881337, 1.45F);
    private static final DustParticleEffect GOLD_DUST = new DustParticleEffect(0xFACC15, 1.40F);
    private static final DustParticleEffect CARPETA_AMBER_DUST = new DustParticleEffect(0xD97706, 1.60F);
    private static final DustParticleEffect ANTI_CYAN_DUST = new DustParticleEffect(0x00F5FF, 1.35F);
    private static final DustParticleEffect ANTI_PURPLE_DUST = new DustParticleEffect(0x9D1EFF, 1.35F);

    private static final TrackedData<Boolean> MOVING = DataTracker.registerData(
            ClaudiaSheinbaumEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Integer> ACTIVE_SPECIAL = DataTracker.registerData(
            ClaudiaSheinbaumEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Integer> SPECIAL_TICKS = DataTracker.registerData(
            ClaudiaSheinbaumEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Boolean> SHOWING_GIANT_CARPETA = DataTracker.registerData(
            ClaudiaSheinbaumEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Boolean> SHOWING_HAND_CARPETA = DataTracker.registerData(
            ClaudiaSheinbaumEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Boolean> ANTI_CLONE = DataTracker.registerData(
            ClaudiaSheinbaumEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Boolean> ENRAGED_PHASE = DataTracker.registerData(
            ClaudiaSheinbaumEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );

    private static final class SlamVictim {
        final UUID playerUuid;
        final double pushDirX;
        final double pushDirZ;
        int ticksRemaining;

        SlamVictim(UUID playerUuid, double pushDirX, double pushDirZ, int ticksRemaining) {
            this.playerUuid = playerUuid;
            this.pushDirX = pushDirX;
            this.pushDirZ = pushDirZ;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private static final class ActiveShockRing {
        final Vec3d center;
        final float damage;
        final float maxRadius;
        final float speedPerTick;
        final Set<UUID> hitPlayers = new HashSet<>();
        float currentRadius;

        ActiveShockRing(Vec3d center, float damage, float maxRadius, float speedPerTick, float startRadius) {
            this.center = center;
            this.damage = damage;
            this.maxRadius = maxRadius;
            this.speedPerTick = speedPerTick;
            this.currentRadius = startRadius;
        }
    }

    private static final class PendingSeal {
        final Vec3d center;
        final double radius;
        final float damage;
        int ticksRemaining;

        PendingSeal(Vec3d center, double radius, float damage, int ticksRemaining) {
            this.center = center;
            this.radius = radius;
            this.damage = damage;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private final ServerBossBar bossBar = new ServerBossBar(
            Text.translatable("entity.prueba_no1.claudia_sheinbaum"),
            BossBar.Color.GREEN,
            BossBar.Style.NOTCHED_10
    );

    private int specialCooldown = 24;
    private int cardPokeCooldown = 20;
    private int strafeFlipCooldown = 45;
    private int strafeDirection = 1;
    private int lastSpecialType = SPECIAL_NONE;
    private int scaledExtraPlayers = 0;

    @Nullable
    private UUID pointedVictimUuid = null;
    private final List<SlamVictim> activeWallSlams = new ArrayList<>();
    private final List<UUID> levitatedPlayerUuids = new ArrayList<>();
    private final List<ActiveShockRing> activeShockRings = new ArrayList<>();
    private final List<PendingSeal> pendingSeals = new ArrayList<>();

    public ClaudiaSheinbaumEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
        this.setPersistent();
        this.experiencePoints = 2500;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(MOVING, false);
        builder.add(ACTIVE_SPECIAL, SPECIAL_NONE);
        builder.add(SPECIAL_TICKS, 0);
        builder.add(SHOWING_GIANT_CARPETA, false);
        builder.add(SHOWING_HAND_CARPETA, false);
        builder.add(ANTI_CLONE, false);
        builder.add(ENRAGED_PHASE, false);
    }

    public boolean isAntiClone() {
        return this.dataTracker.get(ANTI_CLONE);
    }

    public void setAntiClone(boolean antiClone) {
        this.dataTracker.set(ANTI_CLONE, antiClone);
        if (antiClone) {
            this.experiencePoints = 0;
            this.bossBar.setColor(BossBar.Color.PURPLE);
            this.bossBar.setName(Text.literal("Anti Claudia Sheinbaum").formatted(Formatting.DARK_PURPLE));
        } else if (this.isEnragedPhase()) {
            this.bossBar.setColor(BossBar.Color.RED);
        }
    }

    public boolean isEnragedPhase() {
        return this.dataTracker.get(ENRAGED_PHASE);
    }

    private int getAttackGapTicks() {
        if (this.isAntiClone()) {
            return this.isEnragedPhase() ? 90 : 115;
        }
        return this.isEnragedPhase() ? ATTACK_GAP_PHASE2_TICKS : ATTACK_GAP_PHASE1_TICKS;
    }

    public static DefaultAttributeContainer.Builder createClaudiaAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 1250.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.32D)
                .add(EntityAttributes.ATTACK_DAMAGE, 0.0D)
                .add(EntityAttributes.ARMOR, 13.0D)
                .add(EntityAttributes.ARMOR_TOUGHNESS, 2.5D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.95D)
                .add(EntityAttributes.FOLLOW_RANGE, 76.0D)
                .add(EntityAttributes.STEP_HEIGHT, 1.2D);
    }

    @Override
    protected void initGoals() {
        // Sin MeleeAttackGoal: combate basado en ataques especiales y proyectiles tácticos
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new LookAtEntityGoal(this, PlayerEntity.class, 56.0F));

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

    public int getSpecialTicks() {
        return this.dataTracker.get(SPECIAL_TICKS);
    }

    private int vfxTheme(int normalTheme) {
        return this.isAntiClone() ? BossAttackVfxPayload.THEME_ANTI_GLITCH : normalTheme;
    }

    public boolean isShowingGiantCarpeta() {
        return this.dataTracker.get(SHOWING_GIANT_CARPETA);
    }

    public boolean isShowingHandCarpeta() {
        return this.dataTracker.get(SHOWING_HAND_CARPETA);
    }

    public boolean isMovingClient() {
        return this.dataTracker.get(MOVING);
    }

    public void startEncounterIntro(ServerWorld world, double x, double y, double z) {
        this.refreshPositionAndAngles(x, y, z, this.getYaw(), 0.0F);
        this.specialCooldown = 24;
        this.triggerAnim("actionController", "spawn_intro");
        world.playSound(null, x, y, z, SoundEvents.BLOCK_BELL_RESONATE, SoundCategory.HOSTILE, 1.5F, 1.05F);
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);

        if (this.isAntiClone() && this.age % 8 == 0) {
            world.spawnParticles(ANTI_CYAN_DUST, this.getX(), this.getBodyY(0.55D), this.getZ(), 2, 0.4D, 0.55D, 0.4D, 0.01D);
            world.spawnParticles(ANTI_PURPLE_DUST, this.getX(), this.getBodyY(0.55D), this.getZ(), 2, 0.4D, 0.55D, 0.4D, 0.01D);
        } else if (this.isEnragedPhase() && this.age % 6 == 0) {
            world.spawnParticles(GUINDA_DUST, this.getX(), this.getBodyY(0.55D), this.getZ(), 3, 0.45D, 0.65D, 0.45D, 0.02D);
            world.spawnParticles(GOLD_DUST, this.getX(), this.getBodyY(0.35D), this.getZ(), 2, 0.4D, 0.35D, 0.4D, 0.01D);
        }

        if (this.age % 20 == 0) {
            this.scaledExtraPlayers = BossScalingHelper.updateBossScaling(world, this, 76.0D);
        }

        if (!this.isEnragedPhase() && this.getHealth() <= this.getMaxHealth() * 0.45F) {
            activateEnragedPhase(world);
        }

        this.bossBar.setPercent(Math.max(0.0F, this.getHealth() / this.getMaxHealth()));
        tickActiveWallSlams(world);
        tickActiveShockRings(world);
        tickPendingSeals(world);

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
        this.getLookControl().lookAt(target, 45.0F, 45.0F);
        if (active == SPECIAL_NONE) {
            updateTacticalMovement(target);
        } else {
            this.getNavigation().stop();
        }

        boolean moved = this.getVelocity().horizontalLengthSquared() > 0.0020D || !this.getNavigation().isIdle();
        this.dataTracker.set(MOVING, active == SPECIAL_NONE && moved);

        tickSpecialAttacks(world, target);
    }

    private void activateEnragedPhase(ServerWorld world) {
        this.dataTracker.set(ENRAGED_PHASE, true);
        if (!this.isAntiClone()) {
            this.bossBar.setColor(BossBar.Color.RED);
        }
        this.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 120, 1, false, false, false));
        this.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 200, 0, false, false, false));
        this.specialCooldown = Math.min(this.specialCooldown, 12);

        world.playSound(null, this.getX(), this.getY() + 1.0D, this.getZ(),
                SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 1.5F, 1.15F);
        world.playSound(null, this.getX(), this.getY() + 1.0D, this.getZ(),
                SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE, SoundCategory.HOSTILE, 1.4F, 0.85F);
        world.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, this.getX(), this.getBodyY(0.6D), this.getZ(),
                45, 0.8D, 1.0D, 0.8D, 0.25D);
        world.spawnParticles(GUINDA_DUST, this.getX(), this.getBodyY(0.5D), this.getZ(),
                30, 1.0D, 0.9D, 1.0D, 0.06D);
        world.spawnParticles(GOLD_DUST, this.getX(), this.getBodyY(0.5D), this.getZ(),
                24, 0.9D, 0.9D, 0.9D, 0.05D);

        int theme = vfxTheme(BossAttackVfxPayload.THEME_CLAUDIA_GUINDA_GOLD);
        BossAttackVfxPayload.sendToNearby(world, this.getPos(), 76.0D, new BossAttackVfxPayload(
                BossAttackVfxPayload.TYPE_SLAM_PILLAR,
                this.getX(), this.getY(), this.getZ(),
                0.0D, 12.0D, 0.0D,
                3.2F, 20, theme
        ));
        BossAttackVfxPayload.sendToNearby(world, this.getPos(), 76.0D, new BossAttackVfxPayload(
                BossAttackVfxPayload.TYPE_SHOCK_RING,
                this.getX(), this.getY() + 0.15D, this.getZ(),
                1.0D, 0.0D, 0.0D,
                12.0F, 18, theme
        ));
    }

    @Nullable
    private LivingEntity resolveValidTarget(ServerWorld world) {
        LivingEntity target = this.getTarget();
        if (BossScalingHelper.isValidCombatPlayer(target)) {
            return target;
        }
        this.setTarget(null);
        PlayerEntity nearest = BossScalingHelper.findClosestValidPlayer(world, this, 76.0D);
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
        if (--this.strafeFlipCooldown <= 0) {
            this.strafeFlipCooldown = 40 + this.random.nextInt(30);
            this.strafeDirection = -this.strafeDirection;
        }

        if ((this.age + this.getId()) % 5 != 0 && !this.getNavigation().isIdle()) {
            return;
        }
        double distSq = this.squaredDistanceTo(target);
        double speedScale = this.isEnragedPhase() ? 1.16D : 1.06D;
        if (distSq > 16.0D * 16.0D) {
            this.getNavigation().startMovingTo(target, speedScale * 1.08D);
        } else if (distSq < 5.5D * 5.5D) {
            Vec3d away = this.getPos().subtract(target.getPos());
            Vec3d horiz = new Vec3d(away.x, 0.0D, away.z);
            horiz = horiz.lengthSquared() < 0.01D ? new Vec3d(1.0D, 0.0D, 0.0D) : horiz.normalize();
            this.getNavigation().startMovingTo(
                    this.getX() + horiz.x * 5.5D,
                    this.getY(),
                    this.getZ() + horiz.z * 5.5D,
                    speedScale
            );
        } else {
            Vec3d toTarget = target.getPos().subtract(this.getPos());
            Vec3d horiz = new Vec3d(toTarget.x, 0.0D, toTarget.z);
            if (horiz.lengthSquared() > 0.01D) {
                horiz = horiz.normalize();
                Vec3d tangent = new Vec3d(-horiz.z * this.strafeDirection, 0.0D, horiz.x * this.strafeDirection);
                this.getNavigation().startMovingTo(
                        this.getX() + tangent.x * 5.0D,
                        this.getY(),
                        this.getZ() + tangent.z * 5.0D,
                        speedScale * 0.92D
                );
            } else {
                this.getNavigation().stop();
            }
        }
    }

    private void tickSpecialAttacks(ServerWorld world, LivingEntity target) {
        int active = this.getActiveSpecial();
        if (active == SPECIAL_NONE) {
            if (this.specialCooldown > 0) {
                this.specialCooldown--;
                tickBetweenSpecialCardPoke(world, target);
                return;
            }
            int next = chooseNextSpecial();
            switch (next) {
                case SPECIAL_NO_RESPONDER -> startNoResponderAttack(world, target);
                case SPECIAL_FUTBOL_CARPETA -> startFutbolCarpetaAttack(world);
                case SPECIAL_ABRIR_CARPETA -> startAbrirCarpetaAttack(world);
                case SPECIAL_RAFAGA_TARJETAS -> startRafagaTarjetasAttack(world);
                case SPECIAL_SELLOS_GUINDA -> startSellosGuindaAttack(world);
                default -> startPasoRelampagoAttack(world, target);
            }
            return;
        }

        switch (active) {
            case SPECIAL_NO_RESPONDER -> tickNoResponderAttack(world);
            case SPECIAL_FUTBOL_CARPETA -> tickFutbolCarpetaAttack(world, target);
            case SPECIAL_ABRIR_CARPETA -> tickAbrirCarpetaAttack(world);
            case SPECIAL_RAFAGA_TARJETAS -> tickRafagaTarjetasAttack(world, target);
            case SPECIAL_SELLOS_GUINDA -> tickSellosGuindaAttack(world, target);
            case SPECIAL_PASO_RELAMPAGO -> tickPasoRelampagoAttack(world, target);
            default -> endSpecialAttack();
        }
    }

    private void tickBetweenSpecialCardPoke(ServerWorld world, LivingEntity target) {
        if (this.cardPokeCooldown > 0) {
            this.cardPokeCooldown--;
            return;
        }
        if (this.specialCooldown <= 6 || this.squaredDistanceTo(target) > 36.0D * 36.0D || !this.canSee(target)) {
            return;
        }
        this.cardPokeCooldown = this.isEnragedPhase() ? 36 : 46;
        float dmgMult = BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
        int count = 1;
        fireCardSpread(world, target, count, 0.14D, 10.0F * dmgMult, 1.50F);
    }

    private int chooseNextSpecial() {
        int[] candidates = {
                SPECIAL_NO_RESPONDER,
                SPECIAL_FUTBOL_CARPETA,
                SPECIAL_ABRIR_CARPETA,
                SPECIAL_RAFAGA_TARJETAS,
                SPECIAL_SELLOS_GUINDA,
                SPECIAL_PASO_RELAMPAGO
        };
        int start = this.random.nextInt(candidates.length);
        for (int i = 0; i < candidates.length; i++) {
            int pick = candidates[(start + i) % candidates.length];
            if (pick != this.lastSpecialType) {
                return pick;
            }
        }
        return SPECIAL_RAFAGA_TARJETAS;
    }

    private void endSpecialAttack() {
        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NONE);
        this.dataTracker.set(SPECIAL_TICKS, 0);
        this.dataTracker.set(SHOWING_GIANT_CARPETA, false);
        this.dataTracker.set(SHOWING_HAND_CARPETA, false);
        this.pointedVictimUuid = null;
        this.levitatedPlayerUuids.clear();
    }

    private void announceSpecialAttack(ServerWorld world, String attackName) {
        String speaker = this.isAntiClone() ? "Anti Claudia Sheinbaum" : "Claudia Sheinbaum";
        Formatting nameColor = this.isAntiClone() ? Formatting.DARK_PURPLE : Formatting.GOLD;
        Text msg = Text.literal(speaker + ": ").formatted(nameColor, Formatting.BOLD)
                .append(Text.literal("\"" + attackName + "\"").formatted(Formatting.WHITE));
        for (ServerPlayerEntity player : collectFightPlayers(world, 76.0D)) {
            player.sendMessage(msg, true);
        }
    }

    // Especial 1 ("No voy a responder a eso"): Empuje sónico directo + cono frontal y onda de choque en el suelo
    private void startNoResponderAttack(ServerWorld world, LivingEntity fallbackTarget) {
        this.lastSpecialType = SPECIAL_NO_RESPONDER;
        PlayerEntity closest = BossScalingHelper.findClosestValidPlayer(world, this, 72.0D);
        LivingEntity victim = closest != null ? closest : fallbackTarget;
        this.pointedVictimUuid = victim.getUuid();

        this.getLookControl().lookAt(victim, 90.0F, 45.0F);
        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NO_RESPONDER);
        this.dataTracker.set(SPECIAL_TICKS, 1);
        this.dataTracker.set(SHOWING_GIANT_CARPETA, false);
        this.dataTracker.set(SHOWING_HAND_CARPETA, false);
        this.triggerAnim("actionController", "no_responder_point");

        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_EVOKER_PREPARE_ATTACK, SoundCategory.HOSTILE, 1.35F, 1.15F);
        announceSpecialAttack(world, "No voy a responder a eso");
    }

    private void tickNoResponderAttack(ServerWorld world) {
        int ticks = this.dataTracker.get(SPECIAL_TICKS);
        float dmgMult = BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
        PlayerEntity raw = this.pointedVictimUuid != null ? world.getPlayerByUuid(this.pointedVictimUuid) : null;
        if (ticks < NO_RESPONDER_LAUNCH_TICK && raw instanceof ServerPlayerEntity victim && BossScalingHelper.isValidCombatPlayer(victim)) {
            this.getLookControl().lookAt(victim, 90.0F, 45.0F);
            if (ticks % 2 == 0) {
                Vec3d start = new Vec3d(this.getX(), this.getEyeY() - 0.15D, this.getZ());
                Vec3d end = new Vec3d(victim.getX(), victim.getBodyY(0.55D), victim.getZ());
                for (int step = 1; step <= 6; step++) {
                    double frac = step / 6.0D;
                    world.spawnParticles(GUINDA_DUST,
                            MathHelper.lerp(frac, start.x, end.x),
                            MathHelper.lerp(frac, start.y, end.y),
                            MathHelper.lerp(frac, start.z, end.z),
                            1, 0.08D, 0.08D, 0.08D, 0.01D);
                }
            }
        } else if (ticks == NO_RESPONDER_LAUNCH_TICK) {
            Vec3d horiz;
            if (raw instanceof ServerPlayerEntity victim && BossScalingHelper.isValidCombatPlayer(victim)) {
                Vec3d diff = victim.getPos().subtract(this.getPos());
                horiz = new Vec3d(diff.x, 0.0D, diff.z);
                if (horiz.lengthSquared() < 0.001D) {
                    double yawRad = Math.toRadians(this.getYaw() + 90.0D);
                    horiz = new Vec3d(Math.cos(yawRad), 0.0D, Math.sin(yawRad));
                } else {
                    horiz = horiz.normalize();
                }
                this.activeWallSlams.add(new SlamVictim(victim.getUuid(), horiz.x, horiz.z, 30));
                victim.setVelocity(horiz.x * 2.35D, 0.22D, horiz.z * 2.35D);
                victim.velocityModified = true;
                victim.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(victim));
            } else {
                double yawRad = Math.toRadians(this.getYaw() + 90.0D);
                horiz = new Vec3d(Math.cos(yawRad), 0.0D, Math.sin(yawRad));
            }

            float coneDamage = (this.isEnragedPhase() ? 16.5F : 14.5F) * dmgMult;
            for (ServerPlayerEntity other : collectFightPlayers(world, 20.0D)) {
                if (raw != null && other.getUuid().equals(raw.getUuid())) {
                    continue;
                }
                Vec3d toOther = new Vec3d(other.getX() - this.getX(), 0.0D, other.getZ() - this.getZ());
                if (toOther.lengthSquared() < 0.01D || horiz.dotProduct(toOther.normalize()) > 0.62D) {
                    other.damage(world, world.getDamageSources().indirectMagic(this, this), coneDamage);
                    Vec3d pushDir = toOther.lengthSquared() < 0.01D ? horiz : toOther.normalize();
                    other.addVelocity(pushDir.x * 1.25D, 0.32D, pushDir.z * 1.25D);
                    other.velocityModified = true;
                    other.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(other));
                }
            }

            this.activeShockRings.add(new ActiveShockRing(
                    new Vec3d(this.getX(), this.getY() + 0.15D, this.getZ()),
                    (this.isEnragedPhase() ? 15.5F : 13.5F) * dmgMult,
                    11.5F,
                    0.62F,
                    1.2F
            ));

            Vec3d beamStart = new Vec3d(this.getX(), this.getBodyY(0.68D), this.getZ());
            Vec3d beamEnd = beamStart.add(horiz.x * 18.0D, 0.0D, horiz.z * 18.0D);
            int beamTheme = vfxTheme(BossAttackVfxPayload.THEME_CLAUDIA_GUINDA_GOLD);
            BossAttackVfxPayload.sendToNearby(world, this.getPos(), 76.0D, new BossAttackVfxPayload(
                    BossAttackVfxPayload.TYPE_SONIC_BEAM,
                    beamStart.x, beamStart.y, beamStart.z,
                    beamEnd.x, beamEnd.y, beamEnd.z,
                    0.55F, 14, beamTheme
            ));
            BossAttackVfxPayload.sendToNearby(world, this.getPos(), 76.0D, new BossAttackVfxPayload(
                    BossAttackVfxPayload.TYPE_SHOCK_RING,
                    this.getX(), this.getY() + 0.15D, this.getZ(),
                    1.2D, 0.0D, 0.0D,
                    11.5F, 19, beamTheme
            ));

            world.playSound(null, this.getX(), this.getY() + 1.0D, this.getZ(),
                    SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.HOSTILE, 1.8F, 1.15F);
            world.spawnParticles(ParticleTypes.SONIC_BOOM,
                    this.getX() + horiz.x * 2.0D, this.getBodyY(0.55D), this.getZ() + horiz.z * 2.0D,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }

        if (ticks >= NO_RESPONDER_DURATION_TICKS) {
            endSpecialAttack();
            this.specialCooldown = getAttackGapTicks();
        } else {
            this.dataTracker.set(SPECIAL_TICKS, ticks + 1);
        }
    }

    private void tickActiveWallSlams(ServerWorld world) {
        if (this.activeWallSlams.isEmpty()) {
            return;
        }
        float dmgMult = BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
        Iterator<SlamVictim> it = this.activeWallSlams.iterator();
        while (it.hasNext()) {
            SlamVictim slam = it.next();
            PlayerEntity raw = world.getPlayerByUuid(slam.playerUuid);
            if (!(raw instanceof ServerPlayerEntity victim) || !BossScalingHelper.isValidCombatPlayer(victim)) {
                it.remove();
                continue;
            }

            Box aheadBox = victim.getBoundingBox().offset(slam.pushDirX * 0.85D, 0.2D, slam.pushDirZ * 0.85D);
            boolean hitWall = victim.horizontalCollision || world.getBlockCollisions(victim, aheadBox).iterator().hasNext();

            if (hitWall && slam.ticksRemaining <= 28) {
                victim.setVelocity(0.0D, 0.0D, 0.0D);
                victim.velocityModified = true;
                victim.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(victim));
                victim.fallDistance = 0.0F;

                victim.damage(world, world.getDamageSources().mobAttack(this), 16.5F * dmgMult);
                victim.damage(world, world.getDamageSources().indirectMagic(this, this), 4.5F * dmgMult);
                victim.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 1, false, true, true), this);

                world.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                        SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.HOSTILE, 1.8F, 0.70F);
                world.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                        SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.7F, 0.85F);
                world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, victim.getX(), victim.getBodyY(0.5D), victim.getZ(), 1, 0.1D, 0.1D, 0.1D, 0.0D);
                world.spawnParticles(GUINDA_DUST, victim.getX(), victim.getBodyY(0.5D), victim.getZ(), 24, 0.7D, 0.7D, 0.7D, 0.08D);
                BossAttackVfxPayload.sendToNearby(world, victim.getPos(), 76.0D, new BossAttackVfxPayload(
                        BossAttackVfxPayload.TYPE_SLAM_PILLAR,
                        victim.getX(), victim.getY(), victim.getZ(),
                        0.0D, 6.0D, 0.0D,
                        2.2F, 14, vfxTheme(BossAttackVfxPayload.THEME_CLAUDIA_GUINDA_GOLD)
                ));
                it.remove();
                continue;
            }

            slam.ticksRemaining--;
            if (slam.ticksRemaining <= 0) {
                victim.damage(world, world.getDamageSources().mobAttack(this), 12.5F * dmgMult);
                it.remove();
                continue;
            }

            victim.setVelocity(slam.pushDirX * 2.35D, 0.08D, slam.pushDirZ * 2.35D);
            victim.fallDistance = 0.0F;
            victim.velocityModified = true;
            victim.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(victim));
            world.spawnParticles(ParticleTypes.CLOUD, victim.getX(), victim.getBodyY(0.4D), victim.getZ(), 2, 0.2D, 0.2D, 0.2D, 0.02D);
        }
    }

    // Especial 2 ("Estamos hablando de fútbol"): Balones predictivos + carpeta gigante con ondas sísmicas saltables
    private void startFutbolCarpetaAttack(ServerWorld world) {
        this.lastSpecialType = SPECIAL_FUTBOL_CARPETA;
        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_FUTBOL_CARPETA);
        this.dataTracker.set(SPECIAL_TICKS, 1);
        this.dataTracker.set(SHOWING_GIANT_CARPETA, false);
        this.dataTracker.set(SHOWING_HAND_CARPETA, false);
        this.triggerAnim("actionController", "estamos_hablando_futbol");

        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_EVOKER_CAST_SPELL, SoundCategory.HOSTILE, 1.35F, 1.1F);
        announceSpecialAttack(world, "Estamos hablando de fútbol");
    }

    private void tickFutbolCarpetaAttack(ServerWorld world, LivingEntity target) {
        int ticks = this.dataTracker.get(SPECIAL_TICKS);
        float dmgMult = BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);

        if (ticks == 12 || ticks == 30) {
            int count = this.isEnragedPhase() ? 4 : 3;
            fireSoccerBallBurst(world, target, 12.0F * dmgMult, count);
        }

        if (ticks == FUTBOL_CARPETA_APPEAR_TICK) {
            this.dataTracker.set(SHOWING_GIANT_CARPETA, true);
            world.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(),
                    SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 1.35F, 1.2F);
        }

        if (ticks >= FUTBOL_CARPETA_APPEAR_TICK && ticks < FUTBOL_CARPETA_STRIKE_TICK && ticks % 2 == 0) {
            world.spawnParticles(CARPETA_AMBER_DUST, this.getX(), this.getY() + 2.4D, this.getZ(), 8, 1.8D, 1.4D, 1.8D, 0.05D);
            world.spawnParticles(GOLD_DUST, this.getX(), this.getY() + 2.2D, this.getZ(), 6, 1.6D, 1.2D, 1.6D, 0.04D);
        }

        if (ticks == FUTBOL_CARPETA_STRIKE_TICK) {
            executeCarpetaSeismicSlam(world, dmgMult);
        }

        if (ticks >= FUTBOL_CARPETA_DURATION_TICKS) {
            this.dataTracker.set(SHOWING_GIANT_CARPETA, false);
            endSpecialAttack();
            this.specialCooldown = getAttackGapTicks();
        } else {
            this.dataTracker.set(SPECIAL_TICKS, ticks + 1);
        }
    }

    private void fireSoccerBallBurst(ServerWorld world, LivingEntity aim, float ballDamage, int count) {
        Vec3d origin = new Vec3d(this.getX(), this.getBodyY(0.62D), this.getZ());
        Vec3d predictedPos = aim.getPos()
                .add(aim.getVelocity().x * 5.0D, aim.getHeight() * 0.45D, aim.getVelocity().z * 5.0D);
        Vec3d dir = predictedPos.subtract(origin).normalize();

        double half = (count - 1) * 0.5D;
        for (int i = 0; i < count; i++) {
            double yawOffset = (i - half) * 0.14D;
            double cos = Math.cos(yawOffset);
            double sin = Math.sin(yawOffset);
            Vec3d shotDir = new Vec3d(dir.x * cos - dir.z * sin, dir.y + 0.04D, dir.x * sin + dir.z * cos);

            SoccerBallProjectileEntity ball = new SoccerBallProjectileEntity(world, this);
            ball.setCustomDamage(ballDamage);
            ball.setPosition(origin.x + shotDir.x * 0.9D, origin.y, origin.z + shotDir.z * 0.9D);
            ball.setVelocity(shotDir.x, shotDir.y, shotDir.z, 1.68F, 1.2F);
            world.spawnEntity(ball);
        }

        world.playSound(null, origin.x, origin.y, origin.z,
                SoundEvents.ENTITY_SLIME_JUMP, SoundCategory.HOSTILE, 1.15F, 1.25F);
    }

    private void executeCarpetaSeismicSlam(ServerWorld world, float dmgMult) {
        Vec3d center = new Vec3d(this.getX(), this.getY() + 0.15D, this.getZ());
        world.playSound(null, this.getX(), this.getY() + 1.2D, this.getZ(),
                SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.HOSTILE, 2.0F, 0.85F);
        world.playSound(null, this.getX(), this.getY() + 1.0D, this.getZ(),
                SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.8F, 0.85F);
        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 0.8D, this.getZ(), 2, 0.8D, 0.2D, 0.8D, 0.0D);

        for (int dirIdx = 0; dirIdx < 8; dirIdx++) {
            double angle = dirIdx * (Math.PI * 0.25D);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            for (int step = 2; step <= 11; step++) {
                double rx = center.x + cos * step;
                double rz = center.z + sin * step;
                world.spawnParticles(CARPETA_AMBER_DUST, rx, center.y + 0.25D, rz, 2, 0.1D, 0.15D, 0.1D, 0.02D);
            }
        }

        float ringDmg = (this.isEnragedPhase() ? 17.0F : 15.5F) * dmgMult;
        this.activeShockRings.add(new ActiveShockRing(center, ringDmg, 16.0F, 0.60F, 1.6F));

        int amberTheme = vfxTheme(BossAttackVfxPayload.THEME_CLAUDIA_AMBER_GOLD);
        BossAttackVfxPayload.sendToNearby(world, center, 80.0D, new BossAttackVfxPayload(
                BossAttackVfxPayload.TYPE_SLAM_PILLAR,
                center.x, this.getY(), center.z,
                0.0D, 16.0D, 0.0D,
                4.2F, 22, amberTheme
        ));
        BossAttackVfxPayload.sendToNearby(world, center, 80.0D, new BossAttackVfxPayload(
                BossAttackVfxPayload.TYPE_SHOCK_RING,
                center.x, center.y, center.z,
                1.6D, 0.0D, 0.0D,
                16.0F, 24, amberTheme
        ));
        if (this.isEnragedPhase()) {
            this.activeShockRings.add(new ActiveShockRing(center, 13.5F * dmgMult, 16.0F, 0.44F, 0.8F));
            BossAttackVfxPayload.sendToNearby(world, center, 80.0D, new BossAttackVfxPayload(
                    BossAttackVfxPayload.TYPE_SHOCK_RING,
                    center.x, center.y, center.z,
                    0.8D, 0.0D, 0.0D,
                    16.0F, 34, amberTheme
            ));
        }

        for (ServerPlayerEntity player : collectFightPlayers(world, 6.5D)) {
            player.damage(world, world.getDamageSources().mobAttack(this), 14.0F * dmgMult);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 0, false, true, true), this);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 80, 0, false, true, true), this);
        }
    }

    // Especial 3 ("Voy a abrir una carpeta de investigación"): Vórtice gravitatorio, levitación, invocación y azote contra el suelo
    private void startAbrirCarpetaAttack(ServerWorld world) {
        this.lastSpecialType = SPECIAL_ABRIR_CARPETA;
        this.levitatedPlayerUuids.clear();
        for (ServerPlayerEntity p : collectFightPlayers(world, 90.0D)) {
            this.levitatedPlayerUuids.add(p.getUuid());
        }

        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_ABRIR_CARPETA);
        this.dataTracker.set(SPECIAL_TICKS, 1);
        this.dataTracker.set(SHOWING_GIANT_CARPETA, false);
        this.dataTracker.set(SHOWING_HAND_CARPETA, true);
        this.triggerAnim("actionController", "abrir_carpeta_levitar");

        world.playSound(null, this.getX(), this.getY() + 1.2D, this.getZ(),
                SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.HOSTILE, 1.5F, 0.85F);
        announceSpecialAttack(world, "Voy a abrir una carpeta de investigación");
    }

    private void tickAbrirCarpetaAttack(ServerWorld world) {
        int ticks = this.dataTracker.get(SPECIAL_TICKS);
        float dmgMult = BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);

        if (ticks >= 8 && ticks < ABRIR_CARPETA_OPEN_END_TICK) {
            for (UUID uuid : this.levitatedPlayerUuids) {
                PlayerEntity raw = world.getPlayerByUuid(uuid);
                if (!(raw instanceof ServerPlayerEntity player) || !BossScalingHelper.isValidCombatPlayer(player)) {
                    continue;
                }
                Vec3d pull = this.getPos().subtract(player.getPos());
                double distSq = pull.x * pull.x + pull.z * pull.z;
                if (distSq > 9.0D) {
                    Vec3d dir = new Vec3d(pull.x, 0.0D, pull.z).normalize();
                    player.addVelocity(dir.x * 0.10D, 0.02D, dir.z * 0.10D);
                    player.velocityModified = true;
                    player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
                }
            }
        }

        if (ticks == ABRIR_CARPETA_OPEN_END_TICK) {
            this.dataTracker.set(SHOWING_HAND_CARPETA, false);
            world.playSound(null, this.getX(), this.getY() + 1.4D, this.getZ(),
                    SoundEvents.ENTITY_ILLUSIONER_CAST_SPELL, SoundCategory.HOSTILE, 1.6F, 0.90F);
        }

        if (ticks > ABRIR_CARPETA_OPEN_END_TICK && ticks < ABRIR_CARPETA_DROP_TICK) {
            for (UUID uuid : this.levitatedPlayerUuids) {
                PlayerEntity raw = world.getPlayerByUuid(uuid);
                if (!(raw instanceof ServerPlayerEntity player) || !BossScalingHelper.isValidCombatPlayer(player)) {
                    continue;
                }
                player.setVelocity(player.getVelocity().x * 0.65D, 0.25D, player.getVelocity().z * 0.65D);
                player.fallDistance = 0.0F;
                player.velocityModified = true;
                player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
                if (ticks % 3 == 0) {
                    world.spawnParticles(GOLD_DUST, player.getX(), player.getY() + 0.3D, player.getZ(), 3, 0.35D, 0.2D, 0.35D, 0.01D);
                }
            }
        } else if (ticks == ABRIR_CARPETA_DROP_TICK) {
            for (UUID uuid : this.levitatedPlayerUuids) {
                PlayerEntity raw = world.getPlayerByUuid(uuid);
                if (!(raw instanceof ServerPlayerEntity player) || !BossScalingHelper.isValidCombatPlayer(player)) {
                    continue;
                }
                player.setVelocity(0.0D, -1.05D, 0.0D);
                player.fallDistance = 6.5F;
                player.velocityModified = true;
                player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
                player.damage(world, world.getDamageSources().indirectMagic(this, this), 13.5F * dmgMult);
                BossAttackVfxPayload.sendToNearby(world, player.getPos(), 76.0D, new BossAttackVfxPayload(
                        BossAttackVfxPayload.TYPE_SLAM_PILLAR,
                        player.getX(), player.getY(), player.getZ(),
                        0.0D, 9.0D, 0.0D,
                        1.8F, 15, vfxTheme(BossAttackVfxPayload.THEME_CLAUDIA_GUINDA_GOLD)
                ));
            }
            BossAttackVfxPayload.sendToNearby(world, this.getPos(), 76.0D, new BossAttackVfxPayload(
                    BossAttackVfxPayload.TYPE_SHOCK_RING,
                    this.getX(), this.getY() + 0.15D, this.getZ(),
                    1.0D, 0.0D, 0.0D,
                    11.0F, 18, vfxTheme(BossAttackVfxPayload.THEME_CLAUDIA_GUINDA_GOLD)
            ));
            summonBuffedEscortsPerPlayer(world);
            world.playSound(null, this.getX(), this.getY() + 1.4D, this.getZ(),
                    SoundEvents.ENTITY_WITHER_HURT, SoundCategory.HOSTILE, 1.6F, 0.85F);
        }

        if (ticks >= ABRIR_CARPETA_DURATION_TICKS) {
            this.dataTracker.set(SHOWING_HAND_CARPETA, false);
            endSpecialAttack();
            this.specialCooldown = getAttackGapTicks();
        } else {
            this.dataTracker.set(SPECIAL_TICKS, ticks + 1);
        }
    }

    // Especial 4 ("Eeehh..."): Ráfaga abanico de Tarjetas del Bienestar en 3 descargas rápidas
    private void startRafagaTarjetasAttack(ServerWorld world) {
        this.lastSpecialType = SPECIAL_RAFAGA_TARJETAS;
        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_RAFAGA_TARJETAS);
        this.dataTracker.set(SPECIAL_TICKS, 1);
        this.dataTracker.set(SHOWING_GIANT_CARPETA, false);
        this.dataTracker.set(SHOWING_HAND_CARPETA, false);
        this.triggerAnim("actionController", "rafaga_tarjetas");

        world.playSound(null, this.getX(), this.getY() + 1.0D, this.getZ(),
                SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.HOSTILE, 1.4F, 1.25F);
        announceSpecialAttack(world, "Eeehh...");
    }

    private void tickRafagaTarjetasAttack(ServerWorld world, LivingEntity target) {
        int ticks = this.dataTracker.get(SPECIAL_TICKS);
        float dmgMult = BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);

        if (ticks < 12 && ticks % 2 == 0) {
            world.spawnParticles(GUINDA_DUST, this.getX(), this.getBodyY(0.65D), this.getZ(), 5, 0.55D, 0.35D, 0.55D, 0.02D);
        }

        if (ticks == 12 || ticks == 22 || ticks == 32) {
            int fanCount = this.isEnragedPhase() ? 5 : 4;
            double spacing = (ticks == 22) ? 0.21D : 0.17D;
            fireCardSpread(world, target, fanCount, spacing, 12.0F * dmgMult, 1.65F);
            world.spawnParticles(GOLD_DUST, this.getX(), this.getBodyY(0.6D), this.getZ(), 10, 0.5D, 0.3D, 0.5D, 0.04D);
            BossAttackVfxPayload.sendToNearby(world, this.getPos(), 76.0D, new BossAttackVfxPayload(
                    BossAttackVfxPayload.TYPE_CRESCENT_ARC,
                    this.getX(), this.getBodyY(0.55D), this.getZ(),
                    target.getX(), target.getBodyY(0.55D), target.getZ(),
                    4.5F, 11, vfxTheme(BossAttackVfxPayload.THEME_CLAUDIA_GUINDA_GOLD)
            ));
        }

        if (ticks >= RAFAGA_TARJETAS_DURATION_TICKS) {
            endSpecialAttack();
            this.specialCooldown = getAttackGapTicks();
        } else {
            this.dataTracker.set(SPECIAL_TICKS, ticks + 1);
        }
    }

    // Especial 5 ("Six Seven"): Sellos de decreto en el suelo con telegrafiado circular antes de explotar
    private void startSellosGuindaAttack(ServerWorld world) {
        this.lastSpecialType = SPECIAL_SELLOS_GUINDA;
        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_SELLOS_GUINDA);
        this.dataTracker.set(SPECIAL_TICKS, 1);
        this.dataTracker.set(SHOWING_GIANT_CARPETA, false);
        this.dataTracker.set(SHOWING_HAND_CARPETA, true);
        this.triggerAnim("actionController", "sellos_guinda");

        world.playSound(null, this.getX(), this.getY() + 1.0D, this.getZ(),
                SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, SoundCategory.HOSTILE, 1.45F, 1.05F);
        announceSpecialAttack(world, "Six Seven");
    }

    private void tickSellosGuindaAttack(ServerWorld world, LivingEntity target) {
        int ticks = this.dataTracker.get(SPECIAL_TICKS);
        float dmgMult = BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);

        if (ticks == 12 || (this.isEnragedPhase() && ticks == 22)) {
            int sealCount = (ticks == 12 ? 3 : 2) + Math.min(2, this.scaledExtraPlayers);
            spawnSellosBeneathPlayers(world, target, sealCount, 16.0F * dmgMult);
        }

        if (ticks == 32) {
            this.dataTracker.set(SHOWING_HAND_CARPETA, false);
        }

        if (ticks >= SELLOS_GUINDA_DURATION_TICKS) {
            this.dataTracker.set(SHOWING_HAND_CARPETA, false);
            endSpecialAttack();
            this.specialCooldown = getAttackGapTicks();
        } else {
            this.dataTracker.set(SPECIAL_TICKS, ticks + 1);
        }
    }

    private void spawnSellosBeneathPlayers(ServerWorld world, LivingEntity fallbackTarget, int totalSeals, float damage) {
        List<ServerPlayerEntity> players = collectFightPlayers(world, 64.0D);
        for (int i = 0; i < totalSeals; i++) {
            LivingEntity anchorTarget = !players.isEmpty() ? players.get(i % players.size()) : fallbackTarget;
            double offsetRadius = (i < players.size()) ? 0.5D : (2.5D + this.random.nextDouble() * 3.5D);
            double angle = this.random.nextDouble() * (Math.PI * 2.0D);
            double sx = anchorTarget.getX() + Math.cos(angle) * offsetRadius + anchorTarget.getVelocity().x * 4.0D;
            double sz = anchorTarget.getZ() + Math.sin(angle) * offsetRadius + anchorTarget.getVelocity().z * 4.0D;
            int sy = findSurfaceY(world, MathHelper.floor(sx), MathHelper.floor(anchorTarget.getY()), MathHelper.floor(sz));
            Vec3d sealCenter = new Vec3d(sx, sy + 0.1D, sz);
            this.pendingSeals.add(new PendingSeal(sealCenter, 2.55D, damage, 36));
            BossAttackVfxPayload.sendToNearby(world, sealCenter, 76.0D, new BossAttackVfxPayload(
                    BossAttackVfxPayload.TYPE_GROUND_SEAL,
                    sealCenter.x, sealCenter.y, sealCenter.z,
                    0.0D, 0.0D, 0.0D,
                    2.55F, 36, vfxTheme(BossAttackVfxPayload.THEME_CLAUDIA_GUINDA_GOLD)
            ));
        }
        world.playSound(null, this.getX(), this.getY() + 1.0D, this.getZ(),
                SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.HOSTILE, 1.4F, 0.85F);
    }

    // Especial 6 ("Yo escondí a Debani"): Paso relámpago de flanqueo + barrido circular de carpeta rompe-escudos
    private void startPasoRelampagoAttack(ServerWorld world, LivingEntity target) {
        this.lastSpecialType = SPECIAL_PASO_RELAMPAGO;
        this.pointedVictimUuid = target.getUuid();
        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_PASO_RELAMPAGO);
        this.dataTracker.set(SPECIAL_TICKS, 1);
        this.dataTracker.set(SHOWING_GIANT_CARPETA, false);
        this.dataTracker.set(SHOWING_HAND_CARPETA, true);
        this.triggerAnim("actionController", "paso_relampago");

        world.playSound(null, this.getX(), this.getY() + 1.0D, this.getZ(),
                SoundEvents.ENTITY_ILLUSIONER_PREPARE_MIRROR, SoundCategory.HOSTILE, 1.35F, 1.15F);
        announceSpecialAttack(world, "Yo escondí a Debani");
    }

    private void tickPasoRelampagoAttack(ServerWorld world, LivingEntity fallbackTarget) {
        int ticks = this.dataTracker.get(SPECIAL_TICKS);
        float dmgMult = BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
        LivingEntity victim = resolveVictimOrFallback(world, fallbackTarget);

        if (ticks == PASO_RELAMPAGO_DASH_TICK) {
            Vec3d oldPos = new Vec3d(this.getX(), this.getBodyY(0.5D), this.getZ());
            world.spawnParticles(GUINDA_DUST, this.getX(), this.getBodyY(0.5D), this.getZ(), 20, 0.5D, 0.7D, 0.5D, 0.04D);
            world.spawnParticles(GOLD_DUST, this.getX(), this.getBodyY(0.5D), this.getZ(), 14, 0.45D, 0.65D, 0.45D, 0.03D);

            Vec3d dashTarget = findFlankDashPos(world, victim);
            if (dashTarget != null) {
                this.refreshPositionAndAngles(dashTarget.x, dashTarget.y, dashTarget.z, this.getYaw(), 0.0F);
                this.getLookControl().lookAt(victim, 90.0F, 45.0F);
            }
            Vec3d newPos = new Vec3d(this.getX(), this.getBodyY(0.5D), this.getZ());
            BossAttackVfxPayload.sendToNearby(world, newPos, 76.0D, new BossAttackVfxPayload(
                    BossAttackVfxPayload.TYPE_DASH_STREAK,
                    oldPos.x, oldPos.y, oldPos.z,
                    newPos.x, newPos.y, newPos.z,
                    0.65F, 14, vfxTheme(BossAttackVfxPayload.THEME_CLAUDIA_GUINDA_GOLD)
            ));
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.HOSTILE, 1.35F, 1.2F);
            world.spawnParticles(GOLD_DUST, this.getX(), this.getBodyY(0.55D), this.getZ(), 20, 0.6D, 0.7D, 0.6D, 0.05D);
        }

        if (ticks == 14) {
            this.dataTracker.set(SHOWING_HAND_CARPETA, false);
            this.dataTracker.set(SHOWING_GIANT_CARPETA, true);
        }

        if (ticks == PASO_RELAMPAGO_SLASH_TICK) {
            executeCircularCarpetaSweep(world, dmgMult);
        }

        if (ticks == 27) {
            this.dataTracker.set(SHOWING_GIANT_CARPETA, false);
        }

        if (ticks >= PASO_RELAMPAGO_DURATION_TICKS) {
            this.dataTracker.set(SHOWING_GIANT_CARPETA, false);
            this.dataTracker.set(SHOWING_HAND_CARPETA, false);
            endSpecialAttack();
            this.specialCooldown = getAttackGapTicks();
        } else {
            this.dataTracker.set(SPECIAL_TICKS, ticks + 1);
        }
    }

    private LivingEntity resolveVictimOrFallback(ServerWorld world, LivingEntity fallback) {
        if (this.pointedVictimUuid != null) {
            PlayerEntity p = world.getPlayerByUuid(this.pointedVictimUuid);
            if (BossScalingHelper.isValidCombatPlayer(p)) {
                return p;
            }
        }
        return fallback;
    }

    @Nullable
    private Vec3d findFlankDashPos(ServerWorld world, LivingEntity victim) {
        double baseAngle = this.random.nextDouble() * (Math.PI * 2.0D);
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = baseAngle + attempt * (Math.PI * 0.25D);
            double dist = 3.0D + (attempt % 2) * 0.8D;
            int tx = MathHelper.floor(victim.getX() + Math.cos(angle) * dist);
            int tz = MathHelper.floor(victim.getZ() + Math.sin(angle) * dist);
            int ty = findSurfaceY(world, tx, MathHelper.floor(victim.getY()), tz);
            BlockPos candidate = new BlockPos(tx, ty, tz);
            if (world.isChunkLoaded(candidate)
                    && world.getBlockState(candidate.down()).isSolidBlock(world, candidate.down())
                    && world.getBlockState(candidate).getCollisionShape(world, candidate).isEmpty()
                    && world.getBlockState(candidate.up()).getCollisionShape(world, candidate.up()).isEmpty()) {
                return Vec3d.ofBottomCenter(candidate);
            }
        }
        return null;
    }

    private void executeCircularCarpetaSweep(ServerWorld world, float dmgMult) {
        double radius = 4.3D;
        world.playSound(null, this.getX(), this.getY() + 1.0D, this.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.HOSTILE, 1.65F, 0.85F);
        world.playSound(null, this.getX(), this.getY() + 1.0D, this.getZ(),
                SoundEvents.ENTITY_IRON_GOLEM_ATTACK, SoundCategory.HOSTILE, 1.4F, 1.1F);

        for (int i = 0; i < 28; i++) {
            double angle = (Math.PI * 2.0D * i) / 28.0D;
            double px = this.getX() + Math.cos(angle) * radius * 0.85D;
            double pz = this.getZ() + Math.sin(angle) * radius * 0.85D;
            world.spawnParticles((i % 2 == 0) ? GUINDA_DUST : GOLD_DUST,
                    px, this.getBodyY(0.45D), pz, 1, 0.08D, 0.1D, 0.08D, 0.02D);
            if (i % 4 == 0) {
                world.spawnParticles(ParticleTypes.SWEEP_ATTACK, px, this.getBodyY(0.5D), pz, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        BossAttackVfxPayload.sendToNearby(world, this.getPos(), 76.0D, new BossAttackVfxPayload(
                BossAttackVfxPayload.TYPE_WHIRLWIND_SLASH,
                this.getX(), this.getY(), this.getZ(),
                0.0D, 0.0D, 0.0D,
                (float) radius, 14, vfxTheme(BossAttackVfxPayload.THEME_CLAUDIA_GUINDA_GOLD)
        ));

        float sweepDamage = (this.isEnragedPhase() ? 18.5F : 16.0F) * dmgMult;
        DamageSource mobSource = world.getDamageSources().mobAttack(this);
        for (ServerPlayerEntity player : collectFightPlayers(world, radius)) {
            if (player.blockedByShield(mobSource)) {
                ItemStack activeShield = player.getActiveItem();
                if (!activeShield.isEmpty()) {
                    activeShield.damage(8, player, LivingEntity.getSlotForHand(player.getActiveHand()));
                    player.disableShield(activeShield.copy());
                }
                world.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ITEM_SHIELD_BREAK, SoundCategory.PLAYERS, 1.15F, 0.95F);
            }
            player.damage(world, mobSource, sweepDamage);
            Vec3d push = player.getPos().subtract(this.getPos());
            Vec3d horiz = new Vec3d(push.x, 0.0D, push.z);
            horiz = horiz.lengthSquared() < 0.01D ? new Vec3d(1.0D, 0.0D, 0.0D) : horiz.normalize();
            player.addVelocity(horiz.x * 1.25D, 0.35D, horiz.z * 1.25D);
            player.velocityModified = true;
            player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
        }

        if (this.isEnragedPhase()) {
            fireRadialCardRing(world, 6, 11.0F * dmgMult);
        }
    }

    private void fireCardSpread(
            ServerWorld world,
            LivingEntity aim,
            int count,
            double spacingRad,
            float damage,
            float speed
    ) {
        Vec3d origin = new Vec3d(this.getX(), this.getBodyY(0.65D), this.getZ());
        Vec3d targetPos = new Vec3d(aim.getX(), aim.getBodyY(0.5D), aim.getZ());
        Vec3d dir = targetPos.subtract(origin).normalize();
        double half = (count - 1) * 0.5D;

        for (int i = 0; i < count; i++) {
            double angle = (i - half) * spacingRad;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            Vec3d shotDir = new Vec3d(dir.x * cos - dir.z * sin, dir.y, dir.x * sin + dir.z * cos);

            BienestarCardProjectileEntity card = new BienestarCardProjectileEntity(
                    world, this, new ItemStack(ModItem.BIENESTAR_CARD), damage
            );
            card.setPosition(origin.x + shotDir.x * 0.7D, origin.y, origin.z + shotDir.z * 0.7D);
            card.setVelocity(shotDir.x, shotDir.y, shotDir.z, speed, 0.9F);
            world.spawnEntity(card);
        }

        world.playSound(null, origin.x, origin.y, origin.z,
                SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.HOSTILE, 1.1F, 1.15F);
    }

    private void fireRadialCardRing(ServerWorld world, int count, float damage) {
        Vec3d origin = new Vec3d(this.getX(), this.getBodyY(0.6D), this.getZ());
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2.0D * i) / count;
            Vec3d shotDir = new Vec3d(Math.cos(angle), 0.04D, Math.sin(angle));
            BienestarCardProjectileEntity card = new BienestarCardProjectileEntity(
                    world, this, new ItemStack(ModItem.BIENESTAR_CARD), damage
            );
            card.setPosition(origin.x + shotDir.x * 0.7D, origin.y, origin.z + shotDir.z * 0.7D);
            card.setVelocity(shotDir.x, shotDir.y, shotDir.z, 1.45F, 0.5F);
            world.spawnEntity(card);
        }
    }

    private void tickActiveShockRings(ServerWorld world) {
        if (this.activeShockRings.isEmpty()) {
            return;
        }
        boolean emitParticles = (this.age & 1) == 0;
        Iterator<ActiveShockRing> it = this.activeShockRings.iterator();
        while (it.hasNext()) {
            ActiveShockRing ring = it.next();
            ring.currentRadius += ring.speedPerTick;
            if (ring.currentRadius > ring.maxRadius) {
                it.remove();
                continue;
            }

            if (emitParticles) {
                int particles = Math.min(44, Math.max(12, MathHelper.ceil(ring.currentRadius * 2.5F)));
                for (int i = 0; i < particles; i++) {
                    double angle = (Math.PI * 2.0D * i) / particles;
                    double px = ring.center.x + Math.cos(angle) * ring.currentRadius;
                    double pz = ring.center.z + Math.sin(angle) * ring.currentRadius;
                    world.spawnParticles((i % 2 == 0) ? CARPETA_AMBER_DUST : GOLD_DUST,
                            px, ring.center.y, pz, 1, 0.05D, 0.08D, 0.05D, 0.01D);
                }
            }

            for (ServerPlayerEntity player : collectFightPlayers(world, ring.maxRadius + 2.0D)) {
                if (ring.hitPlayers.contains(player.getUuid())) {
                    continue;
                }
                double dx = player.getX() - ring.center.x;
                double dz = player.getZ() - ring.center.z;
                double horizDist = Math.sqrt(dx * dx + dz * dz);
                if (Math.abs(horizDist - ring.currentRadius) <= 1.15D
                        && player.getY() <= ring.center.y + 0.65D) {
                    ring.hitPlayers.add(player.getUuid());
                    player.damage(world, world.getDamageSources().indirectMagic(this, this), ring.damage);
                    Vec3d push = horizDist > 0.05D
                            ? new Vec3d(dx / horizDist, 0.0D, dz / horizDist)
                            : new Vec3d(1.0D, 0.0D, 0.0D);
                    player.addVelocity(push.x * 0.85D, 0.42D, push.z * 0.85D);
                    player.velocityModified = true;
                    player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
                }
            }
        }
    }

    private void tickPendingSeals(ServerWorld world) {
        if (this.pendingSeals.isEmpty()) {
            return;
        }
        Iterator<PendingSeal> it = this.pendingSeals.iterator();
        while (it.hasNext()) {
            PendingSeal seal = it.next();
            seal.ticksRemaining--;
            if (seal.ticksRemaining > 0) {
                if (seal.ticksRemaining % 3 == 0) {
                    int pts = 10;
                    for (int i = 0; i < pts; i++) {
                        double angle = (Math.PI * 2.0D * i) / pts;
                        double px = seal.center.x + Math.cos(angle) * seal.radius;
                        double pz = seal.center.z + Math.sin(angle) * seal.radius;
                        world.spawnParticles((i % 2 == 0) ? GUINDA_DUST : GOLD_DUST,
                                px, seal.center.y, pz, 1, 0.04D, 0.04D, 0.04D, 0.01D);
                    }
                }
                continue;
            }

            world.playSound(null, seal.center.x, seal.center.y, seal.center.z,
                    SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 0.95F, 1.15F);
            world.spawnParticles(ParticleTypes.GUST_EMITTER_SMALL, seal.center.x, seal.center.y + 0.3D, seal.center.z, 2, 0.4D, 0.2D, 0.4D, 0.02D);
            world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, seal.center.x, seal.center.y + 0.4D, seal.center.z, 10, 0.7D, 0.4D, 0.7D, 0.04D);

            double rSq = seal.radius * seal.radius;
            for (ServerPlayerEntity player : collectFightPlayers(world, 64.0D)) {
                double dx = player.getX() - seal.center.x;
                double dz = player.getZ() - seal.center.z;
                if (dx * dx + dz * dz <= rSq && Math.abs(player.getY() - seal.center.y) <= 2.4D) {
                    player.damage(world, world.getDamageSources().indirectMagic(this, this), seal.damage);
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1, false, true, true), this);
                }
            }
            it.remove();
        }
    }

    private void summonBuffedEscortsPerPlayer(ServerWorld world) {
        List<ServerPlayerEntity> activePlayers = collectFightPlayers(world, 100.0D);
        if (activePlayers.isEmpty()) {
            return;
        }

        int existingSummons = world.getEntitiesByClass(
                MobEntity.class,
                this.getBoundingBox().expand(120.0D),
                m -> m.isAlive() && m.getCommandTags().contains(CLAUDIA_SUMMON_TAG)
        ).size();
        int perPlayerCount = this.isEnragedPhase() ? 2 : 1;
        int maxTotalSummons = Math.min(6, Math.max(2, 2 + activePlayers.size()));
        int remainingBudget = Math.max(0, maxTotalSummons - existingSummons);

        for (ServerPlayerEntity player : activePlayers) {
            for (int i = 0; i < perPlayerCount && remainingBudget > 0; i++) {
                double angle = i * (Math.PI * 2.0D / perPlayerCount) + this.random.nextDouble() * 0.35D;
                double dist = 4.0D + this.random.nextDouble() * 3.0D;
                int sx = MathHelper.floor(player.getX() + Math.cos(angle) * dist);
                int sz = MathHelper.floor(player.getZ() + Math.sin(angle) * dist);
                int sy = findSurfaceY(world, sx, MathHelper.floor(this.getY()), sz);

                MobEntity mob = spawnPalacioInvestigationMob(world, new BlockPos(sx, sy, sz));
                if (mob != null) {
                    mob.setTarget(player);
                    remainingBudget--;
                }
            }
        }
    }

    @Nullable
    private MobEntity spawnPalacioInvestigationMob(ServerWorld world, BlockPos spawnPos) {
        int roll = this.random.nextInt(4);
        EntityType<PalacioNacionalMobEntity> escortType = switch (roll) {
            case 0 -> ModEntities.PALACIO_ABANDERADO;
            case 1 -> ModEntities.PALACIO_SERVIDOR_NACION;
            case 2 -> ModEntities.PALACIO_VOCERO_MANANERA;
            default -> ModEntities.PALACIO_GRANADERO;
        };
        PalacioNacionalMobEntity escort = escortType.create(world, SpawnReason.MOB_SUMMONED);
        if (escort == null) {
            return null;
        }
        escort.addCommandTag(CLAUDIA_SUMMON_TAG);
        if (this.isAntiClone()) {
            escort.addCommandTag(AntiLonTerryDungeonManager.ANTI_SUMMON_TAG);
        }
        escort.refreshPositionAndAngles(
                spawnPos.getX() + 0.5D,
                spawnPos.getY(),
                spawnPos.getZ() + 0.5D,
                this.random.nextFloat() * 360.0F,
                0.0F
        );
        escort.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 1200, 0, false, true, true));
        escort.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 1200, 0, false, true, true));
        world.spawnEntity(escort);

        world.spawnParticles(GOLD_DUST, escort.getX(), escort.getBodyY(0.5D), escort.getZ(), 10, 0.35D, 0.45D, 0.35D, 0.03D);
        return escort;
    }

    private void discardSummonedInvestigationMobs(ServerWorld world) {
        for (MobEntity summon : world.getEntitiesByClass(
                MobEntity.class,
                this.getBoundingBox().expand(140.0D),
                m -> m.getCommandTags().contains(CLAUDIA_SUMMON_TAG)
        )) {
            summon.discard();
        }
    }

    private int findSurfaceY(ServerWorld world, int x, int approxY, int z) {
        for (int dy = 5; dy >= -8; dy--) {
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

    // Configuración de botín y relaciones de combate
    @Override
    public boolean canTarget(LivingEntity target) {
        if (this.isAntiClone() && AntiLonTerryDungeonManager.isAntiTeam(target)) {
            return false;
        }
        if (target instanceof ClaudiaSheinbaumEntity
                || target instanceof AmloEntity
                || target instanceof PibbleEntity
                || target.getCommandTags().contains(CLAUDIA_SUMMON_TAG)) {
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
        if (attacker instanceof ClaudiaSheinbaumEntity
                || attacker instanceof AmloEntity
                || (attacker != null && attacker.getCommandTags().contains(CLAUDIA_SUMMON_TAG))) {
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
            this.activeWallSlams.clear();
            this.activeShockRings.clear();
            this.pendingSeals.clear();
            discardSummonedInvestigationMobs(serverWorld);

            if (this.isAntiClone()) {
                serverWorld.spawnParticles(ANTI_CYAN_DUST, this.getX(), this.getBodyY(0.55D), this.getZ(), 28, 0.7D, 0.9D, 0.7D, 0.06D);
                serverWorld.spawnParticles(ANTI_PURPLE_DUST, this.getX(), this.getBodyY(0.55D), this.getZ(), 28, 0.7D, 0.9D, 0.7D, 0.06D);
                serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                        ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 1.4F, 0.95F);
                AntiLonTerryDungeonManager.onAntiCloneDefeated(serverWorld, this);
            } else {
                serverWorld.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getBodyY(0.5D), this.getZ(), 2, 0.3D, 0.3D, 0.3D, 0.0D);
                serverWorld.spawnParticles(ParticleTypes.FIREWORK, this.getX(), this.getBodyY(0.8D), this.getZ(), 90, 1.5D, 1.2D, 1.5D, 0.22D);
                serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.MASTER, 1.6F, 1.0F);

                int extra = this.scaledExtraPlayers;
                this.dropStack(serverWorld, new ItemStack(ModItem.TECLATOTEM, 1 + extra / 2));
                this.dropStack(serverWorld, new ItemStack(ModItem.LONTOTEM, 1 + (extra + 1) / 2));
                this.dropStack(serverWorld, new ItemStack(ModItem.SOCCER_BALL, 1));
                this.dropStack(serverWorld, new ItemStack(ModItem.ANORITA_UPGRADE_SMITHING_TEMPLATE, 1 + extra));
                this.dropStack(serverWorld, new ItemStack(ModItem.REFINED_SCARLET_INGOT, 8 + this.random.nextInt(5) + 4 * extra));
                this.dropStack(serverWorld, new ItemStack(ModItem.SCARLET_INGOT, 10 + this.random.nextInt(5) + 4 * extra));
                this.dropStack(serverWorld, new ItemStack(ModItem.TONY_COIN, 16 + this.random.nextInt(9) + 8 * extra));
                this.dropStack(serverWorld, new ItemStack(ModItem.BIENESTAR_CARD, 12 + this.random.nextInt(7) + 4 * extra));
                this.dropStack(serverWorld, new ItemStack(ModItem.CHOCOLATE_DEL_BIENESTAR, 6 + this.random.nextInt(5) + 3 * extra));
                this.dropStack(serverWorld, new ItemStack(ModItem.MOTO_DE_ROQUE, 1));

                StoryProgressionState story = StoryProgressionState.get(serverWorld.getServer());
                if (story != null) {
                    story.recordSpecialObject(Top1SpecialItemHelper.KEY_MOTO_DE_ROQUE);
                }

                boolean insidePalacioOverworld = serverWorld.getRegistryKey() == World.OVERWORLD
                        && PalacioNacionalStructure.isPosInPalacioNacional(serverWorld, this.getBlockPos());
                if (insidePalacioOverworld) {
                    if (story != null) {
                        StoryProgressionState.broadcastToAll(serverWorld.getServer());
                    }
                    PalacioNacionalHordeManager.triggerPostClaudiaHordes(serverWorld);
                } else {
                    if (story != null) {
                        story.advancePast(StoryStep.DEFEAT_PALACIO_NACIONAL);
                        StoryProgressionState.broadcastToAll(serverWorld.getServer());
                    }
                    DungeonProgressionState.recordBossDefeated(serverWorld, DungeonProgressionState.DungeonStage.PALACIO_NACIONAL);
                    StoryNpcManager.spawnAmloAllyAfterClaudia(serverWorld, this.getPos());
                }
            }
        }
        this.bossBar.clearPlayers();
        super.onDeath(damageSource);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && this.getWorld() instanceof ServerWorld serverWorld) {
            this.activeShockRings.clear();
            this.pendingSeals.clear();
            discardSummonedInvestigationMobs(serverWorld);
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
        nbt.putBoolean("EnragedPhase", this.isEnragedPhase());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.dataTracker.set(ENRAGED_PHASE, nbt.getBoolean("EnragedPhase"));
        this.setAntiClone(nbt.getBoolean("AntiClone"));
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
                        .triggerableAnim("no_responder_point", NO_RESPONDER_ANIM)
                        .triggerableAnim("estamos_hablando_futbol", FUTBOL_CARPETA_ANIM)
                        .triggerableAnim("abrir_carpeta_levitar", ABRIR_CARPETA_ANIM)
                        .triggerableAnim("rafaga_tarjetas", RAFAGA_TARJETAS_ANIM)
                        .triggerableAnim("sellos_guinda", SELLOS_GUINDA_ANIM)
                        .triggerableAnim("paso_relampago", PASO_RELAMPAGO_ANIM)
        );
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
