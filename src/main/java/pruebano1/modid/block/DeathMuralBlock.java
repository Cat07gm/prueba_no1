package pruebano1.modid.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.world.DeathMuralState;

/**
 * Tótem publicitario vertical del Mural de Muertes en la Torre ADN.
 * Ocupa 1 bloque en el pedestal (y = base) y 3x3 bloques de pantalla arriba (y = base + 1..3).
 * Clic derecho en cualquier parte del tótem abre el registro completo de bajas.
 */
public class DeathMuralBlock extends HorizontalFacingBlock implements BlockEntityProvider {

    public static final MapCodec<DeathMuralBlock> CODEC = createCodec(DeathMuralBlock::new);

    public static final BooleanProperty CONTROLLER = BooleanProperty.of("controller");
    public static final IntProperty PART_Y = IntProperty.of("part_y", 0, 3);

    private static final VoxelShape SHAPE_PEDESTAL_NS = Block.createCuboidShape(2.0D, 0.0D, 5.0D, 14.0D, 16.0D, 11.0D);
    private static final VoxelShape SHAPE_PEDESTAL_EW = Block.createCuboidShape(5.0D, 0.0D, 2.0D, 11.0D, 16.0D, 14.0D);
    private static final VoxelShape SHAPE_CABINET_NS = Block.createCuboidShape(0.0D, 0.0D, 5.0D, 16.0D, 16.0D, 11.0D);
    private static final VoxelShape SHAPE_CABINET_EW = Block.createCuboidShape(5.0D, 0.0D, 0.0D, 11.0D, 16.0D, 16.0D);

    private static final ThreadLocal<Boolean> CLEARING_TOTEM = ThreadLocal.withInitial(() -> false);

    public DeathMuralBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FACING, Direction.EAST)
                .with(CONTROLLER, true)
                .with(PART_Y, 0));
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, CONTROLLER, PART_Y);
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.INVISIBLE;
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        return this.getDefaultState()
                .with(FACING, ctx.getHorizontalPlayerFacing().getOpposite())
                .with(CONTROLLER, true)
                .with(PART_Y, 0);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        Direction facing = state.get(FACING);
        boolean eastWest = facing == Direction.EAST || facing == Direction.WEST;
        if (state.get(PART_Y) == 0) {
            return eastWest ? SHAPE_PEDESTAL_EW : SHAPE_PEDESTAL_NS;
        }
        return eastWest ? SHAPE_CABINET_EW : SHAPE_CABINET_NS;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return getOutlineShape(state, world, pos, context);
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return state.get(CONTROLLER) ? new DeathMuralBlockEntity(pos, state) : null;
    }

    public static void placeTotemStructure(ServerWorld world, BlockPos basePos, Direction facing) {
        Direction side = facing.rotateYCounterclockwise();
        BlockState baseState = world.getBlockState(basePos).getBlock() instanceof DeathMuralBlock b
                ? b.getDefaultState()
                : pruebano1.modid.ModBlocks.DEATH_MURAL.getDefaultState();
        world.setBlockState(basePos, baseState
                .with(FACING, facing)
                .with(CONTROLLER, true)
                .with(PART_Y, 0), Block.NOTIFY_ALL);

        for (int dy = 1; dy <= 3; dy++) {
            for (int dc = -1; dc <= 1; dc++) {
                BlockPos cell = basePos.offset(side, dc).up(dy);
                world.setBlockState(cell, baseState
                        .with(FACING, facing)
                        .with(CONTROLLER, false)
                        .with(PART_Y, dy), Block.NOTIFY_ALL);
            }
        }
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);
        if (!world.isClient() && world instanceof ServerWorld serverWorld && state.get(CONTROLLER)) {
            Direction facing = state.get(FACING);
            Direction side = facing.rotateYCounterclockwise();
            for (int dy = 1; dy <= 3; dy++) {
                for (int dc = -1; dc <= 1; dc++) {
                    BlockPos cell = pos.offset(side, dc).up(dy);
                    if (world.getBlockState(cell).isReplaceable()) {
                        world.setBlockState(cell, state
                                .with(CONTROLLER, false)
                                .with(PART_Y, dy), Block.NOTIFY_ALL);
                    }
                }
            }
            if (serverWorld.getRegistryKey() == World.OVERWORLD
                    && world.getBlockEntity(pos) instanceof DeathMuralBlockEntity muralEntity) {
                muralEntity.updateFromState(DeathMuralState.get(serverWorld));
            }
        }
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        super.onStateReplaced(state, world, pos, newState, moved);
        if (!world.isClient() && !newState.isOf(this) && !CLEARING_TOTEM.get()) {
            CLEARING_TOTEM.set(true);
            try {
                Direction facing = state.get(FACING);
                Direction side = facing.rotateYCounterclockwise();
                for (int dy = -3; dy <= 3; dy++) {
                    for (int dc = -2; dc <= 2; dc++) {
                        BlockPos scan = pos.offset(side, dc).up(dy);
                        if (scan.equals(pos)) {
                            continue;
                        }
                        BlockState targetState = world.getBlockState(scan);
                        if (targetState.isOf(this) && targetState.get(FACING) == facing) {
                            world.setBlockState(scan, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
                        }
                    }
                }
            } finally {
                CLEARING_TOTEM.set(false);
            }
        }
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, net.minecraft.entity.player.PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient() && player instanceof ServerPlayerEntity serverPlayer) {
            DeathMuralState.openMuralFor(serverPlayer);
        }
        return ActionResult.SUCCESS;
    }
}
