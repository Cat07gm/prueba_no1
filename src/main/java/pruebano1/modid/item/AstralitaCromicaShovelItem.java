package pruebano1.modid.item;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/** Pala de Astralita Crómica: excavación 3x3, senderos crómicos 3x3, criba estelar y magnetismo astral. */
public class AstralitaCromicaShovelItem extends ShovelItem {

    private static final float SIFT_TREASURE_CHANCE = 0.10F;
    private static final Item[] SIFT_DROPS = {
            Items.GOLD_NUGGET,
            Items.IRON_NUGGET,
            Items.AMETHYST_SHARD,
            Items.QUARTZ
    };

    public AstralitaCromicaShovelItem(ToolMaterial material, float attackDamage, float attackSpeed, Settings settings) {
        super(material, attackDamage, attackSpeed, settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        ActionResult primary = super.useOnBlock(context);
        PlayerEntity player = context.getPlayer();
        if (player == null || player.isSneaking() || primary == ActionResult.PASS) {
            return primary;
        }
        World world = context.getWorld();
        if (world instanceof ServerWorld serverWorld && player instanceof ServerPlayerEntity serverPlayer) {
            BlockPos center = context.getBlockPos();
            Hand hand = context.getHand();
            ItemStack stack = context.getStack();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) {
                        continue;
                    }
                    BlockPos neighbor = center.add(dx, 0, dz);
                    if (AstralitaCromicaToolHelper.isProtectedOrDungeon(serverWorld, neighbor)
                            || !serverWorld.canPlayerModifyAt(serverPlayer, neighbor)) {
                        continue;
                    }
                    BlockHitResult hit = new BlockHitResult(
                            Vec3d.ofCenter(neighbor),
                            context.getSide(),
                            neighbor,
                            context.hitsInsideBlock()
                    );
                    super.useOnBlock(new SyntheticUsageContext(serverWorld, serverPlayer, hand, stack, hit));
                }
            }
        }
        return primary;
    }

    @Override
    public boolean postMine(ItemStack stack, World world, BlockState state, BlockPos pos, LivingEntity miner) {
        boolean result = super.postMine(stack, world, state, pos, miner);
        AstralitaCromicaToolHelper.applyChromicDurabilitySaver(stack, world, state, miner);
        return result;
    }

    public void handleAfterBreak(
            ServerWorld world,
            ServerPlayerEntity player,
            BlockPos originPos,
            BlockState originState,
            ItemStack tool
    ) {
        boolean sneaking = player.isSneaking();
        List<BlockPos> candidates = List.of();
        if (!sneaking
                && originState.isIn(BlockTags.SHOVEL_MINEABLE)
                && !AstralitaCromicaToolHelper.isProtectedOrDungeon(world, originPos)) {
            Direction face = AstralitaCromicaToolHelper.getMinedFaceOrFallback(player);
            List<BlockPos> plane = AstralitaCromicaToolHelper.getPlane3x3Positions(originPos, face);
            List<BlockPos> filtered = new ArrayList<>(plane.size());
            for (BlockPos targetPos : plane) {
                if (world.getBlockState(targetPos).isIn(BlockTags.SHOVEL_MINEABLE)
                        && AstralitaCromicaToolHelper.canExtraBreak(world, player, originPos, originState, targetPos, tool)) {
                    filtered.add(targetPos);
                }
            }
            candidates = filtered;
        }

        boolean siftEligible = !AstralitaCromicaToolHelper.hasSilkTouch(world, tool) && isSiftable(originState);
        List<BlockPos> broken = AstralitaCromicaToolHelper.executeExtraBreaks(world, player, originPos, tool, candidates);
        AstralitaCromicaToolHelper.collectAndRefineDrops(world, player, broken, false, false);

        if (siftEligible) {
            int bonusRolls = 0;
            for (int i = 0; i < broken.size(); i++) {
                if (world.getRandom().nextFloat() < SIFT_TREASURE_CHANCE) {
                    bonusRolls++;
                }
            }
            for (int r = 0; r < bonusRolls; r++) {
                Item reward = SIFT_DROPS[world.getRandom().nextInt(SIFT_DROPS.length)];
                AstralitaCromicaToolHelper.giveOrDropAtPlayer(world, player, new ItemStack(reward));
            }
        }
        if (broken.size() > 1) {
            AstralitaCromicaToolHelper.spawnStarSparkle(world, originPos);
        }
    }

    private static boolean isSiftable(BlockState state) {
        return state.isOf(Blocks.SAND)
                || state.isOf(Blocks.RED_SAND)
                || state.isOf(Blocks.GRAVEL)
                || state.isOf(Blocks.SOUL_SAND)
                || state.isOf(Blocks.SOUL_SOIL);
    }

    private static final class SyntheticUsageContext extends ItemUsageContext {
        SyntheticUsageContext(World world, PlayerEntity player, Hand hand, ItemStack stack, BlockHitResult hit) {
            super(world, player, hand, stack, hit);
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.astralita_cromica_shovel.ability").formatted(Formatting.AQUA));
        tooltip.add(Text.translatable("tooltip.prueba_no1.astralita_cromica_tool.magnet").formatted(Formatting.LIGHT_PURPLE));
        tooltip.add(Text.translatable("tooltip.prueba_no1.astralita_cromica_tool.sneak").formatted(Formatting.GRAY));
    }
}
