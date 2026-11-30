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
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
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
import pruebano1.modid.world.AntiLonTerryDungeonManager;
import pruebano1.modid.world.DungeonProgressionState;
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
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Jefe Final de la 4.ª Dungeon (El Palacio Nacional): Claudia Sheinbaum.
 * - Se invoca dentro del Palacio Nacional usando la "INE" sobre la "Casilla Electoral".
 * - Pelea exclusivamente con 3 ataques especiales:
 *   1. "No voy a responder eso": señala al jugador más cercano y lo lanza con fuerza extrema hasta
 *      que se estrella contra una pared del recinto causando muchísimo daño.
 *   2. "Estamos hablando de Futbol": dispara una gran ráfaga de balones de fútbol y al final extiende
 *      los brazos mientras aparece detrás de ella una enorme "Carpeta de Investigación" por unos segundos,
 *      infligiendo mucho daño global y hasta 4 efectos negativos sin importar donde estén los jugadores.
 *   3. "Voy abrir una carpeta de investigacion": abre con sus manos una carpeta de investigación, levanta
 *      a todos los jugadores haciéndolos levitar para luego dejarlos caer e invocar 6 enemigos por jugador
 *      con efectos buff (mobs temporales listos para enchufar los mobs propios de esta dungeon).
 */
public class ClaudiaSheinbaumEntity extends HostileEntity implements GeoEntity {

    public static final String CLAUDIA_SUMMON_TAG = "claudia_investigacion_summon";

    public static final int SPECIAL_NONE = 0;
    public static final int SPECIAL_NO_RESPONDER = 1;
    public static final int SPECIAL_FUTBOL_CARPETA = 2;
    public static final int SPECIAL_ABRIR_CARPETA = 3;

    private static final int ATTACK_GAP_TICKS = 105; // 5.25 s entre especiales

    private static final int NO_RESPONDER_LAUNCH_TICK = 18;
    private static final int NO_RESPONDER_DURATION_TICKS = 42;

    private static final int FUTBOL_CARPETA_APPEAR_TICK = 60;
    private static final int FUTBOL_CARPETA_STRIKE_TICK = 88;
    private static final int FUTBOL_CARPETA_DURATION_TICKS = 116;

    private static final int ABRIR_CARPETA_OPEN_END_TICK = 30;
    private static final int ABRIR_CARPETA_DROP_TICK = 82;
    private static final int ABRIR_CARPETA_DURATION_TICKS = 96;

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation SPAWN_INTRO_ANIM = RawAnimation.begin().thenPlay("spawn_intro");
    private static final RawAnimation NO_RESPONDER_ANIM = RawAnimation.begin().thenPlay("no_responder_point");
    private static final RawAnimation FUTBOL_CARPETA_ANIM = RawAnimation.begin().thenPlay("estamos_hablando_futbol");
    private static final RawAnimation ABRIR_CARPETA_ANIM = RawAnimation.begin().thenPlay("abrir_carpeta_levitar");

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

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private final ServerBossBar bossBar = new ServerBossBar(
            Text.translatable("entity.prueba_no1.claudia_sheinbaum"),
            BossBar.Color.GREEN,
            BossBar.Style.NOTCHED_10
    );

    private int specialCooldown = 30;
    private int lastSpecialType = SPECIAL_NONE;
    private int scaledExtraPlayers = 0;

    @Nullable
    private UUID pointedVictimUuid = null;
    private final List<SlamVictim> activeWallSlams = new ArrayList<>();
    private final List<UUID> levitatedPlayerUuids = new ArrayList<>();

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
        }
    }

    private int getAttackGapTicks() {
        return this.isAntiClone() ? 130 : ATTACK_GAP_TICKS;
    }

    public static DefaultAttributeContainer.Builder createClaudiaAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 1200.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.30D)
                .add(EntityAttributes.ATTACK_DAMAGE, 0.0D)
                .add(EntityAttributes.ARMOR, 11.0D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.95D)
                .add(EntityAttributes.FOLLOW_RANGE, 76.0D)
                .add(EntityAttributes.STEP_HEIGHT, 1.2D);
    }

    @Override
    protected void initGoals() {
        // Sin MeleeAttackGoal: combate exclusivamente basado en ataques especiales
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
        this.specialCooldown = 30;
        this.triggerAnim("actionController", "spawn_intro");
        world.playSound(null, x, y, z, SoundEvents.BLOCK_BELL_RESONATE, SoundCategory.HOSTILE, 1.5F, 1.05F);
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);

        if (this.isAntiClone() && this.age % 8 == 0) {
            world.spawnParticles(ANTI_CYAN_DUST, this.getX(), this.getBodyY(0.55D), this.getZ(), 2, 0.4D, 0.55D, 0.4D, 0.01D);
            world.spawnParticles(ANTI_PURPLE_DUST, this.getX(), this.getBodyY(0.55D), this.getZ(), 2, 0.4D, 0.55D, 0.4D, 0.01D);
        }

        if (this.age % 20 == 0) {
            this.scaledExtraPlayers = BossScalingHelper.updateBossScaling(world, this, 76.0D);
        }

        this.bossBar.setPercent(Math.max(0.0F, this.getHealth() / this.getMaxHealth()));
        tickActiveWallSlams(world);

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
        this.getLookControl().lookAt(target, 38.0F, 38.0F);
        if (active == SPECIAL_NONE) {
            updateTacticalMovement(target);
        } else {
            this.getNavigation().stop();
        }

        boolean moved = this.getVelocity().horizontalLengthSquared() > 0.0025D || !this.getNavigation().isIdle();
        this.dataTracker.set(MOVING, active == SPECIAL_NONE && moved);

        tickSpecialAttacks(world, target);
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
        double distSq = this.squaredDistanceTo(target);
        if (distSq > 16.0D * 16.0D) {
            this.getNavigation().startMovingTo(target, 1.05D);
        } else if (distSq < 5.5D * 5.5D) {
            Vec3d away = this.getPos().subtract(target.getPos());
            Vec3d horiz = new Vec3d(away.x, 0.0D, away.z);
            horiz = horiz.lengthSquared() < 0.01D ? new Vec3d(1.0D, 0.0D, 0.0D) : horiz.normalize();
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
                case SPECIAL_NO_RESPONDER -> startNoResponderAttack(world, target);
                case SPECIAL_FUTBOL_CARPETA -> startFutbolCarpetaAttack(world);
                default -> startAbrirCarpetaAttack(world);
            }
            return;
        }

        if (active == SPECIAL_NO_RESPONDER) {
            tickNoResponderAttack(world);
        } else if (active == SPECIAL_FUTBOL_CARPETA) {
            tickFutbolCarpetaAttack(world, target);
        } else if (active == SPECIAL_ABRIR_CARPETA) {
            tickAbrirCarpetaAttack(world);
        }
    }

    private int chooseNextSpecial() {
        int[] candidates = {SPECIAL_NO_RESPONDER, SPECIAL_FUTBOL_CARPETA, SPECIAL_ABRIR_CARPETA};
        int start = this.random.nextInt(candidates.length);
        for (int i = 0; i < candidates.length; i++) {
            int pick = candidates[(start + i) % candidates.length];
            if (pick != this.lastSpecialType) {
                return pick;
            }
        }
        return SPECIAL_FUTBOL_CARPETA;
    }

    private void endSpecialAttack() {
        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NONE);
        this.dataTracker.set(SPECIAL_TICKS, 0);
        this.dataTracker.set(SHOWING_GIANT_CARPETA, false);
        this.dataTracker.set(SHOWING_HAND_CARPETA, false);
        this.pointedVictimUuid = null;
        this.levitatedPlayerUuids.clear();
    }

    // -------------------------------------------------------------------------
    // ATAQUE ESPECIAL 1: "No voy a responder eso"
    // -------------------------------------------------------------------------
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
                SoundEvents.ENTITY_EVOKER_PREPARE_ATTACK, SoundCategory.HOSTILE, 1.35F, 1.05F);
    }

    private void tickNoResponderAttack(ServerWorld world) {
        int ticks = this.dataTracker.get(SPECIAL_TICKS);
        PlayerEntity raw = this.pointedVictimUuid != null ? world.getPlayerByUuid(this.pointedVictimUuid) : null;
        if (ticks < NO_RESPONDER_LAUNCH_TICK && raw instanceof ServerPlayerEntity victim && BossScalingHelper.isValidCombatPlayer(victim)) {
            this.getLookControl().lookAt(victim, 90.0F, 45.0F);
            if (ticks % 2 == 0) {
                world.spawnParticles(GUINDA_DUST, victim.getX(), victim.getBodyY(0.5D), victim.getZ(), 4, 0.35D, 0.4D, 0.35D, 0.02D);
            }
        } else if (ticks == NO_RESPONDER_LAUNCH_TICK && raw instanceof ServerPlayerEntity victim && BossScalingHelper.isValidCombatPlayer(victim)) {
            Vec3d diff = victim.getPos().subtract(this.getPos());
            Vec3d horiz = new Vec3d(diff.x, 0.0D, diff.z);
            if (horiz.lengthSquared() < 0.001D) {
                double yawRad = Math.toRadians(this.getYaw() + 90.0D);
                horiz = new Vec3d(Math.cos(yawRad), 0.0D, Math.sin(yawRad));
            } else {
                horiz = horiz.normalize();
            }
            this.activeWallSlams.add(new SlamVictim(victim.getUuid(), horiz.x, horiz.z, 32));
            victim.setVelocity(horiz.x * 2.65D, 0.22D, horiz.z * 2.65D);
            victim.velocityModified = true;
            victim.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(victim));

            world.playSound(null, this.getX(), this.getY() + 1.0D, this.getZ(),
                    SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.HOSTILE, 1.8F, 1.10F);
            world.spawnParticles(ParticleTypes.SONIC_BOOM, victim.getX(), victim.getBodyY(0.5D), victim.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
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

            if (hitWall && slam.ticksRemaining <= 30) {
                victim.setVelocity(0.0D, 0.0D, 0.0D);
                victim.velocityModified = true;
                victim.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(victim));
                victim.fallDistance = 0.0F;

                victim.damage(world, world.getDamageSources().mobAttack(this), 26.0F * dmgMult);
                victim.damage(world, world.getDamageSources().indirectMagic(this, this), 8.0F * dmgMult);
                victim.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 50, 1, false, true, true), this);

                world.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                        SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.HOSTILE, 1.8F, 0.70F);
                world.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                        SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.7F, 0.85F);
                world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, victim.getX(), victim.getBodyY(0.5D), victim.getZ(), 1, 0.1D, 0.1D, 0.1D, 0.0D);
                world.spawnParticles(GUINDA_DUST, victim.getX(), victim.getBodyY(0.5D), victim.getZ(), 24, 0.7D, 0.7D, 0.7D, 0.08D);
                it.remove();
                continue;
            }

            slam.ticksRemaining--;
            if (slam.ticksRemaining <= 0) {
                // Respaldo en campo abierto si no hubo ninguna pared en el trayecto
                victim.damage(world, world.getDamageSources().mobAttack(this), 18.0F * dmgMult);
                it.remove();
                continue;
            }

            victim.setVelocity(slam.pushDirX * 2.65D, 0.08D, slam.pushDirZ * 2.65D);
            victim.fallDistance = 0.0F;
            victim.velocityModified = true;
            victim.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(victim));
            world.spawnParticles(ParticleTypes.CLOUD, victim.getX(), victim.getBodyY(0.4D), victim.getZ(), 2, 0.2D, 0.2D, 0.2D, 0.02D);
        }
    }

    // -------------------------------------------------------------------------
    // ATAQUE ESPECIAL 2: "Estamos hablando de Futbol" -> "Carpeta de Investigación"
    // -------------------------------------------------------------------------
    private void startFutbolCarpetaAttack(ServerWorld world) {
        this.lastSpecialType = SPECIAL_FUTBOL_CARPETA;
        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_FUTBOL_CARPETA);
        this.dataTracker.set(SPECIAL_TICKS, 1);
        this.dataTracker.set(SHOWING_GIANT_CARPETA, false);
        this.dataTracker.set(SHOWING_HAND_CARPETA, false);
        this.triggerAnim("actionController", "estamos_hablando_futbol");

        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_EVOKER_CAST_SPELL, SoundCategory.HOSTILE, 1.35F, 1.1F);
    }

    private void tickFutbolCarpetaAttack(ServerWorld world, LivingEntity target) {
        int ticks = this.dataTracker.get(SPECIAL_TICKS);
        float dmgMult = BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);

        if (ticks >= 8 && ticks <= 56 && (ticks - 8) % 8 == 0) {
            fireSoccerBallBurst(world, target, 13.5F * dmgMult);
        }

        if (ticks == FUTBOL_CARPETA_APPEAR_TICK) {
            this.dataTracker.set(SHOWING_GIANT_CARPETA, true);
            world.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(),
                    SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 1.4F, 1.15F);
        }

        if (ticks >= FUTBOL_CARPETA_APPEAR_TICK && ticks % 2 == 0) {
            world.spawnParticles(CARPETA_AMBER_DUST, this.getX(), this.getY() + 2.4D, this.getZ(), 8, 1.8D, 1.4D, 1.8D, 0.05D);
            world.spawnParticles(GOLD_DUST, this.getX(), this.getY() + 2.2D, this.getZ(), 6, 1.6D, 1.2D, 1.6D, 0.04D);
        }

        if (ticks == FUTBOL_CARPETA_STRIKE_TICK) {
            executeGlobalCarpetaInvestigationStrike(world, dmgMult);
        }

        if (ticks >= FUTBOL_CARPETA_DURATION_TICKS) {
            this.dataTracker.set(SHOWING_GIANT_CARPETA, false);
            endSpecialAttack();
            this.specialCooldown = getAttackGapTicks();
        } else {
            this.dataTracker.set(SPECIAL_TICKS, ticks + 1);
        }
    }

    private void fireSoccerBallBurst(ServerWorld world, LivingEntity aim, float ballDamage) {
        Vec3d origin = new Vec3d(this.getX(), this.getBodyY(0.62D), this.getZ());
        Vec3d targetPos = new Vec3d(aim.getX(), aim.getBodyY(0.45D), aim.getZ());
        Vec3d dir = targetPos.subtract(origin).normalize();

        for (int i = 0; i < 4; i++) {
            double yawOffset = (i - 1.5D) * 0.14D;
            double cos = Math.cos(yawOffset);
            double sin = Math.sin(yawOffset);
            Vec3d shotDir = new Vec3d(dir.x * cos - dir.z * sin, dir.y + 0.04D, dir.x * sin + dir.z * cos);

            SoccerBallProjectileEntity ball = new SoccerBallProjectileEntity(world, this);
            ball.setCustomDamage(ballDamage);
            ball.setPosition(origin.x + shotDir.x * 0.9D, origin.y, origin.z + shotDir.z * 0.9D);
            ball.setVelocity(shotDir.x, shotDir.y, shotDir.z, 1.75F, 1.5F);
            world.spawnEntity(ball);
        }

        world.playSound(null, origin.x, origin.y, origin.z,
                SoundEvents.ENTITY_SLIME_JUMP, SoundCategory.HOSTILE, 1.15F, 1.25F);
    }

    private void executeGlobalCarpetaInvestigationStrike(ServerWorld world, float dmgMult) {
        world.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(),
                SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.HOSTILE, 2.2F, 0.85F);
        world.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(),
                SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.HOSTILE, 2.0F, 0.70F);

        for (ServerPlayerEntity player : collectFightPlayers(world, 110.0D)) {
            player.damage(world, world.getDamageSources().mobAttack(this), 22.0F * dmgMult);
            player.damage(world, world.getDamageSources().indirectMagic(this, this), 6.0F * dmgMult);

            // Hasta 4 efectos negativos por poco tiempo (5.5 segundos) sin importar donde estén
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 110, 1, false, true, true), this);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 110, 0, false, true, true), this);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 110, 1, false, true, true), this);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 100, 1, false, true, true), this);

            world.spawnParticles(CARPETA_AMBER_DUST, player.getX(), player.getBodyY(0.55D), player.getZ(), 18, 0.6D, 0.7D, 0.6D, 0.06D);
            world.spawnParticles(ParticleTypes.ENCHANTED_HIT, player.getX(), player.getBodyY(0.6D), player.getZ(), 12, 0.45D, 0.5D, 0.45D, 0.05D);
        }
    }

    // -------------------------------------------------------------------------
    // ATAQUE ESPECIAL 3: "Voy abrir una carpeta de investigacion"
    // -------------------------------------------------------------------------
    private void startAbrirCarpetaAttack(ServerWorld world) {
        this.lastSpecialType = SPECIAL_ABRIR_CARPETA;
        this.levitatedPlayerUuids.clear();
        for (ServerPlayerEntity p : collectFightPlayers(world, 100.0D)) {
            this.levitatedPlayerUuids.add(p.getUuid());
        }

        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_ABRIR_CARPETA);
        this.dataTracker.set(SPECIAL_TICKS, 1);
        this.dataTracker.set(SHOWING_GIANT_CARPETA, false);
        this.dataTracker.set(SHOWING_HAND_CARPETA, true);
        this.triggerAnim("actionController", "abrir_carpeta_levitar");

        world.playSound(null, this.getX(), this.getY() + 1.2D, this.getZ(),
                SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.HOSTILE, 1.5F, 0.85F);
    }

    private void tickAbrirCarpetaAttack(ServerWorld world) {
        int ticks = this.dataTracker.get(SPECIAL_TICKS);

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
                player.setVelocity(player.getVelocity().x * 0.65D, 0.24D, player.getVelocity().z * 0.65D);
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
                player.fallDistance = 12.5F;
                player.velocityModified = true;
                player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
            }
            summonSixBuffedMobsPerPlayer(world);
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

    private void summonSixBuffedMobsPerPlayer(ServerWorld world) {
        List<ServerPlayerEntity> activePlayers = collectFightPlayers(world, 100.0D);
        if (activePlayers.isEmpty()) {
            return;
        }

        int existingSummons = world.getEntitiesByClass(
                MobEntity.class,
                this.getBoundingBox().expand(120.0D),
                m -> m.isAlive() && m.getCommandTags().contains(CLAUDIA_SUMMON_TAG)
        ).size();
        int perPlayerCount = 3 + Math.min(3, this.scaledExtraPlayers);
        int maxTotalSummons = Math.max(6, activePlayers.size() * (perPlayerCount * 2));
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

    // -------------------------------------------------------------------------
    // INMUNIDADES, DROPS Y CICLO DE VIDA
    // -------------------------------------------------------------------------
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
                this.dropStack(serverWorld, new ItemStack(ModItem.LONTOTEM, 1));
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
                    story.advancePast(StoryStep.DEFEAT_PALACIO_NACIONAL);
                    StoryProgressionState.broadcastToAll(serverWorld.getServer());
                }
                DungeonProgressionState.recordBossDefeated(serverWorld, DungeonProgressionState.DungeonStage.PALACIO_NACIONAL);
                StoryNpcManager.spawnAmloAllyAfterClaudia(serverWorld, this.getPos());
            }
        }
        this.bossBar.clearPlayers();
        super.onDeath(damageSource);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && this.getWorld() instanceof ServerWorld serverWorld) {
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
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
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
        );
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
