package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;
import pruebano1.modid.Prueba_no1Client;

import java.util.Locale;

/** Brújula gráfica y barra de rumbo visible únicamente cuando el HUD de depuración (F3) está activo. */
public final class F3CompassHudOverlay {

    private static final int BG_DARK = 0xCC10131A;
    private static final int BORDER_OUTER = 0xFF2B3242;
    private static final int BORDER_INNER = 0x885C6982;

    private static final int COLOR_NORTH = 0xFFFF4D4D;
    private static final int COLOR_EAST = 0xFFFFD166;
    private static final int COLOR_SOUTH = 0xFFFFFFFF;
    private static final int COLOR_WEST = 0xFF7BE0FF;

    private static final String[] SECTOR_LABELS = {
            "NORTE (N)",
            "NORESTE (NE)",
            "ESTE (E)",
            "SURESTE (SE)",
            "SUR (S)",
            "SUROESTE (SO)",
            "OESTE (O)",
            "NOROESTE (NO)"
    };
    private static final int[] SECTOR_COLORS = {
            0xFFFF5555,
            0xFFFFA85C,
            0xFFFFD166,
            0xFFE8E2A8,
            0xFFFFFFFF,
            0xFFB8ECFF,
            0xFF7BE0FF,
            0xFFD99BFF
    };
    private static final String[] SECTOR_AXES = {
            "-Z",
            "+X / -Z",
            "+X",
            "+X / +Z",
            "+Z",
            "-X / +Z",
            "-X",
            "-X / -Z"
    };

    private F3CompassHudOverlay() {
    }

    public static void render(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null
                || client.player == null
                || client.world == null
                || client.textRenderer == null
                || client.options.hudHidden
                || Prueba_no1Client.isInAnyBossCinematic()) {
            return;
        }
        if (client.getDebugHud() == null || !client.getDebugHud().shouldShowDebugHud()) {
            return;
        }

        TextRenderer tr = client.textRenderer;
        int screenW = context.getScaledWindowWidth();
        int screenH = context.getScaledWindowHeight();
        int centerX = screenW / 2;

        int occupiedTop = Math.max(
                MobHealthHudOverlay.getActiveBossBarsBottomY(),
                DayCounterOverlay.getActiveHudBottomY(screenH)
        );
        int topY = Math.max(6, occupiedTop + 6);

        float playerYaw = client.player.getYaw(tickDelta);
        float compassDeg = ((playerYaw + 180.0F) % 360.0F + 360.0F) % 360.0F;

        int barW = Math.min(220, Math.max(150, screenW - 24));
        int barH = 22;
        int barX = centerX - barW / 2;
        int barY = topY;

        int sector = Math.floorMod(Math.round(compassDeg / 45.0F), 8);
        Text dirText = Text.literal(SECTOR_LABELS[sector]).formatted(Formatting.BOLD);
        int dirColor = SECTOR_COLORS[sector];
        String subStr = String.format(Locale.ROOT, "Rumbo %d° · Eje %s", Math.round(compassDeg) % 360, SECTOR_AXES[sector]);

        int textW = Math.max(tr.getWidth(dirText), tr.getWidth(subStr));
        int pillH = 36;
        int pillW = 46 + textW + 10;
        int pillX = centerX - pillW / 2;
        int pillY = barY + barH + 3;

        context.getMatrices().push();
        context.getMatrices().translate(0.0F, 0.0F, 220.0F);
        try {
            // 1. Barra de brújula deslizante horizontal
            drawPanel(context, barX, barY, barW, barH);

            context.enableScissor(barX + 2, barY + 1, barX + barW - 2, barY + barH - 1);
            try {
                float halfSpanPx = barW / 2.0F - 8.0F;
                for (int deg = 0; deg < 360; deg += 15) {
                    float delta = MathHelper.wrapDegrees(deg - playerYaw);
                    if (Math.abs(delta) > 95.0F) {
                        continue;
                    }
                    int px = centerX + Math.round((delta / 90.0F) * halfSpanPx);
                    if (deg % 90 == 0) {
                        String label = switch (deg) {
                            case 180 -> "N";
                            case 270 -> "E";
                            case 0 -> "S";
                            default -> "O";
                        };
                        int col = switch (deg) {
                            case 180 -> COLOR_NORTH;
                            case 270 -> COLOR_EAST;
                            case 0 -> COLOR_SOUTH;
                            default -> COLOR_WEST;
                        };
                        context.fill(px, barY + barH - 7, px + 1, barY + barH - 1, col);
                        int lw = tr.getWidth(label);
                        context.drawTextWithShadow(tr, label, px - lw / 2, barY + 4, col);
                    } else if (deg % 45 == 0) {
                        String label = switch (deg) {
                            case 225 -> "NE";
                            case 315 -> "SE";
                            case 45 -> "SO";
                            default -> "NO";
                        };
                        context.fill(px, barY + barH - 5, px + 1, barY + barH - 1, 0xFFCFD8E3);
                        int lw = tr.getWidth(label);
                        context.drawTextWithShadow(tr, label, px - lw / 2, barY + 5, 0xFFCFD8E3);
                    } else {
                        context.fill(px, barY + barH - 4, px + 1, barY + barH - 1, 0x887A889E);
                    }
                }
            } finally {
                context.disableScissor();
            }

            // Puntero central superior y línea guía
            context.fill(centerX, barY + 3, centerX + 1, barY + barH - 1, 0x55FFD166);
            context.fill(centerX - 3, barY - 1, centerX + 4, barY, COLOR_EAST);
            context.fill(centerX - 2, barY, centerX + 3, barY + 1, COLOR_EAST);
            context.fill(centerX - 1, barY + 1, centerX + 2, barY + 2, COLOR_EAST);
            context.fill(centerX, barY + 2, centerX + 1, barY + 3, COLOR_EAST);

            // 2. Panel con Rosa de los Vientos 2D (Norte arriba) + Lectura clara de rumbo
            drawPanel(context, pillX, pillY, pillW, pillH);

            int roseCx = pillX + 22;
            int roseCy = pillY + pillH / 2;
            int radius = 10;

            drawFilledCircle(context, roseCx, roseCy, radius, 0xE00C0F16);
            drawCircleRing(context, roseCx, roseCy, radius, 0xAA5A667E);

            // Cruz cardinal interna
            context.fill(roseCx, roseCy - radius + 2, roseCx + 1, roseCy + radius - 1, 0x447A889E);
            context.fill(roseCx - radius + 2, roseCy, roseCx + radius - 1, roseCy + 1, 0x447A889E);

            // Marcas de los 4 polos en el aro
            context.fill(roseCx - 1, roseCy - radius, roseCx + 2, roseCy - radius + 2, COLOR_NORTH);
            context.fill(roseCx - 1, roseCy + radius - 1, roseCx + 2, roseCy + radius + 1, COLOR_SOUTH);
            context.fill(roseCx + radius - 1, roseCy - 1, roseCx + radius + 1, roseCy + 2, COLOR_EAST);
            context.fill(roseCx - radius, roseCy - 1, roseCx - radius + 2, roseCy + 2, COLOR_WEST);

            // Micro-etiquetas cardinales N / S / E / O alrededor de la rosa
            drawMiniLabel(context, tr, "N", roseCx, pillY + 2, COLOR_NORTH);
            drawMiniLabel(context, tr, "S", roseCx, pillY + pillH - 7, COLOR_SOUTH);
            drawMiniLabel(context, tr, "O", roseCx - radius - 5, roseCy - 2, COLOR_WEST);
            drawMiniLabel(context, tr, "E", roseCx + radius + 6, roseCy - 2, COLOR_EAST);

            // Aguja giratoria apuntando al rumbo del jugador (Norte arriba)
            double rad = Math.toRadians(playerYaw);
            double dx = -Math.sin(rad);
            double dz = Math.cos(rad);
            int tipX = roseCx + (int) Math.round(dx * 8.0D);
            int tipY = roseCy + (int) Math.round(dz * 8.0D);
            int tailX = roseCx - (int) Math.round(dx * 4.0D);
            int tailY = roseCy - (int) Math.round(dz * 4.0D);

            drawLine(context, roseCx, roseCy, tailX, tailY, 0xFF66748A);
            drawLine(context, roseCx, roseCy, tipX, tipY, COLOR_NORTH);
            context.fill(tipX - 1, tipY - 1, tipX + 2, tipY + 2, COLOR_EAST);
            context.fill(roseCx, roseCy, roseCx + 1, roseCy + 1, 0xFFFFFFFF);

            // Lectura textual de dirección, grados y eje
            int textX = pillX + 44;
            context.drawTextWithShadow(tr, dirText, textX, pillY + 8, dirColor);
            context.drawTextWithShadow(tr, subStr, textX, pillY + 20, 0xFFAAB6C8);
        } finally {
            context.getMatrices().pop();
        }
    }

    private static void drawPanel(DrawContext context, int x, int y, int w, int h) {
        context.fill(x, y, x + w, y + h, BG_DARK);
        context.drawBorder(x, y, w, h, BORDER_OUTER);
        if (w > 4) {
            context.fill(x + 1, y + 1, x + w - 1, y + 2, BORDER_INNER);
            context.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, BORDER_INNER);
        }
    }

    private static void drawMiniLabel(DrawContext context, TextRenderer tr, String label, int centerX, int topY, int color) {
        float scale = 0.65F;
        float w = tr.getWidth(label) * scale;
        context.getMatrices().push();
        context.getMatrices().translate(centerX - w / 2.0F, topY, 0.0F);
        context.getMatrices().scale(scale, scale, 1.0F);
        context.drawTextWithShadow(tr, label, 0, 0, color);
        context.getMatrices().pop();
    }

    private static void drawFilledCircle(DrawContext context, int cx, int cy, int r, int color) {
        int r2 = r * r;
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                if (dx * dx + dy * dy <= r2) {
                    context.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
                }
            }
        }
    }

    private static void drawCircleRing(DrawContext context, int cx, int cy, int r, int color) {
        int min = r * r - r;
        int max = r * r + r;
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                int d2 = dx * dx + dy * dy;
                if (d2 >= min && d2 <= max) {
                    context.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
                }
            }
        }
    }

    private static void drawLine(DrawContext context, int x0, int y0, int x1, int y1, int color) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        if (steps == 0) {
            context.fill(x0, y0, x0 + 1, y0 + 1, color);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            int px = Math.round(x0 + (x1 - x0) * (i / (float) steps));
            int py = Math.round(y0 + (y1 - y0) * (i / (float) steps));
            context.fill(px, py, px + 1, py + 1, color);
        }
    }
}
