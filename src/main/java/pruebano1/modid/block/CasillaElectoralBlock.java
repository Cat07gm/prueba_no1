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
import pruebano1.modid.entity.ClaudiaSheinbaumEntity;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.world.PalacioNacionalStructure;

import java.util.List;

/** Bloque o entidad de bloque personalizada. */
public class CasillaElectoralBlock extends HorizontalFacingBlock {

    public static final MapCodec<CasillaElectoralBlock> CODEC = createCodec(CasillaElectoralBlock::new);

    private static final VoxelShape SHAPE = VoxelShapes.union(
            Block.createCuboidShape(1.5D, 0.0D, 1.5D, 14.5D, 11.0D, 14.5D),
            Block.createCuboidShape(1.0D, 11.0D, 1.0D, 15.0D, 25.0D, 15.0D)
    );

    public CasillaElectoralBlock(Settings settings) {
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
            List<ClaudiaSheinbaumEntity> activeClaudia = serverWorld.getEntitiesByClass(
                    ClaudiaSheinbaumEntity.class,
                    new Box(pos).expand(220.0D),
                    ClaudiaSheinbaumEntity::isAlive
            );
            if (!activeClaudia.isEmpty()) {
                player.sendMessage(
                        Text.literal("Claudia Sheinbaum ya fue invocada en el Palacio Nacional")
                                .formatted(Formatting.RED),
                        true
                );
                return ActionResult.SUCCESS;
            }

            List<AmloEntity> activeAmlo = serverWorld.getEntitiesByClass(
                    AmloEntity.class,
                    new Box(pos).expand(220.0D),
                    AmloEntity::isAlive
            );
            if (!activeAmlo.isEmpty()) {
                player.sendMessage(
                        Text.literal("Derrota primero a AMLO en el Zócalo antes de invocar a Claudia Sheinbaum")
                                .formatted(Formatting.YELLOW),
                        true
                );
                return ActionResult.SUCCESS;
            }

            pruebano1.modid.world.StoryProgressionState story = pruebano1.modid.world.StoryProgressionState.get(serverWorld.getServer());
            pruebano1.modid.world.DungeonProgressionState prog = pruebano1.modid.world.DungeonProgressionState.get(serverWorld.getServer());
            boolean retryUnlocked = story != null
                    && story.isBossAltarUnlocked("claudia")
                    && (prog == null || !prog.isDungeonCompleted(pruebano1.modid.world.DungeonProgressionState.DungeonStage.PALACIO_NACIONAL));

            ItemStack main = player.getMainHandStack();
            ItemStack off = player.getOffHandStack();
            boolean hasIne = main.isOf(ModItem.INE) || off.isOf(ModItem.INE);
            if (!hasIne && !retryUnlocked) {
                world.playSound(null, pos, SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.BLOCKS, 0.9F, 0.85F);
                player.sendMessage(
                        Text.literal("Casilla Electoral: ")
                                .formatted(Formatting.DARK_GREEN)
                                .append(Text.literal("Presenta tu 'INE' (botín de AMLO) para invocar a Claudia Sheinbaum.")
                                        .formatted(Formatting.YELLOW)),
                        true
                );
                return ActionResult.SUCCESS;
            }

            if (!BossSummonHelper.ensureAllPlayersPresent(
                    serverWorld,
                    pos,
                    player,
                    "Casilla Electoral",
                    "Claudia Sheinbaum",
                    "El Palacio Nacional",
                    100.0D,
                    p -> PalacioNacionalStructure.isPosInPalacioNacional(serverWorld, p)
            )) {
                return ActionResult.SUCCESS;
            }

            if (hasIne && !retryUnlocked && !player.isCreative()) {
                if (main.isOf(ModItem.INE)) {
                    main.decrement(1);
                } else {
                    off.decrement(1);
                }
            }
            if (story != null) {
                story.markBossAltarUnlocked("claudia");
            }

            boolean insidePalacio = PalacioNacionalStructure.isPosInPalacioNacional(serverWorld, pos);
            PalacioNacionalStructure.PalaceAnchor anchor = insidePalacio
                    ? PalacioNacionalStructure.getOrResolveUniqueAnchor(serverWorld)
                    : null;

            double spawnX;
            double spawnY;
            double spawnZ;
            float spawnYaw;
            if (anchor != null) {
                BlockPos stagePos = anchor.finalBossArenaSpawnPos();
                serverWorld.getChunk(stagePos.getX() >> 4, stagePos.getZ() >> 4);
                spawnX = stagePos.getX() + 0.5D;
                spawnY = stagePos.getY();
                spawnZ = stagePos.getZ() + 0.5D;
                spawnYaw = 0.0F;
            } else {
                Direction facing = state.get(FACING);
                BlockPos frontPos = pos.offset(facing, 2);
                spawnX = frontPos.getX() + 0.5D;
                spawnY = frontPos.getY();
                spawnZ = frontPos.getZ() + 0.5D;
                spawnYaw = facing.getPositiveHorizontalDegrees();
            }

            ClaudiaSheinbaumEntity boss = ModEntities.CLAUDIA_SHEINBAUM.create(serverWorld, SpawnReason.EVENT);
            if (boss != null) {
                boss.refreshPositionAndAngles(spawnX, spawnY, spawnZ, spawnYaw, 0.0F);
                boss.startEncounterIntro(serverWorld, spawnX, spawnY, spawnZ);
                serverWorld.spawnEntity(boss);

                serverWorld.spawnParticles(
                        ParticleTypes.HAPPY_VILLAGER,
                        pos.getX() + 0.5D, pos.getY() + 1.4D, pos.getZ() + 0.5D,
                        25, 0.5D, 0.5D, 0.5D, 0.05D
                );
                serverWorld.spawnParticles(
                        ParticleTypes.END_ROD,
                        spawnX, spawnY + 1.4D, spawnZ,
                        35, 0.8D, 0.9D, 0.8D, 0.08D
                );
                world.playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.HOSTILE, 1.3F, 1.0F);

                Text encounterMsg = Text.literal(
                        player.getName().getString() + " depositó la INE en la Casilla Electoral. Claudia Sheinbaum aguarda en el Salón Magno del Palacio Nacional."
                ).formatted(Formatting.GREEN);
                serverWorld.getServer().getPlayerManager().broadcast(encounterMsg, false);
            }
        }
        return ActionResult.SUCCESS;
    }
}
