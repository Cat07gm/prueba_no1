package pruebano1.modid.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ai.pathing.NavigationType;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import org.jetbrains.annotations.Nullable;

/**
 * Cabezal decorativo de poste eléctrico de aldea: incluye cruceta con dos aisladores para cableado aéreo
 * y luminaria cálida hacia la calle. No tiene ticker para mantener FPS altos en equipos de bajos recursos.
 */
public class VillageLightPoleTopBlock extends BlockWithEntity {

    public static final MapCodec<VillageLightPoleTopBlock> CODEC = createCodec(VillageLightPoleTopBlock::new);
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;

    private static final VoxelShape POST_CORE = Block.createCuboidShape(6.0D, 0.0D, 6.0D, 10.0D, 14.0D, 10.0D);
    private static final VoxelShape SHAPE_NORTH = VoxelShapes.union(
            POST_CORE,
            Block.createCuboidShape(7.0D, 10.0D, 0.0D, 9.0D, 13.0D, 16.0D),
            Block.createCuboidShape(5.5D, 5.0D, 1.0D, 10.5D, 10.0D, 6.0D)
    );
    private static final VoxelShape SHAPE_SOUTH = VoxelShapes.union(
            POST_CORE,
            Block.createCuboidShape(7.0D, 10.0D, 0.0D, 9.0D, 13.0D, 16.0D),
            Block.createCuboidShape(5.5D, 5.0D, 10.0D, 10.5D, 10.0D, 15.0D)
    );
    private static final VoxelShape SHAPE_WEST = VoxelShapes.union(
            POST_CORE,
            Block.createCuboidShape(0.0D, 10.0D, 7.0D, 16.0D, 13.0D, 9.0D),
            Block.createCuboidShape(1.0D, 5.0D, 5.5D, 6.0D, 10.0D, 10.5D)
    );
    private static final VoxelShape SHAPE_EAST = VoxelShapes.union(
            POST_CORE,
            Block.createCuboidShape(0.0D, 10.0D, 7.0D, 16.0D, 13.0D, 9.0D),
            Block.createCuboidShape(10.0D, 5.0D, 5.5D, 15.0D, 10.0D, 10.5D)
    );

    public VillageLightPoleTopBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState().with(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        return this.getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return switch (state.get(FACING)) {
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            case EAST -> SHAPE_EAST;
            default -> SHAPE_NORTH;
        };
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return POST_CORE;
    }

    @Override
    protected boolean canPathfindThrough(BlockState state, NavigationType type) {
        return false;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new VillagePoleTopBlockEntity(pos, state);
    }
}
