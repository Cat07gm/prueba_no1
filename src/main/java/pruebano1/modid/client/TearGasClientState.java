package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;

/** Estado de cliente para el desenfoque y lagrimeo en pantalla causado por gas lacrimógeno. */
public final class TearGasClientState {

    private static int ticksRemaining = 0;
    private static int maxTicks = 1;
    private static int elapsedTicks = 0;
    private static float peakIntensity = 0.0F;

    private TearGasClientState() {
    }

    public static void trigger(int durationTicks, float intensity) {
        if (durationTicks <= 0 || intensity <= 0.0F) {
            return;
        }
        int clampedDuration = MathHelper.clamp(durationTicks, 15, 240);
        float clampedIntensity = MathHelper.clamp(intensity, 0.2F, 1.0F);
        if (ticksRemaining <= 0) {
            elapsedTicks = 0;
        }
        ticksRemaining = Math.max(ticksRemaining, clampedDuration);
        maxTicks = Math.max(maxTicks, clampedDuration);
        peakIntensity = Math.max(peakIntensity, clampedIntensity);
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null || !client.player.isAlive() || client.world == null) {
            clear();
            return;
        }
        if (ticksRemaining > 0) {
            ticksRemaining--;
            elapsedTicks++;
            if (ticksRemaining <= 0) {
                clear();
            }
        }
    }

    public static boolean isActive() {
        return ticksRemaining > 0 && peakIntensity > 0.01F;
    }

    public static float getBlurStrength(float tickDelta) {
        if (!isActive()) {
            return 0.0F;
        }
        float effectiveElapsed = elapsedTicks + Math.max(0.0F, tickDelta);
        float effectiveRemaining = Math.max(0.0F, ticksRemaining - Math.max(0.0F, tickDelta));
        float rampIn = MathHelper.clamp(effectiveElapsed / 8.0F, 0.0F, 1.0F);
        float fadeOut = MathHelper.clamp(effectiveRemaining / Math.max(12.0F, maxTicks * 0.45F), 0.0F, 1.0F);
        float pulse = 0.90F + 0.10F * MathHelper.sin((effectiveElapsed) * 0.25F);
        return MathHelper.clamp(peakIntensity * rampIn * fadeOut * pulse, 0.0F, 1.0F);
    }

    public static void clear() {
        ticksRemaining = 0;
        maxTicks = 1;
        elapsedTicks = 0;
        peakIntensity = 0.0F;
    }
}
