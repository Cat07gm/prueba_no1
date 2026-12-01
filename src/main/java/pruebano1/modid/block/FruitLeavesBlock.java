package pruebano1.modid.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;

/** Bloque o entidad de bloque personalizada. */
public class FruitLeavesBlock extends LeavesBlock {

    public static final BooleanProperty RIPE = BooleanProperty.of("ripe");
    public static final MapCodec<FruitLeavesBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.INT.optionalFieldOf("fruit_kind", 0).forGetter(b -> b.fruitKind),
            createSettingsCodec()
    ).apply(instance, FruitLeavesBlock::new));

    private final int fruitKind;

    public FruitLeavesBlock(int fruitKind, Settings settings) {
        super(settings);
        this.fruitKind = fruitKind;
        this.setDefaultState(this.getDefaultState().with(RIPE, true));
    }

    @Override
    public MapCodec<? extends LeavesBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(RIPE);
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return super.hasRandomTicks(state) || !state.get(RIPE);
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        super.randomTick(state, world, pos, random);
        if (!state.get(RIPE) && random.nextInt(5) == 0 && world.getBlockState(pos).isOf(this)) {
            world.setBlockState(pos, world.getBlockState(pos).with(RIPE, true), Block.NOTIFY_LISTENERS);
        }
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
            world.setBlockState(pos, state.with(RIPE, false), Block.NOTIFY_LISTENERS);
        }
        return ActionResult.SUCCESS;
    }
}
