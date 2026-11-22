package pruebano1.modid.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.gen.chunk.placement.SpreadType;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.network.CisternaBoundsPayload;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quinta Gran Dungeon del mod: "La Cisterna" (240x240 bloques en superficie con bosque neblinoso y cancha de fútbol
 * a mitad de escala de las dungeons principales + cisterna subterránea cilíndrica en espiral hasta Y=-54).
 * - ÚNICA en el mundo (solo se genera 1 ejemplar en todo el Overworld).
 * - Prioriza biomas de bosque de pasto verde (excluyendo sabana y biomas fríos/áridos).
 * - Muy difícil de encontrar (>= 6,200 bloques del origen y >= 3,200 de Casa de José Torres, Casa Blanca y Palacio Nacional).
 */
public class CisternaStructure extends Structure {

    public static final MapCodec<CisternaStructure> CODEC = createCodec(CisternaStructure::new);

    // Misma configuración que worldgen/structure_set/cisterna.json
    public static final RandomSpreadStructurePlacement PLACEMENT = new RandomSpreadStructurePlacement(
            380,
            150,
            SpreadType.LINEAR,
            618293745
    );

    /** Radio de chunks (8 chunks = ±128 bloques -> 17x17 chunks = 272x272 bloques). */
    public static final int CHUNK_RADIUS = 8;

    private static final Object ANCHOR_LOCK = new Object();
    private static final Map<Long, CisternaAnchor> SEED_ANCHOR_CACHE = new ConcurrentHashMap<>();

    public record CisternaAnchor(int startChunkX, int baseY, int startChunkZ) {
        public int centerX() {
            return (startChunkX << 4) + 8;
        }

        public int centerZ() {
            return (startChunkZ << 4) + 8;
        }

        public int waterSurfaceY() {
            return CisternaPiece.computeWaterSurfaceY(baseY);
        }

        public BlockPos frontEntranceTpPos() {
            return new BlockPos(centerX(), baseY + 1, centerZ() + 42);
        }

        public BlockPos fieldCenterPos() {
            return new BlockPos(centerX(), baseY, centerZ());
        }

        public BlockPos finalBossFloorPos() {
            return new BlockPos(centerX(), CisternaPiece.BOTTOM_Y + 1, centerZ());
        }

        public BlockPos entranceWaystonePos() {
            return new BlockPos(centerX() - 5, baseY + 1, centerZ() + 38);
        }

        public BlockPos preWaterWaystonePos() {
            return CisternaPiece.computePreWaterWaystonePos(centerX(), baseY, centerZ());
        }

        public Direction preWaterWaystoneFacing() {
            return CisternaPiece.computePreWaterWaystoneFacing(centerX(), baseY, centerZ());
        }
    }

    private record SiteEval(ChunkPos chunk, int medianY, int reliefScore) {}

    public CisternaStructure(Config config) {
        super(config);
    }

    public static boolean isValidPlacementStartChunk(long seed, int chunkX, int chunkZ) {
        ChunkPos expected = PLACEMENT.getStartChunk(seed, chunkX, chunkZ);
        return expected.x == chunkX && expected.z == chunkZ;
    }

    public static void clearCaches() {
        SEED_ANCHOR_CACHE.clear();
        CisternaWorldState.clearCache();
    }

    public static void onOverworldLoaded(ServerWorld overworld) {
        if (overworld.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        boolean needsRecalc = false;
        synchronized (ANCHOR_LOCK) {
            CisternaWorldState state = CisternaWorldState.get(overworld);
            if (state.isInitialized()) {
                if (isValidPlacementStartChunk(overworld.getSeed(), state.getStartChunkX(), state.getStartChunkZ())) {
                    SEED_ANCHOR_CACHE.put(
                            overworld.getSeed(),
                            new CisternaAnchor(state.getStartChunkX(), state.getBaseY(), state.getStartChunkZ())
                    );
                } else {
                    SEED_ANCHOR_CACHE.remove(overworld.getSeed());
                    state.resetUpgradedChunks();
                    needsRecalc = true;
                }
            }
        }
        if (needsRecalc) {
            getOrResolveUniqueAnchor(overworld);
        }
    }

    @Nullable
    public static CisternaAnchor getOrResolveUniqueAnchor(ServerWorld overworld) {
        if (overworld == null || overworld.getServer() == null) {
            return null;
        }
        ServerWorld targetWorld = overworld.getServer().getOverworld();
        if (targetWorld == null) {
            return null;
        }
        return resolveUniqueAnchor(
                targetWorld.getSeed(),
                targetWorld,
                targetWorld.getChunkManager().getChunkGenerator(),
                targetWorld.getChunkManager().getChunkGenerator().getBiomeSource(),
                targetWorld.getChunkManager().getNoiseConfig(),
                targetWorld
        );
    }

    public static CisternaBoundsPayload getBoundsPayload(ServerWorld overworld) {
        CisternaAnchor anchor = getOrResolveUniqueAnchor(overworld);
        if (anchor == null) {
            return CisternaBoundsPayload.empty();
        }
        CisternaWorldState state = CisternaWorldState.get(overworld);
        return new CisternaBoundsPayload(
                true,
                anchor.centerX(),
                anchor.baseY(),
                anchor.centerZ(),
                CisternaPiece.ESTATE_RADIUS,
                anchor.waterSurfaceY(),
                state.isPhase2Darkness()
        );
    }

    public static CisternaAnchor resolveUniqueAnchor(
            long seed,
            @Nullable ServerWorld overworld,
            ChunkGenerator chunkGenerator,
            BiomeSource biomeSource,
            NoiseConfig noiseConfig,
            HeightLimitView heightLimit
    ) {
        CisternaAnchor cached = SEED_ANCHOR_CACHE.get(seed);
        if (cached != null) {
            return cached;
        }

        synchronized (ANCHOR_LOCK) {
            cached = SEED_ANCHOR_CACHE.get(seed);
            if (cached != null) {
                return cached;
            }

            if (overworld != null && overworld.getRegistryKey() == World.OVERWORLD) {
                boolean onMainThread = overworld.getServer() == null || overworld.getServer().isOnThread();
                CisternaWorldState state = onMainThread
                        ? CisternaWorldState.get(overworld)
                        : CisternaWorldState.peekCached();
                if (state != null && state.isInitialized()) {
                    if (isValidPlacementStartChunk(seed, state.getStartChunkX(), state.getStartChunkZ())) {
                        CisternaAnchor fromState = new CisternaAnchor(state.getStartChunkX(), state.getBaseY(), state.getStartChunkZ());
                        SEED_ANCHOR_CACHE.put(seed, fromState);
                        return fromState;
                    }
                    if (onMainThread) {
                        state.resetUpgradedChunks();
                    } else {
                        overworld.getServer().execute(() -> CisternaWorldState.get(overworld).resetUpgradedChunks());
                    }
                }
            }

            CasaJoseTorresStructure.HouseAnchor joseAnchor = CasaJoseTorresStructure.resolveUniqueAnchor(
                    seed, overworld, chunkGenerator, biomeSource, noiseConfig, heightLimit
            );
            CasaBlancaStructure.WhiteHouseAnchor whiteHouseAnchor = CasaBlancaStructure.resolveUniqueAnchor(
                    seed, overworld, chunkGenerator, biomeSource, noiseConfig, heightLimit
            );
            PalacioNacionalStructure.PalaceAnchor palacioAnchor = PalacioNacionalStructure.resolveUniqueAnchor(
                    seed, overworld, chunkGenerator, biomeSource, noiseConfig, heightLimit
            );

            MultiNoiseUtil.MultiNoiseSampler sampler = noiseConfig.getMultiNoiseSampler();
            int seaLevel = chunkGenerator.getSeaLevel();
            SiteEval chosenEval = null;

            // 1. Buscar un bosque de pasto verde en anillos lejanos (>= 6,200 bloques del spawn y >= 3,200 de otras dungeons)
            for (int ring = 1; ring <= 6; ring++) {
                SiteEval bestInRing = null;
                for (int rx = -ring; rx <= ring; rx++) {
                    for (int rz = -ring; rz <= ring; rz++) {
                        if (Math.abs(rx) != ring && Math.abs(rz) != ring) {
                            continue;
                        }
                        ChunkPos candidate = PLACEMENT.getStartChunk(seed, rx * 380, rz * 380);
                        int cx = candidate.getCenterX();
                        int cz = candidate.getCenterZ();
                        long originDistSq = (long) cx * cx + (long) cz * cz;
                        if (originDistSq < 6200L * 6200L) {
                            continue;
                        }
                        if (isTooCloseToOtherDungeons(cx, cz, joseAnchor, whiteHouseAnchor, palacioAnchor)) {
                            continue;
                        }
                        if (!isValidForestSite(biomeSource, sampler, cx, cz)) {
                            continue;
                        }
                        SiteEval eval = evaluateSiteRelief(candidate, chunkGenerator, noiseConfig, heightLimit, seaLevel);
                        if (bestInRing == null || eval.reliefScore() < bestInRing.reliefScore()) {
                            bestInRing = eval;
                        }
                    }
                }
                if (bestInRing != null) {
                    chosenEval = bestInRing;
                    break;
                }
            }

            // 2. Respaldo en cualquier bioma de pasto verde (excluyendo sabana/nieve/océano)
            if (chosenEval == null) {
                for (int ring = 1; ring <= 8; ring++) {
                    SiteEval bestInRing = null;
                    for (int rx = -ring; rx <= ring; rx++) {
                        for (int rz = -ring; rz <= ring; rz++) {
                            if (Math.abs(rx) != ring && Math.abs(rz) != ring) {
                                continue;
                            }
                            ChunkPos candidate = PLACEMENT.getStartChunk(seed, rx * 380, rz * 380);
                            int cx = candidate.getCenterX();
                            int cz = candidate.getCenterZ();
                            long originDistSq = (long) cx * cx + (long) cz * cz;
                            if (originDistSq < 6200L * 6200L) {
                                continue;
                            }
                            if (isTooCloseToOtherDungeons(cx, cz, joseAnchor, whiteHouseAnchor, palacioAnchor)) {
                                continue;
                            }
                            if (!isFallbackGreenLandSite(biomeSource, sampler, cx, cz)) {
                                continue;
                            }
                            SiteEval eval = evaluateSiteRelief(candidate, chunkGenerator, noiseConfig, heightLimit, seaLevel);
                            if (bestInRing == null || eval.reliefScore() < bestInRing.reliefScore()) {
                                bestInRing = eval;
                            }
                        }
                    }
                    if (bestInRing != null) {
                        chosenEval = bestInRing;
                        break;
                    }
                }
            }

            // 3. Último respaldo determinista
            if (chosenEval == null) {
                int[][] fallbackCells = {{760, 760}, {-760, 760}, {760, -760}, {-760, -760}};
                for (int[] cell : fallbackCells) {
                    ChunkPos fb = PLACEMENT.getStartChunk(seed, cell[0], cell[1]);
                    if (!isTooCloseToOtherDungeons(fb.getCenterX(), fb.getCenterZ(), joseAnchor, whiteHouseAnchor, palacioAnchor)) {
                        chosenEval = evaluateSiteRelief(fb, chunkGenerator, noiseConfig, heightLimit, seaLevel);
                        break;
                    }
                }
                if (chosenEval == null) {
                    chosenEval = evaluateSiteRelief(PLACEMENT.getStartChunk(seed, 1140, 760), chunkGenerator, noiseConfig, heightLimit, seaLevel);
                }
            }

            ChunkPos chosenChunk = chosenEval.chunk();
            int baseY = Math.min(Math.max(chosenEval.medianY(), Math.max(66, seaLevel + 4)), 104);

            CisternaAnchor resolved = new CisternaAnchor(chosenChunk.x, baseY, chosenChunk.z);
            SEED_ANCHOR_CACHE.put(seed, resolved);

            if (overworld != null && overworld.getRegistryKey() == World.OVERWORLD) {
                if (overworld.getServer() != null && !overworld.getServer().isOnThread()) {
                    overworld.getServer().execute(() ->
                            CisternaWorldState.get(overworld).setAnchor(resolved.startChunkX(), resolved.baseY(), resolved.startChunkZ())
                    );
                } else {
                    CisternaWorldState.get(overworld).setAnchor(resolved.startChunkX(), resolved.baseY(), resolved.startChunkZ());
                }
            }
            return resolved;
        }
    }

    private static SiteEval evaluateSiteRelief(
            ChunkPos candidate,
            ChunkGenerator chunkGenerator,
            NoiseConfig noiseConfig,
            HeightLimitView heightLimit,
            int seaLevel
    ) {
        int centerX = candidate.getCenterX();
        int centerZ = candidate.getCenterZ();
        int[] heights = new int[25];
        int idx = 0;
        int submergedCount = 0;

        for (int ox = -80; ox <= 80; ox += 40) {
            for (int oz = -80; oz <= 80; oz += 40) {
                int h = chunkGenerator.getHeightInGround(
                        centerX + ox,
                        centerZ + oz,
                        Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                        heightLimit,
                        noiseConfig
                );
                if (h <= seaLevel) {
                    submergedCount++;
                }
                heights[idx++] = h;
            }
        }
        Arrays.sort(heights);
        int medianY = heights[heights.length / 2];
        int spread = heights[20] - heights[4];
        int highPenalty = Math.max(0, medianY - 94) * 3;
        int score = spread * 3 + submergedCount * 25 + highPenalty;
        return new SiteEval(candidate, medianY, score);
    }

    private static boolean isTooCloseToOtherDungeons(
            int cx,
            int cz,
            @Nullable CasaJoseTorresStructure.HouseAnchor joseAnchor,
            @Nullable CasaBlancaStructure.WhiteHouseAnchor whiteHouseAnchor,
            @Nullable PalacioNacionalStructure.PalaceAnchor palacioAnchor
    ) {
        if (joseAnchor != null) {
            long dx = cx - joseAnchor.centerX();
            long dz = cz - joseAnchor.centerZ();
            if (dx * dx + dz * dz < 3200L * 3200L) {
                return true;
            }
        }
        if (whiteHouseAnchor != null) {
            long dx = cx - whiteHouseAnchor.centerX();
            long dz = cz - whiteHouseAnchor.centerZ();
            if (dx * dx + dz * dz < 3200L * 3200L) {
                return true;
            }
        }
        if (palacioAnchor != null) {
            long dx = cx - palacioAnchor.centerX();
            long dz = cz - palacioAnchor.centerZ();
            if (dx * dx + dz * dz < 3200L * 3200L) {
                return true;
            }
        }
        return false;
    }

    public static boolean isValidForestSite(
            BiomeSource biomeSource,
            MultiNoiseUtil.MultiNoiseSampler sampler,
            int centerX,
            int centerZ
    ) {
        RegistryEntry<Biome> centerBiome = biomeSource.getBiome(centerX >> 2, 72 >> 2, centerZ >> 2, sampler);
        if (!GreenGrassBiomeHelper.isGreenForestBiome(centerBiome, new BlockPos(centerX, 72, centerZ))) {
            return false;
        }

        int forestMatches = 0;
        int greenMatches = 0;
        int totalSamples = 0;
        for (int ox = -96; ox <= 96; ox += 48) {
            for (int oz = -96; oz <= 96; oz += 48) {
                totalSamples++;
                int sx = centerX + ox;
                int sz = centerZ + oz;
                RegistryEntry<Biome> b = biomeSource.getBiome(sx >> 2, 72 >> 2, sz >> 2, sampler);
                if (b.isIn(BiomeTags.IS_OCEAN) || b.isIn(BiomeTags.IS_DEEP_OCEAN)) {
                    return false;
                }
                BlockPos samplePos = new BlockPos(sx, 72, sz);
                if (GreenGrassBiomeHelper.isGreenForestBiome(b, samplePos)) {
                    forestMatches++;
                    greenMatches++;
                } else if (GreenGrassBiomeHelper.isGreenGrassBiomeExcludingSavanna(b, samplePos)) {
                    greenMatches++;
                }
            }
        }
        return forestMatches >= (totalSamples * 2) / 5 && greenMatches >= (totalSamples * 3) / 5;
    }

    private static boolean isFallbackGreenLandSite(
            BiomeSource biomeSource,
            MultiNoiseUtil.MultiNoiseSampler sampler,
            int centerX,
            int centerZ
    ) {
        RegistryEntry<Biome> centerBiome = biomeSource.getBiome(centerX >> 2, 72 >> 2, centerZ >> 2, sampler);
        if (!GreenGrassBiomeHelper.isGreenGrassBiomeExcludingSavanna(centerBiome, new BlockPos(centerX, 72, centerZ))) {
            return false;
        }
        int valid = 0;
        for (int ox = -80; ox <= 80; ox += 80) {
            for (int oz = -80; oz <= 80; oz += 80) {
                int sx = centerX + ox;
                int sz = centerZ + oz;
                RegistryEntry<Biome> b = biomeSource.getBiome(sx >> 2, 72 >> 2, sz >> 2, sampler);
                if (GreenGrassBiomeHelper.isGreenGrassBiomeExcludingSavanna(b, new BlockPos(sx, 72, sz))) {
                    valid++;
                }
            }
        }
        return valid >= 5;
    }

    public static boolean isPosInCisterna(ServerWorldAccess worldAccess, BlockPos pos) {
        ServerWorld serverWorld = worldAccess.toServerWorld();
        if (serverWorld.getRegistryKey() != World.OVERWORLD) {
            return false;
        }
        CisternaAnchor anchor = getOrResolveUniqueAnchor(serverWorld);
        if (anchor == null) {
            return false;
        }
        int dx = pos.getX() - anchor.centerX();
        int dz = pos.getZ() - anchor.centerZ();
        return Math.abs(dx) <= CisternaPiece.ESTATE_RADIUS
                && Math.abs(dz) <= CisternaPiece.ESTATE_RADIUS;
    }

    @Override
    protected Optional<StructurePosition> getStructurePosition(Context context) {
        ChunkPos chunkPos = context.chunkPos();
        CisternaAnchor anchor = resolveUniqueAnchor(
                context.seed(),
                null,
                context.chunkGenerator(),
                context.biomeSource(),
                context.noiseConfig(),
                context.world()
        );

        if (chunkPos.x != anchor.startChunkX() || chunkPos.z != anchor.startChunkZ()) {
            return Optional.empty();
        }

        BlockPos pos = new BlockPos(anchor.centerX(), anchor.baseY(), anchor.centerZ());
        return Optional.of(new StructurePosition(pos, collector -> {
            collector.addPiece(new CisternaPiece(anchor.centerX(), anchor.baseY(), anchor.centerZ()));
        }));
    }

    @Override
    public StructureType<?> getType() {
        return ModStructures.CISTERNA_TYPE;
    }
}
