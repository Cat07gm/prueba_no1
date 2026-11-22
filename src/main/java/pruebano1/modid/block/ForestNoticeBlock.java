package pruebano1.modid.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/**
 * Avisos de papel/metal ("ZONA CLAUSURADA / PELIGRO") pegados en troncos del bosque
 * o tirados en el suelo alrededor de La Cisterna.
 */
public class ForestNoticeBlock extends HorizontalFacingBlock {

    public static final MapCodec<ForestNoticeBlock> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    createSettingsCodec(),
                    Codec.BOOL.fieldOf("wall").forGetter(b -> b.wall)
            ).apply(instance, ForestNoticeBlock::new)
    );

    private static final VoxelShape GROUND_SHAPE = Block.createCuboidShape(1.5D, 0.0D, 1.5D, 14.5D, 0.6D, 14.5D);
    private static final VoxelShape WALL_NORTH = Block.createCuboidShape(2.0D, 1.0D, 15.0D, 14.0D, 15.0D, 16.0D);
    private static final VoxelShape WALL_SOUTH = Block.createCuboidShape(2.0D, 1.0D, 0.0D, 14.0D, 15.0D, 1.0D);
    private static final VoxelShape WALL_EAST = Block.createCuboidShape(0.0D, 1.0D, 2.0D, 1.0D, 15.0D, 14.0D);
    private static final VoxelShape WALL_WEST = Block.createCuboidShape(15.0D, 1.0D, 2.0D, 16.0D, 15.0D, 14.0D);

    private final boolean wall;

    public ForestNoticeBlock(Settings settings, boolean wall) {
        super(settings);
        this.wall = wall;
        this.setDefaultState(this.stateManager.getDefaultState().with(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return CODEC;
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return this.getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (!this.wall) {
            return GROUND_SHAPE;
        }
        return switch (state.get(FACING)) {
            case SOUTH -> WALL_SOUTH;
            case EAST -> WALL_EAST;
            case WEST -> WALL_WEST;
            default -> WALL_NORTH;
        };
    }
}
