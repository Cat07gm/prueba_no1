package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModSounds;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.BeeFollowHelper;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.entity.PibbleDialogues;
import pruebano1.modid.entity.PibbleEntity;
import pruebano1.modid.network.PibbleActionPayload;
import pruebano1.modid.network.PibbleDialoguePayload;
import pruebano1.modid.network.PibbleOpenMenuPayload;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PibbleManager {

    private static final Set<PibbleEntity> LOADED_PIBBLES = ConcurrentHashMap.newKeySet();
    private static int tickCounter = 0;

    @Nullable
    private static ServerWorld pendingForcedWorld = null;
    private static int pendingForcedCx = 0;
    private static int pendingForcedCz = 0;
    private static int pendingRecoveryTicks = 0;

    private PibbleManager() {
    }

    public static void ensureLobbyPibble(ServerWorld overworld) {
        if (overworld == null || overworld.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        MinecraftServer server = overworld.getServer();
        LobbyTowerWorldState state = LobbyTowerWorldState.get(overworld);
        if (state.isDisabled() || !state.isPlaced()) {
            return;
        }
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
        if (anchor == null) {
            return;
        }
        if (state.isPibbleSpawned()) {
            return;
        }

        Vec3d home = anchor.pibbleHomePos();
        overworld.getChunk(MathHelper.floor(home.x) >> 4, MathHelper.floor(home.z) >> 4);
        PibbleEntity pibble = ModEntities.PIBBLE.create(overworld, SpawnReason.STRUCTURE);
        if (pibble == null) {
            return;
        }

        float yaw = computeYawTowardSpawn(home, anchor);
        pibble.setUniqueWorldGuide(true);
        pibble.anchorAt(home, yaw, PibbleEntity.MODE_LOBBY_WAIT);
        if (overworld.spawnEntity(pibble)) {
            state.setPibbleLocation(
                    pibble.getUuid(),
                    overworld.getRegistryKey().getValue().toString(),
                    pibble.getChunkPos().x,
                    pibble.getChunkPos().z
            );
            state.setPibbleFollowingUuid(null);
            Prueba_no1.LOGGER.info("Pibble guía del Lobby generado en ({}, {}, {}).", home.x, home.y, home.z);
        }
    }

    public static void updateTrackedLocation(ServerWorld world, PibbleEntity pibble) {
        MinecraftServer server = world.getServer();
        if (server == null) {
            return;
        }
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return;
        }
        LobbyTowerWorldState state = LobbyTowerWorldState.get(overworld);
        String dimId = world.getRegistryKey().getValue().toString();
        int cx = pibble.getChunkPos().x;
        int cz = pibble.getChunkPos().z;
        UUID followed = (pibble.getMode() == PibbleEntity.MODE_FOLLOW) ? pibble.getFollowedUuid() : null;

        boolean changed = !pibble.getUuid().equals(state.getPibbleUuid())
                || !dimId.equals(state.getPibbleDim())
                || cx != state.getPibbleChunkX()
                || cz != state.getPibbleChunkZ()
                || !java.util.Objects.equals(followed, state.getPibbleFollowingUuid());
        if (changed) {
            state.setPibbleLocation(pibble.getUuid(), dimId, cx, cz);
            state.setPibbleFollowingUuid(followed);
        }
    }

    public static void tick(MinecraftServer server) {
        if (++tickCounter < 10) {
            return;
        }
        tickCounter = 0;

        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return;
        }
        LobbyTowerWorldState state = LobbyTowerWorldState.get(overworld);
        if (!state.isPibbleSpawned() || state.getPibbleUuid() == null) {
            releasePendingForcedChunk();
            return;
        }

        UUID trackedUuid = state.getPibbleUuid();
        PibbleEntity activeGuide = findLoadedGuide(server, trackedUuid);

        if (activeGuide != null) {
            releasePendingForcedChunk();
            for (PibbleEntity other : LOADED_PIBBLES) {
                if (!other.isRemoved()
                        && other.getWorld() instanceof ServerWorld otherWorld
                        && otherWorld.getServer() == server
                        && other.isUniqueWorldGuide()
                        && !other.getUuid().equals(trackedUuid)) {
                    other.discard();
                }
            }
            if (activeGuide.getMode() == PibbleEntity.MODE_FOLLOW && activeGuide.getFollowedUuid() != null) {
                ServerPlayerEntity followedPlayer = server.getPlayerManager().getPlayer(activeGuide.getFollowedUuid());
                if (followedPlayer != null
                        && followedPlayer.isAlive()
                        && !followedPlayer.isSpectator()
                        && followedPlayer.getServerWorld() != activeGuide.getWorld()
                        && !StoryNpcManager.isHeldInScene(activeGuide.getUuid(), activeGuide.getWorld())) {
                    teleportToPlayerShoulder(activeGuide, followedPlayer);
                }
            }
            return;
        }

        UUID followingUuid = state.getPibbleFollowingUuid();
        if (followingUuid == null) {
            releasePendingForcedChunk();
            return;
        }
        ServerPlayerEntity followedPlayer = server.getPlayerManager().getPlayer(followingUuid);
        if (followedPlayer == null || !followedPlayer.isAlive() || followedPlayer.isSpectator()) {
            releasePendingForcedChunk();
            return;
        }

        ServerWorld trackedWorld = resolveWorld(server, state.getPibbleDim());
        if (trackedWorld != null) {
            int cx = state.getPibbleChunkX();
            int cz = state.getPibbleChunkZ();
            if (pendingForcedWorld != trackedWorld || pendingForcedCx != cx || pendingForcedCz != cz) {
                releasePendingForcedChunk();
                trackedWorld.setChunkForced(cx, cz, true);
                trackedWorld.getChunk(cx, cz);
                pendingForcedWorld = trackedWorld;
                pendingForcedCx = cx;
                pendingForcedCz = cz;
                pendingRecoveryTicks = 0;
            } else {
                pendingRecoveryTicks++;
            }

            PibbleEntity recovered = findLoadedGuide(server, trackedUuid);
            if (recovered != null) {
                teleportToPlayerShoulder(recovered, followedPlayer);
                releasePendingForcedChunk();
                return;
            }
        }

        if (pendingRecoveryTicks >= 4) {
            releasePendingForcedChunk();
            ServerWorld targetWorld = followedPlayer.getServerWorld();
            Vec3d spot = BeeFollowHelper.computeNaturalFollowSpot(targetWorld, followedPlayer, null);
            PibbleEntity replacement = ModEntities.PIBBLE.create(targetWorld, SpawnReason.COMMAND);
            if (replacement != null) {
                replacement.setUniqueWorldGuide(true);
                replacement.refreshPositionAndAngles(spot.x, spot.y, spot.z, followedPlayer.getYaw(), 0.0F);
                replacement.startFollowing(followedPlayer);
                if (targetWorld.spawnEntity(replacement)) {
                    state.setPibbleLocation(
                            replacement.getUuid(),
                            targetWorld.getRegistryKey().getValue().toString(),
                            replacement.getChunkPos().x,
                            replacement.getChunkPos().z
                    );
                    state.setPibbleFollowingUuid(followedPlayer.getUuid());
                }
            }
        }
    }

    public static void onEntityLoaded(Entity entity) {
        if (entity instanceof PibbleEntity pibble) {
            LOADED_PIBBLES.add(pibble);
            if (pibble.getWorld() instanceof ServerWorld world && !world.isClient()) {
                MinecraftServer server = world.getServer();
                if (server != null) {
                    server.execute(() -> enforceSingletonOnLoad(server, pibble));
                }
            }
        }
    }

    private static void enforceSingletonOnLoad(MinecraftServer server, PibbleEntity loaded) {
        if (!loaded.isAlive() || loaded.isRemoved()) {
            return;
        }
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return;
        }
        LobbyTowerWorldState state = LobbyTowerWorldState.get(overworld);
        if (state.isDisabled()) {
            return;
        }
        UUID trackedUuid = state.getPibbleUuid();
        if (state.isPibbleSpawned() && trackedUuid != null) {
            if (!loaded.getUuid().equals(trackedUuid)) {
                loaded.discard();
            } else {
                loaded.setUniqueWorldGuide(true);
            }
        }
    }

    public static void onEntityUnloaded(Entity entity) {
        if (entity instanceof PibbleEntity pibble) {
            LOADED_PIBBLES.remove(pibble);
        }
    }

    public static void clearServerCaches() {
        tickCounter = 0;
        LOADED_PIBBLES.clear();
        releasePendingForcedChunk();
    }

    private static void releasePendingForcedChunk() {
        if (pendingForcedWorld != null) {
            pendingForcedWorld.setChunkForced(pendingForcedCx, pendingForcedCz, false);
            pendingForcedWorld = null;
        }
        pendingRecoveryTicks = 0;
    }

    public static void openMenuFor(ServerPlayerEntity player, PibbleEntity pibble) {
        DungeonProgressionState.recordEntityDiscoveredForPlayer(player, "entity_pibble");
        MinecraftServer server = player.getServer();
        StoryProgressionState story = StoryProgressionState.get(server);
        if (StoryDialogueManager.shouldRunStoryOrBlockMenu(player, pibble, "pibble", "Pibble")) {
            if (story != null && story.hasNpcBeenTalkedTo("pibble") && server != null && server.getOverworld() != null) {
                LobbyTowerWorldState.get(server.getOverworld()).markIntroRead(player.getUuid());
            }
            return;
        }
        boolean lobbyAvailable = LobbyTowerManager.getAnchor(server) != null;
        boolean hasPendingPibbleStep = story != null && "pibble".equals(story.getCurrentStep().getExpectedNpcKey());
        boolean introCompleted = false;
        if (!hasPendingPibbleStep && server != null && server.getOverworld() != null) {
            introCompleted = LobbyTowerWorldState.get(server.getOverworld()).hasReadIntro(player.getUuid())
                    || (story != null && story.hasNpcBeenTalkedTo("pibble"));
        }
        boolean followingViewer = pibble.getMode() == PibbleEntity.MODE_FOLLOW
                && player.getUuid().equals(pibble.getFollowedUuid());
        int allyLevel = AllyProgressionManager.getAllyLevel(server, "pibble");
        long cooldownSec = AllyProgressionManager.getRescueCooldownTicksRemainingForPlayer(server, player.getUuid(), "pibble") / 20L;
        long aidCooldownSec = AllyProgressionManager.getAidCooldownSecondsRemaining(server, player.getUuid(), "pibble");
        ServerPlayNetworking.send(player, new PibbleOpenMenuPayload(
                pibble.getId(),
                pibble.getMode(),
                followingViewer,
                pibble.getFollowedName(),
                lobbyAvailable,
                introCompleted,
                allyLevel,
                cooldownSec,
                aidCooldownSec
        ));
    }

    public static void handleAction(ServerPlayerEntity player, PibbleActionPayload payload) {
        ServerWorld world = player.getServerWorld();
        Entity target = world.getEntityById(payload.entityId());
        if (!(target instanceof PibbleEntity pibble) || !pibble.isAlive()) {
            return;
        }
        if (player.squaredDistanceTo(pibble) > 12.0D * 12.0D) {
            return;
        }
        if (StoryDialogueManager.isPlayerInStoryBox(player)) {
            return;
        }

        MinecraftServer server = player.getServer();
        switch (payload.action()) {
            case PibbleActionPayload.ACTION_FOLLOW -> {
                pibble.startFollowing(player);
                if (pibble.isUniqueWorldGuide()) {
                    updateTrackedLocation(world, pibble);
                }
                world.playSound(null, pibble.getX(), pibble.getY(), pibble.getZ(),
                        ModSounds.PIBBLE_INTERACT, SoundCategory.NEUTRAL, 0.7F, 1.15F);
                player.sendMessage(
                        Text.literal("Pibble ahora te está siguiendo.").formatted(Formatting.AQUA),
                        true
                );
            }
            case PibbleActionPayload.ACTION_STAY -> {
                pibble.stayHere();
                if (pibble.isUniqueWorldGuide()) {
                    updateTrackedLocation(world, pibble);
                }
                world.playSound(null, pibble.getX(), pibble.getY(), pibble.getZ(),
                        ModSounds.PIBBLE_INTERACT, SoundCategory.NEUTRAL, 0.65F, 0.92F);
                player.sendMessage(
                        Text.literal("Pibble esperará aquí.").formatted(Formatting.YELLOW),
                        true
                );
            }
            case PibbleActionPayload.ACTION_WANDER -> {
                pibble.startWandering();
                if (pibble.isUniqueWorldGuide()) {
                    updateTrackedLocation(world, pibble);
                }
                world.playSound(null, pibble.getX(), pibble.getY(), pibble.getZ(),
                        ModSounds.PIBBLE_INTERACT, SoundCategory.NEUTRAL, 0.7F, 1.05F);
                player.sendMessage(
                        Text.literal("Pibble paseará por el área.").formatted(Formatting.GREEN),
                        true
                );
            }
            case PibbleActionPayload.ACTION_RETURN_LOBBY -> {
                if (returnToLobby(pibble, server)) {
                    player.sendMessage(
                            Text.literal("Pibble regresó a la azotea del Lobby.").formatted(Formatting.LIGHT_PURPLE),
                            true
                    );
                }
            }
            case PibbleActionPayload.ACTION_TALK_CURRENT -> {
                StoryDialogueManager.playProgressiveNpcChatFromMenu(player, pibble, "pibble");
            }
            case PibbleActionPayload.ACTION_START_DIALOGUE -> {
                if (PibbleDialogues.ID_INTRO.equals(payload.dialogueId())) {
                    StoryDialogueManager.playProgressiveNpcChatFromMenu(player, pibble, "pibble");
                    return;
                }
                PibbleDialogues.DialogueScript script = PibbleDialogues.resolveScript(server, payload.dialogueId());
                if (script.assignedStage() != null) {
                    DungeonProgressionState.assignCurrentOrStageMission(server, script.assignedStage());
                }
                ServerPlayNetworking.send(player, new PibbleDialoguePayload(
                        "Pibble",
                        script.title(),
                        script.lines(),
                        script.ticksPerLine()
                ));
            }
            case PibbleActionPayload.ACTION_UPGRADE_LEVEL -> {
                AllyProgressionManager.tryUpgradeAllyByMenu(player, pibble, "pibble", "Pibble");
            }
            case PibbleActionPayload.ACTION_RECOVER_LOOT -> {
                AllyProgressionManager.tryManualRecoverLostLoot(player, pibble, "pibble", "Pibble");
            }
            case PibbleActionPayload.ACTION_GUIDE_KIT -> {
                NpcDialogueScripts.executeNpcAid(player, pibble, "pibble");
            }
            default -> {
            }
        }
    }

    public static boolean summonOrRecoverToLobby(ServerWorld overworld) {
        MinecraftServer server = overworld.getServer();
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
        if (anchor == null) {
            return false;
        }
        LobbyTowerWorldState state = LobbyTowerWorldState.get(overworld);
        Vec3d home = anchor.pibbleHomePos();
        float yaw = computeYawTowardSpawn(home, anchor);

        PibbleEntity existing = state.getPibbleUuid() != null ? findLoadedGuide(server, state.getPibbleUuid()) : null;
        if (existing == null && state.isPibbleSpawned()) {
            ServerWorld tracked = resolveWorld(server, state.getPibbleDim());
            if (tracked != null) {
                tracked.getChunk(state.getPibbleChunkX(), state.getPibbleChunkZ());
                existing = findLoadedGuide(server, state.getPibbleUuid());
            }
        }

        if (existing != null) {
            return returnToLobby(existing, server);
        }

        overworld.getChunk(MathHelper.floor(home.x) >> 4, MathHelper.floor(home.z) >> 4);
        PibbleEntity pibble = ModEntities.PIBBLE.create(overworld, SpawnReason.COMMAND);
        if (pibble == null) {
            return false;
        }
        pibble.setUniqueWorldGuide(true);
        pibble.anchorAt(home, yaw, PibbleEntity.MODE_LOBBY_WAIT);
        if (!overworld.spawnEntity(pibble)) {
            return false;
        }
        state.setPibbleLocation(
                pibble.getUuid(),
                overworld.getRegistryKey().getValue().toString(),
                pibble.getChunkPos().x,
                pibble.getChunkPos().z
        );
        state.setPibbleFollowingUuid(null);
        return true;
    }

    private static boolean returnToLobby(PibbleEntity pibble, @Nullable MinecraftServer server) {
        if (server == null) {
            return false;
        }
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return false;
        }
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
        Vec3d home;
        float yaw;
        if (anchor != null) {
            home = anchor.pibbleHomePos();
            yaw = computeYawTowardSpawn(home, anchor);
        } else {
            BlockPos spawn = overworld.getSpawnPos();
            home = new Vec3d(spawn.getX() + 1.5D, spawn.getY() + 2.0D, spawn.getZ() + 1.5D);
            yaw = 0.0F;
        }
        overworld.getChunk(MathHelper.floor(home.x) >> 4, MathHelper.floor(home.z) >> 4);

        UUID id = pibble.getUuid();
        if (pibble.getWorld() != overworld) {
            pibble.teleport(overworld, home.x, home.y, home.z, Set.of(), yaw, 0.0F, false);
            Entity moved = overworld.getEntity(id);
            if (moved instanceof PibbleEntity mp && mp.isAlive()) {
                pibble = mp;
            }
        }
        pibble.anchorAt(home, yaw, PibbleEntity.MODE_LOBBY_WAIT);
        if (pibble.isUniqueWorldGuide()) {
            updateTrackedLocation(overworld, pibble);
        }
        overworld.playSound(null, home.x, home.y, home.z, ModSounds.PIBBLE_INTERACT, SoundCategory.NEUTRAL, 0.7F, 1.05F);
        return true;
    }

    private static void teleportToPlayerShoulder(PibbleEntity pibble, ServerPlayerEntity player) {
        UUID id = pibble.getUuid();
        ServerWorld targetWorld = player.getServerWorld();
        Vec3d spot = BeeFollowHelper.computeNaturalFollowSpot(targetWorld, player, pibble);
        targetWorld.getChunk(MathHelper.floor(spot.x) >> 4, MathHelper.floor(spot.z) >> 4);
        double dx = player.getX() - spot.x;
        double dz = player.getZ() - spot.z;
        float yaw = (float) (MathHelper.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        pibble.getNavigation().stop();
        pibble.teleport(targetWorld, spot.x, spot.y, spot.z, Set.of(), yaw, 0.0F, false);
        Entity moved = targetWorld.getEntity(id);
        if (moved instanceof PibbleEntity mp && mp.isAlive()) {
            pibble = mp;
        }
        pibble.setVelocity(Vec3d.ZERO);
        pibble.fallDistance = 0.0F;
        updateTrackedLocation(targetWorld, pibble);
    }

    public static boolean recallFollowerToRespawnedPlayer(@Nullable ServerPlayerEntity player) {
        if (player == null || player.getServer() == null || !player.isAlive() || player.isSpectator()) {
            return false;
        }
        MinecraftServer server = player.getServer();
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return false;
        }
        LobbyTowerWorldState state = LobbyTowerWorldState.get(overworld);
        if (state.isDisabled() || !state.isPibbleSpawned() || state.getPibbleUuid() == null) {
            return false;
        }
        UUID trackedUuid = state.getPibbleUuid();
        PibbleEntity active = findLoadedGuide(server, trackedUuid);
        if (active != null) {
            if (active.getMode() == PibbleEntity.MODE_FOLLOW
                    && player.getUuid().equals(active.getFollowedUuid())
                    && !StoryNpcManager.isHeldInScene(active.getUuid(), active.getWorld())) {
                teleportToPlayerShoulder(active, player);
                releasePendingForcedChunk();
            }
            return false;
        }
        if (!player.getUuid().equals(state.getPibbleFollowingUuid())) {
            return false;
        }
        ServerWorld trackedWorld = resolveWorld(server, state.getPibbleDim());
        if (trackedWorld != null) {
            int cx = state.getPibbleChunkX();
            int cz = state.getPibbleChunkZ();
            if (pendingForcedWorld != trackedWorld || pendingForcedCx != cx || pendingForcedCz != cz) {
                releasePendingForcedChunk();
                trackedWorld.setChunkForced(cx, cz, true);
                trackedWorld.getChunk(cx, cz);
                pendingForcedWorld = trackedWorld;
                pendingForcedCx = cx;
                pendingForcedCz = cz;
                pendingRecoveryTicks = 0;
            }
            PibbleEntity recovered = findLoadedGuide(server, trackedUuid);
            if (recovered != null) {
                teleportToPlayerShoulder(recovered, player);
                releasePendingForcedChunk();
                return false;
            }
        }
        return true;
    }

    @Nullable
    public static PibbleEntity findOrLoadGuideForScene(@Nullable MinecraftServer server) {
        if (server == null || server.getOverworld() == null) {
            return null;
        }
        ServerWorld overworld = server.getOverworld();
        LobbyTowerWorldState state = LobbyTowerWorldState.get(overworld);
        UUID trackedUuid = state.getPibbleUuid();
        PibbleEntity found = findLoadedGuide(server, trackedUuid);
        if (found != null) {
            return found;
        }
        if (state.isPibbleSpawned() && trackedUuid != null) {
            ServerWorld trackedWorld = resolveWorld(server, state.getPibbleDim());
            if (trackedWorld != null) {
                trackedWorld.getChunk(state.getPibbleChunkX(), state.getPibbleChunkZ());
                found = findLoadedGuide(server, trackedUuid);
                if (found != null) {
                    return found;
                }
            }
        }
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
        if (anchor != null) {
            Vec3d home = anchor.pibbleHomePos();
            overworld.getChunk(MathHelper.floor(home.x) >> 4, MathHelper.floor(home.z) >> 4);
            if (trackedUuid != null) {
                found = findLoadedGuide(server, trackedUuid);
                if (found != null) {
                    return found;
                }
            }
        }
        return findAnyLoadedAliveGuide(server);
    }

    @Nullable
    public static PibbleEntity findAnyLoadedAliveGuide(@Nullable MinecraftServer server) {
        if (server == null) {
            return null;
        }
        for (PibbleEntity p : LOADED_PIBBLES) {
            if (p.isAlive() && !p.isRemoved() && p.getWorld() instanceof ServerWorld sw
                    && sw.getServer() == server && p.isUniqueWorldGuide()) {
                return p;
            }
        }
        return null;
    }

    @Nullable
    private static PibbleEntity findLoadedGuide(MinecraftServer server, @Nullable UUID uuid) {
        if (uuid == null) {
            return null;
        }
        for (PibbleEntity pibble : LOADED_PIBBLES) {
            if (pibble.isAlive()
                    && !pibble.isRemoved()
                    && pibble.getWorld() instanceof ServerWorld sw
                    && sw.getServer() == server
                    && uuid.equals(pibble.getUuid())) {
                return pibble;
            }
        }
        for (ServerWorld world : server.getWorlds()) {
            Entity entity = world.getEntity(uuid);
            if (entity instanceof PibbleEntity pibble && pibble.isAlive()) {
                return pibble;
            }
        }
        return null;
    }

    @Nullable
    private static ServerWorld resolveWorld(MinecraftServer server, @Nullable String dimId) {
        if (dimId == null || dimId.isEmpty()) {
            return server.getOverworld();
        }
        Identifier id = Identifier.tryParse(dimId);
        if (id == null) {
            return server.getOverworld();
        }
        return server.getWorld(RegistryKey.of(RegistryKeys.WORLD, id));
    }

    private static float computeYawTowardSpawn(Vec3d pibblePos, LobbyTowerManager.LobbyAnchor anchor) {
        double sx = anchor.spawnPos().getX() + 0.5D;
        double sz = anchor.spawnPos().getZ() + 0.5D;
        double dx = sx - pibblePos.x;
        double dz = sz - pibblePos.z;
        return (float) (MathHelper.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
    }
}
