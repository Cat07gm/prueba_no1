package pruebano1.modid.world;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.structure.StructureStart;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.gen.structure.Structure;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.ModSounds;
import pruebano1.modid.entity.AmloAllyEntity;
import pruebano1.modid.entity.CharlieKirkAllyEntity;
import pruebano1.modid.entity.ChurrumaisEntity;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.entity.PibbleEntity;
import pruebano1.modid.entity.RoqueEntity;
import pruebano1.modid.entity.TonyFase3Entity;
import pruebano1.modid.entity.ValiiUwuEntity;
import pruebano1.modid.entity.ZioxEntity;
import pruebano1.modid.network.CompanionActionPayload;
import pruebano1.modid.world.StoryProgressionState.StoryStep;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * Gestor de NPCs únicos de historia y aliados permanentes:
 * - Roque (azotea del Lobby)
 * - Churrumais único en la primera aldea israelita descubierta + devolución al casino Draftea
 * - Ziox rescatado en Isla Penstein -> Lobby -> muerte permanente en Zona Anti
 * - Charlie Kirk Aliado y AMLO Aliado con seguimiento, modo paseo, Lobby respawn y menú Valii-Uwu
 */
public final class StoryNpcManager {

    private static final Box WHOLE_WORLD_SEARCH = new Box(
            -30_000_000.0D, -2048.0D, -30_000_000.0D,
            30_000_000.0D, 2048.0D, 30_000_000.0D
    );

    private static int tickCounter = 0;
    private static final CompanionFollowTrack CHARLIE_TRACK = new CompanionFollowTrack();
    private static final CompanionFollowTrack AMLO_TRACK = new CompanionFollowTrack();

    private static final class CompanionFollowTrack {
        @Nullable
        RegistryKey<World> lastWorldKey = null;
        int lastCx = 0;
        int lastCz = 0;
        @Nullable
        UUID followedUuid = null;
        @Nullable
        ServerWorld forcedWorld = null;
        int forcedCx = 0;
        int forcedCz = 0;
        int recoveryAttempts = 0;

        void recordLoaded(PathAwareEntity entity, @Nullable UUID followedUuid) {
            this.lastWorldKey = entity.getWorld().getRegistryKey();
            this.lastCx = entity.getChunkPos().x;
            this.lastCz = entity.getChunkPos().z;
            this.followedUuid = followedUuid;
        }

        void releaseForced() {
            if (this.forcedWorld != null) {
                this.forcedWorld.setChunkForced(this.forcedCx, this.forcedCz, false);
                this.forcedWorld = null;
            }
            this.recoveryAttempts = 0;
        }

        void reset() {
            releaseForced();
            this.lastWorldKey = null;
            this.lastCx = 0;
            this.lastCz = 0;
            this.followedUuid = null;
        }
    }

    private StoryNpcManager() {
    }

    public static void clearServerCaches() {
        tickCounter = 0;
        CHARLIE_TRACK.reset();
        AMLO_TRACK.reset();
    }

    public static void tick(MinecraftServer server) {
        if (server == null || server.getOverworld() == null) {
            return;
        }
        tickCounter++;
        if (tickCounter < 20) {
            return;
        }
        tickCounter = 0;

        ServerWorld overworld = server.getOverworld();
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null) {
            return;
        }

        ensureLobbyNpcsOnPlace(overworld);

        if (!story.isChurrumaisSpawned() && !story.isChurrumaisReturned()) {
            trySpawnUniqueChurrumaisNearPlayers(overworld, story);
        } else if (!story.isChurrumaisReturned() && story.getCurrentStep() == StoryStep.RETURN_CHURRUMAIS_TONY) {
            ensureChurrumaisLoadedNearLeader(server, story);
        }

        if (story.isZioxPendingRespawn() && story.isZioxRescued() && !story.isZioxDead()) {
            respawnZioxInLobby(overworld, story);
        }
        if (story.isCharliePendingRespawn() && story.isCharlieUnlocked()) {
            respawnCharlieInLobby(overworld, story);
        }
        if (story.isAmloPendingRespawn() && story.isAmloUnlocked()) {
            respawnAmloInLobby(overworld, story);
        }

        tickCompanionFollowRecovery(
                server,
                story.getCharlieUuid(),
                story.isCharlieUnlocked(),
                story.isCharliePendingRespawn(),
                CharlieKirkAllyEntity.class,
                CHARLIE_TRACK,
                CharlieKirkAllyEntity::getMode,
                CharlieKirkAllyEntity::getFollowedUuid
        );
        tickCompanionFollowRecovery(
                server,
                story.getAmloUuid(),
                story.isAmloUnlocked(),
                story.isAmloPendingRespawn(),
                AmloAllyEntity.class,
                AMLO_TRACK,
                AmloAllyEntity::getMode,
                AmloAllyEntity::getFollowedUuid
        );
    }

    private static <T extends PathAwareEntity> void tickCompanionFollowRecovery(
            MinecraftServer server,
            @Nullable UUID companionUuid,
            boolean unlocked,
            boolean pendingRespawn,
            Class<T> clazz,
            CompanionFollowTrack track,
            Function<T, Integer> modeGetter,
            Function<T, @Nullable UUID> followGetter
    ) {
        if (!unlocked || pendingRespawn || companionUuid == null) {
            track.releaseForced();
            track.followedUuid = null;
            return;
        }

        T loaded = findLoaded(server, companionUuid, clazz);
        if (loaded != null) {
            track.releaseForced();
            UUID followId = modeGetter.apply(loaded) == ValiiUwuEntity.MODE_FOLLOW
                    ? followGetter.apply(loaded)
                    : null;
            if (followId != null) {
                track.recordLoaded(loaded, followId);
                ServerPlayerEntity target = server.getPlayerManager().getPlayer(followId);
                if (target != null && target.isAlive() && !target.isSpectator()) {
                    ServerWorld targetWorld = target.getServerWorld();
                    if (targetWorld != loaded.getWorld() || loaded.squaredDistanceTo(target) > 36.0D * 36.0D) {
                        BlockPos safe = CharlieKirkAllyEntity.findSafeSpotNear(targetWorld, target.getBlockPos());
                        Vec3d dest = safe != null
                                ? new Vec3d(safe.getX() + 0.5D, safe.getY(), safe.getZ() + 0.5D)
                                : target.getPos();
                        loaded.getNavigation().stop();
                        loaded.teleport(targetWorld, dest.x, dest.y, dest.z, Set.of(), target.getYaw(), 0.0F, false);
                        loaded.setVelocity(Vec3d.ZERO);
                        track.recordLoaded(loaded, followId);
                    }
                }
            } else {
                track.followedUuid = null;
            }
            return;
        }

        if (track.followedUuid != null && track.lastWorldKey != null) {
            ServerPlayerEntity target = server.getPlayerManager().getPlayer(track.followedUuid);
            if (target == null || !target.isAlive() || target.isSpectator()) {
                track.releaseForced();
                return;
            }
            if (track.forcedWorld == null) {
                ServerWorld oldWorld = server.getWorld(track.lastWorldKey);
                if (oldWorld != null) {
                    oldWorld.setChunkForced(track.lastCx, track.lastCz, true);
                    oldWorld.getChunk(track.lastCx, track.lastCz);
                    track.forcedWorld = oldWorld;
                    track.forcedCx = track.lastCx;
                    track.forcedCz = track.lastCz;
                    track.recoveryAttempts = 0;
                }
            } else {
                track.recoveryAttempts++;
                if (track.recoveryAttempts >= 5) {
                    track.releaseForced();
                    track.followedUuid = null;
                }
            }
        }
    }

    public static void ensureLobbyNpcsOnPlace(ServerWorld overworld) {
        MinecraftServer server = overworld.getServer();
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
        if (anchor == null || LobbyTowerManager.isDisabled(server)) {
            return;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null) {
            return;
        }

        // Roque en azotea del Lobby
        RoqueEntity existingRoque = story.getRoqueUuid() != null ? findLoaded(server, story.getRoqueUuid(), RoqueEntity.class) : null;
        if (existingRoque == null) {
            Vec3d pos = anchor.roqueHomePos();
            BlockPos bpos = BlockPos.ofFloored(pos);
            overworld.getChunk(bpos.getX() >> 4, bpos.getZ() >> 4);
            existingRoque = findUniqueInLoadedWorlds(server, RoqueEntity.class, RoqueEntity::isUniqueLobbyNpc);
            if (existingRoque == null) {
                RoqueEntity roque = ModEntities.ROQUE.create(overworld, SpawnReason.STRUCTURE);
                if (roque != null) {
                    roque.anchorAt(pos, yawTowardSpawn(pos, anchor), true);
                    if (overworld.spawnEntity(roque)) {
                        story.setRoqueLocation(roque.getUuid());
                    }
                }
            } else {
                story.setRoqueLocation(existingRoque.getUuid());
            }
        }

        // Ziox rescatado en Lobby
        if (story.isZioxRescued() && !story.isZioxDead() && story.getCurrentStep().ordinal() < StoryStep.ZONA_ANTI_FINALE.ordinal()) {
            ZioxEntity ziox = story.getZioxUuid() != null ? findLoaded(server, story.getZioxUuid(), ZioxEntity.class) : null;
            if (ziox == null && story.isZioxPendingRespawn()) {
                respawnZioxInLobby(overworld, story);
            }
        }

        // Charlie y AMLO si ya estaban pendientes de respawn
        if (story.isCharlieUnlocked() && story.isCharliePendingRespawn()) {
            respawnCharlieInLobby(overworld, story);
        }
        if (story.isAmloUnlocked() && story.isAmloPendingRespawn()) {
            respawnAmloInLobby(overworld, story);
        }
    }

    private static void trySpawnUniqueChurrumaisNearPlayers(ServerWorld overworld, StoryProgressionState story) {
        Registry<Structure> structureRegistry = overworld.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE);
        for (ServerPlayerEntity player : overworld.getPlayers()) {
            ChunkPos playerCp = player.getChunkPos();
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int cx = playerCp.x + dx;
                    int cz = playerCp.z + dz;
                    if (overworld.getChunkManager().getWorldChunk(cx, cz) == null) {
                        continue;
                    }
                    Chunk chunk = overworld.getChunk(cx, cz);
                    Map<Structure, LongSet> refs = chunk.getStructureReferences();
                    if (refs == null || refs.isEmpty()) {
                        continue;
                    }
                    for (Map.Entry<Structure, LongSet> entry : refs.entrySet()) {
                        RegistryEntry<Structure> regEntry = structureRegistry.getEntry(entry.getKey());
                        if (!regEntry.isIn(StructureTags.VILLAGE)) {
                            continue;
                        }
                        LongSet starts = entry.getValue();
                        if (starts == null || starts.isEmpty()) {
                            continue;
                        }
                        LongIterator it = starts.iterator();
                        while (it.hasNext()) {
                            long packedStart = it.nextLong();
                            ChunkPos scp = new ChunkPos(packedStart);
                            Chunk startChunk = overworld.getChunk(scp.x, scp.z, ChunkStatus.STRUCTURE_STARTS, false);
                            if (startChunk == null) {
                                continue;
                            }
                            StructureStart start = startChunk.getStructureStart(entry.getKey());
                            if (start == null || !start.hasChildren()) {
                                continue;
                            }
                            BlockBox bb = start.getBoundingBox();
                            BlockPos center = bb.getCenter();
                            if (player.squaredDistanceTo(center.getX() + 0.5D, player.getY(), center.getZ() + 0.5D) > 110.0D * 110.0D) {
                                continue;
                            }
                            BlockPos spawnPos = findSafeSurfacePos(overworld, center.getX(), center.getZ());
                            ChurrumaisEntity dog = ModEntities.CHURRUMAIS.create(overworld, SpawnReason.STRUCTURE);
                            if (dog != null) {
                                dog.anchorAt(
                                        new Vec3d(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D),
                                        overworld.random.nextFloat() * 360.0F,
                                        ChurrumaisEntity.MODE_VILLAGE_WAIT,
                                        true
                                );
                                if (overworld.spawnEntity(dog)) {
                                    story.setChurrumaisSpawned(dog.getUuid(), spawnPos.getX(), spawnPos.getY(), spawnPos.getZ());
                                    return;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static BlockPos findSafeSurfacePos(ServerWorld world, int x, int z) {
        for (int r = 0; r <= 12; r += 3) {
            for (int ox = -r; ox <= r; ox += 3) {
                for (int oz = -r; oz <= r; oz += 3) {
                    int sx = x + ox;
                    int sz = z + oz;
                    world.getChunk(sx >> 4, sz >> 4);
                    int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, sx, sz);
                    BlockPos pos = new BlockPos(sx, y, sz);
                    if (world.getBlockState(pos.down()).isSolidBlock(world, pos.down())
                            && world.getBlockState(pos).getCollisionShape(world, pos).isEmpty()) {
                        return pos;
                    }
                }
            }
        }
        int fallbackY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new BlockPos(x, fallbackY, z);
    }

    private static void ensureChurrumaisLoadedNearLeader(MinecraftServer server, StoryProgressionState story) {
        if (story.getChurrumaisUuid() == null) {
            return;
        }
        ChurrumaisEntity dog = findLoaded(server, story.getChurrumaisUuid(), ChurrumaisEntity.class);
        if (dog == null || dog.getMode() != ChurrumaisEntity.MODE_ESCORT_FOLLOW) {
            return;
        }
        UUID leaderId = dog.getFollowedUuid();
        ServerPlayerEntity leader = leaderId != null ? server.getPlayerManager().getPlayer(leaderId) : null;
        if (leader != null && leader.isAlive() && leader.getServerWorld() == server.getOverworld()
                && dog.getWorld() != leader.getServerWorld()) {
            return;
        }
        if (leader != null && leader.isAlive() && dog.getWorld() == leader.getServerWorld()
                && dog.squaredDistanceTo(leader) > 36.0D * 36.0D) {
            BlockPos safe = findSafeSurfacePos(leader.getServerWorld(), leader.getBlockX(), leader.getBlockZ());
            dog.refreshPositionAfterTeleport(safe.getX() + 0.5D, safe.getY(), safe.getZ() + 0.5D);
        }
    }

    public static boolean isChurrumaisNearNpc(MinecraftServer server, Entity npc, double radius) {
        if (server == null || npc == null || !(npc.getWorld() instanceof ServerWorld sw)) {
            return false;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        ChurrumaisEntity dog = (story != null && story.getChurrumaisUuid() != null)
                ? findLoaded(server, story.getChurrumaisUuid(), ChurrumaisEntity.class)
                : null;
        if (dog == null) {
            dog = findUniqueInLoadedWorlds(server, ChurrumaisEntity.class, ChurrumaisEntity::isUniqueWorldDog);
        }
        if (dog == null || !dog.isAlive() || dog.getWorld() != sw) {
            return false;
        }
        return dog.squaredDistanceTo(npc) <= radius * radius || DrafteaCasinoManager.isInSafeZone(sw, dog.getBlockPos());
    }

    public static void onChurrumaisReturnedToDraftea(MinecraftServer server, Entity tonyNpc) {
        if (server == null || tonyNpc == null || !(tonyNpc.getWorld() instanceof ServerWorld sw)) {
            return;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        ChurrumaisEntity dog = (story != null && story.getChurrumaisUuid() != null)
                ? findLoaded(server, story.getChurrumaisUuid(), ChurrumaisEntity.class)
                : null;
        if (dog == null) {
            dog = findUniqueInLoadedWorlds(server, ChurrumaisEntity.class, ChurrumaisEntity::isUniqueWorldDog);
        }
        if (dog != null && dog.isAlive()) {
            Vec3d spot = tonyNpc.getPos().add(1.35D, 0.0D, 0.75D);
            dog.teleport(sw, spot.x, spot.y, spot.z, Set.of(), tonyNpc.getYaw(), 0.0F, false);
            dog.anchorAt(spot, tonyNpc.getYaw(), ChurrumaisEntity.MODE_DRAFTEA_HOME, true);
            sw.playSound(null, spot.x, spot.y, spot.z, SoundEvents.ENTITY_WOLF_AMBIENT, SoundCategory.NEUTRAL, 0.9F, 1.35F);
            sw.spawnParticles(ParticleTypes.HEART, spot.x, spot.y + 0.55D, spot.z, 8, 0.3D, 0.3D, 0.3D, 0.02D);
        }

        // Recompensa grupal para Los MoMos presentes en Draftea
        for (ServerPlayerEntity p : sw.getPlayers(pl -> pl.isAlive() && !pl.isSpectator()
                && (pl.squaredDistanceTo(tonyNpc) <= 32.0D * 32.0D || DrafteaCasinoManager.isInSafeZone(sw, pl.getBlockPos())))) {
            giveOrDrop(p, new ItemStack(ModItem.TONY_COIN, 12));
            giveOrDrop(p, new ItemStack(ModItem.SCARLET_INGOT, 4));
            giveOrDrop(p, new ItemStack(ModItem.CHOCOLATE_DEL_BIENESTAR, 4));
            p.sendMessage(
                    Text.literal("Recibiste recompensa de Guardia Tony: 12 Monedas Tony, 4 Lingotes de Escarlata y 4 Chocolates del Bienestar.")
                            .formatted(Formatting.GOLD),
                    false
            );
        }
    }

    private static void giveOrDrop(ServerPlayerEntity player, ItemStack stack) {
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
    }

    public static void spawnZioxAtIslaPenstein(ServerWorld world, Vec3d pos) {
        MinecraftServer server = world.getServer();
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null || story.isZioxDead() || story.isZioxRescued()) {
            return;
        }
        ZioxEntity existing = story.getZioxUuid() != null ? findLoaded(server, story.getZioxUuid(), ZioxEntity.class) : null;
        if (existing != null && existing.isAlive()) {
            return;
        }

        BlockPos safe = findSafeSurfacePos(world, MathHelper.floor(pos.x + 2.0D), MathHelper.floor(pos.z + 2.0D));
        ZioxEntity ziox = ModEntities.ZIOX.create(world, SpawnReason.EVENT);
        if (ziox != null) {
            Vec3d spawnPos = new Vec3d(safe.getX() + 0.5D, Math.max(pos.y, safe.getY()), safe.getZ() + 0.5D);
            ziox.anchorAt(spawnPos, 0.0F, ZioxEntity.MODE_ISLA_CAPTIVE, true);
            if (world.spawnEntity(ziox)) {
                story.setZioxUuid(ziox.getUuid());
                world.spawnParticles(ParticleTypes.END_ROD, spawnPos.x, spawnPos.y + 1.0D, spawnPos.z, 24, 0.5D, 0.7D, 0.5D, 0.04D);
                for (ServerPlayerEntity p : world.getPlayers(pl -> pl.squaredDistanceTo(ziox) <= 80.0D * 80.0D)) {
                    p.sendMessage(
                            Text.literal("Hay alguien vivo en la isla: hablen con Ziox antes de seguir.")
                                    .formatted(Formatting.AQUA),
                            false
                    );
                }
            }
        }
    }

    public static void moveZioxToLobbyAfterRescue(MinecraftServer server) {
        if (server == null || server.getOverworld() == null) {
            return;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
        if (story == null || anchor == null || story.isZioxDead()) {
            return;
        }
        ServerWorld overworld = server.getOverworld();
        Vec3d home = anchor.zioxHomePos();
        overworld.getChunk(MathHelper.floor(home.x) >> 4, MathHelper.floor(home.z) >> 4);
        ZioxEntity ziox = story.getZioxUuid() != null ? findLoaded(server, story.getZioxUuid(), ZioxEntity.class) : null;
        if (ziox != null && ziox.isAlive()) {
            if (ziox.getWorld() instanceof ServerWorld oldWorld) {
                oldWorld.spawnParticles(ParticleTypes.POOF, ziox.getX(), ziox.getY() + 1.0D, ziox.getZ(), 18, 0.35D, 0.5D, 0.35D, 0.03D);
            }
            ziox.teleport(overworld, home.x, home.y, home.z, Set.of(), yawTowardSpawn(home, anchor), 0.0F, false);
            ziox.anchorAt(home, yawTowardSpawn(home, anchor), ZioxEntity.MODE_LOBBY_HOME, true);
        } else {
            respawnZioxInLobby(overworld, story);
        }
    }

    private static void respawnZioxInLobby(ServerWorld overworld, StoryProgressionState story) {
        if (story.isZioxDead()) {
            return;
        }
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(overworld.getServer());
        if (anchor == null) {
            return;
        }
        Vec3d home = anchor.zioxHomePos();
        overworld.getChunk(MathHelper.floor(home.x) >> 4, MathHelper.floor(home.z) >> 4);
        ZioxEntity ziox = ModEntities.ZIOX.create(overworld, SpawnReason.STRUCTURE);
        if (ziox != null) {
            ziox.anchorAt(home, yawTowardSpawn(home, anchor), ZioxEntity.MODE_LOBBY_HOME, true);
            if (overworld.spawnEntity(ziox)) {
                story.setZioxUuid(ziox.getUuid());
                overworld.spawnParticles(ParticleTypes.END_ROD, home.x, home.y + 1.0D, home.z, 18, 0.35D, 0.5D, 0.35D, 0.03D);
            }
        }
    }

    @Nullable
    public static ZioxEntity spawnZioxForZonaAntiIntro(ServerWorld endWorld, BlockPos spawnPos, Vec3d faceTargetPos) {
        MinecraftServer server = endWorld.getServer();
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null || story.isZioxDead()) {
            return null;
        }
        Vec3d targetVec = new Vec3d(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D);
        float yaw = computeYaw(targetVec, faceTargetPos);

        ZioxEntity ziox = story.getZioxUuid() != null ? findLoaded(server, story.getZioxUuid(), ZioxEntity.class) : null;
        if (ziox != null && ziox.isAlive()) {
            ziox.teleport(endWorld, targetVec.x, targetVec.y, targetVec.z, Set.of(), yaw, 0.0F, false);
            ziox.anchorAt(targetVec, yaw, ZioxEntity.MODE_ZONA_ANTI_ESCORT, true);
            return ziox;
        }

        ZioxEntity fresh = ModEntities.ZIOX.create(endWorld, SpawnReason.EVENT);
        if (fresh != null) {
            fresh.anchorAt(targetVec, yaw, ZioxEntity.MODE_ZONA_ANTI_ESCORT, true);
            if (endWorld.spawnEntity(fresh)) {
                story.setZioxUuid(fresh.getUuid());
                return fresh;
            }
        }
        return null;
    }

    public static void killZioxInZonaAntiIntro(ServerWorld endWorld, @Nullable ZioxEntity ziox, @Nullable LivingEntity killerBoss) {
        MinecraftServer server = endWorld.getServer();
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story != null) {
            story.markZioxDead();
            StoryProgressionState.broadcastToAll(server);
        }
        if (ziox != null && ziox.isAlive()) {
            endWorld.playSound(null, ziox.getX(), ziox.getY(), ziox.getZ(),
                    ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 1.5F, 0.85F);
            endWorld.spawnParticles(ParticleTypes.EXPLOSION, ziox.getX(), ziox.getBodyY(0.5D), ziox.getZ(),
                    6, 0.45D, 0.55D, 0.45D, 0.04D);
            endWorld.spawnParticles(ParticleTypes.END_ROD, ziox.getX(), ziox.getBodyY(0.5D), ziox.getZ(),
                    32, 0.6D, 0.8D, 0.6D, 0.09D);
            ziox.allowScriptedDeath();
            ziox.kill(endWorld);
        }
        if (server != null) {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                p.sendMessage(
                        Text.literal("Anti Lon Terry mató a Ziox en Zona Anti.").formatted(Formatting.DARK_RED),
                        false
                );
            }
        }
    }

    public static void spawnCharlieAllyAfterBoss(ServerWorld world, Vec3d pos) {
        MinecraftServer server = world.getServer();
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null || story.isCharlieUnlocked()) {
            return;
        }
        CharlieKirkAllyEntity existing = story.getCharlieUuid() != null
                ? findLoaded(server, story.getCharlieUuid(), CharlieKirkAllyEntity.class)
                : null;
        if (existing != null && existing.isAlive()) {
            return;
        }

        BlockPos safe = findSafeSurfacePos(world, MathHelper.floor(pos.x + 1.5D), MathHelper.floor(pos.z + 1.5D));
        CharlieKirkAllyEntity ally = ModEntities.CHARLIE_KIRK_ALLY.create(world, SpawnReason.EVENT);
        if (ally != null) {
            Vec3d spawnVec = new Vec3d(safe.getX() + 0.5D, Math.max(pos.y, safe.getY()), safe.getZ() + 0.5D);
            ally.setUniqueWorldCompanion(true);
            ally.anchorAt(spawnVec, 0.0F, ValiiUwuEntity.MODE_STAY);
            if (world.spawnEntity(ally)) {
                story.unlockCharlie(ally.getUuid());
                StoryProgressionState.broadcastToAll(server);
                for (ServerPlayerEntity p : world.getPlayers(pl -> pl.squaredDistanceTo(ally) <= 80.0D * 80.0D)) {
                    p.sendMessage(
                            Text.literal("Charlie Kirk bajó las armas y quiere hablar con ustedes.")
                                    .formatted(Formatting.AQUA),
                            false
                    );
                }
            }
        }
    }

    private static void respawnCharlieInLobby(ServerWorld overworld, StoryProgressionState story) {
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(overworld.getServer());
        if (anchor == null) {
            return;
        }
        Vec3d home = anchor.charlieHomePos();
        overworld.getChunk(MathHelper.floor(home.x) >> 4, MathHelper.floor(home.z) >> 4);
        CharlieKirkAllyEntity ally = ModEntities.CHARLIE_KIRK_ALLY.create(overworld, SpawnReason.STRUCTURE);
        if (ally != null) {
            ally.setUniqueWorldCompanion(true);
            ally.anchorAt(home, yawTowardSpawn(home, anchor), ValiiUwuEntity.MODE_STAY);
            if (overworld.spawnEntity(ally)) {
                story.unlockCharlie(ally.getUuid());
                overworld.spawnParticles(ParticleTypes.END_ROD, home.x, home.y + 1.0D, home.z, 18, 0.35D, 0.5D, 0.35D, 0.03D);
            }
        }
    }

    public static void spawnAmloAllyAfterClaudia(ServerWorld world, Vec3d pos) {
        MinecraftServer server = world.getServer();
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null || story.isAmloUnlocked()) {
            return;
        }
        AmloAllyEntity existing = story.getAmloUuid() != null
                ? findLoaded(server, story.getAmloUuid(), AmloAllyEntity.class)
                : null;
        if (existing != null && existing.isAlive()) {
            return;
        }

        BlockPos safe = findSafeSurfacePos(world, MathHelper.floor(pos.x - 2.0D), MathHelper.floor(pos.z + 2.0D));
        AmloAllyEntity ally = ModEntities.AMLO_ALLY.create(world, SpawnReason.EVENT);
        if (ally != null) {
            Vec3d spawnVec = new Vec3d(safe.getX() + 0.5D, Math.max(pos.y, safe.getY()), safe.getZ() + 0.5D);
            ally.setUniqueWorldCompanion(true);
            ally.anchorAt(spawnVec, 0.0F, ValiiUwuEntity.MODE_STAY);
            if (world.spawnEntity(ally)) {
                story.unlockAmlo(ally.getUuid());
                StoryProgressionState.broadcastToAll(server);
                for (ServerPlayerEntity p : world.getPlayers(pl -> pl.squaredDistanceTo(ally) <= 90.0D * 90.0D)) {
                    p.sendMessage(
                            Text.literal("AMLO sobrevivió al combate y salió al patio. Hablen con él.")
                                    .formatted(Formatting.GOLD),
                            false
                    );
                }
            }
        }
    }

    private static void respawnAmloInLobby(ServerWorld overworld, StoryProgressionState story) {
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(overworld.getServer());
        if (anchor == null) {
            return;
        }
        Vec3d home = anchor.amloHomePos();
        overworld.getChunk(MathHelper.floor(home.x) >> 4, MathHelper.floor(home.z) >> 4);
        AmloAllyEntity ally = ModEntities.AMLO_ALLY.create(overworld, SpawnReason.STRUCTURE);
        if (ally != null) {
            ally.setUniqueWorldCompanion(true);
            ally.anchorAt(home, yawTowardSpawn(home, anchor), ValiiUwuEntity.MODE_STAY);
            if (overworld.spawnEntity(ally)) {
                story.unlockAmlo(ally.getUuid());
                overworld.spawnParticles(ParticleTypes.END_ROD, home.x, home.y + 1.0D, home.z, 18, 0.35D, 0.5D, 0.35D, 0.03D);
            }
        }
    }

    public static void onEntityDeath(ServerWorld world, LivingEntity dead) {
        MinecraftServer server = world.getServer();
        if (server == null) {
            return;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null) {
            return;
        }
        if (dead instanceof CharlieKirkAllyEntity ally && (ally.isUniqueWorldCompanion() || dead.getUuid().equals(story.getCharlieUuid()))) {
            CHARLIE_TRACK.reset();
            story.markCharliePendingRespawn();
            notifyFollowed(server, ally.getFollowedUuid(), "Charlie Kirk cayó en combate y reaparecerá en la Torre del Lobby.", Formatting.AQUA);
        } else if (dead instanceof AmloAllyEntity ally && (ally.isUniqueWorldCompanion() || dead.getUuid().equals(story.getAmloUuid()))) {
            AMLO_TRACK.reset();
            story.markAmloPendingRespawn();
            notifyFollowed(server, ally.getFollowedUuid(), "AMLO cayó en combate y reaparecerá en la Torre del Lobby.", Formatting.GOLD);
        } else if (dead instanceof ZioxEntity ziox && !story.isZioxDead()
                && (ziox.isUniqueStoryNpc() || dead.getUuid().equals(story.getZioxUuid()))) {
            story.markZioxPendingRespawn();
        }
    }

    private static void notifyFollowed(MinecraftServer server, @Nullable UUID uuid, String text, Formatting color) {
        if (uuid == null) {
            return;
        }
        ServerPlayerEntity p = server.getPlayerManager().getPlayer(uuid);
        if (p != null) {
            p.sendMessage(Text.literal(text).formatted(color), false);
        }
    }

    public static void handleCompanionAction(ServerPlayerEntity player, CompanionActionPayload payload) {
        ServerWorld world = player.getServerWorld();
        Entity target = world.getEntityById(payload.entityId());
        if (!(target instanceof LivingEntity living) || !living.isAlive() || player.squaredDistanceTo(living) > 12.0D * 12.0D) {
            return;
        }
        MinecraftServer server = player.getServer();

        if (target instanceof CharlieKirkAllyEntity charlie) {
            switch (payload.action()) {
                case CompanionActionPayload.ACTION_FOLLOW -> {
                    charlie.startFollowing(player);
                    CHARLIE_TRACK.recordLoaded(charlie, player.getUuid());
                    player.sendMessage(Text.literal("Charlie Kirk ahora te está siguiendo.").formatted(Formatting.AQUA), true);
                }
                case CompanionActionPayload.ACTION_STAY -> {
                    charlie.stayHere();
                    CHARLIE_TRACK.reset();
                    player.sendMessage(Text.literal("Charlie Kirk esperará aquí.").formatted(Formatting.YELLOW), true);
                }
                case CompanionActionPayload.ACTION_WANDER -> {
                    charlie.startWandering();
                    CHARLIE_TRACK.reset();
                    player.sendMessage(Text.literal("Charlie Kirk paseará por el área.").formatted(Formatting.GREEN), true);
                }
                case CompanionActionPayload.ACTION_RETURN_LOBBY -> {
                    CHARLIE_TRACK.reset();
                    LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
                    if (anchor != null && server != null && server.getOverworld() != null) {
                        ServerWorld ow = server.getOverworld();
                        Vec3d home = anchor.charlieHomePos();
                        charlie.teleport(ow, home.x, home.y, home.z, Set.of(), yawTowardSpawn(home, anchor), 0.0F, false);
                        charlie.anchorAt(home, yawTowardSpawn(home, anchor), ValiiUwuEntity.MODE_STAY);
                        player.sendMessage(Text.literal("Charlie Kirk regresó a la azotea del Lobby.").formatted(Formatting.LIGHT_PURPLE), true);
                    }
                }
                case CompanionActionPayload.ACTION_TALK ->
                        StoryDialogueManager.tryHandleNpcDialogue(player, charlie, "charlie_kirk_ally", "Charlie Kirk");
                default -> {
                }
            }
        } else if (target instanceof AmloAllyEntity amlo) {
            switch (payload.action()) {
                case CompanionActionPayload.ACTION_FOLLOW -> {
                    amlo.startFollowing(player);
                    AMLO_TRACK.recordLoaded(amlo, player.getUuid());
                    player.sendMessage(Text.literal("AMLO ahora te está siguiendo.").formatted(Formatting.GOLD), true);
                }
                case CompanionActionPayload.ACTION_STAY -> {
                    amlo.stayHere();
                    AMLO_TRACK.reset();
                    player.sendMessage(Text.literal("AMLO esperará aquí.").formatted(Formatting.YELLOW), true);
                }
                case CompanionActionPayload.ACTION_WANDER -> {
                    amlo.startWandering();
                    AMLO_TRACK.reset();
                    player.sendMessage(Text.literal("AMLO paseará por el área.").formatted(Formatting.GREEN), true);
                }
                case CompanionActionPayload.ACTION_RETURN_LOBBY -> {
                    AMLO_TRACK.reset();
                    LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
                    if (anchor != null && server != null && server.getOverworld() != null) {
                        ServerWorld ow = server.getOverworld();
                        Vec3d home = anchor.amloHomePos();
                        amlo.teleport(ow, home.x, home.y, home.z, Set.of(), yawTowardSpawn(home, anchor), 0.0F, false);
                        amlo.anchorAt(home, yawTowardSpawn(home, anchor), ValiiUwuEntity.MODE_STAY);
                        player.sendMessage(Text.literal("AMLO regresó a la azotea del Lobby.").formatted(Formatting.LIGHT_PURPLE), true);
                    }
                }
                case CompanionActionPayload.ACTION_TALK ->
                        StoryDialogueManager.tryHandleNpcDialogue(player, amlo, "amlo_ally", "AMLO");
                default -> {
                }
            }
        }
    }

    @Nullable
    public static LivingEntity findNpcByKey(MinecraftServer server, String npcKey) {
        if (server == null || npcKey == null) {
            return null;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        return switch (npcKey) {
            case "pibble" -> findUniqueInLoadedWorlds(server, PibbleEntity.class, PibbleEntity::isUniqueWorldGuide);
            case "valii_uwu" -> findUniqueInLoadedWorlds(server, ValiiUwuEntity.class, ValiiUwuEntity::isUniqueWorldCompanion);
            case "roque" -> {
                RoqueEntity byUuid = (story != null && story.getRoqueUuid() != null)
                        ? findLoaded(server, story.getRoqueUuid(), RoqueEntity.class) : null;
                yield byUuid != null ? byUuid : findUniqueInLoadedWorlds(server, RoqueEntity.class, e -> true);
            }
            case "guardia_tony" -> findUniqueInLoadedWorlds(server, TonyFase3Entity.class, e -> true);
            case "churrumais" -> {
                ChurrumaisEntity byUuid = (story != null && story.getChurrumaisUuid() != null)
                        ? findLoaded(server, story.getChurrumaisUuid(), ChurrumaisEntity.class) : null;
                yield byUuid != null ? byUuid : findUniqueInLoadedWorlds(server, ChurrumaisEntity.class, ChurrumaisEntity::isUniqueWorldDog);
            }
            case "ziox" -> {
                ZioxEntity byUuid = (story != null && story.getZioxUuid() != null)
                        ? findLoaded(server, story.getZioxUuid(), ZioxEntity.class) : null;
                yield byUuid != null ? byUuid : findUniqueInLoadedWorlds(server, ZioxEntity.class, ZioxEntity::isUniqueStoryNpc);
            }
            case "charlie_kirk_ally" -> {
                CharlieKirkAllyEntity byUuid = (story != null && story.getCharlieUuid() != null)
                        ? findLoaded(server, story.getCharlieUuid(), CharlieKirkAllyEntity.class) : null;
                yield byUuid != null ? byUuid : findUniqueInLoadedWorlds(server, CharlieKirkAllyEntity.class, e -> true);
            }
            case "amlo_ally" -> {
                AmloAllyEntity byUuid = (story != null && story.getAmloUuid() != null)
                        ? findLoaded(server, story.getAmloUuid(), AmloAllyEntity.class) : null;
                yield byUuid != null ? byUuid : findUniqueInLoadedWorlds(server, AmloAllyEntity.class, e -> true);
            }
            default -> null;
        };
    }

    @Nullable
    private static <T extends Entity> T findLoaded(MinecraftServer server, UUID uuid, Class<T> clazz) {
        for (ServerWorld sw : server.getWorlds()) {
            Entity e = sw.getEntity(uuid);
            if (clazz.isInstance(e) && e.isAlive()) {
                return clazz.cast(e);
            }
        }
        return null;
    }

    @Nullable
    private static <T extends Entity> T findUniqueInLoadedWorlds(
            MinecraftServer server,
            Class<T> clazz,
            java.util.function.Predicate<T> filter
    ) {
        for (ServerWorld sw : server.getWorlds()) {
            List<T> found = sw.getEntitiesByClass(clazz, WHOLE_WORLD_SEARCH, e -> e.isAlive() && filter.test(e));
            if (!found.isEmpty()) {
                return found.get(0);
            }
        }
        return null;
    }

    private static float yawTowardSpawn(Vec3d pos, LobbyTowerManager.LobbyAnchor anchor) {
        return computeYaw(pos, Vec3d.ofCenter(anchor.spawnPos()));
    }

    private static float computeYaw(Vec3d from, Vec3d to) {
        double dx = to.x - from.x;
        double dz = to.z - from.z;
        return (float) (MathHelper.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
    }
}
