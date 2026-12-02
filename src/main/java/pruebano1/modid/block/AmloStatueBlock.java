package pruebano1.modid.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;
import pruebano1.modid.entity.ActiveBossTracker;
import pruebano1.modid.entity.AmloEntity;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.PalacioNacionalStructure;
import pruebano1.modid.world.PalacioNacionalWorldState;

/** Bloque o entidad de bloque personalizada. */
public class AmloStatueBlock extends HorizontalFacingBlock {

    public static final MapCodec<AmloStatueBlock> CODEC = createCodec(AmloStatueBlock::new);

    private static final VoxelShape SHAPE = VoxelShapes.union(
            Block.createCuboidShape(1.0D, 0.0D, 1.0D, 15.0D, 6.0D, 15.0D),
            Block.createCuboidShape(3.5D, 6.0D, 4.5D, 12.5D, 18.0D, 11.5D),
            Block.createCuboidShape(4.0D, 18.0D, 4.0D, 12.0D, 26.0D, 12.0D)
    );

    public AmloStatueBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState().with(FACING, Direction.SOUTH));
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return CODEC;
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return this.getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient() && world instanceof ServerWorld serverWorld) {
            ServerWorld overworld = serverWorld.getServer().getOverworld();
            PalacioNacionalWorldState pState = overworld != null ? PalacioNacionalWorldState.get(overworld) : null;
            DungeonProgressionState prog = DungeonProgressionState.get(serverWorld.getServer());
            boolean defeatedBefore = prog != null && prog.isMiniBossDefeated("entity_amlo");
            boolean amloAlive = ActiveBossTracker.hasServerBoss(
                    serverWorld,
                    AmloEntity.class,
                    pos,
                    220.0D,
                    AmloEntity::isAlive
            );
            if (amloAlive) {
                player.sendMessage(
                        Text.literal("AMLO ya se encuentra combatiendo en el Zócalo")
                                .formatted(Formatting.RED),
                        true
                );
                return ActionResult.SUCCESS;
            }
            pruebano1.modid.world.StoryProgressionState story = pruebano1.modid.world.StoryProgressionState.get(serverWorld.getServer());
            boolean palacioDone = prog != null && prog.isDungeonCompleted(DungeonProgressionState.DungeonStage.PALACIO_NACIONAL);
            boolean claudiaAltarReady = story != null && story.isBossAltarUnlocked("claudia");
            boolean anyPlayerHasIne = serverWorld.getServer().getPlayerManager().getPlayerList().stream()
                    .anyMatch(sp -> sp.getInventory().contains(new ItemStack(ModItem.INE)));
            if (defeatedBefore && (palacioDone || claudiaAltarReady || anyPlayerHasIne)) {
                if (pState != null && !pState.isAmloSummoned()) {
                    pState.setAmloSummoned(true);
                }
                player.sendMessage(Text.literal("Ya derrotaron a AMLO; usen la Casilla Electoral para enfrentar a Claudia Sheinbaum.").formatted(Formatting.GOLD), true);
                return ActionResult.SUCCESS;
            }
            if (pState != null && pState.isAmloSummoned()) {
                pState.setAmloSummoned(false);
            }

            boolean retryUnlocked = defeatedBefore || (story != null && story.isBossAltarUnlocked("amlo"));
            ItemStack main = player.getMainHandStack();
            ItemStack off = player.getOffHandStack();
            boolean hasWig = main.isOf(ModItem.CABECITA_DE_ALGODON) || off.isOf(ModItem.CABECITA_DE_ALGODON);
            if (!hasWig && !retryUnlocked) {
                world.playSound(null, pos, SoundEvents.BLOCK_STONE_HIT, SoundCategory.BLOCKS, 0.9F, 0.85F);
                player.sendMessage(
                        Text.literal("Estatua de AMLO: ")
                                .formatted(Formatting.GOLD)
                                .append(Text.literal("Coloca la 'Cabecita de algodón' sobre la estatua para invocar a AMLO.")
                                        .formatted(Formatting.YELLOW)),
                        true
                );
                return ActionResult.SUCCESS;
            }

            if (serverWorld.getDifficulty() == Difficulty.PEACEFUL) {
                player.sendMessage(Text.literal("No se puede invocar a AMLO en modo Pacífico").formatted(Formatting.RED), true);
                return ActionResult.SUCCESS;
            }

            if (!BossSummonHelper.ensureAllPlayersPresent(
                    serverWorld,
                    pos,
                    player,
                    "Estatua de AMLO",
                    "AMLO",
                    "El Palacio Nacional",
                    100.0D,
                    p -> PalacioNacionalStructure.isPosInPalacioNacional(serverWorld, p)
            )) {
                return ActionResult.SUCCESS;
            }

            if (hasWig && !retryUnlocked && !player.isCreative()) {
                if (main.isOf(ModItem.CABECITA_DE_ALGODON)) {
                    main.decrement(1);
                } else {
                    off.decrement(1);
                }
            }
            if (story != null) {
                story.markBossAltarUnlocked("amlo");
            }

            Direction facing = state.get(FACING);
            BlockPos frontPos = pos.offset(facing, 5);
            double spawnX = frontPos.getX() + 0.5D;
            double spawnY = findSurfaceY(serverWorld, frontPos, pos.getY());
            double spawnZ = frontPos.getZ() + 0.5D;

            AmloEntity boss = ModEntities.AMLO.create(serverWorld, SpawnReason.EVENT);
            if (boss != null) {
                boss.refreshPositionAndAngles(spawnX, spawnY, spawnZ, facing.getPositiveHorizontalDegrees(), 0.0F);
                boss.startEncounterIntro(serverWorld, spawnX, spawnY, spawnZ);
                serverWorld.spawnEntity(boss);
                if (pState != null) {
                    pState.setAmloSummoned(true);
                }

                serverWorld.spawnParticles(
                        ParticleTypes.CLOUD,
                        pos.getX() + 0.5D, pos.getY() + 1.6D, pos.getZ() + 0.5D,
                        25, 0.5D, 0.5D, 0.5D, 0.05D
                );
                serverWorld.spawnParticles(
                        ParticleTypes.END_ROD,
                        spawnX, spawnY + 0.25D, spawnZ,
                        14, 0.35D, 0.2D, 0.35D, 0.04D
                );
                world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 1.2F, 1.0F);

                Text encounterMsg = Text.literal(
                        player.getName().getString() + " colocó la Cabecita de algodón sobre la Estatua de AMLO y comenzó el combate en el Zócalo."
                ).formatted(Formatting.GOLD);
                serverWorld.getServer().getPlayerManager().broadcast(encounterMsg, false);
            }
        }
        return ActionResult.SUCCESS;
    }

    private static double findSurfaceY(ServerWorld world, BlockPos basePos, int fallbackY) {
        for (int dy = 2; dy >= -2; dy--) {
            BlockPos candidate = new BlockPos(basePos.getX(), fallbackY + dy, basePos.getZ());
            if (world.isChunkLoaded(candidate)
                    && world.getBlockState(candidate.down()).isSolidBlock(world, candidate.down())
                    && world.getBlockState(candidate).getCollisionShape(world, candidate).isEmpty()) {
                return candidate.getY();
            }
        }
        return fallbackY;
    }
}
