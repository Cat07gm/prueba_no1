package pruebano1.modid.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.client.encyclopedia.EncyclopediaRarity;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;

/**
 * Dibuja contornos de color sobre los 10 iconos vanilla de armadura en el HUD
 * cuando la protección total supera los 20 puntos base, siguiendo los colores de
 * rareza de la enciclopedia por bloques de 20 puntos (omitiendo el nivel verde):
 * - 1..20: barra vanilla estándar (Común / sin contorno extra)
 * - 21..40: contorno Raro (azul cian #28BEFF)
 * - 41..60: contorno Épico (magenta #E64DFF)
 * - 61..80: contorno Dorado pulsante (#F2B632 <-> #FFDF66)
 * - 81..100+: contorno Escarlata radiante (#D11F2A <-> #FF5959)
 */
public final class ArmorOverflowHudRenderer {

    public static final int VANILLA_MAX_ARMOR = 20;
    private static final int ICONS_PER_BAR = 10;
    private static final int POINTS_PER_BAR = 20;
    private static final int MAX_OVERFLOW_TIER = 4;

    private static final int LEGENDARY_GOLD_PRIMARY = 0xFFF2B632;
    private static final int LEGENDARY_GOLD_HIGHLIGHT = 0xFFFFDF66;

    private static final Identifier OUTLINE_FULL_TEXTURE =
            Identifier.of(Prueba_no1.MOD_ID, "hud/armor_outline_full");
    private static final Identifier OUTLINE_HALF_TEXTURE =
            Identifier.of(Prueba_no1.MOD_ID, "hud/armor_outline_half");

    private ArmorOverflowHudRenderer() {
    }

    public static void renderOverflowOutlines(
            DrawContext context,
            PlayerEntity player,
            int topY,
            int heartRows,
            int heartRowHeight,
            int leftX
    ) {
        if (player == null) {
            return;
        }

        int armor = player.getArmor();
        if (armor <= VANILLA_MAX_ARMOR) {
            return;
        }

        // Misma coordenada Y que calcula InGameHud.renderArmor sobre la barra de vida.
        int y = topY - (heartRows - 1) * heartRowHeight - 10;

        int overflow = armor - VANILLA_MAX_ARMOR;
        int rawTier = (overflow - 1) / POINTS_PER_BAR + 1;
        int currentTier;
        int pointsInTier;
        if (rawTier > MAX_OVERFLOW_TIER) {
            currentTier = MAX_OVERFLOW_TIER;
            pointsInTier = POINTS_PER_BAR;
        } else {
            currentTier = rawTier;
            pointsInTier = overflow - (currentTier - 1) * POINTS_PER_BAR;
        }
        int previousTier = currentTier - 1;

        float animTimeSeconds = (Util.getMeasuringTimeMs() % 100000L) / 1000.0F;
        int currentColor = getTierOutlineColor(currentTier, animTimeSeconds);
        int previousColor = getTierOutlineColor(previousTier, animTimeSeconds);

        // Los iconos de 9x9 se dibujan cada 8 px (se solapan 1 px en el borde), así que
        // pintamos primero el nivel anterior en los iconos restantes y luego el actual encima.
        if (previousTier >= 1) {
            for (int i = 0; i < ICONS_PER_BAR; i++) {
                if (i * 2 + 1 >= pointsInTier) {
                    context.drawGuiTexture(
                            RenderLayer::getGuiTextured,
                            OUTLINE_FULL_TEXTURE,
                            leftX + i * 8,
                            y,
                            9,
                            9,
                            previousColor
                    );
                }
            }
        }

        for (int i = 0; i < ICONS_PER_BAR; i++) {
            int iconX = leftX + i * 8;
            int threshold = i * 2 + 1;
            if (threshold < pointsInTier) {
                context.drawGuiTexture(
                        RenderLayer::getGuiTextured,
                        OUTLINE_FULL_TEXTURE,
                        iconX,
                        y,
                        9,
                        9,
                        currentColor
                );
            } else if (threshold == pointsInTier) {
                context.drawGuiTexture(
                        RenderLayer::getGuiTextured,
                        OUTLINE_HALF_TEXTURE,
                        iconX,
                        y,
                        9,
                        9,
                        currentColor
                );
            }
        }
    }

    private static int getTierOutlineColor(int tier, float animTimeSeconds) {
        if (tier <= 0) {
            return 0;
        }
        float wave = 0.5F + 0.5F * MathHelper.sin(animTimeSeconds * 3.2F);
        return switch (tier) {
            case 1 -> EncyclopediaRarity.RARE.getBorderColor();
            case 2 -> EncyclopediaRarity.EPIC.getBorderColor();
            case 3 -> EncyclopediaTheme.lerpArgb(LEGENDARY_GOLD_PRIMARY, LEGENDARY_GOLD_HIGHLIGHT, wave);
            default -> EncyclopediaTheme.lerpArgb(EncyclopediaTheme.SCARLET_MAIN, EncyclopediaTheme.SCARLET_BRIGHT, wave);
        };
    }
}
