package pruebano1.modid.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.gen.chunk.placement.SpreadType;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Segunda gran Dungeon del mod: "La Casa de José Torres" (420x420 bloques, casi del tamaño de Isla Penstein).
 * - ÚNICA en el mundo (solo se genera 1 ejemplar en todo el Overworld).
 * - Súper y extremadamente difícil de encontrar (~4,500 a 9,500 bloques de distancia del origen).
 * - Aparece en cualquier bioma terrestre sin nieve, con nivelación y transición suave sin cortes bruscos de terreno.
 */
public class CasaJoseTorresStructure extends Structure {

    public static final MapCodec<CasaJoseTorresStructure> CODEC = createCodec(CasaJoseTorresStructure::new);

    // Misma configuración que worldgen/structure_set/casa_jose_torres.json
    public static final RandomSpreadStructurePlacement PLACEMENT = new RandomSpreadStructurePlacement(
            320,
            120,
            SpreadType.LINEAR,
            847291635
    );

    /** Radio de chunks (15 chunks = ±240 bloques = 480x480 bloques) que abarca toda la propiedad y su talud suave. */
    public static final int CHUNK_RADIUS = 15;

    private static final Object ANCHOR_LOCK = new Object();
    private static final Map<Long, HouseAnchor> SEED_ANCHOR_CACHE = new ConcurrentHashMap<>();

    public record HouseAnchor(int startChunkX, int baseY, int startChunkZ) {
        public int centerX() {
            return (startChunkX << 4) + 8;
        }

        public int centerZ() {
            return (startChunkZ << 4) + 8;
        }

        public BlockPos frontEntranceTpPos() {
            return new BlockPos(centerX(), baseY + 1, centerZ() + 72);
        }

        public BlockPos backyardCassettePos() {
            return new BlockPos(centerX() + CasaJoseTorresPiece.CASSETTE_REL_X, baseY + 2, centerZ() + CasaJoseTorresPiece.CASSETTE_REL_Z);
        }
    }

    public CasaJoseTorresStructure(Config config) {
        super(config);
    }

    public static boolean isValidPlacementStartChunk(long seed, int chunkX, int chunkZ) {
        ChunkPos expected = PLACEMENT.getStartChunk(seed, chunkX, chunkZ);
        return expected.x == chunkX && expected.z == chunkZ;
    }

    public static void clearCaches() {
        SEED_ANCHOR_CACHE.clear();
        CasaJoseTorresWorldState.clearCache();
    }

    public static void onOverworldLoaded(ServerWorld overworld) {
        if (overworld.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        boolean needsRecalc = false;
        synchronized (ANCHOR_LOCK) {
            CasaJoseTorresWorldState state = CasaJoseTorresWorldState.get(overworld);
            if (state.isInitialized()) {
                if (isValidPlacementStartChunk(overworld.getSeed(), state.getStartChunkX(), state.getStartChunkZ())) {
                    SEED_ANCHOR_CACHE.put(
                            overworld.getSeed(),
                            new HouseAnchor(state.getStartChunkX(), state.getBaseY(), state.getStartChunkZ())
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
    public static HouseAnchor getOrResolveUniqueAnchor(ServerWorld overworld) {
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

    /**
     * Resuelve de forma determinista la ÚNICA ubicación de La Casa de José Torres para la semilla del mundo:
     * busca lejos del spawn (~4,500 a 9,500 bloques) un bioma con tierra firme libre de nieve.
     */
    public static HouseAnchor resolveUniqueAnchor(
            long seed,
            @Nullable ServerWorld overworld,
            ChunkGenerator chunkGenerator,
            BiomeSource biomeSource,
            NoiseConfig noiseConfig,
            HeightLimitView heightLimit
    ) {
        HouseAnchor cached = SEED_ANCHOR_CACHE.get(seed);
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
                CasaJoseTorresWorldState state = onMainThread
                        ? CasaJoseTorresWorldState.get(overworld)
                        : CasaJoseTorresWorldState.peekCached();
                if (state != null && state.isInitialized()) {
                    if (isValidPlacementStartChunk(seed, state.getStartChunkX(), state.getStartChunkZ())) {
                        HouseAnchor fromState = new HouseAnchor(state.getStartChunkX(), state.getBaseY(), state.getStartChunkZ());
                        SEED_ANCHOR_CACHE.put(seed, fromState);
                        return fromState;
                    }
                    if (onMainThread) {
                        state.resetUpgradedChunks();
                    } else if (overworld.getServer() != null) {
                        overworld.getServer().execute(() -> CasaJoseTorresWorldState.get(overworld).resetUpgradedChunks());
                    }
                }
            }

            MultiNoiseUtil.MultiNoiseSampler sampler = noiseConfig.getMultiNoiseSampler();
            int seaLevel = chunkGenerator.getSeaLevel();

            SiteCandidate chosenCandidate = null;

            // 1. Buscar en anillos lejanos de RandomSpreadStructurePlacement (entre ~4,200 y ~14,000 bloques del origen)
            // eligiendo el candidato de menor relieve en el primer anillo con sitios válidos.
            for (int ring = 1; ring <= 4; ring++) {
                SiteCandidate ringBest = null;
                for (int rx = -ring; rx <= ring; rx++) {
                    for (int rz = -ring; rz <= ring; rz++) {
                        if (Math.abs(rx) != ring && Math.abs(rz) != ring) {
                            continue;
                        }
                        ChunkPos candidate = PLACEMENT.getStartChunk(seed, rx * 320, rz * 320);
                        long blockDistSq = (long) candidate.getCenterX() * candidate.getCenterX()
                                + (long) candidate.getCenterZ() * candidate.getCenterZ();
                        if (blockDistSq < 4200L * 4200L) {
                            continue; // Garantizar que esté muy lejos del spawn (>= 4,200 bloques)
                        }
                        if (!isValidSnowyEstateSite(biomeSource, sampler, candidate.getCenterX(), candidate.getCenterZ())) {
                            continue;
                        }
                        SiteCandidate eval = evaluateSiteRelief(candidate, chunkGenerator, noiseConfig, heightLimit, seaLevel);
                        if (ringBest == null || eval.score() < ringBest.score()) {
                            ringBest = eval;
                        }
                    }
                }
                if (ringBest != null) {
                    chosenCandidate = ringBest;
                    break;
                }
            }

            // 2. Respaldo determinista dentro de la rejilla PLACEMENT (ring = 1..6) con filtro terrestre relajado
            if (chosenCandidate == null) {
                for (int ring = 1; ring <= 6; ring++) {
                    SiteCandidate ringBest = null;
                    for (int rx = -ring; rx <= ring; rx++) {
                        for (int rz = -ring; rz <= ring; rz++) {
                            if (Math.abs(rx) != ring && Math.abs(rz) != ring) {
                                continue;
                            }
                            ChunkPos candidate = PLACEMENT.getStartChunk(seed, rx * 320, rz * 320);
                            long blockDistSq = (long) candidate.getCenterX() * candidate.getCenterX()
                                    + (long) candidate.getCenterZ() * candidate.getCenterZ();
                            if (blockDistSq < 4200L * 4200L) {
                                continue;
                            }
                            if (!isFallbackLandSite(biomeSource, sampler, candidate.getCenterX(), candidate.getCenterZ())) {
                                continue;
                            }
                            SiteCandidate eval = evaluateSiteRelief(candidate, chunkGenerator, noiseConfig, heightLimit, seaLevel);
                            if (ringBest == null || eval.score() < ringBest.score()) {
                                ringBest = eval;
                            }
                        }
                    }
                    if (ringBest != null) {
                        chosenCandidate = ringBest;
                        break;
                    }
                }
            }

            if (chosenCandidate == null) {
                chosenCandidate = evaluateSiteRelief(
                        PLACEMENT.getStartChunk(seed, 320, -320),
                        chunkGenerator,
                        noiseConfig,
                        heightLimit,
                        seaLevel
                );
            }

            ChunkPos chosenChunk = chosenCandidate.chunk();
            int baseY = Math.min(Math.max(chosenCandidate.medianY(), Math.max(64, seaLevel + 2)), 92);

            HouseAnchor resolved = new HouseAnchor(chosenChunk.x, baseY, chosenChunk.z);
            SEED_ANCHOR_CACHE.put(seed, resolved);

            if (overworld != null && overworld.getRegistryKey() == World.OVERWORLD) {
                if (overworld.getServer() != null && !overworld.getServer().isOnThread()) {
                    overworld.getServer().execute(() ->
                            CasaJoseTorresWorldState.get(overworld).setAnchor(resolved.startChunkX(), resolved.baseY(), resolved.startChunkZ())
                    );
                } else {
                    CasaJoseTorresWorldState.get(overworld).setAnchor(resolved.startChunkX(), resolved.baseY(), resolved.startChunkZ());
                }
            }
            return resolved;
        }
    }

    private record SiteCandidate(ChunkPos chunk, int medianY, int relief, int underwaterCount, int score) {
    }

    private static SiteCandidate evaluateSiteRelief(
            ChunkPos chunk,
            ChunkGenerator chunkGenerator,
            NoiseConfig noiseConfig,
            HeightLimitView heightLimit,
            int seaLevel
    ) {
        int centerX = chunk.getCenterX();
        int centerZ = chunk.getCenterZ();
        int[] heights = new int[9];
        int idx = 0;
        int minH = Integer.MAX_VALUE;
        int maxH = Integer.MIN_VALUE;
        int underwaterCount = 0;

        for (int ox = -120; ox <= 120; ox += 120) {
            for (int oz = -120; oz <= 120; oz += 120) {
                int h = chunkGenerator.getHeightInGround(
                        centerX + ox,
                        centerZ + oz,
                        Heightmap.Type.OCEAN_FLOOR_WG,
                        heightLimit,
                        noiseConfig
                );
                heights[idx++] = h;
                if (h < minH) {
                    minH = h;
                }
                if (h > maxH) {
                    maxH = h;
                }
                if (h < seaLevel) {
                    underwaterCount++;
                }
            }
        }

        Arrays.sort(heights);
        int medianY = heights[heights.length / 2];
        int relief = maxH - minH;
        int score = relief + underwaterCount * 14;
        return new SiteCandidate(chunk, medianY, relief, underwaterCount, score);
    }

    /**
     * Verifica en cuadrícula 5x5 (±160 bloques, Y=64) que el centro y el perímetro estén en tierra firme sin nieve ni océano.
     */
    public static boolean isValidSnowyEstateSite(
            BiomeSource biomeSource,
            MultiNoiseUtil.MultiNoiseSampler sampler,
            int centerX,
            int centerZ
    ) {
        RegistryEntry<Biome> centerBiome = biomeSource.getBiome(centerX >> 2, 64 >> 2, centerZ >> 2, sampler);
        if (!isSnowyLandBiome(centerBiome, new BlockPos(centerX, 64, centerZ))) {
            return false;
        }
        int validLandMatches = 0;
        for (int ox = -160; ox <= 160; ox += 80) {
            for (int oz = -160; oz <= 160; oz += 80) {
                int sx = centerX + ox;
                int sz = centerZ + oz;
                RegistryEntry<Biome> b = biomeSource.getBiome(sx >> 2, 64 >> 2, sz >> 2, sampler);
                BlockPos samplePos = new BlockPos(sx, 64, sz);
                if (b.isIn(BiomeTags.IS_OCEAN)
                        || b.isIn(BiomeTags.IS_DEEP_OCEAN)
                        || isSnowyOrColdBiome(b, samplePos)) {
                    return false;
                }
                if (isSnowyLandBiome(b, samplePos)) {
                    validLandMatches++;
                }
            }
        }
        return validLandMatches >= 15;
    }

    private static boolean isFallbackLandSite(
            BiomeSource biomeSource,
            MultiNoiseUtil.MultiNoiseSampler sampler,
            int centerX,
            int centerZ
    ) {
        RegistryEntry<Biome> centerBiome = biomeSource.getBiome(centerX >> 2, 64 >> 2, centerZ >> 2, sampler);
        if (!isSnowyLandBiome(centerBiome, new BlockPos(centerX, 64, centerZ))) {
            return false;
        }
        int validLandMatches = 0;
        for (int ox = -120; ox <= 120; ox += 120) {
            for (int oz = -120; oz <= 120; oz += 120) {
                int sx = centerX + ox;
                int sz = centerZ + oz;
                RegistryEntry<Biome> b = biomeSource.getBiome(sx >> 2, 64 >> 2, sz >> 2, sampler);
                if (isSnowyLandBiome(b, new BlockPos(sx, 64, sz))) {
                    validLandMatches++;
                }
            }
        }
        return validLandMatches >= 5;
    }

    public static boolean isSnowyLandBiome(RegistryEntry<Biome> biomeEntry, BlockPos pos) {
        if (biomeEntry.isIn(BiomeTags.IS_MOUNTAIN)) {
            return false;
        }
        return GreenGrassBiomeHelper.isGreenGrassBiomeExcludingSavanna(biomeEntry, pos);
    }

    private static boolean isSnowyOrColdBiome(RegistryEntry<Biome> biomeEntry, BlockPos pos) {
        if (biomeEntry.isIn(BiomeTags.IS_MOUNTAIN)) {
            return true;
        }
        Optional<RegistryKey<Biome>> keyOpt = biomeEntry.getKey();
        if (keyOpt.isPresent()) {
            RegistryKey<Biome> key = keyOpt.get();
            if (key == BiomeKeys.WINDSWEPT_HILLS
                    || key == BiomeKeys.WINDSWEPT_FOREST) {
                return true;
            }
        }
        return !GreenGrassBiomeHelper.isGreenGrassBiomeExcludingSavanna(biomeEntry, pos);
    }

    /**
     * Comprueba en O(1) si un jugador se encuentra dentro de los 420x420 bloques de "La Casa de José Torres".
     */
    public static boolean isPosInCasaJoseTorres(ServerWorldAccess worldAccess, BlockPos pos) {
        ServerWorld serverWorld = worldAccess.toServerWorld();
        if (serverWorld.getRegistryKey() != World.OVERWORLD) {
            return false;
        }
        HouseAnchor anchor = getOrResolveUniqueAnchor(serverWorld);
        if (anchor == null) {
            return false;
        }
        int dx = pos.getX() - anchor.centerX();
        int dz = pos.getZ() - anchor.centerZ();
        return Math.abs(dx) <= CasaJoseTorresPiece.ESTATE_RADIUS
                && Math.abs(dz) <= CasaJoseTorresPiece.ESTATE_RADIUS;
    }

    @Override
    protected Optional<StructurePosition> getStructurePosition(Context context) {
        ChunkPos chunkPos = context.chunkPos();
        HouseAnchor anchor = resolveUniqueAnchor(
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
            collector.addPiece(new CasaJoseTorresPiece(anchor.centerX(), anchor.baseY(), anchor.centerZ()));
        }));
    }

    @Override
    public StructureType<?> getType() {
        return ModStructures.CASA_JOSE_TORRES_TYPE;
    }
}
