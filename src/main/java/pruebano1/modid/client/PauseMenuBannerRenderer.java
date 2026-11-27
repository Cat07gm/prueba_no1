package pruebano1.modid.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;

/**
 * Renderiza el título grande de "LON TERRY" sobre el menú de pausa dentro de un estandarte
 * ceremonial carmesí y oro con animación de despliegue progresivo en tiempo real.
 */
public final class PauseMenuBannerRenderer {

    private static final Identifier LONTERRY_TITLE_TEXTURE =
            Identifier.of("prueba_no1", "textures/gui/title/lon_terry_title.png");

    private static final float TITLE_ASPECT_RATIO = 1296.0F / 243.0F;
    private static final long ROD_DURATION_MS = 130L;
    private static final long UNFURL_DELAY_MS = 60L;
    private static final long UNFURL_DURATION_MS = 420L;
    private static final long SHEEN_START_MS = 280L;
    private static final long SHEEN_DURATION_MS = 360L;

    private PauseMenuBannerRenderer() {
    }

    public static void render(DrawContext context, int screenWidth, int screenHeight, int firstButtonY, long openTimeMs) {
        if (context == null || screenWidth <= 40 || screenHeight <= 40 || openTimeMs <= 0L) {
            return;
        }

        long elapsedMs = Math.max(0L, Util.getMeasuringTimeMs() - openTimeMs);

        int availableH = Math.max(36, firstButtonY - 10);
        boolean largeLayout = availableH >= 64 && screenWidth >= 260;

        int baseClothW = largeLayout ? 232 : 216;
        int baseRodH = largeLayout ? 6 : 5;
        int baseBodyH = largeLayout ? 49 : 44;
        int baseHemH = largeLayout ? 7 : 6;
        int baseTitleW = largeLayout ? 192 : 176;
        int baseTitleH = largeLayout ? 36 : 33;

        float rawScale = Math.min(
                (screenWidth - 20) / (float) (baseClothW + 12),
                availableH / (float) (baseRodH + baseBodyH + baseHemH)
        );
        float scale = MathHelper.clamp(rawScale, 0.55F, 1.0F);

        int clothW = Math.max(120, Math.round(baseClothW * scale)) & ~1;
        int rodH = Math.max(4, Math.round(baseRodH * scale));
        int bodyH = Math.max(24, Math.round(baseBodyH * scale));
        int hemH = Math.max(4, Math.round(baseHemH * scale));
        int targetClothH = bodyH + hemH;
        int totalBannerH = rodH + targetClothH;

        int bannerBottomY = firstButtonY - 6;
        int bannerTopY = Math.max(4, bannerBottomY - totalBannerH);
        int bannerX = (screenWidth - clothW) / 2;

        // Etapa 1: Travesaño superior de madera oscura con remates dorados (0..130 ms)
        float rodT = MathHelper.clamp(elapsedMs / (float) ROD_DURATION_MS, 0.0F, 1.0F);
        float rodInv = 1.0F - rodT;
        float rodEased = 1.0F - rodInv * rodInv * rodInv;
        float rodBack = MathHelper.clamp(easeOutBack(rodT), 0.0F, 1.06F);
        int targetRodHalfW = (clothW + 8) / 2;
        int currentRodHalfW = Math.max(12, Math.round(targetRodHalfW * (0.38F + 0.62F * rodBack)));
        int rodDropOffset = Math.round((1.0F - rodEased) * -5.0F);
        int rodY = bannerTopY + rodDropOffset;
        int centerX = screenWidth / 2;

        drawCrossbar(context, centerX, rodY, currentRodHalfW, rodH);

        // Etapa 2: Tela del estandarte desenrollándose hacia abajo y revelando "LON TERRY" (60..480 ms)
        if (elapsedMs <= 55L) {
            return;
        }

        float u = MathHelper.clamp((elapsedMs - UNFURL_DELAY_MS) / (float) UNFURL_DURATION_MS, 0.0F, 1.0F);
        float invU = 1.0F - u;
        float baseUnroll = 1.0F - invU * invU * invU;
        float clothSettle = (float) Math.sin(u * Math.PI) * invU * 0.035F;
        float unroll = MathHelper.clamp(baseUnroll + clothSettle, 0.0F, 1.0F);

        int bodyTopY = rodY + rodH;
        int currentClothH = Math.round(targetClothH * unroll);

        if (currentClothH >= 2) {
            int insetX = Math.max(5, Math.round(7.0F * scale));
            int insetTop = Math.max(3, Math.round(5.0F * scale));
            int plaqueX = bannerX + insetX;
            int plaqueW = Math.max(40, clothW - insetX * 2);
            int plaqueY = bodyTopY + insetTop;
            int plaqueH = Math.max(18, bodyH - Math.max(7, Math.round(9.0F * scale)));

            int maxTitleH = Math.max(14, plaqueH - 2);
            int maxTitleW = Math.max(60, plaqueW - 8);
            int titleW = Math.min(Math.round(baseTitleW * scale), maxTitleW);
            int titleH = Math.min(Math.round(baseTitleH * scale), maxTitleH);
            if (titleH * TITLE_ASPECT_RATIO > titleW) {
                titleH = Math.max(10, Math.round(titleW / TITLE_ASPECT_RATIO));
            } else {
                titleW = Math.max(48, Math.round(titleH * TITLE_ASPECT_RATIO));
            }
            int titleX = centerX - titleW / 2;
            int titleY = plaqueY + (plaqueH - titleH) / 2;

            context.enableScissor(bannerX - 6, bodyTopY, bannerX + clothW + 6, bodyTopY + currentClothH);
            try {
                drawBannerCloth(context, bannerX, bodyTopY, clothW, bodyH, hemH, centerX);
                drawShowcasePlaque(context, plaqueX, plaqueY, plaqueW, plaqueH, elapsedMs);
                drawLargeLonTerryTitle(context, titleX, titleY, titleW, titleH);

                // Etapa 3: Destello dorado suave al terminar de desplegarse (280..640 ms)
                if (elapsedMs >= SHEEN_START_MS && elapsedMs <= SHEEN_START_MS + SHEEN_DURATION_MS) {
                    drawRevealSheen(context, plaqueX + 2, plaqueY + 2, plaqueW - 4, plaqueH - 4, titleX, titleW, elapsedMs);
                }
            } finally {
                context.disableScissor();
            }
        }

        // Rollo de tela 3D en el borde inferior que avanza mientras el estandarte se desglosa
        if (u < 0.985F) {
            int rollH = Math.max(2, Math.round(7.0F * (1.0F - u * 0.72F)));
            int rollY = bodyTopY + currentClothH - rollH / 2;
            int localRelY = Math.max(0, currentClothH - 1);
            int hemIn = hemInset(localRelY, clothW, bodyH);
            int rollLeft = bannerX + hemIn - 2;
            int rollRight = bannerX + clothW - hemIn + 2;
            drawScrollCylinder(context, rollLeft, rollRight, rollY, rollH);
        }
    }

    private static void drawCrossbar(DrawContext context, int centerX, int rodY, int halfW, int rodH) {
        int left = centerX - halfW;
        int right = centerX + halfW;

        // Sombra suave detrás del travesaño
        context.fill(left - 1, rodY + 2, right + 2, rodY + rodH + 2, 0x52000000);

        // Madera oscura biselada
        context.fill(left, rodY, right, rodY + rodH, EncyclopediaTheme.WOOD_OUTER_BORDER);
        if (rodH >= 3 && right - left >= 4) {
            context.fill(left + 1, rodY + 1, right - 1, rodY + rodH - 1, EncyclopediaTheme.WOOD_MID);
            context.fill(left + 1, rodY + 1, right - 1, rodY + 2, EncyclopediaTheme.WOOD_HIGHLIGHT);
            context.fill(left + 1, rodY + rodH - 2, right - 1, rodY + rodH - 1, EncyclopediaTheme.WOOD_DARK);
        }

        // Anillas doradas de sujeción simétricas
        int ringOffset = Math.max(18, Math.round(halfW * 0.62F));
        drawHangingRing(context, centerX - ringOffset, rodY, rodH);
        drawHangingRing(context, centerX + ringOffset - 3, rodY, rodH);

        // Remates esculpidos de oro y rubí en ambos extremos
        drawRodFinial(context, left - 3, rodY - 1, rodH + 2, true);
        drawRodFinial(context, right - 1, rodY - 1, rodH + 2, false);
    }

    private static void drawHangingRing(DrawContext context, int x, int rodY, int rodH) {
        context.fill(x, rodY, x + 3, rodY + rodH + 1, EncyclopediaTheme.GOLD_DEEP);
        context.fill(x + 1, rodY + 1, x + 2, rodY + rodH, EncyclopediaTheme.GOLD_BRIGHT);
    }

    private static void drawRodFinial(DrawContext context, int x, int y, int h, boolean leftSide) {
        int tipX = leftSide ? x : x + 3;
        context.fill(x, y, x + 4, y + h, EncyclopediaTheme.WOOD_OUTER_BORDER);
        context.fill(x + 1, y + 1, x + 3, y + h - 1, EncyclopediaTheme.GOLD_DEEP);
        context.fill(x + 1, y + 1, x + 3, y + Math.max(2, h / 2), EncyclopediaTheme.GOLD_BRIGHT);
        int midY = y + h / 2 - 1;
        context.fill(tipX, midY, tipX + 1, midY + 2, EncyclopediaTheme.SCARLET_BRIGHT);
    }

    private static void drawBannerCloth(DrawContext context, int bannerX, int bodyTopY, int clothW, int bodyH, int hemH, int centerX) {
        int totalH = bodyH + hemH;
        for (int relY = 0; relY < totalH; relY++) {
            int py = bodyTopY + relY;
            int in0 = hemInset(relY, clothW, bodyH);
            int in1 = hemInset(relY + 1, clothW, bodyH);
            int in2 = hemInset(relY + 2, clothW, bodyH);

            int left0 = bannerX + in0;
            int right0 = bannerX + clothW - in0;
            if (right0 <= left0) {
                continue;
            }

            // Sombra proyectada y borde exterior de madera oscura
            context.fill(left0 + 2, py + 2, right0 + 2, py + 3, 0x50000000);
            context.fill(left0, py, right0, py + 1, EncyclopediaTheme.WOOD_OUTER_BORDER);

            // Borde inferior sólido en las últimas filas del dobladillo
            boolean isBottomOuter = relY >= totalH - 1;
            boolean isBottomGold = relY >= totalH - 3 && relY < totalH - 1;
            if (isBottomOuter) {
                continue;
            }

            int goldIn = Math.max(in0 + 1, in1);
            int nextGoldIn = Math.max(in1 + 1, in2);
            int gLeft = bannerX + goldIn;
            int gRight = bannerX + clothW - goldIn;
            if (gRight > gLeft) {
                int goldTone = (relY <= 1 || isBottomGold) ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.GOLD_MAIN;
                context.fill(gLeft, py, gRight, py + 1, goldTone);
            }

            if (isBottomGold) {
                continue;
            }

            int clothIn = Math.max(goldIn + 2, nextGoldIn);
            int cLeft = bannerX + clothIn;
            int cRight = bannerX + clothW - clothIn;
            if (cRight > cLeft) {
                float tCloth = relY / (float) Math.max(1, totalH - 1);
                int clothColor = EncyclopediaTheme.lerpArgb(0xFF861A25, 0xFF470B11, tCloth);
                context.fill(cLeft, py, cRight, py + 1, clothColor);
                context.fill(cLeft, py, cLeft + 1, py + 1, 0x34000000);
                context.fill(cRight - 1, py, cRight, py + 1, 0x34000000);
            }
        }

        // Gema heráldica central en el dobladillo inferior del estandarte
        if (hemH >= 5) {
            int gemY = bodyTopY + bodyH + Math.max(0, (hemH - 5) / 2);
            drawCornerGem(context, centerX - 2, gemY, EncyclopediaTheme.GOLD_BRIGHT, EncyclopediaTheme.SCARLET_BRIGHT);
        }
    }

    private static void drawShowcasePlaque(DrawContext context, int plaqueX, int plaqueY, int plaqueW, int plaqueH, long elapsedMs) {
        int bottom = plaqueY + plaqueH;

        context.fill(plaqueX + 1, plaqueY + 1, plaqueX + plaqueW + 1, bottom + 1, 0x55000000);
        context.fill(plaqueX, plaqueY, plaqueX + plaqueW, bottom, EncyclopediaTheme.WOOD_OUTER_BORDER);
        if (plaqueW > 4 && plaqueH > 4) {
            context.fillGradient(plaqueX + 1, plaqueY + 1, plaqueX + plaqueW - 1, bottom - 1, 0xF026130B, 0xF0130905);
            context.drawBorder(plaqueX + 1, plaqueY + 1, plaqueW - 2, plaqueH - 2, EncyclopediaTheme.GOLD_DARK);
            if (plaqueW > 8 && plaqueH > 8) {
                context.drawBorder(plaqueX + 2, plaqueY + 2, plaqueW - 4, plaqueH - 4, EncyclopediaTheme.SCARLET_DEEP);
            }
        }

        // 4 remaches escarlata y oro en las esquinas de la placa con pulso suave al terminar de abrir
        float pulse = elapsedMs > 500L
                ? 0.5F + 0.5F * (float) Math.sin((elapsedMs - 500L) * 0.003F)
                : 0.4F;
        int gemGold = EncyclopediaTheme.lerpArgb(EncyclopediaTheme.GOLD_MAIN, EncyclopediaTheme.GOLD_BRIGHT, pulse);
        int gemRed = EncyclopediaTheme.lerpArgb(EncyclopediaTheme.SCARLET_MAIN, EncyclopediaTheme.SCARLET_BRIGHT, pulse);

        drawCornerGem(context, plaqueX + 3, plaqueY + 3, gemGold, gemRed);
        drawCornerGem(context, plaqueX + plaqueW - 7, plaqueY + 3, gemGold, gemRed);
        drawCornerGem(context, plaqueX + 3, bottom - 7, gemGold, gemRed);
        drawCornerGem(context, plaqueX + plaqueW - 7, bottom - 7, gemGold, gemRed);
    }

    private static void drawLargeLonTerryTitle(DrawContext context, int titleX, int titleY, int titleW, int titleH) {
        int shadowTint = ColorHelper.getArgb(150, 8, 3, 2);
        context.drawTexture(
                RenderLayer::getGuiTextured,
                LONTERRY_TITLE_TEXTURE,
                titleX + 1,
                titleY + 1,
                0.0F,
                0.0F,
                titleW,
                titleH,
                titleW,
                titleH,
                shadowTint
        );

        context.drawTexture(
                RenderLayer::getGuiTextured,
                LONTERRY_TITLE_TEXTURE,
                titleX,
                titleY,
                0.0F,
                0.0F,
                titleW,
                titleH,
                titleW,
                titleH,
                0xFFFFFFFF
        );
    }

    private static void drawRevealSheen(DrawContext context, int clipX, int clipY, int clipW, int clipH,
                                        int titleX, int titleW, long elapsedMs) {
        if (clipW <= 2 || clipH <= 2) {
            return;
        }
        float sheenT = MathHelper.clamp((elapsedMs - SHEEN_START_MS) / (float) SHEEN_DURATION_MS, 0.0F, 1.0F);
        float envelope = (float) Math.sin(sheenT * Math.PI);
        if (envelope <= 0.02F) {
            return;
        }

        int bandW = Math.max(18, Math.round(titleW * 0.18F));
        int sweepStart = titleX - bandW;
        int sweepEnd = titleX + titleW + bandW;
        int bandCenterX = Math.round(MathHelper.lerp(sheenT, (float) sweepStart, (float) sweepEnd));

        int outerLeft = Math.max(clipX, bandCenterX - bandW / 2);
        int outerRight = Math.min(clipX + clipW, bandCenterX + bandW / 2);
        if (outerRight > outerLeft) {
            int outerAlpha = Math.round(0x2E * envelope);
            context.fill(outerLeft, clipY, outerRight, clipY + clipH, (outerAlpha << 24) | 0xFFE588);
        }

        int coreW = Math.max(6, bandW / 3);
        int coreLeft = Math.max(clipX, bandCenterX - coreW / 2);
        int coreRight = Math.min(clipX + clipW, bandCenterX + coreW / 2);
        if (coreRight > coreLeft) {
            int coreAlpha = Math.round(0x18 * envelope);
            context.fill(coreLeft, clipY, coreRight, clipY + clipH, (coreAlpha << 24) | 0xFFF5DF);
        }
    }

    private static void drawScrollCylinder(DrawContext context, int rollLeft, int rollRight, int rollY, int rollH) {
        if (rollRight - rollLeft < 8 || rollH < 2) {
            return;
        }
        int bottom = rollY + rollH;

        // Sombra proyectada debajo del rollo móvil
        context.fill(rollLeft + 1, rollY + 2, rollRight + 2, bottom + 2, 0x55000000);

        // Carcasa oscura del rollo
        context.fill(rollLeft, rollY, rollRight, bottom, EncyclopediaTheme.WOOD_OUTER_BORDER);

        if (rollH >= 3 && rollRight - rollLeft >= 6) {
            int clothLeft = rollLeft + 3;
            int clothRight = rollRight - 3;

            // Bandas cilíndricas de tela enrollada (sombra arriba/abajo, brillo curvo al centro)
            if (rollH >= 5) {
                context.fill(clothLeft, rollY + 1, clothRight, rollY + 2, 0xFF5A0D15);
                context.fill(clothLeft, rollY + 2, clothRight, bottom - 2, 0xFFB82432);
                context.fill(clothLeft, bottom - 2, clothRight, bottom - 1, 0xFF3E070C);
            } else {
                context.fill(clothLeft, rollY + 1, clothRight, bottom - 1, 0xFFB82432);
            }

            // Aros dorados en los extremos del rollo
            context.fill(rollLeft + 1, rollY + 1, rollLeft + 3, bottom - 1, EncyclopediaTheme.GOLD_MAIN);
            context.fill(rollLeft + 1, rollY + 1, rollLeft + 3, rollY + 2, EncyclopediaTheme.GOLD_BRIGHT);
            context.fill(rollRight - 3, rollY + 1, rollRight - 1, bottom - 1, EncyclopediaTheme.GOLD_MAIN);
            context.fill(rollRight - 3, rollY + 1, rollRight - 1, rollY + 2, EncyclopediaTheme.GOLD_BRIGHT);
        }
    }

    private static void drawCornerGem(DrawContext context, int x, int y, int gold, int red) {
        context.fill(x, y, x + 4, y + 4, EncyclopediaTheme.WOOD_OUTER_BORDER);
        context.fill(x + 1, y + 1, x + 3, y + 3, red);
        context.fill(x, y, x + 1, y + 1, gold);
        context.fill(x + 3, y, x + 4, y + 1, gold);
        context.fill(x, y + 3, x + 1, y + 4, gold);
        context.fill(x + 3, y + 3, x + 4, y + 4, gold);
    }

    private static int hemInset(int relY, int clothW, int bodyH) {
        if (relY < bodyH) {
            return 0;
        }
        int step = (relY - bodyH + 1) * 2;
        return Math.min(Math.max(0, clothW / 2 - 6), step);
    }

    private static float easeOutBack(float t) {
        float c1 = 1.15F;
        float c3 = c1 + 1.0F;
        float u = t - 1.0F;
        return 1.0F + c3 * u * u * u + c1 * u * u;
    }
}
