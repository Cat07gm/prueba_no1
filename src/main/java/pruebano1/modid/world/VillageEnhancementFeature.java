package pruebano1.modid.world;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.StructureTags;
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
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;
import net.minecraft.world.gen.structure.Structure;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.block.VillageLightPoleTopBlock;
import pruebano1.modid.block.VillagePoleTopBlockEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mejora visual ligera en TOP_LAYER_MODIFICATION para aldeas Israelitas:
 * - Bordillos limpios de piedra junto a las calles empedradas.
 * - Una mesa "Cartografía del Primer Ministro" junto al centro del pueblo.
 * - Postes de luz decorativos a lo largo de las calles conectados por cableado aéreo.
 * Solo escribe dentro del chunk actual para mantener la generación rápida y segura.
 */
public class VillageEnhancementFeature extends Feature<DefaultFeatureConfig> {

    private static final int MAX_CACHED_PLANS = 256;
    private static final ConcurrentHashMap<VillageKey, VillagePlan> PLAN_CACHE = new ConcurrentHashMap<>();

    public VillageEnhancementFeature(Codec<DefaultFeatureConfig> configCodec) {
        super(configCodec);
    }

    public static void clearServerCaches() {
        PLAN_CACHE.clear();
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        ChunkPos chunkPos = new ChunkPos(context.getOrigin());
        Chunk chunk = world.getChunk(chunkPos.x, chunkPos.z);
        Map<Structure, LongSet> refs = chunk.getStructureReferences();
        if (refs == null || refs.isEmpty()) {
            return false;
        }

        Registry<Structure> structureRegistry = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE);
        boolean modified = false;
        long seed = world.getSeed();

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

    private static VillagePlan getOrBuildPlan(StructureWorldAccess world, long seed, Structure structure, long startChunkPacked) {
        VillageKey key = new VillageKey(seed, startChunkPacked);
        VillagePlan cached = PLAN_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        if (PLAN_CACHE.size() > MAX_CACHED_PLANS) {
            PLAN_CACHE.clear();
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

        // Colocar postes de luz de forma coherente sobre la misma acera de cada calle (Norte u Oeste primero)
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

        // Conectar postes formando un bosque de expansión sin cruces siguiendo corredores de calles
        connectPoles(poles, streetBoxes, houseBoxes, townCenterBox);

        // Ancla determinista de la mesa del Primer Ministro en la plaza del centro del pueblo
        int tableX = (effectiveTownCenter.getMinX() + effectiveTownCenter.getMaxX()) >> 1;
        int tableZ = effectiveTownCenter.getMinZ() + 2;
        int tableHintY = effectiveTownCenter.getMinY();
        if (isInsideAnyBox(tableX, tableZ, houseBoxes, 0)) {
            tableX = effectiveTownCenter.getMaxX() - 2;
            tableZ = effectiveTownCenter.getMaxZ() - 2;
        }

        return new VillagePlan(
                streetBoxes.toArray(new BlockBox[0]),
                buildingBoxes.toArray(new BlockBox[0]),
                poles.toArray(new PoleNode[0]),
                tableX,
                tableHintY,
                tableZ
        );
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

        // 1. Bordillos limpios en las orillas de calles dentro de este chunk
        for (BlockBox streetBox : plan.streetBoxes) {
            if (streetBox.getMaxX() + 1 < chunkMinX || streetBox.getMinX() - 1 > chunkMaxX
                    || streetBox.getMaxZ() + 1 < chunkMinZ || streetBox.getMinZ() - 1 > chunkMaxZ) {
                continue;
            }
            if (enhanceStreetCurbs(world, chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ, streetBox)) {
                changed = true;
            }
        }

        // 2. Mesa Cartografía del Primer Ministro en la plaza (solo en el chunk designado)
        if ((plan.tableX >> 4) == chunkPos.x && (plan.tableZ >> 4) == chunkPos.z) {
            if (placePrimeMinisterTable(world, chunkPos, plan)) {
                changed = true;
            }
        }

        // 3. Postes de luz y registro de cables hacia vecinos
        for (PoleNode pole : plan.poles) {
            if (pole.x >= chunkMinX && pole.x <= chunkMaxX && pole.z >= chunkMinZ && pole.z <= chunkMaxZ) {
                if (placeLightPole(world, chunkPos, pole, plan)) {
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

                    // Revisar los 4 vecinos cardinales dentro del chunk para poner guarnición a ras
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

    private static boolean placePrimeMinisterTable(StructureWorldAccess world, ChunkPos chunkPos, VillagePlan plan) {
        int chunkMinX = chunkPos.getStartX() + 1;
        int chunkMaxX = chunkPos.getEndX() - 1;
        int chunkMinZ = chunkPos.getStartZ() + 1;
        int chunkMaxZ = chunkPos.getEndZ() - 1;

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
                    if (!groundState.getFluidState().isEmpty() || groundState.hasBlockEntity()) {
                        continue;
                    }
                    if (!hasClearHorizontalMargin(world, placePos)) {
                        continue;
                    }
                    world.setBlockState(placePos, ModBlocks.PRIME_MINISTER_CARTOGRAPHY_TABLE.getDefaultState(), Block.NOTIFY_LISTENERS);
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasClearHorizontalMargin(StructureWorldAccess world, BlockPos pos) {
        for (Direction dir : Direction.Type.HORIZONTAL) {
            BlockState s = world.getBlockState(pos.offset(dir));
            if (s.hasBlockEntity() || s.isIn(BlockTags.DOORS) || s.isIn(BlockTags.BEDS)) {
                return false;
            }
        }
        return true;
    }

    private static boolean placeLightPole(StructureWorldAccess world, ChunkPos chunkPos, PoleNode pole, VillagePlan plan) {
        int groundY = findSurfaceY(world, pole.x, pole.z, pole.hintY);
        if (groundY == Integer.MIN_VALUE) {
            return false;
        }
        BlockPos basePos = new BlockPos(pole.x, groundY, pole.z);
        BlockState ground = world.getBlockState(basePos);
        if (!ground.getFluidState().isEmpty() || ground.hasBlockEntity()) {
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

        // Base firme bajo el poste
        if (isCurbableNaturalSoil(ground)) {
            world.setBlockState(basePos, Blocks.STONE_BRICKS.getDefaultState(), Block.NOTIFY_LISTENERS);
        }

        BlockState shaft = ModBlocks.VILLAGE_LIGHT_POLE.getDefaultState();
        world.setBlockState(p1, shaft, Block.NOTIFY_LISTENERS);
        world.setBlockState(p2, shaft, Block.NOTIFY_LISTENERS);
        world.setBlockState(p3, shaft, Block.NOTIFY_LISTENERS);

        BlockState topState = ModBlocks.VILLAGE_LIGHT_POLE_TOP.getDefaultState()
                .with(VillageLightPoleTopBlock.FACING, pole.facing);
        world.setBlockState(topPos, topState, Block.NOTIFY_ALL);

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
        static final VillagePlan EMPTY = new VillagePlan(new BlockBox[0], new BlockBox[0], new PoleNode[0], 0, 0, 0);

        final BlockBox[] streetBoxes;
        final BlockBox[] buildingBoxes;
        final PoleNode[] poles;
        final int tableX;
        final int tableHintY;
        final int tableZ;

        VillagePlan(BlockBox[] streetBoxes, BlockBox[] buildingBoxes, PoleNode[] poles,
                    int tableX, int tableHintY, int tableZ) {
            this.streetBoxes = streetBoxes;
            this.buildingBoxes = buildingBoxes;
            this.poles = poles;
            this.tableX = tableX;
            this.tableHintY = tableHintY;
            this.tableZ = tableZ;
        }
    }
}
