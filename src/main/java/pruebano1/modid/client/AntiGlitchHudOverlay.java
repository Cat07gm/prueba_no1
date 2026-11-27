package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

import java.util.Random;

/**
 * Dibuja artefactos digitales y franjas de aberración cromática cian/morada/negra de Anti-Lon Terry
 * exclusivamente alrededor de las orillas de la pantalla cuando la onda glitch alcanza al jugador,
 * manteniendo despejado el centro y la zona superior donde aparece el anuncio del evento único.
 */
public final class AntiGlitchHudOverlay {

    private static final int[] PALETTE = {
            0x00F5FF, // Cian eléctrico
            0x18FFFF, // Cian luminoso
            0x8C00FF, // Morado neón
            0xB829FF, // Violeta intenso
            0x06030D, // Vacío negro de datos
            0xFFFFFF  // Destello blanco
    };

    private static final Random FRAME_RNG = new Random();

    private static int maxTicks = 0;
    private static int ticksRemaining = 0;
    private static int activeSeed = 0;
    private static float proximityGlow = 0.0F;
    private static float clientAnimTicks = 0.0F;

    private AntiGlitchHudOverlay() {
    }

    public static void trigger(int durationTicks, int seed) {
        maxTicks = MathHelper.clamp(durationTicks, 20, 120);
        ticksRemaining = maxTicks;
        activeSeed = seed;
    }

    public static void setProximityGlow(float intensity) {
        proximityGlow = MathHelper.clamp(intensity, 0.0F, 1.0F);
    }

    public static void clear() {
        maxTicks = 0;
        ticksRemaining = 0;
        activeSeed = 0;
        proximityGlow = 0.0F;
        clientAnimTicks = 0.0F;
    }

    public static void tick(MinecraftClient client) {
        if (client == null || client.player == null || !client.player.isAlive()) {
            clear();
            return;
        }
        if (client.isPaused()) {
            return;
        }
        clientAnimTicks += 1.0F;
        if (ticksRemaining > 0) {
            ticksRemaining--;
            if (ticksRemaining <= 0) {
                maxTicks = 0;
            }
        }
        proximityGlow *= 0.78F;
        if (proximityGlow < 0.01F) {
            proximityGlow = 0.0F;
        }
    }

    public static void render(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || (client.options != null && client.options.hudHidden)) {
            return;
        }
        if (ticksRemaining <= 0 && proximityGlow <= 0.02F) {
            return;
        }

        int w = context.getScaledWindowWidth();
        int h = context.getScaledWindowHeight();
        if (w < 80 || h < 80) {
            return;
        }

        float impactStrength = 0.0F;
        if (ticksRemaining > 0 && maxTicks > 0) {
            float rem = Math.max(0.0F, ticksRemaining - tickDelta);
            float age = maxTicks - rem;
            float fadeIn = MathHelper.clamp(age / 2.5F, 0.0F, 1.0F);
            float fadeOut = rem < 14.0F ? MathHelper.clamp(rem / 14.0F, 0.0F, 1.0F) : 1.0F;
            impactStrength = fadeIn * fadeOut;
        }

        float strength = Math.max(impactStrength, proximityGlow * 0.55F);
        if (strength <= 0.02F) {
            return;
        }

        // Zona de exclusión estricta para no obstruir jamás el centro ni el banner de hito superior
        int safeLeft = Math.round(w * 0.14F);
        int safeRight = Math.round(w * 0.86F);
        int bannerSafeBottom = Math.round(h * 0.39F);
        int edgeBandX = Math.max(18, Math.round(w * 0.11F));
        int edgeBandBottom = Math.max(12, Math.round(h * 0.11F));

        int frameStep = Math.round((clientAnimTicks + tickDelta) * 0.75F);
        Random rng = FRAME_RNG;
        rng.setSeed((long) activeSeed * 6364136223846793005L + frameStep * 1442695040888963407L);

        // 1. Halo neón sutil exclusivamente en las orillas laterales e inferior
        int borderGlowA = MathHelper.clamp(Math.round(strength * 58.0F), 0, 120);
        if (borderGlowA > 4) {
            int cyanGlow = (borderGlowA << 24) | 0x00F5FF;
            int purpleGlow = (borderGlowA << 24) | 0x8C00FF;
            context.fill(0, 0, Math.min(8, safeLeft), h, cyanGlow);
            context.fill(Math.max(w - 8, safeRight), 0, w, h, purpleGlow);
            context.fill(0, h - 5, w, h, purpleGlow);
        }

        // 2. Bloques y franjas de desfase horizontal (scanlines) en orillas izquierda y derecha
        int sideBars = 8 + Math.round(strength * 14.0F);
        for (int i = 0; i < sideBars; i++) {
            boolean leftSide = (i % 2 == 0);
            int maxBarW = Math.min(edgeBandX + 18, safeLeft - 4);
            if (maxBarW < 6) {
                continue;
            }
            int bw = 6 + rng.nextInt(Math.max(4, maxBarW));
            int bh = 2 + rng.nextInt(Math.max(3, Math.round(5 + strength * 6.0F)));
            int by = rng.nextInt(Math.max(12, h - bh));
            int bx = leftSide ? rng.nextInt(6) : Math.max(safeRight + 2, w - bw - rng.nextInt(6));

            if (overlapsBannerReserve(bx, by, bw, bh, safeLeft, safeRight, bannerSafeBottom)) {
                continue;
            }

            int mainColor = PALETTE[rng.nextInt(PALETTE.length)];
            float barAlpha = strength * (0.48F + rng.nextFloat() * 0.36F);
            int argb = withAlpha(mainColor, barAlpha);
            context.fill(bx, by, bx + bw, by + bh, argb);

            // Desgarro de aberración cromática horizontal (magenta + cian)
            int shift = 2 + rng.nextInt(5);
            int ghostX = leftSide ? Math.min(safeLeft - 3, bx + bw) : Math.max(safeRight + 1, bx - shift);
            int ghostW = Math.min(shift + 2, 10);
            if (!overlapsBannerReserve(ghostX, by, ghostW, 1, safeLeft, safeRight, bannerSafeBottom)) {
                context.fill(ghostX, by, ghostX + ghostW, by + 1, withAlpha(0xFF00AA, barAlpha * 0.85F));
            }
            if (by + bh < h - 1 && !overlapsBannerReserve(bx, by + bh - 1, bw + 3, 1, safeLeft, safeRight, bannerSafeBottom)) {
                int limeX = leftSide ? bx + 2 : Math.max(safeRight + 1, bx - 3);
                context.fill(limeX, by + bh - 1, limeX + Math.min(bw, 14), by + bh,
                        withAlpha(rng.nextBoolean() ? 0x00F5FF : 0x7CFF00, barAlpha * 0.72F));
            }
        }

        // 3. Artefactos de borde inferior (sin tocar el centro superior ni el área de mira)
        int bottomBars = 4 + Math.round(strength * 8.0F);
        for (int i = 0; i < bottomBars; i++) {
            int bw = 12 + rng.nextInt(36);
            int bh = 2 + rng.nextInt(4);
            int by = h - 2 - rng.nextInt(edgeBandBottom);
            int bx;
            if (rng.nextInt(3) < 2) {
                // Esquinas inferiores
                bx = rng.nextBoolean() ? rng.nextInt(Math.max(8, safeLeft)) : Math.max(safeRight - 8, w - bw - rng.nextInt(16));
            } else {
                // Solo el borde inferior extremo bajo la barra rápida
                bx = rng.nextInt(Math.max(10, w - bw));
                by = h - 1 - rng.nextInt(4);
            }
            int col = PALETTE[rng.nextInt(PALETTE.length)];
            float a = strength * (0.45F + rng.nextFloat() * 0.35F);
            context.fill(bx, by, Math.min(w, bx + bw), Math.min(h, by + bh), withAlpha(col, a));
        }

        // 4. Micro-agujas horizontales finas entrando por los márgenes en las esquinas superiores
        int topCornerStrips = Math.round(strength * 6.0F);
        for (int i = 0; i < topCornerStrips; i++) {
            boolean left = rng.nextBoolean();
            int bw = 8 + rng.nextInt(Math.max(4, Math.min(28, safeLeft - 6)));
            int bx = left ? 0 : Math.max(safeRight + 2, w - bw);
            int by = rng.nextInt(Math.max(8, bannerSafeBottom));
            int col = (i % 3 == 0) ? 0xFFFFFF : ((i % 2 == 0) ? 0x00F5FF : 0xB829FF);
            context.fill(bx, by, bx + bw, by + 1, withAlpha(col, strength * 0.75F));
        }
    }

    private static boolean overlapsBannerReserve(int x, int y, int bw, int bh,
                                                 int safeLeft, int safeRight, int bannerSafeBottom) {
        if (y >= bannerSafeBottom) {
            return false;
        }
        return (x + bw) > safeLeft && x < safeRight;
    }

    private static int withAlpha(int rgb, float alpha) {
        int a = MathHelper.clamp(Math.round(alpha * 255.0F), 0, 255);
        return (a << 24) | (rgb & 0x00FFFFFF);
    }
}
