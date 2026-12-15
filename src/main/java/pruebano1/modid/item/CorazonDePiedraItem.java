package pruebano1.modid.item;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.advancement.criterion.Criteria;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.event.GameEvent;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.inventory.PlayerPocketSlotAccess;
import pruebano1.modid.network.PocketTotemPopPayload;
import pruebano1.modid.world.AntiLonTerryDungeonManager;
import pruebano1.modid.world.DownedStateManager;
import pruebano1.modid.world.ModAdvancements;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Tótem de escape de minas: al quedar con 3 corazones o menos, teletransporta al bloque más superior. */
public class CorazonDePiedraItem extends Item {

    public static final float TRIGGER_HEALTH_THRESHOLD = 6.0F;
    private static final long ACTIVATION_COOLDOWN_TICKS = 60L;
    private static final Map<UUID, Long> LAST_TRIGGER_TICK = new ConcurrentHashMap<>();

    public CorazonDePiedraItem(Settings settings) {
        super(settings);
    }

    private record ConsumedHeart(ItemStack stack, boolean fromPocket) {
    }

    public static boolean tryActivate(
            @Nullable ServerWorld world,
            @Nullable ServerPlayerEntity player,
            boolean fromDamageEvent
    ) {
        if (world == null || player == null || !player.isAlive() || player.isSpectator() || DownedStateManager.isDowned(player)) {
            return false;
        }
        float hp = player.getHealth();
        if (hp <= 0.0F || hp > TRIGGER_HEALTH_THRESHOLD) {
            return false;
        }
        if (AntiLonTerryDungeonManager.shouldCollideWithBarrier(player)) {
            return false;
        }
        if (!hasEquipped(player)) {
            return false;
        }

        long now = world.getTime();
        Long prev = LAST_TRIGGER_TICK.get(player.getUuid());
        if (prev != null && now >= prev && (now - prev) < ACTIVATION_COOLDOWN_TICKS) {
            return false;
        }

        if (!fromDamageEvent) {
            int topY = world.getTopY(Heightmap.Type.MOTION_BLOCKING, player.getBlockX(), player.getBlockZ());
            boolean undergroundOrCovered = player.getBlockY() < topY - 1 || !world.isSkyVisible(player.getBlockPos());
            if (!undergroundOrCovered) {
                return false;
            }
        }

        ConsumedHeart consumed = findAndConsumeEquipped(player);
        if (consumed == null) {
            return false;
        }
        LAST_TRIGGER_TICK.put(player.getUuid(), now);

        ItemStack consumedCopy = consumed.stack();
        player.incrementStat(Stats.USED.getOrCreateStat(ModItem.CORAZON_DE_PIEDRA));
        Criteria.USED_TOTEM.trigger(player, consumedCopy);
        player.emitGameEvent(GameEvent.ITEM_INTERACT_FINISH);
        ServerPlayNetworking.send(player, new PocketTotemPopPayload(consumedCopy));
        world.sendEntityStatus(player, EntityStatuses.USE_TOTEM_OF_UNDYING);
        ModAdvancements.grant(player, "no_te_recomiendo_una_relacion");

        double originX = player.getX();
        double originY = player.getY();
        double originZ = player.getZ();
        BlockStateParticleEffect stoneDust = new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.STONE.getDefaultState());
        world.spawnParticles(stoneDust, originX, originY + 0.9D, originZ, 22, 0.45D, 0.55D, 0.45D, 0.08D);
        world.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, originX, originY + 1.0D, originZ, 20, 0.40D, 0.55D, 0.40D, 0.14D);

        Vec3d dest = resolveTopSurfaceDestination(world, player);
        player.fallDistance = 0.0F;
        player.onLanding();
        player.setVelocity(Vec3d.ZERO);
        if (player.isOnFire()) {
            player.extinguish();
        }
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 60, 1, false, true, true));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 80, 1, false, true, true));

        player.teleport(world, dest.x, dest.y, dest.z, Set.of(), player.getYaw(), player.getPitch(), true);

        world.spawnParticles(stoneDust, dest.x, dest.y + 0.5D, dest.z, 24, 0.50D, 0.50D, 0.50D, 0.08D);
        world.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, dest.x, dest.y + 1.0D, dest.z, 26, 0.45D, 0.65D, 0.45D, 0.16D);
        world.playSound(null, dest.x, dest.y, dest.z, SoundEvents.BLOCK_STONE_BREAK, SoundCategory.PLAYERS, 1.1F, 0.85F);
        world.playSound(null, dest.x, dest.y, dest.z, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 0.95F, 1.15F);

        MinecraftServer server = world.getServer();
        String playerName = player.getDisplayName().getString();
        Text chatMessage = Text.literal("[Tótem] ").formatted(Formatting.DARK_GRAY)
                .append(Text.literal(playerName + " consumió corazon de piedra Unu").formatted(Formatting.GRAY));
        server.getPlayerManager().broadcast(chatMessage, false);
        return true;
    }

    private static boolean hasEquipped(ServerPlayerEntity player) {
        for (Hand hand : Hand.values()) {
            if (player.getStackInHand(hand).isOf(ModItem.CORAZON_DE_PIEDRA)) {
                return true;
            }
        }
        if (player instanceof PlayerPocketSlotAccess pocketAccess) {
            return pocketAccess.pruebaNo1$getPocketStack().isOf(ModItem.CORAZON_DE_PIEDRA);
        }
        return false;
    }

    @Nullable
    private static ConsumedHeart findAndConsumeEquipped(ServerPlayerEntity player) {
        for (Hand hand : Hand.values()) {
            ItemStack stack = player.getStackInHand(hand);
            if (stack.isOf(ModItem.CORAZON_DE_PIEDRA)) {
                ItemStack copy = stack.copyWithCount(1);
                if (!player.isCreative()) {
                    stack.decrement(1);
                }
                return new ConsumedHeart(copy, false);
            }
        }
        if (player instanceof PlayerPocketSlotAccess pocketAccess) {
            ItemStack pocket = pocketAccess.pruebaNo1$getPocketStack();
            if (pocket.isOf(ModItem.CORAZON_DE_PIEDRA)) {
                ItemStack copy = pocket.copyWithCount(1);
                if (!player.isCreative()) {
                    ItemStack remaining = pocket.copy();
                    remaining.decrement(1);
                    pocketAccess.pruebaNo1$setPocketStack(remaining.isEmpty() ? ItemStack.EMPTY : remaining);
                }
                return new ConsumedHeart(copy, true);
            }
        }
        return null;
    }

    private static Vec3d resolveTopSurfaceDestination(ServerWorld world, ServerPlayerEntity player) {
        int bx = player.getBlockX();
        int bz = player.getBlockZ();
        world.getChunk(bx >> 4, bz >> 4);

        if (world.getDimension().hasCeiling()) {
            int maxCeilingY = Math.min(world.getTopYInclusive() - 2, world.getBottomY() + world.getDimension().logicalHeight() - 3);
            for (int r = 0; r <= 3; r++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                            continue;
                        }
                        int cx = bx + dx;
                        int cz = bz + dz;
                        world.getChunk(cx >> 4, cz >> 4);
                        for (int y = maxCeilingY; y >= world.getBottomY() + 1; y--) {
                            BlockPos feet = new BlockPos(cx, y, cz);
                            if (isSafeStandingColumn(world, feet)) {
                                return new Vec3d(cx + 0.5D, y, cz + 0.5D);
                            }
                        }
                    }
                }
            }
            return new Vec3d(bx + 0.5D, Math.max(world.getBottomY() + 32, player.getBlockY()), bz + 0.5D);
        }

        int centerTopY = world.getTopY(Heightmap.Type.MOTION_BLOCKING, bx, bz);
        if (centerTopY > world.getBottomY() + 1) {
            BlockPos centerPos = new BlockPos(bx, centerTopY, bz);
            if (!isHazardGround(world.getBlockState(centerPos.down()))) {
                return new Vec3d(bx + 0.5D, centerTopY, bz + 0.5D);
            }
        }

        for (int r = 1; r <= 4; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue;
                    }
                    int cx = bx + dx;
                    int cz = bz + dz;
                    world.getChunk(cx >> 4, cz >> 4);
                    int topY = world.getTopY(Heightmap.Type.MOTION_BLOCKING, cx, cz);
                    if (topY > world.getBottomY() + 1) {
                        BlockPos feet = new BlockPos(cx, topY, cz);
                        if (!isHazardGround(world.getBlockState(feet.down()))) {
                            return new Vec3d(cx + 0.5D, topY, cz + 0.5D);
                        }
                    }
                }
            }
        }

        int fallbackY = Math.max(centerTopY, world.getBottomY() + 64);
        return new Vec3d(bx + 0.5D, fallbackY, bz + 0.5D);
    }

    private static boolean isSafeStandingColumn(ServerWorld world, BlockPos feet) {
        BlockState floor = world.getBlockState(feet.down());
        if (floor.isAir() || !floor.getFluidState().isEmpty() || isHazardGround(floor)) {
            return false;
        }
        if (floor.getCollisionShape(world, feet.down()).isEmpty()) {
            return false;
        }
        BlockState atFeet = world.getBlockState(feet);
        BlockState atHead = world.getBlockState(feet.up());
        return atFeet.getFluidState().isEmpty()
                && atHead.getFluidState().isEmpty()
                && atFeet.getCollisionShape(world, feet).isEmpty()
                && atHead.getCollisionShape(world, feet.up()).isEmpty();
    }

    private static boolean isHazardGround(BlockState ground) {
        Block b = ground.getBlock();
        return b == Blocks.LAVA
                || b == Blocks.FIRE
                || b == Blocks.SOUL_FIRE
                || b == Blocks.MAGMA_BLOCK
                || b == Blocks.CACTUS
                || b == Blocks.CAMPFIRE
                || b == Blocks.SOUL_CAMPFIRE
                || b == Blocks.POWDER_SNOW
                || b == Blocks.SWEET_BERRY_BUSH
                || b == Blocks.WITHER_ROSE
                || !ground.getFluidState().isEmpty();
    }

    public static void onPlayerDisconnect(@Nullable UUID uuid) {
        if (uuid != null) {
            LAST_TRIGGER_TICK.remove(uuid);
        }
    }

    public static void clearServerCaches() {
        LAST_TRIGGER_TICK.clear();
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.corazon_de_piedra.line1").formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("tooltip.prueba_no1.corazon_de_piedra.line2").formatted(Formatting.RED));
    }
}
