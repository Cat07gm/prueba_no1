package pruebano1.modid.world;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.GhastEntity;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.entity.mob.IllagerEntity;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.PhantomEntity;
import net.minecraft.entity.mob.PiglinBruteEntity;
import net.minecraft.entity.mob.PiglinEntity;
import net.minecraft.entity.mob.PillagerEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.VindicatorEntity;
import net.minecraft.entity.mob.WitchEntity;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.entity.mob.ZoglinEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.mob.ZombifiedPiglinEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.PositionFlag;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.AmloEntity;
import pruebano1.modid.entity.AntiLonTerryEntity;
import pruebano1.modid.entity.BossScalingHelper;
import pruebano1.modid.entity.CharlieKirkEntity;
import pruebano1.modid.entity.ClaudiaSheinbaumEntity;
import pruebano1.modid.entity.DamaDelAbismoEntity;
import pruebano1.modid.entity.DonaldTrumpEntity;
import pruebano1.modid.entity.JefriPensteinEntity;
import pruebano1.modid.entity.JoseTorresEntity;
import pruebano1.modid.entity.NinaFubolitaEntity;
import pruebano1.modid.entity.PiDidiEntity;
import pruebano1.modid.mixin.CreeperEntityAccessor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

public final class WorldDayDifficultyManager {

    public static final long TICKS_PER_DAY = 24000L;
    public static final int MAX_TRACKED_DAY = 200;
    public static final int MAX_DIFFICULTY_LEVEL = 20;
    public static final long DIMENSIONAL_BREACH_DAY = 80L;
    public static final long PHANTOM_GRAB_DAY = 50L;
    public static final float SHULKER_DAMAGE_MULTIPLIER = 2.5F;        // nerf 25% del bonus (antes 3.0)
    public static final long SHULKER_QUAD_DAMAGE_DAY = 150L;
    public static final float SHULKER_QUAD_DAMAGE_MULTIPLIER = 2.875F; // nerf 25% del bonus (antes 3.5)

    public static final double DAILY_HP_PER_DAY = 0.20D;
    public static final double DAILY_DAMAGE_PER_DAY = 0.04D;
    public static final double DAILY_ARMOR_PER_DAY = 0.05D;
    public static final double DAILY_SPEED_MULT_PER_DAY = 0.0008D;

    public static final double PLAYER_HP_MULT_PER_EXTRA = 0.15D;
    public static final double PLAYER_DAMAGE_MULT_PER_EXTRA = 0.08D;
    public static final double PLAYER_ARMOR_PER_EXTRA = 0.5D;
    public static final double PLAYER_ARMOR_CAP = 3.0D;

    public record MilestoneEvent(int day, String translationKey) {
    }

    public static final List<MilestoneEvent> MILESTONES = List.of(
            new MilestoneEvent(10, "hud.prueba_no1.day_counter.event.10"),
            new MilestoneEvent(20, "hud.prueba_no1.day_counter.event.20"),
            new MilestoneEvent(30, "hud.prueba_no1.day_counter.event.30"),
            new MilestoneEvent(40, "hud.prueba_no1.day_counter.event.40"),
            new MilestoneEvent(50, "hud.prueba_no1.day_counter.event.50"),
            new MilestoneEvent(60, "hud.prueba_no1.day_counter.event.60"),
            new MilestoneEvent(70, "hud.prueba_no1.day_counter.event.70"),
            new MilestoneEvent(80, "hud.prueba_no1.day_counter.event.80"),
            new MilestoneEvent(90, "hud.prueba_no1.day_counter.event.90"),
            new MilestoneEvent(100, "hud.prueba_no1.day_counter.event.100"),
            new MilestoneEvent(110, "hud.prueba_no1.day_counter.event.110"),
            new MilestoneEvent(120, "hud.prueba_no1.day_counter.event.120"),
            new MilestoneEvent(130, "hud.prueba_no1.day_counter.event.130"),
            new MilestoneEvent(140, "hud.prueba_no1.day_counter.event.140"),
            new MilestoneEvent(150, "hud.prueba_no1.day_counter.event.150"),
            new MilestoneEvent(160, "hud.prueba_no1.day_counter.event.160"),
            new MilestoneEvent(170, "hud.prueba_no1.day_counter.event.170"),
            new MilestoneEvent(180, "hud.prueba_no1.day_counter.event.180"),
            new MilestoneEvent(190, "hud.prueba_no1.day_counter.event.190"),
            new MilestoneEvent(200, "hud.prueba_no1.day_counter.event.200")
    );

    private static final String INIT_TAG = "prueba_no1_day_init";
    private static final String AGGRO_ENDERMAN_TAG = "prueba_no1_aggro_enderman";
    private static final String DAY190_ENRAGED_TAG = "prueba_no1_day190_enraged";
    private static final String DAY200_GLITCH_ELITE_TAG = "prueba_no1_day200_glitch";
    private static final String PHANTOM_GRABBER_TAG = "prueba_no1_phantom_grabber";
    private static final String PHANTOM_GRAB_ROLLED_TAG = "prueba_no1_phantom_grab_rolled";
    private static final int LONG_EFFECT_TICKS = 999999;

    private static final float PHANTOM_GRABBER_CHANCE_DAY50 = 0.40F;
    private static final float PHANTOM_GRABBER_CHANCE_DAY150 = 0.55F;
    private static final double PHANTOM_LIFT_SPEED = 0.25D;
    private static final double PHANTOM_MIN_LIFT_HEIGHT = 12.0D;
    private static final double PHANTOM_EXTRA_LIFT_HEIGHT = 5.0D;
    private static final double PHANTOM_HOLD_Y_OFFSET = 2.02D;
    private static final int PHANTOM_MAX_HOLD_TICKS = 68;
    private static final long PLAYER_GRAB_COOLDOWN_TICKS = 140L;
    private static final long PHANTOM_GRAB_COOLDOWN_TICKS = 180L;

    private static final Identifier DAILY_HP_ID = Identifier.of(Prueba_no1.MOD_ID, "daily_mob_hp");
    private static final Identifier PLAYER_HP_ID = Identifier.of(Prueba_no1.MOD_ID, "player_mob_hp");
    private static final Identifier DAILY_ATK_ID = Identifier.of(Prueba_no1.MOD_ID, "daily_mob_atk");
    private static final Identifier PLAYER_ATK_ID = Identifier.of(Prueba_no1.MOD_ID, "player_mob_atk");
    private static final Identifier DAILY_ARMOR_ID = Identifier.of(Prueba_no1.MOD_ID, "daily_mob_armor");
    private static final Identifier PLAYER_ARMOR_ID = Identifier.of(Prueba_no1.MOD_ID, "player_mob_armor");
    private static final Identifier DAILY_SPEED_ID = Identifier.of(Prueba_no1.MOD_ID, "daily_mob_speed");
    private static final Identifier DAILY_KB_RES_ID = Identifier.of(Prueba_no1.MOD_ID, "daily_mob_kb_res");
    private static final Identifier DAY200_ELITE_HP_ID = Identifier.of(Prueba_no1.MOD_ID, "day200_elite_hp");

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.FEET,
            EquipmentSlot.LEGS,
            EquipmentSlot.CHEST,
            EquipmentSlot.HEAD
    };

    private static final Map<MobEntity, Long> APPLIED_SIGNATURES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<UUID, ActivePhantomGrab> ACTIVE_PHANTOM_GRABS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> PLAYER_GRAB_COOLDOWN_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> PHANTOM_GRAB_COOLDOWN_UNTIL = new ConcurrentHashMap<>();

    private static final class ActivePhantomGrab {
        final UUID phantomUuid;
        final UUID playerUuid;
        final RegistryKey<World> worldKey;
        final double startY;
        final double targetLiftHeight;
        double carryX;
        double carryY;
        double carryZ;
        double driftX;
        double driftZ;
        final float phantomYaw;
        int ticksHeld;

        ActivePhantomGrab(
                UUID phantomUuid,
                UUID playerUuid,
                RegistryKey<World> worldKey,
                double startX,
                double startY,
                double startZ,
                double targetLiftHeight,
                double driftX,
                double driftZ,
                float phantomYaw
        ) {
            this.phantomUuid = phantomUuid;
            this.playerUuid = playerUuid;
            this.worldKey = worldKey;
            this.startY = startY;
            this.targetLiftHeight = targetLiftHeight;
            this.carryX = startX;
            this.carryY = startY;
            this.carryZ = startZ;
            this.driftX = driftX;
            this.driftZ = driftZ;
            this.phantomYaw = phantomYaw;
        }
    }

    private static int tickCounter = 0;
    private static long lastScannedSignature = Long.MIN_VALUE;

    private WorldDayDifficultyManager() {
    }

    public static void clearServerCaches() {
        tickCounter = 0;
        lastScannedSignature = Long.MIN_VALUE;
        APPLIED_SIGNATURES.clear();
        ACTIVE_PHANTOM_GRABS.clear();
        PLAYER_GRAB_COOLDOWN_UNTIL.clear();
        PHANTOM_GRAB_COOLDOWN_UNTIL.clear();
    }

    public static boolean isPhantomHoldingPlayer(@Nullable Entity attacker, @Nullable Entity victim) {
        if (!(attacker instanceof PhantomEntity) || !(victim instanceof ServerPlayerEntity)) {
            return false;
        }
        ActivePhantomGrab grab = ACTIVE_PHANTOM_GRABS.get(victim.getUuid());
        return grab != null && grab.phantomUuid.equals(attacker.getUuid());
    }

    public static boolean isPhantomHoldingAnyPlayer(@Nullable Entity entity) {
        if (!(entity instanceof PhantomEntity)) {
            return false;
        }
        UUID id = entity.getUuid();
        for (ActivePhantomGrab grab : ACTIVE_PHANTOM_GRABS.values()) {
            if (grab.phantomUuid.equals(id)) {
                return true;
            }
        }
        return false;
    }

    public static void onEntityKilled(@Nullable LivingEntity entity) {
        if (entity == null) {
            return;
        }
        if (entity instanceof ServerPlayerEntity player) {
            ACTIVE_PHANTOM_GRABS.remove(player.getUuid());
            return;
        }
        if (entity instanceof PhantomEntity phantom) {
            UUID phantomId = phantom.getUuid();
            Iterator<Map.Entry<UUID, ActivePhantomGrab>> it = ACTIVE_PHANTOM_GRABS.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, ActivePhantomGrab> entry = it.next();
                ActivePhantomGrab grab = entry.getValue();
                if (!grab.phantomUuid.equals(phantomId)) {
                    continue;
                }
                it.remove();
                if (phantom.getWorld() instanceof ServerWorld sw && sw.getServer() != null) {
                    PLAYER_GRAB_COOLDOWN_UNTIL.put(grab.playerUuid, sw.getTime() + 100L);
                    ServerPlayerEntity player = sw.getServer().getPlayerManager().getPlayer(grab.playerUuid);
                    if (player != null && player.isAlive()) {
                        player.sendMessage(
                                Text.literal("¡Derrotaste al Fantasma y te liberaste!").formatted(Formatting.GREEN),
                                true
                        );
                        player.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.85F, 1.25F);
                    }
                }
            }
        }
    }

    public static void onPlayerDisconnect(@Nullable UUID playerUuid) {
        if (playerUuid == null) {
            return;
        }
        ACTIVE_PHANTOM_GRABS.remove(playerUuid);
        PLAYER_GRAB_COOLDOWN_UNTIL.remove(playerUuid);
    }

    private static long scaleSignature(long day, int connectedPlayers) {
        return (day << 10) | Math.min(1023, Math.max(1, connectedPlayers));
    }

    public static long getServerDay(@Nullable ServerWorld world) {
        if (world == null) {
            return 1L;
        }
        MinecraftServer server = world.getServer();
        ServerWorld overworld = (server != null && server.getOverworld() != null) ? server.getOverworld() : world;
        long timeOfDay = Math.max(0L, overworld.getTimeOfDay());
        return (timeOfDay / TICKS_PER_DAY) + 1L;
    }

    public static int getElapsedDays(long day) {
        return (int) Math.max(0L, day - 1L);
    }

    /**
     * Día usado para los eventos únicos por hito (cada 10 días). Al terminar la historia
     * (derrotar a Anti Lon Terry) se congela en el día en que se terminó: los hitos que
     * faltaban ya no se activan.
     */
    public static long getEventDay(@Nullable ServerWorld world) {
        long day = getServerDay(world);
        if (world == null || world.getServer() == null) {
            return day;
        }
        StoryProgressionState story = StoryProgressionState.get(world.getServer());
        if (story == null) {
            return day;
        }
        long frozen = story.getWorldEventsFrozenDay();
        return frozen > 0L ? Math.min(day, frozen) : day;
    }

    private static void freezeEventsIfStoryFinished(MinecraftServer server, long day) {
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story != null && story.getWorldEventsFrozenDay() < 0L && story.isStoryFinished()) {
            story.freezeWorldEventsAt(day);
        }
    }

    public static int getDifficultyLevel(long day) {
        return (int) MathHelper.clamp(day / 10L, 0L, MAX_DIFFICULTY_LEVEL);
    }

    public static boolean isShulkerTripleDamageActive(@Nullable ServerWorld world) {
        return world != null && getEventDay(world) >= DIMENSIONAL_BREACH_DAY;
    }

    public static float getShulkerDamageMultiplier(@Nullable ServerWorld world) {
        if (world == null) {
            return 1.0F;
        }
        long day = getEventDay(world);
        if (day >= SHULKER_QUAD_DAMAGE_DAY) {
            return SHULKER_QUAD_DAMAGE_MULTIPLIER;
        }
        if (day >= DIMENSIONAL_BREACH_DAY) {
            return SHULKER_DAMAGE_MULTIPLIER;
        }
        return 1.0F;
    }

    public static boolean areDimensionalCreepersActive(@Nullable ServerWorld world) {
        return world != null && getEventDay(world) >= DIMENSIONAL_BREACH_DAY;
    }

    public static float getMaziNonMeleeDamageMultiplier(@Nullable ServerWorld world) {
        if (world == null) {
            return 1.0F;
        }
        long day = getServerDay(world);
        int connected = world.getServer() != null
                ? Math.max(1, world.getServer().getCurrentPlayerCount())
                : Math.max(1, world.getPlayers().size());
        int extraPlayers = Math.max(0, connected - 1);
        double maziMult = 1.0D + getDailyDamageBonus(day) * 0.15D + extraPlayers * PLAYER_DAMAGE_MULT_PER_EXTRA;
        if (getEventDay(world) >= 140L) {
            maziMult *= 1.1125D; // nerf 25% (antes 1.15)
        }
        return (float) maziMult;
    }

    public static double getDailyHpBonus(long day) {
        int elapsed = Math.min(MAX_TRACKED_DAY, getElapsedDays(day));
        int e1 = Math.min(100, elapsed);
        int e2 = Math.max(0, elapsed - 100);
        return e1 * DAILY_HP_PER_DAY
                + e2 * (DAILY_HP_PER_DAY * 0.5D)
                + (day >= 100L ? 20.0D : 0.0D)
                + (day >= 200L ? 10.0D : 0.0D);
    }

    public static double getDailyDamageBonus(long day) {
        int elapsed = Math.min(MAX_TRACKED_DAY, getElapsedDays(day));
        int e1 = Math.min(100, elapsed);
        int e2 = Math.max(0, elapsed - 100);
        return e1 * DAILY_DAMAGE_PER_DAY + e2 * (DAILY_DAMAGE_PER_DAY * 0.5D);
    }

    public static double getDailyArmorBonus(long day) {
        int elapsed = Math.min(MAX_TRACKED_DAY, getElapsedDays(day));
        int e1 = Math.min(100, elapsed);
        int e2 = Math.max(0, elapsed - 100);
        return e1 * DAILY_ARMOR_PER_DAY + e2 * (DAILY_ARMOR_PER_DAY * 0.5D);
    }

    public static double getDailySpeedMultiplier(long day) {
        int elapsed = Math.min(MAX_TRACKED_DAY, getElapsedDays(day));
        int e1 = Math.min(100, elapsed);
        int e2 = Math.max(0, elapsed - 100);
        return e1 * DAILY_SPEED_MULT_PER_DAY + e2 * (DAILY_SPEED_MULT_PER_DAY * 0.5D);
    }

    @Nullable
    public static String getMilestoneTranslationKey(long day) {
        for (MilestoneEvent event : MILESTONES) {
            if (event.day() == day) {
                return event.translationKey();
            }
        }
        return null;
    }

    public static boolean isScalableCommonMob(@Nullable Entity entity) {
        if (!(entity instanceof MobEntity) || !(entity instanceof Monster)) {
            return false;
        }
        if (entity instanceof EnderDragonEntity || entity instanceof WitherEntity) {
            return false;
        }
        return !(entity instanceof NinaFubolitaEntity
                || entity instanceof PiDidiEntity
                || entity instanceof JefriPensteinEntity
                || entity instanceof JoseTorresEntity
                || entity instanceof DonaldTrumpEntity
                || entity instanceof CharlieKirkEntity
                || entity instanceof AmloEntity
                || entity instanceof ClaudiaSheinbaumEntity
                || entity instanceof DamaDelAbismoEntity
                || entity instanceof AntiLonTerryEntity);
    }

    public static void onEntityLoad(Entity entity, ServerWorld world) {
        if (!isScalableCommonMob(entity) || !(entity instanceof MobEntity mob) || !mob.isAlive()) {
            return;
        }
        long day = getServerDay(world);
        int connected = world.getServer() != null
                ? Math.max(1, world.getServer().getCurrentPlayerCount())
                : Math.max(1, world.getPlayers().size());
        boolean isFirstInit = !mob.getCommandTags().contains(INIT_TAG);
        long sig = scaleSignature(day, connected);
        if (isFirstInit || !Objects.equals(APPLIED_SIGNATURES.get(mob), sig)) {
            applyOrUpdateAttributes(mob, day, connected, isFirstInit);
            APPLIED_SIGNATURES.put(mob, sig);
        }

        if (isFirstInit) {
            mob.addCommandTag(INIT_TAG);
            applyMilestoneSpawnEvents(mob, world, getEventDay(world));
        }
    }

    public static void tickServer(MinecraftServer server) {
        if (server == null) {
            return;
        }
        tickActivePhantomGrabs(server);
        tickCounter++;
        if (tickCounter < 80) {
            return;
        }
        tickCounter = 0;

        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return;
        }
        long day = getServerDay(overworld);
        freezeEventsIfStoryFinished(server, day);
        long eventDay = getEventDay(overworld);
        int connected = Math.max(1, server.getCurrentPlayerCount());
        long sig = scaleSignature(day, connected);
        boolean signatureChanged = (sig != lastScannedSignature);
        lastScannedSignature = sig;
        if (!signatureChanged && eventDay < PHANTOM_GRAB_DAY) {
            return;
        }
        double scanRadiusH = signatureChanged ? 48.0D : 24.0D;
        double scanRadiusV = signatureChanged ? 48.0D : 14.0D;

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (!(player.getWorld() instanceof ServerWorld world)) {
                continue;
            }
            List<MobEntity> nearby = world.getEntitiesByClass(
                    MobEntity.class,
                    player.getBoundingBox().expand(scanRadiusH, scanRadiusV, scanRadiusH),
                    m -> m.isAlive() && isScalableCommonMob(m)
            );
            for (MobEntity mob : nearby) {
                boolean isFirstInit = !mob.getCommandTags().contains(INIT_TAG);
                if (isFirstInit || !Objects.equals(APPLIED_SIGNATURES.get(mob), sig)) {
                    applyOrUpdateAttributes(mob, day, connected, isFirstInit);
                    APPLIED_SIGNATURES.put(mob, sig);
                }
                if (isFirstInit) {
                    mob.addCommandTag(INIT_TAG);
                    applyMilestoneSpawnEvents(mob, world, eventDay);
                } else if (eventDay >= PHANTOM_GRAB_DAY
                        && mob instanceof PhantomEntity
                        && !mob.getCommandTags().contains(PHANTOM_GRAB_ROLLED_TAG)) {
                    rollPhantomGrabberTrait(mob, world.getRandom(), eventDay);
                }
                double endermanRadiusSq = eventDay >= 150L ? 10.5D * 10.5D : 9.0D * 9.0D;
                if (eventDay >= 80L && mob instanceof EndermanEntity enderman
                        && enderman.getCommandTags().contains(AGGRO_ENDERMAN_TAG)
                        && enderman.getTarget() == null
                        && enderman.squaredDistanceTo(player) <= endermanRadiusSq
                        && BossScalingHelper.isValidCombatPlayer(player)) {
                    enderman.setTarget(player);
                }
                if (eventDay >= 190L && !mob.getCommandTags().contains(DAY190_ENRAGED_TAG)
                        && mob.getTarget() != null
                        && mob.getHealth() > 0.0F
                        && mob.getHealth() <= mob.getMaxHealth() * 0.1875F) {
                    mob.addCommandTag(DAY190_ENRAGED_TAG);
                    mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 60, 1, false, true, true));
                    mob.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 60, 1, false, true, true));
                    world.spawnParticles(ParticleTypes.PORTAL, mob.getX(), mob.getBodyY(0.5D), mob.getZ(), 14, 0.4D, 0.5D, 0.4D, 0.06D);
                    world.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.HOSTILE, 0.45F, 0.75F);
                }
                if (eventDay >= 200L && mob.getCommandTags().contains(DAY200_GLITCH_ELITE_TAG)) {
                    world.spawnParticles(ParticleTypes.PORTAL, mob.getX(), mob.getBodyY(0.5D), mob.getZ(), 3, 0.35D, 0.45D, 0.35D, 0.03D);
                }
            }
        }
    }

    public static void onAfterDamage(LivingEntity victim, DamageSource source, float damageTaken, boolean blocked) {
        if (blocked || damageTaken <= 0.0F || !(victim instanceof ServerPlayerEntity player)) {
            return;
        }
        if (!(player.getWorld() instanceof ServerWorld world) || !BossScalingHelper.isValidCombatPlayer(player)) {
            return;
        }

        Entity attacker = source.getAttacker();
        if (attacker == null && source.getSource() instanceof ProjectileEntity proj) {
            attacker = proj.getOwner();
        }
        if (!isScalableCommonMob(attacker) || !(attacker instanceof MobEntity mob)) {
            return;
        }

        long day = getEventDay(world);
        // Eventos únicos al recibir golpe (duraciones nerfeadas ~25%)
        if (day >= 60L && isUndeadMob(mob)) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.HUNGER, 60, 1, false, true, true));
        }
        if (day >= 170L) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 52, 0, false, true, true));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 30, 0, false, true, true));
        } else if (day >= 90L) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 45, 0, false, true, true));
        }
        if (day >= 120L && isNetherMob(mob)) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 38, 0, false, true, true));
            player.setOnFireFor(1.5F);
        }
        if (day >= 130L && mob instanceof SpiderEntity) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 45, 0, false, true, true));
        }
        if (day >= 140L && (mob instanceof RaiderEntity || mob instanceof IllagerEntity)) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 38, 0, false, true, true));
        }
        if (day >= 150L) {
            if (mob instanceof EndermanEntity) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 30, 0, false, true, true));
            } else if (mob instanceof PhantomEntity) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 38, 0, false, true, true));
            }
        }
        if (day >= PHANTOM_GRAB_DAY && mob instanceof PhantomEntity phantom
                && phantom.isAlive()
                && phantom.getCommandTags().contains(PHANTOM_GRABBER_TAG)) {
            tryStartPhantomGrab(world, phantom, player);
        }
        if (day >= 180L && mob.isAlive()) {
            float healAmt = MathHelper.clamp(damageTaken * 0.15F, 0.75F, 3.75F);
            mob.heal(healAmt);
            world.spawnParticles(ParticleTypes.WITCH, mob.getX(), mob.getBodyY(0.6D), mob.getZ(), 4, 0.3D, 0.4D, 0.3D, 0.02D);
        }
    }

    private static void applyOrUpdateAttributes(MobEntity mob, long day, int connectedPlayers, boolean isFirstInit) {
        int extraPlayers = Math.max(0, connectedPlayers - 1);

        double dailyHp = getDailyHpBonus(day);
        double playerHpMult = extraPlayers * PLAYER_HP_MULT_PER_EXTRA;

        EntityAttributeInstance hpAttr = mob.getAttributeInstance(EntityAttributes.MAX_HEALTH);
        if (hpAttr != null) {
            float oldMax = Math.max(1.0F, mob.getMaxHealth());
            float ratio = MathHelper.clamp(mob.getHealth() / oldMax, 0.0F, 1.0F);

            setTempModifier(hpAttr, DAILY_HP_ID, dailyHp, EntityAttributeModifier.Operation.ADD_VALUE);
            setTempModifier(hpAttr, PLAYER_HP_ID, playerHpMult, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            double eliteMult = mob.getCommandTags().contains(DAY200_GLITCH_ELITE_TAG) ? 0.1125D : 0.0D;
            setTempModifier(hpAttr, DAY200_ELITE_HP_ID, eliteMult, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);

            float newMax = mob.getMaxHealth();
            if (isFirstInit) {
                mob.setHealth(newMax);
            } else if (Math.abs(newMax - oldMax) > 0.01F && mob.isAlive()) {
                mob.setHealth(MathHelper.clamp(ratio * newMax, 1.0F, newMax));
            }
        }

        EntityAttributeInstance atkAttr = mob.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE);
        if (atkAttr != null) {
            setTempModifier(atkAttr, DAILY_ATK_ID, getDailyDamageBonus(day), EntityAttributeModifier.Operation.ADD_VALUE);
            setTempModifier(atkAttr, PLAYER_ATK_ID, extraPlayers * PLAYER_DAMAGE_MULT_PER_EXTRA, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }

        EntityAttributeInstance armorAttr = mob.getAttributeInstance(EntityAttributes.ARMOR);
        if (armorAttr != null) {
            setTempModifier(armorAttr, DAILY_ARMOR_ID, getDailyArmorBonus(day), EntityAttributeModifier.Operation.ADD_VALUE);
            double playerArmor = Math.min(PLAYER_ARMOR_CAP, extraPlayers * PLAYER_ARMOR_PER_EXTRA);
            setTempModifier(armorAttr, PLAYER_ARMOR_ID, playerArmor, EntityAttributeModifier.Operation.ADD_VALUE);
        }

        EntityAttributeInstance speedAttr = mob.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            setTempModifier(speedAttr, DAILY_SPEED_ID, getDailySpeedMultiplier(day), EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }

        EntityAttributeInstance kbAttr = mob.getAttributeInstance(EntityAttributes.KNOCKBACK_RESISTANCE);
        if (kbAttr != null) {
            long kbEventDay = mob.getWorld() instanceof ServerWorld sw ? getEventDay(sw) : day;
            double dailyKbRes = kbEventDay >= 190L ? 0.2625D : (kbEventDay >= 160L ? 0.15D : 0.0D);
            setTempModifier(kbAttr, DAILY_KB_RES_ID, dailyKbRes, EntityAttributeModifier.Operation.ADD_VALUE);
        }
    }

    private static void setTempModifier(
            EntityAttributeInstance instance,
            Identifier id,
            double value,
            EntityAttributeModifier.Operation operation
    ) {
        EntityAttributeModifier existing = instance.getModifier(id);
        double current = existing != null ? existing.value() : 0.0D;
        if (Math.abs(current - value) <= 0.0001D) {
            if (value <= 0.0001D && existing != null) {
                instance.removeModifier(id);
            }
            return;
        }
        if (existing != null) {
            instance.removeModifier(id);
        }
        if (value > 0.0001D) {
            instance.addTemporaryModifier(new EntityAttributeModifier(id, value, operation));
        }
    }

    private static void applyMilestoneSpawnEvents(MobEntity mob, ServerWorld world, long day) {
        Random random = world.getRandom();
        boolean undead = isUndeadMob(mob);

        if (mob instanceof CreeperEntity creeper) {
            if (day >= 50L) {
                creeper.getDataTracker().set(CreeperEntityAccessor.pruebaNo1$getCharged(), true);
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, LONG_EFFECT_TICKS, 0, true, false, false));
            } else if (day >= 10L && random.nextFloat() < 0.50F) {
                creeper.getDataTracker().set(CreeperEntityAccessor.pruebaNo1$getCharged(), true);
            }
        }

        if (undead && day >= 20L) {
            applyUndeadEquipmentEvents(mob, world, day, random);
        }

        if (mob instanceof SpiderEntity && day >= 30L) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, LONG_EFFECT_TICKS, 1, true, false, false));
            if (random.nextFloat() < 0.2625F) {
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, LONG_EFFECT_TICKS, 0, true, false, false));
            }
        }

        if (mob instanceof AbstractSkeletonEntity && day >= 30L) {
            ItemStack mainHand = mob.getMainHandStack();
            if (mainHand.getItem() instanceof BowItem) {
                if (day >= 130L) {
                    applyEnchantment(world, mainHand, Enchantments.POWER, 3);
                    applyEnchantment(world, mainHand, Enchantments.PUNCH, 1);
                    applyEnchantment(world, mainHand, Enchantments.FLAME, 1);
                    mob.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
                } else if (day >= 70L) {
                    applyEnchantment(world, mainHand, Enchantments.POWER, 3);
                    applyEnchantment(world, mainHand, Enchantments.FLAME, 1);
                } else {
                    applyEnchantment(world, mainHand, Enchantments.POWER, 2);
                }
            }
        }

        if (day >= 130L && mob instanceof WitchEntity) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, LONG_EFFECT_TICKS, 0, true, false, false));
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, LONG_EFFECT_TICKS, 0, true, false, false));
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, LONG_EFFECT_TICKS, 0, true, false, false));
        } else if ((mob instanceof WitchEntity || mob instanceof RaiderEntity) && day >= 50L) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, LONG_EFFECT_TICKS, 0, true, false, false));
        }

        if (day >= 140L && (mob instanceof RaiderEntity || mob instanceof IllagerEntity)) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, LONG_EFFECT_TICKS, 0, true, false, false));
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, LONG_EFFECT_TICKS, 0, true, false, false));
        }

        if (mob instanceof PillagerEntity && mob.getMainHandStack().isOf(Items.CROSSBOW)) {
            ItemStack crossbow = mob.getMainHandStack();
            if (day >= 70L) {
                applyEnchantment(world, crossbow, Enchantments.QUICK_CHARGE, 2);
                applyEnchantment(world, crossbow, Enchantments.PIERCING, 3);
                applyEnchantment(world, crossbow, Enchantments.MULTISHOT, 1);
                mob.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
            } else if (day >= 40L) {
                applyEnchantment(world, crossbow, Enchantments.QUICK_CHARGE, 2);
                applyEnchantment(world, crossbow, Enchantments.PIERCING, 2);
                mob.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
            } else if (day >= 20L) {
                applyEnchantment(world, crossbow, Enchantments.QUICK_CHARGE, 1);
                mob.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
            }
        }

        if (mob instanceof VindicatorEntity) {
            if (day >= 140L) {
                ItemStack axe = new ItemStack(Items.NETHERITE_AXE);
                applyEnchantment(world, axe, Enchantments.SHARPNESS, 3);
                mob.equipStack(EquipmentSlot.MAINHAND, axe);
                mob.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
            } else if (!mob.getMainHandStack().isEmpty()) {
                ItemStack weapon = mob.getMainHandStack();
                if (day >= 70L) {
                    applyEnchantment(world, weapon, Enchantments.SHARPNESS, 3);
                    mob.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
                } else if (day >= 30L) {
                    applyEnchantment(world, weapon, Enchantments.SHARPNESS, 2);
                    mob.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
                }
            }
        }

        if (day >= 120L && isNetherMob(mob)) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, LONG_EFFECT_TICKS, 0, true, false, false));
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, LONG_EFFECT_TICKS, 0, true, false, false));
            if (mob instanceof BlazeEntity || mob instanceof WitherSkeletonEntity) {
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, LONG_EFFECT_TICKS, 0, true, false, false));
            }
        }

        if (mob instanceof EndermanEntity) {
            if (day >= 150L) {
                if (random.nextFloat() < 0.375F) {
                    mob.addCommandTag(AGGRO_ENDERMAN_TAG);
                }
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, LONG_EFFECT_TICKS, 1, true, false, false));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, LONG_EFFECT_TICKS, 0, true, false, false));
            } else if (day >= 80L && random.nextFloat() < 0.2625F) {
                mob.addCommandTag(AGGRO_ENDERMAN_TAG);
            }
        }

        if (day >= PHANTOM_GRAB_DAY && mob instanceof PhantomEntity) {
            rollPhantomGrabberTrait(mob, random, day);
        }
        if (day >= 150L && mob instanceof PhantomEntity) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, LONG_EFFECT_TICKS, 1, true, false, false));
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, LONG_EFFECT_TICKS, 0, true, false, false));
        }

        if (day >= 170L) {
            if (!(mob instanceof SpiderEntity) && !(mob instanceof CreeperEntity)) {
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, LONG_EFFECT_TICKS, 0, true, false, false));
            }
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, LONG_EFFECT_TICKS, 0, true, false, false));
        } else if (day >= 90L) {
            if (!(mob instanceof SpiderEntity) && !(mob instanceof CreeperEntity)) {
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, LONG_EFFECT_TICKS, 0, true, false, false));
            }
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, LONG_EFFECT_TICKS, 0, true, false, false));
        }

        if (day >= 200L) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, LONG_EFFECT_TICKS, 2, true, false, false));
        } else if (day >= 100L) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, LONG_EFFECT_TICKS, 1, true, false, false));
        } else if (day >= 70L) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, LONG_EFFECT_TICKS, 0, true, false, false));
        }

        if (day >= 100L) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, LONG_EFFECT_TICKS, 0, true, false, false));
        }

        if (day >= 160L) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, LONG_EFFECT_TICKS, 0, true, false, false));
        }

        if (day >= 200L) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, LONG_EFFECT_TICKS, 1, true, false, false));
            if (random.nextFloat() < 0.1125F) {
                mob.addCommandTag(DAY200_GLITCH_ELITE_TAG);
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, LONG_EFFECT_TICKS, 1, true, false, false));
                EntityAttributeInstance hpAttr = mob.getAttributeInstance(EntityAttributes.MAX_HEALTH);
                if (hpAttr != null) {
                    setTempModifier(hpAttr, DAY200_ELITE_HP_ID, 0.1125D, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
                    mob.setHealth(mob.getMaxHealth());
                }
            }
        } else if (day >= 180L) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, LONG_EFFECT_TICKS, 0, true, false, false));
        }
    }

    private static boolean isNetherMob(MobEntity mob) {
        return mob instanceof BlazeEntity
                || mob instanceof GhastEntity
                || mob instanceof HoglinEntity
                || mob instanceof MagmaCubeEntity
                || mob instanceof PiglinBruteEntity
                || mob instanceof PiglinEntity
                || mob instanceof WitherSkeletonEntity
                || mob instanceof ZoglinEntity
                || mob instanceof ZombifiedPiglinEntity;
    }

    private static boolean isUndeadMob(MobEntity mob) {
        return mob.getType().isIn(EntityTypeTags.UNDEAD)
                || mob instanceof ZombieEntity
                || mob instanceof AbstractSkeletonEntity;
    }

    private static void applyUndeadEquipmentEvents(MobEntity mob, ServerWorld world, long day, Random random) {
        List<EquipmentSlot> shuffled = new ArrayList<>(List.of(ARMOR_SLOTS));
        Collections.shuffle(shuffled, new java.util.Random(random.nextLong()));

        int minTotalPieces;
        int netheriteCount;
        int protLevel;
        int thornsLevel = 0;
        if (day >= 160L) {
            minTotalPieces = 4;
            netheriteCount = 3;
            protLevel = 2;
            thornsLevel = 1;
        } else if (day >= 110L) {
            minTotalPieces = 3;
            netheriteCount = 2;
            protLevel = 2;
        } else if (day >= 80L) {
            minTotalPieces = 3;
            netheriteCount = 2;
            protLevel = 2;
        } else if (day >= 60L) {
            minTotalPieces = 2;
            netheriteCount = 2;
            protLevel = 2;
        } else if (day >= 40L) {
            minTotalPieces = 2;
            netheriteCount = 0;
            protLevel = 2;
        } else {
            minTotalPieces = 1;
            netheriteCount = 0;
            protLevel = 0;
        }

        for (int i = 0; i < minTotalPieces; i++) {
            EquipmentSlot slot = shuffled.get(i);
            boolean useNetherite = i < netheriteCount;
            Item armorItem = armorForSlot(slot, useNetherite);
            ItemStack piece = new ItemStack(armorItem);
            if (protLevel > 0) {
                applyEnchantment(world, piece, Enchantments.PROTECTION, protLevel);
            }
            if (thornsLevel > 0) {
                applyEnchantment(world, piece, Enchantments.THORNS, thornsLevel);
            }
            mob.equipStack(slot, piece);
            mob.setEquipmentDropChance(slot, useNetherite ? 0.0F : 0.02F);
        }

        if (day >= 110L && ((day >= 120L && mob instanceof WitherSkeletonEntity)
                || (!(mob instanceof AbstractSkeletonEntity)
                    && (mob.getMainHandStack().isEmpty()
                        || mob.getMainHandStack().isOf(Items.IRON_SWORD)
                        || mob.getMainHandStack().isOf(Items.STONE_SWORD))
                    && random.nextFloat() < 0.2625F))) {
            ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
            int sharpLevel = (day >= 120L && mob instanceof WitherSkeletonEntity) ? 2 : 1;
            applyEnchantment(world, sword, Enchantments.SHARPNESS, sharpLevel);
            applyEnchantment(world, sword, Enchantments.FIRE_ASPECT, 1);
            mob.equipStack(EquipmentSlot.MAINHAND, sword);
            mob.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
        } else if (day >= 40L && !(mob instanceof AbstractSkeletonEntity) && mob.getMainHandStack().isEmpty()
                && random.nextFloat() < 0.30F) {
            mob.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
            mob.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.02F);
        }
    }

    private static Item armorForSlot(EquipmentSlot slot, boolean netherite) {
        return switch (slot) {
            case HEAD -> netherite ? Items.NETHERITE_HELMET : Items.DIAMOND_HELMET;
            case CHEST -> netherite ? Items.NETHERITE_CHESTPLATE : Items.DIAMOND_CHESTPLATE;
            case LEGS -> netherite ? Items.NETHERITE_LEGGINGS : Items.DIAMOND_LEGGINGS;
            default -> netherite ? Items.NETHERITE_BOOTS : Items.DIAMOND_BOOTS;
        };
    }

    private static void applyEnchantment(
            ServerWorld world,
            ItemStack stack,
            RegistryKey<Enchantment> key,
            int level
    ) {
        Registry<Enchantment> registry = world.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT);
        registry.getOptional(key).ifPresent(entry -> stack.addEnchantment(entry, level));
    }

    private static void rollPhantomGrabberTrait(MobEntity mob, Random random, long day) {
        if (!(mob instanceof PhantomEntity)) {
            return;
        }
        mob.addCommandTag(PHANTOM_GRAB_ROLLED_TAG);
        float chance = day >= 150L ? PHANTOM_GRABBER_CHANCE_DAY150 : PHANTOM_GRABBER_CHANCE_DAY50;
        if (random.nextFloat() < chance) {
            mob.addCommandTag(PHANTOM_GRABBER_TAG);
        }
    }

    private static void tryStartPhantomGrab(ServerWorld world, PhantomEntity phantom, ServerPlayerEntity player) {
        if (ACTIVE_PHANTOM_GRABS.containsKey(player.getUuid())
                || isPhantomHoldingAnyPlayer(phantom)
                || player.hasVehicle()
                || player.hasNoGravity()
                || DownedStateManager.isDowned(player)) {
            return;
        }
        long now = world.getTime();
        long playerCooldownUntil = PLAYER_GRAB_COOLDOWN_UNTIL.getOrDefault(player.getUuid(), 0L);
        long phantomCooldownUntil = PHANTOM_GRAB_COOLDOWN_UNTIL.getOrDefault(phantom.getUuid(), 0L);
        if (now < playerCooldownUntil || now < phantomCooldownUntil) {
            return;
        }

        double liftHeight = PHANTOM_MIN_LIFT_HEIGHT + world.random.nextDouble() * PHANTOM_EXTRA_LIFT_HEIGHT;
        double angle = world.random.nextDouble() * (Math.PI * 2.0D);
        double driftX = Math.cos(angle) * 0.045D;
        double driftZ = Math.sin(angle) * 0.045D;
        ActivePhantomGrab grab = new ActivePhantomGrab(
                phantom.getUuid(),
                player.getUuid(),
                world.getRegistryKey(),
                player.getX(),
                player.getY(),
                player.getZ(),
                liftHeight,
                driftX,
                driftZ,
                phantom.getYaw()
        );
        ACTIVE_PHANTOM_GRABS.put(player.getUuid(), grab);
        player.stopGliding();
        player.fallDistance = 0.0F;

        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PHANTOM_BITE, SoundCategory.HOSTILE, 0.9F, 0.85F);
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PHANTOM_FLAP, SoundCategory.HOSTILE, 1.0F, 0.95F);
        world.spawnParticles(ParticleTypes.CLOUD, player.getX(), player.getBodyY(0.75D), player.getZ(),
                10, 0.35D, 0.35D, 0.35D, 0.04D);
        player.sendMessage(
                Text.literal("¡Un Fantasma te está elevando! ¡Mátalo antes de que te suelte!")
                        .formatted(Formatting.RED, Formatting.BOLD),
                true
        );
    }

    private static void tickActivePhantomGrabs(MinecraftServer server) {
        if (ACTIVE_PHANTOM_GRABS.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, ActivePhantomGrab>> it = ACTIVE_PHANTOM_GRABS.entrySet().iterator();
        while (it.hasNext()) {
            ActivePhantomGrab grab = it.next().getValue();
            ServerWorld world = server.getWorld(grab.worldKey);
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(grab.playerUuid);
            if (world == null
                    || player == null
                    || !BossScalingHelper.isValidCombatPlayer(player)
                    || DownedStateManager.isDowned(player)
                    || player.hasVehicle()
                    || player.getServerWorld() != world) {
                it.remove();
                continue;
            }

            Entity rawPhantom = world.getEntity(grab.phantomUuid);
            if (!(rawPhantom instanceof PhantomEntity phantom) || !phantom.isAlive() || phantom.isRemoved()) {
                it.remove();
                PLAYER_GRAB_COOLDOWN_UNTIL.put(grab.playerUuid, world.getTime() + 100L);
                player.sendMessage(
                        Text.literal("¡Derrotaste al Fantasma y te liberaste!").formatted(Formatting.GREEN),
                        true
                );
                player.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.85F, 1.25F);
                continue;
            }

            if (player.squaredDistanceTo(grab.carryX, grab.carryY, grab.carryZ) > 36.0D) {
                it.remove();
                long now = world.getTime();
                PLAYER_GRAB_COOLDOWN_UNTIL.put(grab.playerUuid, now + PLAYER_GRAB_COOLDOWN_TICKS);
                PHANTOM_GRAB_COOLDOWN_UNTIL.put(grab.phantomUuid, now + PHANTOM_GRAB_COOLDOWN_TICKS);
                continue;
            }

            double nextX = grab.carryX + grab.driftX;
            double nextY = grab.carryY + PHANTOM_LIFT_SPEED;
            double nextZ = grab.carryZ + grab.driftZ;

            boolean canMoveFull = canHoldAt(world, player, phantom, nextX, nextY, nextZ);
            boolean hitCeiling = false;
            if (canMoveFull) {
                grab.carryX = nextX;
                grab.carryY = nextY;
                grab.carryZ = nextZ;
            } else {
                grab.driftX = 0.0D;
                grab.driftZ = 0.0D;
                if (canHoldAt(world, player, phantom, grab.carryX, nextY, grab.carryZ)) {
                    grab.carryY = nextY;
                } else {
                    hitCeiling = true;
                }
            }

            boolean reachedHeight = grab.carryY >= grab.startY + grab.targetLiftHeight;
            boolean expired = grab.ticksHeld >= PHANTOM_MAX_HOLD_TICKS;
            if (reachedHeight || expired || (hitCeiling && grab.ticksHeld >= 8)) {
                it.remove();
                releasePhantomGrab(world, phantom, player, grab);
                continue;
            }

            phantom.refreshPositionAndAngles(
                    grab.carryX,
                    grab.carryY + PHANTOM_HOLD_Y_OFFSET,
                    grab.carryZ,
                    grab.phantomYaw,
                    -18.0F
            );
            phantom.setVelocity(grab.driftX, PHANTOM_LIFT_SPEED, grab.driftZ);
            phantom.velocityModified = true;
            phantom.fallDistance = 0.0F;

            player.stopGliding();
            player.fallDistance = 0.0F;
            Vec3d delta = new Vec3d(
                    grab.carryX - player.getX(),
                    grab.carryY - player.getY(),
                    grab.carryZ - player.getZ()
            );
            if (delta.lengthSquared() > 1.35D * 1.35D) {
                player.teleport(world, grab.carryX, grab.carryY, grab.carryZ, PositionFlag.ROT, 0.0F, 0.0F, false);
            }
            player.setVelocity(
                    MathHelper.clamp(delta.x * 0.50D + grab.driftX, -0.75D, 0.75D),
                    MathHelper.clamp(delta.y * 0.50D + PHANTOM_LIFT_SPEED + 0.078D, 0.08D, 0.75D),
                    MathHelper.clamp(delta.z * 0.50D + grab.driftZ, -0.75D, 0.75D)
            );
            player.velocityModified = true;
            player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));

            if (grab.ticksHeld % 8 == 0) {
                world.playSound(null, phantom.getX(), phantom.getY(), phantom.getZ(),
                        SoundEvents.ENTITY_PHANTOM_FLAP, SoundCategory.HOSTILE, 0.8F, 0.9F);
                world.spawnParticles(ParticleTypes.CLOUD,
                        grab.carryX, grab.carryY + 1.85D, grab.carryZ,
                        3, 0.25D, 0.1D, 0.25D, 0.02D);
            }
            if (grab.ticksHeld > 0 && grab.ticksHeld % 15 == 0) {
                player.sendMessage(
                        Text.literal("¡Un Fantasma te está elevando! ¡Mátalo antes de que te suelte!")
                                .formatted(Formatting.RED, Formatting.BOLD),
                        true
                );
            }
            grab.ticksHeld++;
        }
    }

    private static boolean canHoldAt(
            ServerWorld world,
            ServerPlayerEntity player,
            PhantomEntity phantom,
            double x,
            double y,
            double z
    ) {
        if (y + PHANTOM_HOLD_Y_OFFSET + phantom.getHeight() >= world.getTopYInclusive()) {
            return false;
        }
        var playerBox = player.getBoundingBox().offset(x - player.getX(), y - player.getY(), z - player.getZ());
        var phantomBox = phantom.getBoundingBox().offset(
                x - phantom.getX(),
                (y + PHANTOM_HOLD_Y_OFFSET) - phantom.getY(),
                z - phantom.getZ()
        );
        return world.isSpaceEmpty(player, playerBox) && world.isSpaceEmpty(phantom, phantomBox);
    }

    private static void releasePhantomGrab(
            ServerWorld world,
            PhantomEntity phantom,
            ServerPlayerEntity player,
            ActivePhantomGrab grab
    ) {
        long now = world.getTime();
        PLAYER_GRAB_COOLDOWN_UNTIL.put(grab.playerUuid, now + PLAYER_GRAB_COOLDOWN_TICKS);
        PHANTOM_GRAB_COOLDOWN_UNTIL.put(grab.phantomUuid, now + PHANTOM_GRAB_COOLDOWN_TICKS);

        player.setVelocity(grab.driftX * 1.4D, -0.15D, grab.driftZ * 1.4D);
        player.velocityModified = true;
        player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));

        phantom.addVelocity(0.0D, 0.45D, 0.0D);
        phantom.velocityModified = true;

        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PHANTOM_SWOOP, SoundCategory.HOSTILE, 1.0F, 0.85F);
        world.spawnParticles(ParticleTypes.GUST,
                player.getX(), player.getBodyY(0.8D), player.getZ(),
                4, 0.3D, 0.2D, 0.3D, 0.05D);
        player.sendMessage(
                Text.literal("¡El Fantasma te soltó desde las alturas!").formatted(Formatting.RED),
                true
        );
    }
}
