package pruebano1.modid.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/** Bloque o entidad de bloque personalizada. */
public class CoconutBlock extends Block {

    public static final MapCodec<CoconutBlock> CODEC = createCodec(CoconutBlock::new);
    private static final VoxelShape SHAPE = Block.createCuboidShape(4.0D, 5.0D, 4.0D, 12.0D, 13.0D, 12.0D);

    public CoconutBlock(Settings settings) {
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
}
