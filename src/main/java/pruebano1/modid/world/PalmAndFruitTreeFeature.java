package pruebano1.modid.world;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;
import com.mojang.serialization.Codec;
import pruebano1.modid.ModBlocks;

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
        world.setBlockState(crown.up(), ModBlocks.PALM_LEAVES.getDefaultState(), flags);

        BlockState leaf = ModBlocks.PALM_LEAVES.getDefaultState();
        for (Direction dir : Direction.Type.HORIZONTAL) {
            setIfAir(world, crown.offset(dir, 1), leaf);
            setIfAir(world, crown.offset(dir, 2), leaf);
            setIfAir(world, crown.offset(dir, 3).down(), leaf);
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
                setIfAir(world, crown.add(dx, 0, dz), leaf);
                setIfAir(world, crown.add(dx * 2, -1, dz * 2), leaf);
            }
        }
        return true;
    }

    private static boolean growFruitTree(WorldAccess world, BlockPos base, Random random, int kind) {
        int height = 4 + random.nextInt(2);
        for (int y = 1; y <= height + 2; y++) {
            if (!canReplaceTreePos(world, base.up(y))) {
                return false;
            }
        }
        BlockState log = kind == 2 ? ModBlocks.PALM_LOG.getDefaultState() : Blocks.OAK_LOG.getDefaultState();
        BlockState leaves = switch (kind) {
            case 1 -> ModBlocks.MANGO_LEAVES.getDefaultState();
            case 2 -> ModBlocks.BANANA_LEAVES.getDefaultState();
            default -> ModBlocks.AGUACATE_LEAVES.getDefaultState();
        };
        int flags = Block.NOTIFY_LISTENERS;
        for (int y = 0; y < height; y++) {
            world.setBlockState(base.up(y), log, flags);
        }
        BlockPos top = base.up(height - 1);
        for (int dy = -1; dy <= 1; dy++) {
            int radius = dy == 1 ? 1 : 2;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) == radius && Math.abs(dz) == radius && (dy == 1 || random.nextBoolean())) {
                        continue;
                    }
                    BlockPos lp = top.add(dx, dy, dz);
                    if (canReplaceTreePos(world, lp)) {
                        world.setBlockState(lp, leaves, flags);
                    }
                }
            }
        }
        setIfAir(world, top.up(2), leaves);
        return true;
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
