package pruebano1.modid.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;

/**
 * Tallo estructural de la Planta Coralina Astral en las islas del End.
 * Mantiene ramas laterales sostenidas por el tronco y cae en cascada al talarse desde abajo.
 */
public class TalloCoralinoAstralBlock extends Block {

    private static final VoxelShape SHAPE = Block.createCuboidShape(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D);

    public TalloCoralinoAstralBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return hasValidSupport(world, pos);
    }

    @Override
    protected BlockState getStateForNeighborUpdate(
            BlockState state,
            WorldView world,
            ScheduledTickView tickView,
            BlockPos pos,
            Direction direction,
            BlockPos neighborPos,
            BlockState neighborState,
            Random random
    ) {
        if (!state.canPlaceAt(world, pos)) {
            tickView.scheduleBlockTick(pos, this, 1);
        }
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!state.canPlaceAt(world, pos)) {
            world.breakBlock(pos, true);
        }
    }

    public static boolean hasValidSupport(WorldView world, BlockPos pos) {
        BlockState below = world.getBlockState(pos.down());
        if (below.isOf(Blocks.END_STONE) || below.isOf(pruebano1.modid.ModBlocks.TALLO_CORALINO_ASTRAL)) {
            return true;
        }
        for (Direction dir : Direction.Type.HORIZONTAL) {
            BlockPos adj = pos.offset(dir);
            if (world.getBlockState(adj).isOf(pruebano1.modid.ModBlocks.TALLO_CORALINO_ASTRAL)) {
                BlockState adjBelow = world.getBlockState(adj.down());
                if (adjBelow.isOf(Blocks.END_STONE) || adjBelow.isOf(pruebano1.modid.ModBlocks.TALLO_CORALINO_ASTRAL)) {
                    return true;
                }
            }
        }
        return false;
    }
}
