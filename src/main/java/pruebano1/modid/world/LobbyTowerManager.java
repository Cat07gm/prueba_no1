package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.stat.Stats;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.noise.NoiseConfig;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.compat.WaystonesIntegration;
import pruebano1.modid.network.LobbyBoundsPayload;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class LobbyTowerManager {

    /** 3 chunks de radio cubren la plaza (radio 24) más el talud de transición al terreno. */
    public static final int CHUNK_RADIUS = 3;
    public static final String WAYSTONE_NAME = "Lobby Principal";

    private static final Object ANCHOR_LOCK = new Object();
    private static final Map<MinecraftServer, LobbyAnchor> SERVER_ANCHORS = new ConcurrentHashMap<>();
    private static final Map<MinecraftServer, Set<Long>> GENERATED_CHUNKS_IN_SESSION = new ConcurrentHashMap<>();
    private static final Set<MinecraftServer> DISABLED_SERVERS = ConcurrentHashMap.newKeySet();

    private static volatile BlockBox clientProtectedBox = null;

    public static final class LobbyAnchor {
        private final int chunkX;
        private final int baseY;
        private final int chunkZ;
        private final BlockBox protectedBox;

        public LobbyAnchor(int chunkX, int baseY, int chunkZ) {
            this.chunkX = chunkX;
            this.baseY = baseY;
            this.chunkZ = chunkZ;
            int r = LobbyTowerPiece.SITE_RADIUS;
            int cx = (chunkX << 4) + 8;
            int cz = (chunkZ << 4) + 8;
            this.protectedBox = new BlockBox(
                    cx - r, baseY + LobbyTowerPiece.MIN_REL_Y, cz - r,
                    cx + r, baseY + LobbyTowerPiece.MAX_REL_Y, cz + r
            );
        }

        public int chunkX() {
            return chunkX;
        }

        public int baseY() {
            return baseY;
        }

        public int chunkZ() {
            return chunkZ;
        }

        public int centerX() {
            return (chunkX << 4) + 8;
        }

        public int centerZ() {
            return (chunkZ << 4) + 8;
        }

        public BlockBox protectedBox() {
            return protectedBox;
        }

        /** Sobre el techo, tres bloques al sur del waystone central. */
        public BlockPos spawnPos() {
            return new BlockPos(centerX(), baseY + LobbyTowerPiece.ROOF_Y + 1, centerZ() + 3);
        }

        public BlockPos waystonePos() {
            return new BlockPos(centerX(), baseY + LobbyTowerPiece.ROOF_Y + 1, centerZ());
        }

        /** Flotando frente al spawn en la azotea del Lobby, a la altura de los ojos/pecho. */
        public Vec3d pibbleHomePos() {
            return new Vec3d(centerX() + 1.65D, baseY + LobbyTowerPiece.ROOF_Y + 2.15D, centerZ() + 1.45D);
        }

        public Vec3d valiiHomePos() {
            return new Vec3d(centerX() - 1.65D, baseY + LobbyTowerPiece.ROOF_Y + 2.05D, centerZ() + 1.45D);
        }

        public Vec3d roqueHomePos() {
            return new Vec3d(centerX() + 3.5D, baseY + LobbyTowerPiece.ROOF_Y + 1.0D, centerZ() + 4.5D);
        }

        public Vec3d zioxHomePos() {
            return new Vec3d(centerX() - 3.5D, baseY + LobbyTowerPiece.ROOF_Y + 1.0D, centerZ() + 4.5D);
        }

        public Vec3d charlieHomePos() {
            return new Vec3d(centerX() + 5.5D, baseY + LobbyTowerPiece.ROOF_Y + 1.0D, centerZ() + 2.5D);
        }

        public Vec3d amloHomePos() {
            return new Vec3d(centerX() - 3.5D, baseY + LobbyTowerPiece.ROOF_Y + 1.0D, centerZ() - 1.5D);
        }

        public Vec3d tonyHomePos() {
            return new Vec3d(centerX() + 5.5D, baseY + LobbyTowerPiece.ROOF_Y + 1.0D, centerZ() - 1.5D);
        }

        public Vec3d churrumaisHomePos() {
            return new Vec3d(centerX() + 1.8D, baseY + LobbyTowerPiece.ROOF_Y + 1.0D, centerZ() + 4.8D);
        }

        public Vec3d chapitoHomePos() {
            return new Vec3d(centerX() - 5.5D, baseY + LobbyTowerPiece.ROOF_Y + 1.0D, centerZ() + 2.5D);
        }

        public Vec3d piDidiHomePos() {
            return new Vec3d(centerX() - 5.5D, baseY + LobbyTowerPiece.ROOF_Y + 1.0D, centerZ() - 1.5D);
        }

        public boolean isSafeRoofStandingSpot(ServerWorld world, BlockPos feetPos, boolean requireSolidNeighbors) {
            if (world == null || feetPos == null) {
                return false;
            }
            if (feetPos.getX() == centerX() && feetPos.getZ() == centerZ()) {
                return false;
            }
            if (!world.isChunkLoaded(feetPos.getX() >> 4, feetPos.getZ() >> 4)) {
                return false;
            }
            BlockPos floorPos = feetPos.down();
            BlockState floorState = world.getBlockState(floorPos);
            if (!floorState.isSideSolidFullSquare(world, floorPos, Direction.UP)
                    || !floorState.getFluidState().isEmpty()) {
                return false;
            }
            BlockState feetState = world.getBlockState(feetPos);
            BlockState headState = world.getBlockState(feetPos.up());
            if (!feetState.getCollisionShape(world, feetPos).isEmpty()
                    || !feetState.getFluidState().isEmpty()
                    || !headState.getCollisionShape(world, feetPos.up()).isEmpty()
                    || !headState.getFluidState().isEmpty()) {
                return false;
            }
            if (requireSolidNeighbors) {
                for (Direction dir : Direction.Type.HORIZONTAL) {
                    BlockPos neighborFloor = floorPos.offset(dir);
                    if (!world.isChunkLoaded(neighborFloor.getX() >> 4, neighborFloor.getZ() >> 4)
                            || world.getBlockState(neighborFloor).getCollisionShape(world, neighborFloor).isEmpty()) {
                        return false;
                    }
                }
            }
            return true;
        }

        public Vec3d resolveSafeRoofPos(ServerWorld world, Vec3d preferred) {
            if (world == null) {
                return preferred;
            }
            int prefX = MathHelper.floor(preferred.x);
            int prefZ = MathHelper.floor(preferred.z);
            if (!world.isChunkLoaded(prefX >> 4, prefZ >> 4)) {
                return preferred;
            }
            int roofFeetY = baseY + LobbyTowerPiece.ROOF_Y + 1;

            BlockPos prefFeet = new BlockPos(prefX, roofFeetY, prefZ);
            if (isSafeRoofStandingSpot(world, prefFeet, true)) {
                return preferred;
            }

            Vec3d pass1 = searchSafeRoofRing(world, prefX, prefZ, roofFeetY, 1, 6, true);
            if (pass1 != null) {
                return pass1;
            }
            Vec3d pass2 = searchSafeRoofRing(world, prefX, prefZ, roofFeetY, 0, 6, false);
            if (pass2 != null) {
                return pass2;
            }

            BlockPos sp = spawnPos();
            return new Vec3d(sp.getX() + 0.5D, sp.getY(), sp.getZ() + 0.5D);
        }

        @Nullable
        private Vec3d searchSafeRoofRing(
                ServerWorld world,
                int prefX,
                int prefZ,
                int roofFeetY,
                int minRadius,
                int maxRadius,
                boolean requireSolidNeighbors
        ) {
            BlockPos bestPos = null;
            double bestDistSq = Double.MAX_VALUE;
            for (int radius = minRadius; radius <= maxRadius; radius++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                            continue;
                        }
                        int candX = prefX + dx;
                        int candZ = prefZ + dz;
                        if (Math.abs(candX - centerX()) > 7 || Math.abs(candZ - centerZ()) > 7) {
                            continue;
                        }
                        if (!world.isChunkLoaded(candX >> 4, candZ >> 4)) {
                            continue;
                        }
                        BlockPos cand = new BlockPos(candX, roofFeetY, candZ);
                        if (isSafeRoofStandingSpot(world, cand, requireSolidNeighbors)) {
                            double dSq = (double) dx * dx + (double) dz * dz;
                            if (dSq < bestDistSq) {
                                bestDistSq = dSq;
                                bestPos = cand;
                            }
                        }
                    }
                }
                if (bestPos != null) {
                    return new Vec3d(bestPos.getX() + 0.5D, bestPos.getY(), bestPos.getZ() + 0.5D);
                }
            }
            return null;
        }

        /** Máscara flotante de Misiones Diarias afuera de la entrada sur de la Torre ADN del Lobby. */
        public Vec3d dailyMaskShrinePos() {
            return new Vec3d(centerX() + 2.35D, baseY + 1.55D, centerZ() + 13.65D);
        }

        /** Centro de la base del tótem Mural de Muertes en el costado oeste de la azotea mirando al Este. */
        public BlockPos deathMuralPos() {
            return new BlockPos(centerX() - 8, baseY + LobbyTowerPiece.ROOF_Y + 1, centerZ());
        }

        /** Cabeza del jugador #1 en muertes sobre el Podio despejado al lado sur del tótem. */
        public BlockPos deathPodiumHeadPos() {
            return new BlockPos(centerX() - 8, baseY + LobbyTowerPiece.ROOF_Y + 2, centerZ() + 3);
        }
    }

    private LobbyTowerManager() {
    }

    public static BlockBox chunkBox(int chunkX, int chunkZ, int baseY) {
        int minX = chunkX << 4;
        int minZ = chunkZ << 4;
        return new BlockBox(minX, baseY - 40, minZ, minX + 15, baseY + 100, minZ + 15);
    }

    public static boolean isDisabled(MinecraftServer server) {
        return DISABLED_SERVERS.contains(server);
    }

    /** ServerWorldEvents.LOAD: restaura la torre guardada o descarta mundos que ya existían sin lobby. */
    public static void onOverworldLoaded(ServerWorld overworld) {
        if (overworld.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        MinecraftServer server = overworld.getServer();
        LobbyTowerWorldState state = LobbyTowerWorldState.get(overworld);
        if (state.isDisabled()) {
            DISABLED_SERVERS.add(server);
        } else if (state.isInitialized()) {
            SERVER_ANCHORS.put(server, new LobbyAnchor(state.getChunkX(), state.getBaseY(), state.getChunkZ()));
        } else if (overworld.getTime() > 0) {
            state.setDisabled(true);
            DISABLED_SERVERS.add(server);
        }
    }

    public static void onServerStarted(MinecraftServer server) {
        ServerWorld overworld = server.getOverworld();
        if (overworld == null || isDisabled(server)) {
            return;
        }
        placeAndFinish(overworld);
    }

    /** "/lobby generar": fuerza la torre en el spawn actual aunque el mundo ya existiera. */
    public static boolean forceGenerate(ServerWorld overworld) {
        MinecraftServer server = overworld.getServer();
        LobbyTowerWorldState state = LobbyTowerWorldState.get(overworld);
        if (state.isInitialized() && state.isPlaced()) {
            return false;
        }
        DISABLED_SERVERS.remove(server);
        state.setDisabled(false);
        placeAndFinish(overworld);
        LobbyBoundsPayload payload = getBoundsPayloadForServer(server);
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(player, payload);
        }
        return true;
    }

    private static void placeAndFinish(ServerWorld overworld) {
        MinecraftServer server = overworld.getServer();
        LobbyTowerWorldState state = LobbyTowerWorldState.get(overworld);
        LobbyAnchor anchor;
        if (state.isInitialized()) {
            anchor = new LobbyAnchor(state.getChunkX(), state.getBaseY(), state.getChunkZ());
            SERVER_ANCHORS.put(server, anchor);
        } else {
            anchor = resolveAnchorForGeneration(
                    overworld,
                    overworld.getChunkManager().getChunkGenerator(),
                    overworld.getChunkManager().getNoiseConfig(),
                    overworld
            );
            state.setAnchor(anchor.chunkX(), anchor.baseY(), anchor.chunkZ());
        }

        if (!state.isPlaced()) {
            int completed = 0;
            for (int dx = -CHUNK_RADIUS; dx <= CHUNK_RADIUS; dx++) {
                for (int dz = -CHUNK_RADIUS; dz <= CHUNK_RADIUS; dz++) {
                    int cx = anchor.chunkX() + dx;
                    int cz = anchor.chunkZ() + dz;
                    Set<Long> beforeBuilt = GENERATED_CHUNKS_IN_SESSION.get(server);
                    if (beforeBuilt != null && beforeBuilt.contains(ChunkPos.toLong(cx, cz))) {
                        continue;
                    }
                    overworld.getChunk(cx, cz);
                    Set<Long> afterBuilt = GENERATED_CHUNKS_IN_SESSION.get(server);
                    if (afterBuilt != null && afterBuilt.contains(ChunkPos.toLong(cx, cz))) {
                        continue;
                    }
                    LobbyTowerPiece.generateChunk(
                            overworld,
                            chunkBox(cx, cz, anchor.baseY()),
                            anchor.centerX(),
                            anchor.baseY(),
                            anchor.centerZ()
                    );
                    completed++;
                }
            }
            state.markPlaced();
            overworld.setSpawnPos(anchor.spawnPos(), 180.0F);
            Prueba_no1.LOGGER.info(
                    "Torre del Lobby principal fijada en ({}, {}, {}) (chunks completados al arranque: {}).",
                    anchor.centerX(), anchor.baseY(), anchor.centerZ(), completed
            );
        }

        ensureCenterpiece(overworld, anchor);
        PibbleManager.ensureLobbyPibble(overworld);
        ValiiUwuManager.ensureLobbyValii(overworld);
        StoryNpcManager.ensureLobbyNpcsOnPlace(overworld);
        DailyMissionManager.ensureLobbyMaskShrine(overworld, true);
    }

    /** Waystone en el centro de la cima; sin el mod Waystones queda una magnetita decorativa. */
    private static void ensureCenterpiece(ServerWorld overworld, LobbyAnchor anchor) {
        BlockPos pos = anchor.waystonePos();
        overworld.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        boolean placed = WaystonesIntegration.ensureSafeZoneEntranceWaystone(
                overworld, pos, Direction.SOUTH, WAYSTONE_NAME
        );
        if (!placed && overworld.getBlockState(pos).isAir()) {
            overworld.setBlockState(pos, Blocks.LODESTONE.getDefaultState());
        }

        LobbyTowerWorldState state = LobbyTowerWorldState.get(overworld);
        if (!state.isDeathMuralPlaced()
                || state.getDeathMuralVersion() < LobbyTowerWorldState.CURRENT_DEATH_MURAL_VERSION) {
            DeathMuralState.ensureMuralAndPodiumBlocks(overworld, anchor);
            state.markDeathMuralPlaced(LobbyTowerWorldState.CURRENT_DEATH_MURAL_VERSION);
        } else {
            DeathMuralState.refreshLobbyMuralAndPodium(overworld);
        }
    }

    public static void clearServerCaches(MinecraftServer server) {
        SERVER_ANCHORS.remove(server);
        GENERATED_CHUNKS_IN_SESSION.remove(server);
        DISABLED_SERVERS.remove(server);
        PibbleManager.clearServerCaches();
        ValiiUwuManager.clearServerCaches();
    }

    public static void recordGeneratedChunk(MinecraftServer server, int chunkX, int chunkZ) {
        if (server == null) {
            return;
        }
        GENERATED_CHUNKS_IN_SESSION
                .computeIfAbsent(server, s -> ConcurrentHashMap.newKeySet())
                .add(ChunkPos.toLong(chunkX, chunkZ));
    }

    /** Fija, una sola vez por mundo y de forma segura entre hilos, la torre en el chunk del spawn. */
    public static LobbyAnchor resolveAnchorForGeneration(
            ServerWorld overworld,
            ChunkGenerator chunkGenerator,
            NoiseConfig noiseConfig,
            HeightLimitView heightLimit
    ) {
        MinecraftServer server = overworld.getServer();
        LobbyAnchor cached = SERVER_ANCHORS.get(server);
        if (cached != null) {
            return cached;
        }
        synchronized (ANCHOR_LOCK) {
            cached = SERVER_ANCHORS.get(server);
            if (cached != null) {
                return cached;
            }

            BlockPos spawnPos = overworld.getSpawnPos();
            int chunkX = spawnPos.getX() >> 4;
            int chunkZ = spawnPos.getZ() >> 4;
            int centerX = (chunkX << 4) + 8;
            int centerZ = (chunkZ << 4) + 8;

            int[] heights = new int[49];
            int idx = 0;
            for (int ox = -24; ox <= 24; ox += 8) {
                for (int oz = -24; oz <= 24; oz += 8) {
                    heights[idx++] = chunkGenerator.getHeightInGround(
                            centerX + ox, centerZ + oz, Heightmap.Type.OCEAN_FLOOR_WG, heightLimit, noiseConfig
                    );
                }
            }
            Arrays.sort(heights);
            int baseY = Math.max(heights[heights.length / 2], chunkGenerator.getSeaLevel());
            baseY = Math.max(heightLimit.getBottomY() + 24, baseY);
            baseY = Math.min(heightLimit.getTopYInclusive() - LobbyTowerPiece.MAX_REL_Y - 4, baseY);

            LobbyAnchor anchor = new LobbyAnchor(chunkX, baseY, chunkZ);
            SERVER_ANCHORS.put(server, anchor);
            return anchor;
        }
    }

    @Nullable
    public static LobbyAnchor getAnchor(@Nullable MinecraftServer server) {
        if (server == null || isDisabled(server)) {
            return null;
        }
        LobbyAnchor cached = SERVER_ANCHORS.get(server);
        if (cached != null) {
            return cached;
        }
        ServerWorld overworld = server.getOverworld();
        if (overworld != null && server.isOnThread()) {
            LobbyTowerWorldState state = LobbyTowerWorldState.get(overworld);
            if (state.isInitialized() && !state.isDisabled()) {
                LobbyAnchor restored = new LobbyAnchor(state.getChunkX(), state.getBaseY(), state.getChunkZ());
                SERVER_ANCHORS.put(server, restored);
                return restored;
            }
        }
        return null;
    }

    /** Toda la torre y su plaza: no se rompe ni se coloca nada y los jugadores no reciben daño. */
    public static boolean isProtected(@Nullable World world, @Nullable BlockPos pos) {
        if (pos == null) {
            return false;
        }
        return isProtected(world, pos.getX(), pos.getY(), pos.getZ());
    }

    public static boolean isProtected(@Nullable World world, int x, int y, int z) {
        if (world == null || world.getRegistryKey() != World.OVERWORLD) {
            return false;
        }
        if (world.isClient()) {
            BlockBox box = clientProtectedBox;
            return box != null && box.contains(x, y, z);
        }
        LobbyAnchor anchor = getAnchor(world.getServer());
        return anchor != null && anchor.protectedBox().contains(x, y, z);
    }

    public static void setClientBounds(LobbyBoundsPayload payload) {
        if (payload == null || !payload.hasBounds()) {
            clientProtectedBox = null;
        } else {
            clientProtectedBox = new BlockBox(
                    payload.minX(), payload.minY(), payload.minZ(),
                    payload.maxX(), payload.maxY(), payload.maxZ()
            );
        }
    }

    public static void clearClientBounds() {
        clientProtectedBox = null;
    }

    public static LobbyBoundsPayload getBoundsPayloadForServer(MinecraftServer server) {
        LobbyAnchor anchor = getAnchor(server);
        return anchor == null ? LobbyBoundsPayload.empty() : LobbyBoundsPayload.fromBox(anchor.protectedBox());
    }

    public static boolean teleportToTop(ServerPlayerEntity player) {
        MinecraftServer server = player.getServer();
        LobbyAnchor anchor = getAnchor(server);
        if (anchor == null || server == null || !LobbyTowerWorldState.get(server.getOverworld()).isPlaced()) {
            return false;
        }
        BlockPos pos = anchor.spawnPos();
        player.teleport(
                server.getOverworld(),
                pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                Set.of(), 180.0F, 0.0F, true
        );
        return true;
    }

    /** Primera vez que el jugador entra al mundo: aparece en la cima de la torre. */
    public static void onPlayerJoin(ServerPlayerEntity player) {
        if (player.getStatHandler().getStat(Stats.CUSTOM.getOrCreateStat(Stats.PLAY_TIME)) == 0) {
            teleportToTop(player);
        }
    }

    /** Reaparición sin cama/ancla propia: también en la cima. */
    public static void onPlayerRespawn(ServerPlayerEntity player, boolean alive) {
        if (!alive && player.getSpawnPointPosition() == null) {
            teleportToTop(player);
        }
    }
}
