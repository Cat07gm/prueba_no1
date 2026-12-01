package pruebano1.modid.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pruebano1.modid.entity.PibbleDialogues;
import pruebano1.modid.entity.PibbleEntity;
import pruebano1.modid.network.PibbleActionPayload;
import pruebano1.modid.network.PibbleOpenMenuPayload;

import java.util.List;

/** Interfaz gráfica y superposición en cliente. */
public class PibbleInteractionScreen extends Screen {

    private static final int PANEL_WIDTH = 176;
    private static final int BUTTON_WIDTH = 156;
    private static final int BUTTON_HEIGHT = 18;
    private static final int ROW_GAP = 22;

    private static final int COLOR_BG = 0xCC0D1117;
    private static final int COLOR_HEADER = 0xDD1A1420;
    private static final int COLOR_BORDER = 0xFFF2D7D9;

    private final PibbleOpenMenuPayload data;
    private boolean showingDialogues = false;

    private int panelX;
    private int panelY;
    private int panelHeight;

    public PibbleInteractionScreen(PibbleOpenMenuPayload data) {
        super(Text.literal("Pibble"));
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
        List<PibbleDialogues.DialogueOption> options = PibbleDialogues.getOptions();
        int buttonCount;
        if (this.showingDialogues) {
            buttonCount = options.size() + 1;
        } else {
            boolean showLobbyBtn = this.data.lobbyAvailable() && this.data.mode() != PibbleEntity.MODE_LOBBY_WAIT;
            buttonCount = 4 + (showLobbyBtn ? 1 : 0);
        }

        int headerH = 34;
        this.panelHeight = headerH + 8 + buttonCount * ROW_GAP + 6;
        this.panelX = Math.max(12, this.width - PANEL_WIDTH - 16);
        this.panelY = Math.max(12, (this.height - this.panelHeight) / 2);

        int bx = this.panelX + (PANEL_WIDTH - BUTTON_WIDTH) / 2;
        int by = this.panelY + headerH + 8;

        if (this.showingDialogues) {
            for (PibbleDialogues.DialogueOption opt : options) {
                boolean highlight = PibbleDialogues.ID_INTRO.equals(opt.id()) && !this.data.introCompleted();
                Text label = highlight
                        ? Text.literal(opt.buttonLabel()).formatted(Formatting.GOLD)
                        : Text.literal(opt.buttonLabel());
                addDrawableChild(ButtonWidget.builder(label, b -> {
                    sendAction(PibbleActionPayload.ACTION_START_DIALOGUE, opt.id());
                    this.close();
                }).dimensions(bx, by, BUTTON_WIDTH, BUTTON_HEIGHT).build());
                by += ROW_GAP;
            }
            addDrawableChild(ButtonWidget.builder(
                    Text.literal("↩ Volver").formatted(Formatting.GRAY),
                    b -> {
                        this.showingDialogues = false;
                        this.clearAndInit();
                    }
            ).dimensions(bx, by, BUTTON_WIDTH, BUTTON_HEIGHT).build());
            return;
        }

        Text talkLabel = !this.data.introCompleted()
                ? Text.literal("Hablar (Nuevo)").formatted(Formatting.GOLD)
                : Text.literal("Hablar");
        addDrawableChild(ButtonWidget.builder(talkLabel, b -> {
            this.showingDialogues = true;
            this.clearAndInit();
        }).dimensions(bx, by, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        by += ROW_GAP;

        if (this.data.followingViewer()) {
            addDrawableChild(ButtonWidget.builder(
                    Text.literal("Esperar aquí").formatted(Formatting.YELLOW),
                    b -> {
                        sendAction(PibbleActionPayload.ACTION_STAY, "");
                        this.close();
                    }
            ).dimensions(bx, by, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        } else {
            addDrawableChild(ButtonWidget.builder(
                    Text.literal("Sígueme").formatted(Formatting.AQUA),
                    b -> {
                        sendAction(PibbleActionPayload.ACTION_FOLLOW, "");
                        this.close();
                    }
            ).dimensions(bx, by, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        }
        by += ROW_GAP;

        if (this.data.lobbyAvailable() && this.data.mode() != PibbleEntity.MODE_LOBBY_WAIT) {
            addDrawableChild(ButtonWidget.builder(
                    Text.literal("Volver al Lobby").formatted(Formatting.LIGHT_PURPLE),
                    b -> {
                        sendAction(PibbleActionPayload.ACTION_RETURN_LOBBY, "");
                        this.close();
                    }
            ).dimensions(bx, by, BUTTON_WIDTH, BUTTON_HEIGHT).build());
            by += ROW_GAP;
        }

        int lv = Math.max(1, this.data.allyLevel());
        Text upgradeLabel = lv >= 5
                ? Text.literal("Nivel Máx. (Nv. 5)").formatted(Formatting.GOLD)
                : Text.literal("Subir Nivel (" + (4 * lv) + " Coins)").formatted(Formatting.GREEN);
        ButtonWidget upgradeBtn = ButtonWidget.builder(upgradeLabel, b -> {
            sendAction(PibbleActionPayload.ACTION_UPGRADE_LEVEL, "");
            this.close();
        }).dimensions(bx, by, BUTTON_WIDTH, BUTTON_HEIGHT).build();
        upgradeBtn.active = lv < 5;
        addDrawableChild(upgradeBtn);
        by += ROW_GAP;

        addDrawableChild(ButtonWidget.builder(
                Text.literal("× Cerrar").formatted(Formatting.GRAY),
                b -> this.close()
        ).dimensions(bx, by, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    private void sendAction(int action, String dialogueId) {
        ClientPlayNetworking.send(new PibbleActionPayload(this.data.entityId(), action, dialogueId));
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
        context.fill(x0 + 1, y0 + 34, x1 - 1, y0 + 35, 0x66F2D7D9);

        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("Pibble · Nv." + Math.max(1, this.data.allyLevel()) + "/5").formatted(Formatting.WHITE),
                x0 + PANEL_WIDTH / 2,
                y0 + 7,
                0xFFFFEEF0
        );

        String subtitle = this.showingDialogues ? "Elige una conversación" : resolveStatusText();
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal(subtitle).formatted(Formatting.GRAY),
                x0 + PANEL_WIDTH / 2,
                y0 + 20,
                0xFFCCCCCC
        );

        super.render(context, mouseX, mouseY, delta);
    }

    private String resolveStatusText() {
        String rescueTag;
        if (this.data.allyLevel() < 2) {
            rescueTag = "Rescate: Nv.2";
        } else if (this.data.rescueCooldownSeconds() > 0L) {
            long min = (this.data.rescueCooldownSeconds() + 59L) / 60L;
            rescueTag = "Rescate: " + min + "m";
        } else {
            rescueTag = "Rescate Listo";
        }
        if (this.data.followingViewer()) {
            return "Siguiéndote · " + rescueTag;
        }
        if (this.data.mode() == PibbleEntity.MODE_FOLLOW && !this.data.followedPlayerName().isEmpty()) {
            return this.data.followedPlayerName() + " · " + rescueTag;
        }
        if (this.data.mode() == PibbleEntity.MODE_STAY) {
            return "Esperando · " + rescueTag;
        }
        return "Lobby · " + rescueTag;
    }
}
