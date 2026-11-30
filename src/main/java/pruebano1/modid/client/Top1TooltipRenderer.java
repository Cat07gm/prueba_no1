package pruebano1.modid.client;

import net.minecraft.client.gui.DrawContext;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;

/**
 * Dibuja la caja de información dorada con tono pergamino/madera característica de Mod Lon Terry
 * para los 6 Objetos Especiales y el Título TOP 1 de Reynosa Tamaulipas.
 */
public final class Top1TooltipRenderer {

    private Top1TooltipRenderer() {
    }

    public static void renderParchmentGoldTooltip(
            DrawContext context,
            int x,
            int y,
            int width,
            int height,
            int z
    ) {
        int left = x - 5;
        int top = y - 5;
        int right = x + width + 5;
        int bottom = y + height + 5;
        int boxW = right - left;
        int boxH = bottom - top;

        context.getMatrices().push();
        context.getMatrices().translate(0.0F, 0.0F, (float) z);

        // Sombra proyectada exterior
        context.fill(left + 2, top + 2, right + 2, bottom + 2, 0x77000000);

        // Marco exterior oscuro madera/bronce
        context.fill(left - 1, top - 1, right + 1, bottom + 1, EncyclopediaTheme.WOOD_OUTER_BORDER);
        // Fondo cálido pergamino café oscuro para máxima legibilidad del texto dorado/blanco
        context.fillGradient(left, top, right, bottom, 0xF7462C17, 0xF726160B);

        // Bisel dorado principal y filete inferior profundo (estilo estandarte pergamino del mod)
        context.fill(left, top, right, top + 2, EncyclopediaTheme.GOLD_BRIGHT);
        context.fill(left, top, left + 2, bottom, EncyclopediaTheme.GOLD_MAIN);
        context.fill(left, bottom - 2, right, bottom, EncyclopediaTheme.GOLD_DEEP);
        context.fill(right - 2, top, right, bottom, EncyclopediaTheme.GOLD_DEEP);

        // Filete interior fino de pergamino/oro
        if (boxW > 8 && boxH > 8) {
            context.drawBorder(left + 3, top + 3, boxW - 6, boxH - 6, 0x99B07B16);
        }

        // Remaches dorados en las 4 esquinas y pequeño acento carmesí lateral
        EncyclopediaTheme.drawGoldStud(context, left + 1, top + 1);
        EncyclopediaTheme.drawGoldStud(context, right - 4, top + 1);
        EncyclopediaTheme.drawGoldStud(context, left + 1, bottom - 4);
        EncyclopediaTheme.drawGoldStud(context, right - 4, bottom - 4);
        if (boxH >= 14) {
            int midY = top + boxH / 2;
            context.fill(left + 1, midY - 2, left + 3, midY + 2, EncyclopediaTheme.SCARLET_MAIN);
            context.fill(right - 3, midY - 2, right - 1, midY + 2, EncyclopediaTheme.SCARLET_MAIN);
        }

        context.getMatrices().pop();
    }
}
