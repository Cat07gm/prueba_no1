package pruebano1.modid.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.EntityShapeContext;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import pruebano1.modid.ModItem;
import pruebano1.modid.entity.AntiLonTerryEntity;
import pruebano1.modid.world.AntiLonTerryDungeonManager;

import java.util.function.Predicate;

/**
 * Campo de Fuerza Dimensional que encapsula la explanada principal durante el combate contra Anti Lon Terry.
 * - Modo creativo/colocable ({@code DUNGEON_BARRIER = false}): bloque sólido visible y animado.
 * - Modo barrera de dungeon ({@code DUNGEON_BARRIER = true}): completamente invisible salvo para el renderizador
 *   de proximidad al acercarse a un borde; colisión unidireccional que permite entrar desde el parkour pero
 *   impide por completo salir o caer al vacío una vez dentro.
 */
public class AntiForceFieldBlock extends Block {

    public static final MapCodec<AntiForceFieldBlock> CODEC = createCodec(AntiForceFieldBlock::new);
    public static final BooleanProperty DUNGEON_BARRIER = BooleanProperty.of("dungeon_barrier");

    /** Puente seguro cliente-servidor inicializado por AntiForceFieldRenderer en el cliente. */
    public static volatile Predicate<PlayerEntity> clientCollisionPredicate = null;

    public AntiForceFieldBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(DUNGEON_BARRIER, false));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(DUNGEON_BARRIER);
    }

    public static int luminanceForState(BlockState state) {
        return state.get(DUNGEON_BARRIER) ? 0 : 10;
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return state.get(DUNGEON_BARRIER) ? BlockRenderType.INVISIBLE : BlockRenderType.MODEL;
    }

    @Override
    protected boolean isTransparent(BlockState state) {
        return true;
    }

    @Override
    protected float getAmbientOcclusionLightLevel(BlockState state, BlockView world, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected boolean isSideInvisible(BlockState state, BlockState stateFrom, Direction direction) {
        if (state.get(DUNGEON_BARRIER)) {
            return true;
        }
        return stateFrom.isOf(this) || super.isSideInvisible(state, stateFrom, direction);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (!state.get(DUNGEON_BARRIER)) {
            return VoxelShapes.fullCube();
        }
        return context.isHolding(ModItem.LUPA) ? VoxelShapes.fullCube() : VoxelShapes.empty();
    }

    @Override
    protected VoxelShape getRaycastShape(BlockState state, BlockView world, BlockPos pos) {
        return state.get(DUNGEON_BARRIER) ? VoxelShapes.empty() : super.getRaycastShape(state, world, pos);
    }

    @Override
    protected VoxelShape getCameraCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(DUNGEON_BARRIER) ? VoxelShapes.empty() : super.getCameraCollisionShape(state, world, pos, context);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (!state.get(DUNGEON_BARRIER)) {
            return VoxelShapes.fullCube();
        }
        if (context instanceof EntityShapeContext entityContext) {
            Entity entity = entityContext.getEntity();
            if (entity instanceof net.minecraft.entity.projectile.thrown.EnderPearlEntity) {
                return VoxelShapes.fullCube();
            }
            if (entity instanceof AntiLonTerryEntity antiBoss) {
                return (antiBoss.isVanished() || antiBoss.getPhase() >= 3)
                        ? VoxelShapes.empty()
                        : VoxelShapes.fullCube();
            }
            if (entity instanceof ProjectileEntity) {
                return VoxelShapes.empty();
            }
            if (entity instanceof PlayerEntity player) {
                if (player.isSpectator()) {
                    return VoxelShapes.empty();
                }
                if (player.getWorld().isClient()) {
                    Predicate<PlayerEntity> clientCheck = clientCollisionPredicate;
                    return (clientCheck != null && clientCheck.test(player))
                            ? VoxelShapes.fullCube()
                            : VoxelShapes.empty();
                }
                return AntiLonTerryDungeonManager.shouldCollideWithBarrier(player)
                        ? VoxelShapes.fullCube()
                        : VoxelShapes.empty();
            }
        }
        return VoxelShapes.empty();
    }
}
