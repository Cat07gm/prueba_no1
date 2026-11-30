package pruebano1.modid.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.gen.chunk.placement.SpreadType;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sexta Gran Dungeon del mod: "Zona Anti · Anti Lon Terry" en las Islas Exteriores del End.
 * - Explanada gigante flotante (57×57 de ladrillos de piedra del End) rodeada por ~80 cubos gigantes
 *   de arte moderno de colores vibrantes y claros del End (uno distinto a la explanada por cubo).
 * - Conectada desde la isla exterior del End más cercana mediante un gran puente hacia el Cubo de Entrada,
 *   seguido por un parkour escénico de cubos flotantes hasta la explanada central.
 */
public class AntiLonTerryDungeonStructure extends Structure {

    public static final MapCodec<AntiLonTerryDungeonStructure> CODEC = createCodec(AntiLonTerryDungeonStructure::new);

    // Misma configuración que worldgen/structure_set/anti_lon_terry_dungeon.json
    public static final RandomSpreadStructurePlacement PLACEMENT = new RandomSpreadStructurePlacement(
            220,
            90,
            SpreadType.LINEAR,
            847291635
    );

    /** Radio de chunks (15 chunks = ±240 bloques -> 31×31 chunks = 496×496 bloques). */
    public static final int CHUNK_RADIUS = 15;
    public static final int DEFAULT_BASE_Y = 64;

    private static final Object ANCHOR_LOCK = new Object();
    private static final Map<Long, AntiArenaAnchor> SEED_ANCHOR_CACHE = new ConcurrentHashMap<>();

    public record AntiArenaAnchor(
            int startChunkX,
            int baseY,
            int startChunkZ,
            int islandX,
            int islandY,
            int islandZ,
            boolean artificialIsland
    ) {
        public int centerX() {
            return (startChunkX << 4) + 8;
        }

        public int centerZ() {
            return (startChunkZ << 4) + 8;
        }

        public double bridgeDirX() {
            double dx = islandX - centerX();
            double dz = islandZ - centerZ();
            double len = Math.hypot(dx, dz);
            return len > 1.0E-4D ? (dx / len) : 0.0D;
        }

        public double bridgeDirZ() {
            double dx = islandX - centerX();
            double dz = islandZ - centerZ();
            double len = Math.hypot(dx, dz);
            return len > 1.0E-4D ? (dz / len) : 1.0D;
        }

        public BlockPos bridgeWaystonePos() {
            double dirX = bridgeDirX();
            double dirZ = bridgeDirZ();
            int px = (int) Math.round(islandX - dirX * 4.0D + dirZ * 4.0D);
            int pz = (int) Math.round(islandZ - dirZ * 4.0D - dirX * 4.0D);
            return new BlockPos(px, islandY + 1, pz);
        }

        public BlockPos islandArrivalTpPos() {
            double dirX = bridgeDirX();
            double dirZ = bridgeDirZ();
            int px = (int) Math.round(islandX + dirX * 2.0D);
            int pz = (int) Math.round(islandZ + dirZ * 2.0D);
            return new BlockPos(px, islandY + 1, pz);
        }

        public BlockPos bossSpawnPos() {
            return new BlockPos(centerX(), baseY + 1, centerZ());
        }

        public BlockPos parkourEndTpPos() {
            return AntiLonTerryDungeonPiece.getParkourFinalJumpPos(this);
        }
    }

    private record SiteCandidate(
            ChunkPos chunk,
            int islandX,
            int islandY,
            int islandZ,
            int score
    ) {
    }

    public AntiLonTerryDungeonStructure(Config config) {
        super(config);
    }

    public static boolean isValidPlacementStartChunk(long seed, int chunkX, int chunkZ) {
        ChunkPos expected = PLACEMENT.getStartChunk(seed, chunkX, chunkZ);
        return expected.x == chunkX && expected.z == chunkZ;
    }

    public static void clearCaches() {
        SEED_ANCHOR_CACHE.clear();
        AntiLonTerryDungeonWorldState.clearCache();
        AntiLonTerryDungeonPiece.clearLayoutCache();
    }

    public static void onEndWorldLoaded(ServerWorld world) {
        if (world == null || world.getRegistryKey() != World.END) {
            return;
        }
        getOrResolveUniqueAnchor(world);
    }

    @Nullable
    public static AntiArenaAnchor getOrResolveUniqueAnchor(ServerWorld anyWorld) {
        if (anyWorld == null || anyWorld.getServer() == null) {
            return null;
        }
        ServerWorld endWorld = anyWorld.getServer().getWorld(World.END);
        if (endWorld == null) {
            return null;
        }
        return resolveUniqueAnchor(
                endWorld.getSeed(),
                endWorld,
                endWorld.getChunkManager().getChunkGenerator(),
                endWorld.getChunkManager().getChunkGenerator().getBiomeSource(),
                endWorld.getChunkManager().getNoiseConfig(),
                endWorld
        );
    }

    public static AntiArenaAnchor resolveUniqueAnchor(
            long seed,
            @Nullable ServerWorld endWorld,
            ChunkGenerator chunkGenerator,
            BiomeSource biomeSource,
            NoiseConfig noiseConfig,
            HeightLimitView heightLimit
    ) {
        AntiArenaAnchor cached = SEED_ANCHOR_CACHE.get(seed);
        if (cached != null) {
            return cached;
        }

        synchronized (ANCHOR_LOCK) {
            cached = SEED_ANCHOR_CACHE.get(seed);
            if (cached != null) {
                return cached;
            }

            if (endWorld != null) {
                AntiLonTerryDungeonWorldState state = AntiLonTerryDungeonWorldState.get(endWorld);
                if (state.isInitialized() && isValidPlacementStartChunk(seed, state.getStartChunkX(), state.getStartChunkZ())) {
                    AntiArenaAnchor fromState = new AntiArenaAnchor(
                            state.getStartChunkX(),
                            state.getBaseY(),
                            state.getStartChunkZ(),
                            state.getIslandX(),
                            state.getIslandY(),
                            state.getIslandZ(),
                            state.needsArtificialIsland()
                    );
                    SEED_ANCHOR_CACHE.put(seed, fromState);
                    return fromState;
                }
            }

            SiteCandidate best = null;
            // Buscar en las Islas Exteriores del End (radio 1,450..3,600 bloques): cuenca de vacío junto a una isla sólida
            for (int ring = 1; ring <= 4 && best == null; ring++) {
                SiteCandidate ringBest = null;
                for (int rx = -ring; rx <= ring; rx++) {
                    for (int rz = -ring; rz <= ring; rz++) {
                        if (Math.abs(rx) != ring && Math.abs(rz) != ring) {
                            continue;
                        }
                        ChunkPos candidate = PLACEMENT.getStartChunk(seed, rx * 220, rz * 220);
                        int cx = candidate.getCenterX();
                        int cz = candidate.getCenterZ();
                        long distSq = (long) cx * cx + (long) cz * cz;
                        if (distSq < 1450L * 1450L || distSq > 4200L * 4200L) {
                            continue;
                        }

                        int centerVoidSolidCount = countSolidSamplesInArenaCore(chunkGenerator, noiseConfig, heightLimit, cx, cz);
                        if (centerVoidSolidCount > 3) {
                            continue;
                        }

                        SiteCandidate eval = findAdjacentEndIsland(candidate, centerVoidSolidCount, chunkGenerator, noiseConfig, heightLimit);
                        if (eval != null && (ringBest == null || eval.score() < ringBest.score())) {
                            ringBest = eval;
                        }
                    }
                }
                if (ringBest != null) {
                    best = ringBest;
                }
            }

            AntiArenaAnchor resolved;
            if (best != null) {
                resolved = new AntiArenaAnchor(
                        best.chunk().x,
                        DEFAULT_BASE_Y,
                        best.chunk().z,
                        best.islandX(),
                        best.islandY(),
                        best.islandZ(),
                        false
                );
            } else {
                // Respaldo determinista sobre el anillo exterior del End con isla de piedra del End generada para el puente
                ChunkPos fb = PLACEMENT.getStartChunk(seed, 220, 220);
                if ((long) fb.getCenterX() * fb.getCenterX() + (long) fb.getCenterZ() * fb.getCenterZ() < 1450L * 1450L) {
                    fb = PLACEMENT.getStartChunk(seed, 440, 220);
                }
                int cx = fb.getCenterX();
                int cz = fb.getCenterZ();
                int ix = cx;
                int iz = cz + 158;
                int iy = 58;
                resolved = new AntiArenaAnchor(fb.x, DEFAULT_BASE_Y, fb.z, ix, iy, iz, true);
            }

            SEED_ANCHOR_CACHE.put(seed, resolved);

            if (endWorld != null && endWorld.getServer() != null) {
                final AntiArenaAnchor finalAnchor = resolved;
                if (!endWorld.getServer().isOnThread()) {
                    endWorld.getServer().execute(() -> AntiLonTerryDungeonWorldState.get(endWorld).setAnchor(
                            finalAnchor.startChunkX(),
                            finalAnchor.baseY(),
                            finalAnchor.startChunkZ(),
                            finalAnchor.islandX(),
                            finalAnchor.islandY(),
                            finalAnchor.islandZ(),
                            finalAnchor.artificialIsland()
                    ));
                } else {
                    AntiLonTerryDungeonWorldState.get(endWorld).setAnchor(
                            resolved.startChunkX(),
                            resolved.baseY(),
                            resolved.startChunkZ(),
                            resolved.islandX(),
                            resolved.islandY(),
                            resolved.islandZ(),
                            resolved.artificialIsland()
                    );
                }
            }
            return resolved;
        }
    }

    private static int countSolidSamplesInArenaCore(
            ChunkGenerator chunkGenerator,
            NoiseConfig noiseConfig,
            HeightLimitView heightLimit,
            int cx,
            int cz
    ) {
        int solid = 0;
        for (int ox = -48; ox <= 48; ox += 24) {
            for (int oz = -48; oz <= 48; oz += 24) {
                int h = chunkGenerator.getHeightInGround(
                        cx + ox,
                        cz + oz,
                        Heightmap.Type.WORLD_SURFACE_WG,
                        heightLimit,
                        noiseConfig
                );
                if (h >= 12) {
                    solid++;
                }
            }
        }
        return solid;
    }

    @Nullable
    private static SiteCandidate findAdjacentEndIsland(
            ChunkPos candidate,
            int centerVoidSolidCount,
            ChunkGenerator chunkGenerator,
            NoiseConfig noiseConfig,
            HeightLimitView heightLimit
    ) {
        int cx = candidate.getCenterX();
        int cz = candidate.getCenterZ();
        SiteCandidate best = null;

        for (int dir = 0; dir < 8; dir++) {
            double angle = dir * (Math.PI / 4.0D);
            double ux = Math.cos(angle);
            double uz = Math.sin(angle);
            for (int dist = 136; dist <= 198; dist += 14) {
                int sx = (int) Math.round(cx + ux * dist);
                int sz = (int) Math.round(cz + uz * dist);
                int h = chunkGenerator.getHeightInGround(sx, sz, Heightmap.Type.WORLD_SURFACE_WG, heightLimit, noiseConfig);
                if (h < 42 || h > 82) {
                    continue;
                }
                // Verificar que la isla tiene al menos 5 de 9 puntos sólidos alrededor del cabezal del puente
                int support = 0;
                int sumY = 0;
                for (int ox = -8; ox <= 8; ox += 8) {
                    for (int oz = -8; oz <= 8; oz += 8) {
                        int nh = chunkGenerator.getHeightInGround(sx + ox, sz + oz, Heightmap.Type.WORLD_SURFACE_WG, heightLimit, noiseConfig);
                        if (nh >= 42 && nh <= 84) {
                            support++;
                            sumY += nh;
                        }
                    }
                }
                if (support < 5) {
                    continue;
                }
                int avgY = Math.round(sumY / (float) support);
                int score = centerVoidSolidCount * 40 + Math.abs(dist - 162) + Math.abs(avgY - DEFAULT_BASE_Y) * 2 - support * 5;
                if (best == null || score < best.score()) {
                    best = new SiteCandidate(candidate, sx, avgY, sz, score);
                }
            }
        }
        return best;
    }

    public static boolean isPosInDungeonBounds(ServerWorldAccess worldAccess, BlockPos pos) {
        ServerWorld sw = worldAccess.toServerWorld();
        if (sw.getRegistryKey() != World.END) {
            return false;
        }
        AntiArenaAnchor anchor = getOrResolveUniqueAnchor(sw);
        if (anchor == null) {
            return false;
        }
        return pos.getY() >= 0 && pos.getY() <= 145
                && Math.abs(pos.getX() - anchor.centerX()) <= 235
                && Math.abs(pos.getZ() - anchor.centerZ()) <= 235;
    }

    public static boolean isPosOnEsplanade(AntiArenaAnchor anchor, double x, double y, double z) {
        int minX = anchor.centerX() - AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN;
        int maxX = anchor.centerX() + AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN + 1;
        int minZ = anchor.centerZ() - AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN;
        int maxZ = anchor.centerZ() + AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN + 1;
        return x >= minX + 0.15D && x <= maxX - 0.15D
                && z >= minZ + 0.15D && z <= maxZ - 0.15D
                && y >= anchor.baseY() + 0.5D
                && y <= anchor.baseY() + AntiLonTerryDungeonPiece.BARRIER_HEIGHT + 0.5D;
    }

    @Override
    protected Optional<StructurePosition> getStructurePosition(Context context) {
        ChunkPos chunkPos = context.chunkPos();
        AntiArenaAnchor anchor = resolveUniqueAnchor(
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
            collector.addPiece(new AntiLonTerryDungeonPiece(anchor));
        }));
    }

    @Override
    public StructureType<?> getType() {
        return ModStructures.ANTI_LON_TERRY_DUNGEON_TYPE;
    }
}
