package pruebano1.modid.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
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
        Queue<BlockPos> searchQueue = new ArrayDeque<>();
        Map<BlockPos, Integer> hopFromOrigin = new HashMap<>();
        Set<BlockPos> foundLogs = new HashSet<>();

        searchQueue.add(origin);
        hopFromOrigin.put(origin, 0);

        while (!searchQueue.isEmpty() && hopFromOrigin.size() < maxScan) {
            BlockPos cur = searchQueue.poll();
            int hop = hopFromOrigin.get(cur);
            if (hop >= MAX_DISTANCE - 1) {
                continue;
            }
            for (Direction dir : Direction.values()) {
                BlockPos next = cur.offset(dir);
                BlockState nextState = world.getBlockState(next);
                if (PalmLeavesBlock.isTrunkLog(nextState)) {
                    foundLogs.add(next);
                } else if ((nextState.isIn(BlockTags.LEAVES) || nextState.contains(DISTANCE))
                        && !hopFromOrigin.containsKey(next)
                        && hopFromOrigin.size() < maxScan) {
                    hopFromOrigin.put(next, hop + 1);
                    searchQueue.add(next);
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
            for (Direction dir : Direction.values()) {
                BlockPos next = cur.offset(dir);
                if (!hopFromOrigin.containsKey(next) || distFromLog.containsKey(next)) {
                    continue;
                }
                BlockState nextState = world.getBlockState(next);
                if (nextState.contains(DISTANCE)) {
                    distQueue.add(next);
                    distFromLog.put(next, nextDist);
                    if (nextState.get(DISTANCE) != nextDist) {
                        world.setBlockState(next, nextState.with(DISTANCE, nextDist), Block.NOTIFY_ALL);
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
