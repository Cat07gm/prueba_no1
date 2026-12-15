package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import pruebano1.modid.LupaItem;
import pruebano1.modid.ModItem;
import pruebano1.modid.client.encyclopedia.ClientDungeonProgression;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry;
import pruebano1.modid.client.encyclopedia.EncyclopediaRegistry;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;
import pruebano1.modid.world.LupaAnalysisHelper;
import pruebano1.modid.world.LupaAnalysisHelper.AnalysisTarget;

/** Overlay óptico circular que muestra enfoque, escaneo y objetivo al analizar con la Lupa. */
public final class LupaHudOverlay {

    private static final int ARC_SEGMENTS = 24;
    private static final long FINISH_FLASH_MS = 700L;

    private static boolean wasAnalyzing = false;
    private static long finishFlashUntilMs = 0L;
    private static int finishColor = 0xFFFACC15;
    private static String finishLabel = "";

    private LupaHudOverlay() {
    }

    public static void render(DrawContext context, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.player == null || mc.world == null || mc.options.hudHidden || mc.currentScreen != null) {
            wasAnalyzing = false;
            return;
        }

        boolean usingLupa = mc.player.isUsingItem() && mc.player.getActiveItem().isOf(ModItem.LUPA);
        long nowMs = Util.getMeasuringTimeMs();

        if (!usingLupa) {
            if (wasAnalyzing && !finishLabel.isEmpty()) {
                finishFlashUntilMs = nowMs + FINISH_FLASH_MS;
            }
            wasAnalyzing = false;
            if (nowMs < finishFlashUntilMs) {
                renderFinishFlash(context, mc, (finishFlashUntilMs - nowMs) / (float) FINISH_FLASH_MS);
            }
            return;
        }

        wasAnalyzing = true;
        int w = context.getScaledWindowWidth();
        int h = context.getScaledWindowHeight();
        int cx = w / 2;
        int cy = h / 2;

        float useTicks = mc.player.getItemUseTime() + tickDelta;
        float progress = MathHelper.clamp(useTicks / (float) LupaItem.ANALYZE_DURATION_TICKS, 0.0F, 1.0F);
        float openEase = MathHelper.clamp(useTicks / 5.0F, 0.0F, 1.0F);

        AnalysisTarget target = LupaAnalysisHelper.resolveClientPreviewTarget(
                mc.world,
                mc.player,
                tickDelta,
                entity -> ArmandoElOrdenClient.resolveShadowForRender(entity.getId())
        );

        int accentRgb;
        String statusText;
        int pct = Math.min(100, Math.round(progress * 100.0F));
        if (target != null) {
            EncyclopediaEntry entry = EncyclopediaRegistry.getById(target.entryId());
            boolean alreadyUnlocked = entry != null && ClientDungeonProgression.isEntryUnlocked(entry);
            if (alreadyUnlocked) {
                accentRgb = 0x34D399;
                statusText = "Registrado: " + target.displayName() + " · " + pct + "%";
                finishColor = 0xFF34D399;
                finishLabel = target.displayName() + " ya registrado";
            } else {
                accentRgb = progress > 0.72F
                        ? (EncyclopediaTheme.lerpArgb(0xFF38BDF8, 0xFFFACC15, (progress - 0.72F) / 0.28F) & 0x00FFFFFF)
                        : 0x38BDF8;
                statusText = "Analizando: " + target.displayName() + " · " + pct + "%";
                finishColor = 0xFFFACC15;
                finishLabel = "¡Registrado en el Códice: " + target.displayName() + "!";
            }
        } else {
            accentRgb = 0x94A3B8;
            statusText = "Enfocando lente... " + pct + "%";
            finishColor = 0xFF94A3B8;
            finishLabel = "";
        }

        // Anillo exterior base + marcas giratorias alineadas con el lente centrado 3D
        float innerRimPx = LupaFirstPersonRenderer.computeProjectedRadiusPx(
                mc, h, LupaFirstPersonRenderer.LENS_INNER_RADIUS
        );
        float outerRimPx = LupaFirstPersonRenderer.computeProjectedRadiusPx(
                mc, h, LupaFirstPersonRenderer.LENS_OUTER_RADIUS
        );
        int ringRadius = Math.max(18, Math.round(innerRimPx - 5.0F));

        float spinAngle = (nowMs % 6000L) / 6000.0F * MathHelper.TAU;
        int baseRingAlpha = Math.round(115.0F * openEase);
        int baseRingColor = (baseRingAlpha << 24) | 0x1E293B;
        int activeArcCount = Math.max(0, Math.round(progress * ARC_SEGMENTS));

        for (int i = 0; i < ARC_SEGMENTS; i++) {
            double ang = -Math.PI * 0.5D + (i * MathHelper.TAU) / ARC_SEGMENTS;
            int px = cx + (int) Math.round(Math.cos(ang) * ringRadius);
            int py = cy + (int) Math.round(Math.sin(ang) * ringRadius);
            context.fill(px - 1, py - 1, px + 2, py + 2, baseRingColor);

            if (i < activeArcCount) {
                int arcAlpha = Math.round(230.0F * openEase);
                int arcColor = (arcAlpha << 24) | accentRgb;
                context.fill(px - 1, py - 1, px + 2, py + 2, arcColor);
            }
        }

        // 4 marcas orbitales de calibración cristalina dentro del borde interior del bisel
        int tickMarkColor = (Math.round(170.0F * openEase) << 24) | accentRgb;
        int tickRadius = ringRadius + 3;
        for (int m = 0; m < 4; m++) {
            double ang = spinAngle + m * (Math.PI * 0.5D);
            int mx = cx + (int) Math.round(Math.cos(ang) * tickRadius);
            int my = cy + (int) Math.round(Math.sin(ang) * tickRadius);
            context.fill(mx - 1, my - 1, mx + 1, my + 1, tickMarkColor);
        }

        // 4 escuadras de enfoque que se cierran hacia el centro al avanzar el análisis
        int bracketDist = Math.round(MathHelper.lerp(progress, ringRadius * 0.76F, ringRadius * 0.41F));
        int bracketLen = Math.max(5, Math.round(ringRadius * 0.20F));
        int bracketAlpha = Math.round(220.0F * openEase);
        int bracketColor = (bracketAlpha << 24) | accentRgb;
        drawFocusCorner(context, cx - bracketDist, cy - bracketDist, 1, 1, bracketLen, bracketColor);
        drawFocusCorner(context, cx + bracketDist, cy - bracketDist, -1, 1, bracketLen, bracketColor);
        drawFocusCorner(context, cx - bracketDist, cy + bracketDist, 1, -1, bracketLen, bracketColor);
        drawFocusCorner(context, cx + bracketDist, cy + bracketDist, -1, -1, bracketLen, bracketColor);

        // Línea horizontal de escaneo dentro de la lente
        int scanRange = Math.max(6, ringRadius - 10);
        int scanY = cy + Math.round(MathHelper.sin((nowMs % 1100L) / 1100.0F * MathHelper.TAU) * scanRange);
        int maxChordRadius = Math.max(4, ringRadius - 6);
        int scanHalfW = Math.max(8, (int) Math.round(Math.sqrt(Math.max(0.0D, maxChordRadius * maxChordRadius - (scanY - cy) * (scanY - cy)))));
        int scanColor = (Math.round(115.0F * openEase) << 24) | accentRgb;
        context.fill(cx - scanHalfW, scanY, cx + scanHalfW, scanY + 1, scanColor);

        // Etiqueta inferior limpia justo debajo del aro dorado de la Lupa
        TextRenderer font = mc.textRenderer;
        int textW = font.getWidth(statusText);
        int tx = cx - textW / 2;
        int ty = cy + Math.round(outerRimPx) + 10;
        int bgAlpha = Math.round(165.0F * openEase);
        context.fill(tx - 5, ty - 3, tx + textW + 5, ty + 11, bgAlpha << 24);
        context.fill(tx - 5, ty - 3, tx + textW + 5, ty - 2, (Math.round(180.0F * openEase) << 24) | accentRgb);
        context.drawTextWithShadow(font, statusText, tx, ty, (Math.round(255.0F * openEase) << 24) | accentRgb);
    }

    private static void renderFinishFlash(DrawContext context, MinecraftClient mc, float remainingRatio) {
        if (finishLabel.isEmpty() || remainingRatio <= 0.0F) {
            return;
        }
        int h = context.getScaledWindowHeight();
        int cx = context.getScaledWindowWidth() / 2;
        int cy = h / 2;
        float innerRimPx = LupaFirstPersonRenderer.computeProjectedRadiusPx(
                mc, h, LupaFirstPersonRenderer.LENS_INNER_RADIUS
        );
        float outerRimPx = LupaFirstPersonRenderer.computeProjectedRadiusPx(
                mc, h, LupaFirstPersonRenderer.LENS_OUTER_RADIUS
        );
        int ringRadius = Math.max(18, Math.round(innerRimPx - 5.0F));
        int alpha = Math.round(255.0F * MathHelper.clamp(remainingRatio, 0.0F, 1.0F));
        int color = (alpha << 24) | (finishColor & 0x00FFFFFF);
        int expandR = ringRadius + Math.round((1.0F - remainingRatio) * 14.0F);
        for (int i = 0; i < 16; i++) {
            double ang = (i * MathHelper.TAU) / 16.0D;
            int px = cx + (int) Math.round(Math.cos(ang) * expandR);
            int py = cy + (int) Math.round(Math.sin(ang) * expandR);
            context.fill(px - 1, py - 1, px + 1, py + 1, color);
        }
        TextRenderer font = mc.textRenderer;
        int textW = font.getWidth(finishLabel);
        int tx = cx - textW / 2;
        int ty = cy + Math.round(outerRimPx) + 10;
        context.drawTextWithShadow(font, finishLabel, tx, ty, color);
    }

    private static void drawFocusCorner(DrawContext context, int x, int y, int dirX, int dirY, int len, int color) {
        int x1 = dirX > 0 ? x : x - len;
        int x2 = dirX > 0 ? x + len : x + 1;
        context.fill(x1, y, x2, y + 1, color);
        int y1 = dirY > 0 ? y : y - len;
        int y2 = dirY > 0 ? y + len : y + 1;
        context.fill(x, y1, x + 1, y2, color);
    }
}
