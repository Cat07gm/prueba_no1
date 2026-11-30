package pruebano1.modid.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.ai.pathing.NavigationType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import pruebano1.modid.ModBlocks;

/**
 * Poste de madera tratada puramente decorativo para calles de aldea.
 * Al romperse, elimina automáticamente segmentos superiores del mismo poste para que no queden flotando.
 */
public class VillageLightPoleBlock extends Block {

    public static final MapCodec<VillageLightPoleBlock> CODEC = createCodec(VillageLightPoleBlock::new);
    private static final VoxelShape SHAPE = Block.createCuboidShape(6.0D, 0.0D, 6.0D, 10.0D, 16.0D, 10.0D);

    public VillageLightPoleBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canPathfindThrough(BlockState state, NavigationType type) {
        return false;
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        super.onStateReplaced(state, world, pos, newState, moved);
        if (!world.isClient() && !state.isOf(newState.getBlock())) {
            for (int dy = 1; dy <= 6; dy++) {
                BlockPos upPos = pos.up(dy);
                BlockState upState = world.getBlockState(upPos);
                if (upState.isOf(ModBlocks.VILLAGE_LIGHT_POLE) || upState.isOf(ModBlocks.VILLAGE_LIGHT_POLE_TOP)) {
                    world.breakBlock(upPos, false);
                } else {
                    break;
                }
            }
        }
    }
}
