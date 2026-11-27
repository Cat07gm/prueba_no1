package pruebano1.modid.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;
import pruebano1.modid.item.TerryBackpackTier;
import pruebano1.modid.screen.TerryBackpackScreenHandler;

/**
 * Pantalla dual para la Mochila Terry:
 * - Blanca (5), Azul Cian (9) y Morada (14) usan diseño clásico tipo cofre de Minecraft.
 * - Dorada / Lon Terry (18) usa la estética de madera noble, pergamino cálido, oro y escarlata de Lon Terry.
 */
public class TerryBackpackScreen extends HandledScreen<TerryBackpackScreenHandler> {

    private final TerryBackpackTier tier;

    public TerryBackpackScreen(TerryBackpackScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.tier = handler.getTier();
        this.backgroundWidth = this.tier.getBackgroundWidth();
        this.backgroundHeight = this.tier.getBackgroundHeight();

        if (this.tier.isLonTerryStyled()) {
            this.titleX = 16;
            this.titleY = 14;
            this.playerInventoryTitleX = 15;
            this.playerInventoryTitleY = 73;
        } else {
            this.titleX = 8;
            this.titleY = 6;
            this.playerInventoryTitleX = 8;
            this.playerInventoryTitleY = this.tier.getPlayerInvY() - 11;
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        this.drawMouseoverTooltip(context, mouseX, mouseY);
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int gx = this.x;
        int gy = this.y;
        int gw = this.backgroundWidth;
        int gh = this.backgroundHeight;

        if (this.tier.isLonTerryStyled()) {
            drawLonTerryBackground(context, gx, gy, gw, gh);
        } else {
            drawClassicChestBackground(context, gx, gy, gw, gh);
        }
    }

    private void drawClassicChestBackground(DrawContext context, int gx, int gy, int gw, int gh) {
        // Sombra suave y marco clásico de GUI estilo cofre de Minecraft
        context.fill(gx + 2, gy + 2, gx + gw + 2, gy + gh + 2, 0x44000000);
        context.fill(gx, gy, gx + gw, gy + gh, 0xFF000000);
        context.fill(gx + 1, gy + 1, gx + gw - 1, gy + gh - 1, 0xFFC6C6C6);

        // Bisel claro arriba/izquierda y bisel oscuro abajo/derecha
        context.fill(gx + 1, gy + 1, gx + gw - 2, gy + 3, 0xFFFFFFFF);
        context.fill(gx + 1, gy + 1, gx + 3, gy + gh - 2, 0xFFFFFFFF);
        context.fill(gx + 2, gy + gh - 3, gx + gw - 1, gy + gh - 1, 0xFF555555);
        context.fill(gx + gw - 3, gy + 2, gx + gw - 1, gy + gh - 1, 0xFF555555);
        context.fill(gx + gw - 3, gy + 1, gx + gw - 1, gy + 3, 0xFFC6C6C6);
        context.fill(gx + 1, gy + gh - 3, gx + 3, gy + gh - 1, 0xFFC6C6C6);

        // Detalle sutil de color de la mochila bajo el encabezado
        int accent = this.tier.getAccentColor();
        context.fill(gx + 7, gy + 16, gx + gw - 7, gy + 17, accent);

        // Bandeja sutil alrededor de los slots de la mochila
        int gridX = gx + this.tier.getStorageStartX() - 2;
        int gridY = gy + this.tier.getStorageStartY() - 2;
        int gridW = this.tier.getColumns() * 18 + 2;
        int gridH = this.tier.getRows() * 18 + 2;
        context.fill(gridX, gridY, gridX + gridW, gridY + gridH, 0xFFB0B0B0);

        for (Slot slot : this.handler.slots) {
            drawVanillaRecessedSlot(context, gx + slot.x - 1, gy + slot.y - 1);
        }
    }

    private void drawLonTerryBackground(DrawContext context, int gx, int gy, int gw, int gh) {
        // Cubierta exterior de madera oscura biselada + 4 broches Escarlata y Oro
        EncyclopediaTheme.drawBookOuterFrame(context, gx, gy, gw, gh);
        // Páginas interiores de pergamino cálido
        EncyclopediaTheme.drawParchmentPage(context, gx + 6, gy + 6, gw - 12, gh - 12);

        // Estandarte ceremonial carmesí y oro en el encabezado
        int bannerX = gx + 12;
        int bannerY = gy + 9;
        int bannerW = gw - 24;
        int bannerH = 17;
        context.fill(bannerX, bannerY, bannerX + bannerW, bannerY + bannerH, EncyclopediaTheme.WOOD_OUTER_BORDER);
        context.fillGradient(bannerX + 1, bannerY + 1, bannerX + bannerW - 1, bannerY + bannerH - 1, 0xFF821924, 0xFF4A0A10);
        context.drawBorder(bannerX + 1, bannerY + 1, bannerW - 2, bannerH - 2, EncyclopediaTheme.GOLD_MAIN);
        EncyclopediaTheme.drawGoldStud(context, bannerX + 3, bannerY + 7);
        EncyclopediaTheme.drawGoldStud(context, bannerX + bannerW - 6, bannerY + 7);

        // Separador ornamentado con gema central entre la mochila y el inventario
        int divY = gy + 68;
        int centerX = gx + gw / 2;
        context.fill(gx + 16, divY, gx + gw - 16, divY + 1, EncyclopediaTheme.GOLD_DEEP);
        context.fill(centerX - 2, divY - 2, centerX + 3, divY + 3, EncyclopediaTheme.WOOD_OUTER_BORDER);
        context.fill(centerX - 1, divY - 1, centerX + 2, divY + 2, EncyclopediaTheme.GOLD_BRIGHT);
        context.fill(centerX, divY, centerX + 1, divY + 1, EncyclopediaTheme.SCARLET_BRIGHT);

        int storageCount = this.tier.getSlotCount();
        for (Slot slot : this.handler.slots) {
            int sx = gx + slot.x - 1;
            int sy = gy + slot.y - 1;
            int accentBorder = slot.id < storageCount ? EncyclopediaTheme.GOLD_MAIN : 0;
            EncyclopediaTheme.drawMinecraftSlot(context, sx, sy, 18, false, false, accentBorder);
        }
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        if (this.tier.isLonTerryStyled()) {
            int centeredTitleX = (this.backgroundWidth - this.textRenderer.getWidth(this.title)) / 2;
            context.drawText(this.textRenderer, this.title, centeredTitleX, this.titleY, EncyclopediaTheme.GOLD_BRIGHT, true);
            context.drawText(this.textRenderer, this.playerInventoryTitle, this.playerInventoryTitleX, this.playerInventoryTitleY, EncyclopediaTheme.INK_TITLE, false);
        } else {
            context.drawText(this.textRenderer, this.title, this.titleX, this.titleY, 0xFF404040, false);
            context.drawText(this.textRenderer, this.playerInventoryTitle, this.playerInventoryTitleX, this.playerInventoryTitleY, 0xFF404040, false);
        }
    }

    private static void drawVanillaRecessedSlot(DrawContext context, int x, int y) {
        context.fill(x, y, x + 18, y + 18, 0xFF8B8B8B);
        context.fill(x, y, x + 17, y + 1, 0xFF373737);
        context.fill(x, y, x + 1, y + 17, 0xFF373737);
        context.fill(x + 1, y + 17, x + 18, y + 18, 0xFFFFFFFF);
        context.fill(x + 17, y + 1, x + 18, y + 18, 0xFFFFFFFF);
    }
}
