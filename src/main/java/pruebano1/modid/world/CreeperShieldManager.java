package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.passive.CatEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModSounds;
import pruebano1.modid.entity.CatPanaAccess;
import pruebano1.modid.item.MarijuanaFoodHelper;
import pruebano1.modid.network.CreeperShieldSyncPayload;
import pruebano1.modid.network.CreeperShieldTriggerPayload;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Lógica de interacción con gatos ("xd ok pana") y escudo anti-Creeper azul/dorado. */
public final class CreeperShieldManager {

    private static final int BLUE_DURATION_TICKS = 200;      // 10 segundos (0:00 - 0:10)
    private static final int GOLD_FUNK_DURATION_TICKS = 500; // 25 segundos (0:00 - 0:25)
    private static final Map<UUID, Long> LAST_ABSORB_TICK = new ConcurrentHashMap<>();

    private CreeperShieldManager() {
    }

    public static boolean isInfusedFish(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !MarijuanaFoodHelper.isMarijuanaInfused(stack)) {
            return false;
        }
        return stack.isIn(ItemTags.FISHES)
                || stack.isOf(Items.COD)
                || stack.isOf(Items.COOKED_COD)
                || stack.isOf(Items.SALMON)
                || stack.isOf(Items.COOKED_SALMON)
                || stack.isOf(Items.TROPICAL_FISH)
                || stack.isOf(Items.PUFFERFISH);
    }

    public static ActionResult handleEntityUse(PlayerEntity player, World world, Hand hand, Entity entity) {
        if (!(entity instanceof CatEntity cat) || !cat.isAlive() || player.isSpectator()) {
            return ActionResult.PASS;
        }
        ItemStack stack = player.getStackInHand(hand);
        boolean holdingMercancia = stack.isOf(ModBlocks.MERCANCIA.asItem());
        boolean holdingInfusedFish = isInfusedFish(stack);
        if (!holdingMercancia && !holdingInfusedFish) {
            return ActionResult.PASS;
        }
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (!(cat instanceof CatPanaAccess catAccess) || !(world instanceof ServerWorld sw) || !(player instanceof ServerPlayerEntity sp)) {
            return ActionResult.PASS;
        }
        if (catAccess.pruebaNo1$getPanaMode() != CatPanaAccess.PANA_NONE) {
            return ActionResult.SUCCESS;
        }

        if (holdingMercancia) {
            int fed = catAccess.pruebaNo1$getMercanciaFed();
            if (fed >= 3) {
                sp.sendMessage(Text.literal("Mercancía 3/3 lista · ¡Dale 1 pescado potenciado!").formatted(Formatting.GOLD), true);
                return ActionResult.SUCCESS;
            }
            int needed = 3 - fed;
            int take = sp.isCreative() ? needed : Math.min(needed, stack.getCount());
            if (take <= 0) {
                return ActionResult.SUCCESS;
            }
            if (!sp.isCreative()) {
                stack.decrement(take);
            }
            int updated = fed + take;
            catAccess.pruebaNo1$setMercanciaFed(updated);
            sw.playSound(
                    null,
                    cat.getX(), cat.getY(), cat.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                    SoundCategory.PLAYERS,
                    0.9F,
                    0.9F + 0.15F * updated
            );
            sw.spawnParticles(
                    updated >= 3 ? ParticleTypes.WAX_ON : ParticleTypes.HAPPY_VILLAGER,
                    cat.getX(), cat.getY() + 0.55D, cat.getZ(),
                    updated >= 3 ? 12 : 6,
                    0.28D, 0.25D, 0.28D,
                    0.02D
            );
            if (updated >= 3) {
                sp.sendMessage(Text.literal("Mercancía 3/3 · ¡Ahora dale 1 pescado potenciado!").formatted(Formatting.GOLD), true);
            } else {
                sp.sendMessage(Text.literal("Mercancía entregada al gato: " + updated + "/3").formatted(Formatting.YELLOW), true);
            }
            return ActionResult.SUCCESS;
        }

        // Pescado potenciado
        if (!sp.isCreative()) {
            stack.decrement(1);
        }
        if (catAccess.pruebaNo1$getMercanciaFed() >= 3) {
            catAccess.pruebaNo1$setMercanciaFed(0);
            catAccess.pruebaNo1$startPanaTransformation(CatPanaAccess.PANA_GOLD_FUNK, GOLD_FUNK_DURATION_TICKS);
            sw.playSound(null, cat.getX(), cat.getY(), cat.getZ(), ModSounds.XD_OK_PANA_FUNK, SoundCategory.PLAYERS, 1.45F, 1.0F);
            grantGoldenShield(sp);
        } else {
            catAccess.pruebaNo1$startPanaTransformation(CatPanaAccess.PANA_BLUE, BLUE_DURATION_TICKS);
            sw.playSound(null, cat.getX(), cat.getY(), cat.getZ(), ModSounds.XD_OK_PANA, SoundCategory.PLAYERS, 1.35F, 1.0F);
            grantBlueShield(sp);
        }
        return ActionResult.SUCCESS;
    }

    public static void grantBlueShield(ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        CreeperShieldState state = CreeperShieldState.get(server);
        CreeperShieldState.Entry current = state.getShield(player.getUuid());
        if (current.tier() == CreeperShieldState.TIER_GOLD && current.charges() > 0) {
            // Los usos no se acumulan: conserva el escudo dorado superior sin sumar usos
            syncToPlayer(player, state);
            player.sendMessage(
                    Text.literal("✦ Ya tienes el Escudo Anti-Creeper Dorado activo (" + current.charges() + "/10 usos)").formatted(Formatting.GOLD),
                    true
            );
            return;
        }
        state.setShield(player.getUuid(), CreeperShieldState.TIER_BLUE, CreeperShieldState.BLUE_MAX_CHARGES);
        syncToPlayer(player, state);
        player.sendMessage(Text.literal("✦ Escudo Anti-Creeper Azul activado (1 uso)").formatted(Formatting.AQUA), true);
    }

    public static void grantGoldenShield(ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        CreeperShieldState state = CreeperShieldState.get(server);
        // Fija exactamente 10 usos; no acumula sobre usos anteriores
        state.setShield(player.getUuid(), CreeperShieldState.TIER_GOLD, CreeperShieldState.GOLD_MAX_CHARGES);
        syncToPlayer(player, state);
        player.sendMessage(Text.literal("✦ Escudo Anti-Creeper Dorado activado (10 usos)").formatted(Formatting.GOLD), true);
    }

    public static boolean isCreeperExplosion(DamageSource source) {
        if (source == null || !source.isIn(DamageTypeTags.IS_EXPLOSION)) {
            return false;
        }
        return source.getAttacker() instanceof CreeperEntity || source.getSource() instanceof CreeperEntity;
    }

    public static boolean tryAbsorbCreeperExplosion(ServerPlayerEntity player, ServerWorld world, DamageSource source) {
        if (player == null || world == null || !isCreeperExplosion(source)) {
            return false;
        }
        long now = world.getTime();
        Long lastTick = LAST_ABSORB_TICK.get(player.getUuid());
        if (lastTick != null && now - lastTick >= 0L && now - lastTick <= 8L) {
            return true;
        }
        MinecraftServer server = world.getServer();
        if (server == null) {
            return false;
        }
        CreeperShieldState state = CreeperShieldState.get(server);
        CreeperShieldState.Entry entry = state.getShield(player.getUuid());
        if (entry.charges() <= 0 || entry.tier() == CreeperShieldState.TIER_NONE) {
            return false;
        }

        boolean wasGold = entry.tier() == CreeperShieldState.TIER_GOLD;
        int remaining = Math.max(0, entry.charges() - 1);
        int nextTier = remaining > 0 ? entry.tier() : CreeperShieldState.TIER_NONE;
        state.setShield(player.getUuid(), nextTier, remaining);
        LAST_ABSORB_TICK.put(player.getUuid(), now);
        syncToPlayer(player, state);

        CreeperShieldTriggerPayload triggerPayload = new CreeperShieldTriggerPayload(player.getUuid(), wasGold);
        ServerPlayNetworking.send(player, triggerPayload);
        for (ServerPlayerEntity watcher : PlayerLookup.tracking(player)) {
            if (watcher != player) {
                ServerPlayNetworking.send(watcher, triggerPayload);
            }
        }

        world.playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_SHIELD_BLOCK,
                SoundCategory.PLAYERS,
                1.1F,
                wasGold ? 1.25F : 1.10F
        );
        world.playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLOCK_BEACON_DEACTIVATE,
                SoundCategory.PLAYERS,
                0.85F,
                1.65F
        );
        return true;
    }

    public static boolean wasAbsorbedOnTick(ServerPlayerEntity player, long worldTime) {
        if (player == null) {
            return false;
        }
        Long lastTick = LAST_ABSORB_TICK.get(player.getUuid());
        return lastTick != null && Math.abs(worldTime - lastTick) <= 1L;
    }

    public static void syncToPlayer(ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) {
            return;
        }
        syncToPlayer(player, CreeperShieldState.get(player.getServer()));
    }

    private static void syncToPlayer(ServerPlayerEntity player, CreeperShieldState state) {
        CreeperShieldState.Entry entry = state.getShield(player.getUuid());
        ServerPlayNetworking.send(player, new CreeperShieldSyncPayload(entry.tier(), entry.charges()));
    }
}
