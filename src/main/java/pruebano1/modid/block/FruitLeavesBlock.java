package pruebano1.modid.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;

/** Hojas de árboles frutales donde solo ciertos bloques del follaje producen fruto. */
public class FruitLeavesBlock extends LeavesBlock {

    public static final BooleanProperty FRUITING = BooleanProperty.of("fruiting");
    public static final BooleanProperty RIPE = BooleanProperty.of("ripe");

    public static final MapCodec<FruitLeavesBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.INT.optionalFieldOf("fruit_kind", 0).forGetter(b -> b.fruitKind),
            createSettingsCodec()
    ).apply(instance, FruitLeavesBlock::new));

    private final int fruitKind;

    public FruitLeavesBlock(int fruitKind, Settings settings) {
        super(settings);
        this.fruitKind = fruitKind;
        this.setDefaultState(this.getDefaultState().with(FRUITING, false).with(RIPE, false));
    }

    @Override
    public MapCodec<? extends LeavesBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(FRUITING, RIPE);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState base = super.getPlacementState(ctx);
        return base == null ? null : base.with(FRUITING, true).with(RIPE, true);
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return super.hasRandomTicks(state)
                || (state.get(FRUITING) && !state.get(RIPE))
                || (!state.get(FRUITING) && state.get(RIPE));
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        // Migrar árboles antiguos donde todas las hojas tenían ripe=true sin propiedad fruiting
        if (!state.get(FRUITING) && state.get(RIPE)) {
            boolean keepFruit = shouldLegacyLeafKeepFruit(world, pos);
            BlockState migrated = state.with(FRUITING, keepFruit).with(RIPE, keepFruit);
            world.setBlockState(pos, migrated, Block.NOTIFY_LISTENERS);
            state = migrated;
        }

        if (!state.get(PERSISTENT) && state.get(DISTANCE) == MAX_DISTANCE && healFruitCanopyIfSupported(world, pos)) {
            tryRegrowFruitingLeaf(world, pos, random);
            return;
        }
        super.randomTick(state, world, pos, random);
        tryRegrowFruitingLeaf(world, pos, random);
    }

    private void tryRegrowFruitingLeaf(ServerWorld world, BlockPos pos, Random random) {
        BlockState cur = world.getBlockState(pos);
        if (cur.isOf(this) && cur.get(FRUITING) && !cur.get(RIPE) && random.nextInt(5) == 0) {
            world.setBlockState(pos, cur.with(RIPE, true), Block.NOTIFY_LISTENERS);
        }
    }

    private static boolean shouldLegacyLeafKeepFruit(ServerWorld world, BlockPos pos) {
        boolean hasAirExposure = false;
        for (Direction dir : Direction.values()) {
            if (world.getBlockState(pos.offset(dir)).isAir()) {
                hasAirExposure = true;
                break;
            }
        }
        if (!hasAirExposure) {
            return false;
        }
        long h = MathHelper.hashCode(pos);
        return Math.floorMod(h, 4) == 0; // ~25% de las hojas exteriores conservan fruto
    }

    /** Repara hojas frutales generadas previamente con distance=7 si siguen unidas a un tronco. */
    private static boolean healFruitCanopyIfSupported(ServerWorld world, BlockPos origin) {
        final int maxScan = 96;
        LongArrayFIFOQueue searchQueue = new LongArrayFIFOQueue();
        Long2IntOpenHashMap hopFromOrigin = new Long2IntOpenHashMap();
        hopFromOrigin.defaultReturnValue(-1);
        LongOpenHashSet foundLogs = new LongOpenHashSet();
        BlockPos.Mutable mutable = new BlockPos.Mutable();

        long originKey = origin.asLong();
        searchQueue.enqueue(originKey);
        hopFromOrigin.put(originKey, 0);

        while (!searchQueue.isEmpty() && hopFromOrigin.size() < maxScan) {
            long curKey = searchQueue.dequeueLong();
            int hop = hopFromOrigin.get(curKey);
            if (hop >= MAX_DISTANCE - 1) {
                continue;
            }
            int cx = BlockPos.unpackLongX(curKey);
            int cy = BlockPos.unpackLongY(curKey);
            int cz = BlockPos.unpackLongZ(curKey);
            for (Direction dir : Direction.values()) {
                int nx = cx + dir.getOffsetX();
                int ny = cy + dir.getOffsetY();
                int nz = cz + dir.getOffsetZ();
                mutable.set(nx, ny, nz);
                BlockState nextState = world.getBlockState(mutable);
                if (PalmLeavesBlock.isTrunkLog(nextState)) {
                    foundLogs.add(BlockPos.asLong(nx, ny, nz));
                } else if ((nextState.isIn(BlockTags.LEAVES) || nextState.contains(DISTANCE))
                        && hopFromOrigin.size() < maxScan) {
                    long nextKey = BlockPos.asLong(nx, ny, nz);
                    if (hopFromOrigin.get(nextKey) < 0) {
                        hopFromOrigin.put(nextKey, hop + 1);
                        searchQueue.enqueue(nextKey);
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
            for (Direction dir : Direction.values()) {
                int nx = cx + dir.getOffsetX();
                int ny = cy + dir.getOffsetY();
                int nz = cz + dir.getOffsetZ();
                long nextKey = BlockPos.asLong(nx, ny, nz);
                if (hopFromOrigin.get(nextKey) < 0 || distFromLog.get(nextKey) >= 0) {
                    continue;
                }
                mutable.set(nx, ny, nz);
                BlockState nextState = world.getBlockState(mutable);
                if (nextState.contains(DISTANCE)) {
                    distQueue.enqueue(nextKey);
                    distFromLog.put(nextKey, nextDist);
                    if (nextState.get(DISTANCE) != nextDist) {
                        world.setBlockState(mutable.toImmutable(), nextState.with(DISTANCE, nextDist), Block.NOTIFY_ALL);
                    }
                }
            }
        }

        BlockState refreshed = world.getBlockState(origin);
        return refreshed.contains(DISTANCE) && refreshed.get(DISTANCE) < MAX_DISTANCE;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!state.get(RIPE)) {
            return ActionResult.PASS;
        }
        if (!world.isClient()) {
            Item dropItem = switch (this.fruitKind) {
                case 0 -> ModItem.MANGO;
                case 1 -> ModItem.BANANA;
                default -> world.getRandom().nextFloat() < 0.40F ? ModItem.LIMON : ModItem.AGUACATE;
            };
            Block.dropStack(world, pos, hit.getSide(), new ItemStack(dropItem, 1 + world.getRandom().nextInt(2)));
            world.playSound(null, pos, SoundEvents.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES, SoundCategory.BLOCKS, 0.9F, 1.05F);
            world.setBlockState(pos, state.with(FRUITING, true).with(RIPE, false), Block.NOTIFY_LISTENERS);
        }
        return ActionResult.SUCCESS;
    }
}
