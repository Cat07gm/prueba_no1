package pruebano1.modid.block;

import com.mojang.serialization.MapCodec;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import pruebano1.modid.ModBlocks;

/** Hojas de palmera con soporte diagonal 3D hacia el tronco. */
public class PalmLeavesBlock extends LeavesBlock {

    public static final MapCodec<PalmLeavesBlock> CODEC = createCodec(PalmLeavesBlock::new);
    private static final int MAX_CANOPY_SCAN = 96;

    public PalmLeavesBlock(Settings settings) {
        super(settings);
    }

    @Override
    public MapCodec<? extends LeavesBlock> getCodec() {
        return CODEC;
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        FluidState fluidState = ctx.getWorld().getFluidState(ctx.getBlockPos());
        BlockState placed = this.getDefaultState()
                .with(PERSISTENT, true)
                .with(WATERLOGGED, fluidState.getFluid() == Fluids.WATER);
        return updatePalmDistance(placed, ctx.getWorld(), ctx.getBlockPos());
    }

    @Override
    protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient() && !oldState.isOf(this)) {
            world.scheduleBlockTick(pos, this, 1);
            schedulePalmNeighbors(world, pos);
        }
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        super.onStateReplaced(state, world, pos, newState, moved);
        if (!world.isClient() && !state.isOf(newState.getBlock())) {
            schedulePalmNeighbors(world, pos);
        }
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        BlockState updated = updatePalmDistance(state, world, pos);
        if (updated != state) {
            world.setBlockState(pos, updated, Block.NOTIFY_ALL);
            schedulePalmNeighbors(world, pos);
        }
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!state.get(PERSISTENT) && state.get(DISTANCE) == MAX_DISTANCE) {
            BlockState immediate = updatePalmDistance(state, world, pos);
            if (immediate.get(DISTANCE) < MAX_DISTANCE) {
                world.setBlockState(pos, immediate, Block.NOTIFY_ALL);
                schedulePalmNeighbors(world, pos);
                return;
            }
            if (healPalmCanopyIfSupported(world, pos)) {
                return;
            }
            dropStacks(state, world, pos);
            world.removeBlock(pos, false);
        }
    }

    public static BlockState updatePalmDistance(BlockState state, WorldAccess world, BlockPos pos) {
        int minDist = MAX_DISTANCE;
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        outer:
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    mutable.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                    int candidate = getPalmNeighborDistance(world.getBlockState(mutable)) + 1;
                    if (candidate < minDist) {
                        minDist = candidate;
                        if (minDist == 1) {
                            break outer;
                        }
                    }
                }
            }
        }
        return state.with(DISTANCE, minDist);
    }

    public static boolean isTrunkLog(BlockState state) {
        return state.isIn(BlockTags.LOGS)
                || state.isOf(ModBlocks.PALM_LOG)
                || state.isOf(ModBlocks.STRIPPED_PALM_LOG)
                || state.isOf(ModBlocks.PALM_WOOD)
                || state.isOf(ModBlocks.STRIPPED_PALM_WOOD)
                || state.isOf(ModBlocks.MANGO_LOG)
                || state.isOf(ModBlocks.STRIPPED_MANGO_LOG)
                || state.isOf(ModBlocks.BANANA_LOG)
                || state.isOf(ModBlocks.STRIPPED_BANANA_LOG)
                || state.isOf(ModBlocks.AGUACATE_LOG)
                || state.isOf(ModBlocks.STRIPPED_AGUACATE_LOG);
    }

    private static int getPalmNeighborDistance(BlockState state) {
        if (isTrunkLog(state)) {
            return 0;
        }
        if (state.contains(DISTANCE)) {
            return state.get(DISTANCE);
        }
        return MAX_DISTANCE;
    }

    /** Notifica también a las hojas diagonales cuando cambia el tronco o una fronda. */
    public static void schedulePalmNeighbors(WorldAccess world, BlockPos center) {
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    mutable.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    BlockState neighbor = world.getBlockState(mutable);
                    if (neighbor.getBlock() instanceof PalmLeavesBlock palmLeaf) {
                        world.scheduleBlockTick(mutable.toImmutable(), palmLeaf, 1);
                    }
                }
            }
        }
    }

    /** Repara copas de palmeras ya generadas con distancia=7 si siguen conectadas a un tronco. */
    private static boolean healPalmCanopyIfSupported(ServerWorld world, BlockPos origin) {
        Queue<BlockPos> searchQueue = new ArrayDeque<>();
        Map<BlockPos, Integer> hopFromOrigin = new HashMap<>();
        Set<BlockPos> foundLogs = new HashSet<>();

        searchQueue.add(origin);
        hopFromOrigin.put(origin, 0);

        while (!searchQueue.isEmpty() && hopFromOrigin.size() < MAX_CANOPY_SCAN) {
            BlockPos cur = searchQueue.poll();
            int hop = hopFromOrigin.get(cur);
            if (hop >= MAX_DISTANCE - 1) {
                continue;
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }
                        BlockPos next = cur.add(dx, dy, dz);
                        BlockState nextState = world.getBlockState(next);
                        if (isTrunkLog(nextState)) {
                            foundLogs.add(next);
                        } else if ((nextState.isIn(BlockTags.LEAVES) || nextState.contains(DISTANCE))
                                && !hopFromOrigin.containsKey(next)
                                && hopFromOrigin.size() < MAX_CANOPY_SCAN) {
                            hopFromOrigin.put(next, hop + 1);
                            searchQueue.add(next);
                        }
                    }
                }
            }
        }

        if (foundLogs.isEmpty()) {
            return false;
        }

        Queue<BlockPos> distQueue = new ArrayDeque<>();
        Map<BlockPos, Integer> distFromLog = new HashMap<>();
        for (BlockPos logPos : foundLogs) {
            distQueue.add(logPos);
            distFromLog.put(logPos, 0);
        }

        while (!distQueue.isEmpty()) {
            BlockPos cur = distQueue.poll();
            int curDist = distFromLog.get(cur);
            if (curDist >= MAX_DISTANCE - 1) {
                continue;
            }
            int nextDist = curDist + 1;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }
                        BlockPos next = cur.add(dx, dy, dz);
                        if (!hopFromOrigin.containsKey(next) || distFromLog.containsKey(next)) {
                            continue;
                        }
                        BlockState nextState = world.getBlockState(next);
                        if (nextState.contains(DISTANCE)) {
                            distFromLog.put(next, nextDist);
                            distQueue.add(next);
                            if (nextState.get(DISTANCE) != nextDist) {
                                world.setBlockState(next, nextState.with(DISTANCE, nextDist), Block.NOTIFY_ALL);
                                schedulePalmNeighbors(world, next);
                            }
                        }
                    }
                }
            }
        }

        BlockState refreshedOrigin = world.getBlockState(origin);
        return refreshedOrigin.contains(DISTANCE) && refreshedOrigin.get(DISTANCE) < MAX_DISTANCE;
    }
}
