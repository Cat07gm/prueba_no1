package pruebano1.modid.item;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.DamageUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlocks;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Hacha de Astralita Crómica: tala integral de árboles, rompe-escudos con corte penetrante y magnetismo astral. */
public class AstralitaCromicaAxeItem extends AxeItem {

    private static final int MAX_LOG_CHAIN = 23;
    private static final int MAX_LEAF_CLEAR = 16;
    private static final float AXE_ARMOR_PENETRATION = 0.25F;
    private static final Set<UUID> CLEAVE_REENTRY_GUARD = ConcurrentHashMap.newKeySet();

    public AstralitaCromicaAxeItem(ToolMaterial material, float attackDamage, float attackSpeed, Settings settings) {
        super(material, attackDamage, attackSpeed, settings);
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.postHit(stack, target, attacker);
        if (target != null && attacker != null && target.getWorld() instanceof ServerWorld serverWorld) {
            if (target instanceof PlayerEntity targetPlayer && targetPlayer.isBlocking()) {
                ItemStack blocking = targetPlayer.getActiveItem();
                targetPlayer.disableShield(blocking.isEmpty() ? new ItemStack(Items.SHIELD) : blocking);
                serverWorld.playSound(null, target.getX(), target.getY() + 1.0D, target.getZ(),
                        SoundEvents.ITEM_SHIELD_BREAK, SoundCategory.PLAYERS, 0.9F, 1.15F);
            }
            float rawRef = Math.max(9.0F, (float) attacker.getAttributeValue(EntityAttributes.ATTACK_DAMAGE));
            applyArmorPiercingCleave(serverWorld, attacker, target, rawRef);
        }
        return result;
    }

    public static void applyArmorPiercingCleave(
            ServerWorld world,
            @Nullable LivingEntity attacker,
            @Nullable LivingEntity target,
            float rawDamage
    ) {
        if (attacker == null || target == null || !target.isAlive() || rawDamage <= 0.0F) {
            return;
        }
        UUID id = target.getUuid();
        if (!CLEAVE_REENTRY_GUARD.add(id)) {
            return;
        }
        try {
            int armor = target.getArmor();
            float toughness = (float) target.getAttributeValue(EntityAttributes.ARMOR_TOUGHNESS);
            DamageSource melee = world.getDamageSources().mobAttack(attacker);
            float postArmor = DamageUtil.getDamageLeft(target, rawDamage, melee, (float) armor, toughness);
            float mitigated = Math.max(0.0F, rawDamage - postArmor);
            float bonus = Math.max(1.5F, mitigated * AXE_ARMOR_PENETRATION);
            target.timeUntilRegen = 0;
            target.damage(world, world.getDamageSources().indirectMagic(attacker, attacker), bonus);
            AstralitaCromicaToolHelper.spawnStarBurstAtEntity(world, target);
        } finally {
            CLEAVE_REENTRY_GUARD.remove(id);
        }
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
                && isFellableStem(originState)
                && !AstralitaCromicaToolHelper.isProtectedOrDungeon(world, originPos)) {
            candidates = collectTreeChain(world, player, originPos, originState, tool);
        }

        List<BlockPos> broken = AstralitaCromicaToolHelper.executeExtraBreaks(world, player, originPos, tool, candidates);
        AstralitaCromicaToolHelper.collectAndRefineDrops(world, player, broken, false, false);
        if (broken.size() > 1) {
            AstralitaCromicaToolHelper.spawnStarSparkle(world, originPos);
        }
    }

    private static List<BlockPos> collectTreeChain(
            ServerWorld world,
            ServerPlayerEntity player,
            BlockPos originPos,
            BlockState originState,
            ItemStack tool
    ) {
        List<BlockPos> logs = new ArrayList<>(MAX_LOG_CHAIN);
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        visited.add(originPos);
        queue.add(originPos);

        while (!queue.isEmpty() && logs.size() < MAX_LOG_CHAIN) {
            BlockPos cur = queue.poll();
            for (int dy = 0; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }
                        BlockPos next = cur.add(dx, dy, dz);
                        if (!visited.add(next)) {
                            continue;
                        }
                        BlockState st = world.getBlockState(next);
                        if (!isFellableStem(st)) {
                            continue;
                        }
                        if (AstralitaCromicaToolHelper.canExtraBreak(world, player, originPos, originState, next, tool)) {
                            logs.add(next);
                            queue.add(next);
                            if (logs.size() >= MAX_LOG_CHAIN) {
                                break;
                            }
                        }
                    }
                    if (logs.size() >= MAX_LOG_CHAIN) {
                        break;
                    }
                }
                if (logs.size() >= MAX_LOG_CHAIN) {
                    break;
                }
            }
        }

        if (logs.isEmpty()) {
            return logs;
        }

        List<BlockPos> result = new ArrayList<>(logs.size() + MAX_LEAF_CLEAR);
        result.addAll(logs);
        int leavesAdded = 0;
        for (BlockPos logPos : logs) {
            if (leavesAdded >= MAX_LEAF_CLEAR) {
                break;
            }
            for (int dx = -1; dx <= 1 && leavesAdded < MAX_LEAF_CLEAR; dx++) {
                for (int dy = 0; dy <= 1 && leavesAdded < MAX_LEAF_CLEAR; dy++) {
                    for (int dz = -1; dz <= 1 && leavesAdded < MAX_LEAF_CLEAR; dz++) {
                        BlockPos leafPos = logPos.add(dx, dy, dz);
                        if (!visited.add(leafPos)) {
                            continue;
                        }
                        BlockState leafState = world.getBlockState(leafPos);
                        if ((leafState.isIn(BlockTags.LEAVES) || leafState.isOf(ModBlocks.BULBO_CROMICO))
                                && !AstralitaCromicaToolHelper.isProtectedOrDungeon(world, leafPos)
                                && world.canPlayerModifyAt(player, leafPos)) {
                            result.add(leafPos);
                            leavesAdded++;
                        }
                    }
                }
            }
        }
        return result;
    }

    private static boolean isFellableStem(BlockState state) {
        return state.isIn(BlockTags.LOGS)
                || state.isIn(BlockTags.WART_BLOCKS)
                || state.isOf(Blocks.MANGROVE_ROOTS)
                || state.isOf(ModBlocks.TALLO_CORALINO_ASTRAL);
    }

    public static void clearServerCaches() {
        CLEAVE_REENTRY_GUARD.clear();
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.astralita_cromica_axe.ability").formatted(Formatting.AQUA));
        tooltip.add(Text.translatable("tooltip.prueba_no1.astralita_cromica_axe.cleave").formatted(Formatting.GOLD));
        tooltip.add(Text.translatable("tooltip.prueba_no1.astralita_cromica_tool.sneak").formatted(Formatting.GRAY));
    }
}
