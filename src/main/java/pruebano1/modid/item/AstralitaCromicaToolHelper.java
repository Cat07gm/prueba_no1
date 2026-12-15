package pruebano1.modid.item;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.ModParticles;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.world.LobbyTowerManager;
import pruebano1.modid.world.WhiteHousePrisonManager;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Utilidades compartidas para minado crómico, magnetismo astral, refinado y protección de zonas. */
public final class AstralitaCromicaToolHelper {

    public static final ThreadLocal<Boolean> EXTRA_BREAK_GUARD = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final Map<UUID, Direction> LAST_MINED_FACE = new ConcurrentHashMap<>();

    private AstralitaCromicaToolHelper() {
    }

    public static boolean isAstralitaTool(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item instanceof AstralitaCromicaPickaxeItem
                || item instanceof AstralitaCromicaAxeItem
                || item instanceof AstralitaCromicaShovelItem
                || item instanceof AstralitaCromicaHoeItem;
    }

    public static void captureHitFace(@Nullable PlayerEntity player) {
        if (player == null || player.getWorld().isClient()) {
            return;
        }
        if (!isAstralitaTool(player.getMainHandStack())) {
            return;
        }
        HitResult hit = player.raycast(player.getBlockInteractionRange() + 1.0D, 1.0F, false);
        Direction face = (hit instanceof BlockHitResult bhr)
                ? bhr.getSide()
                : Direction.getEntityFacingOrder(player)[0];
        LAST_MINED_FACE.put(player.getUuid(), face);
    }

    public static Direction getMinedFaceOrFallback(PlayerEntity player) {
        Direction cached = LAST_MINED_FACE.get(player.getUuid());
        return cached != null ? cached : Direction.getEntityFacingOrder(player)[0];
    }

    public static void onPlayerDisconnect(@Nullable UUID playerUuid) {
        if (playerUuid != null) {
            LAST_MINED_FACE.remove(playerUuid);
        }
    }

    public static void clearServerCaches() {
        LAST_MINED_FACE.clear();
    }

    public static boolean hasSilkTouch(@Nullable World world, @Nullable ItemStack stack) {
        if (world == null || stack == null || stack.isEmpty()) {
            return false;
        }
        var registryOpt = world.getRegistryManager().getOptional(RegistryKeys.ENCHANTMENT);
        if (registryOpt.isEmpty()) {
            return false;
        }
        RegistryEntry<Enchantment> silk = registryOpt.get().getOrThrow(Enchantments.SILK_TOUCH);
        return EnchantmentHelper.getLevel(silk, stack) > 0;
    }

    public static float boostVoidAndObsidianSpeed(float baseSpeed, BlockState state) {
        if (baseSpeed <= 1.0F || state == null) {
            return baseSpeed;
        }
        if (state.isOf(ModBlocks.ASTRALITA_ORE)
                || state.isOf(ModBlocks.ASTRALITA_CROMICA_BLOCK)
                || state.isOf(Blocks.END_STONE)
                || state.isOf(Blocks.END_STONE_BRICKS)
                || state.isOf(Blocks.OBSIDIAN)
                || state.isOf(Blocks.CRYING_OBSIDIAN)
                || state.isOf(Blocks.ANCIENT_DEBRIS)) {
            return baseSpeed * 1.45F;
        }
        return baseSpeed;
    }

    public static void applyChromicDurabilitySaver(ItemStack stack, World world, BlockState state, LivingEntity miner) {
        if (stack.isEmpty() || world.isClient() || EXTRA_BREAK_GUARD.get()) {
            return;
        }
        if (miner instanceof PlayerEntity p && p.isCreative()) {
            return;
        }
        if (state.getHardness(world, miner.getBlockPos()) > 0.0F
                && stack.isDamageable()
                && stack.getDamage() > 0
                && world.getRandom().nextFloat() < 0.25F) {
            stack.setDamage(stack.getDamage() - 1);
        }
    }

    public static boolean isProtectedOrDungeon(ServerWorld world, BlockPos pos) {
        return Prueba_no1.isPosInAnyModDungeon(world, pos)
                || WhiteHousePrisonManager.isProtectedPrisonBlock(world, pos)
                || LobbyTowerManager.isProtected(world, pos);
    }

    public static boolean canExtraBreak(
            ServerWorld world,
            ServerPlayerEntity player,
            BlockPos originPos,
            BlockState originState,
            BlockPos targetPos,
            ItemStack tool
    ) {
        if (targetPos.equals(originPos) || isProtectedOrDungeon(world, targetPos) || !world.canPlayerModifyAt(player, targetPos)) {
            return false;
        }
        BlockState targetState = world.getBlockState(targetPos);
        if (targetState.isAir() || targetState.hasBlockEntity() || !targetState.getFluidState().isEmpty()) {
            return false;
        }
        float targetHardness = targetState.getHardness(world, targetPos);
        if (targetHardness < 0.0F) {
            return false;
        }
        float originHardness = Math.max(0.2F, originState.getHardness(world, originPos));
        if (targetHardness > originHardness + 12.0F && !targetState.isOf(originState.getBlock())) {
            return false;
        }
        return tool.isSuitableFor(targetState);
    }

    public static List<BlockPos> getPlane3x3Positions(BlockPos origin, Direction hitFace) {
        List<BlockPos> result = new ArrayList<>(8);
        Direction.Axis axis = hitFace.getAxis();
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                if (a == 0 && b == 0) {
                    continue;
                }
                BlockPos target = switch (axis) {
                    case Y -> origin.add(a, 0, b);
                    case X -> origin.add(0, a, b);
                    case Z -> origin.add(a, b, 0);
                };
                result.add(target);
            }
        }
        return result;
    }

    public static List<BlockPos> executeExtraBreaks(
            ServerWorld world,
            ServerPlayerEntity player,
            BlockPos originPos,
            ItemStack tool,
            List<BlockPos> candidates
    ) {
        List<BlockPos> broken = new ArrayList<>(candidates.size() + 1);
        broken.add(originPos);
        if (candidates.isEmpty() || EXTRA_BREAK_GUARD.get()) {
            return broken;
        }

        int startDamage = tool.getDamage();
        EXTRA_BREAK_GUARD.set(Boolean.TRUE);
        try {
            for (BlockPos targetPos : candidates) {
                if (!player.getMainHandStack().isOf(tool.getItem())) {
                    break;
                }
                if (tool.isDamageable() && tool.getDamage() >= tool.getMaxDamage() - 1) {
                    break;
                }
                if (player.interactionManager.tryBreakBlock(targetPos)) {
                    broken.add(targetPos);
                }
            }
        } finally {
            EXTRA_BREAK_GUARD.set(Boolean.FALSE);
        }

        if (!player.isCreative() && tool.isDamageable() && broken.size() > 1) {
            int maxAllowed = tool.getMaxDamage() - 1;
            int keptExtraCost = world.getRandom().nextFloat() < 0.65F ? 1 : 0;
            int targetDmg = Math.min(maxAllowed, startDamage + keptExtraCost);
            if (tool.getDamage() > targetDmg) {
                tool.setDamage(targetDmg);
            }
        }
        return broken;
    }

    public static void collectAndRefineDrops(
            ServerWorld world,
            ServerPlayerEntity player,
            Collection<BlockPos> brokenPositions,
            boolean autoSmeltMetals,
            boolean smeltSponges
    ) {
        if (brokenPositions.isEmpty()) {
            return;
        }
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos p : brokenPositions) {
            if (p.getX() < minX) minX = p.getX();
            if (p.getY() < minY) minY = p.getY();
            if (p.getZ() < minZ) minZ = p.getZ();
            if (p.getX() > maxX) maxX = p.getX();
            if (p.getY() > maxY) maxY = p.getY();
            if (p.getZ() > maxZ) maxZ = p.getZ();
        }
        Box searchBox = new Box(
                minX - 1.5D, minY - 1.5D, minZ - 1.5D,
                maxX + 2.5D, maxY + 2.5D, maxZ + 2.5D
        );

        int bonusSmeltXp = 0;
        for (ItemEntity itemEntity : world.getEntitiesByClass(ItemEntity.class, searchBox, e -> e.isAlive() && e.age <= 2)) {
            ItemStack stack = itemEntity.getStack();
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack working = stack.copy();
            if (autoSmeltMetals) {
                Item smelted = getAutoSmeltedOreItem(working.getItem());
                if (smelted != null) {
                    bonusSmeltXp += working.getCount();
                    working = new ItemStack(smelted, working.getCount());
                }
            }
            if (smeltSponges && working.isOf(Items.WET_SPONGE)) {
                working = new ItemStack(Items.SPONGE, working.getCount());
            }

            if (player.getInventory().insertStack(working)) {
                itemEntity.discard();
            } else {
                itemEntity.setStack(working);
                itemEntity.resetPickupDelay();
                itemEntity.refreshPositionAndAngles(player.getX(), player.getY() + 0.35D, player.getZ(), 0.0F, 0.0F);
                itemEntity.setVelocity(0.0D, 0.05D, 0.0D);
            }
        }

        for (ExperienceOrbEntity orb : world.getEntitiesByClass(ExperienceOrbEntity.class, searchBox, e -> e.isAlive() && e.age <= 2)) {
            orb.setPosition(player.getX(), player.getY() + 0.5D, player.getZ());
            orb.onPlayerCollision(player);
        }
        if (bonusSmeltXp > 0) {
            player.addExperience(bonusSmeltXp);
        }
    }

    public static void giveOrDropAtPlayer(ServerWorld world, ServerPlayerEntity player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        ItemStack copy = stack.copy();
        if (player.getInventory().insertStack(copy)) {
            return;
        }
        ItemEntity drop = new ItemEntity(world, player.getX(), player.getY() + 0.45D, player.getZ(), copy);
        drop.resetPickupDelay();
        world.spawnEntity(drop);
    }

    public static void spawnStarSparkle(ServerWorld world, BlockPos pos) {
        world.spawnParticles(ModParticles.ASTRALITA_STAR,
                pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                2, 0.25D, 0.25D, 0.25D, 0.02D);
    }

    @Nullable
    private static Item getAutoSmeltedOreItem(Item raw) {
        if (raw == Items.RAW_IRON) return Items.IRON_INGOT;
        if (raw == Items.RAW_GOLD) return Items.GOLD_INGOT;
        if (raw == Items.RAW_COPPER) return Items.COPPER_INGOT;
        if (raw == ModItem.RAW_SCARLET) return ModItem.SCARLET_INGOT;
        if (raw == Items.ANCIENT_DEBRIS) return Items.NETHERITE_SCRAP;
        return null;
    }

    public static void onAfterBlockBroken(World world, PlayerEntity player, BlockPos pos, BlockState state) {
        if (!(world instanceof ServerWorld serverWorld) || !(player instanceof ServerPlayerEntity serverPlayer)) {
            return;
        }
        if (EXTRA_BREAK_GUARD.get() || state == null) {
            return;
        }
        ItemStack tool = serverPlayer.getMainHandStack();
        if (!isAstralitaTool(tool)) {
            return;
        }
        Item item = tool.getItem();
        if (item instanceof AstralitaCromicaPickaxeItem pickaxe) {
            pickaxe.handleAfterBreak(serverWorld, serverPlayer, pos, state, tool);
        } else if (item instanceof AstralitaCromicaAxeItem axe) {
            axe.handleAfterBreak(serverWorld, serverPlayer, pos, state, tool);
        } else if (item instanceof AstralitaCromicaShovelItem shovel) {
            shovel.handleAfterBreak(serverWorld, serverPlayer, pos, state, tool);
        } else if (item instanceof AstralitaCromicaHoeItem hoe) {
            hoe.handleAfterBreak(serverWorld, serverPlayer, pos, state, tool);
        }
    }

    public static void spawnStarBurstAtEntity(ServerWorld world, Entity entity) {
        world.spawnParticles(ModParticles.ASTRALITA_STAR,
                entity.getX(), entity.getBodyY(0.55D), entity.getZ(),
                5, 0.28D, 0.30D, 0.28D, 0.04D);
    }
}
