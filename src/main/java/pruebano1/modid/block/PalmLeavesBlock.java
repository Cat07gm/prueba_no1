package pruebano1.modid.block;

import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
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
        LongArrayFIFOQueue searchQueue = new LongArrayFIFOQueue();
        Long2IntOpenHashMap hopFromOrigin = new Long2IntOpenHashMap();
        hopFromOrigin.defaultReturnValue(-1);
        LongOpenHashSet foundLogs = new LongOpenHashSet();
        BlockPos.Mutable mutable = new BlockPos.Mutable();

        long originKey = origin.asLong();
        searchQueue.enqueue(originKey);
        hopFromOrigin.put(originKey, 0);

        while (!searchQueue.isEmpty() && hopFromOrigin.size() < MAX_CANOPY_SCAN) {
            long curKey = searchQueue.dequeueLong();
            int hop = hopFromOrigin.get(curKey);
            if (hop >= MAX_DISTANCE - 1) {
                continue;
            }
            int cx = BlockPos.unpackLongX(curKey);
            int cy = BlockPos.unpackLongY(curKey);
            int cz = BlockPos.unpackLongZ(curKey);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }
                        int nx = cx + dx;
                        int ny = cy + dy;
                        int nz = cz + dz;
                        mutable.set(nx, ny, nz);
                        BlockState nextState = world.getBlockState(mutable);
                        if (isTrunkLog(nextState)) {
                            foundLogs.add(BlockPos.asLong(nx, ny, nz));
                        } else if ((nextState.isIn(BlockTags.LEAVES) || nextState.contains(DISTANCE))
                                && hopFromOrigin.size() < MAX_CANOPY_SCAN) {
                            long nextKey = BlockPos.asLong(nx, ny, nz);
                            if (hopFromOrigin.get(nextKey) < 0) {
                                hopFromOrigin.put(nextKey, hop + 1);
                                searchQueue.enqueue(nextKey);
                            }
                        }
                    }
                }
            }
        }

        if (foundLogs.isEmpty()) {
            return false;
        }

        LongArrayFIFOQueue distQueue = new LongArrayFIFOQueue();
        Long2IntOpenHashMap distFromLog = new Long2IntOpenHashMap();
        distFromLog.defaultReturnValue(-1);
        LongIterator logIt = foundLogs.iterator();
        while (logIt.hasNext()) {
            long logKey = logIt.nextLong();
            distQueue.enqueue(logKey);
            distFromLog.put(logKey, 0);
        }

        while (!distQueue.isEmpty()) {
            long curKey = distQueue.dequeueLong();
            int curDist = distFromLog.get(curKey);
            if (curDist >= MAX_DISTANCE - 1) {
                continue;
            }
            int nextDist = curDist + 1;
            int cx = BlockPos.unpackLongX(curKey);
            int cy = BlockPos.unpackLongY(curKey);
            int cz = BlockPos.unpackLongZ(curKey);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }
                        int nx = cx + dx;
                        int ny = cy + dy;
                        int nz = cz + dz;
                        long nextKey = BlockPos.asLong(nx, ny, nz);
                        if (hopFromOrigin.get(nextKey) < 0 || distFromLog.get(nextKey) >= 0) {
                            continue;
                        }
                        mutable.set(nx, ny, nz);
                        BlockState nextState = world.getBlockState(mutable);
                        if (nextState.contains(DISTANCE)) {
                            distFromLog.put(nextKey, nextDist);
                            distQueue.enqueue(nextKey);
                            if (nextState.get(DISTANCE) != nextDist) {
                                BlockPos imm = mutable.toImmutable();
                                world.setBlockState(imm, nextState.with(DISTANCE, nextDist), Block.NOTIFY_ALL);
                                schedulePalmNeighbors(world, imm);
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
