package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;
import pruebano1.modid.world.CasinoPrankManager;

/**
 * Muestra el aviso limpio "Anexado" en la parte superior del HUD mientras el jugador
 * se encuentra inmovilizado por el objeto Anexador.
 */
public final class PrankHudOverlay {

    private PrankHudOverlay() {
    }

    public static void render(DrawContext context, float tickDelta) {
        int ticks = CasinoPrankManager.getClientAnexadoTicks();
        if (ticks <= 0) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null) {
            return;
        }
        TextRenderer tr = client.textRenderer;
        int w = context.getScaledWindowWidth();
        int boxW = 216;
        int boxH = 34;
        int bx = (w - boxW) / 2;
        int by = 14;

        context.fill(bx, by, bx + boxW, by + boxH, 0xD8140B06);
        context.fill(bx + 1, by + 1, bx + boxW - 1, by + boxH - 1, 0xCC2A150D);
        context.drawBorder(bx, by, boxW, boxH, EncyclopediaTheme.GOLD_MAIN);

        String title = "Anexado";
        context.drawTextWithShadow(tr, title, bx + (boxW - tr.getWidth(title)) / 2, by + 5, EncyclopediaTheme.GOLD_BRIGHT);

        String anexador = CasinoPrankManager.getClientAnexadorName();
        String sub = String.format(java.util.Locale.ROOT, "Retenido por %s · %.1fs",
                anexador.isEmpty() ? "Patrulla" : anexador, ticks / 20.0F);
        context.drawTextWithShadow(tr, sub, bx + (boxW - tr.getWidth(sub)) / 2, by + 18, EncyclopediaTheme.CREAM_SECONDARY);
    }
}
