package pruebano1.modid.client;

import net.minecraft.client.gui.DrawContext;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;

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
        context.fillGradient(left, top, right, bottom, 0xF7462C17, 0xF726160B);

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

    public static void renderTonyCoinTooltip(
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

        // Sombra exterior proyectada
        context.fill(left + 2, top + 2, right + 2, bottom + 2, 0x7A000000);

        // Contorno exterior rubí oscuro e interior azul-índigo real de la ficha Tony Coin
        context.fill(left - 1, top - 1, right + 1, bottom + 1, 0xFF3A0614);
        context.fillGradient(left, top, right, bottom, 0xF7281259, 0xF712072B);

        // Marco dorado de moneda con bisel brillante
        context.fill(left, top, right, top + 2, EncyclopediaTheme.GOLD_BRIGHT);
        context.fill(left, top, left + 2, bottom, EncyclopediaTheme.GOLD_MAIN);
        context.fill(left, bottom - 2, right, bottom, EncyclopediaTheme.GOLD_DEEP);
        context.fill(right - 2, top, right, bottom, EncyclopediaTheme.GOLD_DEEP);

        // Filete interior fino carmesí
        if (boxW > 8 && boxH > 8) {
            context.drawBorder(left + 3, top + 3, boxW - 6, boxH - 6, 0xAA9E1620);
        }

        // Joyas rubí en las 4 esquinas
        drawRubyStud(context, left + 1, top + 1);
        drawRubyStud(context, right - 4, top + 1);
        drawRubyStud(context, left + 1, bottom - 4);
        drawRubyStud(context, right - 4, bottom - 4);

        // Remates centrales de ficha de casino arriba y abajo
        if (boxW >= 24) {
            int midX = left + boxW / 2;
            context.fill(midX - 4, top, midX + 4, top + 2, 0xFFE11D48);
            context.fill(midX - 1, top, midX + 1, top + 2, EncyclopediaTheme.GOLD_BRIGHT);
            context.fill(midX - 4, bottom - 2, midX + 4, bottom, 0xFFE11D48);
            context.fill(midX - 1, bottom - 2, midX + 1, bottom, EncyclopediaTheme.GOLD_BRIGHT);
        }

        // Acentos laterales rubí con brillo dorado
        if (boxH >= 14) {
            int midY = top + boxH / 2;
            context.fill(left + 1, midY - 2, left + 3, midY + 2, 0xFFE11D48);
            context.fill(left + 1, midY - 1, left + 2, midY + 1, EncyclopediaTheme.GOLD_BRIGHT);
            context.fill(right - 3, midY - 2, right - 1, midY + 2, 0xFFE11D48);
            context.fill(right - 2, midY - 1, right - 1, midY + 1, EncyclopediaTheme.GOLD_BRIGHT);
        }

        context.getMatrices().pop();
    }

    private static void drawRubyStud(DrawContext context, int x, int y) {
        context.fill(x, y, x + 3, y + 3, 0xFF6B0B20);
        context.fill(x + 1, y + 1, x + 2, y + 2, 0xFFE11D48);
        context.fill(x, y, x + 1, y + 1, EncyclopediaTheme.GOLD_BRIGHT);
    }
}
