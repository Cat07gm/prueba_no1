package pruebano1.modid.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pruebano1.modid.entity.NpcCompanionMotor;
import pruebano1.modid.network.StoryNpcActionPayload;
import pruebano1.modid.network.StoryNpcMenuPayload;
import pruebano1.modid.world.NpcDialogueScripts;

import java.util.ArrayList;
import java.util.List;

/** Interfaz lateral izquierda para interactuar con NPCs de historia y misiones. */
public class StoryNpcInteractionScreen extends Screen {

    private record MenuButtonSpec(Text label, int action, boolean active) {
    }

    private static final int PANEL_WIDTH = 198;
    private static final int BUTTON_WIDTH = 178;
    private static final int BUTTON_HEIGHT = 18;
    private static final int ROW_GAP = 21;

    private static final int COLOR_BG = 0xCC0D1117;
    private static final int COLOR_HEADER = 0xDD241422;

    private final StoryNpcMenuPayload payload;
    private boolean selectingTopic = false;
    private int panelX;
    private int panelY;
    private int panelHeight;

    public StoryNpcInteractionScreen(StoryNpcMenuPayload payload) {
        super(Text.literal(payload.displayName()));
        this.payload = payload;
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
        List<NpcDialogueScripts.TopicOption> topics = NpcDialogueScripts.getTopicsForNpc(this.payload.npcKey());
        List<MenuButtonSpec> actionButtons = new ArrayList<>();
        if (!this.selectingTopic) {
            actionButtons.add(new MenuButtonSpec(
                    Text.literal("💬 Plática actual").formatted(Formatting.GOLD),
                    StoryNpcActionPayload.ACTION_TALK_CURRENT,
                    true
            ));
            if (!topics.isEmpty()) {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("📜 Elegir conversación ▸").formatted(Formatting.AQUA),
                        -1,
                        true
                ));
            }
            if (this.payload.showQuestButton()) {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal(this.payload.questButtonLabel())
                                .formatted(this.payload.questCompleted() ? Formatting.GREEN : Formatting.GOLD),
                        StoryNpcActionPayload.ACTION_QUEST,
                        true
                ));
            }
            if (this.payload.aidButtonLabel() != null && !this.payload.aidButtonLabel().isBlank()) {
                long rem = this.payload.aidCooldownSeconds();
                if (rem > 0L) {
                    actionButtons.add(new MenuButtonSpec(
                            Text.literal("⏳ " + stripIcon(this.payload.aidButtonLabel()) + " (" + formatCooldown(rem) + ")")
                                    .formatted(Formatting.GRAY),
                            StoryNpcActionPayload.ACTION_AID,
                            false
                    ));
                } else {
                    actionButtons.add(new MenuButtonSpec(
                            Text.literal(this.payload.aidButtonLabel()).formatted(Formatting.LIGHT_PURPLE),
                            StoryNpcActionPayload.ACTION_AID,
                            true
                    ));
                }
            }

            if (!this.payload.followingViewer()) {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("Sígueme").formatted(Formatting.AQUA),
                        StoryNpcActionPayload.ACTION_FOLLOW,
                        true
                ));
            }
            if (this.payload.mode() != NpcCompanionMotor.MODE_WANDER) {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("Pasear por el área").formatted(Formatting.GREEN),
                        StoryNpcActionPayload.ACTION_WANDER,
                        true
                ));
            }
            if (this.payload.followingViewer() || this.payload.mode() != NpcCompanionMotor.MODE_STAY) {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("Esperar aquí").formatted(Formatting.YELLOW),
                        StoryNpcActionPayload.ACTION_STAY,
                        true
                ));
            }
            if (this.payload.canReturnLobby()) {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("Volver al Lobby").formatted(Formatting.LIGHT_PURPLE),
                        StoryNpcActionPayload.ACTION_RETURN_LOBBY,
                        true
                ));
            } else {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("🔒 Volver al Lobby (Draftea)").formatted(Formatting.DARK_GRAY),
                        StoryNpcActionPayload.ACTION_RETURN_LOBBY,
                        false
                ));
            }
        }

        int buttonCount = this.selectingTopic ? (topics.size() + 1) : (actionButtons.size() + 1);
        int headerH = 34;
        this.panelHeight = headerH + 8 + buttonCount * ROW_GAP + 6;
        this.panelX = 16;
        this.panelY = Math.max(8, (this.height - this.panelHeight) / 2);

        int bx = this.panelX + (PANEL_WIDTH - BUTTON_WIDTH) / 2;
        int by = this.panelY + headerH + 8;

        if (this.selectingTopic) {
            for (NpcDialogueScripts.TopicOption topic : topics) {
                addDrawableChild(ButtonWidget.builder(
                        Text.literal("💬 " + topic.label()).formatted(Formatting.AQUA),
                        btn -> {
                            sendAction(StoryNpcActionPayload.ACTION_START_TOPIC, topic.id());
                            this.close();
                        }
                ).dimensions(bx, by, BUTTON_WIDTH, BUTTON_HEIGHT).build());
                by += ROW_GAP;
            }
            addDrawableChild(ButtonWidget.builder(
                    Text.literal("↩ Volver").formatted(Formatting.GRAY),
                    btn -> {
                        this.selectingTopic = false;
                        this.clearAndInit();
                    }
            ).dimensions(bx, by, BUTTON_WIDTH, BUTTON_HEIGHT).build());
            return;
        }

        for (MenuButtonSpec spec : actionButtons) {
            ButtonWidget btn = ButtonWidget.builder(spec.label(), b -> {
                if (spec.action() == -1) {
                    this.selectingTopic = true;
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
                btn -> this.close()
        ).dimensions(bx, by, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    private void sendAction(int action, String topicId) {
        ClientPlayNetworking.send(new StoryNpcActionPayload(
                this.payload.entityId(),
                action,
                this.payload.npcKey(),
                topicId
        ));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int x0 = this.panelX;
        int y0 = this.panelY;
        int x1 = x0 + PANEL_WIDTH;
        int y1 = y0 + this.panelHeight;

        context.fill(x0, y0, x1, y1, COLOR_BG);
        context.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 34, COLOR_HEADER);
        context.drawBorder(x0, y0, PANEL_WIDTH, this.panelHeight, this.payload.borderColorArgb());
        context.fill(x0 + 1, y0 + 34, x1 - 1, y0 + 35, 0x66FFFFFF);

        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal(this.payload.displayName()).formatted(Formatting.WHITE),
                x0 + PANEL_WIDTH / 2,
                y0 + 7,
                0xFFFFF5DF
        );

        String subtitle = this.selectingTopic ? "Elige una conversación" : resolveStatusSubtitle();
        if (this.textRenderer.getWidth(subtitle) > PANEL_WIDTH - 14) {
            subtitle = this.textRenderer.trimToWidth(subtitle, PANEL_WIDTH - 18) + "...";
        }
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal(subtitle).formatted(Formatting.GRAY),
                x0 + PANEL_WIDTH / 2,
                y0 + 20,
                0xFFCCCCCC
        );

        super.render(context, mouseX, mouseY, delta);
    }

    private String resolveStatusSubtitle() {
        String state;
        if (this.payload.followingViewer()) {
            state = "Siguiéndote";
        } else if (this.payload.mode() == NpcCompanionMotor.MODE_FOLLOW
                && this.payload.followedPlayerName() != null
                && !this.payload.followedPlayerName().isEmpty()) {
            state = this.payload.followedPlayerName();
        } else if (this.payload.mode() == NpcCompanionMotor.MODE_WANDER) {
            state = "Paseando";
        } else if (this.payload.mode() == NpcCompanionMotor.MODE_STAY) {
            state = "Esperando";
        } else if (this.payload.mode() == NpcCompanionMotor.MODE_LOBBY) {
            state = "Lobby";
        } else {
            state = "En su zona";
        }
        String extra = this.payload.subtitle() == null ? "" : this.payload.subtitle();
        return extra.isEmpty() ? state : (state + " · " + extra);
    }

    private static String stripIcon(String s) {
        int sp = s.indexOf(' ');
        return (sp > 0 && sp + 1 < s.length()) ? s.substring(sp + 1) : s;
    }

    private static String formatCooldown(long sec) {
        if (sec >= 60L) {
            return ((sec + 59L) / 60L) + "m";
        }
        return sec + "s";
    }
}
