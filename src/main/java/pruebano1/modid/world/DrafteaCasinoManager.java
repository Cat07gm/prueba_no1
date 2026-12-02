package pruebano1.modid.world;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.ItemEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.noise.NoiseConfig;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.block.MesaDrafteaDiazBlock;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.entity.TonyCasinoNpcEntity;
import pruebano1.modid.entity.TonyFase1Entity;
import pruebano1.modid.entity.TonyFase2Entity;
import pruebano1.modid.entity.TonyFase3Entity;
import pruebano1.modid.network.CasinoBoundsPayload;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Gestión de estado y lógica del sistema. */
public final class DrafteaCasinoManager {

    /** Método auxiliar del módulo. */
    public static final int CHUNK_RADIUS = 4;

    private static final Object ANCHOR_LOCK = new Object();
    private static final Map<MinecraftServer, CasinoAnchor> SERVER_ANCHORS = new ConcurrentHashMap<>();
    private static final Map<MinecraftServer, Set<Long>> GENERATED_CHUNKS_IN_SESSION = new ConcurrentHashMap<>();

    // Persistencia y estado
    private static volatile BlockBox clientProtectedBox = null;

    public static final class CasinoAnchor {
        private final int startChunkX;
        private final int baseY;
        private final int startChunkZ;
        private final BlockBox protectedBox;

        public CasinoAnchor(int startChunkX, int baseY, int startChunkZ) {
            this.startChunkX = startChunkX;
            this.baseY = baseY;
            this.startChunkZ = startChunkZ;
            int cx = (startChunkX << 4) + 8;
            int cz = (startChunkZ << 4) + 8;
            this.protectedBox = DrafteaCasinoWorldState.computeProtectedBox(cx, baseY, cz);
        }

        public int startChunkX() {
            return startChunkX;
        }

        public int baseY() {
            return baseY;
        }

        public int startChunkZ() {
            return startChunkZ;
        }

        public int centerX() {
            return (startChunkX << 4) + 8;
        }

        public int centerZ() {
            return (startChunkZ << 4) + 8;
        }

        public BlockBox protectedBox() {
            return protectedBox;
        }

        public boolean isInsideSafeZone(BlockPos pos) {
            return DrafteaCasinoWorldState.isInsideSafeZone(centerX(), baseY, centerZ(), pos);
        }

        public BlockPos entranceTpPos() {
            return new BlockPos(centerX(), baseY + 1, centerZ() + 34);
        }
    }

    private DrafteaCasinoManager() {
    }

    /** Procesa el evento o acción solicitada. */
    public static void onOverworldLoaded(ServerWorld overworld) {
        if (overworld.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        synchronized (ANCHOR_LOCK) {
            DrafteaCasinoWorldState state = DrafteaCasinoWorldState.get(overworld);
            if (state.isInitialized()) {
                SERVER_ANCHORS.put(
                        overworld.getServer(),
                        new CasinoAnchor(state.getStartChunkX(), state.getBaseY(), state.getStartChunkZ())
                );
            }
        }
    }

    /** Inicializa o genera los componentes del módulo. */
    public static void ensurePlacedOnServerStart(MinecraftServer server) {
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return;
        }

        DrafteaCasinoWorldState state = DrafteaCasinoWorldState.get(overworld);
        CasinoAnchor anchor;
        synchronized (ANCHOR_LOCK) {
            if (state.isInitialized()) {
                anchor = new CasinoAnchor(state.getStartChunkX(), state.getBaseY(), state.getStartChunkZ());
            } else {
                anchor = resolveAnchorForGeneration(
                        overworld,
                        overworld.getChunkManager().getChunkGenerator(),
                        overworld.getChunkManager().getChunkGenerator().getBiomeSource(),
                        overworld.getChunkManager().getNoiseConfig(),
                        overworld
                );
                state.setAnchor(anchor.startChunkX(), anchor.baseY(), anchor.startChunkZ());
            }
            SERVER_ANCHORS.put(server, anchor);
        }

        boolean wasAlreadyPlaced = state.isPlaced();
        if (!wasAlreadyPlaced) {
            int placedMissing = 0;

            for (int dxChunk = -CHUNK_RADIUS; dxChunk <= CHUNK_RADIUS; dxChunk++) {
                for (int dzChunk = -CHUNK_RADIUS; dzChunk <= CHUNK_RADIUS; dzChunk++) {
                    int cx = anchor.startChunkX() + dxChunk;
                    int cz = anchor.startChunkZ() + dzChunk;
                    long chunkKey = ChunkPos.toLong(cx, cz);

                    if (isChunkGeneratedInSession(server, chunkKey)) {
                        continue;
                    }

                    // Mantenimiento periódico de chunks
                    overworld.getChunk(cx, cz);
                    if (isChunkGeneratedInSession(server, chunkKey)) {
                        continue;
                    }

                    int minX = cx << 4;
                    int minZ = cz << 4;
                    BlockBox chunkBox = new BlockBox(
                            minX,
                            Math.max(overworld.getBottomY(), anchor.baseY() - 56),
                            minZ,
                            minX + 15,
                            anchor.baseY() + 45,
                            minZ + 15
                    );
                    DrafteaCasinoPiece.generateChunkForCasino(
                            overworld,
                            chunkBox,
                            anchor.centerX(),
                            anchor.baseY(),
                            anchor.centerZ(),
                            overworld.getRandom()
                    );
                    placedMissing++;
                }
            }

            state.markPlaced();
            Prueba_no1.LOGGER.info(
                    "Casino único 'Draftea Tony Diaz' fijado en ({}, {}, {}) cerca del spawn (chunks completados al arranque: {}).",
                    anchor.centerX(), anchor.baseY(), anchor.centerZ(), placedMissing
            );
        }

        if (!state.areNpcsSpawned() || state.getNpcLayoutVersion() < DrafteaCasinoWorldState.CURRENT_NPC_LAYOUT_VERSION) {
            int spawned = spawnCasinoNpcs(overworld, anchor, state.areNpcsSpawned());
            if (spawned > 0) {
                state.markNpcsSpawned(DrafteaCasinoWorldState.CURRENT_NPC_LAYOUT_VERSION);
            }
        }

        if (!state.isWaystonePlaced() && pruebano1.modid.compat.WaystonesIntegration.ensureCasinoEntranceWaystone(overworld, anchor)) {
            state.markWaystonePlaced();
        }

        if (!state.isRoulettePlaced()) {
            ensureRouletteTablesPlaced(overworld, anchor);
            state.markRoulettePlaced();
        }

        if (!wasAlreadyPlaced || state.getStructureRepairVersion() < DrafteaCasinoWorldState.CURRENT_STRUCTURE_REPAIR_VERSION) {
            repairCasinoTablesAndCleanDrops(overworld, anchor, true);
            state.markStructureRepaired(DrafteaCasinoWorldState.CURRENT_STRUCTURE_REPAIR_VERSION);
        }
    }

    private static boolean isChunkGeneratedInSession(@Nullable MinecraftServer server, long chunkKey) {
        if (server == null) {
            return false;
        }
        Set<Long> generated = GENERATED_CHUNKS_IN_SESSION.get(server);
        return generated != null && generated.contains(chunkKey);
    }

    private static void ensureRouletteTablesPlaced(ServerWorld overworld, CasinoAnchor anchor) {
        BlockPos centerRoulette = new BlockPos(anchor.centerX(), anchor.baseY() + 1, anchor.centerZ() + 1);
        BlockPos wingRoulette = new BlockPos(anchor.centerX() + 29, anchor.baseY() + 1, anchor.centerZ() + 1);
        overworld.getChunk(centerRoulette.getX() >> 4, centerRoulette.getZ() >> 4);
        overworld.getChunk(wingRoulette.getX() >> 4, wingRoulette.getZ() >> 4);
        int flags = Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS;
        overworld.setBlockState(
                centerRoulette,
                ModBlocks.RULETA_TODO_O_NADA.getDefaultState()
                        .with(net.minecraft.state.property.Properties.HORIZONTAL_FACING, Direction.SOUTH),
                flags
        );
        overworld.setBlockState(
                wingRoulette,
                ModBlocks.RULETA_TODO_O_NADA.getDefaultState()
                        .with(net.minecraft.state.property.Properties.HORIZONTAL_FACING, Direction.WEST),
                flags
        );
    }

    /** Verifica mesas partidas entre chunks y limpia drops sueltos heredados al llegar al casino. */
    public static void onPlayerArriveAtCasino(ServerWorld overworld) {
        if (overworld == null || overworld.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        CasinoAnchor anchor = getAnchor(overworld.getServer());
        if (anchor == null) {
            return;
        }
        DrafteaCasinoWorldState state = DrafteaCasinoWorldState.get(overworld);
        if (state.getArrivalCleanupVersion() < DrafteaCasinoWorldState.CURRENT_STRUCTURE_REPAIR_VERSION) {
            repairCasinoTablesAndCleanDrops(overworld, anchor, true);
            state.markArrivalCleaned(DrafteaCasinoWorldState.CURRENT_STRUCTURE_REPAIR_VERSION);
            return;
        }
        int borderX = anchor.centerX() + 23;
        int cy = anchor.baseY() + 1;
        for (int dz : new int[]{-4, 5}) {
            int centerX = anchor.centerX() + 24;
            int centerZ = anchor.centerZ() + dz;
            if (!overworld.isChunkLoaded(borderX >> 4, centerZ >> 4)
                    || !overworld.isChunkLoaded(centerX >> 4, centerZ >> 4)) {
                continue;
            }
            BlockPos borderPos = new BlockPos(borderX, cy, centerZ);
            BlockPos centerPos = new BlockPos(centerX, cy, centerZ);
            BlockState centerState = overworld.getBlockState(centerPos);
            BlockState borderState = overworld.getBlockState(borderPos);
            if ((centerState.isOf(ModBlocks.MESA_DRAFTEA_DIAZ) && !borderState.isOf(ModBlocks.MESA_DRAFTEA_DIAZ))
                    || (borderState.isOf(ModBlocks.MESA_DRAFTEA_DIAZ) && !centerState.isOf(ModBlocks.MESA_DRAFTEA_DIAZ))) {
                repairCasinoTablesAndCleanDrops(overworld, anchor, false);
                return;
            }
        }
    }

    /** Reconstruye las mesas completas del casino y limpia entidades de ítems huérfanos si se solicita. */
    public static int repairCasinoTablesAndCleanDrops(ServerWorld overworld, CasinoAnchor anchor, boolean purgeUnownedDrops) {
        if (overworld == null || anchor == null) {
            return 0;
        }
        int minChunk = purgeUnownedDrops ? -CHUNK_RADIUS : -2;
        int maxChunkX = purgeUnownedDrops ? CHUNK_RADIUS : 3;
        int minChunkZ = purgeUnownedDrops ? -CHUNK_RADIUS : -2;
        int maxChunkZ = purgeUnownedDrops ? CHUNK_RADIUS : 2;
        for (int dxChunk = minChunk; dxChunk <= maxChunkX; dxChunk++) {
            for (int dzChunk = minChunkZ; dzChunk <= maxChunkZ; dzChunk++) {
                overworld.getChunk(anchor.startChunkX() + dxChunk, anchor.startChunkZ() + dzChunk);
            }
        }

        int savedTables = DrafteaCasinoCustomEdits.restoreSavedMultiBlockTables(overworld, anchor);
        Set<BlockPos> repairedCenters = new HashSet<>();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int relY : new int[]{1, 10}) {
            int wy = anchor.baseY() + relY;
            for (int dx = -35; dx <= 35; dx++) {
                int wx = anchor.centerX() + dx;
                for (int dz = -30; dz <= 22; dz++) {
                    int wz = anchor.centerZ() + dz;
                    pos.set(wx, wy, wz);
                    BlockState st = overworld.getBlockState(pos);
                    if (!st.isOf(ModBlocks.MESA_DRAFTEA_DIAZ)) {
                        continue;
                    }
                    BlockPos center = MesaDrafteaDiazBlock.getTableCenter(pos, st).toImmutable();
                    if (repairedCenters.add(center)) {
                        MesaDrafteaDiazBlock.placeCompleteTable(
                                overworld,
                                center,
                                st.get(MesaDrafteaDiazBlock.FACING)
                        );
                    }
                }
            }
        }

        if (purgeUnownedDrops) {
            Box searchBox = Box.from(anchor.protectedBox()).expand(2.0D);
            List<ItemEntity> strayDrops = overworld.getEntitiesByClass(
                    ItemEntity.class,
                    searchBox,
                    item -> item.isAlive() && item.getOwner() == null
            );
            for (ItemEntity drop : strayDrops) {
                drop.discard();
            }
        }

        return Math.max(savedTables, repairedCenters.size());
    }

    public static void clearServerCaches(MinecraftServer server) {
        SERVER_ANCHORS.remove(server);
        GENERATED_CHUNKS_IN_SESSION.remove(server);
    }

    public static void setClientBounds(CasinoBoundsPayload payload) {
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

    /** Evalúa o resuelve información del estado actual. */
    public static boolean hasClientBounds() {
        return clientProtectedBox != null;
    }

    public static boolean isInsideCasinoClient(BlockPos pos) {
        BlockBox box = clientProtectedBox;
        if (box == null) {
            return false;
        }
        int centerX = box.getMinX() - DrafteaCasinoWorldState.PROTECTED_MIN_DX;
        int baseY = box.getMinY() - DrafteaCasinoWorldState.PROTECTED_MIN_REL_Y;
        int centerZ = box.getMinZ() - DrafteaCasinoWorldState.PROTECTED_MIN_DZ;
        return DrafteaCasinoWorldState.isInsideSafeZone(centerX, baseY, centerZ, pos);
    }

    public static CasinoBoundsPayload getBoundsPayloadForServer(MinecraftServer server) {
        CasinoAnchor anchor = getAnchor(server);
        if (anchor == null) {
            return CasinoBoundsPayload.empty();
        }
        return CasinoBoundsPayload.fromBox(anchor.protectedBox());
    }

    public static void recordGeneratedChunk(MinecraftServer server, int chunkX, int chunkZ) {
        if (server == null) {
            return;
        }
        GENERATED_CHUNKS_IN_SESSION
                .computeIfAbsent(server, s -> ConcurrentHashMap.newKeySet())
                .add(ChunkPos.toLong(chunkX, chunkZ));
    }

    /** Procesa el evento o acción solicitada. */
    public static CasinoAnchor resolveAnchorForGeneration(
            ServerWorld overworld,
            ChunkGenerator chunkGenerator,
            BiomeSource biomeSource,
            NoiseConfig noiseConfig,
            HeightLimitView heightLimit
    ) {
        MinecraftServer server = overworld.getServer();
        CasinoAnchor cached = SERVER_ANCHORS.get(server);
        if (cached != null) {
            return cached;
        }

        synchronized (ANCHOR_LOCK) {
            cached = SERVER_ANCHORS.get(server);
            if (cached != null) {
                return cached;
            }

            BlockPos spawnPos = overworld.getSpawnPos();
            int baseChunkX = spawnPos.getX() >> 4;
            int baseChunkZ = spawnPos.getZ() >> 4;
            if (server != null && !LobbyTowerManager.isDisabled(server)) {
                LobbyTowerManager.LobbyAnchor lobbyAnchor = LobbyTowerManager.resolveAnchorForGeneration(
                        overworld, chunkGenerator, noiseConfig, heightLimit
                );
                baseChunkX = lobbyAnchor.chunkX();
                baseChunkZ = lobbyAnchor.chunkZ();
            }

            // Mantenimiento periódico de chunks
            // Sección auxiliar
            int cx = baseChunkX;
            int cz = baseChunkZ - 11;
            int centerX = (cx << 4) + 8;
            int centerZ = (cz << 4) + 8;
            int seaLevel = chunkGenerator.getSeaLevel();

            int[] heights = new int[25];
            int hIdx = 0;
            for (int ox = -36; ox <= 36; ox += 18) {
                for (int oz = -32; oz <= 32; oz += 16) {
                    heights[hIdx++] = chunkGenerator.getHeightInGround(
                            centerX + ox, centerZ + oz, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, heightLimit, noiseConfig
                    );
                }
            }

            Arrays.sort(heights);
            int medianH = heights[heights.length / 2];
            int baseY = Math.max(seaLevel + 1, medianH + 1);
            baseY = Math.max(heightLimit.getBottomY() + 10, baseY);
            baseY = Math.min(heightLimit.getTopYInclusive() - 48, baseY);

            CasinoAnchor fixedAnchor = new CasinoAnchor(cx, baseY, cz);
            SERVER_ANCHORS.put(server, fixedAnchor);
            return fixedAnchor;
        }
    }

    @Nullable
    public static CasinoAnchor getAnchor(@Nullable MinecraftServer server) {
        if (server == null) {
            return null;
        }
        CasinoAnchor cached = SERVER_ANCHORS.get(server);
        if (cached != null) {
            return cached;
        }
        ServerWorld overworld = server.getOverworld();
        if (overworld != null && server.isOnThread()) {
            DrafteaCasinoWorldState state = DrafteaCasinoWorldState.get(overworld);
            if (state.isInitialized()) {
                CasinoAnchor restored = new CasinoAnchor(state.getStartChunkX(), state.getBaseY(), state.getStartChunkZ());
                SERVER_ANCHORS.put(server, restored);
                return restored;
            }
        }
        return null;
    }

    public static boolean isProtectedBlock(@Nullable World world, @Nullable BlockPos pos) {
        if (pos == null) {
            return false;
        }
        return isProtectedBlock(world, pos.getX(), pos.getY(), pos.getZ());
    }

    public static boolean isProtectedBlock(@Nullable World world, int x, int y, int z) {
        if (world == null || world.getRegistryKey() != World.OVERWORLD) {
            return false;
        }
        // Definición de bloques
        if (LobbyTowerManager.isProtected(world, x, y, z)) {
            return true;
        }
        if (world.isClient()) {
            BlockBox box = clientProtectedBox;
            return box != null && box.contains(x, y, z);
        }
        CasinoAnchor anchor = getAnchor(world.getServer());
        return anchor != null && anchor.protectedBox().contains(x, y, z);
    }

    public static boolean isInSafeZone(@Nullable ServerWorld world, @Nullable BlockPos pos) {
        if (world == null || pos == null || world.getRegistryKey() != World.OVERWORLD) {
            return false;
        }
        CasinoAnchor anchor = getAnchor(world.getServer());
        return anchor != null && anchor.isInsideSafeZone(pos);
    }

    /** Procesa el evento o acción solicitada. */
    public static int respawnCasinoNpcs(ServerWorld overworld) {
        CasinoAnchor anchor = getAnchor(overworld.getServer());
        if (anchor == null) {
            return 0;
        }
        DrafteaCasinoWorldState state = DrafteaCasinoWorldState.get(overworld);
        int count = spawnCasinoNpcs(overworld, anchor, true);
        if (count > 0) {
            state.markNpcsSpawned();
        }
        return count;
    }

    private static int spawnCasinoNpcs(ServerWorld overworld, CasinoAnchor anchor, boolean clearExisting) {
        if (clearExisting) {
            for (int dxChunk = -CHUNK_RADIUS; dxChunk <= CHUNK_RADIUS; dxChunk++) {
                for (int dzChunk = -CHUNK_RADIUS; dzChunk <= CHUNK_RADIUS; dzChunk++) {
                    overworld.getChunk(anchor.startChunkX() + dxChunk, anchor.startChunkZ() + dzChunk);
                }
            }
            Box searchBox = Box.from(anchor.protectedBox()).expand(8.0);
            List<TonyCasinoNpcEntity> existing = overworld.getEntitiesByClass(
                    TonyCasinoNpcEntity.class, searchBox, entity -> true
            );
            for (TonyCasinoNpcEntity npc : existing) {
                npc.discard();
            }
        }

        int spawned = 0;

        // Sección auxiliar
        BlockPos barCounterSpot = BlockPos.ofFloored(anchor.centerX() + 0.5, anchor.baseY() + 1.0, anchor.centerZ() - 22.5);
        overworld.getChunk(barCounterSpot.getX() >> 4, barCounterSpot.getZ() >> 4);
        double barDz = overworld.getBlockState(barCounterSpot).isSolidBlock(overworld, barCounterSpot) ? -24.5 : -22.5;
        spawned += spawnBartender(overworld, anchor, 0.5, 1.0, barDz, 0.0F) ? 1 : 0;
        spawned += spawnBartender(overworld, anchor, -23.5, 1.0, 17.5, 180.0F) ? 1 : 0;

        spawned += spawnGuard(overworld, anchor, -2.5, 1.0, 25.5, 0.0F, TonyFase3Entity.POSE_CROSSED) ? 1 : 0;
        spawned += spawnGuard(overworld, anchor, 3.5, 1.0, 25.5, 0.0F, TonyFase3Entity.POSE_ALERT) ? 1 : 0;

        spawned += spawnGuard(overworld, anchor, -17.5, 1.0, 18.5, -90.0F, TonyFase3Entity.POSE_ALERT) ? 1 : 0;
        spawned += spawnGuard(overworld, anchor, 18.5, 1.0, 14.5, 70.0F, TonyFase3Entity.POSE_HANDS_CLASPED) ? 1 : 0;
        spawned += spawnGuard(overworld, anchor, -15.5, 1.0, -18.5, 0.0F, TonyFase3Entity.POSE_CROSSED) ? 1 : 0;
        spawned += spawnGuard(overworld, anchor, 0.5, 10.0, -17.5, 0.0F, TonyFase3Entity.POSE_HANDS_CLASPED) ? 1 : 0;

        spawned += spawnSlotClient(overworld, anchor, -10, 1, 5, -10, 1, 3, Direction.SOUTH) ? 1 : 0;
        spawned += spawnSlotClient(overworld, anchor, 13, 1, 2, 11, 1, 2, Direction.EAST) ? 1 : 0;
        spawned += spawnSlotClient(overworld, anchor, -28, 1, 4, -28, 1, 2, Direction.SOUTH) ? 1 : 0;
        spawned += spawnSlotClient(overworld, anchor, 32, 1, 3, 34, 1, 3, Direction.WEST) ? 1 : 0;
        spawned += spawnSlotClient(overworld, anchor, -22, 1, 5, -22, 1, 7, Direction.NORTH) ? 1 : 0;

        spawned += spawnRoamingClient(overworld, anchor, 4.5, 1.0, 12.5, 150.0F) ? 1 : 0;
        spawned += spawnRoamingClient(overworld, anchor, 0.5, 1.0, -2.5, 0.0F) ? 1 : 0;
        spawned += spawnRoamingClient(overworld, anchor, 19.5, 1.0, -6.5, 90.0F) ? 1 : 0;
        spawned += spawnRoamingClient(overworld, anchor, -27.5, 10.0, -1.5, 0.0F) ? 1 : 0;
        spawned += spawnRoamingClient(overworld, anchor, 28.5, 10.0, 2.5, 90.0F) ? 1 : 0;

        return spawned;
    }

    private static boolean spawnBartender(
            ServerWorld world,
            CasinoAnchor anchor,
            double dx,
            double dy,
            double dz,
            float yaw
    ) {
        TonyFase1Entity bartender = new TonyFase1Entity(ModEntities.TONY_FASE1, world);
        return placeCasinoNpc(world, anchor, bartender, dx, dy, dz, yaw);
    }

    private static boolean spawnGuard(
            ServerWorld world,
            CasinoAnchor anchor,
            double dx,
            double dy,
            double dz,
            float yaw,
            int pose
    ) {
        TonyFase3Entity guard = new TonyFase3Entity(ModEntities.TONY_FASE3, world);
        guard.setGuardPose(pose);
        return placeCasinoNpc(world, anchor, guard, dx, dy, dz, yaw);
    }

    private static boolean spawnRoamingClient(
            ServerWorld world,
            CasinoAnchor anchor,
            double dx,
            double dy,
            double dz,
            float yaw
    ) {
        TonyFase2Entity client = new TonyFase2Entity(ModEntities.TONY_FASE2, world);
        return placeCasinoNpc(world, anchor, client, dx, dy, dz, yaw);
    }

    private static boolean spawnSlotClient(
            ServerWorld world,
            CasinoAnchor anchor,
            int standDx,
            int relY,
            int standDz,
            int machineDx,
            int machineRelY,
            int machineDz,
            Direction facing
    ) {
        BlockPos standPos = new BlockPos(anchor.centerX() + standDx, anchor.baseY() + relY, anchor.centerZ() + standDz);
        BlockPos machinePos = new BlockPos(anchor.centerX() + machineDx, anchor.baseY() + machineRelY, anchor.centerZ() + machineDz);
        world.getChunk(standPos.getX() >> 4, standPos.getZ() >> 4);

        TonyFase2Entity client = new TonyFase2Entity(ModEntities.TONY_FASE2, world);
        client.assignInitialSlotSpot(standPos, machinePos, facing);
        return world.spawnEntity(client);
    }

    private static boolean placeCasinoNpc(
            ServerWorld world,
            CasinoAnchor anchor,
            TonyCasinoNpcEntity npc,
            double dx,
            double dy,
            double dz,
            float yaw
    ) {
        Vec3d worldPos = new Vec3d(anchor.centerX() + dx, anchor.baseY() + dy, anchor.centerZ() + dz);
        BlockPos blockPos = BlockPos.ofFloored(worldPos);
        world.getChunk(blockPos.getX() >> 4, blockPos.getZ() >> 4);
        npc.anchorAt(worldPos, yaw, true);
        return world.spawnEntity(npc);
    }
}
