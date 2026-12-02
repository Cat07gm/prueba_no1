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

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Entidad personalizada del mod. */
public class DamaDelAbismoEntity extends HostileEntity implements GeoEntity {

    public static final int SPAWN_CINEMATIC_DURATION_TICKS = 840;
    public static final int BLACKOUT_START_TICK = 620;
    public static final int TELEPORT_PLAYERS_TICK = 650;
    public static final int FADE_FROM_BLACK_TICK = 710;

    public static final int SPECIAL_NONE = 0;
    public static final int SPECIAL_VORTEX = 1;
    public static final int SPECIAL_DASH = 2;
    public static final int SPECIAL_WATER_BOLTS = 3;

    private static final String DAMA_SUMMON_TAG = "dama_abyss_summon";
    private static final String CINEMATIC_FROZEN_TAG = "dama_cinematic_frozen";

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation SWIM_ANIM = RawAnimation.begin().thenLoop("swim");
    private static final RawAnimation DORMANT_ANIM = RawAnimation.begin().thenLoop("dormant_lying");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");
    private static final RawAnimation VORTEX_ANIM = RawAnimation.begin().thenPlay("vortex");
    private static final RawAnimation AWAKEN_ANIM = RawAnimation.begin().thenPlay("awaken_closeup");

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
    private static final TrackedData<Boolean> ANTI_CLONE = DataTracker.registerData(
            DamaDelAbismoEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );

    private record SavedPlayerPose(double x, double y, double z, float yaw, float pitch) {}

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
    private int lastSpecialUsed = SPECIAL_WATER_BOLTS;
    private int summonReinforceTimer = 440;
    private int darknessPulseTimer = 100;
    private int outOfCombatTicks = 0;

    private final Map<UUID, SavedPlayerPose> frozenPlayerPoses = new HashMap<>();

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
        builder.add(ANTI_CLONE, false);
    }

    public static DefaultAttributeContainer.Builder createDamaDelAbismoAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 1500.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.34D)
                .add(EntityAttributes.ATTACK_DAMAGE, 15.0D)
                .add(EntityAttributes.ARMOR, 12.0D)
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

    public boolean hasDungeonCenter() {
        return this.dataTracker.get(HAS_DUNGEON_CENTER);
    }

    public BlockPos getDungeonCenterPos() {
        return this.dataTracker.get(DUNGEON_CENTER_POS);
    }

    public int getActiveSpecial() {
        return this.dataTracker.get(ACTIVE_SPECIAL);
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
            this.outOfCombatTicks++;
            if (this.getActiveSpecial() != SPECIAL_NONE) {
                this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NONE);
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
        this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NONE);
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
        }

        if (this.specialCooldown > 0) {
            this.specialCooldown--;
            return;
        }

        // Elegir siguiente ataque especial rotando entre los 3
        int next;
        if (this.lastSpecialUsed == SPECIAL_WATER_BOLTS) {
            next = SPECIAL_VORTEX;
        } else if (this.lastSpecialUsed == SPECIAL_VORTEX) {
            next = SPECIAL_DASH;
        } else {
            next = SPECIAL_WATER_BOLTS;
        }
        this.lastSpecialUsed = next;

        if (next == SPECIAL_VORTEX) {
            this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_VORTEX);
            this.specialTick = 0;
            this.triggerAnim("actionController", "vortex");
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ITEM_TRIDENT_RIPTIDE_3.value(), SoundCategory.HOSTILE, 1.5F, 0.65F);
        } else if (next == SPECIAL_DASH) {
            this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_DASH);
            this.specialTick = 0;
            this.dashBurstIndex = 0;
            this.dashTotalBursts = this.isPhase2() ? 3 : 2;
            this.dashHitPlayers.clear();
            this.dashDir = target.getEyePos().subtract(this.getEyePos()).normalize();
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_ELDER_GUARDIAN_AMBIENT, SoundCategory.HOSTILE, 1.4F, 1.25F);
        } else {
            fireWaterBoltFan(world, target);
            this.specialCooldown = this.isPhase2() ? 52 : 70;
        }
    }

    private void tickVortexSpecial(ServerWorld world) {
        this.specialTick++;
        this.setVelocity(Vec3d.ZERO);

        // Espiral de burbujas y partículas alrededor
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

        float dmgMult = BossScalingHelper.damageMultiplierForExtraPlayers(this.scaledExtraPlayers);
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
                p.damage(world, this.getDamageSources().magic(), 3.5F * dmgMult);
            }
        }

        if (this.specialTick >= 80) {
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.5F, 0.7F);
            world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getBodyY(0.5D), this.getZ(), 1, 0.2D, 0.2D, 0.2D, 0.0D);
            for (ServerPlayerEntity p : BossScalingHelper.collectArenaPlayers(world, this, 9.5D)) {
                if (!BossScalingHelper.isValidCombatPlayer(p)) {
                    continue;
                }
                p.damage(world, this.getDamageSources().mobAttack(this), 14.0F * dmgMult);
                Vec3d push = p.getPos().subtract(this.getPos());
                if (push.lengthSquared() > 1.0E-4D) {
                    Vec3d kb = push.normalize().multiply(1.35D);
                    p.addVelocity(kb.x, 0.4D, kb.z);
                    p.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(p));
                }
            }
            this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NONE);
            this.specialCooldown = this.isPhase2() ? 52 : 70;
        }
    }

    private void tickDashSpecial(ServerWorld world, LivingEntity target) {
        this.specialTick++;
        // Cada ráfaga dura 31 ticks: 15 windup + 16 embestida
        int cycleTick = (this.specialTick - 1) % 31;
        if (cycleTick == 0) {
            this.dashHitPlayers.clear();
            this.dashDir = target.getEyePos().subtract(this.getEyePos()).normalize();
            if (this.dashDir.lengthSquared() < 1.0E-4D) {
                this.dashDir = new Vec3d(0.0D, 0.0D, 1.0D);
            }
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ITEM_TRIDENT_THROW.value(), SoundCategory.HOSTILE, 1.4F, 0.75F);
        }

        if (cycleTick < 15) {
            this.setVelocity(Vec3d.ZERO);
            world.spawnParticles(this.isPhase2() ? ABYSS_PURPLE_DUST : ABYSS_CYAN_DUST,
                    this.getX(), this.getBodyY(0.5D), this.getZ(), 4, 0.4D, 0.5D, 0.4D, 0.03D);
            this.dashDir = target.getEyePos().subtract(this.getEyePos()).normalize();
        } else {
            this.setVelocity(this.dashDir.multiply(this.isPhase2() ? 1.55D : 1.35D));
            this.velocityModified = true;
            clampInsideBottomArena();
            world.spawnParticles(ParticleTypes.BUBBLE_POP, this.getX(), this.getBodyY(0.5D), this.getZ(), 6, 0.4D, 0.4D, 0.4D, 0.05D);

            float dmgMult = BossScalingHelper.damageMultiplierForExtraPlayers(this.scaledExtraPlayers);
            for (ServerPlayerEntity p : BossScalingHelper.collectArenaPlayers(world, this, 4.0D)) {
                if (BossScalingHelper.isValidCombatPlayer(p)
                        && p.squaredDistanceTo(this) <= 3.0D * 3.0D
                        && this.dashHitPlayers.add(p.getUuid())) {
                    p.damage(world, this.getDamageSources().mobAttack(this), 18.0F * dmgMult);
                    Vec3d kb = this.dashDir.multiply(1.1D);
                    p.addVelocity(kb.x, 0.35D, kb.z);
                    p.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(p));
                    this.triggerAnim("actionController", "attack");
                }
            }
        }

        if (this.specialTick >= this.dashTotalBursts * 31) {
            this.setVelocity(Vec3d.ZERO);
            this.dataTracker.set(ACTIVE_SPECIAL, SPECIAL_NONE);
            this.specialCooldown = this.isPhase2() ? 52 : 70;
        }
    }

    private void fireWaterBoltFan(ServerWorld world, LivingEntity target) {
        float dmg = 13.0F * BossScalingHelper.damageMultiplierForExtraPlayers(this.scaledExtraPlayers);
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
        this.dataTracker.set(PHASE_2, false);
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
                .triggerableAnim("awaken_closeup", AWAKEN_ANIM));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
