package pruebano1.modid.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import pruebano1.modid.world.CisternaPiece;
import pruebano1.modid.world.CisternaStructure;
import pruebano1.modid.world.CisternaWorldState;

/**
 * Tapa azul metálica 3×3 en el centro de la cancha de fútbol que da acceso a "La Cisterna".
 * Permanece cerrada como una única cubierta unificada hasta que el jugador hace clic derecho
 * sobre ella para abrir el pozo hacia la cámara de recepción y el camino en espiral subterráneo.
 */
public class CisternaHatchBlock extends Block {

    public enum HatchPart implements StringIdentifiable {
        SINGLE("single"),
        NW("nw"),
        N("n"),
        NE("ne"),
        W("w"),
        CENTER("center"),
        E("e"),
        SW("sw"),
        S("s"),
        SE("se");

        private final String name;

        HatchPart(String name) {
            this.name = name;
        }

        @Override
        public String asString() {
            return this.name;
        }

        public static HatchPart fromGridOffset(int dx, int dz) {
            if (dx == -1 && dz == -1) return NW;
            if (dx == 0 && dz == -1) return N;
            if (dx == 1 && dz == -1) return NE;
            if (dx == -1 && dz == 0) return W;
            if (dx == 0 && dz == 0) return CENTER;
            if (dx == 1 && dz == 0) return E;
            if (dx == -1 && dz == 1) return SW;
            if (dx == 0 && dz == 1) return S;
            if (dx == 1 && dz == 1) return SE;
            return SINGLE;
        }
    }

    public static final MapCodec<CisternaHatchBlock> CODEC = createCodec(CisternaHatchBlock::new);
    public static final BooleanProperty OPEN = Properties.OPEN;
    public static final EnumProperty<HatchPart> PART = EnumProperty.of("part", HatchPart.class);

    private static final VoxelShape CLOSED_SHAPE = Block.createCuboidShape(0.0D, 12.0D, 0.0D, 16.0D, 16.0D, 16.0D);
    private static final VoxelShape OPEN_NORTH_SHAPE = Block.createCuboidShape(0.0D, 12.0D, 0.0D, 16.0D, 16.0D, 3.0D);
    private static final VoxelShape OPEN_SOUTH_SHAPE = Block.createCuboidShape(0.0D, 12.0D, 14.0D, 16.0D, 16.0D, 16.0D);
    private static final VoxelShape OPEN_WEST_SHAPE = Block.createCuboidShape(0.0D, 12.0D, 0.0D, 2.0D, 16.0D, 16.0D);
    private static final VoxelShape OPEN_EAST_SHAPE = Block.createCuboidShape(14.0D, 12.0D, 0.0D, 16.0D, 16.0D, 16.0D);
    private static final VoxelShape OPEN_SW_SHAPE = VoxelShapes.union(OPEN_SOUTH_SHAPE, OPEN_WEST_SHAPE);
    private static final VoxelShape OPEN_SE_SHAPE = VoxelShapes.union(OPEN_SOUTH_SHAPE, OPEN_EAST_SHAPE);
    private static final VoxelShape OPEN_SINGLE_SHAPE = Block.createCuboidShape(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 3.0D);

    public CisternaHatchBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(OPEN, false)
                .with(PART, HatchPart.SINGLE));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(OPEN, PART);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (!state.get(OPEN)) {
            return CLOSED_SHAPE;
        }
        return switch (state.get(PART)) {
            case CENTER -> VoxelShapes.empty();
            case NW, N, NE -> OPEN_NORTH_SHAPE;
            case W -> OPEN_WEST_SHAPE;
            case E -> OPEN_EAST_SHAPE;
            case S -> OPEN_SOUTH_SHAPE;
            case SW -> OPEN_SW_SHAPE;
            case SE -> OPEN_SE_SHAPE;
            case SINGLE -> OPEN_SINGLE_SHAPE;
        };
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(OPEN) ? VoxelShapes.empty() : CLOSED_SHAPE;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world.isClient() || !(world instanceof ServerWorld serverWorld)) {
            return ActionResult.SUCCESS;
        }

        if (state.get(OPEN)) {
            player.sendMessage(
                    Text.literal("La entrada a La Cisterna ya está abierta. Baja por la espiral.")
                            .formatted(Formatting.AQUA),
                    true
            );
            return ActionResult.SUCCESS;
        }

        CisternaStructure.CisternaAnchor anchor = CisternaStructure.getOrResolveUniqueAnchor(serverWorld);
        boolean matchesStructure = anchor != null
                && pos.getY() == anchor.baseY()
                && Math.abs(anchor.centerX() - pos.getX()) <= 2
                && Math.abs(anchor.centerZ() - pos.getZ()) <= 2;

        int hatchCenterX;
        int hatchCenterZ;
        int openedCount = 0;

        if (matchesStructure) {
            hatchCenterX = anchor.centerX();
            hatchCenterZ = anchor.centerZ();
            CisternaPiece.placeCenterHatch(serverWorld, hatchCenterX, anchor.baseY(), hatchCenterZ, true);
            openedCount = 9;
            BlockPos.Mutable shaftPos = new BlockPos.Mutable();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int dy = 1; dy <= 8; dy++) {
                        shaftPos.set(hatchCenterX + dx, anchor.baseY() - dy, hatchCenterZ + dz);
                        BlockState belowState = serverWorld.getBlockState(shaftPos);
                        if (!belowState.isAir() && !belowState.isOf(Blocks.WATER) && !belowState.isOf(Blocks.LADDER)) {
                            serverWorld.setBlockState(shaftPos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                        }
                    }
                }
            }
        } else {
            int minOpenedX = Integer.MAX_VALUE;
            int maxOpenedX = Integer.MIN_VALUE;
            int minOpenedZ = Integer.MAX_VALUE;
            int maxOpenedZ = Integer.MIN_VALUE;
            BlockPos.Mutable scan = new BlockPos.Mutable();
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    scan.set(pos.getX() + dx, pos.getY(), pos.getZ() + dz);
                    BlockState target = serverWorld.getBlockState(scan);
                    if (target.isOf(this) && !target.get(OPEN)) {
                        openedCount++;
                        minOpenedX = Math.min(minOpenedX, scan.getX());
                        maxOpenedX = Math.max(maxOpenedX, scan.getX());
                        minOpenedZ = Math.min(minOpenedZ, scan.getZ());
                        maxOpenedZ = Math.max(maxOpenedZ, scan.getZ());
                    }
                }
            }
            hatchCenterX = (openedCount > 0) ? (minOpenedX + maxOpenedX) / 2 : pos.getX();
            hatchCenterZ = (openedCount > 0) ? (minOpenedZ + maxOpenedZ) / 2 : pos.getZ();
            boolean manualGrid3x3 = openedCount == 9 && (maxOpenedX - minOpenedX) == 2 && (maxOpenedZ - minOpenedZ) == 2;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    scan.set(pos.getX() + dx, pos.getY(), pos.getZ() + dz);
                    BlockState target = serverWorld.getBlockState(scan);
                    if (target.isOf(this) && !target.get(OPEN)) {
                        HatchPart part = manualGrid3x3
                                ? HatchPart.fromGridOffset(scan.getX() - hatchCenterX, scan.getZ() - hatchCenterZ)
                                : target.get(PART);
                        serverWorld.setBlockState(scan, target.with(OPEN, true).with(PART, part), Block.NOTIFY_ALL);
                        for (int dy = 1; dy <= 8; dy++) {
                            BlockPos below = scan.down(dy);
                            BlockState belowState = serverWorld.getBlockState(below);
                            if (!belowState.isAir() && !belowState.isOf(Blocks.WATER) && !belowState.isOf(Blocks.LADDER)) {
                                serverWorld.setBlockState(below, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                            }
                        }
                    }
                }
            }
        }

        if (openedCount > 0) {
            ServerWorld overworld = serverWorld.getServer().getOverworld();
            if (overworld != null) {
                CisternaWorldState cState = CisternaWorldState.get(overworld);
                cState.setHatchRevealed(true);
                cState.setHatchOpened(true);
            }

            if (matchesStructure || openedCount >= 4) {
                // Construir/asegurar la escalera de mano continua desde la cámara de recepción hasta baseY-1
                int ladderBottomY = CisternaPiece.computeTopRampY(pos.getY()) + 1;
                int ladderTopY = pos.getY() - 1;
                BlockState backing = Blocks.BLUE_CONCRETE.getDefaultState();
                BlockState ladder = Blocks.LADDER.getDefaultState().with(net.minecraft.block.LadderBlock.FACING, Direction.NORTH);
                for (int y = ladderBottomY; y <= ladderTopY; y++) {
                    serverWorld.setBlockState(new BlockPos(hatchCenterX, y, hatchCenterZ + 2), backing, Block.NOTIFY_ALL);
                    serverWorld.setBlockState(new BlockPos(hatchCenterX, y, hatchCenterZ + 1), ladder, Block.NOTIFY_ALL);
                }
            }

            serverWorld.playSound(
                    null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                    SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN, SoundCategory.BLOCKS, 1.4F, 0.65F
            );
            serverWorld.playSound(
                    null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                    SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.BLOCKS, 0.85F, 0.55F
            );
            serverWorld.spawnParticles(
                    ParticleTypes.SPLASH,
                    pos.getX() + 0.5D, pos.getY() + 0.4D, pos.getZ() + 0.5D,
                    36, 1.1D, 0.35D, 1.1D, 0.08D
            );
            serverWorld.spawnParticles(
                    ParticleTypes.SOUL_FIRE_FLAME,
                    pos.getX() + 0.5D, pos.getY() + 0.2D, pos.getZ() + 0.5D,
                    18, 0.9D, 0.25D, 0.9D, 0.02D
            );

            Text openMsg = Text.literal("[La Cisterna] ").formatted(Formatting.DARK_AQUA)
                    .append(Text.literal("Se ha abierto la tapa azul de la cancha. Desciende por el camino en espiral hasta el fondo.")
                            .formatted(Formatting.AQUA));
            serverWorld.getPlayers(p -> p.getBlockPos().isWithinDistance(pos, 160.0D))
                    .forEach(p -> p.sendMessage(openMsg, false));
        }

        return ActionResult.SUCCESS;
    }
}
