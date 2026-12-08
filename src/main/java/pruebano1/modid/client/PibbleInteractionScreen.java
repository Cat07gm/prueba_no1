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
import pruebano1.modid.world.AllyProgressionManager;

import java.util.ArrayList;
import java.util.List;

/** Interfaz lateral izquierda para interactuar con Pibble. */
public class PibbleInteractionScreen extends Screen {

    private record ButtonSpec(Text label, int action, boolean active) {
    }

    private static final int PANEL_WIDTH = 198;
    private static final int BUTTON_WIDTH = 178;
    private static final int BUTTON_HEIGHT = 18;
    private static final int ROW_GAP = 21;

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
    public void tick() {
        super.tick();
        if (PibbleDialogueOverlay.isDialogueBoxActive()) {
            this.close();
        }
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // Sin fondo oscuro para ver al NPC enfrente
    }

    @Override
    protected void init() {
        List<PibbleDialogues.DialogueOption> options = PibbleDialogues.getOptions();
        List<ButtonSpec> mainButtons = new ArrayList<>();
        if (!this.showingDialogues) {
            mainButtons.add(new ButtonSpec(
                    Text.literal("💬 Plática actual").formatted(Formatting.GOLD),
                    PibbleActionPayload.ACTION_TALK_CURRENT,
                    true
            ));
            mainButtons.add(new ButtonSpec(
                    Text.literal("📜 Elegir conversación ▸").formatted(Formatting.AQUA),
                    -1,
                    true
            ));

            int lv = Math.max(1, this.data.allyLevel());
            if (lv < 2) {
                mainButtons.add(new ButtonSpec(
                        Text.literal("🔒 Recoger Loot (Nv. 2)").formatted(Formatting.DARK_GRAY),
                        PibbleActionPayload.ACTION_RECOVER_LOOT,
                        false
                ));
            } else if (this.data.rescueCooldownSeconds() > 0L) {
                long min = (this.data.rescueCooldownSeconds() + 59L) / 60L;
                mainButtons.add(new ButtonSpec(
                        Text.literal("⏳ Rescate (" + min + "m)").formatted(Formatting.GRAY),
                        PibbleActionPayload.ACTION_RECOVER_LOOT,
                        false
                ));
            } else {
                mainButtons.add(new ButtonSpec(
                        Text.literal("🎒 Recoger Loot Perdido").formatted(Formatting.LIGHT_PURPLE),
                        PibbleActionPayload.ACTION_RECOVER_LOOT,
                        true
                ));
            }

            if (this.data.aidCooldownSeconds() > 0L) {
                mainButtons.add(new ButtonSpec(
                        Text.literal("⏳ Kit de Guía (" + formatAidCd(this.data.aidCooldownSeconds()) + ")").formatted(Formatting.GRAY),
                        PibbleActionPayload.ACTION_GUIDE_KIT,
                        false
                ));
            } else {
                mainButtons.add(new ButtonSpec(
                        Text.literal("🔍 Kit de Guía").formatted(Formatting.LIGHT_PURPLE),
                        PibbleActionPayload.ACTION_GUIDE_KIT,
                        true
                ));
            }

            if (!this.data.followingViewer()) {
                mainButtons.add(new ButtonSpec(
                        Text.literal("Sígueme").formatted(Formatting.AQUA),
                        PibbleActionPayload.ACTION_FOLLOW,
                        true
                ));
            }
            if (this.data.mode() != PibbleEntity.MODE_WANDER) {
                mainButtons.add(new ButtonSpec(
                        Text.literal("Pasear por el área").formatted(Formatting.GREEN),
                        PibbleActionPayload.ACTION_WANDER,
                        true
                ));
            }
            if (this.data.followingViewer() || this.data.mode() != PibbleEntity.MODE_STAY) {
                mainButtons.add(new ButtonSpec(
                        Text.literal("Esperar aquí").formatted(Formatting.YELLOW),
                        PibbleActionPayload.ACTION_STAY,
                        true
                ));
            }
            mainButtons.add(new ButtonSpec(
                    Text.literal("Volver al Lobby").formatted(Formatting.LIGHT_PURPLE),
                    PibbleActionPayload.ACTION_RETURN_LOBBY,
                    true
            ));

            int maxLv = AllyProgressionManager.getMaxLevel("pibble");
            if (lv >= maxLv) {
                mainButtons.add(new ButtonSpec(
                        Text.literal("Nivel Máx. (Nv. " + maxLv + ")").formatted(Formatting.GOLD),
                        PibbleActionPayload.ACTION_UPGRADE_LEVEL,
                        false
                ));
            } else {
                int coins = AllyProgressionManager.getUpgradeCostCoins("pibble", lv);
                int diamonds = AllyProgressionManager.getUpgradeCostDiamonds("pibble", lv);
                String label = "Subir Nv." + (lv + 1) + " (" + coins + " TC / " + diamonds + " Diam.)";
                mainButtons.add(new ButtonSpec(
                        Text.literal(label).formatted(Formatting.GREEN),
                        PibbleActionPayload.ACTION_UPGRADE_LEVEL,
                        true
                ));
            }
        }

        int buttonCount = this.showingDialogues ? (options.size() + 1) : (mainButtons.size() + 1);
        int headerH = 34;
        this.panelHeight = headerH + 8 + buttonCount * ROW_GAP + 6;
        this.panelX = 16;
        this.panelY = Math.max(8, (this.height - this.panelHeight) / 2);

        int bx = this.panelX + (PANEL_WIDTH - BUTTON_WIDTH) / 2;
        int by = this.panelY + headerH + 8;

        if (this.showingDialogues) {
            for (PibbleDialogues.DialogueOption opt : options) {
                addDrawableChild(ButtonWidget.builder(Text.literal(opt.buttonLabel()).formatted(Formatting.AQUA), b -> {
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

        for (ButtonSpec spec : mainButtons) {
            ButtonWidget btn = ButtonWidget.builder(spec.label(), b -> {
                if (spec.action() == -1) {
                    this.showingDialogues = true;
                    this.clearAndInit();
                    return;
                }
                sendAction(spec.action(), "");
                this.close();
            }).dimensions(bx, by, BUTTON_WIDTH, BUTTON_HEIGHT).build();
            btn.active = spec.active();
            addDrawableChild(btn);
            by += ROW_GAP;
        }

        addDrawableChild(ButtonWidget.builder(
                Text.literal("× Cerrar").formatted(Formatting.GRAY),
                b -> this.close()
        ).dimensions(bx, by, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    private void sendAction(int action, String dialogueId) {
        ClientPlayNetworking.send(new PibbleActionPayload(this.data.entityId(), action, dialogueId));
    }

    private static String formatAidCd(long sec) {
        return sec >= 60L ? ((sec + 59L) / 60L) + "m" : (sec + "s");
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

        int maxLv = AllyProgressionManager.getMaxLevel("pibble");
        int shownLv = Math.min(maxLv, Math.max(1, this.data.allyLevel()));
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("Pibble · Nv." + shownLv + "/" + maxLv).formatted(Formatting.WHITE),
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
            rescueTag = "Loot: Nv.2";
        } else if (this.data.rescueCooldownSeconds() > 0L) {
            long min = (this.data.rescueCooldownSeconds() + 59L) / 60L;
            rescueTag = "Loot: " + min + "m";
        } else {
            rescueTag = "Loot Listo";
        }
        if (this.data.followingViewer()) {
            return "Siguiéndote · " + rescueTag;
        }
        if (this.data.mode() == PibbleEntity.MODE_FOLLOW && !this.data.followedPlayerName().isEmpty()) {
            return this.data.followedPlayerName() + " · " + rescueTag;
        }
        if (this.data.mode() == PibbleEntity.MODE_WANDER) {
            return "Paseando · " + rescueTag;
        }
        if (this.data.mode() == PibbleEntity.MODE_STAY) {
            return "Esperando · " + rescueTag;
        }
        return "Lobby · " + rescueTag;
    }
}
