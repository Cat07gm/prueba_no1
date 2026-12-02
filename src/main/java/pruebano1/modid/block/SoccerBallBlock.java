package pruebano1.modid.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.entity.ActiveBossTracker;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.entity.NinaFubolitaEntity;
import pruebano1.modid.world.CisternaStructure;
import pruebano1.modid.world.CisternaWorldState;
import pruebano1.modid.world.DungeonProgressionState;

/** Bloque o entidad de bloque personalizada. */
public class SoccerBallBlock extends Block {

    public static final MapCodec<SoccerBallBlock> CODEC = createCodec(SoccerBallBlock::new);

    private static final VoxelShape SHAPE = Block.createCuboidShape(4.0D, 0.0D, 4.0D, 12.0D, 8.0D, 12.0D);

    public SoccerBallBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (player.isSneaking() && player.getMainHandStack().isEmpty()) {
            if (!world.isClient()) {
                world.breakBlock(pos, !player.isCreative(), player);
            }
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);
        if (world.isClient() || !(world instanceof ServerWorld serverWorld) || world.getRegistryKey() != World.OVERWORLD) {
            return;
        }

        CisternaStructure.CisternaAnchor anchor = CisternaStructure.getOrResolveUniqueAnchor(serverWorld);
        if (anchor == null) {
            return;
        }

        int dx = pos.getX() - anchor.centerX();
        int dz = pos.getZ() - anchor.centerZ();
        int dy = pos.getY() - (anchor.baseY() + 1);
        if (Math.abs(dx) > 45 || Math.abs(dz) > 29 || dy < 0 || dy > 2) {
            return;
        }

        CisternaWorldState cState = CisternaWorldState.get(serverWorld);
        DungeonProgressionState prog = DungeonProgressionState.get(serverWorld.getServer());
        pruebano1.modid.world.StoryProgressionState story = pruebano1.modid.world.StoryProgressionState.get(serverWorld.getServer());
        boolean cisternaDone = prog != null && prog.isDungeonCompleted(DungeonProgressionState.DungeonStage.CISTERNA);
        boolean debaniReady = story != null && story.isBossAltarUnlocked("debani");
        boolean anyPlayerHasScroll = serverWorld.getServer().getPlayerManager().getPlayerList().stream()
                .anyMatch(sp -> sp.getInventory().contains(new ItemStack(pruebano1.modid.ModItem.ABYSS_SCROLL)));
        boolean needsReplacementScroll = !cisternaDone && !debaniReady && !anyPlayerHasScroll;

        if (cState.isHatchRevealed() && !needsReplacementScroll) {
            return;
        }
        boolean ninaDefeated = prog != null && prog.isMiniBossDefeated("entity_nina_fubolita");
        boolean bossAlive = ActiveBossTracker.hasServerBoss(
                serverWorld, NinaFubolitaEntity.class, anchor.fieldCenterPos(), 150.0D, NinaFubolitaEntity::isAlive);
        if (bossAlive || (ninaDefeated && !needsReplacementScroll)) {
            if (!cState.isNinaSummoned()) {
                cState.setNinaSummoned(true);
            }
            return;
        }
        if (cState.isNinaSummoned()) {
            cState.setNinaSummoned(false);
        }

        if (serverWorld.getDifficulty() == Difficulty.PEACEFUL) {
            if (placer instanceof ServerPlayerEntity sp) {
                sp.sendMessage(Text.literal("No se puede invocar a La Niña Futbolista en modo Pacífico").formatted(Formatting.RED), true);
            }
            return;
        }

        cState.setNinaSummoned(true);

        double spawnX = (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) ? anchor.centerX() + 2.5D : anchor.centerX() + 0.5D;
        double spawnY = anchor.baseY() + 1.0D;
        double spawnZ = anchor.centerZ() + 0.5D;

        NinaFubolitaEntity mini = ModEntities.NINA_FUBOLITA.create(serverWorld, SpawnReason.EVENT);
        if (mini != null) {
            float yaw = 0.0F;
            if (placer != null) {
                double lookDx = placer.getX() - spawnX;
                double lookDz = placer.getZ() - spawnZ;
                yaw = (float) (MathHelper.atan2(lookDz, lookDx) * (180.0D / Math.PI)) - 90.0F;
            }
            mini.refreshPositionAndAngles(spawnX, spawnY, spawnZ, yaw, 0.0F);
            if (placer instanceof ServerPlayerEntity sp && !sp.isCreative() && !sp.isSpectator()) {
                mini.setTarget(sp);
            }
            serverWorld.spawnEntity(mini);
            serverWorld.spawnParticles(ParticleTypes.CLOUD, spawnX, spawnY + 0.7D, spawnZ, 24, 0.5D, 0.6D, 0.5D, 0.05D);
            serverWorld.playSound(null, spawnX, spawnY, spawnZ,
                    SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, SoundCategory.HOSTILE, 1.1F, 1.1F);

            Text summonMsg = Text.literal("[La Cisterna] ").formatted(Formatting.DARK_AQUA)
                    .append(Text.literal("La Niña Futbolista entró a la cancha").formatted(Formatting.GREEN));
            serverWorld.getPlayers(p -> p.squaredDistanceTo(spawnX, spawnY, spawnZ) <= 70.0D * 70.0D)
                    .forEach(p -> p.sendMessage(summonMsg, false));
        }
    }
}
