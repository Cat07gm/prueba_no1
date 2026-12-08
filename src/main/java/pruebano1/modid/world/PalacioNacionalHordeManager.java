package pruebano1.modid.world;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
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
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.ActiveBossTracker;
import pruebano1.modid.entity.ClaudiaSheinbaumEntity;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.entity.PalacioNacionalMobEntity;
import pruebano1.modid.world.StoryProgressionState.StoryStep;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Gestor de hordas finales de El Palacio Nacional tras derrotar a Claudia Sheinbaum. */
public final class PalacioNacionalHordeManager {

    public static final int TOTAL_WAVES = 4;
    public static final String COMMAND_TAG = "pn_horde_mob";

    private static final int TICK_INTERVAL = 10;
    private static final int INITIAL_DELAY_TICKS = 80;
    private static final int INTERMISSION_TICKS = 100;
    private static final int IDLE_RESET_TICKS = 120;
    private static final double STRAGGLER_RELOCATE_DIST_SQ = 58.0D * 58.0D;

    private static final Identifier HORDE_HEALTH_MODIFIER_ID = Identifier.of(Prueba_no1.MOD_ID, "pn_horde_health");
    private static final Identifier HORDE_DAMAGE_MODIFIER_ID = Identifier.of(Prueba_no1.MOD_ID, "pn_horde_damage");
    private static final Identifier HORDE_SPEED_MODIFIER_ID = Identifier.of(Prueba_no1.MOD_ID, "pn_horde_speed");
    private static final Identifier HORDE_ARMOR_MODIFIER_ID = Identifier.of(Prueba_no1.MOD_ID, "pn_horde_armor");
    private static final Identifier HORDE_FOLLOW_MODIFIER_ID = Identifier.of(Prueba_no1.MOD_ID, "pn_horde_follow");

    private static final double[] WAVE_HEALTH_BONUS = {0.12D, 0.28D, 0.48D, 0.75D};
    private static final double[] WAVE_DAMAGE_BONUS = {0.10D, 0.22D, 0.36D, 0.52D};
    private static final double[] WAVE_SPEED_BONUS = {0.04D, 0.08D, 0.12D, 0.16D};
    private static final double[] WAVE_ARMOR_BONUS = {1.0D, 2.0D, 3.5D, 5.0D};

    private static final ServerBossBar HORDE_BOSS_BAR = new ServerBossBar(
            Text.literal("Asalto al Palacio Nacional"),
            BossBar.Color.RED,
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
    private static int pendingStartDelayTicks = 0;

    private PalacioNacionalHordeManager() {
    }

    public static boolean isEncounterActive() {
        return activeWave > 0 || pendingStartDelayTicks > 0;
    }

    public static void clearServerCaches() {
        tickCounter = 0;
        activeWave = 0;
        waveElapsedTicks = 0;
        intermissionTicks = 0;
        idleNoPlayerTicks = 0;
        waveTotalSpawned = 0;
        pendingStartDelayTicks = 0;
        activeMobUuids.clear();
        activeMobPositions.clear();
        clearBossBarViewers();
    }

    /** Activa las oleadas finales del Palacio Nacional inmediatamente después de vencer a Claudia Sheinbaum. */
    public static void triggerPostClaudiaHordes(ServerWorld overworld) {
        if (overworld == null || overworld.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        PalacioNacionalWorldState state = PalacioNacionalWorldState.get(overworld);
        if (state.arePostClaudiaHordesCompleted()) {
            return;
        }
        PalacioNacionalStructure.PalaceAnchor anchor = PalacioNacionalStructure.getOrResolveUniqueAnchor(overworld);
        if (anchor != null) {
            clearEncounter(overworld, anchor, true);
        } else {
            clearServerCaches();
        }
        state.setPostClaudiaHordesUnlocked(true);
        state.setPostClaudiaHordesCompleted(false);
        pendingStartDelayTicks = INITIAL_DELAY_TICKS;
        idleNoPlayerTicks = 0;
    }

    /** Reinicia el progreso y limpia cualquier mob residual de las oleadas del Palacio Nacional. */
    public static void resetHordes(ServerWorld overworld) {
        if (overworld == null) {
            return;
        }
        PalacioNacionalStructure.PalaceAnchor anchor = PalacioNacionalStructure.getOrResolveUniqueAnchor(overworld);
        clearEncounter(overworld, anchor, true);
        PalacioNacionalWorldState state = PalacioNacionalWorldState.get(overworld);
        state.setPostClaudiaHordesUnlocked(false);
        state.setPostClaudiaHordesCompleted(false);
    }

    /** Descarta mobs huérfanos de oleadas pasadas al recargar chunks si no pertenecen a la oleada activa. */
    public static void onEntityLoaded(Entity entity, ServerWorld world) {
        if (world.getRegistryKey() != World.OVERWORLD || !(entity instanceof PalacioNacionalMobEntity mob)) {
            return;
        }
        if (!mob.getCommandTags().contains(COMMAND_TAG)) {
            return;
        }
        if (activeWave <= 0 || !activeMobUuids.contains(mob.getUuid())) {
            mob.discard();
            return;
        }
        activeMobPositions.put(mob.getUuid(), mob.getBlockPos());
    }

    /** Reinicia las oleadas si muere el último jugador elegible dentro de El Palacio Nacional. */
    public static void onPlayerDeath(ServerPlayerEntity deadPlayer) {
        if (deadPlayer == null || !isEncounterActive()) {
            return;
        }
        ServerWorld overworld = deadPlayer.getServer() != null ? deadPlayer.getServer().getOverworld() : null;
        if (overworld == null) {
            return;
        }
        PalacioNacionalStructure.PalaceAnchor anchor = PalacioNacionalStructure.getOrResolveUniqueAnchor(overworld);
        if (anchor == null) {
            return;
        }
        for (ServerPlayerEntity player : overworld.getPlayers()) {
            if (player == deadPlayer || !isEligiblePlayer(player)) {
                continue;
            }
            if (isInPalacioCombatZone(anchor, player.getBlockPos())) {
                return;
            }
        }
        clearEncounter(overworld, anchor, true);
    }

    public static boolean isInsidePalacioComplex(PalacioNacionalStructure.PalaceAnchor anchor, BlockPos pos) {
        int dx = pos.getX() - anchor.centerX();
        int dy = pos.getY() - anchor.baseY();
        int dz = pos.getZ() - anchor.centerZ();
        if (dy < 0 || dy > 34) {
            return false;
        }
        boolean inWingBuilding = Math.abs(dx) >= 51 && Math.abs(dx) <= 114 && dz >= -154 && dz <= -18;
        boolean inNorthSouthPalaceHall = Math.abs(dx) <= 50 && ((dz >= -154 && dz <= -127) || (dz >= -41 && dz <= -18));
        boolean inPalaceCourtyard = Math.abs(dx) <= 114 && dz >= -154 && dz <= 18;
        return inWingBuilding || inNorthSouthPalaceHall || inPalaceCourtyard;
    }

    private static boolean isInPalacioCombatZone(PalacioNacionalStructure.PalaceAnchor anchor, BlockPos pos) {
        int dx = pos.getX() - anchor.centerX();
        int dy = pos.getY() - anchor.baseY();
        int dz = pos.getZ() - anchor.centerZ();
        return Math.abs(dx) <= PalacioNacionalPiece.ESTATE_RADIUS
                && Math.abs(dz) <= PalacioNacionalPiece.ESTATE_RADIUS
                && dy >= -14 && dy <= 52;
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
        if (overworld.getPlayers().isEmpty() && !isEncounterActive()) {
            return;
        }

        PalacioNacionalStructure.PalaceAnchor anchor = PalacioNacionalStructure.getOrResolveUniqueAnchor(overworld);
        if (anchor == null) {
            clearEncounter(overworld, null, false);
            return;
        }

        if (overworld.getDifficulty() == Difficulty.PEACEFUL) {
            if (isEncounterActive()) {
                clearEncounter(overworld, anchor, true);
            }
            return;
        }

        PalacioNacionalWorldState state = PalacioNacionalWorldState.get(overworld);
        if (!state.isPostClaudiaHordesUnlocked() || state.arePostClaudiaHordesCompleted()) {
            if (isEncounterActive()) {
                clearEncounter(overworld, anchor, false);
            }
            return;
        }

        BlockPos palaceCenter = new BlockPos(anchor.centerX(), anchor.baseY() + 2, anchor.centerZ() - 84);
        boolean claudiaAlive = ActiveBossTracker.hasServerBoss(
                overworld,
                ClaudiaSheinbaumEntity.class,
                palaceCenter,
                240.0D,
                LivingEntity::isAlive
        );
        if (claudiaAlive) {
            if (isEncounterActive()) {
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
            if (isInsidePalacioComplex(anchor, pos)) {
                triggerPlayers.add(player);
            }
            if (isInPalacioCombatZone(anchor, pos)) {
                zonePlayers.add(player);
            }
        }

        if (pendingStartDelayTicks > 0 && activeWave == 0) {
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
            pendingStartDelayTicks = Math.max(0, pendingStartDelayTicks - TICK_INTERVAL);
            updateBossBarViewers(zonePlayers);
            if (pendingStartDelayTicks > 0) {
                int secondsLeft = Math.max(1, (pendingStartDelayTicks + 19) / 20);
                HORDE_BOSS_BAR.setColor(BossBar.Color.YELLOW);
                HORDE_BOSS_BAR.setName(Text.literal(
                        "Palacio Nacional — Refuerzos en " + secondsLeft + "s"
                ).formatted(Formatting.GOLD));
                HORDE_BOSS_BAR.setPercent(1.0F - (float) pendingStartDelayTicks / INITIAL_DELAY_TICKS);
                return;
            }
            startWave(overworld, anchor, 1, zonePlayers);
            return;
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
                        "Palacio Nacional — Oleada " + (activeWave + 1) + "/" + TOTAL_WAVES + " en " + secondsLeft + "s"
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
            if (!(entity instanceof PalacioNacionalMobEntity mob) || !mob.isAlive() || mob.isRemoved()) {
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
                BlockPos relocPos = findSafeSpawnPosNearPlayer(overworld, anchor, relocTarget, zonePlayers);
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
                            8,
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
            HORDE_BOSS_BAR.setColor(activeWave == TOTAL_WAVES ? BossBar.Color.RED : BossBar.Color.PURPLE);
            HORDE_BOSS_BAR.setName(Text.literal(
                    "Asalto al Palacio Nacional — Oleada " + activeWave + "/" + TOTAL_WAVES + " (" + remaining + " restantes)"
            ).formatted(activeWave == TOTAL_WAVES ? Formatting.RED : Formatting.YELLOW));
            HORDE_BOSS_BAR.setPercent(pct);
            return;
        }

        if (activeWave < TOTAL_WAVES) {
            intermissionTicks = INTERMISSION_TICKS;
            HORDE_BOSS_BAR.setColor(BossBar.Color.YELLOW);
            HORDE_BOSS_BAR.setName(Text.literal(
                    "Oleada " + activeWave + " superada. Siguiente en 5s"
            ).formatted(Formatting.GREEN));
            HORDE_BOSS_BAR.setPercent(0.0F);
            for (ServerPlayerEntity player : zonePlayers) {
                player.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.85F, 1.15F);
                player.sendMessage(
                        Text.literal("✔ Oleada " + activeWave + "/" + TOTAL_WAVES + " de El Palacio Nacional superada.")
                                .formatted(Formatting.GREEN),
                        true
                );
            }
        } else {
            completeEncounter(overworld, anchor, state, zonePlayers);
        }
    }

    private static void startWave(
            ServerWorld world,
            PalacioNacionalStructure.PalaceAnchor anchor,
            int wave,
            List<ServerPlayerEntity> zonePlayers
    ) {
        if (wave == 1) {
            discardResidualPalacioMobs(world, anchor);
        }
        activeWave = wave;
        waveElapsedTicks = 0;
        pendingStartDelayTicks = 0;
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

        List<EntityType<PalacioNacionalMobEntity>> roster = buildWaveRoster(wave, extraPlayers);
        int waveIdx = MathHelper.clamp(wave - 1, 0, TOTAL_WAVES - 1);
        double healthBonus = WAVE_HEALTH_BONUS[waveIdx];
        double damageBonus = WAVE_DAMAGE_BONUS[waveIdx];
        double speedBonus = WAVE_SPEED_BONUS[waveIdx];
        double armorBonus = WAVE_ARMOR_BONUS[waveIdx];
        int playerOffset = world.random.nextInt(spawnTargets.size());

        for (int i = 0; i < roster.size(); i++) {
            EntityType<PalacioNacionalMobEntity> mobType = roster.get(i);
            ServerPlayerEntity assignedPlayer = spawnTargets.get((playerOffset + i) % spawnTargets.size());
            BlockPos spawnPos = findSafeSpawnPosNearPlayer(world, anchor, assignedPlayer, zonePlayers);
            if (spawnPos == null) {
                continue;
            }

            PalacioNacionalMobEntity mob = mobType.create(world, SpawnReason.REINFORCEMENT);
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

            applyWaveAttributes(mob, healthBonus, damageBonus, speedBonus, armorBonus);

            boolean isEliteCaptain = (wave == 3 && i < 2) || (wave == TOTAL_WAVES && i < 3);
            if (isEliteCaptain) {
                mob.addCommandTag(HordeMobHelper.HORDE_ELITE_TAG);
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 20 * 600, 0, false, true, true));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 600, 0, false, true, true));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 20 * 600, 1, false, true, true));
                Text baseName = mob.getType().getName();
                mob.setCustomName(
                        Text.literal("Escolta Presidencial — ")
                                .formatted(Formatting.GOLD)
                                .append(baseName.copy().formatted(Formatting.YELLOW))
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
                        isEliteCaptain ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.CLOUD,
                        mob.getX(),
                        mob.getY() + 1.0D,
                        mob.getZ(),
                        isEliteCaptain ? 14 : 8,
                        0.35D,
                        0.5D,
                        0.35D,
                        0.03D
                );
            }
        }

        waveTotalSpawned = activeMobUuids.size();
        HORDE_BOSS_BAR.setVisible(true);
        HORDE_BOSS_BAR.setColor(wave == TOTAL_WAVES ? BossBar.Color.RED : BossBar.Color.PURPLE);
        HORDE_BOSS_BAR.setName(Text.literal(
                "Asalto al Palacio Nacional — Oleada " + wave + "/" + TOTAL_WAVES + " (" + waveTotalSpawned + " restantes)"
        ).formatted(wave == TOTAL_WAVES ? Formatting.RED : Formatting.YELLOW));
        HORDE_BOSS_BAR.setPercent(1.0F);

        announceWaveStart(wave, zonePlayers);
    }

    private static List<EntityType<PalacioNacionalMobEntity>> buildWaveRoster(int wave, int extraPlayers) {
        List<EntityType<PalacioNacionalMobEntity>> roster = new ArrayList<>();
        switch (wave) {
            case 1 -> {
                addTypes(roster, ModEntities.PALACIO_ABANDERADO, 4 + extraPlayers);
                addTypes(roster, ModEntities.PALACIO_SERVIDOR_NACION, 3 + extraPlayers);
                addTypes(roster, ModEntities.PALACIO_VOCERO_MANANERA, 2);
                addTypes(roster, ModEntities.PALACIO_GRANADERO, 2);
            }
            case 2 -> {
                addTypes(roster, ModEntities.PALACIO_ABANDERADO, 4 + extraPlayers);
                addTypes(roster, ModEntities.PALACIO_SERVIDOR_NACION, 4 + extraPlayers);
                addTypes(roster, ModEntities.PALACIO_VOCERO_MANANERA, 3 + extraPlayers / 2);
                addTypes(roster, ModEntities.PALACIO_GRANADERO, 3 + extraPlayers / 2);
            }
            case 3 -> {
                addTypes(roster, ModEntities.PALACIO_GRANADERO, 5 + extraPlayers);
                addTypes(roster, ModEntities.PALACIO_ABANDERADO, 5 + extraPlayers);
                addTypes(roster, ModEntities.PALACIO_VOCERO_MANANERA, 4 + extraPlayers / 2);
                addTypes(roster, ModEntities.PALACIO_SERVIDOR_NACION, 4 + extraPlayers / 2);
            }
            default -> {
                addTypes(roster, ModEntities.PALACIO_GRANADERO, 7 + extraPlayers);
                addTypes(roster, ModEntities.PALACIO_ABANDERADO, 6 + extraPlayers);
                addTypes(roster, ModEntities.PALACIO_VOCERO_MANANERA, 5 + extraPlayers / 2);
                addTypes(roster, ModEntities.PALACIO_SERVIDOR_NACION, 4 + extraPlayers);
            }
        }
        return roster;
    }

    private static void addTypes(
            List<EntityType<PalacioNacionalMobEntity>> roster,
            EntityType<PalacioNacionalMobEntity> type,
            int count
    ) {
        for (int i = 0; i < count; i++) {
            roster.add(type);
        }
    }

    private static void applyWaveAttributes(
            PalacioNacionalMobEntity mob,
            double healthBonus,
            double damageBonus,
            double speedBonus,
            double armorBonus
    ) {
        addTransientModifier(mob, EntityAttributes.MAX_HEALTH, HORDE_HEALTH_MODIFIER_ID, healthBonus, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        addTransientModifier(mob, EntityAttributes.ATTACK_DAMAGE, HORDE_DAMAGE_MODIFIER_ID, damageBonus, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        addTransientModifier(mob, EntityAttributes.MOVEMENT_SPEED, HORDE_SPEED_MODIFIER_ID, speedBonus, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        addTransientModifier(mob, EntityAttributes.ARMOR, HORDE_ARMOR_MODIFIER_ID, armorBonus, EntityAttributeModifier.Operation.ADD_VALUE);
        addTransientModifier(mob, EntityAttributes.FOLLOW_RANGE, HORDE_FOLLOW_MODIFIER_ID, 20.0D, EntityAttributeModifier.Operation.ADD_VALUE);
        mob.setHealth(mob.getMaxHealth());
    }

    private static void addTransientModifier(
            LivingEntity entity,
            RegistryEntry<EntityAttribute> attribute,
            Identifier id,
            double value,
            EntityAttributeModifier.Operation operation
    ) {
        EntityAttributeInstance instance = entity.getAttributeInstance(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(id);
        instance.addTemporaryModifier(new EntityAttributeModifier(id, value, operation));
    }

    private static List<ServerPlayerEntity> getPreferredSpawnTargets(List<ServerPlayerEntity> zonePlayers) {
        List<ServerPlayerEntity> nonCreative = new ArrayList<>();
        for (ServerPlayerEntity player : zonePlayers) {
            if (!player.isCreative()) {
                nonCreative.add(player);
            }
        }
        return nonCreative.isEmpty() ? zonePlayers : nonCreative;
    }

    @Nullable
    private static BlockPos findSafeSpawnPosNearPlayer(
            ServerWorld world,
            PalacioNacionalStructure.PalaceAnchor anchor,
            ServerPlayerEntity target,
            List<ServerPlayerEntity> allPlayers
    ) {
        BlockPos origin = target.getBlockPos();
        BlockPos.Mutable candidate = new BlockPos.Mutable();
        int[] yOffsets = {0, 1, -1, 2, -2, 3, -3, -4};

        BlockPos nearFound = searchSpawnRing(world, anchor, candidate, origin.getX(), origin.getY(), origin.getZ(), 26, 7.0D, 11.0D, yOffsets, allPlayers, 5.5D * 5.5D);
        if (nearFound != null) {
            return nearFound;
        }
        nearFound = searchSpawnRing(world, anchor, candidate, origin.getX(), origin.getY(), origin.getZ(), 22, 4.0D, 9.0D, yOffsets, allPlayers, 3.0D * 3.0D);
        if (nearFound != null) {
            return nearFound;
        }
        BlockPos arena = anchor.finalBossArenaSpawnPos();
        return searchSpawnRing(world, anchor, candidate, arena.getX(), arena.getY(), arena.getZ(), 24, 4.0D, 14.0D, yOffsets, allPlayers, 3.0D * 3.0D);
    }

    @Nullable
    private static BlockPos searchSpawnRing(
            ServerWorld world,
            PalacioNacionalStructure.PalaceAnchor anchor,
            BlockPos.Mutable candidate,
            double originX,
            int originY,
            double originZ,
            int attempts,
            double minRadius,
            double radiusSpan,
            int[] yOffsets,
            List<ServerPlayerEntity> allPlayers,
            double minDistSq
    ) {
        int minWorldY = world.getBottomY() + 2;
        int maxWorldY = world.getTopYInclusive() - 2;
        for (int i = 0; i < attempts; i++) {
            double angle = world.random.nextDouble() * (Math.PI * 2.0D);
            double dist = minRadius + world.random.nextDouble() * radiusSpan;
            int wx = MathHelper.floor(originX + Math.cos(angle) * dist);
            int wz = MathHelper.floor(originZ + Math.sin(angle) * dist);
            if (!isWithinPalaceSpawningBounds(anchor, wx, wz)) {
                continue;
            }
            for (int dyOff : yOffsets) {
                int wy = MathHelper.clamp(originY + dyOff, minWorldY, maxWorldY);
                if (wy < anchor.baseY() || wy > anchor.baseY() + 20) {
                    continue;
                }
                if (isValidSpawnColumn(world, candidate, wx, wy, wz, allPlayers, minDistSq)) {
                    return candidate.toImmutable();
                }
            }
        }
        return null;
    }

    private static boolean isWithinPalaceSpawningBounds(PalacioNacionalStructure.PalaceAnchor anchor, int wx, int wz) {
        int dx = Math.abs(wx - anchor.centerX());
        int dz = Math.abs(wz - anchor.centerZ());
        return dx <= PalacioNacionalPiece.ESTATE_RADIUS - 8 && dz <= PalacioNacionalPiece.ESTATE_RADIUS - 8;
    }

    private static boolean isValidSpawnColumn(
            ServerWorld world,
            BlockPos.Mutable candidate,
            int wx,
            int wy,
            int wz,
            List<ServerPlayerEntity> allPlayers,
            double minDistSq
    ) {
        if (!world.isChunkLoaded(wx >> 4, wz >> 4)) {
            return false;
        }
        candidate.set(wx, wy, wz);
        BlockPos below = candidate.down();
        BlockState belowState = world.getBlockState(below);
        if (!belowState.isSolidBlock(world, below)
                || belowState.isIn(BlockTags.LEAVES)
                || belowState.isOf(Blocks.MAGMA_BLOCK)) {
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
        float pitch = wave == TOTAL_WAVES ? 0.85F : 1.0F;
        for (ServerPlayerEntity player : zonePlayers) {
            player.playSoundToPlayer(SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, SoundCategory.HOSTILE, 0.9F, pitch);
            player.networkHandler.sendPacket(new TitleFadeS2CPacket(8, 50, 12));
            player.networkHandler.sendPacket(new TitleS2CPacket(
                    Text.literal("OLEADA " + wave + " DE " + TOTAL_WAVES)
                            .formatted(wave == TOTAL_WAVES ? Formatting.RED : Formatting.GOLD, Formatting.BOLD)
            ));
            player.networkHandler.sendPacket(new SubtitleS2CPacket(
                    Text.literal(wave == TOTAL_WAVES
                                    ? "Última resistencia de El Palacio Nacional"
                                    : "Granaderos y fuerzas del Palacio avanzan contra ti")
                            .formatted(Formatting.YELLOW)
            ));
        }
    }

    private static void completeEncounter(
            ServerWorld world,
            PalacioNacionalStructure.PalaceAnchor anchor,
            PalacioNacionalWorldState state,
            List<ServerPlayerEntity> zonePlayers
    ) {
        state.setPostClaudiaHordesCompleted(true);
        activeWave = 0;
        waveElapsedTicks = 0;
        pendingStartDelayTicks = 0;
        intermissionTicks = 0;
        idleNoPlayerTicks = 0;
        waveTotalSpawned = 0;
        activeMobUuids.clear();
        activeMobPositions.clear();
        clearBossBarViewers();

        StoryProgressionState story = StoryProgressionState.get(world.getServer());
        if (story != null) {
            story.advancePast(StoryStep.DEFEAT_PALACIO_NACIONAL);
            StoryProgressionState.broadcastToAll(world.getServer());
        }
        DungeonProgressionState.recordBossDefeated(world, DungeonProgressionState.DungeonStage.PALACIO_NACIONAL);
        StoryNpcManager.spawnAmloAllyAfterClaudia(world, Vec3d.ofBottomCenter(anchor.finalBossArenaSpawnPos()));

        for (ServerPlayerEntity player : zonePlayers) {
            player.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 70, 20));
            player.networkHandler.sendPacket(new TitleS2CPacket(
                    Text.literal("PALACIO NACIONAL DESPEJADO").formatted(Formatting.GOLD, Formatting.BOLD)
            ));
            player.networkHandler.sendPacket(new SubtitleS2CPacket(
                    Text.literal("Completaste las " + TOTAL_WAVES + " oleadas finales")
                            .formatted(Formatting.GREEN)
            ));
            player.playSoundToPlayer(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.MASTER, 1.0F, 1.0F);
            player.sendMessage(
                    Text.literal("★ Has superado todas las hordas de El Palacio Nacional")
                            .formatted(Formatting.GOLD),
                    false
            );
        }
    }

    private static void clearEncounter(
            ServerWorld world,
            @Nullable PalacioNacionalStructure.PalaceAnchor anchor,
            boolean discardMobs
    ) {
        if (discardMobs) {
            for (UUID id : activeMobUuids) {
                Entity e = world.getEntity(id);
                if (e instanceof PalacioNacionalMobEntity mob && mob.isAlive()) {
                    mob.discard();
                }
            }
            if (anchor != null) {
                discardResidualPalacioMobs(world, anchor);
            }
        }
        activeWave = 0;
        waveElapsedTicks = 0;
        pendingStartDelayTicks = 0;
        intermissionTicks = 0;
        idleNoPlayerTicks = 0;
        waveTotalSpawned = 0;
        activeMobUuids.clear();
        activeMobPositions.clear();
        clearBossBarViewers();
    }

    private static void discardResidualPalacioMobs(
            ServerWorld world,
            PalacioNacionalStructure.PalaceAnchor anchor
    ) {
        Box estateBox = new Box(
                anchor.centerX() - PalacioNacionalPiece.ESTATE_RADIUS - 16.0D,
                anchor.baseY() - 16.0D,
                anchor.centerZ() - PalacioNacionalPiece.ESTATE_RADIUS - 16.0D,
                anchor.centerX() + PalacioNacionalPiece.ESTATE_RADIUS + 16.0D,
                anchor.baseY() + 54.0D,
                anchor.centerZ() + PalacioNacionalPiece.ESTATE_RADIUS + 16.0D
        );
        for (PalacioNacionalMobEntity mob : world.getEntitiesByClass(
                PalacioNacionalMobEntity.class,
                estateBox,
                LivingEntity::isAlive
        )) {
            if (mob.getCommandTags().contains(COMMAND_TAG) || isInsidePalacioComplex(anchor, mob.getBlockPos())) {
                mob.discard();
            }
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
