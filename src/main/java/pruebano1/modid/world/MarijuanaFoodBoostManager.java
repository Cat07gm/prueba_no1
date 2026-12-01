package pruebano1.modid.world;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import pruebano1.modid.ModParticles;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Gestión de estado y lógica del sistema. */
public final class MarijuanaFoodBoostManager {

    public static final int BOOST_DURATION_TICKS = 300;

    private static final Map<UUID, BoostState> ACTIVE_BOOSTS = new HashMap<>();

    private MarijuanaFoodBoostManager() {
    }

    private static final class EffectTrack {
        boolean hasUnderlying;
        int underlyingAmp;
        long underlyingExpireTick;
        boolean underlyingInfinite;
        boolean underlyingAmbient;
        boolean underlyingParticles;
        boolean underlyingIcon;
        int boostedAmp;
    }

    private static final class BoostState {
        long boostExpireTick;
        final EffectTrack regen = new EffectTrack();
        final EffectTrack resist = new EffectTrack();
    }

    public static void clearAll() {
        ACTIVE_BOOSTS.clear();
    }

    public static void onPlayerDisconnectOrDeath(ServerPlayerEntity player) {
        if (player != null) {
            ACTIVE_BOOSTS.remove(player.getUuid());
        }
    }

    public static void onEatInfusedFood(ServerPlayerEntity player) {
        if (player == null || player.getWorld().isClient()) {
            return;
        }
        ServerWorld world = player.getServerWorld();
        long now = world.getTime();
        BoostState existing = ACTIVE_BOOSTS.get(player.getUuid());

        if (existing == null) {
            BoostState state = new BoostState();
            state.boostExpireTick = now + BOOST_DURATION_TICKS;
            initTrack(player, now, StatusEffects.REGENERATION, state.regen);
            initTrack(player, now, StatusEffects.RESISTANCE, state.resist);
            ACTIVE_BOOSTS.put(player.getUuid(), state);
        } else {
            existing.boostExpireTick = now + BOOST_DURATION_TICKS;
            refreshTrack(player, now, StatusEffects.REGENERATION, existing.regen);
            refreshTrack(player, now, StatusEffects.RESISTANCE, existing.resist);
        }

        world.spawnParticles(
                ModParticles.WEED_LEAF,
                player.getX(),
                player.getBodyY(0.65D),
                player.getZ(),
                6,
                0.35D, 0.35D, 0.35D, 0.02D
        );
    }

    public static void tickServer(MinecraftServer server) {
        if (ACTIVE_BOOSTS.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, BoostState>> it = ACTIVE_BOOSTS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, BoostState> entry = it.next();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            if (player == null || !player.isAlive()) {
                it.remove();
                continue;
            }
            BoostState state = entry.getValue();
            long now = player.getServerWorld().getTime();

            if (!player.hasStatusEffect(StatusEffects.REGENERATION)
                    && !player.hasStatusEffect(StatusEffects.RESISTANCE)
                    && now < state.boostExpireTick - 2L) {
                it.remove();
                continue;
            }

            if (now >= state.boostExpireTick) {
                endTrack(player, now, StatusEffects.REGENERATION, state.regen);
                endTrack(player, now, StatusEffects.RESISTANCE, state.resist);
                it.remove();
            } else {
                tickUnderlyingExpiry(player, now, state.boostExpireTick, StatusEffects.REGENERATION, state.regen);
                tickUnderlyingExpiry(player, now, state.boostExpireTick, StatusEffects.RESISTANCE, state.resist);
            }
        }
    }

    private static void initTrack(
            ServerPlayerEntity player,
            long now,
            RegistryEntry<StatusEffect> effect,
            EffectTrack track
    ) {
        StatusEffectInstance cur = player.getStatusEffect(effect);
        if (cur == null) {
            track.hasUnderlying = false;
            track.underlyingAmp = 0;
            track.underlyingExpireTick = 0L;
            track.underlyingInfinite = false;
            track.underlyingAmbient = false;
            track.underlyingParticles = true;
            track.underlyingIcon = true;
            track.boostedAmp = 0;
            player.addStatusEffect(new StatusEffectInstance(
                    effect, BOOST_DURATION_TICKS, 0, false, true, true
            ));
            return;
        }

        track.hasUnderlying = true;
        track.underlyingAmp = cur.getAmplifier();
        track.underlyingInfinite = cur.isInfinite();
        track.underlyingExpireTick = cur.isInfinite() ? Long.MAX_VALUE : now + cur.getDuration();
        track.underlyingAmbient = cur.isAmbient();
        track.underlyingParticles = cur.shouldShowParticles();
        track.underlyingIcon = cur.shouldShowIcon();
        track.boostedAmp = Math.min(255, cur.getAmplifier() + 1);

        player.addStatusEffect(new StatusEffectInstance(
                effect,
                BOOST_DURATION_TICKS,
                track.boostedAmp,
                track.underlyingAmbient,
                track.underlyingParticles,
                track.underlyingIcon
        ));
    }

    private static void refreshTrack(
            ServerPlayerEntity player,
            long now,
            RegistryEntry<StatusEffect> effect,
            EffectTrack track
    ) {
        StatusEffectInstance cur = player.getStatusEffect(effect);
        if (cur != null && cur.getAmplifier() > track.boostedAmp) {
            // Sección auxiliar
            track.hasUnderlying = true;
            track.underlyingAmp = cur.getAmplifier();
            track.underlyingInfinite = cur.isInfinite();
            track.underlyingExpireTick = cur.isInfinite() ? Long.MAX_VALUE : now + cur.getDuration();
            track.underlyingAmbient = cur.isAmbient();
            track.underlyingParticles = cur.shouldShowParticles();
            track.underlyingIcon = cur.shouldShowIcon();
            track.boostedAmp = Math.min(255, cur.getAmplifier() + 1);
        }

        // Mantener el nivel actual y solo reiniciar la duración a 15s (300 ticks)
        player.addStatusEffect(new StatusEffectInstance(
                effect,
                BOOST_DURATION_TICKS,
                track.boostedAmp,
                track.hasUnderlying && track.underlyingAmbient,
                !track.hasUnderlying || track.underlyingParticles,
                !track.hasUnderlying || track.underlyingIcon
        ));
    }

    private static void tickUnderlyingExpiry(
            ServerPlayerEntity player,
            long now,
            long boostExpireTick,
            RegistryEntry<StatusEffect> effect,
            EffectTrack track
    ) {
        if (!track.hasUnderlying || track.underlyingInfinite || now < track.underlyingExpireTick) {
            return;
        }
        track.hasUnderlying = false;
        track.boostedAmp = 0;
        StatusEffectInstance cur = player.getStatusEffect(effect);
        int remainingBoost = (int) Math.max(1L, boostExpireTick - now);
        if (cur != null && cur.getAmplifier() > 0) {
            player.removeStatusEffect(effect);
        }
        player.addStatusEffect(new StatusEffectInstance(
                effect, remainingBoost, 0, false, true, true
        ));
    }

    private static void endTrack(
            ServerPlayerEntity player,
            long now,
            RegistryEntry<StatusEffect> effect,
            EffectTrack track
    ) {
        StatusEffectInstance cur = player.getStatusEffect(effect);
        if (track.hasUnderlying && (track.underlyingInfinite || track.underlyingExpireTick > now)) {
            if (cur == null || cur.getAmplifier() <= track.boostedAmp) {
                player.removeStatusEffect(effect);
                int remaining = track.underlyingInfinite
                        ? StatusEffectInstance.INFINITE
                        : (int) Math.max(1L, track.underlyingExpireTick - now);
                player.addStatusEffect(new StatusEffectInstance(
                        effect,
                        remaining,
                        track.underlyingAmp,
                        track.underlyingAmbient,
                        track.underlyingParticles,
                        track.underlyingIcon
                ));
            }
            return;
        }
        if (cur != null && cur.getAmplifier() == track.boostedAmp) {
            player.removeStatusEffect(effect);
        }
    }
}
