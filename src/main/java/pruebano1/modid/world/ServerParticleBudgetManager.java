package pruebano1.modid.world;

import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import org.jetbrains.annotations.Nullable;

/**
 * Limitador de partículas emitidas por servidor según carga (MSPT) y presupuesto por tick,
 * recortando ráfagas excesivas sin suprimir señales pequeñas ni alertas críticas.
 */
public final class ServerParticleBudgetManager {

    private static int lastServerTick = -1;
    private static int emittedThisTick = 0;

    private ServerParticleBudgetManager() {
    }

    public static void reset() {
        lastServerTick = -1;
        emittedThisTick = 0;
    }

    public static int clampSpawnCount(
            @Nullable ServerWorld world,
            @Nullable ParticleEffect effect,
            int requestedCount,
            boolean importantOrForce
    ) {
        if (requestedCount <= 0 || world == null) {
            return Math.max(0, requestedCount);
        }
        MinecraftServer server = world.getServer();
        if (server == null) {
            return requestedCount;
        }

        int currentTick = server.getTicks();
        if (currentTick != lastServerTick) {
            lastServerTick = currentTick;
            emittedThisTick = 0;
        }

        float mspt = server.getAverageTickTime();
        int perTickMax;
        int maxBurstPerCall;
        if (mspt > 42.0F) {
            perTickMax = 180;
            maxBurstPerCall = 12;
        } else if (mspt > 28.0F) {
            perTickMax = 450;
            maxBurstPerCall = 24;
        } else {
            perTickMax = 900;
            maxBurstPerCall = 48;
        }

        boolean critical = isCriticalEffect(effect);
        if (critical || importantOrForce) {
            if (requestedCount <= 3) {
                emittedThisTick += requestedCount;
                return requestedCount;
            }
            int capped = Math.min(requestedCount, maxBurstPerCall);
            if (emittedThisTick >= perTickMax + 240) {
                capped = Math.min(capped, 4);
            }
            emittedThisTick += capped;
            return capped;
        }

        if (emittedThisTick >= perTickMax) {
            return 0;
        }

        int remaining = perTickMax - emittedThisTick;
        int allowed;
        if (requestedCount <= 2) {
            allowed = Math.min(requestedCount, remaining);
        } else {
            allowed = Math.min(requestedCount, Math.min(maxBurstPerCall, remaining));
        }

        emittedThisTick += allowed;
        return allowed;
    }

    private static boolean isCriticalEffect(@Nullable ParticleEffect effect) {
        if (effect == null) {
            return false;
        }
        ParticleType<?> type = effect.getType();
        return type == ParticleTypes.EXPLOSION
                || type == ParticleTypes.EXPLOSION_EMITTER
                || type == ParticleTypes.SONIC_BOOM
                || type == ParticleTypes.TOTEM_OF_UNDYING
                || type == ParticleTypes.HEART
                || type == ParticleTypes.DAMAGE_INDICATOR
                || type == ParticleTypes.FLASH;
    }
}
