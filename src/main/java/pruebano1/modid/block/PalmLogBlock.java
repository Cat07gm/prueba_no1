package pruebano1.modid.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.PillarBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Tronco de palmera que notifica a las hojas diagonales al colocarse o romperse. */
public class PalmLogBlock extends PillarBlock {

    public static final MapCodec<PalmLogBlock> CODEC = createCodec(PalmLogBlock::new);

    public PalmLogBlock(Settings settings) {
        super(settings);
    }

    @Override
    public MapCodec<? extends PillarBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient() && !oldState.isOf(this)) {
            PalmLeavesBlock.schedulePalmNeighbors(world, pos);
        }
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        super.onStateReplaced(state, world, pos, newState, moved);
        if (!world.isClient() && !state.isOf(newState.getBlock())) {
            PalmLeavesBlock.schedulePalmNeighbors(world, pos);
        }
    }
}
