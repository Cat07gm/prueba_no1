package pruebano1.modid.entity;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.*;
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
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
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
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.ModSounds;
import pruebano1.modid.block.BossSummonHelper;
import pruebano1.modid.item.Top1SpecialItemHelper;
import pruebano1.modid.network.BossAttackVfxPayload;
import pruebano1.modid.network.CisternaBoundsPayload;
import pruebano1.modid.world.AntiLonTerryDungeonManager;
import pruebano1.modid.world.CisternaPiece;
import pruebano1.modid.world.CisternaStructure;
import pruebano1.modid.world.CisternaWorldState;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.StoryProgressionState;
import pruebano1.modid.world.StoryProgressionState.StoryStep;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class DamaDelAbismoEntity extends HostileEntity implements GeoEntity {

    public static final int SPAWN_CINEMATIC_DURATION_TICKS = 840;
    public static final int BLACKOUT_START_TICK = 620;
    public static final int TELEPORT_PLAYERS_TICK = 650;
    public static final int FADE_FROM_BLACK_TICK = 710;

    public static final int SPECIAL_NONE = 0;
    public static final int SPECIAL_VORTEX = 1;
    public static final int SPECIAL_DASH = 2;
    public static final int SPECIAL_WATER_BOLTS = 3;
    public static final int SPECIAL_GEYSER_ERUPTION = 4;
    public static final int SPECIAL_SONAR_PULSE = 5;
    public static final int SPECIAL_ABYSSAL_AMBUSH = 6;

    private static final String DAMA_SUMMON_TAG = "dama_abyss_summon";
    private static final String CINEMATIC_FROZEN_TAG = "dama_cinematic_frozen";

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation SWIM_ANIM = RawAnimation.begin().thenLoop("swim");
    private static final RawAnimation DORMANT_ANIM = RawAnimation.begin().thenLoop("dormant_lying");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");
    private static final RawAnimation VORTEX_ANIM = RawAnimation.begin().thenPlay("vortex");
    private static final RawAnimation AWAKEN_ANIM = RawAnimation.begin().thenPlay("awaken_closeup");
    private static final RawAnimation DASH_RUSH_ANIM = RawAnimation.begin().thenPlay("dash_rush");
    private static final RawAnimation WATER_BARRAGE_ANIM = RawAnimation.begin().thenPlay("water_barrage");
    private static final RawAnimation GEYSER_CAST_ANIM = RawAnimation.begin().thenPlay("geyser_cast");
    private static final RawAnimation SONAR_PULSE_ANIM = RawAnimation.begin().thenPlay("sonar_pulse");
    private static final RawAnimation ABYSSAL_SLASH_ANIM = RawAnimation.begin().thenPlay("abyssal_slash");

    private static final DustParticleEffect ABYSS_CYAN_DUST = new DustParticleEffect(0x0EA5E9, 1.4F);
    private static final DustParticleEffect ABYSS_PURPLE_DUST = new DustParticleEffect(0x7E22CE, 1.4F);

    private static final TrackedData<Boolean> DORMANT = DataTracker.registerData(
            DamaDelAbismoEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Boolean> PHASE_2 = DataTracker.registerData(
            DamaDelAbismoEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Integer> SPAWN_CINEMATIC_TICKS = DataTracker.registerData(
            DamaDelAbismoEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<BlockPos> DUNGEON_CENTER_POS = DataTracker.registerData(
            DamaDelAbismoEntity.class, TrackedDataHandlerRegistry.BLOCK_POS
    );
    private static final TrackedData<Boolean> HAS_DUNGEON_CENTER = DataTracker.registerData(
            DamaDelAbismoEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Integer> ACTIVE_SPECIAL = DataTracker.registerData(
            DamaDelAbismoEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Integer> SPECIAL_TICKS = DataTracker.registerData(
            DamaDelAbismoEntity.class, TrackedDataHandlerRegistry.INTEGER
    );
    private static final TrackedData<Boolean> ANTI_CLONE = DataTracker.registerData(
            DamaDelAbismoEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );
    private static final TrackedData<Boolean> IN_COMBAT = DataTracker.registerData(
            DamaDelAbismoEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );

    private record SavedPlayerPose(double x, double y, double z, float yaw, float pitch) {}

    private static final class PendingGeyser {
        final Vec3d center;
        final double radius;
        final float damage;
        int ticksRemaining;

        PendingGeyser(Vec3d center, double radius, float damage, int ticksRemaining) {
            this.center = center;
            this.radius = radius;
            this.damage = damage;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private static final class ActiveSonarRing {
        final Vec3d center;
        final float damage;
        final float maxRadius;
        final float speedPerTick;
        final Set<UUID> hitPlayers = new HashSet<>();
        float currentRadius;

        ActiveSonarRing(Vec3d center, float damage, float maxRadius, float speedPerTick, float startRadius) {
            this.center = center;
            this.damage = damage;
            this.maxRadius = maxRadius;
            this.speedPerTick = speedPerTick;
            this.currentRadius = startRadius;
        }
    }

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossBar bossBar = new ServerBossBar(
            Text.translatable("entity.prueba_no1.dama_del_abismo"),
            BossBar.Color.BLUE,
            BossBar.Style.NOTCHED_10
    );

    private boolean initializedAnchor = false;
    private double anchorX = 0.0D;
    private double anchorY = CisternaPiece.BOTTOM_Y + 1.0D;
    private double anchorZ = 0.0D;
    private int scaledExtraPlayers = 0;

    private int specialCooldown = 50;
    private int specialTick = 0;
    private int dashBurstIndex = 0;
    private int dashTotalBursts = 2;
    private Vec3d dashDir = Vec3d.ZERO;
    private final Set<UUID> dashHitPlayers = new HashSet<>();
    private Vec3d sonarAimDir = new Vec3d(0.0D, 0.0D, 1.0D);
    @Nullable
    private UUID ambushTargetUuid = null;
    private int lastSpecialUsed = SPECIAL_WATER_BOLTS;
    private int summonReinforceTimer = 440;
    private int darknessPulseTimer = 100;
    private int outOfCombatTicks = 0;

    private final Map<UUID, SavedPlayerPose> frozenPlayerPoses = new HashMap<>();
    private final List<PendingGeyser> pendingGeysers = new ArrayList<>();
    private final List<ActiveSonarRing> activeSonarRings = new ArrayList<>();

    public DamaDelAbismoEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
        this.setPersistent();
        this.experiencePoints = 4500;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(DORMANT, false);
        builder.add(PHASE_2, false);
        builder.add(SPAWN_CINEMATIC_TICKS, 0);
        builder.add(DUNGEON_CENTER_POS, BlockPos.ORIGIN);
        builder.add(HAS_DUNGEON_CENTER, false);
        builder.add(ACTIVE_SPECIAL, SPECIAL_NONE);
        builder.add(SPECIAL_TICKS, 0);
        builder.add(ANTI_CLONE, false);
        builder.add(IN_COMBAT, false);
    }

    public static DefaultAttributeContainer.Builder createDamaDelAbismoAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 1750.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.34D)
                .add(EntityAttributes.ATTACK_DAMAGE, 17.0D)
                .add(EntityAttributes.ARMOR, 15.0D)
                .add(EntityAttributes.ARMOR_TOUGHNESS, 3.5D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.75D)
                .add(EntityAttributes.FOLLOW_RANGE, 64.0D);
    }

    public boolean isDormant() {
        return this.dataTracker.get(DORMANT);
    }

    public boolean isPhase2() {
        return this.dataTracker.get(PHASE_2);
    }

    public void setClientPreviewPhase2(boolean phase2) {
        this.dataTracker.set(PHASE_2, phase2);
    }

    public boolean isInSpawnCinematic() {
        int t = this.dataTracker.get(SPAWN_CINEMATIC_TICKS);
        return t > 0 && t <= SPAWN_CINEMATIC_DURATION_TICKS;
    }

    public int getSpawnCinematicTicks() {
        return this.dataTracker.get(SPAWN_CINEMATIC_TICKS);
    }

    public boolean isInAnyCinematic() {
        return this.isInSpawnCinematic();
    }

    public boolean isInCombat() {
        return this.dataTracker.get(IN_COMBAT);
    }

    public boolean shouldPlayBossMusic() {
        return !this.isAntiClone()
                && this.isAlive()
                && !this.isDormant()
                && !this.isInSpawnCinematic()
                && this.dataTracker.get(IN_COMBAT);
    }

    public boolean hasDungeonCenter() {
        return this.dataTracker.get(HAS_DUNGEON_CENTER);
    }

    public BlockPos getDungeonCenterPos() {
        return this.dataTracker.get(DUNGEON_CENTER_POS);
    }

    public int getActiveSpecial() {
        return this.dataTracker.get(ACTIVE_SPECIAL);
    }

    public int getSpecialTicks() {
        return this.dataTracker.get(SPECIAL_TICKS);
    }

    private int vfxTheme() {
        if (this.isAntiClone()) {
            return BossAttackVfxPayload.THEME_ANTI_GLITCH;
        }
        return this.isPhase2()
                ? BossAttackVfxPayload.THEME_DEBANI_PHASE2_VIOLET
                : BossAttackVfxPayload.THEME_DEBANI_ABYSS_CYAN;
    }

    public boolean isAntiClone() {
        return this.dataTracker.get(ANTI_CLONE);
    }

    public void setAntiClone(boolean antiClone) {
        this.dataTracker.set(ANTI_CLONE, antiClone);
        if (antiClone) {
            this.dataTracker.set(DORMANT, false);
            this.setNoGravity(true);
            this.bossBar.setVisible(true);
            this.bossBar.setColor(BossBar.Color.PURPLE);
            this.bossBar.setName(Text.literal("Anti Debani").formatted(Formatting.DARK_PURPLE));
        }
    }

    @Override
    public boolean canTarget(LivingEntity target) {
        if (this.isAntiClone() && AntiLonTerryDungeonManager.isAntiTeam(target)) {
            return false;
        }
        return super.canTarget(target);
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
    protected void initGoals() {
        this.goalSelector.add(1, new LookAtEntityGoal(this, PlayerEntity.class, 48.0F));
        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true, BossScalingHelper::isValidCombatTarget));
    }

    public void prepareDormantAtBottom(ServerWorld world, double x, double y, double z, BlockPos dungeonSurfaceCenter) {
        this.initializedAnchor = true;
        this.anchorX = x;
        this.anchorY = y;
        this.anchorZ = z;
        this.dataTracker.set(DUNGEON_CENTER_POS, dungeonSurfaceCenter);
        this.dataTracker.set(HAS_DUNGEON_CENTER, true);
        this.dataTracker.set(DORMANT, true);
        this.dataTracker.set(SPAWN_CINEMATIC_TICKS, 0);
        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NONE);
        this.dataTracker.set(IN_COMBAT, false);
        this.bossBar.setVisible(false);
        this.setNoGravity(false);
        this.setAiDisabled(false);
        this.setVelocity(Vec3d.ZERO);
        this.refreshPositionAndAngles(x, y, z, 0.0F, 0.0F);
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (this.getWorld().isClient() || !(this.getWorld() instanceof ServerWorld serverWorld)) {
            return ActionResult.SUCCESS;
        }
        if (!this.isDormant()) {
            return super.interactMob(player, hand);
        }

        StoryProgressionState story = StoryProgressionState.get(serverWorld.getServer());
        DungeonProgressionState prog = DungeonProgressionState.get(serverWorld.getServer());
        boolean retryUnlocked = story != null
                && story.isBossAltarUnlocked("debani")
                && (prog == null || !prog.isDungeonCompleted(DungeonProgressionState.DungeonStage.CISTERNA));

        ItemStack stack = player.getStackInHand(hand);
        boolean hasScroll = stack.isOf(ModItem.ABYSS_SCROLL) || player.getOffHandStack().isOf(ModItem.ABYSS_SCROLL);
        if (!hasScroll && !retryUnlocked) {
            serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_BELL_RESONATE, SoundCategory.HOSTILE, 0.8F, 0.55F);
            player.sendMessage(
                    Text.literal("Ocupas la Ubicación de Debani que suelta La Niña Futbolista para bajarla.")
                            .formatted(Formatting.YELLOW),
                    true
            );
            return ActionResult.SUCCESS;
        }

        if (!BossSummonHelper.ensureAllPlayersPresent(
                serverWorld,
                this.getBlockPos(),
                player,
                "Debani",
                "Debani",
                "La Cisterna",
                120.0D,
                p -> CisternaStructure.isPosInCisterna(serverWorld, p)
        )) {
            return ActionResult.SUCCESS;
        }

        if (hasScroll && !retryUnlocked && !player.isCreative()) {
            if (stack.isOf(ModItem.ABYSS_SCROLL)) {
                stack.decrement(1);
            } else {
                player.getOffHandStack().decrement(1);
            }
        }
        if (story != null) {
            story.markBossAltarUnlocked("debani");
        }

        // Despejar encapuchados residuales del fondo antes de la cinemática
        Box bottomBox = new Box(this.getBlockPos()).expand(55.0D, 30.0D, 55.0D);
        for (CisternaHoodedEntity hooded : serverWorld.getEntitiesByClass(CisternaHoodedEntity.class, bottomBox, CisternaHoodedEntity::isAlive)) {
            hooded.discard();
        }
        for (BetitoEntity betito : serverWorld.getEntitiesByClass(BetitoEntity.class, bottomBox, BetitoEntity::isAlive)) {
            betito.discard();
        }

        startAwakeningCinematic(serverWorld);
        return ActionResult.SUCCESS;
    }

    public void startAwakeningCinematic(ServerWorld world) {
        this.initializedAnchor = true;
        if (!this.hasDungeonCenter()) {
            CisternaStructure.CisternaAnchor anchor = CisternaStructure.getOrResolveUniqueAnchor(world);
            if (anchor != null && CisternaStructure.isPosInCisterna(world, this.getBlockPos())) {
                this.dataTracker.set(DUNGEON_CENTER_POS, new BlockPos(anchor.centerX(), anchor.baseY(), anchor.centerZ()));
                this.dataTracker.set(HAS_DUNGEON_CENTER, true);
                this.anchorX = anchor.centerX() + 0.5D;
                this.anchorY = CisternaPiece.BOTTOM_Y + 1.0D;
                this.anchorZ = anchor.centerZ() + 0.5D;
            } else {
                BlockPos fallbackSurface = new BlockPos(this.getBlockPos().getX(), this.getBlockPos().getY() + 126, this.getBlockPos().getZ());
                this.dataTracker.set(DUNGEON_CENTER_POS, fallbackSurface);
                this.dataTracker.set(HAS_DUNGEON_CENTER, true);
                this.anchorX = this.getX();
                this.anchorY = this.getY();
                this.anchorZ = this.getZ();
            }
        }

        this.frozenPlayerPoses.clear();
        for (ServerPlayerEntity p : collectParticipatingPlayers(world)) {
            this.frozenPlayerPoses.put(p.getUuid(), new SavedPlayerPose(p.getX(), p.getY(), p.getZ(), p.getYaw(), p.getPitch()));
        }

        this.dataTracker.set(DORMANT, false);
        this.dataTracker.set(SPAWN_CINEMATIC_TICKS, 1);
        this.dataTracker.set(IN_COMBAT, false);
        this.bossBar.setVisible(true);
        this.setNoGravity(true);
        this.getNavigation().stop();
        this.setVelocity(Vec3d.ZERO);

        Text broadcast = Text.literal("Ya se levantó Debani allá abajo en La Cisterna.")
                .formatted(Formatting.DARK_AQUA);
        world.getServer().getPlayerManager().broadcast(broadcast, false);
    }

    private List<ServerPlayerEntity> collectParticipatingPlayers(ServerWorld world) {
        return world.getPlayers(p ->
                p.isAlive()
                        && !p.isSpectator()
                        && (CisternaStructure.isPosInCisterna(world, p.getBlockPos())
                                || p.squaredDistanceTo(this) <= 220.0D * 220.0D)
        ).stream().sorted(Comparator.comparing(p -> p.getUuid().toString())).toList();
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        this.setAir(this.getMaxAir());

        if (!this.initializedAnchor) {
            this.initializedAnchor = true;
            this.anchorX = this.getX();
            this.anchorY = this.getY();
            this.anchorZ = this.getZ();
        }

        this.bossBar.setPercent(Math.max(0.0F, this.getHealth() / this.getMaxHealth()));
        this.bossBar.setVisible(!this.isDormant());

        // Estado dormido: acostada quieta en el centro del fondo
        if (this.isDormant()) {
            this.dataTracker.set(IN_COMBAT, false);
            this.getNavigation().stop();
            this.setTarget(null);
            this.setVelocity(Vec3d.ZERO);
            this.setPosition(this.anchorX, this.anchorY, this.anchorZ);
            if (this.age % 12 == 0) {
                world.spawnParticles(ParticleTypes.BUBBLE, this.getX(), this.getY() + 0.35D, this.getZ(), 3, 0.7D, 0.2D, 0.7D, 0.02D);
            }
            return;
        }

        // Cinemática de despertar (42s)
        if (this.isInSpawnCinematic()) {
            tickSpawnCinematic(world);
            return;
        }

        tickPendingGeysers(world);
        tickActiveSonarRings(world);

        if (this.age % 20 == 0) {
            this.scaledExtraPlayers = BossScalingHelper.updateBossScaling(world, this, 90.0D);
        }

        // Transición a Fase 2 al 50% de vida
        if (!this.isPhase2() && this.getHealth() <= this.getMaxHealth() * 0.5F) {
            activatePhase2(world);
        }

        if (this.isPhase2()) {
            this.darknessPulseTimer--;
            if (this.darknessPulseTimer <= 0) {
                this.darknessPulseTimer = 100;
                for (ServerPlayerEntity p : BossScalingHelper.collectArenaPlayers(world, this, 55.0D)) {
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 110, 0, true, false, true));
                }
            }

            this.summonReinforceTimer--;
            if (this.summonReinforceTimer <= 0) {
                this.summonReinforceTimer = 440;
                int aliveSummons = world.getEntitiesByClass(
                        CisternaHoodedEntity.class,
                        this.getBoundingBox().expand(60.0D),
                        e -> e.isAlive() && e.getCommandTags().contains(DAMA_SUMMON_TAG)
                ).size();
                int cap = 3 + this.scaledExtraPlayers;
                if (aliveSummons < cap) {
                    summonHoodedReinforcements(world, Math.min(2 + this.scaledExtraPlayers, cap - aliveSummons));
                }
            }
        }

        // Selección de objetivo y combate 3D bajo el agua
        LivingEntity target = this.getTarget();
        if (target == null || !BossScalingHelper.isValidCombatPlayer(target)) {
            this.setTarget(null);
            PlayerEntity nearest = BossScalingHelper.findClosestValidPlayer(world, this, 60.0D);
            if (nearest != null) {
                this.setTarget(nearest);
                target = nearest;
            } else {
                target = null;
            }
        }

        if (target == null || !target.isAlive()) {
            this.dataTracker.set(IN_COMBAT, false);
            this.outOfCombatTicks++;
            if (this.getActiveSpecial() != SPECIAL_NONE) {
                this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NONE);
                this.dataTracker.set(SPECIAL_TICKS, 0);
            }
            Vec3d home = new Vec3d(this.anchorX, this.anchorY + 1.8D, this.anchorZ);
            Vec3d toHome = home.subtract(this.getPos());
            if (toHome.lengthSquared() > 0.25D) {
                this.setVelocity(toHome.normalize().multiply(0.16D));
                this.velocityModified = true;
            } else {
                this.setVelocity(Vec3d.ZERO);
            }
            if (this.outOfCombatTicks >= 200) {
                resetEncounterAfterWipe(world);
            }
            return;
        }

        this.outOfCombatTicks = 0;
        this.dataTracker.set(IN_COMBAT, true);
        this.getLookControl().lookAt(target, 35.0F, 35.0F);
        tickCombat(world, target);
    }

    private void resetEncounterAfterWipe(ServerWorld world) {
        this.outOfCombatTicks = 0;
        this.setHealth(this.getMaxHealth());
        this.specialCooldown = 50;
        this.specialTick = 0;
        this.summonReinforceTimer = 440;
        this.darknessPulseTimer = 100;
        this.lastSpecialUsed = SPECIAL_WATER_BOLTS;
        this.ambushTargetUuid = null;
        this.pendingGeysers.clear();
        this.activeSonarRings.clear();
        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NONE);
        this.dataTracker.set(SPECIAL_TICKS, 0);
        this.dataTracker.set(IN_COMBAT, false);
        this.setVelocity(Vec3d.ZERO);
        this.setPosition(this.anchorX, this.anchorY + 1.8D, this.anchorZ);

        for (CisternaHoodedEntity minion : world.getEntitiesByClass(
                CisternaHoodedEntity.class,
                this.getBoundingBox().expand(80.0D),
                e -> e.isAlive() && e.getCommandTags().contains(DAMA_SUMMON_TAG)
        )) {
            minion.discard();
        }

        if (this.isPhase2()) {
            this.dataTracker.set(PHASE_2, false);
            this.bossBar.setColor(BossBar.Color.BLUE);
            this.bossBar.setName(Text.translatable("entity.prueba_no1.dama_del_abismo"));
            if (this.hasDungeonCenter()) {
                BlockPos c = this.getDungeonCenterPos();
                CisternaPiece.setArenaLightsDarkened(world, c.getX(), c.getY(), c.getZ(), false);
                broadcastCisternaBounds(world);
            }
        }
    }

    private void tickSpawnCinematic(ServerWorld world) {
        int ticks = this.getSpawnCinematicTicks();
        this.getNavigation().stop();
        this.setNoGravity(true);
        this.setVelocity(Vec3d.ZERO);

        Box freezeArea = new Box(
                this.hasDungeonCenter() ? this.getDungeonCenterPos() : this.getBlockPos()
        ).expand(240.0D, 220.0D, 240.0D);

        for (ServerPlayerEntity p : world.getPlayers(pl -> pl.isAlive() && freezeArea.contains(pl.getPos()))) {
            p.fallDistance = 0.0F;
            p.setFireTicks(0);
            p.setAir(p.getMaxAir());
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 20, 4, true, false, false));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, 40, 0, true, false, false));
        }

        if (ticks == 1 || ticks % 10 == 0) {
            for (MobEntity mob : world.getEntitiesByClass(MobEntity.class, freezeArea, m -> m != this && m.isAlive())) {
                mob.getNavigation().stop();
                mob.setTarget(null);
                mob.setVelocity(Vec3d.ZERO);
                if (!mob.isAiDisabled()) {
                    mob.setAiDisabled(true);
                    mob.addCommandTag(CINEMATIC_FROZEN_TAG);
                }
            }
        }

        if (ticks < BLACKOUT_START_TICK) {
            this.setPosition(this.anchorX, this.anchorY, this.anchorZ);
            for (ServerPlayerEntity p : collectParticipatingPlayers(world)) {
                SavedPlayerPose saved = this.frozenPlayerPoses.computeIfAbsent(
                        p.getUuid(),
                        id -> new SavedPlayerPose(p.getX(), p.getY(), p.getZ(), p.getYaw(), p.getPitch())
                );
                if (p.getPos().squaredDistanceTo(saved.x(), saved.y(), saved.z()) > 0.04D) {
                    p.teleport(world, saved.x(), saved.y(), saved.z(), Set.of(), saved.yaw(), saved.pitch(), true);
                }
                p.setVelocity(Vec3d.ZERO);
            }
        }

        if (ticks == 1) {
            world.playSound(null, this.anchorX, this.anchorY, this.anchorZ,
                    SoundEvents.AMBIENT_UNDERWATER_LOOP_ADDITIONS_ULTRA_RARE, SoundCategory.HOSTILE, 1.5F, 0.65F);
        }

        if (ticks == TELEPORT_PLAYERS_TICK) {
            List<ServerPlayerEntity> players = collectParticipatingPlayers(world);
            int count = Math.max(1, players.size());
            double cx = this.anchorX;
            double cz = this.anchorZ;
            double floorY = this.anchorY;
            for (int i = 0; i < count; i++) {
                ServerPlayerEntity p = players.get(i);
                double angle = (Math.PI * 0.35D) + (i - (count - 1) / 2.0D) * 0.38D;
                double px = cx + Math.sin(angle) * 11.0D;
                double pz = cz + Math.cos(angle) * 11.0D;
                float yawToCenter = (float) (Math.toDegrees(Math.atan2(cz - pz, cx - px)) - 90.0D);
                p.fallDistance = 0.0F;
                p.setAir(p.getMaxAir());
                p.teleport(world, px, floorY, pz, Set.of(), yawToCenter, -8.0F, true);
                p.setVelocity(Vec3d.ZERO);
            }
            this.setPosition(cx, floorY + 1.8D, cz);
            this.setYaw(0.0F);
            this.setHeadYaw(0.0F);
            this.triggerAnim("actionController", "awaken_closeup");
        }

        if (ticks >= TELEPORT_PLAYERS_TICK) {
            double floatY = this.anchorY + 1.8D + Math.sin((ticks - TELEPORT_PLAYERS_TICK) * 0.08D) * 0.14D;
            this.setPosition(this.anchorX, floatY, this.anchorZ);
            this.setYaw(0.0F);
            this.setHeadYaw(0.0F);
        }

        if (ticks == FADE_FROM_BLACK_TICK + 45) {
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.HOSTILE, 1.8F, 0.72F);
            world.spawnParticles(ABYSS_CYAN_DUST, this.getX(), this.getEyeY(), this.getZ(), 40, 1.2D, 0.9D, 1.2D, 0.08D);
        }

        if (ticks >= SPAWN_CINEMATIC_DURATION_TICKS) {
            this.dataTracker.set(SPAWN_CINEMATIC_TICKS, 0);
            this.dataTracker.set(IN_COMBAT, true);
            this.frozenPlayerPoses.clear();
            this.specialCooldown = 45;

            for (MobEntity mob : world.getEntitiesByClass(MobEntity.class, freezeArea, m -> m.getCommandTags().contains(CINEMATIC_FROZEN_TAG))) {
                mob.setAiDisabled(false);
                mob.removeCommandTag(CINEMATIC_FROZEN_TAG);
            }

            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, SoundCategory.HOSTILE, 1.5F, 0.8F);
            for (ServerPlayerEntity p : collectParticipatingPlayers(world)) {
                p.networkHandler.sendPacket(new TitleFadeS2CPacket(8, 55, 12));
                p.networkHandler.sendPacket(new TitleS2CPacket(Text.literal("Debani").formatted(Formatting.AQUA)));
                p.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal("Hasta acá abajo andaba").formatted(Formatting.DARK_AQUA)));
            }
            return;
        }

        this.dataTracker.set(SPAWN_CINEMATIC_TICKS, ticks + 1);
    }

    private void tickCombat(ServerWorld world, LivingEntity target) {
        this.setNoGravity(true);
        int active = this.getActiveSpecial();

        if (active == SPECIAL_VORTEX) {
            tickVortexSpecial(world);
            return;
        }
        if (active == SPECIAL_DASH) {
            tickDashSpecial(world, target);
            return;
        }
        if (active == SPECIAL_WATER_BOLTS) {
            tickWaterBoltsSpecial(world, target);
            return;
        }
        if (active == SPECIAL_GEYSER_ERUPTION) {
            tickGeyserSpecial(world, target);
            return;
        }
        if (active == SPECIAL_SONAR_PULSE) {
            tickSonarSpecial(world, target);
            return;
        }
        if (active == SPECIAL_ABYSSAL_AMBUSH) {
            tickAbyssalAmbushSpecial(world, target);
            return;
        }

        // Navegación suave en 3D hacia el jugador bajo el agua
        Vec3d desired = target.getPos().add(0.0D, 1.3D, 0.0D);
        Vec3d diff = desired.subtract(this.getPos());
        double dist = diff.length();
        if (dist > 4.2D) {
            double speed = this.isPhase2() ? 0.25D : 0.20D;
            this.setVelocity(this.getVelocity().multiply(0.6D).add(diff.normalize().multiply(speed)));
            this.velocityModified = true;
        } else {
            this.setVelocity(this.getVelocity().multiply(0.75D));
        }

        // Mantener dentro de los límites de la arena del fondo
        clampInsideBottomArena();

        if (dist <= 3.1D && this.age % 20 == 0) {
            this.tryAttack(world, target);
            this.triggerAnim("actionController", "attack");
            world.spawnParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getBodyY(0.5D), target.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            world.spawnParticles(ParticleTypes.GLOW_SQUID_INK, target.getX(), target.getBodyY(0.5D), target.getZ(), 8, 0.3D, 0.3D, 0.3D, 0.04D);
            BossAttackVfxPayload.sendToNearby(world, this.getPos(), 72.0D, new BossAttackVfxPayload(
                    BossAttackVfxPayload.TYPE_CRESCENT_ARC,
                    this.getX(), this.getBodyY(0.55D), this.getZ(),
                    target.getX(), target.getBodyY(0.55D), target.getZ(),
                    3.2F, 10, vfxTheme()
            ));
        }

        if (this.specialCooldown > 0) {
            this.specialCooldown--;
            return;
        }

        // Elegir siguiente ataque especial rotando aleatoriamente entre los 6 sin repetir el último
        int[] candidates = {
                SPECIAL_VORTEX,
                SPECIAL_DASH,
                SPECIAL_WATER_BOLTS,
                SPECIAL_GEYSER_ERUPTION,
                SPECIAL_SONAR_PULSE,
                SPECIAL_ABYSSAL_AMBUSH
        };
        int startIdx = this.random.nextInt(candidates.length);
        int next = SPECIAL_VORTEX;
        for (int i = 0; i < candidates.length; i++) {
            int pick = candidates[(startIdx + i) % candidates.length];
            if (pick != this.lastSpecialUsed) {
                next = pick;
                break;
            }
        }
        this.lastSpecialUsed = next;

        if (next == SPECIAL_VORTEX) {
            this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_VORTEX);
            this.specialTick = 0;
            this.dataTracker.set(SPECIAL_TICKS, 0);
            this.triggerAnim("actionController", "vortex");
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ITEM_TRIDENT_RIPTIDE_3.value(), SoundCategory.HOSTILE, 1.5F, 0.65F);
            announceSpecialAttack(world, "Remolino de la Cisterna");
        } else if (next == SPECIAL_DASH) {
            this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_DASH);
            this.specialTick = 0;
            this.dataTracker.set(SPECIAL_TICKS, 0);
            this.dashBurstIndex = 0;
            this.dashTotalBursts = this.isPhase2() ? 3 : 2;
            this.dashHitPlayers.clear();
            this.dashDir = target.getEyePos().subtract(this.getEyePos()).normalize();
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_ELDER_GUARDIAN_AMBIENT, SoundCategory.HOSTILE, 1.4F, 1.25F);
            announceSpecialAttack(world, "Embestida Sumergida");
        } else if (next == SPECIAL_WATER_BOLTS) {
            this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_WATER_BOLTS);
            this.specialTick = 0;
            this.dataTracker.set(SPECIAL_TICKS, 0);
            this.triggerAnim("actionController", "water_barrage");
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_CONDUIT_ACTIVATE, SoundCategory.HOSTILE, 1.4F, 1.25F);
            announceSpecialAttack(world, "Ráfaga de Agua Negra");
        } else if (next == SPECIAL_GEYSER_ERUPTION) {
            this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_GEYSER_ERUPTION);
            this.specialTick = 0;
            this.dataTracker.set(SPECIAL_TICKS, 0);
            this.triggerAnim("actionController", "geyser_cast");
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE, SoundCategory.HOSTILE, 1.45F, 0.72F);
            announceSpecialAttack(world, "Desborde de la Cisterna");
        } else if (next == SPECIAL_SONAR_PULSE) {
            this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_SONAR_PULSE);
            this.specialTick = 0;
            this.dataTracker.set(SPECIAL_TICKS, 0);
            Vec3d initial = target.getEyePos().subtract(this.getEyePos());
            this.sonarAimDir = initial.lengthSquared() > 1.0E-4D ? initial.normalize() : new Vec3d(0.0D, 0.0D, 1.0D);
            this.triggerAnim("actionController", "sonar_pulse");
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_WARDEN_SONIC_CHARGE, SoundCategory.HOSTILE, 1.45F, 1.15F);
            announceSpecialAttack(world, "Grito Bajo el Agua");
        } else {
            this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_ABYSSAL_AMBUSH);
            this.specialTick = 0;
            this.dataTracker.set(SPECIAL_TICKS, 0);
            this.ambushTargetUuid = target.getUuid();
            this.triggerAnim("actionController", "abyssal_slash");
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_GLOW_SQUID_AMBIENT, SoundCategory.HOSTILE, 1.5F, 0.70F);
            announceSpecialAttack(world, "Aparición en lo Oscuro");
        }
    }

    private void announceSpecialAttack(ServerWorld world, String attackName) {
        String speaker = this.isAntiClone() ? "Anti Debani" : "Debani";
        Formatting nameColor = this.isAntiClone()
                ? Formatting.DARK_PURPLE
                : (this.isPhase2() ? Formatting.LIGHT_PURPLE : Formatting.AQUA);
        Text msg = Text.literal(speaker + ": ").formatted(nameColor)
                .append(Text.literal("\"" + attackName + "\"").formatted(Formatting.WHITE));
        for (ServerPlayerEntity player : BossScalingHelper.collectArenaPlayers(world, this, 72.0D)) {
            player.sendMessage(msg, true);
        }
    }

    private int nextSpecialCooldown() {
        if (this.isAntiClone()) {
            return this.isPhase2() ? 78 : 96;
        }
        return this.isPhase2() ? 52 : 68;
    }

    private void tickVortexSpecial(ServerWorld world) {
        this.specialTick++;
        this.dataTracker.set(SPECIAL_TICKS, this.specialTick);
        this.setVelocity(Vec3d.ZERO);

        // Espiral de burbujas, esporas luminosas y partículas abisales alrededor
        double angleBase = this.specialTick * 0.45D;
        for (int i = 0; i < 6; i++) {
            double a = angleBase + i * (Math.PI / 3.0D);
            double r = 2.0D + (this.specialTick % 20) * 0.55D;
            world.spawnParticles(ParticleTypes.BUBBLE,
                    this.getX() + Math.cos(a) * r,
                    this.getY() + 0.5D + (i % 3) * 0.7D,
                    this.getZ() + Math.sin(a) * r,
                    2, 0.2D, 0.2D, 0.2D, 0.02D);
            world.spawnParticles(this.isPhase2() ? ABYSS_PURPLE_DUST : ABYSS_CYAN_DUST,
                    this.getX() + Math.cos(a) * (r * 0.6D),
                    this.getY() + 1.0D,
                    this.getZ() + Math.sin(a) * (r * 0.6D),
                    1, 0.1D, 0.2D, 0.1D, 0.01D);
        }
        if (this.specialTick % 3 == 0) {
            world.spawnParticles(ParticleTypes.GLOW, this.getX(), this.getBodyY(0.5D), this.getZ(), 5, 1.8D, 1.0D, 1.8D, 0.02D);
            world.spawnParticles(ParticleTypes.SCULK_SOUL, this.getX(), this.getBodyY(0.5D), this.getZ(), 2, 1.2D, 0.8D, 1.2D, 0.03D);
        }

        float dmgMult = BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
        for (ServerPlayerEntity p : BossScalingHelper.collectArenaPlayers(world, this, 15.0D)) {
            if (!BossScalingHelper.isValidCombatPlayer(p)) {
                continue;
            }
            Vec3d pull = this.getPos().add(0.0D, 0.8D, 0.0D).subtract(p.getPos());
            double d = pull.length();
            if (d > 1.5D && d <= 14.5D) {
                Vec3d pVel = pull.normalize().multiply(0.14D);
                p.addVelocity(pVel.x, pVel.y * 0.6D, pVel.z);
                p.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(p));
            }
            if (this.specialTick % 15 == 0 && d <= 12.0D) {
                p.damage(world, this.getDamageSources().magic(), 4.0F * dmgMult);
            }
        }

        if (this.specialTick >= 80) {
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.5F, 0.7F);
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.HOSTILE, 1.4F, 0.9F);
            world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getBodyY(0.5D), this.getZ(), 1, 0.2D, 0.2D, 0.2D, 0.0D);
            world.spawnParticles(ParticleTypes.SONIC_BOOM, this.getX(), this.getBodyY(0.5D), this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            world.spawnParticles(ParticleTypes.GLOW_SQUID_INK, this.getX(), this.getBodyY(0.5D), this.getZ(), 28, 1.6D, 1.2D, 1.6D, 0.10D);

            int theme = vfxTheme();
            BossAttackVfxPayload.sendToNearby(world, this.getPos(), 80.0D, new BossAttackVfxPayload(
                    BossAttackVfxPayload.TYPE_SLAM_PILLAR,
                    this.getX(), this.getY() - 0.5D, this.getZ(),
                    0.0D, 14.0D, 0.0D,
                    4.5F, 20, theme
            ));
            BossAttackVfxPayload.sendToNearby(world, this.getPos(), 80.0D, new BossAttackVfxPayload(
                    BossAttackVfxPayload.TYPE_SHOCK_RING,
                    this.getX(), this.getY() + 0.5D, this.getZ(),
                    1.2D, 0.0D, 0.0D,
                    11.5F, 18, theme
            ));

            for (ServerPlayerEntity p : BossScalingHelper.collectArenaPlayers(world, this, 9.5D)) {
                if (!BossScalingHelper.isValidCombatPlayer(p)) {
                    continue;
                }
                p.damage(world, this.getDamageSources().mobAttack(this), 17.0F * dmgMult);
                Vec3d push = p.getPos().subtract(this.getPos());
                if (push.lengthSquared() > 1.0E-4D) {
                    Vec3d kb = push.normalize().multiply(1.35D);
                    p.addVelocity(kb.x, 0.4D, kb.z);
                    p.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(p));
                }
            }
            this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NONE);
            this.dataTracker.set(SPECIAL_TICKS, 0);
            this.specialCooldown = nextSpecialCooldown();
        }
    }

    private void tickDashSpecial(ServerWorld world, LivingEntity target) {
        this.specialTick++;
        this.dataTracker.set(SPECIAL_TICKS, this.specialTick);
        // Cada ráfaga dura 31 ticks: 15 windup + 16 embestida
        int cycleTick = (this.specialTick - 1) % 31;
        if (cycleTick == 0) {
            this.dashHitPlayers.clear();
            this.dashDir = target.getEyePos().subtract(this.getEyePos()).normalize();
            if (this.dashDir.lengthSquared() < 1.0E-4D) {
                this.dashDir = new Vec3d(0.0D, 0.0D, 1.0D);
            }
            this.triggerAnim("actionController", "dash_rush");
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ITEM_TRIDENT_THROW.value(), SoundCategory.HOSTILE, 1.4F, 0.75F);
        }

        if (cycleTick < 15) {
            this.setVelocity(Vec3d.ZERO);
            world.spawnParticles(this.isPhase2() ? ABYSS_PURPLE_DUST : ABYSS_CYAN_DUST,
                    this.getX(), this.getBodyY(0.5D), this.getZ(), 4, 0.4D, 0.5D, 0.4D, 0.03D);
            this.dashDir = target.getEyePos().subtract(this.getEyePos()).normalize();
            if (this.dashDir.lengthSquared() < 1.0E-4D) {
                this.dashDir = new Vec3d(0.0D, 0.0D, 1.0D);
            }
        } else {
            if (cycleTick == 15) {
                Vec3d start = this.getEyePos();
                Vec3d end = start.add(this.dashDir.multiply(14.0D));
                int theme = vfxTheme();
                BossAttackVfxPayload.sendToNearby(world, start, 80.0D, new BossAttackVfxPayload(
                        BossAttackVfxPayload.TYPE_DASH_STREAK,
                        start.x, start.y, start.z,
                        end.x, end.y, end.z,
                        0.85F, 16, theme
                ));
                BossAttackVfxPayload.sendToNearby(world, start, 80.0D, new BossAttackVfxPayload(
                        BossAttackVfxPayload.TYPE_SHOCK_RING,
                        this.getX(), this.getBodyY(0.45D), this.getZ(),
                        0.6D, 0.0D, 0.0D,
                        3.5F, 10, theme
                ));
                world.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.ITEM_TRIDENT_RIPTIDE_2.value(), SoundCategory.HOSTILE, 1.35F, 1.05F);
            }

            this.setVelocity(this.dashDir.multiply(this.isPhase2() ? 1.55D : 1.35D));
            this.velocityModified = true;
            clampInsideBottomArena();
            world.spawnParticles(ParticleTypes.BUBBLE_POP, this.getX(), this.getBodyY(0.5D), this.getZ(), 6, 0.4D, 0.4D, 0.4D, 0.05D);
            world.spawnParticles(ParticleTypes.GLOW, this.getX(), this.getBodyY(0.5D), this.getZ(), 3, 0.35D, 0.35D, 0.35D, 0.03D);

            float dmgMult = BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
            for (ServerPlayerEntity p : BossScalingHelper.collectArenaPlayers(world, this, 4.0D)) {
                if (BossScalingHelper.isValidCombatPlayer(p)
                        && p.squaredDistanceTo(this) <= 3.0D * 3.0D
                        && this.dashHitPlayers.add(p.getUuid())) {
                    p.damage(world, this.getDamageSources().mobAttack(this), 20.0F * dmgMult);
                    Vec3d kb = this.dashDir.multiply(1.1D);
                    p.addVelocity(kb.x, 0.35D, kb.z);
                    p.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(p));
                    this.triggerAnim("actionController", "attack");
                    BossAttackVfxPayload.sendToNearby(world, p.getPos(), 72.0D, new BossAttackVfxPayload(
                            BossAttackVfxPayload.TYPE_SHOCK_RING,
                            p.getX(), p.getBodyY(0.45D), p.getZ(),
                            0.4D, 0.0D, 0.0D,
                            2.8F, 9, vfxTheme()
                    ));
                }
            }
        }

        if (this.specialTick >= this.dashTotalBursts * 31) {
            this.setVelocity(Vec3d.ZERO);
            this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NONE);
            this.dataTracker.set(SPECIAL_TICKS, 0);
            this.specialCooldown = nextSpecialCooldown();
        }
    }

    private void tickWaterBoltsSpecial(ServerWorld world, LivingEntity target) {
        this.specialTick++;
        this.dataTracker.set(SPECIAL_TICKS, this.specialTick);
        this.setVelocity(this.getVelocity().multiply(0.7D));
        clampInsideBottomArena();

        if (this.specialTick < 8 && this.specialTick % 2 == 0) {
            world.spawnParticles(ParticleTypes.GLOW, this.getX(), this.getBodyY(0.6D), this.getZ(), 5, 0.45D, 0.45D, 0.45D, 0.02D);
            world.spawnParticles(this.isPhase2() ? ABYSS_PURPLE_DUST : ABYSS_CYAN_DUST,
                    this.getX(), this.getBodyY(0.6D), this.getZ(), 4, 0.4D, 0.4D, 0.4D, 0.02D);
        }

        if (this.specialTick == 8) {
            fireWaterBoltFan(world, target);
            BossAttackVfxPayload.sendToNearby(world, this.getPos(), 72.0D, new BossAttackVfxPayload(
                    BossAttackVfxPayload.TYPE_CRESCENT_ARC,
                    this.getX(), this.getBodyY(0.55D), this.getZ(),
                    target.getX(), target.getBodyY(0.55D), target.getZ(),
                    4.2F, 11, vfxTheme()
            ));
        } else if (this.isPhase2() && this.specialTick == 13) {
            fireWaterBoltFan(world, target);
            BossAttackVfxPayload.sendToNearby(world, this.getPos(), 72.0D, new BossAttackVfxPayload(
                    BossAttackVfxPayload.TYPE_CRESCENT_ARC,
                    this.getX(), this.getBodyY(0.55D), this.getZ(),
                    target.getX(), target.getBodyY(0.55D), target.getZ(),
                    3.6F, 9, vfxTheme()
            ));
        }

        if (this.specialTick >= 16) {
            this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NONE);
            this.dataTracker.set(SPECIAL_TICKS, 0);
            this.specialCooldown = nextSpecialCooldown();
        }
    }

    private void fireWaterBoltFan(ServerWorld world, LivingEntity target) {
        float dmg = 15.0F * BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
        int count = this.isPhase2() ? 7 : 5;
        Vec3d origin = this.getEyePos();
        Vec3d forward = target.getEyePos().subtract(origin).normalize();
        if (forward.lengthSquared() < 1.0E-4D) {
            forward = new Vec3d(0.0D, 0.0D, 1.0D);
        }
        double baseYaw = Math.atan2(forward.z, forward.x);

        for (int i = 0; i < count; i++) {
            double offsetAngle = (i - (count - 1) / 2.0D) * 0.16D;
            double angle = baseYaw + offsetAngle;
            Vec3d dir = new Vec3d(Math.cos(angle), forward.y, Math.sin(angle)).normalize();
            AbyssalWaterBoltEntity bolt = new AbyssalWaterBoltEntity(world, this, dmg);
            bolt.setPosition(origin.x + dir.x * 0.8D, origin.y, origin.z + dir.z * 0.8D);
            bolt.launchVelocity(dir.multiply(this.isPhase2() ? 1.35D : 1.15D));
            world.spawnEntity(bolt);
        }

        this.triggerAnim("actionController", "attack");
        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_GUARDIAN_ATTACK, SoundCategory.HOSTILE, 1.4F, 0.75F);
    }

    // Ataque 4: Géiseres de Fosa Abisal (marcas en el fondo con telegrafiado 1.7s -> columnas de presión vertical)
    private void tickGeyserSpecial(ServerWorld world, LivingEntity target) {
        this.specialTick++;
        this.dataTracker.set(SPECIAL_TICKS, this.specialTick);
        this.setVelocity(this.getVelocity().multiply(0.65D));
        clampInsideBottomArena();

        if (this.specialTick == 6 || (this.isPhase2() && this.specialTick == 20)) {
            float dmgMult = BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
            float dmg = (this.isPhase2() ? 21.0F : 18.5F) * dmgMult;
            int baseCount = (this.specialTick == 6 ? 4 : 3) + Math.min(2, this.scaledExtraPlayers);
            List<ServerPlayerEntity> players = BossScalingHelper.collectArenaPlayers(world, this, 48.0D);
            double floorY = this.hasDungeonCenter() ? (CisternaPiece.BOTTOM_Y + 0.1D) : (this.anchorY + 0.1D);
            int theme = vfxTheme();

            for (int i = 0; i < baseCount; i++) {
                LivingEntity anchorPlayer = !players.isEmpty() ? players.get(i % players.size()) : target;
                double offsetR = (i < players.size()) ? 0.4D : (2.6D + this.random.nextDouble() * 3.8D);
                double angle = this.random.nextDouble() * Math.PI * 2.0D;
                double gx = anchorPlayer.getX() + Math.cos(angle) * offsetR;
                double gz = anchorPlayer.getZ() + Math.sin(angle) * offsetR;
                Vec3d gPos = new Vec3d(gx, floorY, gz);
                this.pendingGeysers.add(new PendingGeyser(gPos, 2.65D, dmg, 34));
                BossAttackVfxPayload.sendToNearby(world, gPos, 80.0D, new BossAttackVfxPayload(
                        BossAttackVfxPayload.TYPE_GROUND_SEAL,
                        gPos.x, gPos.y, gPos.z,
                        0.0D, 0.0D, 0.0D,
                        2.65F, 34, theme
                ));
            }
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_BUBBLE_COLUMN_WHIRLPOOL_INSIDE, SoundCategory.HOSTILE, 1.5F, 0.8F);
        }

        if (this.specialTick >= 26) {
            this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NONE);
            this.dataTracker.set(SPECIAL_TICKS, 0);
            this.specialCooldown = nextSpecialCooldown();
        }
    }

    // Ataque 5: Pulso Sonar y Haz Abisal (haz de 18m + anillos horizontales esquivables nadando arriba/abajo)
    private void tickSonarSpecial(ServerWorld world, LivingEntity target) {
        this.specialTick++;
        this.dataTracker.set(SPECIAL_TICKS, this.specialTick);
        this.setVelocity(Vec3d.ZERO);

        if (this.specialTick <= 12) {
            Vec3d aim = target.getEyePos().subtract(this.getEyePos());
            if (aim.lengthSquared() > 1.0E-4D) {
                this.sonarAimDir = aim.normalize();
            }
        }
        if (this.specialTick % 2 == 0 && this.specialTick < 22) {
            world.spawnParticles(this.isPhase2() ? ABYSS_PURPLE_DUST : ABYSS_CYAN_DUST,
                    this.getX(), this.getBodyY(0.55D), this.getZ(), 5, 0.55D, 0.45D, 0.55D, 0.03D);
        }

        if (this.specialTick == 22) {
            float dmgMult = BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
            float beamDmg = (this.isPhase2() ? 22.5F : 19.5F) * dmgMult;
            float ringDmg = (this.isPhase2() ? 19.5F : 17.0F) * dmgMult;
            Vec3d origin = this.getEyePos();
            Vec3d dir = this.sonarAimDir.lengthSquared() > 1.0E-4D ? this.sonarAimDir.normalize() : new Vec3d(0.0D, 0.0D, 1.0D);
            Vec3d beamEnd = origin.add(dir.multiply(18.0D));
            int theme = vfxTheme();

            BossAttackVfxPayload.sendToNearby(world, origin, 80.0D, new BossAttackVfxPayload(
                    BossAttackVfxPayload.TYPE_SONIC_BEAM,
                    origin.x, origin.y, origin.z,
                    beamEnd.x, beamEnd.y, beamEnd.z,
                    0.65F, 16, theme
            ));

            for (ServerPlayerEntity player : BossScalingHelper.collectArenaPlayers(world, this, 20.0D)) {
                if (!BossScalingHelper.isValidCombatPlayer(player)) {
                    continue;
                }
                Vec3d pCenter = new Vec3d(player.getX(), player.getBodyY(0.5D), player.getZ());
                Vec3d seg = beamEnd.subtract(origin);
                double segLenSq = seg.lengthSquared();
                double proj = segLenSq > 1.0E-5D ? MathHelper.clamp(pCenter.subtract(origin).dotProduct(seg) / segLenSq, 0.0D, 1.0D) : 0.0D;
                Vec3d closest = origin.add(seg.multiply(proj));
                if (pCenter.squaredDistanceTo(closest) <= 1.75D * 1.75D) {
                    player.damage(world, this.getDamageSources().indirectMagic(this, this), beamDmg);
                    player.setAir(Math.max(0, player.getAir() - 35));
                    player.addVelocity(dir.x * 0.95D, 0.25D, dir.z * 0.95D);
                    player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
                }
            }

            Vec3d ringCenter = new Vec3d(this.getX(), this.getBodyY(0.45D), this.getZ());
            this.activeSonarRings.add(new ActiveSonarRing(ringCenter, ringDmg, 15.5F, 0.62F, 1.2F));
            BossAttackVfxPayload.sendToNearby(world, ringCenter, 80.0D, new BossAttackVfxPayload(
                    BossAttackVfxPayload.TYPE_SHOCK_RING,
                    ringCenter.x, ringCenter.y, ringCenter.z,
                    1.2D, 0.0D, 0.0D,
                    15.5F, 24, theme
            ));
            if (this.isPhase2()) {
                this.activeSonarRings.add(new ActiveSonarRing(ringCenter.add(0.0D, 0.45D, 0.0D), ringDmg * 0.85F, 15.5F, 0.46F, 0.7F));
                BossAttackVfxPayload.sendToNearby(world, ringCenter, 80.0D, new BossAttackVfxPayload(
                        BossAttackVfxPayload.TYPE_SHOCK_RING,
                        ringCenter.x, ringCenter.y + 0.45D, ringCenter.z,
                        0.7D, 0.0D, 0.0D,
                        15.5F, 33, theme
                ));
            }

            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.HOSTILE, 1.8F, 1.05F);
            world.spawnParticles(ParticleTypes.SONIC_BOOM,
                    origin.x + dir.x * 2.0D, origin.y + dir.y * 2.0D, origin.z + dir.z * 2.0D,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }

        if (this.specialTick >= 32) {
            this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NONE);
            this.dataTracker.set(SPECIAL_TICKS, 0);
            this.specialCooldown = nextSpecialCooldown();
        }
    }

    // Ataque 6: Emboscada de Tinta y Tajo Hidrostático 360° (flanqueo + tajo que desactiva escudos)
    private void tickAbyssalAmbushSpecial(ServerWorld world, LivingEntity fallbackTarget) {
        this.specialTick++;
        this.dataTracker.set(SPECIAL_TICKS, this.specialTick);
        this.setVelocity(Vec3d.ZERO);

        LivingEntity victim = fallbackTarget;
        if (this.ambushTargetUuid != null && world.getPlayerByUuid(this.ambushTargetUuid) instanceof ServerPlayerEntity sp
                && BossScalingHelper.isValidCombatPlayer(sp)) {
            victim = sp;
        }

        if (this.specialTick == 10) {
            Vec3d oldPos = new Vec3d(this.getX(), this.getBodyY(0.5D), this.getZ());
            world.spawnParticles(ParticleTypes.GLOW_SQUID_INK, oldPos.x, oldPos.y, oldPos.z, 22, 0.6D, 0.6D, 0.6D, 0.06D);

            double angle = Math.toRadians(victim.getYaw() + 90.0F) + Math.PI + (this.random.nextDouble() - 0.5D) * 1.1D;
            double nx = victim.getX() + Math.cos(angle) * 3.6D;
            double nz = victim.getZ() + Math.sin(angle) * 3.6D;
            double ny = victim.getY() + 0.4D;
            this.setPosition(nx, ny, nz);
            clampInsideBottomArena();
            this.getLookControl().lookAt(victim, 90.0F, 60.0F);

            Vec3d newPos = new Vec3d(this.getX(), this.getBodyY(0.5D), this.getZ());
            BossAttackVfxPayload.sendToNearby(world, newPos, 80.0D, new BossAttackVfxPayload(
                    BossAttackVfxPayload.TYPE_DASH_STREAK,
                    oldPos.x, oldPos.y, oldPos.z,
                    newPos.x, newPos.y, newPos.z,
                    0.75F, 15, vfxTheme()
            ));
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.HOSTILE, 1.35F, 0.82F);
        }

        if (this.specialTick == 28) {
            float dmgMult = BossScalingHelper.totalSpecialDamageMultiplier(this, this.scaledExtraPlayers);
            double radius = 4.4D;
            float slashDmg = (this.isPhase2() ? 23.0F : 20.0F) * dmgMult;
            BossAttackVfxPayload.sendToNearby(world, this.getPos(), 80.0D, new BossAttackVfxPayload(
                    BossAttackVfxPayload.TYPE_WHIRLWIND_SLASH,
                    this.getX(), this.getY() + 0.25D, this.getZ(),
                    0.0D, 0.0D, 0.0D,
                    (float) radius, 15, vfxTheme()
            ));
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.HOSTILE, 1.7F, 0.78F);

            DamageSource src = this.getDamageSources().mobAttack(this);
            for (ServerPlayerEntity player : BossScalingHelper.collectArenaPlayers(world, this, radius)) {
                if (!BossScalingHelper.isValidCombatPlayer(player)) {
                    continue;
                }
                if (player.blockedByShield(src)) {
                    ItemStack shield = player.getActiveItem();
                    if (!shield.isEmpty()) {
                        shield.damage(10, player, LivingEntity.getSlotForHand(player.getActiveHand()));
                        player.disableShield(shield.copy());
                    }
                    world.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.ITEM_SHIELD_BREAK, SoundCategory.PLAYERS, 1.2F, 0.9F);
                }
                player.damage(world, src, slashDmg);
                Vec3d kb = player.getPos().subtract(this.getPos());
                Vec3d horiz = new Vec3d(kb.x, 0.0D, kb.z);
                horiz = horiz.lengthSquared() < 1.0E-4D ? new Vec3d(1.0D, 0.0D, 0.0D) : horiz.normalize();
                player.addVelocity(horiz.x * 1.2D, 0.32D, horiz.z * 1.2D);
                player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
            }

            if (this.isPhase2()) {
                Vec3d origin = this.getEyePos();
                for (int i = 0; i < 6; i++) {
                    double a = i * (Math.PI * 2.0D / 6.0D);
                    Vec3d dir = new Vec3d(Math.cos(a), 0.0D, Math.sin(a));
                    AbyssalWaterBoltEntity bolt = new AbyssalWaterBoltEntity(world, this, 13.5F * dmgMult);
                    bolt.setPosition(origin.x + dir.x * 0.8D, origin.y, origin.z + dir.z * 0.8D);
                    bolt.launchVelocity(dir.multiply(1.22D));
                    world.spawnEntity(bolt);
                }
            }
        }

        if (this.specialTick >= 36) {
            this.ambushTargetUuid = null;
            this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NONE);
            this.dataTracker.set(SPECIAL_TICKS, 0);
            this.specialCooldown = nextSpecialCooldown();
        }
    }

    private void tickPendingGeysers(ServerWorld world) {
        if (this.pendingGeysers.isEmpty()) {
            return;
        }
        Iterator<PendingGeyser> it = this.pendingGeysers.iterator();
        while (it.hasNext()) {
            PendingGeyser g = it.next();
            g.ticksRemaining--;
            if (g.ticksRemaining > 0) {
                if (g.ticksRemaining % 3 == 0) {
                    world.spawnParticles(ParticleTypes.BUBBLE_COLUMN_UP,
                            g.center.x, g.center.y + 0.3D, g.center.z,
                            6, g.radius * 0.45D, 0.3D, g.radius * 0.45D, 0.06D);
                }
                continue;
            }

            BossAttackVfxPayload.sendToNearby(world, g.center, 80.0D, new BossAttackVfxPayload(
                    BossAttackVfxPayload.TYPE_SLAM_PILLAR,
                    g.center.x, g.center.y, g.center.z,
                    0.0D, 14.0D, 0.0D,
                    (float) g.radius * 0.95F, 18, vfxTheme()
            ));
            world.playSound(null, g.center.x, g.center.y, g.center.z,
                    SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.05F, 1.05F);
            world.spawnParticles(ParticleTypes.BUBBLE_POP, g.center.x, g.center.y + 2.5D, g.center.z, 18, 0.6D, 3.0D, 0.6D, 0.12D);

            double rSq = g.radius * g.radius;
            for (ServerPlayerEntity player : BossScalingHelper.collectArenaPlayers(world, this, 52.0D)) {
                if (!BossScalingHelper.isValidCombatPlayer(player)) {
                    continue;
                }
                double dx = player.getX() - g.center.x;
                double dz = player.getZ() - g.center.z;
                if (dx * dx + dz * dz <= rSq && Math.abs(player.getY() - g.center.y) <= 5.5D) {
                    player.damage(world, this.getDamageSources().indirectMagic(this, this), g.damage);
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 45, 0, false, true, true));
                    player.addVelocity(0.0D, 1.05D, 0.0D);
                    player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
                }
            }
            it.remove();
        }
    }

    private void tickActiveSonarRings(ServerWorld world) {
        if (this.activeSonarRings.isEmpty()) {
            return;
        }
        Iterator<ActiveSonarRing> it = this.activeSonarRings.iterator();
        while (it.hasNext()) {
            ActiveSonarRing ring = it.next();
            ring.currentRadius += ring.speedPerTick;
            if (ring.currentRadius > ring.maxRadius) {
                it.remove();
                continue;
            }
            for (ServerPlayerEntity player : BossScalingHelper.collectArenaPlayers(world, this, ring.maxRadius + 3.0D)) {
                if (!BossScalingHelper.isValidCombatPlayer(player) || ring.hitPlayers.contains(player.getUuid())) {
                    continue;
                }
                double dx = player.getX() - ring.center.x;
                double dz = player.getZ() - ring.center.z;
                double horiz = Math.hypot(dx, dz);
                if (Math.abs(horiz - ring.currentRadius) <= 1.25D
                        && Math.abs(player.getBodyY(0.5D) - ring.center.y) <= 1.45D) {
                    ring.hitPlayers.add(player.getUuid());
                    player.damage(world, this.getDamageSources().indirectMagic(this, this), ring.damage);
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 70, 0, false, true, true));
                    Vec3d kb = horiz > 0.05D ? new Vec3d(dx / horiz, 0.0D, dz / horiz) : new Vec3d(1.0D, 0.0D, 0.0D);
                    player.addVelocity(kb.x * 0.8D, 0.2D, kb.z * 0.8D);
                    player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
                }
            }
        }
    }

    private void clampInsideBottomArena() {
        double cx = this.anchorX;
        double cz = this.anchorZ;
        double dx = this.getX() - cx;
        double dz = this.getZ() - cz;
        double dist = Math.hypot(dx, dz);
        double clampedX = this.getX();
        double clampedZ = this.getZ();
        if (dist > 36.0D) {
            double scale = 36.0D / dist;
            clampedX = cx + dx * scale;
            clampedZ = cz + dz * scale;
        }
        double clampedY;
        if (this.hasDungeonCenter()) {
            double minY = CisternaPiece.BOTTOM_Y + 1.0D;
            double maxY = CisternaPiece.computeWaterSurfaceY(this.getDungeonCenterPos().getY()) - 2.0D;
            clampedY = MathHelper.clamp(this.getY(), minY, Math.max(minY + 8.0D, maxY));
        } else {
            double minY = this.anchorY - 6.0D;
            double maxY = this.anchorY + 18.0D;
            clampedY = MathHelper.clamp(this.getY(), minY, maxY);
        }
        if (clampedX != this.getX() || clampedZ != this.getZ() || clampedY != this.getY()) {
            this.setPosition(clampedX, clampedY, clampedZ);
        }
    }

    public static boolean isPlayerInPhase2Blackout(@Nullable ServerWorld world, @Nullable ServerPlayerEntity player) {
        if (world == null || player == null) {
            return false;
        }
        if (ActiveBossTracker.hasServerBoss(
                world,
                DamaDelAbismoEntity.class,
                player.getBlockPos(),
                65.0D,
                d -> d.isAlive() && d.isPhase2()
        )) {
            return true;
        }
        if (world.getRegistryKey() == World.OVERWORLD) {
            CisternaWorldState state = CisternaWorldState.get(world);
            if (state != null && state.isPhase2Darkness()) {
                CisternaStructure.CisternaAnchor anchor = CisternaStructure.getOrResolveUniqueAnchor(world);
                if (anchor != null && player.getY() <= anchor.baseY() + 2.0D) {
                    double dx = player.getX() - (anchor.centerX() + 0.5D);
                    double dz = player.getZ() - (anchor.centerZ() + 0.5D);
                    return (dx * dx + dz * dz) <= 52.0D * 52.0D;
                }
            }
        }
        return false;
    }

    private void activatePhase2(ServerWorld world) {
        this.dataTracker.set(PHASE_2, true);
        this.darknessPulseTimer = 80;
        this.bossBar.setColor(BossBar.Color.PURPLE);
        this.bossBar.setName(this.isAntiClone()
                ? Text.literal("Anti Debani").formatted(Formatting.DARK_PURPLE)
                : Text.translatable("entity.prueba_no1.dama_del_abismo").formatted(Formatting.LIGHT_PURPLE));

        if (this.hasDungeonCenter() && !this.isAntiClone()) {
            BlockPos c = this.getDungeonCenterPos();
            CisternaPiece.setArenaLightsDarkened(world, c.getX(), c.getY(), c.getZ(), true);
            broadcastCisternaBounds(world);
        }

        summonHoodedReinforcements(world, 3 + this.scaledExtraPlayers);

        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 1.5F, 0.85F);
        world.spawnParticles(ABYSS_PURPLE_DUST, this.getX(), this.getBodyY(0.5D), this.getZ(), 45, 1.5D, 1.2D, 1.5D, 0.1D);
        world.spawnParticles(ParticleTypes.SCULK_SOUL, this.getX(), this.getBodyY(0.5D), this.getZ(), 24, 1.2D, 1.0D, 1.2D, 0.08D);
        world.spawnParticles(ParticleTypes.SONIC_BOOM, this.getX(), this.getBodyY(0.6D), this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);

        int theme = vfxTheme();
        BossAttackVfxPayload.sendToNearby(world, this.getPos(), 90.0D, new BossAttackVfxPayload(
                BossAttackVfxPayload.TYPE_SLAM_PILLAR,
                this.getX(), this.getY() - 0.5D, this.getZ(),
                0.0D, 18.0D, 0.0D,
                5.5F, 26, theme
        ));
        BossAttackVfxPayload.sendToNearby(world, this.getPos(), 90.0D, new BossAttackVfxPayload(
                BossAttackVfxPayload.TYPE_SHOCK_RING,
                this.getX(), this.getY() + 0.4D, this.getZ(),
                1.5D, 0.0D, 0.0D,
                18.0F, 24, theme
        ));
        BossAttackVfxPayload.sendToNearby(world, this.getPos(), 90.0D, new BossAttackVfxPayload(
                BossAttackVfxPayload.TYPE_SHOCK_RING,
                this.getX(), this.getY() + 0.9D, this.getZ(),
                0.8D, 0.0D, 0.0D,
                18.0F, 30, theme
        ));

        for (ServerPlayerEntity p : BossScalingHelper.collectArenaPlayers(world, this, 65.0D)) {
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 120, 0, true, false, true));
        }
    }

    private void summonHoodedReinforcements(ServerWorld world, int count) {
        for (int i = 0; i < count; i++) {
            double a = (i * Math.PI * 2.0D) / Math.max(1, count) + this.random.nextDouble() * 0.4D;
            double sx = this.anchorX + Math.cos(a) * (this.hasDungeonCenter() ? 20.0D : 10.0D);
            double sz = this.anchorZ + Math.sin(a) * (this.hasDungeonCenter() ? 20.0D : 10.0D);
            double sy = this.hasDungeonCenter()
                    ? (CisternaPiece.BOTTOM_Y + 2.0D + this.random.nextInt(4))
                    : (this.anchorY + 1.0D + this.random.nextInt(3));

            EntityType<CisternaHoodedEntity> type;
            if (i == 0) {
                type = ModEntities.CISTERNA_HOODED_BLOATED;
            } else if (i % 3 == 0) {
                type = ModEntities.CISTERNA_HOODED_GAS;
            } else if (i % 3 == 1) {
                type = ModEntities.FEMINISTA;
            } else {
                type = ModEntities.CISTERNA_HOODED_MOLOTOV;
            }

            CisternaHoodedEntity mob = type.create(world, SpawnReason.MOB_SUMMONED);
            if (mob != null) {
                mob.refreshPositionAndAngles(sx, sy, sz, this.random.nextFloat() * 360.0F, 0.0F);
                mob.setDepthTier(5);
                mob.addCommandTag(DAMA_SUMMON_TAG);
                world.spawnEntity(mob);
                world.spawnParticles(ParticleTypes.BUBBLE_POP, sx, sy + 0.5D, sz, 14, 0.5D, 0.5D, 0.5D, 0.05D);
            }
        }
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.damage(world, source, amount);
        }
        if (this.isDormant() || this.isInSpawnCinematic()) {
            return false;
        }
        Entity attacker = source.getAttacker();
        if (attacker == null && source.getSource() instanceof ProjectileEntity proj) {
            attacker = proj.getOwner();
        }
        if (attacker instanceof CisternaHoodedEntity
                || attacker instanceof BetitoEntity
                || attacker instanceof DamaDelAbismoEntity
                || (this.isAntiClone() && AntiLonTerryDungeonManager.isAntiTeam(attacker))) {
            return false;
        }
        return super.damage(world, source, amount);
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        this.dataTracker.set(IN_COMBAT, false);
        this.dataTracker.set(PHASE_2, false);
        this.pendingGeysers.clear();
        this.activeSonarRings.clear();
        super.onDeath(damageSource);
        if (this.getWorld() instanceof ServerWorld world) {
            for (CisternaHoodedEntity minion : world.getEntitiesByClass(
                    CisternaHoodedEntity.class,
                    this.getBoundingBox().expand(80.0D),
                    e -> e.isAlive() && e.getCommandTags().contains(DAMA_SUMMON_TAG)
            )) {
                minion.discard();
            }

            if (this.isAntiClone()) {
                world.spawnParticles(ABYSS_CYAN_DUST, this.getX(), this.getBodyY(0.55D), this.getZ(), 28, 0.7D, 0.9D, 0.7D, 0.06D);
                world.spawnParticles(ABYSS_PURPLE_DUST, this.getX(), this.getBodyY(0.55D), this.getZ(), 28, 0.7D, 0.9D, 0.7D, 0.06D);
                world.playSound(null, this.getX(), this.getY(), this.getZ(),
                        ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 1.4F, 0.95F);
                this.dropStack(world, new ItemStack(ModItem.TONY_COIN, 6 + this.random.nextInt(5)));
                this.dropStack(world, new ItemStack(ModItem.RAW_ASTRALITA, 3 + this.random.nextInt(4)));
                AntiLonTerryDungeonManager.onAntiCloneDefeated(world, this);
            } else {
                if (this.hasDungeonCenter()) {
                    BlockPos c = this.getDungeonCenterPos();
                    CisternaPiece.setArenaLightsDarkened(world, c.getX(), c.getY(), c.getZ(), false);
                    broadcastCisternaBounds(world);
                }

                int extra = this.scaledExtraPlayers;
                this.experiencePoints = 4500 + extra * 1500;
                this.dropStack(world, new ItemStack(Items.DIAMOND, 20 + 6 * extra));
                this.dropStack(world, new ItemStack(Items.DIAMOND_BLOCK, 2 + extra));
                this.dropStack(world, new ItemStack(ModItem.SCARLET_INGOT, 16 + 5 * extra));
                this.dropStack(world, new ItemStack(pruebano1.modid.ModBlocks.SCARLET_BLOCK, 2 + extra));
                this.dropStack(world, new ItemStack(ModItem.REFINED_SCARLET_INGOT, 5 + 2 * extra));
                this.dropStack(world, new ItemStack(ModItem.ASTRALITA_CROMICA_UPGRADE_SMITHING_TEMPLATE, 1 + extra));
                this.dropStack(world, new ItemStack(ModItem.NUCLEO_HIDROSTATICO, 2 + this.random.nextInt(2) + extra));
                this.dropStack(world, new ItemStack(ModItem.KILO_DE_TORTILLAS, 4 + this.random.nextInt(3) + 2 * extra));
                this.dropStack(world, new ItemStack(ModItem.COCA_COLA_3L, 2 + this.random.nextInt(2) + extra));
                this.dropStack(world, new ItemStack(ModItem.SIXSEVEN, 1));
                this.dropStack(world, new ItemStack(ModItem.SIXTOTEM, 1 + extra));
                for (int i = 0; i < 1 + extra; i++) {
                    this.dropStack(world, new ItemStack(ModItem.ANORITA_SONIC_BOW));
                }

                StoryProgressionState story = StoryProgressionState.get(world.getServer());
                if (story != null) {
                    story.recordSpecialObject(Top1SpecialItemHelper.KEY_SIXSEVEN);
                    story.advancePast(StoryStep.DEFEAT_DEBANI);
                    StoryProgressionState.broadcastToAll(world.getServer());
                }
                DungeonProgressionState.recordBossDefeated(world, DungeonProgressionState.DungeonStage.CISTERNA);

                world.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.MASTER, 1.6F, 1.0F);
                world.spawnParticles(ParticleTypes.FIREWORK, this.getX(), this.getY() + 1.0D, this.getZ(), 70, 1.4D, 1.2D, 1.4D, 0.2D);

                for (ServerPlayerEntity p : BossScalingHelper.collectArenaPlayers(world, this, 90.0D)) {
                    p.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 70, 20));
                    p.networkHandler.sendPacket(new TitleS2CPacket(Text.literal("Debani abajo").formatted(Formatting.AQUA)));
                    p.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal("Sixseven asegurado, vámonos de La Cisterna").formatted(Formatting.GOLD)));
                }
            }
        }
        this.bossBar.clearPlayers();
    }

    private static void broadcastCisternaBounds(ServerWorld world) {
        MinecraftServer server = world.getServer();
        if (server == null) {
            return;
        }
        CisternaBoundsPayload payload = CisternaStructure.getBoundsPayload(world);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, payload);
        }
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
    public boolean cannotDespawn() {
        return true;
    }

    @Override
    protected boolean isDisallowedInPeaceful() {
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        if ((reason.shouldDestroy() || this.isInSpawnCinematic())
                && this.getWorld() instanceof ServerWorld serverWorld) {
            Box freezeArea = new Box(
                    this.hasDungeonCenter() ? this.getDungeonCenterPos() : this.getBlockPos()
            ).expand(240.0D, 220.0D, 240.0D);
            for (MobEntity mob : serverWorld.getEntitiesByClass(
                    MobEntity.class,
                    freezeArea,
                    m -> m.getCommandTags().contains(CINEMATIC_FROZEN_TAG)
            )) {
                mob.setAiDisabled(false);
                mob.removeCommandTag(CINEMATIC_FROZEN_TAG);
            }
        }
        this.bossBar.clearPlayers();
        super.remove(reason);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("Dormant", this.isDormant());
        nbt.putBoolean("Phase2", this.isPhase2());
        nbt.putBoolean("AntiClone", this.isAntiClone());
        nbt.putBoolean("InitializedAnchor", this.initializedAnchor);
        nbt.putDouble("AnchorX", this.anchorX);
        nbt.putDouble("AnchorY", this.anchorY);
        nbt.putDouble("AnchorZ", this.anchorZ);
        nbt.putBoolean("HasDungeonCenter", this.hasDungeonCenter());
        if (this.hasDungeonCenter()) {
            BlockPos dc = this.getDungeonCenterPos();
            nbt.putInt("DungeonCenterX", dc.getX());
            nbt.putInt("DungeonCenterY", dc.getY());
            nbt.putInt("DungeonCenterZ", dc.getZ());
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.initializedAnchor = nbt.getBoolean("InitializedAnchor");
        if (nbt.contains("AnchorX")) {
            this.anchorX = nbt.getDouble("AnchorX");
            this.anchorY = nbt.getDouble("AnchorY");
            this.anchorZ = nbt.getDouble("AnchorZ");
        }
        if (nbt.getBoolean("HasDungeonCenter")) {
            this.dataTracker.set(HAS_DUNGEON_CENTER, true);
            this.dataTracker.set(DUNGEON_CENTER_POS,
                    new BlockPos(nbt.getInt("DungeonCenterX"), nbt.getInt("DungeonCenterY"), nbt.getInt("DungeonCenterZ")));
        }
        boolean dormant = nbt.getBoolean("Dormant");
        this.dataTracker.set(DORMANT, dormant);
        this.bossBar.setVisible(!dormant);

        boolean phase2 = nbt.getBoolean("Phase2");
        this.dataTracker.set(PHASE_2, phase2);
        this.setAntiClone(nbt.getBoolean("AntiClone"));
        if (phase2 && !this.isAntiClone()) {
            this.bossBar.setColor(BossBar.Color.PURPLE);
            this.bossBar.setName(Text.translatable("entity.prueba_no1.dama_del_abismo").formatted(Formatting.LIGHT_PURPLE));
        }
        if (!dormant) {
            this.setNoGravity(true);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_ELDER_GUARDIAN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_ELDER_GUARDIAN_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            if (this.isDormant()) {
                return state.setAndContinue(DORMANT_ANIM);
            }
            if (this.isTouchingWater() || state.isMoving()) {
                return state.setAndContinue(SWIM_ANIM);
            }
            return state.setAndContinue(IDLE_ANIM);
        }));

        controllers.add(new AnimationController<>(this, "actionController", 2, state -> PlayState.STOP)
                .triggerableAnim("attack", ATTACK_ANIM)
                .triggerableAnim("vortex", VORTEX_ANIM)
                .triggerableAnim("awaken_closeup", AWAKEN_ANIM)
                .triggerableAnim("dash_rush", DASH_RUSH_ANIM)
                .triggerableAnim("water_barrage", WATER_BARRAGE_ANIM)
                .triggerableAnim("geyser_cast", GEYSER_CAST_ANIM)
                .triggerableAnim("sonar_pulse", SONAR_PULSE_ANIM)
                .triggerableAnim("abyssal_slash", ABYSSAL_SLASH_ANIM));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
