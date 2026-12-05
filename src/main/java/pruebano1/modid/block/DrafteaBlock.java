package pruebano1.modid.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldEvents;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.ModSounds;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.LupaAnalysisHelper;
import pruebano1.modid.world.ModAdvancements;

import java.util.UUID;

/** Bloque o entidad de bloque personalizada. */
public class DrafteaBlock extends HorizontalFacingBlock implements BlockEntityProvider {

    public static final MapCodec<DrafteaBlock> CODEC = createCodec(DrafteaBlock::new);

    public static final EnumProperty<DoubleBlockHalf> HALF = Properties.DOUBLE_BLOCK_HALF;

    /** Método auxiliar del módulo. */
    private static final int[] SPIN_DELAYS = {
            2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2,
            3, 3, 3, 3,
            4, 4,
            5, 5, 5,
            6, 7, 8
    };

    /** 0 = en reposo; 1..N = paso actual del giro (solo se usa en la mitad inferior). */
    public static final IntProperty SPIN = IntProperty.of("spin", 0, SPIN_DELAYS.length);

    /** Método auxiliar del módulo. */
    private static final int[] REEL_STOP_STEPS = {SPIN_DELAYS.length - 6, SPIN_DELAYS.length - 3, SPIN_DELAYS.length};

    private static final VoxelShape SHAPE = Block.createCuboidShape(1.0D, 0.0D, 1.0D, 15.0D, 16.0D, 15.0D);

    public DrafteaBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(HALF, DoubleBlockHalf.LOWER)
                .with(SPIN, 0));
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, SPIN);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    // Colocación y ruptura de las dos mitades (mismo esquema que una puerta)

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockPos pos = ctx.getBlockPos();
        World world = ctx.getWorld();
        if (pos.getY() < world.getTopYInclusive() && world.getBlockState(pos.up()).canReplace(ctx)) {
            return this.getDefaultState()
                    .with(FACING, ctx.getHorizontalPlayerFacing().getOpposite())
                    .with(HALF, DoubleBlockHalf.LOWER);
        }
        return null;
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        world.setBlockState(pos.up(), state.with(HALF, DoubleBlockHalf.UPPER).with(SPIN, 0), Block.NOTIFY_ALL);
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        if (state.get(HALF) == DoubleBlockHalf.UPPER) {
            BlockState below = world.getBlockState(pos.down());
            return below.isOf(this) && below.get(HALF) == DoubleBlockHalf.LOWER;
        }
        return super.canPlaceAt(state, world, pos);
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView,
                                                   BlockPos pos, Direction direction, BlockPos neighborPos,
                                                   BlockState neighborState, Random random) {
        DoubleBlockHalf half = state.get(HALF);
        boolean towardsPartner = (half == DoubleBlockHalf.LOWER) == (direction == Direction.UP);
        if (direction.getAxis() == Direction.Axis.Y && towardsPartner) {
            if (neighborState.isOf(Blocks.VOID_AIR)) {
                return state;
            }
            // Si la otra mitad desapareció, esta también se quita
            if (!neighborState.isOf(this) || neighborState.get(HALF) == half) {
                return Blocks.AIR.getDefaultState();
            }
        }
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient()) {
            boolean upper = state.get(HALF) == DoubleBlockHalf.UPPER;
            BlockPos otherPos = upper ? pos.down() : pos.up();
            BlockState other = world.getBlockState(otherPos);
            if (other.isOf(this) && other.get(HALF) != state.get(HALF)) {
                // Sección auxiliar
                world.setBlockState(otherPos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
                world.syncWorldEvent(player, WorldEvents.BLOCK_BROKEN, otherPos, Block.getRawIdFromState(other));
            }
        }
        return super.onBreak(world, pos, state, player);
    }

    // Uso de la máquina

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                         PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!stack.isOf(ModItem.TONY_COIN)) {
            return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        }

        BlockPos lowerPos = state.get(HALF) == DoubleBlockHalf.UPPER ? pos.down() : pos;
        BlockState lower = world.getBlockState(lowerPos);
        if (!lower.isOf(this)) {
            return ActionResult.PASS;
        }

        if (lower.get(SPIN) > 0) {
            if (!world.isClient()) {
                player.sendMessage(Text.literal("La Draftea ya está girando").formatted(Formatting.RED), true);
            }
            return ActionResult.SUCCESS;
        }

        if (!world.isClient()) {
            if (!player.isCreative()) {
                stack.decrement(1);
            }
            world.playSound(null, lowerPos, ModSounds.DRAFTEA_COIN, SoundCategory.BLOCKS, 1.0F, 1.0F);
            world.setBlockState(lowerPos, lower.with(SPIN, 1), Block.NO_REDRAW);
            world.scheduleBlockTick(lowerPos, this, SPIN_DELAYS[0]);

            // Sección auxiliar
            DrafteaBlockEntity screen = getScreen(world, lowerPos);
            if (screen != null) {
                Random random = world.getRandom();
                screen.setPendingReward(DrafteaRewards.roll(random));
                screen.setLastPlayerName(player.getName().getString());
                screen.setLastPlayerUuid(player.getUuid());
                for (int i = 0; i < DrafteaBlockEntity.REELS; i++) {
                    screen.setReel(i, DrafteaRewards.randomDisplayItem(random, screen.getReel(i)));
                }
                screen.sync();
            }
            if (player instanceof ServerPlayerEntity serverPlayer) {
                ModAdvancements.recordCasinoBet(serverPlayer);
            }
        }
        return ActionResult.SUCCESS;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient()) {
            player.sendMessage(
                    Text.literal("Draftea: ").formatted(Formatting.GREEN)
                            .append(Text.literal("Inserta una Tony Coin para girar.").formatted(Formatting.WHITE)),
                    true
            );
        }
        return ActionResult.SUCCESS;
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        int step = state.get(SPIN);
        if (state.get(HALF) != DoubleBlockHalf.LOWER || step == 0) {
            return;
        }

        // "Clic" de la ruleta: el tono baja conforme la ruleta se frena
        float pitch = 1.8F - 1.1F * step / SPIN_DELAYS.length;
        world.playSound(null, pos, ModSounds.DRAFTEA_SPIN, SoundCategory.BLOCKS, 0.8F, pitch);

        // Sección auxiliar
        DrafteaBlockEntity screen = getScreen(world, pos);
        int rewardIndex = screen != null ? screen.getPendingReward() : -1;
        if (!DrafteaRewards.isValidResult(rewardIndex)) {
            rewardIndex = DrafteaRewards.roll(random);
            if (screen != null) {
                screen.setPendingReward(rewardIndex);
            }
        }
        boolean lose = rewardIndex == DrafteaRewards.LOSE;
        DrafteaRewards.Reward reward = lose ? null : DrafteaRewards.REWARDS.get(rewardIndex);
        boolean finished = step >= SPIN_DELAYS.length;
        String spinnerName = screen != null ? screen.getLastPlayerName() : "";
        UUID spinnerUuid = screen != null ? screen.getLastPlayerUuid() : null;

        // Renderizado e interfaz
        if (screen != null) {
            for (int i = 0; i < DrafteaBlockEntity.REELS; i++) {
                if (step >= REEL_STOP_STEPS[i]) {
                    if (step == REEL_STOP_STEPS[i] && !finished) {
                        world.playSound(null, pos, SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.BLOCKS, 0.4F, 1.6F);
                    }
                    if (!lose) {
                        screen.setReel(i, reward.item());
                    } else if (step == REEL_STOP_STEPS[i]) {
                        // Definición de objetos
                        screen.setReel(i, differentFromStopped(screen, i, random));
                    }
                } else {
                    screen.setReel(i, DrafteaRewards.randomDisplayItem(random, screen.getReel(i)));
                }
            }
            if (finished) {
                screen.setPendingReward(-1);
                screen.setLastPlayerName("");
                screen.setLastPlayerUuid(null);
            }
            screen.sync();
        }

        if (!finished) {
            world.setBlockState(pos, state.with(SPIN, step + 1), Block.NO_REDRAW);
            world.scheduleBlockTick(pos, this, SPIN_DELAYS[step]);
            return;
        }

        world.setBlockState(pos, state.with(SPIN, 0), Block.NO_REDRAW);
        Direction front = state.get(FACING);
        ServerPlayerEntity spinner = (spinnerUuid != null && world.getServer() != null)
                ? world.getServer().getPlayerManager().getPlayer(spinnerUuid)
                : null;
        if (spinner == null && world.getClosestPlayer(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 10.0D, false) instanceof ServerPlayerEntity nearestSp) {
            spinner = nearestSp;
        }

        if (lose) {
            // La casa gana: no suelta nada
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.BLOCKS, 1.0F, 0.6F);
            world.spawnParticles(ParticleTypes.SMOKE,
                    pos.getX() + 0.5D + front.getOffsetX() * 0.6D,
                    pos.getY() + 1.4D,
                    pos.getZ() + 0.5D + front.getOffsetZ() * 0.6D,
                    15, 0.3D, 0.3D, 0.3D, 0.01D);
            PlayerEntity player = world.getClosestPlayer(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 8.0D, false);
            if (player != null) {
                player.sendMessage(Text.literal("La casa gana: no salió nada").formatted(Formatting.GRAY), true);
            }
            ModAdvancements.recordCasinoLoss(world, spinnerUuid, spinner);
            return;
        }

        // Fin del giro: soltar premio
        ItemStack rewardStack = reward.toStack();
        Block.dropStack(world, pos, front, rewardStack);
        if (spinner != null) {
            String entryId = LupaAnalysisHelper.resolveEntryIdForItem(rewardStack.getItem());
            if (entryId != null) {
                DungeonProgressionState.recordNpcDiscoveredForPlayer(spinner, entryId);
            }
        }

        world.playSound(null, pos, ModSounds.DRAFTEA_WIN, SoundCategory.BLOCKS, 1.0F, 1.0F);
        world.spawnParticles(new DustParticleEffect(0x9B5CFF, 1.2F),
                pos.getX() + 0.5D + front.getOffsetX() * 0.6D,
                pos.getY() + 1.4D,
                pos.getZ() + 0.5D + front.getOffsetZ() * 0.6D,
                20, 0.4D, 0.4D, 0.4D, 0.0D);

        if (reward.isRarePrize()) {
            world.playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.BLOCKS, 0.85F, 1.2F);
            world.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING,
                    pos.getX() + 0.5D + front.getOffsetX() * 0.6D,
                    pos.getY() + 1.5D,
                    pos.getZ() + 0.5D + front.getOffsetZ() * 0.6D,
                    28, 0.45D, 0.45D, 0.45D, 0.12D);
            ModAdvancements.grantCasinoBigPrize(spinner, rewardStack.getItem());
            String winnerName = spinnerName;
            if (winnerName == null || winnerName.isBlank()) {
                winnerName = spinner != null ? spinner.getName().getString() : "Un jugador";
            }
            if (world.getServer() != null) {
                Text announcement = Text.literal("[Draftea] ").formatted(Formatting.GOLD, Formatting.BOLD)
                        .append(Text.literal(winnerName).formatted(Formatting.YELLOW))
                        .append(Text.literal(" sacó un premio grande en la Máquina Draftea: ").formatted(Formatting.GOLD))
                        .append(Text.literal(rewardStack.getCount() + "x ").formatted(Formatting.WHITE))
                        .append(rewardStack.getName().copy().formatted(Formatting.AQUA));
                world.getServer().getPlayerManager().broadcast(announcement, false);
            }
        }
    }

    // Pantalla (entidad de bloque)

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return state.get(HALF) == DoubleBlockHalf.UPPER ? new DrafteaBlockEntity(pos, state) : null;
    }

    /** Ítem de la tabla distinto a los de los rodillos ya detenidos (0..reel-1). */
    private static net.minecraft.item.Item differentFromStopped(DrafteaBlockEntity screen, int reel, Random random) {
        java.util.List<net.minecraft.item.Item> options = new java.util.ArrayList<>();
        for (DrafteaRewards.Reward r : DrafteaRewards.REWARDS) {
            boolean used = false;
            for (int j = 0; j < reel; j++) {
                if (screen.getReel(j) == r.item()) {
                    used = true;
                }
            }
            if (!used && !options.contains(r.item())) {
                options.add(r.item());
            }
        }
        if (options.isEmpty()) {
            return DrafteaRewards.randomDisplayItem(random, screen.getReel(reel));
        }
        return options.get(random.nextInt(options.size()));
    }

    /** La pantalla vive en la mitad superior; recibe la posición de la mitad inferior. */
    private static @Nullable DrafteaBlockEntity getScreen(World world, BlockPos lowerPos) {
        return world.getBlockEntity(lowerPos.up()) instanceof DrafteaBlockEntity screen ? screen : null;
    }
}
