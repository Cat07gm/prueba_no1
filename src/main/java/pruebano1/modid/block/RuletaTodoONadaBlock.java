package pruebano1.modid.block;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlockEntities;

/**
 * Mesa interactiva de "Ruleta de Todo o Nada" en el Casino Draftea.
 * Al hacer clic derecho abre la pantalla de Doble o Nada individual o Bote PvP entre MoMos.
 */
public class RuletaTodoONadaBlock extends HorizontalFacingBlock implements BlockEntityProvider {

    public static final MapCodec<RuletaTodoONadaBlock> CODEC = createCodec(RuletaTodoONadaBlock::new);
    private static final VoxelShape SHAPE = Block.createCuboidShape(0.0D, 0.0D, 0.0D, 16.0D, 14.0D, 16.0D);

    public RuletaTodoONadaBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState().with(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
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
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new RuletaTodoONadaBlockEntity(pos, state);
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (type != ModBlockEntities.RULETA_TODO_O_NADA) {
            return null;
        }
        return world.isClient()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<RuletaTodoONadaBlockEntity>) (w, p, s, be) -> be.clientTick()
                : (BlockEntityTicker<T>) (BlockEntityTicker<RuletaTodoONadaBlockEntity>) (w, p, s, be) -> be.serverTick((ServerWorld) w);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient() && player instanceof ServerPlayerEntity serverPlayer) {
            if (world.getBlockEntity(pos) instanceof RuletaTodoONadaBlockEntity roulette) {
                ServerPlayNetworking.send(serverPlayer, roulette.buildOpenPayload(true));
            }
        }
        return ActionResult.SUCCESS;
    }
}
