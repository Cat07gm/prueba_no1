package pruebano1.modid.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pruebano1.modid.entity.ValiiUwuEntity;
import pruebano1.modid.network.ValiiUwuActionPayload;
import pruebano1.modid.network.ValiiUwuOpenMenuPayload;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Interfaz gráfica y superposición en cliente. */
public class ValiiUwuInteractionScreen extends Screen {

    private record MenuButtonSpec(Text label, int action) {
    }

    private static final int PANEL_WIDTH = 176;
    private static final int BUTTON_WIDTH = 156;
    private static final int BUTTON_HEIGHT = 18;
    private static final int ROW_GAP = 22;

    private static final int COLOR_BG = 0xCC0D1117;
    private static final int COLOR_HEADER = 0xDD241422;
    private static final int COLOR_BORDER = 0xFFF7B7CD;

    private final ValiiUwuOpenMenuPayload data;

    private int panelX;
    private int panelY;
    private int panelHeight;

    public ValiiUwuInteractionScreen(ValiiUwuOpenMenuPayload data) {
        super(Text.literal("Valii Uwu"));
        this.data = data;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // Sección auxiliar
    }

    @Override
    protected void init() {
        List<MenuButtonSpec> actionButtons = new ArrayList<>();
        actionButtons.add(new MenuButtonSpec(
                Text.literal("Platicar").formatted(Formatting.GOLD),
                ValiiUwuActionPayload.ACTION_TALK
        ));
        if (!this.data.followingViewer()) {
            actionButtons.add(new MenuButtonSpec(
                    Text.literal("Sígueme").formatted(Formatting.AQUA),
                    ValiiUwuActionPayload.ACTION_FOLLOW
            ));
        }
        if (this.data.mode() != ValiiUwuEntity.MODE_WANDER) {
            actionButtons.add(new MenuButtonSpec(
                    Text.literal("Pasear por el área").formatted(Formatting.GREEN),
                    ValiiUwuActionPayload.ACTION_WANDER
            ));
        }
        if (this.data.followingViewer() || this.data.mode() != ValiiUwuEntity.MODE_STAY) {
            actionButtons.add(new MenuButtonSpec(
                    Text.literal("Esperar aquí").formatted(Formatting.YELLOW),
                    ValiiUwuActionPayload.ACTION_STAY
            ));
        }
        actionButtons.add(new MenuButtonSpec(
                Text.literal("Volver al Lobby").formatted(Formatting.LIGHT_PURPLE),
                ValiiUwuActionPayload.ACTION_RETURN_LOBBY
        ));

        int lv = Math.max(1, this.data.allyLevel());
        if (lv < 5) {
            actionButtons.add(new MenuButtonSpec(
                    Text.literal("Subir Nivel (" + (4 * lv) + " Coins)").formatted(Formatting.GREEN),
                    ValiiUwuActionPayload.ACTION_UPGRADE_LEVEL
            ));
        }

        int buttonCount = actionButtons.size() + 1;
        int headerH = 34;
        this.panelHeight = headerH + 8 + buttonCount * ROW_GAP + 6;
        this.panelX = Math.max(12, this.width - PANEL_WIDTH - 16);
        this.panelY = Math.max(12, (this.height - this.panelHeight) / 2);

        int bx = this.panelX + (PANEL_WIDTH - BUTTON_WIDTH) / 2;
        int by = this.panelY + headerH + 8;

        for (MenuButtonSpec spec : actionButtons) {
            addDrawableChild(ButtonWidget.builder(spec.label(), b -> {
                sendAction(spec.action());
                this.close();
            }).dimensions(bx, by, BUTTON_WIDTH, BUTTON_HEIGHT).build());
            by += ROW_GAP;
        }

        addDrawableChild(ButtonWidget.builder(
                Text.literal("× Cerrar").formatted(Formatting.GRAY),
                b -> this.close()
        ).dimensions(bx, by, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    private void sendAction(int action) {
        ClientPlayNetworking.send(new ValiiUwuActionPayload(this.data.entityId(), action));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int x0 = this.panelX;
        int y0 = this.panelY;
        int x1 = x0 + PANEL_WIDTH;
        int y1 = y0 + this.panelHeight;

        context.fill(x0, y0, x1, y1, COLOR_BG);
        context.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 34, COLOR_HEADER);
        context.drawBorder(x0, y0, PANEL_WIDTH, this.panelHeight, COLOR_BORDER);
        context.fill(x0 + 1, y0 + 34, x1 - 1, y0 + 35, 0x66F7B7CD);

        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("Valii Uwu · Nv." + Math.max(1, this.data.allyLevel()) + "/5").formatted(Formatting.WHITE),
                x0 + PANEL_WIDTH / 2,
                y0 + 7,
                0xFFFFE6F0
        );

        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal(resolveStatusText() + " · ♥ " + formatHearts()).formatted(Formatting.GRAY),
                x0 + PANEL_WIDTH / 2,
                y0 + 20,
                0xFFCCCCCC
        );

        super.render(context, mouseX, mouseY, delta);
    }

    private String formatHearts() {
        float cur = Math.max(0.0F, this.data.health()) / 2.0F;
        float max = Math.max(1.0F, this.data.maxHealth()) / 2.0F;
        return String.format(Locale.ROOT, "%.1f/%.0f", cur, max).replace(".0/", "/");
    }

    private String resolveStatusText() {
        String rescueTag;
        if (this.data.allyLevel() < 2) {
            rescueTag = "Resc:Nv2";
        } else if (this.data.rescueCooldownSeconds() > 0L) {
            rescueTag = ((this.data.rescueCooldownSeconds() + 59L) / 60L) + "m";
        } else {
            rescueTag = "Rescate✔";
        }
        if (this.data.followingViewer()) {
            return "Siguiendo · " + rescueTag;
        }
        if (this.data.mode() == ValiiUwuEntity.MODE_FOLLOW && !this.data.followedPlayerName().isEmpty()) {
            return this.data.followedPlayerName() + " · " + rescueTag;
        }
        if (this.data.mode() == ValiiUwuEntity.MODE_WANDER) {
            return "Paseando · " + rescueTag;
        }
        return "Esperando · " + rescueTag;
    }
}
