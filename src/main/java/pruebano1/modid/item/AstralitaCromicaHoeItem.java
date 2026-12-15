package pruebano1.modid.item;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.block.NetherWartBlock;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.HoeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;
import pruebano1.modid.block.MarijuanaCropBlock;

import java.util.ArrayList;
import java.util.List;

/** Azada de Astralita Crómica: arado hidratado 3x3, cosecha con resiembra automática 3x3, segadora 3x3x3 y magnetismo astral. */
public class AstralitaCromicaHoeItem extends HoeItem {

    public AstralitaCromicaHoeItem(ToolMaterial material, float attackDamage, float attackSpeed, Settings settings) {
        super(material, attackDamage, attackSpeed, settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        PlayerEntity player = context.getPlayer();
        BlockPos pos = context.getBlockPos();
        BlockState state = world.getBlockState(pos);

        if (isMatureCrop(state)) {
            if (world instanceof ServerWorld serverWorld && player instanceof ServerPlayerEntity serverPlayer) {
                int harvested = harvestAndReplantArea(
                        serverWorld, serverPlayer, pos, context.getStack(), context.getHand(), !player.isSneaking()
                );
                if (harvested > 0) {
                    return ActionResult.SUCCESS;
                }
            } else {
                return ActionResult.SUCCESS;
            }
        }

        ActionResult primary = super.useOnBlock(context);
        if (player == null || primary == ActionResult.PASS) {
            return primary;
        }

        if (world instanceof ServerWorld serverWorld && player instanceof ServerPlayerEntity serverPlayer) {
            hydrateFarmlandIfNeeded(serverWorld, pos);
            if (!player.isSneaking()) {
                Hand hand = context.getHand();
                ItemStack stack = context.getStack();
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dz == 0) {
                            continue;
                        }
                        BlockPos neighbor = pos.add(dx, 0, dz);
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
                        ActionResult extra = super.useOnBlock(
                                new SyntheticUsageContext(serverWorld, serverPlayer, hand, stack, hit)
                        );
                        if (extra != ActionResult.PASS) {
                            hydrateFarmlandIfNeeded(serverWorld, neighbor);
                        }
                    }
                }
            }
        }
        return primary;
    }

    private static void hydrateFarmlandIfNeeded(ServerWorld world, BlockPos pos) {
        BlockState updated = world.getBlockState(pos);
        if (updated.isOf(Blocks.FARMLAND) && updated.get(FarmlandBlock.MOISTURE) < FarmlandBlock.MAX_MOISTURE) {
            world.setBlockState(pos, updated.with(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE), Block.NOTIFY_ALL);
        }
    }

    public static boolean tryInterceptMatureCropBreak(
            World world,
            PlayerEntity player,
            BlockPos pos,
            BlockState state
    ) {
        if (!(world instanceof ServerWorld serverWorld) || !(player instanceof ServerPlayerEntity serverPlayer)) {
            return false;
        }
        ItemStack held = serverPlayer.getMainHandStack();
        if (!held.isOf(ModItem.ASTRALITA_CROMICA_HOE) || !isMatureCrop(state)) {
            return false;
        }
        int harvested = harvestAndReplantArea(
                serverWorld, serverPlayer, pos, held, Hand.MAIN_HAND, !player.isSneaking()
        );
        return harvested > 0;
    }

    private static int harvestAndReplantArea(
            ServerWorld world,
            ServerPlayerEntity player,
            BlockPos centerPos,
            ItemStack tool,
            Hand hand,
            boolean area3x3
    ) {
        int radius = area3x3 ? 1 : 0;
        int harvestedCount = 0;
        EquipmentSlot slot = hand == Hand.OFF_HAND ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                BlockPos targetPos = centerPos.add(dx, 0, dz);
                if (AstralitaCromicaToolHelper.isProtectedOrDungeon(world, targetPos)
                        || !world.canPlayerModifyAt(player, targetPos)) {
                    continue;
                }
                BlockState state = world.getBlockState(targetPos);
                if (!isMatureCrop(state)) {
                    continue;
                }

                List<ItemStack> drops = Block.getDroppedStacks(state, world, targetPos, null, player, tool);
                Item seedItem = resolveSeedItem(state);
                boolean seedDeducted = false;
                for (ItemStack drop : drops) {
                    if (drop.isEmpty()) {
                        continue;
                    }
                    ItemStack toGive = drop.copy();
                    if (!seedDeducted && seedItem != null && toGive.isOf(seedItem)) {
                        toGive.decrement(1);
                        seedDeducted = true;
                    }
                    if (!toGive.isEmpty()) {
                        AstralitaCromicaToolHelper.giveOrDropAtPlayer(world, player, toGive);
                    }
                }

                world.setBlockState(targetPos, resetCropState(state), Block.NOTIFY_ALL);
                AstralitaCromicaToolHelper.spawnStarSparkle(world, targetPos);
                harvestedCount++;
            }
        }

        if (harvestedCount > 0) {
            world.playSound(null, centerPos.getX() + 0.5D, centerPos.getY() + 0.5D, centerPos.getZ() + 0.5D,
                    SoundEvents.ITEM_CROP_PLANT, SoundCategory.BLOCKS, 0.85F, 1.15F);
            if (!player.isCreative() && tool.isDamageable() && world.getRandom().nextFloat() < 0.75F) {
                tool.damage(1, player, slot);
            }
        }
        return harvestedCount;
    }

    private static boolean isMatureCrop(BlockState state) {
        if (state.getBlock() instanceof CropBlock crop) {
            return crop.isMature(state);
        }
        return state.isOf(Blocks.NETHER_WART) && state.get(NetherWartBlock.AGE) >= NetherWartBlock.MAX_AGE;
    }

    private static BlockState resetCropState(BlockState state) {
        if (state.getBlock() instanceof CropBlock crop) {
            return crop.withAge(0);
        }
        if (state.isOf(Blocks.NETHER_WART)) {
            return state.with(NetherWartBlock.AGE, 0);
        }
        return state;
    }

    private static Item resolveSeedItem(BlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.WHEAT) return Items.WHEAT_SEEDS;
        if (block == Blocks.CARROTS) return Items.CARROT;
        if (block == Blocks.POTATOES) return Items.POTATO;
        if (block == Blocks.BEETROOTS) return Items.BEETROOT_SEEDS;
        if (block == Blocks.TORCHFLOWER_CROP) return Items.TORCHFLOWER_SEEDS;
        if (block == Blocks.NETHER_WART) return Items.NETHER_WART;
        if (block instanceof MarijuanaCropBlock) return ModItem.MARIJUANA;
        return null;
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
        List<BlockPos> candidates = List.of();
        if (!player.isSneaking()
                && isScytheBlock(originState)
                && !AstralitaCromicaToolHelper.isProtectedOrDungeon(world, originPos)) {
            List<BlockPos> area = new ArrayList<>(26);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }
                        BlockPos next = originPos.add(dx, dy, dz);
                        BlockState st = world.getBlockState(next);
                        if (isScytheBlock(st)
                                && AstralitaCromicaToolHelper.canExtraBreak(world, player, originPos, originState, next, tool)) {
                            area.add(next);
                        }
                    }
                }
            }
            candidates = area;
        }

        List<BlockPos> broken = AstralitaCromicaToolHelper.executeExtraBreaks(world, player, originPos, tool, candidates);
        boolean drySponges = !AstralitaCromicaToolHelper.hasSilkTouch(world, tool);
        AstralitaCromicaToolHelper.collectAndRefineDrops(world, player, broken, false, drySponges);
        if (broken.size() > 1) {
            AstralitaCromicaToolHelper.spawnStarSparkle(world, originPos);
        }
    }

    private static boolean isScytheBlock(BlockState state) {
        return state.isIn(BlockTags.LEAVES)
                || state.isIn(BlockTags.HOE_MINEABLE)
                || state.isOf(Blocks.WET_SPONGE)
                || state.isOf(Blocks.SPONGE)
                || state.isOf(Blocks.HAY_BLOCK);
    }

    private static final class SyntheticUsageContext extends ItemUsageContext {
        SyntheticUsageContext(World world, PlayerEntity player, Hand hand, ItemStack stack, BlockHitResult hit) {
            super(world, player, hand, stack, hit);
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.astralita_cromica_hoe.ability").formatted(Formatting.AQUA));
        tooltip.add(Text.translatable("tooltip.prueba_no1.astralita_cromica_tool.magnet").formatted(Formatting.LIGHT_PURPLE));
        tooltip.add(Text.translatable("tooltip.prueba_no1.astralita_cromica_tool.sneak").formatted(Formatting.GRAY));
    }
}
