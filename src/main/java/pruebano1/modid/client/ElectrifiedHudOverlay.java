package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import java.util.Random;

/** Superposición en HUD con rayitos eléctricos animados en las orillas de la pantalla. */
public final class ElectrifiedHudOverlay {

    private static final Random FRAME_RNG = new Random();

    private ElectrifiedHudOverlay() {
    }

    public static void render(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || (client.options != null && client.options.hudHidden)) {
            return;
        }
        float strength = ElectrificationClientState.getElectrifiedStrength(client.player, tickDelta);
        if (strength <= 0.02F) {
            return;
        }

        int w = context.getScaledWindowWidth();
        int h = context.getScaledWindowHeight();
        if (w < 80 || h < 80) {
            return;
        }

        float animTime = ElectrificationClientState.getAnimTime(tickDelta);
        int seed = ElectrificationClientState.getElectrifiedSeed(client.player);
        int frameStep = Math.round(animTime * 0.55F);
        FRAME_RNG.setSeed((long) seed * 6364136223846793005L + (long) frameStep * 1442695040888963407L);

        // Resplandor eléctrico sutil en los cuatro bordes de la pantalla
        float pulse = 0.78F + 0.22F * MathHelper.sin(animTime * 0.9F);
        int edgeAlpha = MathHelper.clamp(Math.round(strength * pulse * 64.0F), 0, 140);
        int outerGlow = (edgeAlpha << 24) | 0x00D8FF;
        int innerGlow = ((edgeAlpha / 2) << 24) | 0x38BDF8;

        int strip = Math.max(4, Math.round(Math.min(w, h) * 0.015F));
        context.fill(0, 0, w, strip, outerGlow);
        context.fill(0, h - strip, w, h, outerGlow);
        context.fill(0, strip, strip, h - strip, outerGlow);
        context.fill(w - strip, strip, w, h - strip, outerGlow);

        int strip2 = strip * 2;
        context.fill(0, strip, w, strip2, innerGlow);
        context.fill(0, h - strip2, w, h - strip, innerGlow);
        context.fill(strip, strip2, strip2, h - strip2, innerGlow);
        context.fill(w - strip2, strip2, w - strip, h - strip2, innerGlow);

        // 14 rayitos eléctricos quebrados y ramificados en los bordes y esquinas
        int boltCount = 14;
        float maxReachX = w * 0.16F;
        float maxReachY = h * 0.17F;

        for (int i = 0; i < boltCount; i++) {
            float sx;
            float sy;
            float baseAngle;
            float reach;

            int region = i % 4;
            switch (region) {
                case 0 -> { // Borde izquierdo
                    sx = 0.0F;
                    sy = h * (0.08F + FRAME_RNG.nextFloat() * 0.84F);
                    baseAngle = (FRAME_RNG.nextFloat() - 0.5F) * 0.9F;
                    reach = maxReachX * (0.65F + FRAME_RNG.nextFloat() * 0.45F);
                }
                case 1 -> { // Borde derecho
                    sx = w;
                    sy = h * (0.08F + FRAME_RNG.nextFloat() * 0.84F);
                    baseAngle = (float) Math.PI + (FRAME_RNG.nextFloat() - 0.5F) * 0.9F;
                    reach = maxReachX * (0.65F + FRAME_RNG.nextFloat() * 0.45F);
                }
                case 2 -> { // Borde superior
                    sx = w * (0.06F + FRAME_RNG.nextFloat() * 0.88F);
                    sy = 0.0F;
                    baseAngle = (float) (Math.PI * 0.5D) + (FRAME_RNG.nextFloat() - 0.5F) * 0.95F;
                    reach = maxReachY * (0.60F + FRAME_RNG.nextFloat() * 0.40F);
                }
                default -> { // Borde inferior y esquinas
                    sx = w * (0.06F + FRAME_RNG.nextFloat() * 0.88F);
                    sy = h;
                    baseAngle = -(float) (Math.PI * 0.5D) + (FRAME_RNG.nextFloat() - 0.5F) * 0.95F;
                    reach = maxReachY * (0.60F + FRAME_RNG.nextFloat() * 0.40F);
                }
            }

            drawJaggedHudBolt(context, sx, sy, baseAngle, reach, 5, strength, 1.0F);
        }
    }

    private static void drawJaggedHudBolt(
            DrawContext context,
            float startX,
            float startY,
            float angle,
            float totalLen,
            int segments,
            float strength,
            float thicknessScale
    ) {
        float x = startX;
        float y = startY;
        float curAngle = angle;
        float segLen = totalLen / Math.max(1, segments);

        int outerColor = withAlpha(0x00D8FF, strength * 0.72F);
        int midColor = withAlpha(0x52F2FF, strength * 0.88F);
        int coreColor = withAlpha(0xEAFFFF, strength * 0.96F);

        for (int s = 0; s < segments; s++) {
            float jitter = (FRAME_RNG.nextFloat() - 0.5F) * 1.15F;
            float segAngle = curAngle + jitter;
            float stepLen = segLen * (0.75F + FRAME_RNG.nextFloat() * 0.5F);
            float nx = x + MathHelper.cos(segAngle) * stepLen;
            float ny = y + MathHelper.sin(segAngle) * stepLen;

            float taper = 1.0F - (s / (float) (segments + 1)) * 0.45F;
            drawHudLine(context, x, y, nx, ny, Math.max(1.2F, 2.8F * thicknessScale * taper), outerColor);
            drawHudLine(context, x, y, nx, ny, Math.max(0.8F, 1.6F * thicknessScale * taper), midColor);
            drawHudLine(context, x, y, nx, ny, Math.max(0.5F, 0.85F * thicknessScale * taper), coreColor);

            // Ramificación secundaria en los primeros segmentos
            if (segments >= 4 && s >= 1 && s <= segments - 2 && FRAME_RNG.nextFloat() < 0.55F) {
                float branchAngle = segAngle + (FRAME_RNG.nextBoolean() ? 0.65F : -0.65F);
                drawJaggedHudBolt(context, nx, ny, branchAngle, totalLen * 0.42F, 2, strength * 0.85F, thicknessScale * 0.72F);
            }

            x = nx;
            y = ny;
            curAngle = MathHelper.lerp(0.35F, curAngle, angle);
        }
    }

    private static void drawHudLine(DrawContext context, float x0, float y0, float x1, float y1, float halfThick, int argb) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = MathHelper.sqrt(dx * dx + dy * dy);
        if (len < 0.5F) {
            return;
        }
        float angle = (float) Math.atan2(dy, dx);
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(x0, y0, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotation(angle));
        matrices.scale(len, halfThick, 1.0F);
        context.fill(0, -1, 1, 1, argb);
        matrices.pop();
    }

    private static int withAlpha(int rgb, float alpha) {
        int a = MathHelper.clamp(Math.round(alpha * 255.0F), 0, 255);
        return (a << 24) | (rgb & 0x00FFFFFF);
    }
}
