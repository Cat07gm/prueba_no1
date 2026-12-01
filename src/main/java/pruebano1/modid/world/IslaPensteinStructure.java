package pruebano1.modid.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.gen.chunk.placement.SpreadType;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Generación y estructura del mundo. */
public class IslaPensteinStructure extends Structure {

    public static final MapCodec<IslaPensteinStructure> CODEC = createCodec(IslaPensteinStructure::new);

    // Misma configuración exacta que worldgen/structure_set/isla_penstein.json
    public static final RandomSpreadStructurePlacement PLACEMENT = new RandomSpreadStructurePlacement(
            180,
            60,
            SpreadType.LINEAR,
            194827364
    );

    // Mantenimiento periódico de chunks
    public static final int CHUNK_RADIUS = 18;

    private static final Map<Long, Boolean> VALID_CENTER_CACHE = new ConcurrentHashMap<>();

    public static void clearCaches() {
        VALID_CENTER_CACHE.clear();
        IslaPensteinWorldState.clearCache();
    }

    public IslaPensteinStructure(Config config) {
        super(config);
    }

    /** Procesa el evento o acción solicitada. */
    public static ChunkPos findIslandStartChunk(long seed, int chunkX, int chunkZ) {
        return findIslandStartChunkWithin(seed, chunkX, chunkZ, CHUNK_RADIUS);
    }

    public static ChunkPos findIslandStartChunkWithin(long seed, int chunkX, int chunkZ, int searchChunkRadius) {
        int r = searchChunkRadius;
        int[][] cornerOffsets = {{0, 0}, {-r, -r}, {r, -r}, {-r, r}, {r, r}};
        for (int[] off : cornerOffsets) {
            ChunkPos candidate = PLACEMENT.getStartChunk(seed, chunkX + off[0], chunkZ + off[1]);
            if (Math.abs(chunkX - candidate.x) <= r && Math.abs(chunkZ - candidate.z) <= r) {
                return candidate;
            }
        }
        return null;
    }

    public static boolean isValidIslandCenter(
            long seed,
            ChunkGenerator chunkGenerator,
            BiomeSource biomeSource,
            NoiseConfig noiseConfig,
            HeightLimitView world,
            ChunkPos startChunk
    ) {
        long cacheKey = (seed * 31L) ^ startChunk.toLong();
        return VALID_CENTER_CACHE.computeIfAbsent(cacheKey, k -> {
            int centerX = startChunk.getCenterX();
            int centerZ = startChunk.getCenterZ();
            MultiNoiseUtil.MultiNoiseSampler sampler = noiseConfig.getMultiNoiseSampler();

            // Verificar que el centro sea estrictamente océano profundo
            RegistryEntry<Biome> centerBiome = biomeSource.getBiome(centerX >> 2, 62 >> 2, centerZ >> 2, sampler);
            if (!centerBiome.isIn(BiomeTags.IS_DEEP_OCEAN)) {
                return false;
            }

            // Definición de bloques
            // Sección auxiliar
            for (int ox = -360; ox <= 360; ox += 90) {
                for (int oz = -360; oz <= 360; oz += 90) {
                    int sampleX = centerX + ox;
                    int sampleZ = centerZ + oz;

                    RegistryEntry<Biome> biome = biomeSource.getBiome(sampleX >> 2, 62 >> 2, sampleZ >> 2, sampler);
                    if (!biome.isIn(BiomeTags.IS_OCEAN)) {
                        return false;
                    }

                    if (Math.abs(ox) <= 270 && Math.abs(oz) <= 270) {
                        int floorY = chunkGenerator.getHeightInGround(
                                sampleX,
                                sampleZ,
                                Heightmap.Type.OCEAN_FLOOR_WG,
                                world,
                                noiseConfig
                        );
                        if (floorY > 57) {
                            return false;
                        }
                    }
                }
            }
            return true;
        });
    }

    private static ChunkPos getValidIslandStartAt(ServerWorldAccess worldAccess, BlockPos pos) {
        ServerWorld serverWorld = worldAccess.toServerWorld();
        if (serverWorld.getRegistryKey() != World.OVERWORLD) {
            return null;
        }
        long seed = serverWorld.getSeed();
        ChunkPos startChunk = findIslandStartChunk(seed, pos.getX() >> 4, pos.getZ() >> 4);
        if (startChunk == null) {
            return null;
        }
        boolean valid = isValidIslandCenter(
                seed,
                serverWorld.getChunkManager().getChunkGenerator(),
                serverWorld.getChunkManager().getChunkGenerator().getBiomeSource(),
                serverWorld.getChunkManager().getNoiseConfig(),
                serverWorld,
                startChunk
        );
        return valid ? startChunk : null;
    }

    public static boolean isPosInIslandCleanupZone(ServerWorld world, BlockPos pos) {
        return getValidIslandStartAt(world, pos) != null;
    }

    public static boolean isPosInIslandOceanPerimeter(ServerWorld world, BlockPos pos) {
        ChunkPos startChunk = getValidIslandStartAt(world, pos);
        if (startChunk == null) {
            return false;
        }
        int dx = pos.getX() - startChunk.getCenterX();
        int dz = pos.getZ() - startChunk.getCenterZ();
        return IslaPensteinPiece.getIslandShapeFactor(dx, dz) <= 0.04D;
    }

    /** Procesa el evento o acción solicitada. */
    public static boolean isPosOnIsland(ServerWorldAccess worldAccess, BlockPos pos) {
        ServerWorld serverWorld = worldAccess.toServerWorld();
        if (serverWorld.getRegistryKey() != World.OVERWORLD) {
            return false;
        }
        long seed = serverWorld.getSeed();
        int chunkX = pos.getX() >> 4;
        int chunkZ = pos.getZ() >> 4;

        ChunkPos startChunk = findIslandStartChunk(seed, chunkX, chunkZ);
        if (startChunk == null) {
            return false;
        }

        int dx = pos.getX() - startChunk.getCenterX();
        int dz = pos.getZ() - startChunk.getCenterZ();
        if (Math.abs(dx) > IslaPensteinPiece.ISLAND_RADIUS || Math.abs(dz) > IslaPensteinPiece.ISLAND_RADIUS) {
            return false;
        }

        return isValidIslandCenter(
                seed,
                serverWorld.getChunkManager().getChunkGenerator(),
                serverWorld.getChunkManager().getChunkGenerator().getBiomeSource(),
                serverWorld.getChunkManager().getNoiseConfig(),
                serverWorld,
                startChunk
        );
    }

    @Override
    protected Optional<StructurePosition> getStructurePosition(Context context) {
        ChunkPos chunkPos = context.chunkPos();
        if (!isValidIslandCenter(
                context.seed(),
                context.chunkGenerator(),
                context.biomeSource(),
                context.noiseConfig(),
                context.world(),
                chunkPos
        )) {
            return Optional.empty();
        }

        int centerX = chunkPos.getCenterX();
        int centerZ = chunkPos.getCenterZ();
        BlockPos pos = new BlockPos(centerX, IslaPensteinPiece.SEA_LEVEL, centerZ);
        return Optional.of(new StructurePosition(pos, collector -> {
            collector.addPiece(new IslaPensteinPiece(centerX, centerZ));
        }));
    }

    @Override
    public StructureType<?> getType() {
        return ModStructures.ISLA_PENSTEIN_TYPE;
    }
}
