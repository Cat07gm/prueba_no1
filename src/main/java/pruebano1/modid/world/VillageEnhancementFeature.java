package pruebano1.modid.world;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.SlabType;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.pool.SinglePoolElement;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.util.math.MathHelper;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.block.VillageLightPoleTopBlock;
import pruebano1.modid.block.VillagePoleTopBlockEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Mejoras urbanísticas, kiosco cívico y mobiliario para las Aldeas Israelitas. */
public class VillageEnhancementFeature extends Feature<DefaultFeatureConfig> {

    private static final int MAX_CACHED_PLANS = 256;
    private static final double MAX_OXXO_ROAD_DIST_SQ = 148.0D * 148.0D;
    private static final ConcurrentHashMap<VillageKey, VillagePlan> PLAN_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<VillageKey, OxxoRoadPlan> OXXO_ROAD_CACHE = new ConcurrentHashMap<>();

    public VillageEnhancementFeature(Codec<DefaultFeatureConfig> configCodec) {
        super(configCodec);
    }

    public static void clearServerCaches() {
        PLAN_CACHE.clear();
        OXXO_ROAD_CACHE.clear();
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        ChunkPos chunkPos = new ChunkPos(context.getOrigin());
        Chunk chunk = world.getChunk(chunkPos.x, chunkPos.z);
        ServerWorld serverWorld = world.toServerWorld();
        if (serverWorld.getRegistryKey() == World.OVERWORLD) {
            DrafteaCasinoManager.CasinoAnchor casinoAnchor = DrafteaCasinoManager.resolveAnchorForGeneration(
                    serverWorld,
                    context.getGenerator(),
                    context.getGenerator().getBiomeSource(),
                    serverWorld.getChunkManager().getNoiseConfig(),
                    world
            );
            if (Math.abs(chunkPos.x - casinoAnchor.startChunkX()) <= DrafteaCasinoManager.CHUNK_RADIUS + 1
                    && Math.abs(chunkPos.z - casinoAnchor.startChunkZ()) <= DrafteaCasinoManager.CHUNK_RADIUS + 1) {
                return false;
            }
            if (!LobbyTowerManager.isDisabled(serverWorld.getServer())) {
                LobbyTowerManager.LobbyAnchor lobbyAnchor = LobbyTowerManager.resolveAnchorForGeneration(
                        serverWorld,
                        context.getGenerator(),
                        serverWorld.getChunkManager().getNoiseConfig(),
                        world
                );
                if (Math.abs(chunkPos.x - lobbyAnchor.chunkX()) <= 3
                        && Math.abs(chunkPos.z - lobbyAnchor.chunkZ()) <= 3) {
                    return false;
                }
            }
        }

        Registry<Structure> structureRegistry = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE);
        boolean modified = false;
        long seed = world.getSeed();

        // Limpiar árboles/hojas que VEGETAL_DECORATION pudiera haber colocado sobre OXXO o Taquería
        if (cleanupNearbyModernEstablishments(world, chunkPos)) {
            modified = true;
        }
        // Conectar caminos de aldeas cercanas con tiendas OXXO
        if (connectNearbyOxxoRoads(world, seed, chunkPos, structureRegistry)) {
            modified = true;
        }

        Map<Structure, LongSet> refs = chunk.getStructureReferences();
        if (refs == null || refs.isEmpty()) {
            return modified;
        }

        for (Map.Entry<Structure, LongSet> entry : refs.entrySet()) {
            RegistryEntry<Structure> regEntry = structureRegistry.getEntry(entry.getKey());
            if (!regEntry.isIn(StructureTags.VILLAGE)) {
                continue;
            }
            LongSet startChunks = entry.getValue();
            if (startChunks == null || startChunks.isEmpty()) {
                continue;
            }
            LongIterator it = startChunks.iterator();
            while (it.hasNext()) {
                long startChunkPacked = it.nextLong();
                VillagePlan plan = getOrBuildPlan(world, seed, entry.getKey(), startChunkPacked);
                if (plan == VillagePlan.EMPTY) {
                    continue;
                }
                if (applyPlanToChunk(world, chunkPos, plan)) {
                    modified = true;
                }
            }
        }
        return modified;
    }

    private static boolean cleanupNearbyModernEstablishments(StructureWorldAccess world, ChunkPos chunkPos) {
        BlockBox chunkBox = new BlockBox(
                chunkPos.getStartX(), world.getBottomY(), chunkPos.getStartZ(),
                chunkPos.getEndX(), world.getTopYInclusive(), chunkPos.getEndZ()
        );
        boolean modified = false;
        for (int cx = chunkPos.x - 2; cx <= chunkPos.x + 2; cx++) {
            for (int cz = chunkPos.z - 2; cz <= chunkPos.z + 2; cz++) {
                Chunk sc = world.getChunk(cx, cz, ChunkStatus.STRUCTURE_STARTS, false);
                if (sc == null) {
                    continue;
                }
                Map<Structure, StructureStart> starts = sc.getStructureStarts();
                if (starts.isEmpty()) {
                    continue;
                }
                for (StructureStart start : starts.values()) {
                    if (start == null || !start.hasChildren()) {
                        continue;
                    }
                    for (StructurePiece piece : start.getChildren()) {
                        if (piece instanceof ModernEstablishmentPiece me) {
                            ModernEstablishmentPiece.clearOverhangingTreesAbovePiece(world, chunkBox, me);
                            modified = true;
                        }
                    }
                }
            }
        }
        return modified;
    }

    private static boolean connectNearbyOxxoRoads(
            StructureWorldAccess world,
            long seed,
            ChunkPos chunkPos,
            Registry<Structure> structureRegistry
    ) {
        List<ModernEstablishmentPiece> oxxos = null;
        List<StructureStart> villages = null;

        for (int cx = chunkPos.x - 7; cx <= chunkPos.x + 7; cx++) {
            for (int cz = chunkPos.z - 7; cz <= chunkPos.z + 7; cz++) {
                Chunk sc = world.getChunk(cx, cz, ChunkStatus.STRUCTURE_STARTS, false);
                if (sc == null) {
                    continue;
                }
                Map<Structure, StructureStart> starts = sc.getStructureStarts();
                if (starts.isEmpty()) {
                    continue;
                }
                for (Map.Entry<Structure, StructureStart> e : starts.entrySet()) {
                    StructureStart start = e.getValue();
                    if (start == null || !start.hasChildren()) {
                        continue;
                    }
                    for (StructurePiece piece : start.getChildren()) {
                        if (piece instanceof ModernEstablishmentPiece me && me.getVariant() == 0) {
                            if (oxxos == null) {
                                oxxos = new ArrayList<>(2);
                            }
                            oxxos.add(me);
                            break;
                        }
                    }
                    if (structureRegistry.getEntry(e.getKey()).isIn(StructureTags.VILLAGE)) {
                        if (villages == null) {
                            villages = new ArrayList<>(2);
                        }
                        villages.add(start);
                    }
                }
            }
        }

        if (oxxos == null || villages == null) {
            return false;
        }

        boolean modified = false;
        for (ModernEstablishmentPiece oxxo : oxxos) {
            long oxxoPacked = ChunkPos.toLong(oxxo.getCenterX() >> 4, oxxo.getCenterZ() >> 4);
            VillageKey cacheKey = new VillageKey(seed, oxxoPacked);
            OxxoRoadPlan road = OXXO_ROAD_CACHE.get(cacheKey);
            if (road == null) {
                road = buildOxxoRoadPlan(oxxo, villages);
                if (OXXO_ROAD_CACHE.size() >= MAX_CACHED_PLANS) {
                    OXXO_ROAD_CACHE.entrySet().removeIf(ignored -> OXXO_ROAD_CACHE.size() > MAX_CACHED_PLANS / 2);
                }
                OXXO_ROAD_CACHE.putIfAbsent(cacheKey, road);
            }
            if (road != OxxoRoadPlan.EMPTY && applyOxxoRoadToChunk(world, chunkPos, road)) {
                modified = true;
            }
        }
        return modified;
    }

    private static OxxoRoadPlan buildOxxoRoadPlan(ModernEstablishmentPiece oxxo, List<StructureStart> villages) {
        int startX = oxxo.getCenterX();
        int startY = oxxo.getBaseY();
        int startZ = oxxo.getRoadEntryZ();

        int bestTargetX = 0;
        int bestTargetY = startY;
        int bestTargetZ = 0;
        double bestDistSq = Double.MAX_VALUE;
        List<BlockBox> avoidedBuildings = new ArrayList<>();

        for (StructureStart village : villages) {
            for (StructurePiece piece : village.getChildren()) {
                BlockBox box = piece.getBoundingBox();
                if (piece instanceof PoolStructurePiece poolPiece
                        && poolPiece.getPoolElement() instanceof SinglePoolElement single) {
                    Identifier id = getElementId(single);
                    String path = id != null ? id.getPath() : "";
                    if (path.contains("/streets/") || path.contains("/terminators/") || path.contains("/town_centers/")) {
                        int cx = MathHelper.clamp(startX, box.getMinX(), box.getMaxX());
                        int cz = MathHelper.clamp(startZ, box.getMinZ(), box.getMaxZ());
                        double dSq = (double) (cx - startX) * (cx - startX) + (double) (cz - startZ) * (cz - startZ);
                        if (dSq < bestDistSq) {
                            bestDistSq = dSq;
                            bestTargetX = cx;
                            bestTargetY = box.getMinY();
                            bestTargetZ = cz;
                        }
                    } else if (!path.contains("/villagers/") && !path.contains("/animals/") && !path.contains("/trees/")) {
                        avoidedBuildings.add(box);
                    }
                }
            }
        }

        if (bestDistSq > MAX_OXXO_ROAD_DIST_SQ) {
            return OxxoRoadPlan.EMPTY;
        }

        int lotMinX = oxxo.getCenterX() - 15;
        int lotMaxX = oxxo.getCenterX() + 15;
        int lotMinZ = oxxo.getCenterZ() - 13;
        int lotMaxZ = oxxo.getCenterZ() + 17;

        int exitZ = startZ + 4;
        int midX = (startX + bestTargetX) >> 1;
        int midZ = (exitZ + bestTargetZ) >> 1;
        if (midX >= lotMinX - 2 && midX <= lotMaxX + 2 && midZ >= lotMinZ - 2 && midZ <= lotMaxZ + 2) {
            midZ = lotMaxZ + 5;
        }

        int minX = Math.min(startX, bestTargetX) - 4;
        int maxX = Math.max(startX, bestTargetX) + 4;
        int minZ = Math.min(startZ, bestTargetZ) - 4;
        int maxZ = Math.max(startZ, bestTargetZ) + 4;
        return new OxxoRoadPlan(
                startX, startY, startZ,
                midX, (startY + bestTargetY) >> 1, midZ,
                bestTargetX, bestTargetY, bestTargetZ,
                lotMinX, lotMaxX, lotMinZ, lotMaxZ,
                minX, maxX, minZ, maxZ,
                avoidedBuildings.toArray(new BlockBox[0])
        );
    }

    private static boolean applyOxxoRoadToChunk(StructureWorldAccess world, ChunkPos chunkPos, OxxoRoadPlan road) {
        int chunkMinX = chunkPos.getStartX();
        int chunkMaxX = chunkPos.getEndX();
        int chunkMinZ = chunkPos.getStartZ();
        int chunkMaxZ = chunkPos.getEndZ();
        if (chunkMaxX < road.minX || chunkMinX > road.maxX || chunkMaxZ < road.minZ || chunkMinZ > road.maxZ) {
            return false;
        }

        boolean modified = false;
        BlockPos.Mutable pos = new BlockPos.Mutable();
        BlockPos.Mutable clearPos = new BlockPos.Mutable();
        double maxDistSq = 1.85D * 1.85D;

        for (int x = chunkMinX; x <= chunkMaxX; x++) {
            for (int z = chunkMinZ; z <= chunkMaxZ; z++) {
                if (x >= road.lotMinX && x <= road.lotMaxX && z >= road.lotMinZ && z <= road.lotMaxZ) {
                    continue;
                }
                if (isInsideAnyBox(x, z, List.of(road.avoidedBuildings), 1)) {
                    continue;
                }
                double d1 = distToSegmentSq(x, z, road.x0, road.z0, road.x1, road.z1);
                double d2 = distToSegmentSq(x, z, road.x1, road.z1, road.x2, road.z2);
                double minDist = Math.min(d1, d2);
                if (minDist > maxDistSq) {
                    continue;
                }

                int totalLen = Math.max(1, Math.abs(road.x2 - road.x0) + Math.abs(road.z2 - road.z0));
                float t = MathHelper.clamp((float) (Math.abs(x - road.x0) + Math.abs(z - road.z0)) / (float) totalLen, 0.0F, 1.0F);
                int hintY = Math.round(MathHelper.lerp(t, road.y0, road.y2));

                int surfaceY = findSurfaceY(world, x, z, hintY);
                if (surfaceY == Integer.MIN_VALUE) {
                    int hm = world.getTopY(Heightmap.Type.WORLD_SURFACE_WG, x, z) - 1;
                    pos.set(x, hm, z);
                    BlockState topFluid = world.getBlockState(pos);
                    if (!topFluid.getFluidState().isEmpty() && hm >= world.getBottomY() + 1) {
                        world.setBlockState(pos, Blocks.SPRUCE_PLANKS.getDefaultState(), Block.NOTIFY_LISTENERS);
                        for (int h = 1; h <= 3; h++) {
                            clearPos.set(x, hm + h, z);
                            BlockState ab = world.getBlockState(clearPos);
                            if (canReplaceAt(ab) || ab.isIn(BlockTags.LEAVES) || ab.isIn(BlockTags.LOGS)) {
                                world.setBlockState(clearPos, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                            }
                        }
                        modified = true;
                    }
                    continue;
                }

                pos.set(x, surfaceY, z);
                BlockState cur = world.getBlockState(pos);
                if (cur.hasBlockEntity() || cur.isOf(Blocks.FARMLAND) || cur.isIn(BlockTags.DOORS) || cur.isIn(BlockTags.BEDS)) {
                    continue;
                }
                if (!isPavedRoadBlock(cur)) {
                    BlockState roadBlock;
                    if (cur.isOf(Blocks.SAND) || cur.isOf(Blocks.RED_SAND) || cur.isOf(Blocks.SANDSTONE)) {
                        roadBlock = Blocks.SMOOTH_SANDSTONE.getDefaultState();
                    } else {
                        int hash = Math.floorMod((x * 73428767) ^ (z * 912931), 20);
                        roadBlock = hash < 11
                                ? Blocks.ANDESITE.getDefaultState()
                                : (hash < 17 ? Blocks.COBBLESTONE.getDefaultState() : Blocks.STONE_BRICKS.getDefaultState());
                    }
                    world.setBlockState(pos, roadBlock, Block.NOTIFY_LISTENERS);
                    modified = true;
                }
                for (int h = 1; h <= 3; h++) {
                    clearPos.set(x, surfaceY + h, z);
                    BlockState ab = world.getBlockState(clearPos);
                    if (!ab.isAir() && (isGroundClutter(ab) || ab.isIn(BlockTags.LEAVES) || ab.isIn(BlockTags.LOGS))) {
                        world.setBlockState(clearPos, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                    }
                }
            }
        }
        return modified;
    }

    private static double distToSegmentSq(double px, double pz, double ax, double az, double bx, double bz) {
        double abx = bx - ax;
        double abz = bz - az;
        double lenSq = abx * abx + abz * abz;
        if (lenSq < 1.0E-4D) {
            return (px - ax) * (px - ax) + (pz - az) * (pz - az);
        }
        double t = MathHelper.clamp(((px - ax) * abx + (pz - az) * abz) / lenSq, 0.0D, 1.0D);
        double cx = ax + t * abx;
        double cz = az + t * abz;
        return (px - cx) * (px - cx) + (pz - cz) * (pz - cz);
    }

    private static VillagePlan getOrBuildPlan(StructureWorldAccess world, long seed, Structure structure, long startChunkPacked) {
        VillageKey key = new VillageKey(seed, startChunkPacked);
        VillagePlan cached = PLAN_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        if (PLAN_CACHE.size() > MAX_CACHED_PLANS) {
            PLAN_CACHE.entrySet().removeIf(ignored -> PLAN_CACHE.size() > MAX_CACHED_PLANS / 2);
        }
        ChunkPos startChunkPos = new ChunkPos(startChunkPacked);
        Chunk startChunk = world.getChunk(startChunkPos.x, startChunkPos.z, ChunkStatus.STRUCTURE_STARTS, false);
        if (startChunk == null) {
            return VillagePlan.EMPTY;
        }
        StructureStart start = startChunk.getStructureStart(structure);
        if (start == null || !start.hasChildren()) {
            PLAN_CACHE.putIfAbsent(key, VillagePlan.EMPTY);
            return VillagePlan.EMPTY;
        }
        VillagePlan built = buildPlanFromStart(start);
        PLAN_CACHE.putIfAbsent(key, built);
        return built;
    }

    private static VillagePlan buildPlanFromStart(StructureStart start) {
        List<BlockBox> streetBoxes = new ArrayList<>();
        List<BlockBox> buildingBoxes = new ArrayList<>();
        List<BlockBox> houseBoxes = new ArrayList<>();
        BlockBox townCenterBox = null;

        for (StructurePiece piece : start.getChildren()) {
            BlockBox box = piece.getBoundingBox();
            if (!(piece instanceof PoolStructurePiece poolPiece)) {
                buildingBoxes.add(box);
                houseBoxes.add(box);
                continue;
            }
            if (!(poolPiece.getPoolElement() instanceof SinglePoolElement single)) {
                buildingBoxes.add(box);
                houseBoxes.add(box);
                continue;
            }
            Identifier id = getElementId(single);
            if (id == null) {
                buildingBoxes.add(box);
                houseBoxes.add(box);
                continue;
            }
            String path = id.getPath();
            if (path.contains("/zombie/")) {
                return VillagePlan.EMPTY;
            }
            if (path.contains("/streets/") || path.contains("/terminators/")) {
                streetBoxes.add(box);
            } else if (path.contains("/town_centers/")) {
                if (townCenterBox == null) {
                    townCenterBox = box;
                }
                buildingBoxes.add(box);
            } else if (!path.contains("/villagers/") && !path.contains("/animals/") && !path.contains("/trees/")) {
                buildingBoxes.add(box);
                houseBoxes.add(box);
            }
        }

        if (streetBoxes.isEmpty()) {
            return VillagePlan.EMPTY;
        }

        BlockBox effectiveTownCenter = townCenterBox != null ? townCenterBox : streetBoxes.get(0);

        List<PoleNode> poles = new ArrayList<>();
        for (int sIdx = 0; sIdx < streetBoxes.size() && poles.size() < 34; sIdx++) {
            BlockBox sb = streetBoxes.get(sIdx);
            int sizeX = sb.getBlockCountX();
            int sizeZ = sb.getBlockCountZ();
            int hintY = sb.getMinY();

            if (sizeX >= sizeZ) {
                int zTop = sb.getMinZ() - 1;
                int zBot = sb.getMaxZ() + 1;
                for (int x = sb.getMinX() + 1; x <= sb.getMaxX() - 1 && poles.size() < 34; x += 11) {
                    if (!tryAddPole(poles, x, hintY, zTop, Direction.SOUTH, streetBoxes, buildingBoxes)) {
                        tryAddPole(poles, x, hintY, zBot, Direction.NORTH, streetBoxes, buildingBoxes);
                    }
                }
            } else {
                int xLeft = sb.getMinX() - 1;
                int xRight = sb.getMaxX() + 1;
                for (int z = sb.getMinZ() + 1; z <= sb.getMaxZ() - 1 && poles.size() < 34; z += 11) {
                    if (!tryAddPole(poles, xLeft, hintY, z, Direction.EAST, streetBoxes, buildingBoxes)) {
                        tryAddPole(poles, xRight, hintY, z, Direction.WEST, streetBoxes, buildingBoxes);
                    }
                }
            }
        }

        connectPoles(poles, streetBoxes, houseBoxes, townCenterBox);

        int tableX = (effectiveTownCenter.getMinX() + effectiveTownCenter.getMaxX()) >> 1;
        int tableZ = effectiveTownCenter.getMinZ() + 2;
        int tableHintY = effectiveTownCenter.getMinY();
        if (isInsideAnyBox(tableX, tableZ, houseBoxes, 0)) {
            tableX = effectiveTownCenter.getMaxX() - 2;
            tableZ = effectiveTownCenter.getMaxZ() - 2;
        }

        List<DecorNode> decorNodes = buildDecorNodes(streetBoxes, buildingBoxes, poles, tableX, tableZ);

        return new VillagePlan(
                streetBoxes.toArray(new BlockBox[0]),
                buildingBoxes.toArray(new BlockBox[0]),
                poles.toArray(new PoleNode[0]),
                decorNodes.toArray(new DecorNode[0]),
                tableX,
                tableHintY,
                tableZ
        );
    }

    private static List<DecorNode> buildDecorNodes(
            List<BlockBox> streetBoxes,
            List<BlockBox> buildingBoxes,
            List<PoleNode> poles,
            int tableX,
            int tableZ
    ) {
        List<DecorNode> nodes = new ArrayList<>();
        int marketStalls = 0;

        for (int sIdx = 0; sIdx < streetBoxes.size() && nodes.size() < 18; sIdx++) {
            BlockBox sb = streetBoxes.get(sIdx);
            int sizeX = sb.getBlockCountX();
            int sizeZ = sb.getBlockCountZ();
            int hintY = sb.getMinY();

            if (sizeX >= sizeZ) {
                int zTop = sb.getMinZ() - 1;
                int zBot = sb.getMaxZ() + 1;
                for (int x = sb.getMinX() + 4; x <= sb.getMaxX() - 2 && nodes.size() < 18; x += 9) {
                    int[] res = tryAddDecorCandidate(nodes, x, hintY, zTop, Direction.SOUTH, 1, 0,
                            streetBoxes, buildingBoxes, poles, tableX, tableZ, marketStalls);
                    marketStalls = res[1];
                    if (res[0] == 0) {
                        res = tryAddDecorCandidate(nodes, x, hintY, zBot, Direction.NORTH, 1, 0,
                                streetBoxes, buildingBoxes, poles, tableX, tableZ, marketStalls);
                        marketStalls = res[1];
                    }
                }
            } else {
                int xLeft = sb.getMinX() - 1;
                int xRight = sb.getMaxX() + 1;
                for (int z = sb.getMinZ() + 4; z <= sb.getMaxZ() - 2 && nodes.size() < 18; z += 9) {
                    int[] res = tryAddDecorCandidate(nodes, xLeft, hintY, z, Direction.EAST, 0, 1,
                            streetBoxes, buildingBoxes, poles, tableX, tableZ, marketStalls);
                    marketStalls = res[1];
                    if (res[0] == 0) {
                        res = tryAddDecorCandidate(nodes, xRight, hintY, z, Direction.WEST, 0, 1,
                                streetBoxes, buildingBoxes, poles, tableX, tableZ, marketStalls);
                        marketStalls = res[1];
                    }
                }
            }
        }
        return nodes;
    }

    private static int[] tryAddDecorCandidate(
            List<DecorNode> nodes,
            int cx,
            int hintY,
            int cz,
            Direction facing,
            int tangentDx,
            int tangentDz,
            List<BlockBox> streetBoxes,
            List<BlockBox> buildingBoxes,
            List<PoleNode> poles,
            int tableX,
            int tableZ,
            int marketStalls
    ) {
        if (!isDecorAnchorValid(cx, cz, streetBoxes, buildingBoxes, poles, nodes, tableX, tableZ, 2)) {
            return new int[]{0, marketStalls};
        }

        int hash = Math.abs(cx * 73856093 ^ cz * 19349663);
        int distCenterSq = (cx - tableX) * (cx - tableX) + (cz - tableZ) * (cz - tableZ);

        // Mini Puesto de Mercado 3x1 atómicamente contenido en un mismo chunk cerca del centro
        if (distCenterSq <= 30 * 30 && marketStalls < 3 && (hash % 4 == 0)) {
            int lx = cx - tangentDx;
            int lz = cz - tangentDz;
            int rx = cx + tangentDx;
            int rz = cz + tangentDz;
            if ((lx >> 4) == (cx >> 4) && (lz >> 4) == (cz >> 4)
                    && (rx >> 4) == (cx >> 4) && (rz >> 4) == (cz >> 4)
                    && isCellFreeForDecor(lx, lz, streetBoxes, buildingBoxes, poles, tableX, tableZ)
                    && isCellFreeForDecor(rx, rz, streetBoxes, buildingBoxes, poles, tableX, tableZ)) {
                nodes.add(new DecorNode(cx, hintY, cz, facing, tangentDx, tangentDz, DecorKind.MARKET_STALL, hash));
                return new int[]{1, marketStalls + 1};
            }
        }

        // Banca de Descanso 2x1 en el mismo chunk
        if (hash % 3 == 0) {
            int nx = cx + tangentDx;
            int nz = cz + tangentDz;
            if ((nx >> 4) == (cx >> 4) && (nz >> 4) == (cz >> 4)
                    && isCellFreeForDecor(nx, nz, streetBoxes, buildingBoxes, poles, tableX, tableZ)) {
                nodes.add(new DecorNode(cx, hintY, cz, facing, tangentDx, tangentDz, DecorKind.BENCH, hash));
                return new int[]{1, marketStalls};
            }
        }

        // Estandarte cívico azul y blanco cerca de la plaza o Jardinera Mediterránea
        DecorKind kind = (distCenterSq <= 28 * 28 && (hash % 3 == 1)) ? DecorKind.BANNER_POST : DecorKind.PLANTER;
        nodes.add(new DecorNode(cx, hintY, cz, facing, tangentDx, tangentDz, kind, hash));
        return new int[]{1, marketStalls};
    }

    private static boolean isDecorAnchorValid(
            int cx,
            int cz,
            List<BlockBox> streetBoxes,
            List<BlockBox> buildingBoxes,
            List<PoleNode> poles,
            List<DecorNode> existing,
            int tableX,
            int tableZ,
            int buildingMargin
    ) {
        if (isInsideAnyBox(cx, cz, streetBoxes, 0) || isInsideAnyBox(cx, cz, buildingBoxes, buildingMargin)) {
            return false;
        }
        int tdx = cx - tableX;
        int tdz = cz - tableZ;
        if (tdx * tdx + tdz * tdz < 25) {
            return false;
        }
        for (PoleNode p : poles) {
            int dx = p.x - cx;
            int dz = p.z - cz;
            if (dx * dx + dz * dz < 36) {
                return false;
            }
        }
        for (DecorNode d : existing) {
            int dx = d.x - cx;
            int dz = d.z - cz;
            if (dx * dx + dz * dz < 196) {
                return false;
            }
        }
        return true;
    }

    private static boolean isCellFreeForDecor(
            int x,
            int z,
            List<BlockBox> streetBoxes,
            List<BlockBox> buildingBoxes,
            List<PoleNode> poles,
            int tableX,
            int tableZ
    ) {
        if (isInsideAnyBox(x, z, streetBoxes, 0) || isInsideAnyBox(x, z, buildingBoxes, 1)) {
            return false;
        }
        if ((x - tableX) * (x - tableX) + (z - tableZ) * (z - tableZ) < 16) {
            return false;
        }
        for (PoleNode p : poles) {
            int dx = p.x - x;
            int dz = p.z - z;
            if (dx * dx + dz * dz < 16) {
                return false;
            }
        }
        return true;
    }

    private static @org.jetbrains.annotations.Nullable Identifier getElementId(SinglePoolElement element) {
        return (element instanceof SinglePoolElementIdAccess access) ? access.pruebaNo1$getLocationId() : null;
    }

    private static boolean tryAddPole(List<PoleNode> poles, int px, int hintY, int pz, Direction facing,
                                      List<BlockBox> streetBoxes, List<BlockBox> buildingBoxes) {
        if (isInsideAnyBox(px, pz, streetBoxes, 0)) {
            return false;
        }
        if (isInsideAnyBox(px, pz, buildingBoxes, 1)) {
            return false;
        }
        for (PoleNode existing : poles) {
            int dx = existing.x - px;
            int dz = existing.z - pz;
            if (dx * dx + dz * dz < 81) {
                return false;
            }
        }
        poles.add(new PoleNode(poles.size(), px, hintY, pz, facing));
        return true;
    }

    private static boolean isInsideAnyBox(int x, int z, List<BlockBox> boxes, int expand) {
        for (BlockBox box : boxes) {
            if (x >= box.getMinX() - expand && x <= box.getMaxX() + expand
                    && z >= box.getMinZ() - expand && z <= box.getMaxZ() + expand) {
                return true;
            }
        }
        return false;
    }

    private static void connectPoles(
            List<PoleNode> poles,
            List<BlockBox> streetBoxes,
            List<BlockBox> houseBoxes,
            @org.jetbrains.annotations.Nullable BlockBox townCenterBox
    ) {
        int n = poles.size();
        if (n < 2) {
            return;
        }

        List<CandidateEdge> candidates = new ArrayList<>();

        for (int i = 0; i < n; i++) {
            PoleNode a = poles.get(i);
            for (int j = i + 1; j < n; j++) {
                PoleNode b = poles.get(j);
                int dx = b.x - a.x;
                int dz = b.z - a.z;
                int distSq = dx * dx + dz * dz;
                if (distSq < 64 || distSq > 22 * 22) {
                    continue;
                }
                double dist = Math.sqrt(distSq);
                if (!isClearStreetSpan(a.x, a.z, b.x, b.z, dist, streetBoxes, houseBoxes, townCenterBox)) {
                    continue;
                }
                if (hasCloserIntermediatePole(poles, i, j, distSq)) {
                    continue;
                }
                int minorOffset = Math.min(Math.abs(dx), Math.abs(dz));
                double alignmentFactor = minorOffset <= 2 ? 0.65D : (minorOffset > 5 ? 1.45D : 1.0D);
                candidates.add(new CandidateEdge(i, j, dist * alignmentFactor));
            }
        }

        candidates.sort(Comparator.comparingDouble(CandidateEdge::score));

        int[] parent = new int[n];
        for (int i = 0; i < n; i++) {
            parent[i] = i;
        }
        int[] degree = new int[n];
        List<CandidateEdge> accepted = new ArrayList<>();

        for (CandidateEdge edge : candidates) {
            if (degree[edge.u] >= 3 || degree[edge.v] >= 3) {
                continue;
            }
            int ru = findRoot(parent, edge.u);
            int rv = findRoot(parent, edge.v);
            if (ru == rv) {
                continue;
            }
            if (crossesAnyAccepted(poles, accepted, edge.u, edge.v)) {
                continue;
            }
            parent[ru] = rv;
            degree[edge.u]++;
            degree[edge.v]++;
            accepted.add(edge);
            poles.get(edge.u).outgoing.add(poles.get(edge.v));
        }
    }

    private static boolean isClearStreetSpan(
            int ax, int az, int bx, int bz, double dist,
            List<BlockBox> streetBoxes,
            List<BlockBox> houseBoxes,
            @org.jetbrains.annotations.Nullable BlockBox townCenterBox
    ) {
        int steps = Math.max(4, (int) Math.ceil(dist / 2.0D));
        for (int s = 1; s < steps; s++) {
            double t = (double) s / (double) steps;
            int sx = (int) Math.round(ax + (bx - ax) * t);
            int sz = (int) Math.round(az + (bz - az) * t);
            if (isInsideAnyBox(sx, sz, houseBoxes, 0)) {
                return false;
            }
            boolean nearStreet = isInsideAnyBox(sx, sz, streetBoxes, 4);
            boolean inCenter = townCenterBox != null
                    && sx >= townCenterBox.getMinX() - 4 && sx <= townCenterBox.getMaxX() + 4
                    && sz >= townCenterBox.getMinZ() - 4 && sz <= townCenterBox.getMaxZ() + 4;
            if (!nearStreet && !inCenter) {
                return false;
            }
        }
        return true;
    }

    private static boolean hasCloserIntermediatePole(List<PoleNode> poles, int i, int j, int distSqIJ) {
        PoleNode a = poles.get(i);
        PoleNode b = poles.get(j);
        double threshold = distSqIJ * 1.15D;
        for (int k = 0; k < poles.size(); k++) {
            if (k == i || k == j) {
                continue;
            }
            PoleNode c = poles.get(k);
            int dx1 = c.x - a.x;
            int dz1 = c.z - a.z;
            int dx2 = c.x - b.x;
            int dz2 = c.z - b.z;
            double twoHop = (double) (dx1 * dx1 + dz1 * dz1) + (double) (dx2 * dx2 + dz2 * dz2);
            if (twoHop <= threshold) {
                return true;
            }
        }
        return false;
    }

    private static int findRoot(int[] parent, int idx) {
        while (parent[idx] != idx) {
            parent[idx] = parent[parent[idx]];
            idx = parent[idx];
        }
        return idx;
    }

    private static boolean crossesAnyAccepted(List<PoleNode> poles, List<CandidateEdge> acceptedEdges, int u, int v) {
        PoleNode a = poles.get(u);
        PoleNode b = poles.get(v);
        for (CandidateEdge e : acceptedEdges) {
            if (u == e.u || u == e.v || v == e.u || v == e.v) {
                continue;
            }
            PoleNode c = poles.get(e.u);
            PoleNode d = poles.get(e.v);
            if (segmentsCross2D(a.x, a.z, b.x, b.z, c.x, c.z, d.x, d.z)) {
                return true;
            }
        }
        return false;
    }

    private static boolean segmentsCross2D(int ax, int az, int bx, int bz, int cx, int cz, int dx, int dz) {
        long o1 = cross2D(ax, az, bx, bz, cx, cz);
        long o2 = cross2D(ax, az, bx, bz, dx, dz);
        long o3 = cross2D(cx, cz, dx, dz, ax, az);
        long o4 = cross2D(cx, cz, dx, dz, bx, bz);
        return Long.signum(o1) * Long.signum(o2) < 0 && Long.signum(o3) * Long.signum(o4) < 0;
    }

    private static long cross2D(int ax, int az, int bx, int bz, int cx, int cz) {
        return (long) (bx - ax) * (cz - az) - (long) (bz - az) * (cx - ax);
    }

    private record CandidateEdge(int u, int v, double score) {}

    private static boolean applyPlanToChunk(StructureWorldAccess world, ChunkPos chunkPos, VillagePlan plan) {
        int chunkMinX = chunkPos.getStartX();
        int chunkMaxX = chunkPos.getEndX();
        int chunkMinZ = chunkPos.getStartZ();
        int chunkMaxZ = chunkPos.getEndZ();
        boolean changed = false;

        for (BlockBox streetBox : plan.streetBoxes) {
            if (streetBox.getMaxX() + 1 < chunkMinX || streetBox.getMinX() - 1 > chunkMaxX
                    || streetBox.getMaxZ() + 1 < chunkMinZ || streetBox.getMinZ() - 1 > chunkMaxZ) {
                continue;
            }
            if (enhanceStreetCurbs(world, chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ, streetBox)) {
                changed = true;
            }
        }

        if ((plan.tableX >> 4) == chunkPos.x && (plan.tableZ >> 4) == chunkPos.z) {
            if (placePrimeMinisterKiosk(world, chunkPos, plan)) {
                changed = true;
            }
        }

        for (PoleNode pole : plan.poles) {
            if (pole.x >= chunkMinX && pole.x <= chunkMaxX && pole.z >= chunkMinZ && pole.z <= chunkMaxZ) {
                if (placeLightPole(world, chunkPos, pole)) {
                    changed = true;
                }
            }
        }

        for (DecorNode decor : plan.decorNodes) {
            if ((decor.x >> 4) == chunkPos.x && (decor.z >> 4) == chunkPos.z) {
                if (placeDecorNode(world, decor)) {
                    changed = true;
                }
            }
        }

        return changed;
    }

    private static boolean enhanceStreetCurbs(StructureWorldAccess world,
                                              int chunkMinX, int chunkMaxX,
                                              int chunkMinZ, int chunkMaxZ,
                                              BlockBox streetBox) {
        boolean modified = false;
        int minX = Math.max(chunkMinX, streetBox.getMinX());
        int maxX = Math.min(chunkMaxX, streetBox.getMaxX());
        int minZ = Math.max(chunkMinZ, streetBox.getMinZ());
        int maxZ = Math.min(chunkMaxZ, streetBox.getMaxZ());
        int minY = Math.max(world.getBottomY() + 1, streetBox.getMinY() - 2);
        int maxY = Math.min(world.getTopYInclusive() - 2, streetBox.getMaxY() + 4);

        BlockPos.Mutable pos = new BlockPos.Mutable();
        BlockPos.Mutable neighbor = new BlockPos.Mutable();
        BlockPos.Mutable above = new BlockPos.Mutable();

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int y = maxY; y >= minY; y--) {
                    pos.set(x, y, z);
                    BlockState st = world.getBlockState(pos);
                    if (!isPavedRoadBlock(st)) {
                        continue;
                    }
                    above.set(x, y + 1, z);
                    BlockState aboveSt = world.getBlockState(above);
                    if (isGroundClutter(aboveSt)) {
                        world.setBlockState(above, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                        modified = true;
                    } else if (!aboveSt.isAir()) {
                        break;
                    }

                    for (Direction dir : Direction.Type.HORIZONTAL) {
                        int nx = x + dir.getOffsetX();
                        int nz = z + dir.getOffsetZ();
                        if (nx < chunkMinX || nx > chunkMaxX || nz < chunkMinZ || nz > chunkMaxZ) {
                            continue;
                        }
                        neighbor.set(nx, y, nz);
                        BlockState nState = world.getBlockState(neighbor);
                        if (!isCurbableNaturalSoil(nState)) {
                            continue;
                        }
                        above.set(nx, y + 1, nz);
                        BlockState nAbove = world.getBlockState(above);
                        if (!nAbove.isAir() && !isGroundClutter(nAbove)) {
                            continue;
                        }
                        if (!nAbove.isAir()) {
                            world.setBlockState(above, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                        }
                        world.setBlockState(neighbor, Blocks.STONE_BRICKS.getDefaultState(), Block.NOTIFY_LISTENERS);
                        modified = true;
                    }
                    break;
                }
            }
        }
        return modified;
    }

    private static boolean placePrimeMinisterKiosk(StructureWorldAccess world, ChunkPos chunkPos, VillagePlan plan) {
        int chunkMinX = chunkPos.getStartX() + 1;
        int chunkMaxX = chunkPos.getEndX() - 1;
        int chunkMinZ = chunkPos.getStartZ() + 1;
        int chunkMaxZ = chunkPos.getEndZ() - 1;

        // Intentar primero el Kiosco / Pérgola Cívica completa de 3x3 contenido atómicamente en este chunk
        for (int radius = 0; radius <= 4; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (radius > 0 && Math.abs(dx) != radius && Math.abs(dz) != radius) {
                        continue;
                    }
                    int tx = Math.clamp(plan.tableX + dx, chunkMinX, chunkMaxX);
                    int tz = Math.clamp(plan.tableZ + dz, chunkMinZ, chunkMaxZ);
                    int groundY = findSurfaceY(world, tx, tz, plan.tableHintY);
                    if (groundY == Integer.MIN_VALUE || groundY + 4 >= world.getTopYInclusive()) {
                        continue;
                    }
                    if (!canBuildKioskFootprint(world, tx, groundY, tz, plan)) {
                        continue;
                    }

                    BlockState subSandstone = Blocks.SMOOTH_SANDSTONE.getDefaultState();
                    BlockState quartzSlabBottom = Blocks.SMOOTH_QUARTZ_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM);
                    for (int ox = -1; ox <= 1; ox++) {
                        for (int oz = -1; oz <= 1; oz++) {
                            int px = tx + ox;
                            int pz = tz + oz;
                            BlockPos subPos = new BlockPos(px, groundY - 1, pz);
                            BlockState subState = world.getBlockState(subPos);
                            if (canReplaceAt(subState) || isCurbableNaturalSoil(subState)) {
                                world.setBlockState(subPos, subSandstone, Block.NOTIFY_LISTENERS);
                            }

                            BlockPos basePos = new BlockPos(px, groundY, pz);
                            boolean isCorner = Math.abs(ox) == 1 && Math.abs(oz) == 1;
                            boolean isCenter = (ox == 0 && oz == 0);
                            BlockState floorState = isCenter
                                    ? Blocks.CHISELED_QUARTZ_BLOCK.getDefaultState()
                                    : (isCorner ? Blocks.BLUE_CONCRETE.getDefaultState() : Blocks.SMOOTH_QUARTZ.getDefaultState());
                            world.setBlockState(basePos, floorState, Block.NOTIFY_LISTENERS);

                            for (int h = 1; h <= 2; h++) {
                                world.setBlockState(new BlockPos(px, groundY + h, pz),
                                        isCorner ? Blocks.QUARTZ_PILLAR.getDefaultState() : Blocks.AIR.getDefaultState(),
                                        Block.NOTIFY_LISTENERS);
                            }
                            world.setBlockState(new BlockPos(px, groundY + 3, pz),
                                    isCenter ? Blocks.SEA_LANTERN.getDefaultState() : quartzSlabBottom,
                                    Block.NOTIFY_LISTENERS);
                        }
                    }

                    BlockPos bannerPos = new BlockPos(tx, groundY + 4, tz);
                    if (canReplaceAt(world.getBlockState(bannerPos))) {
                        world.setBlockState(bannerPos, Blocks.BLUE_BANNER.getDefaultState(), Block.NOTIFY_LISTENERS);
                    }
                    world.setBlockState(new BlockPos(tx, groundY + 1, tz),
                            ModBlocks.PRIME_MINISTER_CARTOGRAPHY_TABLE.getDefaultState(), Block.NOTIFY_LISTENERS);
                    return true;
                }
            }
        }

        // Fallback limpio 1x1 si el trazado de la aldea es muy denso
        for (int radius = 0; radius <= 4; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (radius > 0 && Math.abs(dx) != radius && Math.abs(dz) != radius) {
                        continue;
                    }
                    int tx = Math.clamp(plan.tableX + dx, chunkMinX, chunkMaxX);
                    int tz = Math.clamp(plan.tableZ + dz, chunkMinZ, chunkMaxZ);
                    int groundY = findSurfaceY(world, tx, tz, plan.tableHintY);
                    if (groundY == Integer.MIN_VALUE) {
                        continue;
                    }
                    BlockPos basePos = new BlockPos(tx, groundY, tz);
                    BlockPos placePos = basePos.up();
                    BlockPos headPos = placePos.up();
                    if (!canReplaceAt(world.getBlockState(placePos)) || !canReplaceAt(world.getBlockState(headPos))) {
                        continue;
                    }
                    BlockState groundState = world.getBlockState(basePos);
                    if (!groundState.getFluidState().isEmpty() || groundState.hasBlockEntity() || groundState.isOf(Blocks.FARMLAND)) {
                        continue;
                    }
                    if (!hasClearHorizontalMargin(world, placePos)) {
                        continue;
                    }
                    world.setBlockState(basePos, Blocks.CHISELED_QUARTZ_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
                    world.setBlockState(placePos, ModBlocks.PRIME_MINISTER_CARTOGRAPHY_TABLE.getDefaultState(), Block.NOTIFY_LISTENERS);
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean canBuildKioskFootprint(StructureWorldAccess world, int tx, int groundY, int tz, VillagePlan plan) {
        for (PoleNode pole : plan.poles) {
            if (Math.abs(pole.x - tx) <= 1 && Math.abs(pole.z - tz) <= 1) {
                return false;
            }
        }
        for (int ox = -1; ox <= 1; ox++) {
            for (int oz = -1; oz <= 1; oz++) {
                int px = tx + ox;
                int pz = tz + oz;
                int localY = findSurfaceY(world, px, pz, groundY);
                if (localY == Integer.MIN_VALUE || Math.abs(localY - groundY) > 1) {
                    return false;
                }
                BlockPos basePos = new BlockPos(px, groundY, pz);
                BlockState baseSt = world.getBlockState(basePos);
                if (!baseSt.getFluidState().isEmpty() || baseSt.hasBlockEntity()
                        || baseSt.isOf(Blocks.FARMLAND) || baseSt.isOf(Blocks.BELL)
                        || baseSt.isIn(BlockTags.DOORS) || baseSt.isIn(BlockTags.BEDS)) {
                    return false;
                }
                for (int h = 1; h <= 3; h++) {
                    BlockPos checkPos = new BlockPos(px, groundY + h, pz);
                    BlockState s = world.getBlockState(checkPos);
                    if (!canReplaceAt(s)) {
                        return false;
                    }
                }
                if (!hasClearHorizontalMargin(world, new BlockPos(px, groundY + 1, pz))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean placeLightPole(StructureWorldAccess world, ChunkPos chunkPos, PoleNode pole) {
        int groundY = findSurfaceY(world, pole.x, pole.z, pole.hintY);
        if (groundY == Integer.MIN_VALUE) {
            return false;
        }
        BlockPos basePos = new BlockPos(pole.x, groundY, pole.z);
        BlockState ground = world.getBlockState(basePos);
        if (!ground.getFluidState().isEmpty() || ground.hasBlockEntity() || ground.isOf(Blocks.FARMLAND)) {
            return false;
        }
        if (ground.isIn(BlockTags.DOORS) || ground.isIn(BlockTags.BEDS) || ground.isOf(ModBlocks.VILLAGE_LIGHT_POLE)) {
            return false;
        }

        BlockPos p1 = basePos.up(1);
        BlockPos p2 = basePos.up(2);
        BlockPos p3 = basePos.up(3);
        BlockPos topPos = basePos.up(4);
        if (topPos.getY() >= world.getTopYInclusive()) {
            return false;
        }
        if (!canPlacePolePart(world.getBlockState(p1))
                || !canPlacePolePart(world.getBlockState(p2))
                || !canPlacePolePart(world.getBlockState(p3))
                || !canPlacePolePart(world.getBlockState(topPos))) {
            return false;
        }

        if (isCurbableNaturalSoil(ground)) {
            world.setBlockState(basePos, Blocks.STONE_BRICKS.getDefaultState(), Block.NOTIFY_LISTENERS);
        }

        BlockState shaft = ModBlocks.VILLAGE_LIGHT_POLE.getDefaultState();
        world.setBlockState(p1, shaft, Block.NOTIFY_LISTENERS);
        world.setBlockState(p2, shaft, Block.NOTIFY_LISTENERS);
        world.setBlockState(p3, shaft, Block.NOTIFY_LISTENERS);

        BlockState topState = ModBlocks.VILLAGE_LIGHT_POLE_TOP.getDefaultState()
                .with(VillageLightPoleTopBlock.FACING, pole.facing);
        world.setBlockState(topPos, topState, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);

        if (!pole.outgoing.isEmpty() && world.getBlockEntity(topPos) instanceof VillagePoleTopBlockEntity poleBe) {
            List<BlockPos> targets = new ArrayList<>(pole.outgoing.size());
            int centerX = chunkPos.getCenterX();
            int centerZ = chunkPos.getCenterZ();
            for (PoleNode target : pole.outgoing) {
                int targetGroundY = target.hintY;
                if (Math.abs(target.x - centerX) <= 16 && Math.abs(target.z - centerZ) <= 16) {
                    int sampled = findSurfaceY(world, target.x, target.z, target.hintY);
                    if (sampled != Integer.MIN_VALUE) {
                        targetGroundY = sampled;
                    }
                }
                targets.add(new BlockPos(target.x, targetGroundY + 4, target.z));
            }
            poleBe.setConnectedTargets(targets);
        }
        return true;
    }

    private static boolean placeDecorNode(StructureWorldAccess world, DecorNode node) {
        return switch (node.kind) {
            case PLANTER -> placePlanter(world, node);
            case BENCH -> placeBench(world, node);
            case BANNER_POST -> placeBannerPost(world, node);
            case MARKET_STALL -> placeMarketStall(world, node);
        };
    }

    private static boolean isValidDecorGround(StructureWorldAccess world, BlockPos groundPos, int clearHeight) {
        if (groundPos.getY() + clearHeight >= world.getTopYInclusive()) {
            return false;
        }
        BlockState ground = world.getBlockState(groundPos);
        if (!ground.getFluidState().isEmpty()
                || ground.hasBlockEntity()
                || ground.isOf(Blocks.FARMLAND)
                || ground.isIn(BlockTags.DOORS)
                || ground.isIn(BlockTags.BEDS)
                || isPavedRoadBlock(ground)) {
            return false;
        }
        for (int h = 1; h <= clearHeight; h++) {
            if (!canReplaceAt(world.getBlockState(groundPos.up(h)))) {
                return false;
            }
        }
        return hasClearHorizontalMargin(world, groundPos.up(1));
    }

    private static boolean placePlanter(StructureWorldAccess world, DecorNode node) {
        int gy = findSurfaceY(world, node.x, node.z, node.hintY);
        if (gy == Integer.MIN_VALUE) {
            return false;
        }
        BlockPos base = new BlockPos(node.x, gy, node.z);
        if (!isValidDecorGround(world, base, 2)) {
            return false;
        }
        if (isCurbableNaturalSoil(world.getBlockState(base))) {
            world.setBlockState(base, Blocks.SMOOTH_SANDSTONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        world.setBlockState(base.up(1),
                (node.variantSeed & 1) == 0 ? Blocks.CHISELED_SANDSTONE.getDefaultState() : Blocks.CHISELED_QUARTZ_BLOCK.getDefaultState(),
                Block.NOTIFY_LISTENERS);
        BlockState pot = switch (Math.floorMod(node.variantSeed, 3)) {
            case 0 -> Blocks.POTTED_AZALEA_BUSH.getDefaultState();
            case 1 -> Blocks.POTTED_BLUE_ORCHID.getDefaultState();
            default -> Blocks.POTTED_FLOWERING_AZALEA_BUSH.getDefaultState();
        };
        world.setBlockState(base.up(2), pot, Block.NOTIFY_LISTENERS);
        return true;
    }

    private static boolean placeBench(StructureWorldAccess world, DecorNode node) {
        int gy1 = findSurfaceY(world, node.x, node.z, node.hintY);
        int gy2 = findSurfaceY(world, node.x + node.tangentDx, node.z + node.tangentDz, node.hintY);
        if (gy1 == Integer.MIN_VALUE || gy1 != gy2) {
            return false;
        }
        BlockPos b1 = new BlockPos(node.x, gy1, node.z);
        BlockPos b2 = new BlockPos(node.x + node.tangentDx, gy1, node.z + node.tangentDz);
        if (!isValidDecorGround(world, b1, 2) || !isValidDecorGround(world, b2, 2)) {
            return false;
        }
        if (isCurbableNaturalSoil(world.getBlockState(b1))) {
            world.setBlockState(b1, Blocks.SMOOTH_SANDSTONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        if (isCurbableNaturalSoil(world.getBlockState(b2))) {
            world.setBlockState(b2, Blocks.SMOOTH_SANDSTONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        BlockState benchStair = Blocks.SMOOTH_SANDSTONE_STAIRS.getDefaultState()
                .with(StairsBlock.FACING, node.facing.getOpposite());
        world.setBlockState(b1.up(1), benchStair, Block.NOTIFY_LISTENERS);
        world.setBlockState(b2.up(1), benchStair, Block.NOTIFY_LISTENERS);
        return true;
    }

    private static boolean placeBannerPost(StructureWorldAccess world, DecorNode node) {
        int gy = findSurfaceY(world, node.x, node.z, node.hintY);
        if (gy == Integer.MIN_VALUE) {
            return false;
        }
        BlockPos base = new BlockPos(node.x, gy, node.z);
        if (!isValidDecorGround(world, base, 3)) {
            return false;
        }
        if (isCurbableNaturalSoil(world.getBlockState(base))) {
            world.setBlockState(base, Blocks.CHISELED_SANDSTONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        world.setBlockState(base.up(1), Blocks.SANDSTONE_WALL.getDefaultState(), Block.NOTIFY_LISTENERS);
        world.setBlockState(base.up(2), Blocks.BIRCH_FENCE.getDefaultState(), Block.NOTIFY_LISTENERS);
        BlockState banner = ((node.variantSeed & 1) == 0 ? Blocks.BLUE_BANNER : Blocks.WHITE_BANNER).getDefaultState();
        world.setBlockState(base.up(3), banner, Block.NOTIFY_LISTENERS);
        return true;
    }

    private static boolean placeMarketStall(StructureWorldAccess world, DecorNode node) {
        int gx0 = node.x - node.tangentDx;
        int gz0 = node.z - node.tangentDz;
        int gx1 = node.x;
        int gz1 = node.z;
        int gx2 = node.x + node.tangentDx;
        int gz2 = node.z + node.tangentDz;

        int gy0 = findSurfaceY(world, gx0, gz0, node.hintY);
        int gy1 = findSurfaceY(world, gx1, gz1, node.hintY);
        int gy2 = findSurfaceY(world, gx2, gz2, node.hintY);
        if (gy1 == Integer.MIN_VALUE || gy0 != gy1 || gy2 != gy1) {
            return false;
        }

        BlockPos p0 = new BlockPos(gx0, gy1, gz0);
        BlockPos p1 = new BlockPos(gx1, gy1, gz1);
        BlockPos p2 = new BlockPos(gx2, gy1, gz2);
        if (!isValidDecorGround(world, p0, 3) || !isValidDecorGround(world, p1, 3) || !isValidDecorGround(world, p2, 3)) {
            return false;
        }

        BlockPos[] pads = {p0, p1, p2};
        for (BlockPos pad : pads) {
            if (isCurbableNaturalSoil(world.getBlockState(pad))) {
                world.setBlockState(pad, Blocks.SMOOTH_SANDSTONE.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }
        world.setBlockState(p0.up(1), Blocks.BIRCH_FENCE.getDefaultState(), Block.NOTIFY_LISTENERS);
        world.setBlockState(p2.up(1), Blocks.BIRCH_FENCE.getDefaultState(), Block.NOTIFY_LISTENERS);
        world.setBlockState(p0.up(2), Blocks.BIRCH_FENCE.getDefaultState(), Block.NOTIFY_LISTENERS);
        world.setBlockState(p2.up(2), Blocks.BIRCH_FENCE.getDefaultState(), Block.NOTIFY_LISTENERS);

        world.setBlockState(p1.up(1), Blocks.SMOOTH_SANDSTONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        world.setBlockState(p1.up(2),
                (node.variantSeed & 1) == 0 ? Blocks.DECORATED_POT.getDefaultState() : Blocks.POTTED_BLUE_ORCHID.getDefaultState(),
                Block.NOTIFY_LISTENERS);

        world.setBlockState(p0.up(3), Blocks.BLUE_WOOL.getDefaultState(), Block.NOTIFY_LISTENERS);
        world.setBlockState(p1.up(3), Blocks.WHITE_WOOL.getDefaultState(), Block.NOTIFY_LISTENERS);
        world.setBlockState(p2.up(3), Blocks.BLUE_WOOL.getDefaultState(), Block.NOTIFY_LISTENERS);
        return true;
    }

    private static boolean hasClearHorizontalMargin(StructureWorldAccess world, BlockPos pos) {
        for (Direction dir : Direction.Type.HORIZONTAL) {
            BlockState s = world.getBlockState(pos.offset(dir));
            if (s.hasBlockEntity() || s.isIn(BlockTags.DOORS) || s.isIn(BlockTags.BEDS) || s.isOf(Blocks.BELL)) {
                return false;
            }
        }
        return true;
    }

    private static int findSurfaceY(StructureWorldAccess world, int x, int z, int hintY) {
        int wgTop = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        int startY = Math.min(world.getTopYInclusive() - 5, Math.max(wgTop, hintY + 5));
        int minY = Math.max(world.getBottomY() + 1, Math.min(wgTop, hintY) - 6);
        BlockPos.Mutable pos = new BlockPos.Mutable();
        BlockPos.Mutable up = new BlockPos.Mutable();

        for (int y = startY; y >= minY; y--) {
            pos.set(x, y, z);
            BlockState s = world.getBlockState(pos);
            if (!s.isSolidBlock(world, pos) && !isPavedRoadBlock(s)) {
                continue;
            }
            if (s.isIn(BlockTags.LEAVES) || s.isIn(BlockTags.LOGS)) {
                continue;
            }
            up.set(x, y + 1, z);
            BlockState above = world.getBlockState(up);
            if (canReplaceAt(above) || above.isIn(BlockTags.LEAVES)) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    private static boolean isPavedRoadBlock(BlockState state) {
        return state.isOf(Blocks.ANDESITE)
                || state.isOf(Blocks.COBBLESTONE)
                || state.isOf(Blocks.STONE_BRICKS)
                || state.isOf(Blocks.POLISHED_ANDESITE);
    }

    private static boolean isCurbableNaturalSoil(BlockState state) {
        return state.isOf(Blocks.GRASS_BLOCK)
                || state.isOf(Blocks.DIRT)
                || state.isOf(Blocks.DIRT_PATH)
                || state.isOf(Blocks.SAND)
                || state.isOf(Blocks.COARSE_DIRT)
                || state.isOf(Blocks.PODZOL)
                || state.isOf(Blocks.SNOW_BLOCK);
    }

    private static boolean isGroundClutter(BlockState state) {
        return state.isOf(Blocks.SHORT_GRASS)
                || state.isOf(Blocks.TALL_GRASS)
                || state.isOf(Blocks.FERN)
                || state.isOf(Blocks.LARGE_FERN)
                || state.isOf(Blocks.DEAD_BUSH)
                || state.isOf(Blocks.SNOW)
                || state.isOf(Blocks.DANDELION)
                || state.isOf(Blocks.POPPY);
    }

    private static boolean canReplaceAt(BlockState state) {
        return state.isAir() || state.isReplaceable() || isGroundClutter(state);
    }

    private static boolean canPlacePolePart(BlockState state) {
        return canReplaceAt(state) || state.isIn(BlockTags.LEAVES);
    }

    private record VillageKey(long seed, long startChunkPacked) {}

    private record OxxoRoadPlan(
            int x0, int y0, int z0,
            int x1, int y1, int z1,
            int x2, int y2, int z2,
            int lotMinX, int lotMaxX, int lotMinZ, int lotMaxZ,
            int minX, int maxX, int minZ, int maxZ,
            BlockBox[] avoidedBuildings
    ) {
        static final OxxoRoadPlan EMPTY = new OxxoRoadPlan(
                0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, -1, 1, -1, new BlockBox[0]
        );
    }

    private enum DecorKind {
        PLANTER,
        BENCH,
        BANNER_POST,
        MARKET_STALL
    }

    private record DecorNode(
            int x,
            int hintY,
            int z,
            Direction facing,
            int tangentDx,
            int tangentDz,
            DecorKind kind,
            int variantSeed
    ) {}

    private static final class PoleNode {
        final int index;
        final int x;
        final int hintY;
        final int z;
        final Direction facing;
        final List<PoleNode> outgoing = new ArrayList<>(4);

        PoleNode(int index, int x, int hintY, int z, Direction facing) {
            this.index = index;
            this.x = x;
            this.hintY = hintY;
            this.z = z;
            this.facing = facing;
        }
    }

    private static final class VillagePlan {
        static final VillagePlan EMPTY = new VillagePlan(
                new BlockBox[0], new BlockBox[0], new PoleNode[0], new DecorNode[0], 0, 0, 0
        );

        final BlockBox[] streetBoxes;
        final BlockBox[] buildingBoxes;
        final PoleNode[] poles;
        final DecorNode[] decorNodes;
        final int tableX;
        final int tableHintY;
        final int tableZ;

        VillagePlan(BlockBox[] streetBoxes, BlockBox[] buildingBoxes, PoleNode[] poles, DecorNode[] decorNodes,
                    int tableX, int tableHintY, int tableZ) {
            this.streetBoxes = streetBoxes;
            this.buildingBoxes = buildingBoxes;
            this.poles = poles;
            this.decorNodes = decorNodes;
            this.tableX = tableX;
            this.tableHintY = tableHintY;
            this.tableZ = tableZ;
        }
    }
}
