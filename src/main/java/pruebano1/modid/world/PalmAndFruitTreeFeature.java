package pruebano1.modid.world;

import com.mojang.serialization.Codec;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.block.FruitLeavesBlock;
import pruebano1.modid.block.PalmLeavesBlock;

/** Generación y estructura del mundo. */
public class PalmAndFruitTreeFeature extends Feature<DefaultFeatureConfig> {

    public PalmAndFruitTreeFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        BlockPos origin = context.getOrigin();
        Random random = context.getRandom();

        try {
            net.minecraft.server.world.ServerWorld sw = world.toServerWorld();
            if (LobbyTowerManager.isProtected(sw, origin)
                    || DrafteaCasinoManager.isProtectedBlock(sw, origin)
                    || IslaPensteinStructure.isPosInIslandOceanPerimeter(sw, origin)
                    || CasaJoseTorresStructure.isPosInCasaJoseTorres(sw, origin)
                    || CasaBlancaStructure.isPosInCasaBlanca(sw, origin)
                    || PalacioNacionalStructure.isPosInPalacioNacional(sw, origin)
                    || CisternaStructure.isPosInCisterna(sw, origin)) {
                return false;
            }
        } catch (Throwable ignored) {
        }

        BlockState floor = world.getBlockState(origin.down());
        if (!world.getBlockState(origin).isAir() && !world.getBlockState(origin).isReplaceable()) {
            return false;
        }
        int kind;
        if (floor.isIn(BlockTags.SAND)) {
            if (origin.getY() < 60 || origin.getY() > 86) {
                return false;
            }
            kind = 0; // Palmera en playas/arena
        } else if (floor.isIn(BlockTags.DIRT)) {
            kind = 1 + random.nextInt(3);
        } else {
            return false;
        }
        return growByKind(world, origin, random, kind);
    }

    public static boolean growByKind(WorldAccess world, BlockPos base, Random random, int kind) {
        if (kind == 0) {
            return growPalm(world, base, random);
        }
        return growFruitTree(world, base, random, kind);
    }

    private static boolean growPalm(WorldAccess world, BlockPos base, Random random) {
        int height = 5 + random.nextInt(3);
        for (int y = 1; y <= height + 1; y++) {
            if (!canReplaceTreePos(world, base.up(y))) {
                return false;
            }
        }
        int leanX = random.nextBoolean() ? (random.nextBoolean() ? 1 : -1) : 0;
        int leanZ = (leanX == 0 || random.nextBoolean()) ? (random.nextBoolean() ? 1 : -1) : 0;
        BlockPos cur = base;
        int flags = Block.NOTIFY_LISTENERS;

        for (int y = 0; y < height; y++) {
            world.setBlockState(cur, ModBlocks.PALM_LOG.getDefaultState(), flags);
            if (y == 2 || y == height - 2) {
                BlockPos shifted = cur.add(leanX, 1, leanZ);
                if (canReplaceTreePos(world, shifted)) {
                    cur = shifted;
                    continue;
                }
            }
            cur = cur.up();
        }
        BlockPos crown = cur;
        world.setBlockState(crown, ModBlocks.PALM_LOG.getDefaultState(), flags);
        world.setBlockState(crown.up(), ModBlocks.PALM_LEAVES.getDefaultState().with(LeavesBlock.DISTANCE, 1), flags);

        BlockState leaf = ModBlocks.PALM_LEAVES.getDefaultState();
        for (Direction dir : Direction.Type.HORIZONTAL) {
            BlockPos p1 = crown.offset(dir, 1);
            setIfAir(world, p1, leaf);
            if (isTreeSupportOrLeaf(world, p1)) {
                BlockPos p2 = crown.offset(dir, 2);
                setIfAir(world, p2, leaf);
                if (isTreeSupportOrLeaf(world, p2)) {
                    setIfAir(world, crown.offset(dir, 3).down(), leaf);
                }
            }
            setIfAir(world, crown.up().offset(dir, 1), leaf);
            if (random.nextFloat() < 0.55F) {
                BlockPos cocoPos = crown.offset(dir, 1).down();
                if (world.getBlockState(cocoPos).isAir()) {
                    world.setBlockState(cocoPos, ModBlocks.COCONUT_BLOCK.getDefaultState(), flags);
                }
            }
        }
        for (int dx : new int[]{-1, 1}) {
            for (int dz : new int[]{-1, 1}) {
                BlockPos d1 = crown.add(dx, 0, dz);
                setIfAir(world, d1, leaf);
                if (isTreeSupportOrLeaf(world, d1)) {
                    setIfAir(world, crown.add(dx * 2, -1, dz * 2), leaf);
                }
            }
        }
        updateCanopyDistances(world, crown, 3, 2, true);
        return true;
    }

    private static boolean growFruitTree(WorldAccess world, BlockPos base, Random random, int kind) {
        int height = 4 + random.nextInt(2);
        for (int y = 1; y <= height + 2; y++) {
            if (!canReplaceTreePos(world, base.up(y))) {
                return false;
            }
        }
        BlockState log = switch (kind) {
            case 1 -> ModBlocks.MANGO_LOG.getDefaultState();
            case 2 -> ModBlocks.BANANA_LOG.getDefaultState();
            default -> ModBlocks.AGUACATE_LOG.getDefaultState();
        };
        Block leafBlock = switch (kind) {
            case 1 -> ModBlocks.MANGO_LEAVES;
            case 2 -> ModBlocks.BANANA_LEAVES;
            default -> ModBlocks.AGUACATE_LEAVES;
        };
        BlockState plainLeaf = leafBlock.getDefaultState()
                .with(FruitLeavesBlock.FRUITING, false)
                .with(FruitLeavesBlock.RIPE, false);
        BlockState fruitingLeaf = leafBlock.getDefaultState()
                .with(FruitLeavesBlock.FRUITING, true)
                .with(FruitLeavesBlock.RIPE, true);

        int flags = Block.NOTIFY_LISTENERS;
        for (int y = 0; y < height; y++) {
            world.setBlockState(base.up(y), log, flags);
        }
        BlockPos top = base.up(height - 1);
        java.util.List<BlockPos> outerPlaced = new java.util.ArrayList<>();
        for (int dy = -1; dy <= 1; dy++) {
            int radius = dy == 1 ? 1 : 2;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) == radius && Math.abs(dz) == radius && (dy == 1 || random.nextBoolean())) {
                        continue;
                    }
                    BlockPos lp = top.add(dx, dy, dz);
                    if (canReplaceTreePos(world, lp)) {
                        world.setBlockState(lp, plainLeaf, flags);
                        boolean isOuter = Math.abs(dx) == radius || Math.abs(dz) == radius || dy != 0;
                        if (isOuter) {
                            outerPlaced.add(lp);
                        }
                    }
                }
            }
        }
        BlockPos crownTip = top.up(2);
        if (world.getBlockState(crownTip).isAir() || world.getBlockState(crownTip).isReplaceable()) {
            world.setBlockState(crownTip, plainLeaf, flags);
        }

        // Asignar frutos únicamente a ~24% de las hojas exteriores (entre 4 y 8 bloques por árbol)
        if (!outerPlaced.isEmpty()) {
            for (int i = outerPlaced.size() - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                BlockPos tmp = outerPlaced.get(i);
                outerPlaced.set(i, outerPlaced.get(j));
                outerPlaced.set(j, tmp);
            }
            int targetFruits = Math.max(4, Math.min(8, Math.round(outerPlaced.size() * 0.24F)));
            targetFruits = Math.min(targetFruits, outerPlaced.size());
            for (int i = 0; i < targetFruits; i++) {
                world.setBlockState(outerPlaced.get(i), fruitingLeaf, flags);
            }
        }
        updateCanopyDistances(world, top, 2, 2, false);
        return true;
    }

    private static boolean isTreeSupportOrLeaf(WorldAccess world, BlockPos pos) {
        BlockState st = world.getBlockState(pos);
        return PalmLeavesBlock.isTrunkLog(st) || st.isIn(BlockTags.LEAVES) || st.contains(LeavesBlock.DISTANCE);
    }

    /** Calcula y asigna la propiedad distance real en todas las hojas recién generadas. */
    private static void updateCanopyDistances(WorldAccess world, BlockPos center, int horizRadius, int vertRadius, boolean allowDiagonal) {
        int minX = center.getX() - horizRadius;
        int maxX = center.getX() + horizRadius;
        int minY = center.getY() - vertRadius;
        int maxY = center.getY() + vertRadius;
        int minZ = center.getZ() - horizRadius;
        int maxZ = center.getZ() + horizRadius;

        Queue<BlockPos> queue = new ArrayDeque<>();
        Map<BlockPos, Integer> distMap = new HashMap<>();

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (PalmLeavesBlock.isTrunkLog(world.getBlockState(p))) {
                        queue.add(p);
                        distMap.put(p, 0);
                    }
                }
            }
        }

        while (!queue.isEmpty()) {
            BlockPos cur = queue.poll();
            int curDist = distMap.get(cur);
            if (curDist >= LeavesBlock.MAX_DISTANCE - 1) {
                continue;
            }
            int nextDist = curDist + 1;
            if (allowDiagonal) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            if (dx == 0 && dy == 0 && dz == 0) {
                                continue;
                            }
                            enqueueLeafDistance(world, cur.add(dx, dy, dz), nextDist, minX, maxX, minY, maxY, minZ, maxZ, queue, distMap);
                        }
                    }
                }
            } else {
                for (Direction dir : Direction.values()) {
                    enqueueLeafDistance(world, cur.offset(dir), nextDist, minX, maxX, minY, maxY, minZ, maxZ, queue, distMap);
                }
            }
        }
    }

    private static void enqueueLeafDistance(
            WorldAccess world,
            BlockPos next,
            int nextDist,
            int minX,
            int maxX,
            int minY,
            int maxY,
            int minZ,
            int maxZ,
            Queue<BlockPos> queue,
            Map<BlockPos, Integer> distMap) {
        if (next.getX() < minX || next.getX() > maxX
                || next.getY() < minY || next.getY() > maxY
                || next.getZ() < minZ || next.getZ() > maxZ
                || distMap.containsKey(next)) {
            return;
        }
        BlockState st = world.getBlockState(next);
        if (st.contains(LeavesBlock.DISTANCE)) {
            distMap.put(next, nextDist);
            queue.add(next);
            if (st.get(LeavesBlock.DISTANCE) != nextDist) {
                world.setBlockState(next, st.with(LeavesBlock.DISTANCE, nextDist), Block.NOTIFY_LISTENERS);
            }
        }
    }

    private static boolean canReplaceTreePos(WorldAccess world, BlockPos pos) {
        BlockState st = world.getBlockState(pos);
        return st.isAir() || st.isReplaceable() || st.isIn(BlockTags.LEAVES) || st.isIn(BlockTags.SAPLINGS);
    }

    private static void setIfAir(WorldAccess world, BlockPos pos, BlockState state) {
        if (world.getBlockState(pos).isAir() || world.getBlockState(pos).isReplaceable()) {
            world.setBlockState(pos, state, Block.NOTIFY_LISTENERS);
        }
    }
}
