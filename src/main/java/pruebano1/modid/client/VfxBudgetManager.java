package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleType;
import net.minecraft.particle.ParticleTypes;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Queue;

/**
 * Limitador adaptativo de partículas y VFX en cliente según FPS actuales y perfil de rendimiento.
 * Reduce bursts ambientales sin ocultar señales de combate críticas.
 */
public final class VfxBudgetManager {

    private static int cachedActiveParticles = 0;
    private static int nonCriticalSpawnsThisTick = 0;
    private static int criticalSpawnsThisTick = 0;
    private static int throttleCounter = 0;
    private static float smoothedFps = 60.0F;

    private VfxBudgetManager() {
    }

    public static void tickClient(@Nullable MinecraftClient client) {
        if (client == null || client.world == null) {
            cachedActiveParticles = 0;
            nonCriticalSpawnsThisTick = 0;
            criticalSpawnsThisTick = 0;
            return;
        }
        int currentFps = client.getCurrentFps();
        if (currentFps > 0) {
            smoothedFps = smoothedFps * 0.85F + currentFps * 0.15F;
        }
    }

    public static void onClientParticleManagerTick(@Nullable Map<ParticleTextureSheet, Queue<Particle>> particles) {
        int total = 0;
        if (particles != null) {
            for (Queue<Particle> queue : particles.values()) {
                if (queue != null) {
                    total += queue.size();
                }
            }
        }
        cachedActiveParticles = total;
        nonCriticalSpawnsThisTick = 0;
        criticalSpawnsThisTick = 0;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) {
            int currentFps = client.getCurrentFps();
            if (currentFps > 0) {
                smoothedFps = smoothedFps * 0.85F + currentFps * 0.15F;
            }
        }
    }

    public static boolean shouldAllowParticle(@Nullable ParticleEffect effect) {
        boolean preset = PerformancePresetManager.isPresetActive();

        int softCap;
        int hardCap;
        int maxPerTick;
        if (smoothedFps > 0.0F && smoothedFps < 28.0F) {
            softCap = 320;
            hardCap = 620;
            maxPerTick = 32;
        } else if (preset || (smoothedFps > 0.0F && smoothedFps < 48.0F)) {
            softCap = 600;
            hardCap = 1050;
            maxPerTick = 64;
        } else {
            softCap = 1300;
            hardCap = 2100;
            maxPerTick = 128;
        }

        if (isCriticalEffect(effect)) {
            if (cachedActiveParticles >= hardCap + 700 || criticalSpawnsThisTick >= 180) {
                return false;
            }
            criticalSpawnsThisTick++;
            cachedActiveParticles++;
            return true;
        }

        if (cachedActiveParticles >= hardCap || nonCriticalSpawnsThisTick >= maxPerTick) {
            return false;
        }

        if (cachedActiveParticles > softCap) {
            throttleCounter++;
            int span = Math.max(1, hardCap - softCap);
            float load = (cachedActiveParticles - softCap) / (float) span;
            int stride = load >= 0.65F ? 4 : (load >= 0.35F ? 3 : 2);
            if ((throttleCounter % stride) != 0) {
                return false;
            }
        }

        nonCriticalSpawnsThisTick++;
        cachedActiveParticles++;
        return true;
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
