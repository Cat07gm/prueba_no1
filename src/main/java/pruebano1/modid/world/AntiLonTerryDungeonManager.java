package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModConfig;
import pruebano1.modid.ModSounds;
import pruebano1.modid.block.AntiForceFieldBlock;
import pruebano1.modid.compat.WaystonesIntegration;
import pruebano1.modid.entity.AntiLonTerryEntity;
import pruebano1.modid.entity.AmloAllyEntity;
import pruebano1.modid.entity.ChapitoEntity;
import pruebano1.modid.entity.CharlieKirkAllyEntity;
import pruebano1.modid.entity.CharlieKirkEntity;
import pruebano1.modid.entity.ChurrumaisEntity;
import pruebano1.modid.entity.ClaudiaSheinbaumEntity;
import pruebano1.modid.entity.DamaDelAbismoEntity;
import pruebano1.modid.entity.DonaldTrumpEntity;
import pruebano1.modid.entity.JefriPensteinEntity;
import pruebano1.modid.entity.JoseTorresEntity;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.entity.RoqueEntity;
import pruebano1.modid.entity.TonyFase3Entity;
import pruebano1.modid.entity.ValiiUwuEntity;
import pruebano1.modid.entity.WhiteHousePrisonerEntity;
import pruebano1.modid.entity.ZioxEntity;
import pruebano1.modid.network.AntiArenaStatePayload;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AntiLonTerryDungeonManager {

    public static final String ANTI_SUMMON_TAG = "anti_boss_summon";

    private static final Set<UUID> PLAYERS_IN_DUNGEON_AREA = ConcurrentHashMap.newKeySet();
    private static final java.util.Map<UUID, Long> ZONA_ANTI_WAIT_WARN_UNTIL = new ConcurrentHashMap<>();
    private static final DustParticleEffect GOLD_BARRIER_DUST = new DustParticleEffect(0xFFD666, 1.35F);

    private static volatile boolean clientPresent = false;
    private static volatile int clientCenterX = 0;
    private static volatile int clientCenterZ = 0;
    private static volatile boolean arenaChunksForced = false;
    private static int cloneWaveElapsedTicks = 0;

    private AntiLonTerryDungeonManager() {
    }

    public static void setClientBounds(boolean present, int centerX, int centerZ) {
        clientPresent = present;
        clientCenterX = centerX;
        clientCenterZ = centerZ;
    }

    public static void clearClientBounds() {
        clientPresent = false;
    }

    public static void clearServerCaches() {
        PLAYERS_IN_DUNGEON_AREA.clear();
        ZONA_ANTI_WAIT_WARN_UNTIL.clear();
        arenaChunksForced = false;
        cloneWaveElapsedTicks = 0;
        outsidePunishActive = false;
        outsidePunishTicks = 0;
        AntiLonTerryDungeonStructure.clearCaches();
        AntiLonTerryDungeonWorldState.clearCache();
    }

    public static void onPlayerDisconnect(UUID playerId) {
        PLAYERS_IN_DUNGEON_AREA.remove(playerId);
        ZONA_ANTI_WAIT_WARN_UNTIL.remove(playerId);
    }

    public static boolean isProtectedBlock(@Nullable World world, @Nullable BlockPos pos) {
        if (world == null || pos == null || world.getRegistryKey() != World.END) {
            return false;
        }
        if (world.isClient()) {
            return clientPresent
                    && pos.getY() >= 0 && pos.getY() <= 145
                    && Math.abs(pos.getX() - clientCenterX) <= 235
                    && Math.abs(pos.getZ() - clientCenterZ) <= 235;
        }
        if (world instanceof ServerWorld sw) {
            return AntiLonTerryDungeonStructure.isPosInDungeonBounds(sw, pos);
        }
        return false;
    }

    public static boolean shouldCollideWithBarrier(@Nullable PlayerEntity player) {
        if (player == null || player.isSpectator() || player.getWorld().isClient()) {
            return false;
        }
        if (player.getWorld().getRegistryKey() != World.END || player.getServer() == null) {
            return false;
        }
        AntiLonTerryDungeonWorldState state = AntiLonTerryDungeonWorldState.get(player.getServer());
        if (!state.isInitialized() || !state.isBarrierActive()) {
            return false;
        }
        if (state.isPlayerTrapped(player.getUuid())) {
            return true;
        }
        AntiLonTerryDungeonStructure.AntiArenaAnchor anchor = AntiLonTerryDungeonStructure.getOrResolveUniqueAnchor(
                (ServerWorld) player.getWorld()
        );
        return anchor != null && AntiLonTerryDungeonStructure.isPosOnEsplanade(
                anchor, player.getX(), player.getY(), player.getZ()
        );
    }

    public static boolean shouldCancelTeleportItem(ServerPlayerEntity player, ItemStack stack) {
        if (player == null || player.isCreative() || player.isSpectator() || player.getServer() == null) {
            return false;
        }
        if (!stack.isOf(Items.CHORUS_FRUIT) && !stack.isOf(Items.ENDER_PEARL)) {
            return false;
        }
        AntiLonTerryDungeonWorldState state = AntiLonTerryDungeonWorldState.get(player.getServer());
        if (state.isBarrierActive() && state.isPlayerTrapped(player.getUuid())) {
            player.sendMessage(
                    Text.literal("El campo de fuerza dimensional bloquea cualquier teletransportación.").formatted(Formatting.GOLD),
                    true
            );
            return true;
        }
        return false;
    }

    public static boolean isAntiTeam(@Nullable Entity entity) {
        if (entity == null) {
            return false;
        }
        if (entity instanceof AntiLonTerryEntity) {
            return true;
        }
        if (entity instanceof JefriPensteinEntity j && j.isAntiClone()) {
            return true;
        }
        if (entity instanceof JoseTorresEntity jo && jo.isAntiClone()) {
            return true;
        }
        if (entity instanceof CharlieKirkEntity c && c.isAntiClone()) {
            return true;
        }
        if (entity instanceof DonaldTrumpEntity d && d.isAntiClone()) {
            return true;
        }
        if (entity instanceof pruebano1.modid.entity.DamaDelAbismoEntity da && da.isAntiClone()) {
            return true;
        }
        return entity instanceof ClaudiaSheinbaumEntity cl && cl.isAntiClone();
    }

    public static boolean isAntiClone(@Nullable Entity entity) {
        return entity != null && !(entity instanceof AntiLonTerryEntity) && isAntiTeam(entity);
    }

    public static boolean isInBossPhase1Stage(ServerWorld world) {
        return AntiLonTerryDungeonWorldState.get(world).getEncounterStage() == AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE1;
    }

    public static boolean isInBossPhase2Stage(ServerWorld world) {
        return AntiLonTerryDungeonWorldState.get(world).getEncounterStage() == AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE2;
    }

    /** Durante las oleadas de clones y los descansos, Anti Lon Terry debe permanecer ausente. */
    public static boolean shouldBossStayAbsent(ServerWorld world) {
        return isAbsentStage(AntiLonTerryDungeonWorldState.get(world).getEncounterStage());
    }

    private static boolean isAbsentStage(int stage) {
        return stage == AntiLonTerryDungeonWorldState.STAGE_WAVE1_CLONES
                || stage == AntiLonTerryDungeonWorldState.STAGE_REST1
                || stage == AntiLonTerryDungeonWorldState.STAGE_WAVE2_CLONES
                || stage == AntiLonTerryDungeonWorldState.STAGE_REST2;
    }

    /** Mantiene al jefe suspendido (invisible, sin barra ni ataques) mientras dure su ausencia. */
    private static void enforceBossAbsence(ServerWorld endWorld, AntiLonTerryDungeonStructure.AntiArenaAnchor anchor) {
        net.minecraft.util.math.Box box = createArenaCheckBox(anchor, 85.0D);
        for (AntiLonTerryEntity boss : endWorld.getEntitiesByClass(AntiLonTerryEntity.class, box, Entity::isAlive)) {
            if (!boss.isDungeonSuspended() && !boss.isInAnyCinematic()) {
                boss.suspendForDungeonWave(endWorld);
            }
        }
    }

    public static AntiArenaStatePayload buildStatePayload(MinecraftServer server) {
        if (server == null) {
            return AntiArenaStatePayload.empty();
        }
        ServerWorld endWorld = server.getWorld(World.END);
        AntiLonTerryDungeonWorldState state = AntiLonTerryDungeonWorldState.get(server);
        AntiLonTerryDungeonStructure.AntiArenaAnchor anchor = null;
        if (endWorld != null) {
            anchor = AntiLonTerryDungeonStructure.getOrResolveUniqueAnchor(endWorld);
        } else if (state.isInitialized()) {
            anchor = new AntiLonTerryDungeonStructure.AntiArenaAnchor(
                    state.getStartChunkX(), state.getBaseY(), state.getStartChunkZ(),
                    state.getIslandX(), state.getIslandY(), state.getIslandZ(), state.needsArtificialIsland()
            );
        }
        if (anchor == null) {
            return AntiArenaStatePayload.empty();
        }
        return new AntiArenaStatePayload(
                true,
                anchor.centerX(),
                anchor.baseY(),
                anchor.centerZ(),
                AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN,
                AntiLonTerryDungeonPiece.BARRIER_HEIGHT,
                state.isBarrierActive(),
                state.getEncounterStage(),
                state.getRestTicksRemaining(),
                state.getTrappedPlayersSnapshot()
        );
    }

    public static void syncToPlayer(ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) {
            return;
        }
        ServerPlayNetworking.send(player, buildStatePayload(player.getServer()));
    }

    public static void broadcastState(MinecraftServer server) {
        if (server == null) {
            return;
        }
        AntiArenaStatePayload payload = buildStatePayload(server);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, payload);
        }
    }

    public static void tickServer(MinecraftServer server) {
        if (server == null) {
            return;
        }
        ServerWorld endWorld = server.getWorld(World.END);
        if (endWorld == null) {
            return;
        }

        List<ServerPlayerEntity> endPlayers = endWorld.getPlayers();
        AntiLonTerryDungeonWorldState state = AntiLonTerryDungeonWorldState.get(server);
        int stage = state.getEncounterStage();
        boolean restStage = stage == AntiLonTerryDungeonWorldState.STAGE_REST1
                || stage == AntiLonTerryDungeonWorldState.STAGE_REST2;
        if (endPlayers.isEmpty() && !state.isBarrierActive() && !restStage && stage != AntiLonTerryDungeonWorldState.STAGE_INTRO) {
            return;
        }

        AntiLonTerryDungeonStructure.AntiArenaAnchor anchor = AntiLonTerryDungeonStructure.getOrResolveUniqueAnchor(endWorld);
        if (anchor == null) {
            return;
        }

        boolean encounterActive = !state.isBossDefeated()
                && stage != AntiLonTerryDungeonWorldState.STAGE_IDLE
                && stage != AntiLonTerryDungeonWorldState.STAGE_DEFEATED;
        setArenaChunksForced(endWorld, anchor, encounterActive);

        boolean stateChanged = false;
        boolean runEndChunkMaintenance = (server.getTicks() % 20 == 0);
        int upgradedThisTick = 0;

        for (ServerPlayerEntity player : endPlayers) {
            UUID pid = player.getUuid();
            double dx = player.getX() - (anchor.centerX() + 0.5D);
            double dz = player.getZ() - (anchor.centerZ() + 0.5D);
            double distSq = dx * dx + dz * dz;

            if (runEndChunkMaintenance && distSq <= 265.0D * 265.0D && upgradedThisTick < 3) {
                upgradedThisTick += upgradeNearbyChunks(
                        endWorld, anchor, state, player.getChunkPos().x, player.getChunkPos().z, 3 - upgradedThisTick
                );
            }
            if (runEndChunkMaintenance) {
                ensureBridgeWaystone(endWorld, anchor);
            }

            if (distSq <= 198.0D * 198.0D) {
                if (PLAYERS_IN_DUNGEON_AREA.add(pid)) {
                    player.networkHandler.sendPacket(new TitleFadeS2CPacket(15, 70, 20));
                    player.networkHandler.sendPacket(
                            new TitleS2CPacket(Text.literal("Zona Anti").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD))
                    );
                    player.networkHandler.sendPacket(
                            new SubtitleS2CPacket(Text.literal("Arena de Anti Lon Terry").formatted(Formatting.GOLD))
                    );
                    DungeonProgressionState.checkAndWarnOnDungeonEntry(player, DungeonProgressionState.DungeonStage.ANTI_LON_TERRY);
                    syncToPlayer(player);
                }
            } else {
                PLAYERS_IN_DUNGEON_AREA.remove(pid);
            }

            if (!player.isSpectator()
                    && player.isAlive()
                    && !state.isBossDefeated()
                    && AntiLonTerryDungeonStructure.isPosOnEsplanade(anchor, player.getX(), player.getY(), player.getZ())) {
                stage = state.getEncounterStage();
                if (stage == AntiLonTerryDungeonWorldState.STAGE_IDLE) {
                    if (!state.isIntroPlayed() && !areAllSquadPlayersInZonaAntiOrWarn(server, endWorld, anchor, player)) {
                        continue;
                    }
                    beginEncounterFromIdle(server, endWorld, anchor, state, player);
                    stateChanged = true;
                } else if (state.isBarrierActive() && state.addTrappedPlayer(pid)) {
                    stateChanged = true;
                    player.sendMessage(
                            Text.literal("Entraste a Zona Anti. El campo de fuerza quedó cerrado.")
                                    .formatted(Formatting.GOLD),
                            false
                    );
                    endWorld.playSound(
                            null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.BLOCK_RESPAWN_ANCHOR_SET_SPAWN, SoundCategory.PLAYERS, 1.1F, 1.2F
                    );
                }
            }
        }

        stage = state.getEncounterStage();

        tickOutsidePunishment(server, endWorld, anchor, state, stage);

        // Anti Lon Terry se ausenta durante las oleadas de clones y los descansos
        if (isAbsentStage(stage) && server.getTicks() % 10 == 0) {
            enforceBossAbsence(endWorld, anchor);
        }

        // Secuencia de aparición inicial en Zona Anti
        if (stage == AntiLonTerryDungeonWorldState.STAGE_INTRO) {
            int introRem = state.getIntroTicksRemaining() - 1;
            state.setIntroTicksRemaining(introRem);
            if (introRem <= 0) {
                finishZonaAntiIntro(server, endWorld, anchor, state);
                stateChanged = true;
            }
        }

        // Descansos de 8 minutos entre oleadas Anti y fases principales
        if (stage == AntiLonTerryDungeonWorldState.STAGE_REST1
                || stage == AntiLonTerryDungeonWorldState.STAGE_REST2) {
            int rem = Math.max(0, state.getRestTicksRemaining() - 1);
            boolean wasCounting = state.getRestTicksRemaining() > 0;
            state.setRestTicksRemaining(rem);
            if (rem == 20 * 60 || rem == 20 * 10) {
                String msg = rem == 20 * 60
                        ? "Queda 1 minuto de descanso en Zona Anti."
                        : "Faltan 10 segundos de descanso. Anti Lon Terry volverá cuando alguien entre a la explanada.";
                for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                    p.sendMessage(Text.literal(msg).formatted(Formatting.GOLD), false);
                }
            }
            if (rem <= 0) {
                if (wasCounting) {
                    for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                        p.sendMessage(Text.literal("[Zona Anti] El descanso terminó. Anti Lon Terry aparecerá en cuanto alguien entre a la explanada.")
                                .formatted(Formatting.LIGHT_PURPLE), false);
                    }
                    stateChanged = true;
                }
                // Anti Lon Terry solo regresa cuando un jugador pisa la explanada.
                ServerPlayerEntity entrant = null;
                for (ServerPlayerEntity p : endPlayers) {
                    if (!p.isSpectator() && p.isAlive()
                            && AntiLonTerryDungeonStructure.isPosOnEsplanade(anchor, p.getX(), p.getY(), p.getZ())) {
                        entrant = p;
                        break;
                    }
                }
                if (entrant != null) {
                    finishRestAndStartNextPhase(endWorld, anchor, state);
                    stateChanged = true;
                } else if (server.getTicks() % 20 == 0) {
                    broadcastState(server);
                }
            } else if (server.getTicks() % 20 == 0) {
                broadcastState(server);
            }
        }

        // Contención estricta durante combate activo
        if (state.isBarrierActive()) {
            List<UUID> trappedSnapshot = state.getTrappedPlayersSnapshot();
            int validRemaining = 0;

            for (UUID trappedId : trappedSnapshot) {
                ServerPlayerEntity p = server.getPlayerManager().getPlayer(trappedId);
                if (p == null || !p.isAlive() || p.isSpectator()) {
                    if (state.removeTrappedPlayer(trappedId)) {
                        stateChanged = true;
                    }
                    continue;
                }
                if (p.isCreative()) {
                    double distSq = p.squaredDistanceTo(anchor.centerX() + 0.5D, anchor.baseY() + 1.0D, anchor.centerZ() + 0.5D);
                    if (p.getServerWorld() != endWorld || distSq > 85.0D * 85.0D) {
                        if (state.removeTrappedPlayer(trappedId)) {
                            stateChanged = true;
                        }
                        continue;
                    }
                }
                validRemaining++;
                clampPlayerInsideEsplanade(endWorld, p, anchor);
            }

            if (stage == AntiLonTerryDungeonWorldState.STAGE_WAVE1_CLONES
                    || stage == AntiLonTerryDungeonWorldState.STAGE_WAVE2_CLONES) {
                cloneWaveElapsedTicks++;
                if (cloneWaveElapsedTicks >= HordeMobHelper.WAVE_GLOW_DELAY_TICKS && server.getTicks() % 20 == 0) {
                    applyGlowToArenaAntiClones(endWorld, anchor);
                }
            } else {
                cloneWaveElapsedTicks = 0;
            }

            if (validRemaining > 0 && server.getTicks() % 10 == 0) {
                if (stage == AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE1
                        || stage == AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE2
                        || stage == AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE3) {
                    ensureArenaBossAlive(endWorld, anchor, state);
                } else if (stage == AntiLonTerryDungeonWorldState.STAGE_WAVE1_CLONES
                        || stage == AntiLonTerryDungeonWorldState.STAGE_WAVE2_CLONES) {
                    if (countLivingAntiClones(endWorld, anchor, null) == 0) {
                        advanceFromCloneWaveToRest(endWorld, anchor, state);
                        stateChanged = true;
                    }
                }
            }
            if (server.getTicks() % 5 == 0) {
                clampArenaBossInsideEsplanade(endWorld, anchor);
                if (stage == AntiLonTerryDungeonWorldState.STAGE_WAVE1_CLONES
                        || stage == AntiLonTerryDungeonWorldState.STAGE_WAVE2_CLONES) {
                    clampAntiClonesInsideEsplanade(endWorld, anchor);
                }
                if (stage == AntiLonTerryDungeonWorldState.STAGE_INTRO
                        || stage == AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE1
                        || stage == AntiLonTerryDungeonWorldState.STAGE_WAVE1_CLONES
                        || stage == AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE2
                        || stage == AntiLonTerryDungeonWorldState.STAGE_WAVE2_CLONES
                        || stage == AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE3) {
                    clampZonaAntiAlliesInsideEsplanade(endWorld, anchor);
                }
            }

            if (validRemaining == 0) {
                resetBarrierAndBossForWipe(endWorld, anchor, state);
                stateChanged = true;
            }
        }

        if (stateChanged || (state.isBarrierActive() && server.getTicks() % 20 == 0)) {
            broadcastState(server);
        }
    }

    private static boolean areAllSquadPlayersInZonaAntiOrWarn(
            MinecraftServer server,
            ServerWorld endWorld,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor,
            ServerPlayerEntity triggerPlayer
    ) {
        if (triggerPlayer.isCreative() && triggerPlayer.hasPermissionLevel(2)) {
            return true;
        }
        List<ServerPlayerEntity> missing = new ArrayList<>();
        double maxSq = 235.0D * 235.0D;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (p.isSpectator() || !p.isAlive()) {
                continue;
            }
            double dx = p.getX() - (anchor.centerX() + 0.5D);
            double dz = p.getZ() - (anchor.centerZ() + 0.5D);
            if (p.getServerWorld() != endWorld || (dx * dx + dz * dz) > maxSq) {
                missing.add(p);
            }
        }
        if (missing.isEmpty()) {
            return true;
        }
        long now = endWorld.getTime();
        long cooldown = ZONA_ANTI_WAIT_WARN_UNTIL.getOrDefault(triggerPlayer.getUuid(), 0L);
        if (now >= cooldown) {
            ZONA_ANTI_WAIT_WARN_UNTIL.put(triggerPlayer.getUuid(), now + 80L);
            String names = missing.stream().map(p -> p.getName().getString()).reduce((a, b) -> a + ", " + b).orElse("");
            triggerPlayer.sendMessage(
                    Text.literal("[Zona Anti] Esperando a todo el escuadrón en Zona Anti antes del duelo final. Faltan: ")
                            .formatted(Formatting.LIGHT_PURPLE)
                            .append(Text.literal(names).formatted(Formatting.GOLD)),
                    false
            );
            for (ServerPlayerEntity absent : missing) {
                absent.sendMessage(
                        Text.literal("[Zona Anti] " + triggerPlayer.getName().getString()
                                        + " ya llegó a la explanada de Zona Anti en el End y los espera para iniciar el final.")
                                .formatted(Formatting.AQUA),
                        false
                );
            }
        }
        return false;
    }

    private static void beginEncounterFromIdle(
            MinecraftServer server,
            ServerWorld endWorld,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor,
            AntiLonTerryDungeonWorldState state,
            ServerPlayerEntity triggerPlayer
    ) {
        state.setBarrierActive(true);
        placeBarrierShell(endWorld, anchor);
        BlockPos entrySpot = anchor.parkourEndTpPos();
        double yawDx = (anchor.centerX() + 0.5D) - (entrySpot.getX() + 0.5D);
        double yawDz = (anchor.centerZ() + 0.5D) - (entrySpot.getZ() + 0.5D);
        float entryYaw = (float) (MathHelper.atan2(yawDz, yawDx) * (180.0D / Math.PI)) - 90.0F;

        int squadIdx = 0;
        for (ServerPlayerEntity p : endWorld.getPlayers()) {
            if (p.isSpectator() || !p.isAlive()) {
                continue;
            }
            double dx = p.getX() - (anchor.centerX() + 0.5D);
            double dz = p.getZ() - (anchor.centerZ() + 0.5D);
            boolean onEsplanade = AntiLonTerryDungeonStructure.isPosOnEsplanade(anchor, p.getX(), p.getY(), p.getZ());
            if (!onEsplanade && !state.isIntroPlayed() && (dx * dx + dz * dz) <= 235.0D * 235.0D) {
                double lateral = ((squadIdx % 4) - 1.5D) * 1.4D;
                p.fallDistance = 0.0F;
                p.teleport(endWorld, entrySpot.getX() + 0.5D + lateral, entrySpot.getY(), entrySpot.getZ() + 0.5D, Set.of(), entryYaw, 0.0F, true);
                p.setVelocity(Vec3d.ZERO);
                onEsplanade = true;
                squadIdx++;
            }
            if (onEsplanade) {
                state.addTrappedPlayer(p.getUuid());
            }
        }
        state.addTrappedPlayer(triggerPlayer.getUuid());

        endWorld.playSound(null, anchor.centerX() + 0.5D, anchor.baseY() + 2.0D, anchor.centerZ() + 0.5D,
                SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.HOSTILE, 1.8F, 0.85F);
        endWorld.playSound(null, anchor.centerX() + 0.5D, anchor.baseY() + 2.0D, anchor.centerZ() + 0.5D,
                ModSounds.ANTI_GLITCH_WAVE, SoundCategory.HOSTILE, 1.5F, 0.95F);

        if (!state.isIntroPlayed()) {
            state.setIntroPlayed(true);
            state.setBossSpawned(false);
            AntiLonTerryEntity boss = spawnDungeonBoss(endWorld, anchor, true);
            state.setBossSpawned(boss != null);

            BlockPos zioxSpot = new BlockPos(anchor.centerX(), anchor.baseY() + 1, anchor.centerZ() + 11);
            Vec3d bossPos = boss != null ? boss.getPos() : Vec3d.ofCenter(anchor.bossSpawnPos());
            ZioxEntity ziox = StoryNpcManager.spawnZioxForZonaAntiIntro(endWorld, zioxSpot, bossPos);
            StoryNpcManager.teleportAllAlliesToZonaAnti(endWorld, anchor);
            int zioxId = ziox != null ? ziox.getId() : -1;
            int bossId = boss != null ? boss.getId() : -1;

            int sceneTicks;
            if (boss != null) {
                sceneTicks = boss.startZonaAntiIntroCinematic(endWorld, zioxId, anchor.bossSpawnPos()) + 3;
            } else {
                StoryProgressionState story = StoryProgressionState.get(server);
                if (story != null) {
                    StoryDialogueManager.confiscateFiveObjectsFromPlayers(server, story);
                }
                sceneTicks = StoryDialogueManager.playZonaAntiIntroScene(server, zioxId, bossId);
            }
            state.setIntroTicksRemaining(Math.max(40, sceneTicks));
            state.setEncounterStage(AntiLonTerryDungeonWorldState.STAGE_INTRO);
        } else {
            state.setBossSpawned(false);
            AntiLonTerryEntity boss = spawnDungeonBoss(endWorld, anchor, false);
            state.setBossSpawned(boss != null);
            int cp = state.getCheckpointStage();
            if (boss != null && cp >= 2) {
                boss.resumeForDungeonPhase3(endWorld);
                boss.startCinematic(endWorld, AntiLonTerryEntity.SCENE_PHASE3_ASCENSION);
                state.setEncounterStage(AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE3);
            } else if (boss != null && cp == 1) {
                boss.resumeForDungeonPhase2(endWorld, Vec3d.ofCenter(anchor.bossSpawnPos()));
                boss.startCinematic(endWorld, AntiLonTerryEntity.SCENE_PHASE2_RETURN);
                state.setEncounterStage(AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE2);
            } else {
                state.setEncounterStage(AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE1);
            }
        }
    }

    private static void finishZonaAntiIntro(
            MinecraftServer server,
            ServerWorld endWorld,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor,
            AntiLonTerryDungeonWorldState state
    ) {
        AntiLonTerryEntity boss = findArenaBoss(endWorld, anchor);
        LivingEntity zioxRaw = StoryNpcManager.findNpcByKey(server, "ziox");
        ZioxEntity ziox = zioxRaw instanceof ZioxEntity z ? z : null;
        StoryNpcManager.killZioxInZonaAntiIntro(endWorld, ziox, boss);

        if (boss != null) {
            boss.finishCinematicForAdminSkip(endWorld);
        } else {
            spawnDungeonBoss(endWorld, anchor, false);
        }
        state.setEncounterStage(AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE1);
        broadcastState(server);
    }

    public static void onBossPhase1Complete(ServerWorld world, AntiLonTerryEntity boss) {
        if (world == null || world.getRegistryKey() != World.END || world.getServer() == null) {
            return;
        }
        MinecraftServer server = world.getServer();
        AntiLonTerryDungeonWorldState state = AntiLonTerryDungeonWorldState.get(server);
        if (state.getEncounterStage() != AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE1) {
            return;
        }
        AntiLonTerryDungeonStructure.AntiArenaAnchor anchor = AntiLonTerryDungeonStructure.getOrResolveUniqueAnchor(world);
        if (anchor == null) {
            return;
        }

        state.setEncounterStage(AntiLonTerryDungeonWorldState.STAGE_WAVE1_CLONES);
        StoryDialogueManager.broadcastLineGroup(
                server,
                "Anti Lon Terry",
                boss.getId(),
                "A ver si muy vrgs con los clones Anti de los antiguos portadores antes de seguir conmigo.",
                false
        );
        boss.suspendForDungeonWave(world);
        cloneWaveElapsedTicks = 0;
        spawnWave1AntiClones(world, anchor);
        broadcastState(server);
    }

    public static void onBossPhase2Complete(ServerWorld world, AntiLonTerryEntity boss) {
        if (world == null || world.getRegistryKey() != World.END || world.getServer() == null) {
            return;
        }
        MinecraftServer server = world.getServer();
        AntiLonTerryDungeonWorldState state = AntiLonTerryDungeonWorldState.get(server);
        if (state.getEncounterStage() != AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE2) {
            return;
        }
        AntiLonTerryDungeonStructure.AntiArenaAnchor anchor = AntiLonTerryDungeonStructure.getOrResolveUniqueAnchor(world);
        if (anchor == null) {
            return;
        }

        state.setEncounterStage(AntiLonTerryDungeonWorldState.STAGE_WAVE2_CLONES);
        StoryDialogueManager.broadcastLineGroup(
                server,
                "Anti Lon Terry",
                boss.getId(),
                "Todavía les faltan los otros dos clones Anti, a ver si salen vivos de estos juntos.",
                false
        );
        boss.suspendForDungeonWave(world);
        cloneWaveElapsedTicks = 0;
        spawnWave2AntiClones(world, anchor);
        broadcastState(server);
    }

    public static void onAntiCloneDefeated(ServerWorld world, LivingEntity defeated) {
        if (world == null || world.getRegistryKey() != World.END || world.getServer() == null) {
            return;
        }
        AntiLonTerryDungeonWorldState state = AntiLonTerryDungeonWorldState.get(world.getServer());
        int stage = state.getEncounterStage();
        if (stage != AntiLonTerryDungeonWorldState.STAGE_WAVE1_CLONES
                && stage != AntiLonTerryDungeonWorldState.STAGE_WAVE2_CLONES) {
            return;
        }
        AntiLonTerryDungeonStructure.AntiArenaAnchor anchor = AntiLonTerryDungeonStructure.getOrResolveUniqueAnchor(world);
        if (anchor == null) {
            return;
        }
        if (countLivingAntiClones(world, anchor, defeated) == 0) {
            advanceFromCloneWaveToRest(world, anchor, state);
            broadcastState(world.getServer());
        }
    }

    private static void advanceFromCloneWaveToRest(
            ServerWorld world,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor,
            AntiLonTerryDungeonWorldState state
    ) {
        int current = state.getEncounterStage();
        boolean wave1 = current == AntiLonTerryDungeonWorldState.STAGE_WAVE1_CLONES;
        int restSeconds = ModConfig.get().zonaAntiRestDurationSeconds;
        state.setCheckpointStage(wave1 ? 1 : 2);
        state.setEncounterStage(wave1 ? AntiLonTerryDungeonWorldState.STAGE_REST1 : AntiLonTerryDungeonWorldState.STAGE_REST2);
        state.setRestTicksRemaining(restSeconds * 20);
        state.setBarrierActive(false);
        state.clearTrappedPlayers();
        clearBarrierShell(world, anchor);
        AntiLonTerryDungeonPiece.rebuildEsplanadePlatform(world, anchor);

        world.playSound(null, anchor.centerX() + 0.5D, anchor.baseY() + 2.0D, anchor.centerZ() + 0.5D,
                SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.MASTER, 1.5F, 1.1F);
        String nextPhase = wave1 ? "la Fase 2 de Anti Lon Terry" : "la fase final de Anti Lon Terry";
        String restText = restSeconds % 60 == 0
                ? (restSeconds / 60) + (restSeconds == 60 ? " minuto" : " minutos")
                : restSeconds + " segundos";
        Text notice = Text.literal(
                "Clones Anti derrotados. La plataforma ha sido reconstruida. Tienen " + restText + " de descanso antes de " + nextPhase
                        + " (pueden usar el Waystone Zona Anti - Puente)."
        ).formatted(Formatting.AQUA);
        for (ServerPlayerEntity p : world.getPlayers()) {
            p.sendMessage(notice, false);
        }
    }

    private static void finishRestAndStartNextPhase(
            ServerWorld endWorld,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor,
            AntiLonTerryDungeonWorldState state
    ) {
        setArenaChunksForced(endWorld, anchor, true);
        boolean toPhase2 = state.getEncounterStage() == AntiLonTerryDungeonWorldState.STAGE_REST1;
        state.setRestTicksRemaining(0);
        state.setBarrierActive(true);
        placeBarrierShell(endWorld, anchor);
        for (ServerPlayerEntity p : endWorld.getPlayers()) {
            if (!p.isSpectator() && p.isAlive()
                    && AntiLonTerryDungeonStructure.isPosOnEsplanade(anchor, p.getX(), p.getY(), p.getZ())) {
                state.addTrappedPlayer(p.getUuid());
            }
        }

        AntiLonTerryEntity boss = findArenaBoss(endWorld, anchor);
        if (boss == null) {
            boss = spawnDungeonBoss(endWorld, anchor, false);
        }
        if (boss != null) {
            if (toPhase2) {
                boss.resumeForDungeonPhase2(endWorld, new Vec3d(anchor.centerX() + 0.5D, anchor.baseY() + 1.0D, anchor.centerZ() + 0.5D));
                boss.startCinematic(endWorld, AntiLonTerryEntity.SCENE_PHASE2_RETURN);
                state.setEncounterStage(AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE2);
            } else {
                boss.resumeForDungeonPhase3(endWorld);
                boss.startCinematic(endWorld, AntiLonTerryEntity.SCENE_PHASE3_ASCENSION);
                state.setEncounterStage(AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE3);
            }
        }
        endWorld.playSound(null, anchor.centerX() + 0.5D, anchor.baseY() + 2.0D, anchor.centerZ() + 0.5D,
                SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.HOSTILE, 1.8F, 0.85F);
        if (endWorld.getServer() != null) {
            broadcastState(endWorld.getServer());
        }
    }

    private static void spawnWave1AntiClones(ServerWorld world, AntiLonTerryDungeonStructure.AntiArenaAnchor anchor) {
        double cy = anchor.baseY() + 1.0D;
        JefriPensteinEntity antiJefri = ModEntities.JEFRI_PENSTEIN.create(world, SpawnReason.EVENT);
        if (antiJefri != null) {
            antiJefri.setAntiClone(true);
            antiJefri.refreshPositionAndAngles(anchor.centerX() - 9.0D, cy, anchor.centerZ() - 4.0D, 0.0F, 0.0F);
            world.spawnEntity(antiJefri);
            world.spawnParticles(ParticleTypes.END_ROD, antiJefri.getX(), cy + 1.5D, antiJefri.getZ(), 24, 0.7D, 0.8D, 0.7D, 0.05D);
        }
        JoseTorresEntity antiJose = ModEntities.JOSE_TORRES.create(world, SpawnReason.EVENT);
        if (antiJose != null) {
            antiJose.setAntiClone(true);
            antiJose.refreshPositionAndAngles(anchor.centerX() + 9.0D, cy, anchor.centerZ() - 4.0D, 0.0F, 0.0F);
            world.spawnEntity(antiJose);
            world.spawnParticles(ParticleTypes.END_ROD, antiJose.getX(), cy + 1.5D, antiJose.getZ(), 24, 0.7D, 0.8D, 0.7D, 0.05D);
        }
        DamaDelAbismoEntity antiDebani = ModEntities.DAMA_DEL_ABISMO.create(world, SpawnReason.EVENT);
        if (antiDebani != null) {
            antiDebani.setAntiClone(true);
            antiDebani.refreshPositionAndAngles(anchor.centerX() + 0.5D, cy, anchor.centerZ() + 8.0D, 180.0F, 0.0F);
            world.spawnEntity(antiDebani);
            world.spawnParticles(ParticleTypes.END_ROD, antiDebani.getX(), cy + 1.5D, antiDebani.getZ(), 24, 0.7D, 0.8D, 0.7D, 0.05D);
        }
        world.playSound(null, anchor.centerX() + 0.5D, cy + 1.0D, anchor.centerZ() + 0.5D,
                ModSounds.ANTI_GLITCH_WAVE, SoundCategory.HOSTILE, 1.6F, 0.88F);
    }

    private static void spawnWave2AntiClones(ServerWorld world, AntiLonTerryDungeonStructure.AntiArenaAnchor anchor) {
        double cy = anchor.baseY() + 1.0D;
        CharlieKirkEntity antiCharlie = ModEntities.CHARLIE_KIRK.create(world, SpawnReason.EVENT);
        if (antiCharlie != null) {
            antiCharlie.refreshPositionAndAngles(anchor.centerX() - 8.5D, cy + 1.5D, anchor.centerZ() - 4.0D, 0.0F, 0.0F);
            antiCharlie.setAntiClone(true);
            world.spawnEntity(antiCharlie);
            world.spawnParticles(ParticleTypes.END_ROD, antiCharlie.getX(), cy + 2.0D, antiCharlie.getZ(), 24, 0.7D, 0.8D, 0.7D, 0.05D);

            // Anti Trump acompaña a Anti Charlie desde el inicio de la ronda (según la enciclopedia).
            DonaldTrumpEntity antiTrump = ModEntities.DONALD_TRUMP.create(world, SpawnReason.EVENT);
            if (antiTrump != null) {
                antiTrump.setAntiClone(true);
                antiTrump.refreshPositionAndAngles(anchor.centerX() - 5.0D, cy, anchor.centerZ() - 1.5D, 0.0F, 0.0F);
                world.spawnEntity(antiTrump);
                antiTrump.playSpawnIntro(antiCharlie.getUuid());
                world.spawnParticles(ParticleTypes.END_ROD, antiTrump.getX(), cy + 1.5D, antiTrump.getZ(), 24, 0.7D, 0.8D, 0.7D, 0.05D);
            }
        }
        ClaudiaSheinbaumEntity antiClaudia = ModEntities.CLAUDIA_SHEINBAUM.create(world, SpawnReason.EVENT);
        if (antiClaudia != null) {
            antiClaudia.setAntiClone(true);
            antiClaudia.refreshPositionAndAngles(anchor.centerX() + 8.5D, cy, anchor.centerZ() - 4.0D, 0.0F, 0.0F);
            world.spawnEntity(antiClaudia);
            world.spawnParticles(ParticleTypes.END_ROD, antiClaudia.getX(), cy + 1.5D, antiClaudia.getZ(), 24, 0.7D, 0.8D, 0.7D, 0.05D);
        }
        world.playSound(null, anchor.centerX() + 0.5D, cy + 1.0D, anchor.centerZ() + 0.5D,
                ModSounds.ANTI_GLITCH_WAVE, SoundCategory.HOSTILE, 1.6F, 0.92F);
    }

    private static int countLivingAntiClones(
            ServerWorld world,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor,
            @Nullable Entity ignoreJustDied
    ) {
        net.minecraft.util.math.Box box = createArenaCheckBox(anchor, 64.0D);
        int alive = 0;
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, box,
                ent -> ent != ignoreJustDied && ent.isAlive() && ent.getHealth() > 0.0F && isAntiClone(ent))) {
            alive++;
        }
        return alive;
    }

    private static void discardArenaAntiClones(ServerWorld world, AntiLonTerryDungeonStructure.AntiArenaAnchor anchor) {
        net.minecraft.util.math.Box box = createArenaCheckBox(anchor, 80.0D);
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, box,
                ent -> ent.isAlive() && isAntiClone(ent))) {
            e.discard();
        }
    }

    private static void applyGlowToArenaAntiClones(ServerWorld world, AntiLonTerryDungeonStructure.AntiArenaAnchor anchor) {
        net.minecraft.util.math.Box box = createArenaCheckBox(anchor, 80.0D);
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, box,
                ent -> ent.isAlive() && isAntiClone(ent))) {
            HordeMobHelper.ensureHordeMobGlowing(e);
        }
    }

    @Nullable
    private static AntiLonTerryEntity findArenaBoss(ServerWorld endWorld, AntiLonTerryDungeonStructure.AntiArenaAnchor anchor) {
        setArenaChunksForced(endWorld, anchor, true);
        net.minecraft.util.math.Box box = createArenaCheckBox(anchor, 85.0D);
        List<AntiLonTerryEntity> list = endWorld.getEntitiesByClass(AntiLonTerryEntity.class, box, Entity::isAlive);
        if (list.isEmpty()) {
            return null;
        }
        AntiLonTerryEntity primary = list.get(0);
        for (AntiLonTerryEntity candidate : list) {
            if (candidate.isDungeonControlled()) {
                primary = candidate;
                break;
            }
        }
        if (list.size() > 1) {
            for (AntiLonTerryEntity candidate : list) {
                if (candidate != primary) {
                    candidate.endColossalAndGrabCleanly(endWorld);
                    candidate.discard();
                }
            }
        }
        return primary;
    }

    @Nullable
    private static AntiLonTerryEntity spawnDungeonBoss(
            ServerWorld endWorld,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor,
            boolean introFrozen
    ) {
        AntiLonTerryEntity boss = ModEntities.ANTI_LON_TERRY.create(endWorld, SpawnReason.EVENT);
        if (boss == null) {
            return null;
        }
        boss.setDungeonControlled(true);
        boss.setIntroFrozen(introFrozen);
        BlockPos pos = anchor.bossSpawnPos();
        boss.refreshPositionAndAngles(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
        boss.setHeadYaw(0.0F);
        boss.setBodyYaw(0.0F);
        endWorld.spawnEntity(boss);

        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(endWorld, SpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.refreshPositionAfterTeleport(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
            bolt.setCosmetic(true);
            endWorld.spawnEntity(bolt);
        }
        endWorld.spawnParticles(ParticleTypes.END_ROD, pos.getX() + 0.5D, pos.getY() + 1.5D, pos.getZ() + 0.5D,
                40, 1.4D, 1.4D, 1.4D, 0.08D);
        return boss;
    }

    private static void clampPlayerInsideEsplanade(
            ServerWorld endWorld,
            ServerPlayerEntity player,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor
    ) {
        double minX = (anchor.centerX() - AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN) + 0.45D;
        double maxX = (anchor.centerX() + AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN + 1) - 0.45D;
        double minZ = (anchor.centerZ() - AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN) + 0.45D;
        double maxZ = (anchor.centerZ() + AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN + 1) - 0.45D;
        double minY = anchor.baseY() + 1.0D;
        double maxY = anchor.baseY() + AntiLonTerryDungeonPiece.BARRIER_HEIGHT - 1.2D;

        if (player.getServerWorld() != endWorld) {
            BlockPos spawn = anchor.bossSpawnPos();
            player.fallDistance = 0.0F;
            player.teleport(endWorld, spawn.getX() + 0.5D, spawn.getY() + 1.0D, spawn.getZ() + 6.5D,
                    Set.of(), player.getYaw(), player.getPitch(), true);
            player.setVelocity(0.0D, 0.0D, 0.0D);
            player.velocityModified = true;
            return;
        }

        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        boolean outsideXZ = x < minX || x > maxX || z < minZ || z > maxZ;
        boolean outsideY = y < anchor.baseY() + 0.25D || y > maxY + 0.8D;
        if (outsideXZ || outsideY) {
            double safeX = MathHelper.clamp(x, minX + 0.35D, maxX - 0.35D);
            double safeZ = MathHelper.clamp(z, minZ + 0.35D, maxZ - 0.35D);
            double safeY = MathHelper.clamp(y, minY, maxY);
            player.fallDistance = 0.0F;
            player.teleport(endWorld, safeX, safeY, safeZ, Set.of(), player.getYaw(), player.getPitch(), true);
            player.setVelocity(0.0D, Math.min(0.0D, player.getVelocity().y), 0.0D);
            player.velocityModified = true;
            endWorld.spawnParticles(GOLD_BARRIER_DUST, safeX, safeY + 1.0D, safeZ, 12, 0.35D, 0.45D, 0.35D, 0.02D);
            endWorld.playSound(null, safeX, safeY + 1.0D, safeZ,
                    SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE, SoundCategory.PLAYERS, 0.75F, 1.35F);
        }
    }

    /** Evita que los clones Anti salgan de la explanada (o caigan al vacío) durante su oleada. */
    private static void clampAntiClonesInsideEsplanade(
            ServerWorld endWorld,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor
    ) {
        double minX = (anchor.centerX() - AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN) + 1.5D;
        double maxX = (anchor.centerX() + AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN) - 0.5D;
        double minZ = (anchor.centerZ() - AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN) + 1.5D;
        double maxZ = (anchor.centerZ() + AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN) - 0.5D;
        double minY = anchor.baseY() + 1.0D;
        double maxY = anchor.baseY() + AntiLonTerryDungeonPiece.BARRIER_HEIGHT - 3.0D;
        net.minecraft.util.math.Box box = createArenaCheckBox(anchor, 96.0D);
        for (LivingEntity clone : endWorld.getEntitiesByClass(LivingEntity.class, box,
                ent -> ent.isAlive() && isAntiClone(ent))) {
            double x = clone.getX();
            double y = clone.getY();
            double z = clone.getZ();
            if (x < minX || x > maxX || z < minZ || z > maxZ || y < anchor.baseY() - 0.5D || y > maxY + 2.0D) {
                double sx = MathHelper.clamp(x, minX + 1.0D, maxX - 1.0D);
                double sz = MathHelper.clamp(z, minZ + 1.0D, maxZ - 1.0D);
                double sy = MathHelper.clamp(y, minY, maxY);
                clone.fallDistance = 0.0F;
                clone.requestTeleport(sx, sy, sz);
                clone.setVelocity(0.0D, 0.0D, 0.0D);
            }
        }
    }

    /** Evita que los NPCs aliados en Zona Anti salgan de la explanada o caigan al vacío. */
    private static void clampZonaAntiAlliesInsideEsplanade(
            ServerWorld endWorld,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor
    ) {
        double minX = (anchor.centerX() - AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN) + 1.2D;
        double maxX = (anchor.centerX() + AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN) - 0.2D;
        double minZ = (anchor.centerZ() - AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN) + 1.2D;
        double maxZ = (anchor.centerZ() + AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN) - 0.2D;
        double minY = anchor.baseY() + 1.0D;
        double maxY = anchor.baseY() + AntiLonTerryDungeonPiece.BARRIER_HEIGHT - 3.0D;
        net.minecraft.util.math.Box box = createArenaCheckBox(anchor, 96.0D);
        for (LivingEntity ally : endWorld.getEntitiesByClass(LivingEntity.class, box,
                ent -> ent.isAlive() && (
                        ent instanceof ValiiUwuEntity
                                || ent instanceof CharlieKirkAllyEntity
                                || ent instanceof AmloAllyEntity
                                || ent instanceof RoqueEntity
                                || ent instanceof ZioxEntity
                                || ent instanceof ChurrumaisEntity
                                || ent instanceof TonyFase3Entity
                                || ent instanceof ChapitoEntity
                                || ent instanceof WhiteHousePrisonerEntity
                ))) {
            double x = ally.getX();
            double y = ally.getY();
            double z = ally.getZ();
            if (x < minX || x > maxX || z < minZ || z > maxZ || y < anchor.baseY() - 0.5D || y > maxY + 2.0D) {
                double sx = MathHelper.clamp(x, minX + 1.0D, maxX - 1.0D);
                double sz = MathHelper.clamp(z, minZ + 1.0D, maxZ - 1.0D);
                double sy = MathHelper.clamp(y, minY, maxY);
                ally.fallDistance = 0.0F;
                ally.requestTeleport(sx, sy, sz);
                ally.setVelocity(0.0D, 0.0D, 0.0D);
            }
        }
    }

    private static boolean outsidePunishActive = false;
    private static int outsidePunishTicks = 0;

    /**
     * Cuando el descanso llega a 0, quien siga fuera de la explanada recibe daño progresivo
     * (mágico: ignora y no desgasta la armadura) hasta entrar. Sigue vigente durante la fase
     * que inicia tras ese descanso, para obligar a todo el escuadrón a terminar con el jefe.
     */
    private static void tickOutsidePunishment(
            MinecraftServer server,
            ServerWorld endWorld,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor,
            AntiLonTerryDungeonWorldState state,
            int stage
    ) {
        boolean restStage = stage == AntiLonTerryDungeonWorldState.STAGE_REST1
                || stage == AntiLonTerryDungeonWorldState.STAGE_REST2;
        boolean bossAfterRest = stage == AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE2
                || stage == AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE3;
        if (restStage && state.getRestTicksRemaining() <= 0) {
            outsidePunishActive = true;
        } else if (!(bossAfterRest && outsidePunishActive) || state.isBossDefeated()) {
            outsidePunishActive = false;
            outsidePunishTicks = 0;
            return;
        }
        outsidePunishTicks++;
        if (outsidePunishTicks % 40 != 0) {
            return;
        }
        // +1 de daño (medio corazón) cada 30 s afuera, hasta 8 por golpe.
        float amount = Math.min(8.0F, 1.0F + outsidePunishTicks / 600.0F);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (p.isSpectator() || p.isCreative() || !p.isAlive()) {
                continue;
            }
            if (p.getServerWorld() == endWorld
                    && AntiLonTerryDungeonStructure.isPosOnEsplanade(anchor, p.getX(), p.getY(), p.getZ())) {
                continue;
            }
            ServerWorld pw = p.getServerWorld();
            p.damage(pw, pw.getDamageSources().magic(), amount);
            p.sendMessage(Text.literal("Debes regresar a la Zona Anti, pe causa")
                    .formatted(Formatting.DARK_PURPLE), true);
        }
    }

    private static void clampArenaBossInsideEsplanade(
            ServerWorld endWorld,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor
    ) {
        net.minecraft.util.math.Box search = createArenaCheckBox(anchor, 64.0D);
        for (AntiLonTerryEntity boss : endWorld.getEntitiesByClass(AntiLonTerryEntity.class, search, Entity::isAlive)) {
            if (boss.isVanished() || boss.getPhase() >= 3) {
                continue;
            }
            double minX = (anchor.centerX() - AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN) + 1.8D;
            double maxX = (anchor.centerX() + AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN) - 0.8D;
            double minZ = (anchor.centerZ() - AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN) + 1.8D;
            double maxZ = (anchor.centerZ() + AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN) - 0.8D;
            double minY = anchor.baseY() + 1.0D;
            double maxY = anchor.baseY() + AntiLonTerryDungeonPiece.BARRIER_HEIGHT - 4.0D;

            double bx = boss.getX();
            double by = boss.getY();
            double bz = boss.getZ();
            if (bx < minX || bx > maxX || bz < minZ || bz > maxZ || by < anchor.baseY() || by > maxY + 1.5D) {
                double sx = MathHelper.clamp(bx, minX + 1.0D, maxX - 1.0D);
                double sz = MathHelper.clamp(bz, minZ + 1.0D, maxZ - 1.0D);
                double sy = MathHelper.clamp(by, minY, maxY);
                boss.requestTeleport(sx, sy, sz);
                boss.setVelocity(0.0D, 0.0D, 0.0D);
            }
        }
    }

    private static void ensureArenaBossAlive(
            ServerWorld endWorld,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor,
            AntiLonTerryDungeonWorldState state
    ) {
        if (state.isBossDefeated()) {
            return;
        }
        AntiLonTerryEntity existing = findArenaBoss(endWorld, anchor);
        if (existing != null) {
            state.setBossSpawned(true);
            return;
        }
        if (state.isBossSpawned()) {
            return;
        }

        AntiLonTerryEntity boss = ModEntities.ANTI_LON_TERRY.create(endWorld, SpawnReason.EVENT);
        if (boss == null) {
            return;
        }
        boss.setDungeonControlled(true);
        BlockPos pos = anchor.bossSpawnPos();
        boss.refreshPositionAndAngles(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
        boss.setHeadYaw(0.0F);
        boss.setBodyYaw(0.0F);
        endWorld.spawnEntity(boss);
        state.setBossSpawned(true);
        if (state.getEncounterStage() == AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE2) {
            boss.resumeForDungeonPhase2(endWorld, new Vec3d(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D));
            boss.startCinematic(endWorld, AntiLonTerryEntity.SCENE_PHASE2_RETURN);
        } else if (state.getEncounterStage() == AntiLonTerryDungeonWorldState.STAGE_BOSS_PHASE3) {
            boss.resumeForDungeonPhase3(endWorld);
            boss.startCinematic(endWorld, AntiLonTerryEntity.SCENE_PHASE3_ASCENSION);
        }

        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(endWorld, SpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.refreshPositionAfterTeleport(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
            bolt.setCosmetic(true);
            endWorld.spawnEntity(bolt);
        }
        endWorld.spawnParticles(ParticleTypes.END_ROD, pos.getX() + 0.5D, pos.getY() + 1.5D, pos.getZ() + 0.5D,
                40, 1.4D, 1.4D, 1.4D, 0.08D);
    }

    public static void onBossDefeatedInDungeon(ServerWorld world, AntiLonTerryEntity boss) {
        if (world == null || boss == null || world.getRegistryKey() != World.END || world.getServer() == null) {
            return;
        }
        AntiLonTerryDungeonStructure.AntiArenaAnchor anchor = AntiLonTerryDungeonStructure.getOrResolveUniqueAnchor(world);
        if (anchor == null) {
            return;
        }
        double distSq = boss.squaredDistanceTo(anchor.centerX() + 0.5D, anchor.baseY() + 1.0D, anchor.centerZ() + 0.5D);
        if (distSq > 85.0D * 85.0D) {
            return;
        }
        AntiLonTerryDungeonWorldState state = AntiLonTerryDungeonWorldState.get(world.getServer());
        state.setBossDefeated(true);
        state.setEncounterStage(AntiLonTerryDungeonWorldState.STAGE_DEFEATED);
        state.setRestTicksRemaining(0);
        state.setBarrierActive(false);
        state.clearTrappedPlayers();
        clearBarrierShell(world, anchor);
        AntiLonTerryDungeonPiece.rebuildEsplanadePlatform(world, anchor);
        discardArenaAntiClones(world, anchor);
        setArenaChunksForced(world, anchor, false);

        world.playSound(null, anchor.centerX() + 0.5D, anchor.baseY() + 2.0D, anchor.centerZ() + 0.5D,
                SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.MASTER, 1.8F, 1.1F);
        world.spawnParticles(GOLD_BARRIER_DUST, anchor.centerX() + 0.5D, anchor.baseY() + 2.5D, anchor.centerZ() + 0.5D,
                60, 12.0D, 3.0D, 12.0D, 0.05D);
        broadcastState(world.getServer());
    }

    private static void resetBarrierAndBossForWipe(
            ServerWorld endWorld,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor,
            AntiLonTerryDungeonWorldState state
    ) {
        net.minecraft.util.math.Box box = createArenaCheckBox(anchor, 64.0D);
        for (AntiLonTerryEntity boss : endWorld.getEntitiesByClass(AntiLonTerryEntity.class, box, Entity::isAlive)) {
            boss.endColossalAndGrabCleanly(endWorld);
            boss.discard();
        }
        discardArenaAntiClones(endWorld, anchor);
        clearBarrierShell(endWorld, anchor);
        AntiLonTerryDungeonPiece.rebuildEsplanadePlatform(endWorld, anchor);
        state.setBarrierActive(false);
        state.setBossSpawned(false);
        state.setEncounterStage(AntiLonTerryDungeonWorldState.STAGE_IDLE);
        state.setIntroTicksRemaining(0);
        state.clearTrappedPlayers();
        cloneWaveElapsedTicks = 0;
        setArenaChunksForced(endWorld, anchor, false);
    }

    public static void resetFullDungeonEncounter(MinecraftServer server) {
        if (server == null) {
            return;
        }
        AntiLonTerryDungeonWorldState state = AntiLonTerryDungeonWorldState.get(server);
        ServerWorld endWorld = server.getWorld(World.END);
        AntiLonTerryDungeonStructure.AntiArenaAnchor anchor = endWorld != null
                ? AntiLonTerryDungeonStructure.getOrResolveUniqueAnchor(endWorld)
                : null;
        if (endWorld != null && anchor != null) {
            net.minecraft.util.math.Box box = createArenaCheckBox(anchor, 85.0D);
            for (AntiLonTerryEntity boss : endWorld.getEntitiesByClass(AntiLonTerryEntity.class, box, Entity::isAlive)) {
                boss.endColossalAndGrabCleanly(endWorld);
                boss.discard();
            }
            discardArenaAntiClones(endWorld, anchor);
            clearBarrierShell(endWorld, anchor);
            AntiLonTerryDungeonPiece.rebuildEsplanadePlatform(endWorld, anchor);
            setArenaChunksForced(endWorld, anchor, false);
        }
        state.setBarrierActive(false);
        state.setBossSpawned(false);
        state.setBossDefeated(false);
        state.setEncounterStage(AntiLonTerryDungeonWorldState.STAGE_IDLE);
        state.setRestTicksRemaining(0);
        state.setIntroTicksRemaining(0);
        state.setIntroPlayed(false);
        state.setCheckpointStage(0);
        state.clearTrappedPlayers();
        cloneWaveElapsedTicks = 0;
        broadcastState(server);
    }

    public static String skipCurrentWaitOrWaveForAdmin(@Nullable MinecraftServer server) {
        if (server == null) {
            return "Servidor no disponible.";
        }
        ServerWorld endWorld = server.getWorld(World.END);
        if (endWorld == null) {
            return "No se encontró la dimensión del End.";
        }
        AntiLonTerryDungeonWorldState state = AntiLonTerryDungeonWorldState.get(server);
        AntiLonTerryDungeonStructure.AntiArenaAnchor anchor = AntiLonTerryDungeonStructure.getOrResolveUniqueAnchor(endWorld);
        if (anchor == null) {
            return "No se encontró el ancla de Zona Anti.";
        }
        int stage = state.getEncounterStage();
        if (stage == AntiLonTerryDungeonWorldState.STAGE_INTRO) {
            finishZonaAntiIntro(server, endWorld, anchor, state);
            broadcastState(server);
            return "Intro de Zona Anti saltada (Fase 1 iniciada).";
        }
        if (stage == AntiLonTerryDungeonWorldState.STAGE_REST1
                || stage == AntiLonTerryDungeonWorldState.STAGE_REST2) {
            int nextNum = stage == AntiLonTerryDungeonWorldState.STAGE_REST1 ? 2 : 3;
            finishRestAndStartNextPhase(endWorld, anchor, state);
            return "Descanso de 8 minutos saltado (Fase " + nextNum + " iniciada).";
        }
        if (stage == AntiLonTerryDungeonWorldState.STAGE_WAVE1_CLONES
                || stage == AntiLonTerryDungeonWorldState.STAGE_WAVE2_CLONES) {
            net.minecraft.util.math.Box box = createArenaCheckBox(anchor, 96.0D);
            for (LivingEntity e : endWorld.getEntitiesByClass(LivingEntity.class, box,
                    ent -> ent.isAlive() && isAntiClone(ent))) {
                e.discard();
            }
            advanceFromCloneWaveToRest(endWorld, anchor, state);
            finishRestAndStartNextPhase(endWorld, anchor, state);
            return "Oleada Anti y descanso saltados hacia la siguiente fase.";
        }
        if (state.isBossDefeated() || stage == AntiLonTerryDungeonWorldState.STAGE_DEFEATED) {
            return "Anti Lon Terry ya fue derrotado (usa Reiniciar Historia o /antilonterry reiniciar para repetir).";
        }
        return "No hay intro, oleada de clones ni descanso activo en Zona Anti (fase actual: " + stage + ").";
    }

    public static void placeBarrierShell(ServerWorld endWorld, AntiLonTerryDungeonStructure.AntiArenaAnchor anchor) {
        applyBarrierShellBlock(
                endWorld,
                anchor,
                ModBlocks.ANTI_FORCE_FIELD.getDefaultState().with(AntiForceFieldBlock.DUNGEON_BARRIER, true)
        );
    }

    public static void clearBarrierShell(ServerWorld endWorld, AntiLonTerryDungeonStructure.AntiArenaAnchor anchor) {
        applyBarrierShellBlock(endWorld, anchor, Blocks.AIR.getDefaultState());
    }

    private static void applyBarrierShellBlock(
            ServerWorld endWorld,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor,
            BlockState targetState
    ) {
        int minX = anchor.centerX() - AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN;
        int maxX = anchor.centerX() + AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN;
        int minZ = anchor.centerZ() - AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN;
        int maxZ = anchor.centerZ() + AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN;
        int wallMinX = minX - 1;
        int wallMaxX = maxX + 1;
        int wallMinZ = minZ - 1;
        int wallMaxZ = maxZ + 1;
        int yBottom = anchor.baseY() + 1;
        int yTop = anchor.baseY() + AntiLonTerryDungeonPiece.BARRIER_HEIGHT;
        int ceilY = yTop + 1;

        BlockPos.Mutable mutable = new BlockPos.Mutable();
        boolean clearing = targetState.isAir();

        // 4 paredes verticales
        for (int x = wallMinX; x <= wallMaxX; x++) {
            for (int y = yBottom; y <= yTop; y++) {
                setBarrierCell(endWorld, mutable.set(x, y, wallMinZ), targetState, clearing);
                setBarrierCell(endWorld, mutable.set(x, y, wallMaxZ), targetState, clearing);
            }
        }
        for (int z = minZ; z <= maxZ; z++) {
            for (int y = yBottom; y <= yTop; y++) {
                setBarrierCell(endWorld, mutable.set(wallMinX, y, z), targetState, clearing);
                setBarrierCell(endWorld, mutable.set(wallMaxX, y, z), targetState, clearing);
            }
        }
        // Techo de contención (impide escapar hacia arriba con élitros / tridente)
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                setBarrierCell(endWorld, mutable.set(x, ceilY, z), targetState, clearing);
            }
        }
    }

    private static void setBarrierCell(ServerWorld world, BlockPos pos, BlockState targetState, boolean onlyIfForceField) {
        if (!world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) {
            return;
        }
        BlockState existing = world.getBlockState(pos);
        if (onlyIfForceField) {
            if (existing.isOf(ModBlocks.ANTI_FORCE_FIELD)) {
                world.setBlockState(pos, targetState, Block.NOTIFY_ALL);
            }
        } else if (!existing.isOf(ModBlocks.ANTI_FORCE_FIELD) || !existing.get(AntiForceFieldBlock.DUNGEON_BARRIER)) {
            world.setBlockState(pos, targetState, Block.NOTIFY_ALL);
        }
    }

    private static void ensureBridgeWaystone(ServerWorld endWorld, AntiLonTerryDungeonStructure.AntiArenaAnchor anchor) {
        BlockPos pos = anchor.bridgeWaystonePos();
        if (endWorld.getChunkManager().getWorldChunk(pos.getX() >> 4, pos.getZ() >> 4) == null) {
            return;
        }
        if (!WaystonesIntegration.isWaystoneBlock(endWorld.getBlockState(pos).getBlock())) {
            endWorld.setBlockState(pos.down(), Blocks.PURPUR_PILLAR.getDefaultState(), Block.NOTIFY_ALL);
            WaystonesIntegration.ensureSafeZoneEntranceWaystone(
                    endWorld, pos, Direction.SOUTH, "Zona Anti - Puente"
            );
        }
    }

    public static int upgradeNearbyChunks(
            ServerWorld endWorld,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor,
            AntiLonTerryDungeonWorldState state,
            int originChunkX,
            int originChunkZ,
            int maxChunks
    ) {
        int r = AntiLonTerryDungeonStructure.CHUNK_RADIUS;
        int minCx = anchor.startChunkX() - r;
        int maxCx = anchor.startChunkX() + r;
        int minCz = anchor.startChunkZ() - r;
        int maxCz = anchor.startChunkZ() + r;
        int upgraded = 0;

        for (int ring = 0; ring <= r * 2 && upgraded < maxChunks; ring++) {
            for (int dx = -ring; dx <= ring && upgraded < maxChunks; dx++) {
                for (int dz = -ring; dz <= ring && upgraded < maxChunks; dz++) {
                    if (Math.abs(dx) != ring && Math.abs(dz) != ring) {
                        continue;
                    }
                    int cx = originChunkX + dx;
                    int cz = originChunkZ + dz;
                    if (cx < minCx || cx > maxCx || cz < minCz || cz > maxCz) {
                        continue;
                    }
                    if (state.isChunkUpgraded(cx, cz)) {
                        continue;
                    }
                    if (endWorld.getChunkManager().getWorldChunk(cx, cz) == null) {
                        continue;
                    }
                    int minX = cx << 4;
                    int minZ = cz << 4;
                    BlockBox box = new BlockBox(minX, 0, minZ, minX + 15, 145, minZ + 15);
                    AntiLonTerryDungeonPiece.generateChunkForDungeon(endWorld, box, anchor, true);
                    state.markChunkUpgraded(cx, cz);
                    upgraded++;
                }
            }
        }
        return upgraded;
    }

    private static net.minecraft.util.math.Box createArenaCheckBox(AntiLonTerryDungeonStructure.AntiArenaAnchor anchor, double pad) {
        double hs = AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN + pad;
        return new net.minecraft.util.math.Box(
                anchor.centerX() - hs,
                anchor.baseY() - 12.0D,
                anchor.centerZ() - hs,
                anchor.centerX() + hs + 1.0D,
                anchor.baseY() + AntiLonTerryDungeonPiece.BARRIER_HEIGHT + 16.0D,
                anchor.centerZ() + hs + 1.0D
        );
    }

    private static void setArenaChunksForced(
            ServerWorld endWorld,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor,
            boolean forced
    ) {
        if (endWorld == null || anchor == null || arenaChunksForced == forced) {
            return;
        }
        int cx = anchor.centerX() >> 4;
        int cz = anchor.centerZ() >> 4;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                endWorld.setChunkForced(cx + dx, cz + dz, forced);
                if (forced) {
                    endWorld.getChunk(cx + dx, cz + dz);
                }
            }
        }
        arenaChunksForced = forced;
    }

    public static void forceLoadAndUpgradeAround(ServerWorld endWorld, AntiLonTerryDungeonStructure.AntiArenaAnchor anchor, BlockPos centerPos) {
        AntiLonTerryDungeonWorldState state = AntiLonTerryDungeonWorldState.get(endWorld);
        int pcx = centerPos.getX() >> 4;
        int pcz = centerPos.getZ() >> 4;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                endWorld.getChunk(pcx + dx, pcz + dz);
            }
        }
        upgradeNearbyChunks(endWorld, anchor, state, pcx, pcz, 64);
        ensureBridgeWaystone(endWorld, anchor);
    }
}
