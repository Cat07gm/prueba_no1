package pruebano1.modid.world;

import com.mojang.serialization.Codec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;
import pruebano1.modid.ModBlocks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Genera plantas coralinas astrales (altura 5 a 7 bloques con ramas y bulbos luminosos)
 * sobre las islas exteriores del End.
 */
public class AstralCoralPlantFeature extends Feature<DefaultFeatureConfig> {

    public AstralCoralPlantFeature(Codec<DefaultFeatureConfig> configCodec) {
        super(configCodec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        BlockPos origin = context.getOrigin();
        Random random = context.getRandom();

        // Respetar la isla principal del dragón (radio 750 bloques)
        long rx = origin.getX();
        long rz = origin.getZ();
        if (rx * rx + rz * rz < 750L * 750L) {
            return false;
        }

        int count = random.nextFloat() < 0.30F ? 2 : 1;
        boolean anyPlaced = false;
        for (int i = 0; i < count; i++) {
            int dx = random.nextInt(9) - 4;
            int dz = random.nextInt(9) - 4;
            BlockPos cand = findEndSurface(world, origin.getX() + dx, origin.getY(), origin.getZ() + dz);
            if (cand != null && generatePlant(world, cand, random)) {
                anyPlaced = true;
            }
        }
        return anyPlaced;
    }

    private static BlockPos findEndSurface(WorldAccess world, int x, int hintY, int z) {
        int startY = Math.max(45, Math.min(world.getTopYInclusive() - 8, hintY + 4));
        int minY = Math.max(45, hintY - 5);
        for (int y = startY; y >= minY; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (world.getBlockState(pos).isAir() && world.getBlockState(pos.down()).isOf(Blocks.END_STONE)) {
                return pos;
            }
        }
        return null;
    }

    public static boolean generatePlant(WorldAccess world, BlockPos basePos, Random random) {
        if (!world.getBlockState(basePos.down()).isOf(Blocks.END_STONE)) {
            return false;
        }
        int trunkH = 4 + random.nextInt(3); // 4..6 tallos -> 5..7 bloques con bulbo superior
        for (int y = 0; y <= trunkH; y++) {
            if (!isReplaceable(world.getBlockState(basePos.up(y)))) {
                return false;
            }
        }

        BlockState stem = ModBlocks.TALLO_CORALINO_ASTRAL.getDefaultState();
        BlockState bulb = ModBlocks.BULBO_CROMICO.getDefaultState();
        int flags = Block.NOTIFY_LISTENERS;

        for (int y = 0; y < trunkH; y++) {
            world.setBlockState(basePos.up(y), stem, flags);
        }
        world.setBlockState(basePos.up(trunkH), bulb, flags);

        List<Direction> dirs = new ArrayList<>(List.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST));
        for (int i = dirs.size() - 1; i > 0; i--) {
            Collections.swap(dirs, i, random.nextInt(i + 1));
        }

        int branches = 2 + random.nextInt(2); // 2..3 ramas laterales con frutos
        for (int b = 0; b < branches && b < dirs.size(); b++) {
            Direction dir = dirs.get(b);
            int attachY = trunkH > 3 ? 2 + random.nextInt(trunkH - 2) : 2;
            BlockPos armBase = basePos.up(attachY).offset(dir);
            int armRise = 1 + random.nextInt(2); // 1..2 bloques antes del bulbo
            boolean clear = true;
            for (int r = 0; r <= armRise; r++) {
                if (!isReplaceable(world.getBlockState(armBase.up(r)))) {
                    clear = false;
                    break;
                }
            }
            if (!clear) {
                continue;
            }
            for (int r = 0; r < armRise; r++) {
                world.setBlockState(armBase.up(r), stem, flags);
            }
            world.setBlockState(armBase.up(armRise), bulb, flags);
        }
        return true;
    }

    private static boolean isReplaceable(BlockState state) {
        return state.isAir() || state.isOf(ModBlocks.BROTE_CORALINO_ASTRAL);
    }
}
