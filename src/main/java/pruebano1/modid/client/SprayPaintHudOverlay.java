package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Renderiza manchas y escurrimientos de pintura en aerosol morada/magenta únicamente
 * alrededor de las orillas y esquinas de la pantalla cuando un Encapuchado Morado
 * rocía al jugador, dejando libre la vista central.
 */
public final class SprayPaintHudOverlay {

    private static final int MAX_SPLATTERS = 4;
    private static final int[] PALETTE = {
            0x9333EA, // Morado intenso
            0xA855F7, // Violeta aerosol
            0xD946EF, // Magenta neón
            0x7E22CE, // Púrpura profundo
            0xEC4899  // Fucsia acento
    };

    private static final class Splatter {
        final int maxTicks;
        final int seed;
        int remainingTicks;

        Splatter(int maxTicks, int seed) {
            this.maxTicks = maxTicks;
            this.remainingTicks = maxTicks;
            this.seed = seed;
        }
    }

    private static final Random SPLATTER_RNG = new Random();
    private static final List<Splatter> ACTIVE = new ArrayList<>();

    private SprayPaintHudOverlay() {
    }

    public static void trigger(int durationTicks, int seed) {
        int clamped = MathHelper.clamp(durationTicks, 40, 160);
        if (ACTIVE.size() >= MAX_SPLATTERS) {
            ACTIVE.removeFirst();
        }
        ACTIVE.add(new Splatter(clamped, seed));
    }

    public static void clear() {
        ACTIVE.clear();
    }

    public static void tick(MinecraftClient client) {
        if (client == null || client.player == null || !client.player.isAlive()) {
            ACTIVE.clear();
            return;
        }
        Iterator<Splatter> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Splatter s = it.next();
            s.remainingTicks--;
            if (s.remainingTicks <= 0) {
                it.remove();
            }
        }
    }

    public static void render(DrawContext context, float tickDelta) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || client.options.hudHidden) {
            return;
        }
        int w = context.getScaledWindowWidth();
        int h = context.getScaledWindowHeight();
        if (w < 64 || h < 64) {
            return;
        }

        for (Splatter splatter : ACTIVE) {
            float rem = Math.max(0.0F, splatter.remainingTicks - tickDelta);
            float age = splatter.maxTicks - rem;
            float fadeIn = MathHelper.clamp(age / 3.0F, 0.0F, 1.0F);
            float fadeOut = rem < 28.0F ? MathHelper.clamp(rem / 28.0F, 0.0F, 1.0F) : 1.0F;
            float alpha = fadeIn * fadeOut * 0.86F;
            if (alpha <= 0.02F) {
                continue;
            }
            float dripProgress = MathHelper.clamp(age / (float) splatter.maxTicks, 0.0F, 1.0F);
            renderSplatterCluster(context, w, h, splatter.seed, alpha, dripProgress);
        }
    }

    private static void renderSplatterCluster(DrawContext ctx, int w, int h, int seed, float alpha, float dripProgress) {
        Random rng = SPLATTER_RNG;
        rng.setSeed(seed * 747796405L + 2891336453L);
        int edgeXMargin = Math.max(18, Math.round(w * 0.14F));
        int edgeYMargin = Math.max(16, Math.round(h * 0.14F));

        // 5 manchas repartidas estrictamente en los bordes/esquinas (nunca en el centro)
        for (int i = 0; i < 5; i++) {
            int zone = (Math.abs(seed) + i) % 4;
            int cx;
            int cy;
            switch (zone) {
                case 0 -> { // Borde izquierdo
                    cx = rng.nextInt(Math.max(8, edgeXMargin)) + 4;
                    cy = rng.nextInt(Math.max(16, h - 24)) + 12;
                }
                case 1 -> { // Borde derecho
                    cx = w - 6 - rng.nextInt(Math.max(8, edgeXMargin));
                    cy = rng.nextInt(Math.max(16, h - 24)) + 12;
                }
                case 2 -> { // Borde superior
                    cx = rng.nextInt(Math.max(16, w - 24)) + 12;
                    cy = rng.nextInt(Math.max(8, edgeYMargin)) + 4;
                }
                default -> { // Borde inferior
                    cx = rng.nextInt(Math.max(16, w - 24)) + 12;
                    cy = h - 6 - rng.nextInt(Math.max(8, edgeYMargin));
                }
            }

            int baseColor = PALETTE[rng.nextInt(PALETTE.length)];
            int accentColor = PALETTE[rng.nextInt(PALETTE.length)];
            int radius = 14 + rng.nextInt(15);

            // Halo difuso exterior de aerosol
            drawSoftBlob(ctx, cx, cy, radius + 6, withAlpha(baseColor, alpha * 0.28F));
            // Núcleo denso de pintura en aerosol
            drawSoftBlob(ctx, cx, cy, radius, withAlpha(baseColor, alpha * 0.68F));
            // Submancha vibrante descentrada
            int ox = rng.nextInt(13) - 6;
            int oy = rng.nextInt(13) - 6;
            drawSoftBlob(ctx, cx + ox, cy + oy, Math.max(7, radius - 5), withAlpha(accentColor, alpha * 0.56F));

            // Micro-gotas pulverizadas alrededor del borde del aerosol
            int droplets = 12;
            for (int d = 0; d < droplets; d++) {
                double ang = rng.nextDouble() * Math.PI * 2.0D;
                double dist = radius * (0.75D + rng.nextDouble() * 0.85D);
                int dx = cx + (int) Math.round(Math.cos(ang) * dist);
                int dy = cy + (int) Math.round(Math.sin(ang) * dist);
                int size = rng.nextInt(3) + 1;
                if (isInEdgeZone(dx, dy, w, h, edgeXMargin + 16, edgeYMargin + 16)) {
                    ctx.fill(dx, dy, dx + size, dy + size, withAlpha(PALETTE[rng.nextInt(PALETTE.length)], alpha * 0.72F));
                }
            }

            // Escurrimiento vertical lento desde la mancha
            int dripCount = 2 + rng.nextInt(2);
            for (int dr = 0; dr < dripCount; dr++) {
                int dOffset = rng.nextInt(radius + 1) - (radius / 2);
                int dripX = MathHelper.clamp(cx + dOffset, 2, w - 4);
                int startY = cy + (radius / 3);
                int maxLen = 14 + rng.nextInt(24);
                int dripLen = Math.max(3, Math.round(maxLen * (0.28F + 0.72F * dripProgress)));
                int dripW = dr == 0 ? 3 : 2;
                if (isInEdgeZone(dripX, startY, w, h, edgeXMargin + 20, edgeYMargin + 20)) {
                    ctx.fill(dripX, startY, dripX + dripW, Math.min(h, startY + dripLen),
                            withAlpha(baseColor, alpha * 0.78F));
                    // Gota pesada en la punta del escurrimiento
                    int tipY = Math.min(h - 2, startY + dripLen);
                    ctx.fill(dripX - 1, tipY - 2, dripX + dripW + 1, tipY + 1,
                            withAlpha(accentColor, alpha * 0.86F));
                }
            }
        }
    }

    private static boolean isInEdgeZone(int x, int y, int w, int h, int bandX, int bandY) {
        return x < bandX || x > (w - bandX) || y < bandY || y > (h - bandY);
    }

    private static void drawSoftBlob(DrawContext ctx, int cx, int cy, int r, int argb) {
        if ((argb >>> 24) <= 2) {
            return;
        }
        ctx.fill(cx - r, cy - r / 2, cx + r, cy + r / 2, argb);
        ctx.fill(cx - r / 2, cy - r, cx + r / 2, cy + r, argb);
        int inner = Math.max(2, (r * 3) / 4);
        ctx.fill(cx - inner, cy - inner, cx + inner, cy + inner, argb);
    }

    private static int withAlpha(int rgb, float alpha) {
        int a = MathHelper.clamp(Math.round(alpha * 255.0F), 0, 255);
        return (a << 24) | (rgb & 0x00FFFFFF);
    }
}
