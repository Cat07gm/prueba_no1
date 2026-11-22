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
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;
import pruebano1.modid.entity.AmloEntity;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.PalacioNacionalStructure;
import pruebano1.modid.world.PalacioNacionalWorldState;

import java.util.List;

/**
 * Altar indestructible "Estatua de AMLO" ubicado en la explanada del Zócalo frente al Palacio Nacional.
 * Al colocar la peluca blanca "Cabecita de algodón" sobre la estatua, invoca al mini-jefe AMLO.
 */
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
            if (defeatedBefore && pState != null && !pState.isAmloSummoned()) {
                pState.setAmloSummoned(true);
            }
            if (pState != null && pState.isAmloSummoned()) {
                player.sendMessage(Text.literal("Ya lo invocaste"), true);
                return ActionResult.SUCCESS;
            }

            List<AmloEntity> activeMiniBosses = serverWorld.getEntitiesByClass(
                    AmloEntity.class,
                    new Box(pos).expand(220.0D),
                    AmloEntity::isAlive
            );
            if (!activeMiniBosses.isEmpty()) {
                player.sendMessage(
                        Text.literal("AMLO ya se encuentra combatiendo en el Zócalo")
                                .formatted(Formatting.RED),
                        true
                );
                return ActionResult.SUCCESS;
            }

            ItemStack main = player.getMainHandStack();
            ItemStack off = player.getOffHandStack();
            boolean hasWig = main.isOf(ModItem.CABECITA_DE_ALGODON) || off.isOf(ModItem.CABECITA_DE_ALGODON);
            if (!hasWig) {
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

            if (!player.isCreative()) {
                if (main.isOf(ModItem.CABECITA_DE_ALGODON)) {
                    main.decrement(1);
                } else {
                    off.decrement(1);
                }
            }

            Direction facing = state.get(FACING);
            BlockPos frontPos = pos.offset(facing, 2);
            double spawnX = frontPos.getX() + 0.5D;
            double spawnY = frontPos.getY();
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
                        spawnX, spawnY + 1.2D, spawnZ,
                        30, 0.7D, 0.9D, 0.7D, 0.08D
                );
                world.playSound(null, pos, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 1.4F, 1.1F);

                Text encounterMsg = Text.literal(
                        player.getName().getString() + " colocó la Cabecita de algodón sobre la Estatua de AMLO y comenzó el combate en el Zócalo."
                ).formatted(Formatting.GOLD);
                serverWorld.getServer().getPlayerManager().broadcast(encounterMsg, false);
            }
        }
        return ActionResult.SUCCESS;
    }
}
