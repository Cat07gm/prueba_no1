package pruebano1.modid.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import pruebano1.modid.block.RuletaTodoONadaBlockEntity;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme.ButtonStyle;
import pruebano1.modid.network.RuletaActionPayload;
import pruebano1.modid.network.RuletaOpenPayload;

import java.util.ArrayList;
import java.util.List;

/**
 * Interfaz de la Ruleta de Todo o Nada en el Casino Draftea:
 * permite alternar entre Doble o Nada individual y Bote PvP entre Los MoMos.
 */
public class RuletaTodoONadaScreen extends Screen {

    private static final int[] BET_VALUES = {1, 2, 4, 8, 16};
    private static final ItemStack[] CURRENCY_STACKS = new ItemStack[3];

    private static ItemStack getCurrencyStack(int index) {
        int idx = Math.floorMod(index, CURRENCY_STACKS.length);
        if (CURRENCY_STACKS[idx] == null) {
            CURRENCY_STACKS[idx] = new ItemStack(RuletaTodoONadaBlockEntity.getCurrencyItem(idx));
        }
        return CURRENCY_STACKS[idx];
    }

    private record HitButton(int x, int y, int w, int h, Runnable action) {
        boolean hit(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private RuletaOpenPayload state;
    private final List<HitButton> buttons = new ArrayList<>();

    private int guiX;
    private int guiY;
    private int guiW;
    private int guiH;

    public RuletaTodoONadaScreen(RuletaOpenPayload initialState) {
        super(Text.literal("Ruleta de Todo o Nada"));
        this.state = initialState;
    }

    public boolean matchesPos(BlockPos pos) {
        return this.state != null && this.state.pos().equals(pos);
    }

    public void applyPayload(RuletaOpenPayload payload) {
        this.state = payload;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fillGradient(0, 0, this.width, this.height, 0xCC120A06, 0xE60B0604);
    }

    @Override
    protected void init() {
        this.guiW = Math.min(390, this.width - 24);
        this.guiH = Math.min(266, this.height - 20);
        this.guiX = (this.width - this.guiW) / 2;
        this.guiY = (this.height - this.guiH) / 2;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.buttons.clear();
        super.render(context, mouseX, mouseY, delta);

        EncyclopediaTheme.drawBookOuterFrame(context, guiX, guiY, guiW, guiH);
        int innerX = guiX + 10;
        int innerY = guiY + 10;
        int innerW = guiW - 20;
        int innerH = guiH - 20;
        EncyclopediaTheme.drawParchmentPage(context, innerX, innerY, innerW, innerH);

        // Encabezado oscuro del casino
        int hdrH = 26;
        EncyclopediaTheme.drawDarkShowcaseAlcove(context, innerX + 6, innerY + 6, innerW - 12, hdrH, EncyclopediaTheme.GOLD_MAIN);
        String title = "RULETA DE TODO O NADA";
        context.drawTextWithShadow(textRenderer, title, innerX + 16, innerY + 15, EncyclopediaTheme.GOLD_BRIGHT);

        // Botón Cerrar
        int closeX = innerX + innerW - 58;
        int closeY = innerY + 10;
        drawActionButton(context, closeX, closeY, 44, 18, "Cerrar", ButtonStyle.WOOD, mouseX, mouseY, this::close);

        // Pestañas de modo
        boolean canSwitchConfig = !state.spinning() && !state.soloActive() && state.pvpEntries().isEmpty();
        int tabY = innerY + 38;
        int tabW = (innerW - 20) / 2;
        drawActionButton(
                context, innerX + 8, tabY, tabW, 20,
                "Doble o Nada",
                state.mode() == RuletaTodoONadaBlockEntity.MODE_SOLO ? ButtonStyle.SCARLET_GOLD : ButtonStyle.WOOD,
                mouseX, mouseY,
                () -> sendAction(RuletaActionPayload.ACTION_SET_MODE, RuletaTodoONadaBlockEntity.MODE_SOLO)
        );
        drawActionButton(
                context, innerX + 12 + tabW, tabY, tabW, 20,
                "Bote entre MoMos",
                state.mode() == RuletaTodoONadaBlockEntity.MODE_PVP ? ButtonStyle.SCARLET_GOLD : ButtonStyle.WOOD,
                mouseX, mouseY,
                () -> sendAction(RuletaActionPayload.ACTION_SET_MODE, RuletaTodoONadaBlockEntity.MODE_PVP)
        );

        // Selector de moneda y monto
        int cfgY = tabY + 26;
        EncyclopediaTheme.drawParchmentCard(context, innerX + 8, cfgY, innerW - 16, 54, false, false);
        Item currencyItem = RuletaTodoONadaBlockEntity.getCurrencyItem(state.currencyIndex());
        int playerOwned = countOwned(currencyItem);
        context.drawText(
                textRenderer,
                "Moneda · Tienes: " + playerOwned + (canSwitchConfig ? "" : " (mesa en jugada)"),
                innerX + 16, cfgY + 6, EncyclopediaTheme.INK_TITLE, false
        );

        int curX = innerX + 16;
        for (int i = 0; i < 3; i++) {
            boolean selected = state.currencyIndex() == i;
            int slotX = curX + i * 26;
            int slotY = cfgY + 20;
            boolean hov = mouseX >= slotX && mouseX <= slotX + 20 && mouseY >= slotY && mouseY <= slotY + 20;
            EncyclopediaTheme.drawMinecraftSlot(context, slotX, slotY, 20, hov, selected, EncyclopediaTheme.GOLD_MAIN);
            context.drawItem(getCurrencyStack(i), slotX + 2, slotY + 2);
            final int ci = i;
            if (canSwitchConfig) {
                buttons.add(new HitButton(slotX, slotY, 20, 20, () -> sendAction(RuletaActionPayload.ACTION_SET_CURRENCY, ci)));
            }
        }

        context.drawText(textRenderer, "Apuesta base:", innerX + 114, cfgY + 6, EncyclopediaTheme.INK_BODY, false);
        int betX = innerX + 114;
        for (int i = 0; i < BET_VALUES.length; i++) {
            int val = BET_VALUES[i];
            boolean sel = state.betAmount() == val;
            int bx = betX + i * 32;
            int by = cfgY + 21;
            drawActionButton(
                    context, bx, by, 28, 18,
                    String.valueOf(val),
                    sel ? ButtonStyle.EMERALD : (canSwitchConfig ? ButtonStyle.WOOD : ButtonStyle.PARCHMENT),
                    mouseX, mouseY,
                    canSwitchConfig ? () -> sendAction(RuletaActionPayload.ACTION_SET_BET, idxOf(val)) : () -> {}
            );
        }

        // Cuerpo principal según modo
        int bodyY = cfgY + 60;
        int bodyH = innerY + innerH - bodyY - 26;
        EncyclopediaTheme.drawDarkShowcaseAlcove(context, innerX + 8, bodyY, innerW - 16, bodyH, EncyclopediaTheme.GOLD_DEEP);

        if (state.mode() == RuletaTodoONadaBlockEntity.MODE_SOLO) {
            renderSoloBody(context, innerX + 16, bodyY + 8, innerW - 32, bodyH - 16, mouseX, mouseY);
        } else {
            renderPvpBody(context, innerX + 16, bodyY + 8, innerW - 32, bodyH - 16, mouseX, mouseY);
        }

        // Barra inferior de resultado
        String msg = state.lastResultText();
        int msgW = textRenderer.getWidth(msg);
        if (msgW > innerW - 24) {
            msg = textRenderer.trimToWidth(msg, innerW - 24);
        }
        context.drawText(textRenderer, msg, innerX + 12, innerY + innerH - 17, EncyclopediaTheme.INK_SCARLET, false);
    }

    private void renderSoloBody(DrawContext context, int x, int y, int w, int h, int mouseX, int mouseY) {
        String label = RuletaTodoONadaBlockEntity.getCurrencyLabel(state.currencyIndex());
        if (state.spinning()) {
            String spinMsg = String.format(java.util.Locale.ROOT, "La ruleta gira... %.1fs", state.spinTicksLeft() / 20.0F);
            context.drawTextWithShadow(textRenderer, spinMsg, x + (w - textRenderer.getWidth(spinMsg)) / 2, y + 18, EncyclopediaTheme.GOLD_BRIGHT);
            String sub = "Suerte al 50% · Todo o Nada";
            context.drawTextWithShadow(textRenderer, sub, x + (w - textRenderer.getWidth(sub)) / 2, y + 34, EncyclopediaTheme.CREAM_SECONDARY);
            return;
        }

        if (state.soloActive()) {
            int mult = 1 << Math.min(10, state.soloStreak());
            String line1 = "Racha activa de " + state.soloOwnerName() + " · Multiplicador x" + mult;
            String line2 = "Pozo acumulado: " + state.soloPot() + " " + label;
            context.drawTextWithShadow(textRenderer, line1, x + 4, y + 6, EncyclopediaTheme.CREAM_PRIMARY);
            context.drawTextWithShadow(textRenderer, line2, x + 4, y + 20, EncyclopediaTheme.EMERALD_BRIGHT);

            int btnW = (w - 12) / 2;
            int btnY = y + h - 26;
            boolean canDouble = state.soloPot() * 2 <= 512;
            drawActionButton(
                    context, x, btnY, btnW, 22,
                    canDouble ? ("Doblar por " + (state.soloPot() * 2)) : "Límite alcanzado",
                    canDouble ? ButtonStyle.SCARLET_GOLD : ButtonStyle.WOOD,
                    mouseX, mouseY,
                    () -> sendAction(RuletaActionPayload.ACTION_SOLO_BET_OR_DOUBLE, 0)
            );
            drawActionButton(
                    context, x + btnW + 12, btnY, btnW, 22,
                    "Cobrar " + state.soloPot(),
                    ButtonStyle.EMERALD,
                    mouseX, mouseY,
                    () -> sendAction(RuletaActionPayload.ACTION_SOLO_CASH_OUT, 0)
            );
        } else {
            String l1 = "Apuesta " + state.betAmount() + " " + label + " al 50% de probabilidad";
            String l2 = "Si ganas se duplica el pozo y puedes seguir doblando o cobrar";
            context.drawTextWithShadow(textRenderer, l1, x + 4, y + 8, EncyclopediaTheme.CREAM_PRIMARY);
            context.drawTextWithShadow(textRenderer, l2, x + 4, y + 22, EncyclopediaTheme.CREAM_MUTED);

            int btnW = Math.min(200, w - 20);
            int btnX = x + (w - btnW) / 2;
            int btnY = y + h - 28;
            drawActionButton(
                    context, btnX, btnY, btnW, 22,
                    "Apostar " + state.betAmount() + " " + label,
                    ButtonStyle.SCARLET_GOLD,
                    mouseX, mouseY,
                    () -> sendAction(RuletaActionPayload.ACTION_SOLO_BET_OR_DOUBLE, 0)
            );
        }
    }

    private void renderPvpBody(DrawContext context, int x, int y, int w, int h, int mouseX, int mouseY) {
        int totalPot = 0;
        for (RuletaOpenPayload.PotEntry e : state.pvpEntries()) {
            totalPot += e.amount();
        }
        String label = RuletaTodoONadaBlockEntity.getCurrencyLabel(state.currencyIndex());
        String header = "Bote actual: " + totalPot + " " + label + " · " + state.pvpEntries().size() + "/8 MoMos";
        context.drawTextWithShadow(textRenderer, header, x + 4, y + 4, EncyclopediaTheme.GOLD_BRIGHT);

        int ly = y + 18;
        if (state.pvpEntries().isEmpty()) {
            context.drawTextWithShadow(textRenderer, "Nadie ha entrado al bote todavía", x + 4, ly + 6, EncyclopediaTheme.CREAM_MUTED);
        } else {
            for (int i = 0; i < Math.min(4, state.pvpEntries().size()); i++) {
                RuletaOpenPayload.PotEntry e = state.pvpEntries().get(i);
                String row = "- " + e.playerName() + " (" + e.amount() + ")";
                context.drawTextWithShadow(textRenderer, row, x + 6 + (i / 2) * (w / 2), ly + (i % 2) * 12, EncyclopediaTheme.CREAM_PRIMARY);
            }
        }

        if (state.spinning()) {
            String spin = String.format(java.util.Locale.ROOT, "Girando por el bote... %.1fs", state.spinTicksLeft() / 20.0F);
            context.drawTextWithShadow(textRenderer, spin, x + (w - textRenderer.getWidth(spin)) / 2, y + h - 22, EncyclopediaTheme.EMERALD_BRIGHT);
            return;
        }

        int btnW = (w - 12) / 2;
        int btnY = y + h - 26;
        drawActionButton(
                context, x, btnY, btnW, 22,
                "Entrar (" + state.betAmount() + ")",
                ButtonStyle.EMERALD,
                mouseX, mouseY,
                () -> sendAction(RuletaActionPayload.ACTION_PVP_JOIN, 0)
        );

        String secondLabel = state.pvpEntries().size() == 1 ? "Retirar entrada" : "Girar Ruleta PvP";
        drawActionButton(
                context, x + btnW + 12, btnY, btnW, 22,
                secondLabel,
                state.pvpEntries().size() >= 2 ? ButtonStyle.SCARLET_GOLD : ButtonStyle.WOOD,
                mouseX, mouseY,
                () -> sendAction(RuletaActionPayload.ACTION_PVP_SPIN_OR_WITHDRAW, 0)
        );
    }

    private void drawActionButton(DrawContext context, int x, int y, int w, int h, String label,
                                  ButtonStyle style, int mouseX, int mouseY, Runnable onClick) {
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        EncyclopediaTheme.drawMinecraftButton(context, x, y, w, h, hovered, style);
        String trimmed = textRenderer.trimToWidth(label, w - 6);
        int tx = x + (w - textRenderer.getWidth(trimmed)) / 2;
        int ty = y + (h - 8) / 2;
        context.drawTextWithShadow(textRenderer, trimmed, tx, ty, EncyclopediaTheme.CREAM_PRIMARY);
        buttons.add(new HitButton(x, y, w, h, onClick));
    }

    private static int idxOf(int val) {
        for (int i = 0; i < BET_VALUES.length; i++) {
            if (BET_VALUES[i] == val) {
                return i;
            }
        }
        return 1;
    }

    private int countOwned(Item item) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null) {
            return 0;
        }
        return client.player.getInventory().count(item);
    }

    private void sendAction(int action, int param) {
        if (this.state != null) {
            ClientPlayNetworking.send(new RuletaActionPayload(this.state.pos(), action, param));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int i = buttons.size() - 1; i >= 0; i--) {
                HitButton b = buttons.get(i);
                if (b.hit(mouseX, mouseY)) {
                    b.action().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
