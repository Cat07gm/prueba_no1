package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

/** Neblina ligera en los bordes del HUD mientras dura el gas lacrimógeno. */
public final class TearGasHudOverlay {

    private TearGasHudOverlay() {
    }

    public static void render(DrawContext context, float tickDelta) {
        float strength = TearGasClientState.getBlurStrength(tickDelta);
        if (strength <= 0.01F) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) {
            return;
        }

        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();

        // Suave velo blanquecino-verdoso traslúcido en la vista y viñeta en los bordes
        int centerHazeAlpha = MathHelper.clamp((int) (strength * 52.0F), 0, 72);
        int centerColor = (centerHazeAlpha << 24) | 0xDDE6DF;
        context.fill(0, 0, width, height, centerColor);

        int edgeAlpha = MathHelper.clamp((int) (strength * 135.0F), 0, 155);
        int edgeColor = (edgeAlpha << 24) | 0xBAC8BE;
        int borderY = Math.max(16, height / 6);
        int borderX = Math.max(20, width / 7);
        context.fill(0, 0, width, borderY, edgeColor);
        context.fill(0, height - borderY, width, height, edgeColor);
        context.fill(0, borderY, borderX, height - borderY, edgeColor);
        context.fill(width - borderX, borderY, width, height - borderY, edgeColor);
    }
}
