package pruebano1.modid.item;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import pruebano1.modid.ModBlocks;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Pico de Astralita Crómica: veta minera, fractura 3x3, auto-fundición metálica y magnetismo astral. */
public class AstralitaCromicaPickaxeItem extends PickaxeItem {

    private static final int MAX_VEIN_BLOCKS = 11;

    public AstralitaCromicaPickaxeItem(ToolMaterial material, float attackDamage, float attackSpeed, Settings settings) {
        super(material, attackDamage, attackSpeed, settings);
    }

    @Override
    public float getMiningSpeed(ItemStack stack, BlockState state) {
        return AstralitaCromicaToolHelper.boostVoidAndObsidianSpeed(super.getMiningSpeed(stack, state), state);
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
        if (!sneaking && !AstralitaCromicaToolHelper.isProtectedOrDungeon(world, originPos)) {
            if (isOreBlock(originState)) {
                candidates = findConnectedOreVein(world, player, originPos, originState, tool);
            } else if (tool.isSuitableFor(originState)) {
                Direction face = AstralitaCromicaToolHelper.getMinedFaceOrFallback(player);
                List<BlockPos> plane = AstralitaCromicaToolHelper.getPlane3x3Positions(originPos, face);
                List<BlockPos> filtered = new ArrayList<>(plane.size());
                for (BlockPos targetPos : plane) {
                    if (AstralitaCromicaToolHelper.canExtraBreak(world, player, originPos, originState, targetPos, tool)) {
                        filtered.add(targetPos);
                    }
                }
                candidates = filtered;
            }
        }

        List<BlockPos> broken = AstralitaCromicaToolHelper.executeExtraBreaks(world, player, originPos, tool, candidates);
        boolean autoSmelt = !AstralitaCromicaToolHelper.hasSilkTouch(world, tool);
        AstralitaCromicaToolHelper.collectAndRefineDrops(world, player, broken, autoSmelt, false);
        if (broken.size() > 1) {
            AstralitaCromicaToolHelper.spawnStarSparkle(world, originPos);
        }
    }

    private static List<BlockPos> findConnectedOreVein(
            ServerWorld world,
            ServerPlayerEntity player,
            BlockPos originPos,
            BlockState originState,
            ItemStack tool
    ) {
        Block targetBlock = originState.getBlock();
        List<BlockPos> found = new ArrayList<>(MAX_VEIN_BLOCKS);
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        visited.add(originPos);
        queue.add(originPos);

        while (!queue.isEmpty() && found.size() < MAX_VEIN_BLOCKS) {
            BlockPos cur = queue.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }
                        BlockPos next = cur.add(dx, dy, dz);
                        if (!visited.add(next)) {
                            continue;
                        }
                        if (!world.getBlockState(next).isOf(targetBlock)) {
                            continue;
                        }
                        if (AstralitaCromicaToolHelper.canExtraBreak(world, player, originPos, originState, next, tool)) {
                            found.add(next);
                            queue.add(next);
                            if (found.size() >= MAX_VEIN_BLOCKS) {
                                return found;
                            }
                        }
                    }
                }
            }
        }
        return found;
    }

    private static boolean isOreBlock(BlockState state) {
        return state.isIn(BlockTags.COAL_ORES)
                || state.isIn(BlockTags.IRON_ORES)
                || state.isIn(BlockTags.COPPER_ORES)
                || state.isIn(BlockTags.GOLD_ORES)
                || state.isIn(BlockTags.REDSTONE_ORES)
                || state.isIn(BlockTags.EMERALD_ORES)
                || state.isIn(BlockTags.LAPIS_ORES)
                || state.isIn(BlockTags.DIAMOND_ORES)
                || state.isOf(Blocks.NETHER_QUARTZ_ORE)
                || state.isOf(Blocks.NETHER_GOLD_ORE)
                || state.isOf(Blocks.ANCIENT_DEBRIS)
                || state.isOf(ModBlocks.SCARLET_ORE)
                || state.isOf(ModBlocks.DEEPSLATE_SCARLET_ORE)
                || state.isOf(ModBlocks.JADE_VOLCANICO_ORE)
                || state.isOf(ModBlocks.DEEPSLATE_JADE_VOLCANICO_ORE)
                || state.isOf(ModBlocks.ANORITA_ORE)
                || state.isOf(ModBlocks.ASTRALITA_ORE);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.astralita_cromica_pickaxe.ability").formatted(Formatting.AQUA));
        tooltip.add(Text.translatable("tooltip.prueba_no1.astralita_cromica_tool.magnet").formatted(Formatting.LIGHT_PURPLE));
        tooltip.add(Text.translatable("tooltip.prueba_no1.astralita_cromica_tool.sneak").formatted(Formatting.GRAY));
    }
}
