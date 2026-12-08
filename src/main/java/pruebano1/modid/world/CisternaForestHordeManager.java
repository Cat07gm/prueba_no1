package pruebano1.modid.world;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.ActiveBossTracker;
import pruebano1.modid.entity.BetitoEntity;
import pruebano1.modid.entity.CisternaHoodedEntity;
import pruebano1.modid.entity.DamaDelAbismoEntity;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.entity.NinaFubolitaEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Gestor de las 4 oleadas únicas en el bosque con neblina de La Cisterna. */
public final class CisternaForestHordeManager {

    public static final int TOTAL_WAVES = 4;
    public static final String COMMAND_TAG = "cisterna_forest_horde_mob";

    private static final int TICK_INTERVAL = 10;
    private static final int INTERMISSION_TICKS = 100;
    private static final int IDLE_RESET_TICKS = 120;
    private static final double STRAGGLER_RELOCATE_DIST_SQ = 58.0D * 58.0D;

    private static final Identifier HORDE_HEALTH_MODIFIER_ID = Identifier.of(Prueba_no1.MOD_ID, "cisterna_forest_health");
    private static final Identifier HORDE_DAMAGE_MODIFIER_ID = Identifier.of(Prueba_no1.MOD_ID, "cisterna_forest_damage");
    private static final Identifier HORDE_SPEED_MODIFIER_ID = Identifier.of(Prueba_no1.MOD_ID, "cisterna_forest_speed");
    private static final Identifier HORDE_ARMOR_MODIFIER_ID = Identifier.of(Prueba_no1.MOD_ID, "cisterna_forest_armor");
    private static final Identifier HORDE_FOLLOW_MODIFIER_ID = Identifier.of(Prueba_no1.MOD_ID, "cisterna_forest_follow");

    private static final double[] WAVE_HEALTH_BONUS = {0.14D, 0.30D, 0.50D, 0.78D};
    private static final double[] WAVE_DAMAGE_BONUS = {0.10D, 0.22D, 0.36D, 0.52D};
    private static final double[] WAVE_SPEED_BONUS = {0.04D, 0.08D, 0.12D, 0.15D};
    private static final double[] WAVE_ARMOR_BONUS = {1.5D, 2.5D, 4.0D, 5.5D};

    private static final int[] SURFACE_Y_OFFSETS = {0, 1, -1, 2, -2, 3, -3};

    private static final ServerBossBar HORDE_BOSS_BAR = new ServerBossBar(
            Text.literal("Emboscada en el Bosque con Niebla"),
            BossBar.Color.BLUE,
            BossBar.Style.PROGRESS
    );

    static {
        HORDE_BOSS_BAR.setVisible(false);
    }

    private static final Set<UUID> activeMobUuids = new HashSet<>();
    private static final Map<UUID, BlockPos> activeMobPositions = new HashMap<>();
    private static int tickCounter = 0;
    private static int activeWave = 0;
    private static int waveElapsedTicks = 0;
    private static int intermissionTicks = 0;
    private static int idleNoPlayerTicks = 0;
    private static int waveTotalSpawned = 0;

    private CisternaForestHordeManager() {
    }

    public static boolean isEncounterActive() {
        return activeWave > 0;
    }

    public static void clearServerCaches() {
        tickCounter = 0;
        activeWave = 0;
        waveElapsedTicks = 0;
        intermissionTicks = 0;
        idleNoPlayerTicks = 0;
        waveTotalSpawned = 0;
        activeMobUuids.clear();
        activeMobPositions.clear();
        clearBossBarViewers();
    }

    /** Descarta mobs huérfanos de oleadas pasadas al recargar chunks si no pertenecen a la oleada activa. */
    public static void onEntityLoaded(Entity entity, ServerWorld world) {
        if (world.getRegistryKey() != World.OVERWORLD || !(entity instanceof MobEntity mob)) {
            return;
        }
        if (!mob.getCommandTags().contains(COMMAND_TAG)) {
            return;
        }
        if (!isEncounterActive() || !activeMobUuids.contains(mob.getUuid())) {
            mob.discard();
            return;
        }
        activeMobPositions.put(mob.getUuid(), mob.getBlockPos());
    }

    /** Reinicia el encuentro si muere el último jugador elegible en la zona de La Cisterna. */
    public static void onPlayerDeath(ServerPlayerEntity deadPlayer) {
        if (deadPlayer == null || !isEncounterActive()) {
            return;
        }
        ServerWorld overworld = deadPlayer.getServer() != null ? deadPlayer.getServer().getOverworld() : null;
        if (overworld == null) {
            return;
        }
        CisternaStructure.CisternaAnchor anchor = CisternaStructure.getOrResolveUniqueAnchor(overworld);
        if (anchor == null) {
            return;
        }
        for (ServerPlayerEntity player : overworld.getPlayers()) {
            if (player == deadPlayer || !isEligiblePlayer(player)) {
                continue;
            }
            if (isInSurfaceCombatZone(anchor, player.getBlockPos())) {
                return;
            }
        }
        clearEncounter(overworld, anchor, true);
    }

    private static boolean isInForestTriggerArea(CisternaStructure.CisternaAnchor anchor, BlockPos pos) {
        int dx = pos.getX() - anchor.centerX();
        int dy = pos.getY() - anchor.baseY();
        int dz = pos.getZ() - anchor.centerZ();
        return Math.abs(dx) <= 98 && Math.abs(dz) <= 98 && dy >= -3 && dy <= 22;
    }

    private static boolean isInSurfaceCombatZone(CisternaStructure.CisternaAnchor anchor, BlockPos pos) {
        int dx = pos.getX() - anchor.centerX();
        int dy = pos.getY() - anchor.baseY();
        int dz = pos.getZ() - anchor.centerZ();
        return Math.abs(dx) <= 112 && Math.abs(dz) <= 112 && dy >= -8 && dy <= 34;
    }

    private static boolean isInsidePitchOrStands(CisternaStructure.CisternaAnchor anchor, int wx, int wz) {
        int dx = wx - anchor.centerX();
        int dz = wz - anchor.centerZ();
        return Math.abs(dx) <= 50 && Math.abs(dz) <= 36;
    }

    private static boolean isEligiblePlayer(ServerPlayerEntity player) {
        return player.isAlive() && !player.isSpectator() && !DownedStateManager.isDowned(player);
    }

    public static void tickServer(MinecraftServer server) {
        tickCounter++;
        if (tickCounter % TICK_INTERVAL != 0) {
            return;
        }

        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return;
        }
        if (overworld.getPlayers().isEmpty() && activeWave == 0) {
            return;
        }

        CisternaStructure.CisternaAnchor anchor = CisternaStructure.getOrResolveUniqueAnchor(overworld);
        if (anchor == null) {
            clearEncounter(overworld, null, false);
            return;
        }

        if (overworld.getDifficulty() == Difficulty.PEACEFUL) {
            if (activeWave != 0) {
                clearEncounter(overworld, anchor, true);
            }
            return;
        }

        CisternaWorldState state = CisternaWorldState.get(overworld);
        if (state.areForestHordesCompleted()) {
            if (activeWave != 0) {
                clearEncounter(overworld, anchor, false);
            }
            return;
        }

        boolean ninaActive = ActiveBossTracker.hasServerBoss(
                overworld,
                NinaFubolitaEntity.class,
                anchor.fieldCenterPos(),
                160.0D,
                LivingEntity::isAlive
        );
        boolean debaniActive = ActiveBossTracker.hasServerBoss(
                overworld,
                DamaDelAbismoEntity.class,
                anchor.finalBossFloorPos(),
                180.0D,
                b -> b.isAlive() && (b.isInAnyCinematic() || (b.getTarget() != null && b.getTarget().isAlive()))
        );
        if (ninaActive || debaniActive) {
            if (activeWave != 0) {
                clearEncounter(overworld, anchor, false);
            }
            return;
        }

        List<ServerPlayerEntity> triggerPlayers = new ArrayList<>();
        List<ServerPlayerEntity> zonePlayers = new ArrayList<>();
        for (ServerPlayerEntity player : overworld.getPlayers()) {
            if (!isEligiblePlayer(player)) {
                continue;
            }
            BlockPos pos = player.getBlockPos();
            if (isInForestTriggerArea(anchor, pos)) {
                triggerPlayers.add(player);
            }
            if (isInSurfaceCombatZone(anchor, pos)) {
                zonePlayers.add(player);
            }
        }

        if (activeWave == 0) {
            if (!triggerPlayers.isEmpty()) {
                idleNoPlayerTicks = 0;
                startWave(overworld, anchor, 1, zonePlayers);
                updateBossBarViewers(zonePlayers);
            } else {
                clearBossBarViewers();
            }
            return;
        }

        if (zonePlayers.isEmpty()) {
            idleNoPlayerTicks += TICK_INTERVAL;
            if (idleNoPlayerTicks >= IDLE_RESET_TICKS) {
                clearEncounter(overworld, anchor, true);
            } else {
                clearBossBarViewers();
            }
            return;
        }

        idleNoPlayerTicks = 0;
        updateBossBarViewers(zonePlayers);

        if (intermissionTicks > 0) {
            intermissionTicks -= TICK_INTERVAL;
            if (intermissionTicks <= 0) {
                intermissionTicks = 0;
                startWave(overworld, anchor, activeWave + 1, zonePlayers);
            } else {
                int secondsLeft = Math.max(1, (intermissionTicks + 19) / 20);
                HORDE_BOSS_BAR.setColor(BossBar.Color.YELLOW);
                HORDE_BOSS_BAR.setName(Text.literal(
                        "Bosque con Niebla - Oleada " + (activeWave + 1) + "/" + TOTAL_WAVES + " en " + secondsLeft + "s"
                ).formatted(Formatting.GOLD));
                HORDE_BOSS_BAR.setPercent(1.0F - (float) intermissionTicks / INTERMISSION_TICKS);
            }
            return;
        }

        waveElapsedTicks += TICK_INTERVAL;
        boolean glowActive = waveElapsedTicks >= HordeMobHelper.WAVE_GLOW_DELAY_TICKS;

        Iterator<UUID> iterator = activeMobUuids.iterator();
        while (iterator.hasNext()) {
            UUID mobId = iterator.next();
            Entity entity = overworld.getEntity(mobId);
            if (entity == null) {
                BlockPos lastPos = activeMobPositions.get(mobId);
                if (lastPos != null && !overworld.isChunkLoaded(lastPos.getX() >> 4, lastPos.getZ() >> 4)) {
                    continue;
                }
                iterator.remove();
                activeMobPositions.remove(mobId);
                continue;
            }
            if (!(entity instanceof MobEntity mob) || !mob.isAlive() || mob.isRemoved()) {
                iterator.remove();
                activeMobPositions.remove(mobId);
                continue;
            }
            activeMobPositions.put(mobId, mob.getBlockPos());
            if (glowActive) {
                HordeMobHelper.ensureHordeMobGlowing(mob);
            }

            ServerPlayerEntity closestPlayer = findClosestCombatPlayer(mob, zonePlayers);
            if (closestPlayer == null && !zonePlayers.isEmpty()) {
                closestPlayer = zonePlayers.get(overworld.random.nextInt(zonePlayers.size()));
            }
            if (HordeMobHelper.canRelocateToPlayer(mob)
                    && closestPlayer != null
                    && mob.squaredDistanceTo(closestPlayer) > STRAGGLER_RELOCATE_DIST_SQ) {
                List<ServerPlayerEntity> combatTargets = getPreferredSpawnTargets(zonePlayers);
                ServerPlayerEntity relocTarget = combatTargets.get(overworld.random.nextInt(combatTargets.size()));
                BlockPos relocPos = findSafeForestSpawnPosNearPlayer(overworld, anchor, relocTarget, zonePlayers, false);
                if (relocPos != null) {
                    mob.refreshPositionAndAngles(
                            relocPos.getX() + 0.5D,
                            relocPos.getY(),
                            relocPos.getZ() + 0.5D,
                            overworld.random.nextFloat() * 360.0F,
                            0.0F
                    );
                    mob.setVelocity(0.0D, 0.0D, 0.0D);
                    mob.velocityModified = true;
                    activeMobPositions.put(mobId, relocPos);
                    overworld.spawnParticles(
                            ParticleTypes.CLOUD,
                            mob.getX(),
                            mob.getY() + 1.0D,
                            mob.getZ(),
                            6,
                            0.35D,
                            0.5D,
                            0.35D,
                            0.03D
                    );
                    closestPlayer = relocTarget;
                }
            }
            if ((mob.getTarget() == null || !mob.getTarget().isAlive())
                    && closestPlayer != null
                    && !closestPlayer.isCreative()) {
                mob.setTarget(closestPlayer);
            }
        }

        int remaining = activeMobUuids.size();
        if (remaining > 0) {
            float pct = waveTotalSpawned > 0
                    ? MathHelper.clamp((float) remaining / waveTotalSpawned, 0.02F, 1.0F)
                    : 1.0F;
            HORDE_BOSS_BAR.setColor(activeWave == TOTAL_WAVES ? BossBar.Color.RED : BossBar.Color.BLUE);
            HORDE_BOSS_BAR.setName(Text.literal(
                    "Bosque con Niebla - Oleada " + activeWave + "/" + TOTAL_WAVES + " (" + remaining + " restantes)"
            ).formatted(activeWave == TOTAL_WAVES ? Formatting.RED : Formatting.AQUA));
            HORDE_BOSS_BAR.setPercent(pct);
            return;
        }

        if (activeWave < TOTAL_WAVES) {
            intermissionTicks = INTERMISSION_TICKS;
            HORDE_BOSS_BAR.setColor(BossBar.Color.YELLOW);
            HORDE_BOSS_BAR.setName(Text.literal(
                    "Oleada " + activeWave + "/" + TOTAL_WAVES + " despejada, siguiente en 5s"
            ).formatted(Formatting.GREEN));
            HORDE_BOSS_BAR.setPercent(0.0F);
            for (ServerPlayerEntity player : zonePlayers) {
                player.sendMessage(
                        Text.literal("Oleada " + activeWave + "/" + TOTAL_WAVES + " superada en el bosque con niebla")
                                .formatted(Formatting.GREEN),
                        true
                );
            }
        } else {
            completeEncounter(state, zonePlayers);
        }
    }

    public static void resetHordes(ServerWorld overworld) {
        if (overworld == null) {
            return;
        }
        CisternaStructure.CisternaAnchor anchor = CisternaStructure.getOrResolveUniqueAnchor(overworld);
        clearEncounter(overworld, anchor, true);
        CisternaWorldState.get(overworld).setForestHordesCompleted(false);
    }

    private static void startWave(
            ServerWorld world,
            CisternaStructure.CisternaAnchor anchor,
            int wave,
            List<ServerPlayerEntity> zonePlayers
    ) {
        if (wave == 1) {
            discardResidualForestHordeMobs(world, anchor);
        }
        activeWave = wave;
        waveElapsedTicks = 0;
        intermissionTicks = 0;
        activeMobUuids.clear();
        activeMobPositions.clear();

        List<ServerPlayerEntity> spawnTargets = getPreferredSpawnTargets(zonePlayers);
        if (spawnTargets.isEmpty()) {
            activeWave = 0;
            clearBossBarViewers();
            return;
        }

        int survivalPlayers = 0;
        for (ServerPlayerEntity player : zonePlayers) {
            if (!player.isCreative()) {
                survivalPlayers++;
            }
        }
        int extraPlayers = Math.max(0, survivalPlayers - 1);

        List<EntityType<CisternaHoodedEntity>> roster = buildWaveRoster(wave, extraPlayers);
        int waveIdx = MathHelper.clamp(wave - 1, 0, TOTAL_WAVES - 1);
        double healthBonus = WAVE_HEALTH_BONUS[waveIdx];
        double damageBonus = WAVE_DAMAGE_BONUS[waveIdx];
        double speedBonus = WAVE_SPEED_BONUS[waveIdx];
        double armorBonus = WAVE_ARMOR_BONUS[waveIdx];
        int playerOffset = world.random.nextInt(spawnTargets.size());

        for (int i = 0; i < roster.size(); i++) {
            EntityType<CisternaHoodedEntity> mobType = roster.get(i);
            boolean instakillCapable = mobType == ModEntities.CISTERNA_HOODED_BLOATED;
            ServerPlayerEntity assignedPlayer = spawnTargets.get((playerOffset + i) % spawnTargets.size());
            BlockPos spawnPos = findSafeForestSpawnPosNearPlayer(world, anchor, assignedPlayer, zonePlayers, instakillCapable);
            if (spawnPos == null) {
                continue;
            }

            CisternaHoodedEntity mob = mobType.create(world, SpawnReason.REINFORCEMENT);
            if (mob == null) {
                continue;
            }

            mob.refreshPositionAndAngles(
                    spawnPos.getX() + 0.5D,
                    spawnPos.getY(),
                    spawnPos.getZ() + 0.5D,
                    world.random.nextFloat() * 360.0F,
                    0.0F
            );
            mob.setPersistent();
            mob.addCommandTag(COMMAND_TAG);
            mob.setDepthTier(0);

            applyWaveAttributes(mob, healthBonus, damageBonus, speedBonus, armorBonus);

            boolean isEliteCaptain = (wave >= 3 && i < 2);
            if (isEliteCaptain) {
                mob.addCommandTag(HordeMobHelper.HORDE_ELITE_TAG);
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 20 * 600, 0, false, true, true));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 600, 0, false, true, true));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 20 * 600, 1, false, true, true));
                Text baseName = mob.getType().getName();
                mob.setCustomName(
                        Text.literal("Buscadora Elite - ")
                                .formatted(Formatting.AQUA)
                                .append(baseName.copy().formatted(Formatting.WHITE))
                );
                mob.setCustomNameVisible(true);
            }

            ServerPlayerEntity initialTarget = !assignedPlayer.isCreative()
                    ? assignedPlayer
                    : findClosestCombatPlayer(mob, zonePlayers);
            if (initialTarget != null) {
                mob.setTarget(initialTarget);
            }

            if (world.spawnEntity(mob)) {
                activeMobUuids.add(mob.getUuid());
                activeMobPositions.put(mob.getUuid(), mob.getBlockPos());
                world.spawnParticles(
                        isEliteCaptain ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.SOUL_FIRE_FLAME,
                        mob.getX(),
                        mob.getY() + 0.8D,
                        mob.getZ(),
                        isEliteCaptain ? 10 : 6,
                        0.35D,
                        0.4D,
                        0.35D,
                        0.02D
                );
            }
        }

        if (wave == 3) {
            spawnBetitoForWave(world, anchor, spawnTargets, zonePlayers, false);
        } else if (wave == TOTAL_WAVES) {
            spawnBetitoForWave(world, anchor, spawnTargets, zonePlayers, true);
        }

        waveTotalSpawned = activeMobUuids.size();
        if (waveTotalSpawned == 0) {
            activeWave = 0;
            clearBossBarViewers();
            return;
        }

        HORDE_BOSS_BAR.setVisible(true);
        HORDE_BOSS_BAR.setColor(wave == TOTAL_WAVES ? BossBar.Color.RED : BossBar.Color.BLUE);
        HORDE_BOSS_BAR.setName(Text.literal(
                "Bosque con Niebla - Oleada " + wave + "/" + TOTAL_WAVES + " (" + waveTotalSpawned + " restantes)"
        ).formatted(wave == TOTAL_WAVES ? Formatting.RED : Formatting.AQUA));
        HORDE_BOSS_BAR.setPercent(1.0F);

        announceWaveStart(wave, zonePlayers);
    }

    private static void spawnBetitoForWave(
            ServerWorld world,
            CisternaStructure.CisternaAnchor anchor,
            List<ServerPlayerEntity> spawnTargets,
            List<ServerPlayerEntity> zonePlayers,
            boolean elite
    ) {
        ServerPlayerEntity assignedPlayer = spawnTargets.get(world.random.nextInt(spawnTargets.size()));
        BlockPos spawnPos = findSafeForestSpawnPosNearPlayer(world, anchor, assignedPlayer, zonePlayers, true);
        if (spawnPos == null) {
            return;
        }
        BetitoEntity betito = ModEntities.BETITO.create(world, SpawnReason.REINFORCEMENT);
        if (betito == null) {
            return;
        }
        betito.refreshPositionAndAngles(
                spawnPos.getX() + 0.5D,
                spawnPos.getY(),
                spawnPos.getZ() + 0.5D,
                world.random.nextFloat() * 360.0F,
                0.0F
        );
        betito.setPersistent();
        betito.addCommandTag(COMMAND_TAG);
        betito.setDepthTier(0);
        if (elite) {
            betito.setElite(true);
            betito.setCustomName(Text.literal("Betito Elite").formatted(Formatting.DARK_AQUA));
            betito.setCustomNameVisible(true);
        }

        ServerPlayerEntity initialTarget = !assignedPlayer.isCreative()
                ? assignedPlayer
                : findClosestCombatPlayer(betito, zonePlayers);
        if (initialTarget != null) {
            betito.setTarget(initialTarget);
        }

        if (world.spawnEntity(betito)) {
            activeMobUuids.add(betito.getUuid());
            activeMobPositions.put(betito.getUuid(), betito.getBlockPos());
            world.spawnParticles(
                    ParticleTypes.ITEM_SLIME,
                    betito.getX(),
                    betito.getY() + 1.0D,
                    betito.getZ(),
                    elite ? 18 : 12,
                    0.45D,
                    0.6D,
                    0.45D,
                    0.04D
            );
            world.playSound(
                    null,
                    betito.getX(),
                    betito.getY(),
                    betito.getZ(),
                    SoundEvents.ENTITY_RAVAGER_AMBIENT,
                    SoundCategory.HOSTILE,
                    1.35F,
                    elite ? 0.45F : 0.60F
            );
        }
    }

    private static List<EntityType<CisternaHoodedEntity>> buildWaveRoster(int wave, int extraPlayers) {
        List<EntityType<CisternaHoodedEntity>> roster = new ArrayList<>();
        switch (wave) {
            case 1 -> {
                addTypes(roster, ModEntities.CISTERNA_HOODED_SIGN, 3);
                addTypes(roster, ModEntities.FEMINISTA, 2);
                addTypes(roster, ModEntities.CISTERNA_HOODED_GAS, 2);
                addTypes(roster, ModEntities.CISTERNA_HOODED_MOLOTOV, 2);
                addExtraScalingMobs(roster, extraPlayers * 2);
            }
            case 2 -> {
                addTypes(roster, ModEntities.CISTERNA_HOODED_SIGN, 3);
                addTypes(roster, ModEntities.FEMINISTA, 3);
                addTypes(roster, ModEntities.CISTERNA_HOODED_GAS, 2);
                addTypes(roster, ModEntities.CISTERNA_HOODED_MOLOTOV, 2);
                roster.add(ModEntities.CISTERNA_HOODED_BLOATED);
                addExtraScalingMobs(roster, extraPlayers * 2);
            }
            case 3 -> {
                // Los 2 primeros son Buscadora Elite (Sign + Feminista)
                roster.add(ModEntities.CISTERNA_HOODED_SIGN);
                roster.add(ModEntities.FEMINISTA);
                addTypes(roster, ModEntities.CISTERNA_HOODED_SIGN, 3);
                addTypes(roster, ModEntities.FEMINISTA, 2);
                addTypes(roster, ModEntities.CISTERNA_HOODED_GAS, 2);
                addTypes(roster, ModEntities.CISTERNA_HOODED_MOLOTOV, 2);
                roster.add(ModEntities.CISTERNA_HOODED_BLOATED);
                addExtraScalingMobs(roster, extraPlayers * 3);
            }
            default -> {
                // Los 2 primeros son Buscadora Elite (Sign + Feminista); además entra Betito Elite
                roster.add(ModEntities.CISTERNA_HOODED_SIGN);
                roster.add(ModEntities.FEMINISTA);
                addTypes(roster, ModEntities.CISTERNA_HOODED_SIGN, 3);
                addTypes(roster, ModEntities.FEMINISTA, 3);
                addTypes(roster, ModEntities.CISTERNA_HOODED_GAS, 2);
                addTypes(roster, ModEntities.CISTERNA_HOODED_MOLOTOV, 3);
                addTypes(roster, ModEntities.CISTERNA_HOODED_BLOATED, 2);
                addExtraScalingMobs(roster, extraPlayers * 3);
            }
        }
        return roster;
    }

    private static void addTypes(
            List<EntityType<CisternaHoodedEntity>> roster,
            EntityType<CisternaHoodedEntity> type,
            int count
    ) {
        for (int i = 0; i < count; i++) {
            roster.add(type);
        }
    }

    private static void addExtraScalingMobs(List<EntityType<CisternaHoodedEntity>> roster, int extraCount) {
        EntityType<?>[] cycle = {
                ModEntities.CISTERNA_HOODED_SIGN,
                ModEntities.FEMINISTA,
                ModEntities.CISTERNA_HOODED_GAS,
                ModEntities.CISTERNA_HOODED_MOLOTOV
        };
        for (int i = 0; i < extraCount; i++) {
            @SuppressWarnings("unchecked")
            EntityType<CisternaHoodedEntity> type = (EntityType<CisternaHoodedEntity>) cycle[i % cycle.length];
            roster.add(type);
        }
    }

    private static void applyWaveAttributes(
            CisternaHoodedEntity mob,
            double healthBonus,
            double damageBonus,
            double speedBonus,
            double armorBonus
    ) {
        applyWaveModifier(mob, EntityAttributes.MAX_HEALTH, HORDE_HEALTH_MODIFIER_ID, healthBonus, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        mob.setHealth(mob.getMaxHealth());
        applyWaveModifier(mob, EntityAttributes.ATTACK_DAMAGE, HORDE_DAMAGE_MODIFIER_ID, damageBonus, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        applyWaveModifier(mob, EntityAttributes.MOVEMENT_SPEED, HORDE_SPEED_MODIFIER_ID, speedBonus, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        applyWaveModifier(mob, EntityAttributes.ARMOR, HORDE_ARMOR_MODIFIER_ID, armorBonus, EntityAttributeModifier.Operation.ADD_VALUE);
        applyWaveModifier(mob, EntityAttributes.FOLLOW_RANGE, HORDE_FOLLOW_MODIFIER_ID, 24.0D, EntityAttributeModifier.Operation.ADD_VALUE);
    }

    private static void applyWaveModifier(
            MobEntity mob,
            RegistryEntry<EntityAttribute> attribute,
            Identifier modifierId,
            double value,
            EntityAttributeModifier.Operation operation
    ) {
        EntityAttributeInstance instance = mob.getAttributeInstance(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(modifierId);
        if (value > 0.0D) {
            instance.addPersistentModifier(new EntityAttributeModifier(modifierId, value, operation));
        }
    }

    private static List<ServerPlayerEntity> getPreferredSpawnTargets(List<ServerPlayerEntity> zonePlayers) {
        List<ServerPlayerEntity> survivalTargets = new ArrayList<>();
        for (ServerPlayerEntity player : zonePlayers) {
            if (!player.isCreative()) {
                survivalTargets.add(player);
            }
        }
        return !survivalTargets.isEmpty() ? survivalTargets : zonePlayers;
    }

    @Nullable
    private static BlockPos findSafeForestSpawnPosNearPlayer(
            ServerWorld world,
            CisternaStructure.CisternaAnchor anchor,
            ServerPlayerEntity targetPlayer,
            List<ServerPlayerEntity> allPlayers,
            boolean keepSafeDistance
    ) {
        int forestHalf = CisternaPiece.FLAT_BOX_HALF - 4;
        int targetY = MathHelper.clamp(targetPlayer.getBlockY(), anchor.baseY(), anchor.baseY() + 14);
        BlockPos.Mutable candidate = new BlockPos.Mutable();
        double primaryMinDistSq = keepSafeDistance ? (14.0D * 14.0D) : (7.0D * 7.0D);
        double fallbackMinDistSq = keepSafeDistance ? (10.0D * 10.0D) : (4.0D * 4.0D);

        BlockPos hit = searchForestSpawnRing(
                world, anchor, candidate, targetPlayer.getX(), targetY, targetPlayer.getZ(),
                forestHalf, 24, keepSafeDistance ? 15.0D : 9.0D, 14.0D, SURFACE_Y_OFFSETS, allPlayers, primaryMinDistSq, true
        );
        if (hit != null) {
            return hit;
        }

        hit = searchForestSpawnRing(
                world, anchor, candidate, targetPlayer.getX(), anchor.baseY() + 1, targetPlayer.getZ(),
                forestHalf, 20, keepSafeDistance ? 12.0D : 7.0D, 22.0D, SURFACE_Y_OFFSETS, allPlayers, fallbackMinDistSq, false
        );
        if (hit != null) {
            return hit;
        }

        return searchForestSpawnRing(
                world, anchor, candidate, anchor.centerX(), anchor.baseY() + 1, anchor.centerZ(),
                forestHalf, 22, 54.0D, 34.0D, SURFACE_Y_OFFSETS, allPlayers, fallbackMinDistSq, true
        );
    }

    @Nullable
    private static BlockPos searchForestSpawnRing(
            ServerWorld world,
            CisternaStructure.CisternaAnchor anchor,
            BlockPos.Mutable candidate,
            double originX,
            int originY,
            double originZ,
            int forestHalf,
            int attempts,
            double minRadius,
            double radiusSpan,
            int[] yOffsets,
            List<ServerPlayerEntity> allPlayers,
            double minDistSq,
            boolean avoidPitch
    ) {
        int minSurfaceY = anchor.baseY() - 1;
        int maxSurfaceY = anchor.baseY() + 16;
        for (int i = 0; i < attempts; i++) {
            double angle = world.random.nextDouble() * (Math.PI * 2.0D);
            double dist = minRadius + world.random.nextDouble() * radiusSpan;
            int wx = anchor.centerX() + MathHelper.clamp(
                    (int) Math.floor(originX + Math.cos(angle) * dist) - anchor.centerX(),
                    -forestHalf,
                    forestHalf
            );
            int wz = anchor.centerZ() + MathHelper.clamp(
                    (int) Math.floor(originZ + Math.sin(angle) * dist) - anchor.centerZ(),
                    -forestHalf,
                    forestHalf
            );
            if (avoidPitch && isInsidePitchOrStands(anchor, wx, wz)) {
                continue;
            }
            for (int dyOff : yOffsets) {
                int wy = MathHelper.clamp(originY + dyOff, minSurfaceY, maxSurfaceY);
                if (isValidForestSpawnColumn(world, anchor, candidate, wx, wy, wz, allPlayers, minDistSq)) {
                    return candidate.toImmutable();
                }
            }
        }
        return null;
    }

    private static boolean isValidForestSpawnColumn(
            ServerWorld world,
            CisternaStructure.CisternaAnchor anchor,
            BlockPos.Mutable candidate,
            int wx,
            int wy,
            int wz,
            List<ServerPlayerEntity> allPlayers,
            double minDistSq
    ) {
        if (world.getChunkManager().getWorldChunk(wx >> 4, wz >> 4) == null) {
            return false;
        }
        int dx = wx - anchor.centerX();
        int dz = wz - anchor.centerZ();
        if (Math.abs(dx) <= 4 && Math.abs(dz) <= 4) {
            return false;
        }
        candidate.set(wx, wy, wz);
        BlockPos below = candidate.down();
        BlockState belowState = world.getBlockState(below);
        if (!belowState.isSolidBlock(world, below) || belowState.isIn(BlockTags.LEAVES)) {
            return false;
        }
        if (!world.getBlockState(candidate).getCollisionShape(world, candidate).isEmpty()
                || !world.getFluidState(candidate).isEmpty()
                || !world.getBlockState(candidate.up()).getCollisionShape(world, candidate.up()).isEmpty()
                || !world.getFluidState(candidate.up()).isEmpty()) {
            return false;
        }
        for (ServerPlayerEntity p : allPlayers) {
            if (p.squaredDistanceTo(wx + 0.5D, wy, wz + 0.5D) < minDistSq) {
                return false;
            }
        }
        return true;
    }

    @Nullable
    private static ServerPlayerEntity findClosestCombatPlayer(Entity mob, List<ServerPlayerEntity> zonePlayers) {
        ServerPlayerEntity best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (ServerPlayerEntity player : zonePlayers) {
            if (player.isCreative()) {
                continue;
            }
            double distSq = mob.squaredDistanceTo(player);
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                best = player;
            }
        }
        return best;
    }

    private static void announceWaveStart(int wave, List<ServerPlayerEntity> zonePlayers) {
        float pitch = wave == TOTAL_WAVES ? 0.78F : 0.96F;
        for (ServerPlayerEntity player : zonePlayers) {
            player.playSoundToPlayer(SoundEvents.ENTITY_ELDER_GUARDIAN_AMBIENT, SoundCategory.HOSTILE, 0.9F, pitch);
            player.networkHandler.sendPacket(new TitleFadeS2CPacket(8, 50, 12));
            if (wave == 1) {
                player.networkHandler.sendPacket(new TitleS2CPacket(
                        Text.literal("Primera Oleada").formatted(Formatting.AQUA)
                ));
                player.networkHandler.sendPacket(new SubtitleS2CPacket(
                        Text.literal("Oleada 1/" + TOTAL_WAVES + " - Presencias emergen entre la niebla")
                                .formatted(Formatting.GRAY)
                ));
            } else if (wave == TOTAL_WAVES) {
                player.networkHandler.sendPacket(new TitleS2CPacket(
                        Text.literal("Oleada " + TOTAL_WAVES + "/" + TOTAL_WAVES).formatted(Formatting.RED)
                ));
                player.networkHandler.sendPacket(new SubtitleS2CPacket(
                        Text.literal("Oleada " + TOTAL_WAVES + "/" + TOTAL_WAVES + " - Un Betito Elite subió unos kilitos de más.")
                                .formatted(Formatting.GOLD)
                ));
            } else {
                player.networkHandler.sendPacket(new TitleS2CPacket(
                        Text.literal("Oleada " + wave + "/" + TOTAL_WAVES).formatted(Formatting.AQUA)
                ));
                player.networkHandler.sendPacket(new SubtitleS2CPacket(
                        Text.literal("Más madres buscan a sus hijos.")
                                .formatted(Formatting.GRAY)
                ));
            }
        }
    }

    private static void completeEncounter(
            CisternaWorldState state,
            List<ServerPlayerEntity> zonePlayers
    ) {
        state.setForestHordesCompleted(true);
        activeWave = 0;
        waveElapsedTicks = 0;
        intermissionTicks = 0;
        idleNoPlayerTicks = 0;
        waveTotalSpawned = 0;
        activeMobUuids.clear();
        activeMobPositions.clear();
        clearBossBarViewers();

        for (ServerPlayerEntity player : zonePlayers) {
            player.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 70, 20));
            player.networkHandler.sendPacket(new TitleS2CPacket(
                    Text.literal("Bosque con niebla despejado").formatted(Formatting.AQUA)
            ));
            player.networkHandler.sendPacket(new SubtitleS2CPacket(
                    Text.literal("Superaste las " + TOTAL_WAVES + " oleadas del bosque de La Cisterna")
                            .formatted(Formatting.GREEN)
            ));
            player.playSoundToPlayer(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.MASTER, 1.0F, 1.0F);
            player.sendMessage(
                    Text.literal("Has superado las hordas del bosque con niebla en La Cisterna.")
                            .formatted(Formatting.AQUA),
                    false
            );
        }
    }

    private static void clearEncounter(
            ServerWorld world,
            @Nullable CisternaStructure.CisternaAnchor anchor,
            boolean discardMobs
    ) {
        if (discardMobs) {
            for (UUID id : activeMobUuids) {
                Entity e = world.getEntity(id);
                if (e instanceof MobEntity mob && mob.isAlive()) {
                    mob.discard();
                }
            }
            if (anchor != null) {
                discardResidualForestHordeMobs(world, anchor);
            }
        }
        activeWave = 0;
        waveElapsedTicks = 0;
        intermissionTicks = 0;
        idleNoPlayerTicks = 0;
        waveTotalSpawned = 0;
        activeMobUuids.clear();
        activeMobPositions.clear();
        clearBossBarViewers();
    }

    private static void discardResidualForestHordeMobs(
            ServerWorld world,
            CisternaStructure.CisternaAnchor anchor
    ) {
        Box forestBox = new Box(
                anchor.centerX() - CisternaPiece.TOTAL_RADIUS,
                anchor.baseY() - 16.0D,
                anchor.centerZ() - CisternaPiece.TOTAL_RADIUS,
                anchor.centerX() + CisternaPiece.TOTAL_RADIUS,
                anchor.baseY() + 42.0D,
                anchor.centerZ() + CisternaPiece.TOTAL_RADIUS
        );
        for (MobEntity mob : world.getEntitiesByClass(
                MobEntity.class,
                forestBox,
                e -> e.getCommandTags().contains(COMMAND_TAG)
        )) {
            mob.discard();
        }
    }

    private static void updateBossBarViewers(List<ServerPlayerEntity> zonePlayers) {
        Set<ServerPlayerEntity> desired = new HashSet<>(zonePlayers);
        List<ServerPlayerEntity> current = new ArrayList<>(HORDE_BOSS_BAR.getPlayers());
        for (ServerPlayerEntity existing : current) {
            if (!desired.contains(existing)) {
                HORDE_BOSS_BAR.removePlayer(existing);
            }
        }
        for (ServerPlayerEntity viewer : zonePlayers) {
            if (!HORDE_BOSS_BAR.getPlayers().contains(viewer)) {
                HORDE_BOSS_BAR.addPlayer(viewer);
            }
        }
        HORDE_BOSS_BAR.setVisible(!zonePlayers.isEmpty());
    }

    private static void clearBossBarViewers() {
        HORDE_BOSS_BAR.clearPlayers();
        HORDE_BOSS_BAR.setVisible(false);
    }
}
