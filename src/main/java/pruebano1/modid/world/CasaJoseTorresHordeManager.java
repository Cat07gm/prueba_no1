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
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.ActiveBossTracker;
import pruebano1.modid.entity.CasaJoseTorresMobEntity;
import pruebano1.modid.entity.JoseTorresEntity;
import pruebano1.modid.entity.ModEntities;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class CasaJoseTorresHordeManager {

    public static final int TOTAL_WAVES = 4;
    public static final String COMMAND_TAG = "cjt_horde_mob";

    private static final int TICK_INTERVAL = 10;
    private static final int INTERMISSION_TICKS = 100;
    private static final int IDLE_RESET_TICKS = 120;
    private static final double STRAGGLER_RELOCATE_DIST_SQ = 56.0D * 56.0D;

    private static final Identifier HORDE_HEALTH_MODIFIER_ID = Identifier.of(Prueba_no1.MOD_ID, "cjt_horde_health");
    private static final Identifier HORDE_DAMAGE_MODIFIER_ID = Identifier.of(Prueba_no1.MOD_ID, "cjt_horde_damage");
    private static final Identifier HORDE_SPEED_MODIFIER_ID = Identifier.of(Prueba_no1.MOD_ID, "cjt_horde_speed");
    private static final Identifier HORDE_ARMOR_MODIFIER_ID = Identifier.of(Prueba_no1.MOD_ID, "cjt_horde_armor");
    private static final Identifier HORDE_FOLLOW_MODIFIER_ID = Identifier.of(Prueba_no1.MOD_ID, "cjt_horde_follow");

    private static final double[] WAVE_HEALTH_BONUS = {0.10D, 0.25D, 0.42D, 0.65D};
    private static final double[] WAVE_DAMAGE_BONUS = {0.05D, 0.15D, 0.28D, 0.40D};
    private static final double[] WAVE_SPEED_BONUS = {0.04D, 0.08D, 0.12D, 0.16D};
    private static final double[] WAVE_ARMOR_BONUS = {1.0D, 2.0D, 3.0D, 4.0D};

    private static final ServerBossBar HORDE_BOSS_BAR = new ServerBossBar(
            Text.literal("Asalto a la Mansión"),
            BossBar.Color.YELLOW,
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

    private CasaJoseTorresHordeManager() {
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
        if (world.getRegistryKey() != World.OVERWORLD || !(entity instanceof CasaJoseTorresMobEntity mob)) {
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

    /** Reinicia el encuentro de inmediato cuando muere el último jugador elegible en la zona. */
    public static void onPlayerDeath(ServerPlayerEntity deadPlayer) {
        if (deadPlayer == null || !isEncounterActive()) {
            return;
        }
        ServerWorld overworld = deadPlayer.getServer() != null ? deadPlayer.getServer().getOverworld() : null;
        if (overworld == null) {
            return;
        }
        CasaJoseTorresStructure.HouseAnchor anchor = CasaJoseTorresStructure.getOrResolveUniqueAnchor(overworld);
        if (anchor == null) {
            return;
        }
        for (ServerPlayerEntity player : overworld.getPlayers()) {
            if (player == deadPlayer || !isEligiblePlayer(player)) {
                continue;
            }
            if (isInMansionCombatZone(anchor, player.getBlockPos())) {
                return;
            }
        }
        clearEncounter(overworld, anchor, true);
    }

    public static boolean isInsideMansionBuilding(CasaJoseTorresStructure.HouseAnchor anchor, BlockPos pos) {
        int dx = pos.getX() - anchor.centerX();
        int dy = pos.getY() - anchor.baseY();
        int dz = pos.getZ() - anchor.centerZ();
        if (dy < 1 || dy > 21) {
            return false;
        }
        boolean inMainBody = dx >= -43 && dx <= 45 && dz >= -30 && dz <= 24;
        boolean inRightPavilion = dx >= 22 && dx <= 40 && dz >= 24 && dz <= 28;
        return inMainBody || inRightPavilion;
    }

    private static boolean isInMansionCombatZone(CasaJoseTorresStructure.HouseAnchor anchor, BlockPos pos) {
        int dx = pos.getX() - anchor.centerX();
        int dy = pos.getY() - anchor.baseY();
        int dz = pos.getZ() - anchor.centerZ();
        return Math.abs(dx) <= CasaJoseTorresPiece.ESTATE_RADIUS
                && Math.abs(dz) <= CasaJoseTorresPiece.ESTATE_RADIUS
                && dy >= -12 && dy <= 48;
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

        CasaJoseTorresStructure.HouseAnchor anchor = CasaJoseTorresStructure.getOrResolveUniqueAnchor(overworld);
        if (anchor == null) {
            clearEncounter(overworld, null, false);
            return;
        }

        CasaJoseTorresWorldState state = CasaJoseTorresWorldState.get(overworld);
        if (state.areHordesCompleted()) {
            if (activeWave != 0) {
                clearEncounter(overworld, anchor, false);
            }
            return;
        }

        BlockPos mansionCenter = new BlockPos(anchor.centerX(), anchor.baseY() + 1, anchor.centerZ());
        boolean joseBossActive = ActiveBossTracker.hasServerBoss(
                overworld,
                JoseTorresEntity.class,
                mansionCenter,
                240.0D,
                LivingEntity::isAlive
        );
        if (joseBossActive) {
            if (activeWave != 0) {
                clearEncounter(overworld, anchor, false);
            }
            return;
        }

        List<ServerPlayerEntity> insidePlayers = new ArrayList<>();
        List<ServerPlayerEntity> zonePlayers = new ArrayList<>();
        for (ServerPlayerEntity player : overworld.getPlayers()) {
            if (!isEligiblePlayer(player)) {
                continue;
            }
            BlockPos pos = player.getBlockPos();
            if (isInsideMansionBuilding(anchor, pos)) {
                insidePlayers.add(player);
            }
            if (isInMansionCombatZone(anchor, pos)) {
                zonePlayers.add(player);
            }
        }

        if (activeWave == 0) {
            if (!insidePlayers.isEmpty()) {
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
                        "Casa de José Torres — Oleada " + (activeWave + 1) + "/" + TOTAL_WAVES + " en " + secondsLeft + "s"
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
            if (!(entity instanceof CasaJoseTorresMobEntity mob) || !mob.isAlive() || mob.isRemoved()) {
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
                    "Asalto a la Mansión — Oleada " + activeWave + "/" + TOTAL_WAVES + " (" + remaining + " restantes)"
            ).formatted(activeWave == TOTAL_WAVES ? Formatting.RED : Formatting.YELLOW));
            HORDE_BOSS_BAR.setPercent(pct);
            return;
        }

        if (activeWave < TOTAL_WAVES) {
            intermissionTicks = INTERMISSION_TICKS;
            HORDE_BOSS_BAR.setColor(BossBar.Color.YELLOW);
            HORDE_BOSS_BAR.setName(Text.literal(
                    "Oleada " + activeWave + "/" + TOTAL_WAVES + " despejada. Siguiente en 5s..."
            ).formatted(Formatting.GREEN));
            HORDE_BOSS_BAR.setPercent(0.0F);
            for (ServerPlayerEntity player : zonePlayers) {
                player.sendMessage(
                        Text.literal("✔ Oleada " + activeWave + "/" + TOTAL_WAVES + " derrotada. Prepárate para la siguiente...")
                                .formatted(Formatting.GREEN),
                        true
                );
            }
        } else {
            completeEncounter(overworld, state, zonePlayers);
        }
    }

    public static void resetHordes(ServerWorld overworld) {
        CasaJoseTorresStructure.HouseAnchor anchor = CasaJoseTorresStructure.getOrResolveUniqueAnchor(overworld);
        clearEncounter(overworld, anchor, true);
        CasaJoseTorresWorldState.get(overworld).setHordesCompleted(false);
    }

    private static void startWave(
            ServerWorld world,
            CasaJoseTorresStructure.HouseAnchor anchor,
            int wave,
            List<ServerPlayerEntity> zonePlayers
    ) {
        if (wave == 1) {
            discardResidualMansionMobs(world, anchor);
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

        List<EntityType<CasaJoseTorresMobEntity>> roster = buildWaveRoster(wave, extraPlayers);
        int waveIdx = MathHelper.clamp(wave - 1, 0, TOTAL_WAVES - 1);
        double healthBonus = WAVE_HEALTH_BONUS[waveIdx];
        double damageBonus = WAVE_DAMAGE_BONUS[waveIdx];
        double speedBonus = WAVE_SPEED_BONUS[waveIdx];
        double armorBonus = WAVE_ARMOR_BONUS[waveIdx];
        int playerOffset = world.random.nextInt(spawnTargets.size());

        for (int i = 0; i < roster.size(); i++) {
            EntityType<CasaJoseTorresMobEntity> mobType = roster.get(i);
            ServerPlayerEntity assignedPlayer = spawnTargets.get((playerOffset + i) % spawnTargets.size());
            BlockPos spawnPos = findSafeSpawnPosNearPlayer(world, anchor, assignedPlayer, zonePlayers);
            if (spawnPos == null) {
                continue;
            }

            CasaJoseTorresMobEntity mob = mobType.create(world, SpawnReason.REINFORCEMENT);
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

            boolean isEliteCaptain = (wave == 3 && i < 1) || (wave == TOTAL_WAVES && i < 3);
            if (isEliteCaptain) {
                mob.addCommandTag(HordeMobHelper.HORDE_ELITE_TAG);
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 20 * 600, 0, false, true, true));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 600, 0, false, true, true));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 20 * 600, 1, false, true, true));
                Text baseName = mob.getType().getName();
                mob.setCustomName(
                        Text.literal("Seguridad Élite — ")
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
                "Asalto a la Mansión — Oleada " + wave + "/" + TOTAL_WAVES + " (" + waveTotalSpawned + " restantes)"
        ).formatted(wave == TOTAL_WAVES ? Formatting.RED : Formatting.YELLOW));
        HORDE_BOSS_BAR.setPercent(1.0F);

        announceWaveStart(world, anchor, wave, zonePlayers);
    }

    private static List<EntityType<CasaJoseTorresMobEntity>> buildWaveRoster(int wave, int extraPlayers) {
        List<EntityType<CasaJoseTorresMobEntity>> roster = new ArrayList<>();
        switch (wave) {
            case 1 -> {
                roster.add(ModEntities.GUSGRI);
                roster.add(ModEntities.CARLITA);
                roster.add(ModEntities.TIA_KARI);
                roster.add(ModEntities.GRUPO_FIRME);
                roster.add(ModEntities.GUSGRI);
                roster.add(ModEntities.CARLITA);
                roster.add(ModEntities.TIA_KARI);
                roster.add(ModEntities.GRUPO_FIRME);
                addExtraScalingMobs(roster, extraPlayers * 2);
            }
            case 2 -> {
                roster.add(ModEntities.GUSGRI);
                roster.add(ModEntities.CARLITA);
                roster.add(ModEntities.TIA_KARI);
                roster.add(ModEntities.GRUPO_FIRME);
                roster.add(ModEntities.GUSGRI);
                roster.add(ModEntities.CARLITA);
                roster.add(ModEntities.TIA_KARI);
                roster.add(ModEntities.GRUPO_FIRME);
                roster.add(ModEntities.GUSGRI);
                roster.add(ModEntities.CARLITA);
                addExtraScalingMobs(roster, extraPlayers * 3);
            }
            case 3 -> {
                // El primero es Seguridad Élite (Grupo Firme)
                roster.add(ModEntities.GRUPO_FIRME);
                roster.add(ModEntities.TIA_KARI);
                roster.add(ModEntities.CARLITA);
                roster.add(ModEntities.GUSGRI);
                roster.add(ModEntities.GRUPO_FIRME);
                roster.add(ModEntities.TIA_KARI);
                roster.add(ModEntities.CARLITA);
                roster.add(ModEntities.GUSGRI);
                roster.add(ModEntities.GRUPO_FIRME);
                roster.add(ModEntities.TIA_KARI);
                roster.add(ModEntities.CARLITA);
                roster.add(ModEntities.GUSGRI);
                roster.add(ModEntities.GRUPO_FIRME);
                addExtraScalingMobs(roster, extraPlayers * 3);
            }
            default -> {
                // Los 3 primeros son Seguridad Élite (Grupo Firme, Tía Kari y Carlita)
                roster.add(ModEntities.GRUPO_FIRME);
                roster.add(ModEntities.TIA_KARI);
                roster.add(ModEntities.CARLITA);
                roster.add(ModEntities.GUSGRI);
                roster.add(ModEntities.GRUPO_FIRME);
                roster.add(ModEntities.TIA_KARI);
                roster.add(ModEntities.CARLITA);
                roster.add(ModEntities.GUSGRI);
                roster.add(ModEntities.GRUPO_FIRME);
                roster.add(ModEntities.TIA_KARI);
                roster.add(ModEntities.CARLITA);
                roster.add(ModEntities.GUSGRI);
                roster.add(ModEntities.GRUPO_FIRME);
                roster.add(ModEntities.TIA_KARI);
                roster.add(ModEntities.CARLITA);
                roster.add(ModEntities.GUSGRI);
                addExtraScalingMobs(roster, extraPlayers * 4);
            }
        }
        return roster;
    }

    private static void addExtraScalingMobs(List<EntityType<CasaJoseTorresMobEntity>> roster, int extraCount) {
        EntityType<?>[] cycle = {
                ModEntities.GUSGRI,
                ModEntities.CARLITA,
                ModEntities.TIA_KARI,
                ModEntities.GRUPO_FIRME
        };
        for (int i = 0; i < extraCount; i++) {
            @SuppressWarnings("unchecked")
            EntityType<CasaJoseTorresMobEntity> type = (EntityType<CasaJoseTorresMobEntity>) cycle[i % cycle.length];
            roster.add(type);
        }
    }

    private static void applyWaveAttributes(
            CasaJoseTorresMobEntity mob,
            double healthBonus,
            double damageBonus,
            double speedBonus,
            double armorBonus
    ) {
        applyWaveModifier(
                mob,
                EntityAttributes.MAX_HEALTH,
                HORDE_HEALTH_MODIFIER_ID,
                healthBonus,
                EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE
        );
        mob.setHealth(mob.getMaxHealth());
        applyWaveModifier(
                mob,
                EntityAttributes.ATTACK_DAMAGE,
                HORDE_DAMAGE_MODIFIER_ID,
                damageBonus,
                EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE
        );
        applyWaveModifier(
                mob,
                EntityAttributes.MOVEMENT_SPEED,
                HORDE_SPEED_MODIFIER_ID,
                speedBonus,
                EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE
        );
        applyWaveModifier(
                mob,
                EntityAttributes.ARMOR,
                HORDE_ARMOR_MODIFIER_ID,
                armorBonus,
                EntityAttributeModifier.Operation.ADD_VALUE
        );
        applyWaveModifier(
                mob,
                EntityAttributes.FOLLOW_RANGE,
                HORDE_FOLLOW_MODIFIER_ID,
                48.0D,
                EntityAttributeModifier.Operation.ADD_VALUE
        );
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

    private static void applyWaveModifier(
            CasaJoseTorresMobEntity mob,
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

    private static final int[] PRIMARY_Y_OFFSETS = {0, 1, -1, 2, -2, 3, -3, -4};
    private static final int[] WIDE_Y_OFFSETS = {0, 1, -1, 2, -2, 3, -3, 4, -4, -5, -6};
    private static final int[] GROUND_FALLBACK_Y_OFFSETS = {-2, -1, 0, 1, 2};

    @Nullable
    private static BlockPos findSafeSpawnPosNearPlayer(
            ServerWorld world,
            CasaJoseTorresStructure.HouseAnchor anchor,
            ServerPlayerEntity targetPlayer,
            List<ServerPlayerEntity> allPlayers
    ) {
        int estateHalf = CasaJoseTorresPiece.ESTATE_RADIUS - 4;
        int targetY = targetPlayer.getBlockY();
        BlockPos.Mutable candidate = new BlockPos.Mutable();

        BlockPos radialHit = searchRadialSpawnRing(
                world, anchor, candidate, targetPlayer.getX(), targetY, targetPlayer.getZ(),
                estateHalf, 28, 5.5D, 8.5D, PRIMARY_Y_OFFSETS, allPlayers, 16.0D
        );
        if (radialHit != null) {
            return radialHit;
        }

        radialHit = searchRadialSpawnRing(
                world, anchor, candidate, targetPlayer.getX(), targetY, targetPlayer.getZ(),
                estateHalf, 16, 3.5D, 16.5D, WIDE_Y_OFFSETS, allPlayers, 6.25D
        );
        if (radialHit != null) {
            return radialHit;
        }

        radialHit = searchRadialSpawnRing(
                world, anchor, candidate, targetPlayer.getX(), anchor.baseY() + 1, targetPlayer.getZ(),
                estateHalf, 20, 8.0D, 14.0D, GROUND_FALLBACK_Y_OFFSETS, allPlayers, 6.25D
        );
        if (radialHit != null) {
            return radialHit;
        }

        BlockPos targetBlock = targetPlayer.getBlockPos();
        return world.getChunkManager().getWorldChunk(targetBlock.getX() >> 4, targetBlock.getZ() >> 4) != null
                ? targetBlock
                : null;
    }

    @Nullable
    private static BlockPos searchRadialSpawnRing(
            ServerWorld world,
            CasaJoseTorresStructure.HouseAnchor anchor,
            BlockPos.Mutable candidate,
            double originX,
            int originY,
            double originZ,
            int estateHalf,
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
            int wx = anchor.centerX() + MathHelper.clamp(
                    (int) Math.floor(originX + Math.cos(angle) * dist) - anchor.centerX(),
                    -estateHalf,
                    estateHalf
            );
            int wz = anchor.centerZ() + MathHelper.clamp(
                    (int) Math.floor(originZ + Math.sin(angle) * dist) - anchor.centerZ(),
                    -estateHalf,
                    estateHalf
            );
            for (int dyOff : yOffsets) {
                int wy = MathHelper.clamp(originY + dyOff, minWorldY, maxWorldY);
                if (isValidSpawnColumn(world, candidate, wx, wy, wz, allPlayers, minDistSq)) {
                    return candidate.toImmutable();
                }
            }
        }
        return null;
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
        if (world.getChunkManager().getWorldChunk(wx >> 4, wz >> 4) == null) {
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

    private static void announceWaveStart(
            ServerWorld world,
            CasaJoseTorresStructure.HouseAnchor anchor,
            int wave,
            List<ServerPlayerEntity> zonePlayers
    ) {
        float pitch = wave == TOTAL_WAVES ? 0.85F : 1.0F;
        for (ServerPlayerEntity player : zonePlayers) {
            player.playSoundToPlayer(SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, SoundCategory.HOSTILE, 1.0F, pitch);
            player.networkHandler.sendPacket(new TitleFadeS2CPacket(8, 50, 12));
            if (wave == 1) {
                player.networkHandler.sendPacket(new TitleS2CPacket(
                        Text.literal("OLEADA 1/" + TOTAL_WAVES).formatted(Formatting.GOLD, Formatting.BOLD)
                ));
                player.networkHandler.sendPacket(new SubtitleS2CPacket(
                        Text.literal("Oleada 1/" + TOTAL_WAVES + " — Derrota a la seguridad de José Torres")
                                .formatted(Formatting.YELLOW)
                ));
            } else if (wave == TOTAL_WAVES) {
                player.networkHandler.sendPacket(new TitleS2CPacket(
                        Text.literal("OLEADA " + TOTAL_WAVES + "/" + TOTAL_WAVES).formatted(Formatting.RED, Formatting.BOLD)
                ));
                player.networkHandler.sendPacket(new SubtitleS2CPacket(
                        Text.literal("Oleada Final (" + TOTAL_WAVES + "/" + TOTAL_WAVES + ") — Seguridad Élite ha entrado")
                                .formatted(Formatting.GOLD)
                ));
            } else {
                player.networkHandler.sendPacket(new TitleS2CPacket(
                        Text.literal("OLEADA " + wave + "/" + TOTAL_WAVES).formatted(Formatting.YELLOW, Formatting.BOLD)
                ));
                player.networkHandler.sendPacket(new SubtitleS2CPacket(
                        Text.literal("Refuerzos rodeando tu posición")
                                .formatted(Formatting.GRAY)
                ));
            }
        }
    }

    private static void completeEncounter(
            ServerWorld world,
            CasaJoseTorresWorldState state,
            List<ServerPlayerEntity> zonePlayers
    ) {
        state.setHordesCompleted(true);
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
                    Text.literal("MANSIÓN DESPEJADA").formatted(Formatting.GOLD, Formatting.BOLD)
            ));
            player.networkHandler.sendPacket(new SubtitleS2CPacket(
                    Text.literal("Completaste las " + TOTAL_WAVES + " oleadas de La Casa de José Torres")
                            .formatted(Formatting.GREEN)
            ));
            player.playSoundToPlayer(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.MASTER, 1.0F, 1.0F);
            player.sendMessage(
                    Text.literal("★ Has superado todas las hordas de La Casa de José Torres")
                            .formatted(Formatting.GOLD),
                    false
            );
        }
    }

    private static void clearEncounter(
            ServerWorld world,
            @Nullable CasaJoseTorresStructure.HouseAnchor anchor,
            boolean discardMobs
    ) {
        if (discardMobs) {
            for (UUID id : activeMobUuids) {
                Entity e = world.getEntity(id);
                if (e instanceof CasaJoseTorresMobEntity mob && mob.isAlive()) {
                    mob.discard();
                }
            }
            if (anchor != null) {
                Box estateBox = new Box(
                        anchor.centerX() - 180.0D,
                        anchor.baseY() - 16.0D,
                        anchor.centerZ() - 180.0D,
                        anchor.centerX() + 180.0D,
                        anchor.baseY() + 48.0D,
                        anchor.centerZ() + 180.0D
                );
                for (CasaJoseTorresMobEntity mob : world.getEntitiesByClass(
                        CasaJoseTorresMobEntity.class,
                        estateBox,
                        e -> e.getCommandTags().contains(COMMAND_TAG)
                )) {
                    mob.discard();
                }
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

    private static void discardResidualMansionMobs(
            ServerWorld world,
            CasaJoseTorresStructure.HouseAnchor anchor
    ) {
        Box estateBox = new Box(
                anchor.centerX() - 180.0D,
                anchor.baseY() - 16.0D,
                anchor.centerZ() - 180.0D,
                anchor.centerX() + 180.0D,
                anchor.baseY() + 48.0D,
                anchor.centerZ() + 180.0D
        );
        for (CasaJoseTorresMobEntity mob : world.getEntitiesByClass(
                CasaJoseTorresMobEntity.class,
                estateBox,
                LivingEntity::isAlive
        )) {
            if (mob.getCommandTags().contains(COMMAND_TAG) || isInsideMansionBuilding(anchor, mob.getBlockPos())) {
                mob.discard();
            }
        }
    }
}
