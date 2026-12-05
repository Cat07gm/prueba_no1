package pruebano1.modid.world;

import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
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
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.BeeFollowHelper;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.entity.ValiiUwuEntity;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Gestión de estado y lógica del sistema. */
public final class ValiiUwuManager {

    private static final Set<ValiiUwuEntity> LOADED_VALIIS = ConcurrentHashMap.newKeySet();
    private static int tickCounter = 0;

    @Nullable
    private static ServerWorld pendingForcedWorld = null;
    private static int pendingForcedCx = 0;
    private static int pendingForcedCz = 0;
    private static int pendingRecoveryTicks = 0;

    private ValiiUwuManager() {
    }

    public static void ensureLobbyValii(ServerWorld overworld) {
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
        if (state.isValiiSpawned() && !state.isValiiPendingRespawn()) {
            return;
        }

        // Sección auxiliar
        ValiiUwuEntity existingLoaded = findAnyLoadedAliveValii(server);
        if (existingLoaded != null) {
            existingLoaded.setUniqueWorldCompanion(true);
            state.setValiiLocation(
                    existingLoaded.getUuid(),
                    existingLoaded.getWorld().getRegistryKey().getValue().toString(),
                    existingLoaded.getChunkPos().x,
                    existingLoaded.getChunkPos().z
            );
            UUID followed = (existingLoaded.getMode() == ValiiUwuEntity.MODE_FOLLOW)
                    ? existingLoaded.getFollowedUuid()
                    : null;
            state.setValiiFollowingUuid(followed);
            discardAllExcept(server, existingLoaded.getUuid());
            return;
        }

        spawnAtLobbyHome(overworld, state, anchor, SpawnReason.STRUCTURE);
    }

    private static boolean spawnAtLobbyHome(
            ServerWorld overworld,
            LobbyTowerWorldState state,
            LobbyTowerManager.LobbyAnchor anchor,
            SpawnReason reason
    ) {
        Vec3d home = anchor.valiiHomePos();
        overworld.getChunk(MathHelper.floor(home.x) >> 4, MathHelper.floor(home.z) >> 4);
        ValiiUwuEntity valii = ModEntities.VALII_UWU.create(overworld, reason);
        if (valii == null) {
            return false;
        }

        float yaw = computeYawTowardSpawn(home, anchor);
        valii.setUniqueWorldCompanion(true);
        valii.anchorAt(home, yaw, ValiiUwuEntity.MODE_STAY);
        if (overworld.spawnEntity(valii)) {
            state.setValiiLocation(
                    valii.getUuid(),
                    overworld.getRegistryKey().getValue().toString(),
                    valii.getChunkPos().x,
                    valii.getChunkPos().z
            );
            state.setValiiFollowingUuid(null);
            Prueba_no1.LOGGER.info("Valii Uwu única del Lobby generada en ({}, {}, {}).", home.x, home.y, home.z);
            return true;
        }
        return false;
    }

    public static void updateTrackedLocation(ServerWorld world, ValiiUwuEntity valii) {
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
        int cx = valii.getChunkPos().x;
        int cz = valii.getChunkPos().z;
        UUID followed = (valii.getMode() == ValiiUwuEntity.MODE_FOLLOW) ? valii.getFollowedUuid() : null;

        boolean changed = !valii.getUuid().equals(state.getValiiUuid())
                || !dimId.equals(state.getValiiDim())
                || cx != state.getValiiChunkX()
                || cz != state.getValiiChunkZ()
                || !java.util.Objects.equals(followed, state.getValiiFollowingUuid())
                || state.isValiiPendingRespawn();
        if (changed) {
            state.setValiiLocation(valii.getUuid(), dimId, cx, cz);
            state.setValiiFollowingUuid(followed);
        }
    }

    public static void onValiiDeath(ServerWorld world, ValiiUwuEntity dead) {
        MinecraftServer server = world.getServer();
        if (server == null) {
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

        UUID trackedUuid = state.getValiiUuid();
        if (trackedUuid != null && !dead.getUuid().equals(trackedUuid) && !dead.isUniqueWorldCompanion()) {
            return;
        }

        UUID followedUuid = dead.getFollowedUuid();
        if (followedUuid == null) {
            followedUuid = state.getValiiFollowingUuid();
        }
        if (followedUuid != null) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(followedUuid);
            if (player != null) {
                player.sendMessage(
                        Text.literal("Valii Uwu cayó en combate y reaparecerá en la Torre del Lobby.")
                                .formatted(Formatting.LIGHT_PURPLE),
                        false
                );
            }
        }

        releasePendingForcedChunk();
        state.markValiiDeadForRespawn();
    }

    public static void onEntityLoaded(Entity entity, ServerWorld world) {
        if (!(entity instanceof ValiiUwuEntity valii) || world.isClient()) {
            return;
        }
        LOADED_VALIIS.add(valii);
        MinecraftServer server = world.getServer();
        server.execute(() -> enforceSingletonOnLoad(server, valii));
    }

    public static void onEntityUnloaded(Entity entity) {
        if (entity instanceof ValiiUwuEntity valii) {
            LOADED_VALIIS.remove(valii);
        }
    }

    private static void enforceSingletonOnLoad(MinecraftServer server, ValiiUwuEntity loaded) {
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

        UUID trackedUuid = state.getValiiUuid();
        if (state.isValiiSpawned() && trackedUuid != null && !state.isValiiPendingRespawn()) {
            if (!loaded.getUuid().equals(trackedUuid)) {
                loaded.discard();
            } else {
                loaded.setUniqueWorldCompanion(true);
            }
            return;
        }

        if (state.isValiiPendingRespawn()) {
            // La única válida al reaparecer es la que genera el Lobby
            if (!loaded.isUniqueWorldCompanion()) {
                loaded.discard();
            }
            return;
        }

        // Sección auxiliar
        loaded.setUniqueWorldCompanion(true);
        updateTrackedLocation((ServerWorld) loaded.getWorld(), loaded);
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
        if (state.isDisabled() || !state.isPlaced()) {
            releasePendingForcedChunk();
            return;
        }

        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
        if (anchor == null) {
            releasePendingForcedChunk();
            return;
        }

        if (state.isValiiPendingRespawn() || !state.isValiiSpawned() || state.getValiiUuid() == null) {
            releasePendingForcedChunk();
            discardAllExcept(server, null);
            spawnAtLobbyHome(overworld, state, anchor, SpawnReason.STRUCTURE);
            return;
        }

        UUID trackedUuid = state.getValiiUuid();
        ValiiUwuEntity activeValii = findLoadedValii(server, trackedUuid);

        if (activeValii != null) {
            releasePendingForcedChunk();
            activeValii.setUniqueWorldCompanion(true);
            discardAllExcept(server, trackedUuid);
            if (activeValii.getMode() == ValiiUwuEntity.MODE_FOLLOW && activeValii.getFollowedUuid() != null) {
                ServerPlayerEntity followedPlayer = server.getPlayerManager().getPlayer(activeValii.getFollowedUuid());
                if (followedPlayer != null
                        && followedPlayer.isAlive()
                        && !followedPlayer.isSpectator()
                        && followedPlayer.getServerWorld() != activeValii.getWorld()
                        && !StoryNpcManager.isHeldInScene(activeValii.getUuid(), activeValii.getWorld())) {
                    teleportToPlayerSide(activeValii, followedPlayer);
                }
            }
            return;
        }

        // Sección auxiliar
        discardAllExcept(server, trackedUuid);

        // Mantenimiento periódico de chunks
        UUID followingUuid = state.getValiiFollowingUuid();
        if (followingUuid == null) {
            releasePendingForcedChunk();
            return;
        }
        ServerPlayerEntity followedPlayer = server.getPlayerManager().getPlayer(followingUuid);
        if (followedPlayer == null || !followedPlayer.isAlive() || followedPlayer.isSpectator()) {
            releasePendingForcedChunk();
            return;
        }

        ServerWorld trackedWorld = resolveWorld(server, state.getValiiDim());
        if (trackedWorld != null) {
            int cx = state.getValiiChunkX();
            int cz = state.getValiiChunkZ();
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

            ValiiUwuEntity recovered = findLoadedValii(server, trackedUuid);
            if (recovered != null) {
                teleportToPlayerSide(recovered, followedPlayer);
                releasePendingForcedChunk();
                return;
            }
        }

        // Sección auxiliar
        if (pendingRecoveryTicks >= 12) {
            releasePendingForcedChunk();
            discardAllExcept(server, null);
            ServerWorld targetWorld = followedPlayer.getServerWorld();
            Vec3d spot = BeeFollowHelper.computeNaturalFollowSpot(targetWorld, followedPlayer, null);
            ValiiUwuEntity replacement = ModEntities.VALII_UWU.create(targetWorld, SpawnReason.COMMAND);
            if (replacement != null) {
                replacement.setUniqueWorldCompanion(true);
                replacement.refreshPositionAndAngles(spot.x, spot.y, spot.z, followedPlayer.getYaw(), 0.0F);
                replacement.startFollowing(followedPlayer);
                if (targetWorld.spawnEntity(replacement)) {
                    state.setValiiLocation(
                            replacement.getUuid(),
                            targetWorld.getRegistryKey().getValue().toString(),
                            replacement.getChunkPos().x,
                            replacement.getChunkPos().z
                    );
                    state.setValiiFollowingUuid(followedPlayer.getUuid());
                }
            } else {
                spawnAtLobbyHome(overworld, state, anchor, SpawnReason.STRUCTURE);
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
        ValiiUwuEntity existing = state.getValiiUuid() != null ? findLoadedValii(server, state.getValiiUuid()) : null;
        if (existing == null && state.isValiiSpawned() && !state.isValiiPendingRespawn()) {
            ServerWorld tracked = resolveWorld(server, state.getValiiDim());
            if (tracked != null) {
                tracked.getChunk(state.getValiiChunkX(), state.getValiiChunkZ());
                existing = findLoadedValii(server, state.getValiiUuid());
            }
        }

        if (existing != null) {
            return returnToLobby(existing, server);
        }

        discardAllExcept(server, null);
        return spawnAtLobbyHome(overworld, state, anchor, SpawnReason.COMMAND);
    }

    public static boolean returnToLobby(ValiiUwuEntity valii, @Nullable MinecraftServer server) {
        if (server == null) {
            return false;
        }
        ServerWorld overworld = server.getOverworld();
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
        if (overworld == null || anchor == null) {
            return false;
        }
        Vec3d home = anchor.valiiHomePos();
        float yaw = computeYawTowardSpawn(home, anchor);
        overworld.getChunk(MathHelper.floor(home.x) >> 4, MathHelper.floor(home.z) >> 4);

        UUID valiiId = valii.getUuid();
        if (valii.getWorld() != overworld) {
            valii.teleport(overworld, home.x, home.y, home.z, Set.of(), yaw, 0.0F, false);
            Entity moved = overworld.getEntity(valiiId);
            if (moved instanceof ValiiUwuEntity mv && mv.isAlive()) {
                valii = mv;
            }
        }
        valii.setUniqueWorldCompanion(true);
        valii.anchorAt(home, yaw, ValiiUwuEntity.MODE_STAY);
        updateTrackedLocation(overworld, valii);
        overworld.playSound(
                null, home.x, home.y, home.z,
                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                SoundCategory.NEUTRAL, 0.65F, 1.25F
        );
        return true;
    }

    public static void clearServerCaches() {
        tickCounter = 0;
        LOADED_VALIIS.clear();
        releasePendingForcedChunk();
    }

    private static void releasePendingForcedChunk() {
        if (pendingForcedWorld != null) {
            pendingForcedWorld.setChunkForced(pendingForcedCx, pendingForcedCz, false);
            pendingForcedWorld = null;
        }
        pendingRecoveryTicks = 0;
    }

    private static void teleportToPlayerSide(ValiiUwuEntity valii, ServerPlayerEntity player) {
        UUID id = valii.getUuid();
        ServerWorld targetWorld = player.getServerWorld();
        Vec3d spot = BeeFollowHelper.computeNaturalFollowSpot(targetWorld, player, valii);
        targetWorld.getChunk(MathHelper.floor(spot.x) >> 4, MathHelper.floor(spot.z) >> 4);
        double dx = player.getX() - spot.x;
        double dz = player.getZ() - spot.z;
        float yaw = (float) (MathHelper.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        valii.getNavigation().stop();
        valii.setTarget(null);
        valii.setAttacker(null);
        valii.teleport(targetWorld, spot.x, spot.y, spot.z, Set.of(), yaw, 0.0F, false);
        Entity moved = targetWorld.getEntity(id);
        if (moved instanceof ValiiUwuEntity mv && mv.isAlive()) {
            valii = mv;
        }
        valii.setVelocity(Vec3d.ZERO);
        valii.fallDistance = 0.0F;
        updateTrackedLocation(targetWorld, valii);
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
        if (state.isDisabled() || !state.isValiiSpawned() || state.getValiiUuid() == null) {
            return false;
        }
        UUID trackedUuid = state.getValiiUuid();
        ValiiUwuEntity active = findLoadedValii(server, trackedUuid);
        if (active != null) {
            if (active.getMode() == ValiiUwuEntity.MODE_FOLLOW
                    && player.getUuid().equals(active.getFollowedUuid())
                    && !StoryNpcManager.isHeldInScene(active.getUuid(), active.getWorld())) {
                teleportToPlayerSide(active, player);
                releasePendingForcedChunk();
            }
            return false;
        }
        if (!player.getUuid().equals(state.getValiiFollowingUuid())) {
            return false;
        }
        ServerWorld trackedWorld = resolveWorld(server, state.getValiiDim());
        if (trackedWorld != null) {
            int cx = state.getValiiChunkX();
            int cz = state.getValiiChunkZ();
            if (pendingForcedWorld != trackedWorld || pendingForcedCx != cx || pendingForcedCz != cz) {
                releasePendingForcedChunk();
                trackedWorld.setChunkForced(cx, cz, true);
                trackedWorld.getChunk(cx, cz);
                pendingForcedWorld = trackedWorld;
                pendingForcedCx = cx;
                pendingForcedCz = cz;
                pendingRecoveryTicks = 0;
            }
            ValiiUwuEntity recovered = findLoadedValii(server, trackedUuid);
            if (recovered != null) {
                teleportToPlayerSide(recovered, player);
                releasePendingForcedChunk();
                return false;
            }
        }
        return true;
    }

    @Nullable
    public static ValiiUwuEntity findOrLoadValiiForScene(@Nullable MinecraftServer server) {
        if (server == null || server.getOverworld() == null) {
            return null;
        }
        ServerWorld overworld = server.getOverworld();
        LobbyTowerWorldState state = LobbyTowerWorldState.get(overworld);
        UUID trackedUuid = state.getValiiUuid();
        ValiiUwuEntity found = findLoadedValii(server, trackedUuid);
        if (found != null) {
            return found;
        }
        if (state.isValiiSpawned() && trackedUuid != null) {
            ServerWorld trackedWorld = resolveWorld(server, state.getValiiDim());
            if (trackedWorld != null) {
                trackedWorld.getChunk(state.getValiiChunkX(), state.getValiiChunkZ());
                found = findLoadedValii(server, trackedUuid);
                if (found != null) {
                    return found;
                }
            }
        }
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
        if (anchor != null) {
            Vec3d home = anchor.valiiHomePos();
            overworld.getChunk(MathHelper.floor(home.x) >> 4, MathHelper.floor(home.z) >> 4);
            if (trackedUuid != null) {
                found = findLoadedValii(server, trackedUuid);
                if (found != null) {
                    return found;
                }
            }
        }
        return findAnyLoadedAliveValii(server);
    }

    @Nullable
    private static ValiiUwuEntity findLoadedValii(MinecraftServer server, @Nullable UUID uuid) {
        if (uuid == null) {
            return null;
        }
        for (ValiiUwuEntity valii : LOADED_VALIIS) {
            if (valii.isAlive()
                    && !valii.isRemoved()
                    && valii.getWorld() instanceof ServerWorld sw
                    && sw.getServer() == server
                    && uuid.equals(valii.getUuid())) {
                return valii;
            }
        }
        for (ServerWorld world : server.getWorlds()) {
            Entity entity = world.getEntity(uuid);
            if (entity instanceof ValiiUwuEntity valii && valii.isAlive()) {
                return valii;
            }
        }
        return null;
    }

    @Nullable
    private static ValiiUwuEntity findAnyLoadedAliveValii(MinecraftServer server) {
        for (ValiiUwuEntity valii : LOADED_VALIIS) {
            if (valii.isAlive()
                    && !valii.isRemoved()
                    && valii.getWorld() instanceof ServerWorld sw
                    && sw.getServer() == server) {
                return valii;
            }
        }
        return null;
    }

    private static void discardAllExcept(MinecraftServer server, @Nullable UUID keepUuid) {
        for (ValiiUwuEntity other : LOADED_VALIIS) {
            if (!other.isRemoved()
                    && other.getWorld() instanceof ServerWorld sw
                    && sw.getServer() == server
                    && (keepUuid == null || !other.getUuid().equals(keepUuid))) {
                other.discard();
            }
        }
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

    private static float computeYawTowardSpawn(Vec3d pos, LobbyTowerManager.LobbyAnchor anchor) {
        double sx = anchor.spawnPos().getX() + 0.5D;
        double sz = anchor.spawnPos().getZ() + 0.5D;
        double dx = sx - pos.x;
        double dz = sz - pos.z;
        return (float) (MathHelper.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
    }
}
