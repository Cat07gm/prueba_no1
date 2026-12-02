package pruebano1.modid.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pruebano1.modid.entity.ValiiUwuEntity;
import pruebano1.modid.network.CompanionActionPayload;
import pruebano1.modid.network.CompanionMenuPayload;
import pruebano1.modid.world.NpcDialogueScripts;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Interfaz lateral izquierda para interactuar con compañeros (Charlie Kirk y AMLO). */
public class CompanionInteractionScreen extends Screen {

    private record MenuButtonSpec(Text label, int action, boolean active) {
    }

    private static final int PANEL_WIDTH = 198;
    private static final int BUTTON_WIDTH = 178;
    private static final int BUTTON_HEIGHT = 18;
    private static final int ROW_GAP = 21;

    private static final int COLOR_BG = 0xCC0D1117;
    private static final int COLOR_HEADER = 0xDD1A1420;

    private final CompanionMenuPayload data;
    private boolean showingTopics = false;

    private int panelX;
    private int panelY;
    private int panelHeight;

    public CompanionInteractionScreen(CompanionMenuPayload data) {
        super(Text.literal(data.displayName()));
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
    }

    @Override
    protected void init() {
        List<NpcDialogueScripts.TopicOption> topics = NpcDialogueScripts.getTopicsForNpc(this.data.npcKey());
        List<MenuButtonSpec> actionButtons = new ArrayList<>();
        if (!this.showingTopics) {
            actionButtons.add(new MenuButtonSpec(
                    Text.literal("💬 Plática actual").formatted(Formatting.GOLD),
                    CompanionActionPayload.ACTION_TALK,
                    true
            ));
            if (!topics.isEmpty()) {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("📜 Elegir conversación ▸").formatted(Formatting.AQUA),
                        -1,
                        true
                ));
            }

            String aidBase = "amlo_ally".equals(this.data.npcKey()) ? "🍫 Beca del Bienestar" : "🎯 Parque Táctico";
            if (this.data.aidCooldownSeconds() > 0L) {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("⏳ " + stripIcon(aidBase) + " (" + formatAidCd(this.data.aidCooldownSeconds()) + ")")
                                .formatted(Formatting.GRAY),
                        CompanionActionPayload.ACTION_SPECIAL_AID,
                        false
                ));
            } else {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal(aidBase).formatted(Formatting.LIGHT_PURPLE),
                        CompanionActionPayload.ACTION_SPECIAL_AID,
                        true
                ));
            }

            if (!this.data.followingViewer()) {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("Sígueme").formatted(Formatting.AQUA),
                        CompanionActionPayload.ACTION_FOLLOW,
                        true
                ));
            }
            if (this.data.mode() != ValiiUwuEntity.MODE_WANDER) {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("Pasear por el área").formatted(Formatting.GREEN),
                        CompanionActionPayload.ACTION_WANDER,
                        true
                ));
            }
            if (this.data.followingViewer() || this.data.mode() != ValiiUwuEntity.MODE_STAY) {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("Esperar aquí").formatted(Formatting.YELLOW),
                        CompanionActionPayload.ACTION_STAY,
                        true
                ));
            }
            actionButtons.add(new MenuButtonSpec(
                    Text.literal("Volver al Lobby").formatted(Formatting.LIGHT_PURPLE),
                    CompanionActionPayload.ACTION_RETURN_LOBBY,
                    true
            ));

            int lv = Math.max(1, this.data.allyLevel());
            if (lv >= 5) {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("Nivel Máx. (Nv. 5)").formatted(Formatting.GOLD),
                        CompanionActionPayload.ACTION_UPGRADE_LEVEL,
                        false
                ));
            } else {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("Subir Nivel (" + (4 * lv) + " Coins)").formatted(Formatting.GREEN),
                        CompanionActionPayload.ACTION_UPGRADE_LEVEL,
                        true
                ));
            }
        }

        int buttonCount = this.showingTopics ? (topics.size() + 1) : (actionButtons.size() + 1);
        int headerH = 34;
        this.panelHeight = headerH + 8 + buttonCount * ROW_GAP + 6;
        this.panelX = 16;
        this.panelY = Math.max(8, (this.height - this.panelHeight) / 2);

        int bx = this.panelX + (PANEL_WIDTH - BUTTON_WIDTH) / 2;
        int by = this.panelY + headerH + 8;

        if (this.showingTopics) {
            for (NpcDialogueScripts.TopicOption topic : topics) {
                addDrawableChild(ButtonWidget.builder(Text.literal("💬 " + topic.label()).formatted(Formatting.AQUA), b -> {
                    ClientPlayNetworking.send(new CompanionActionPayload(
                            this.data.entityId(), CompanionActionPayload.ACTION_START_TOPIC, topic.id()
                    ));
                    this.close();
                }).dimensions(bx, by, BUTTON_WIDTH, BUTTON_HEIGHT).build());
                by += ROW_GAP;
            }
            addDrawableChild(ButtonWidget.builder(
                    Text.literal("↩ Volver").formatted(Formatting.GRAY),
                    b -> {
                        this.showingTopics = false;
                        this.clearAndInit();
                    }
            ).dimensions(bx, by, BUTTON_WIDTH, BUTTON_HEIGHT).build());
            return;
        }

        for (MenuButtonSpec spec : actionButtons) {
            ButtonWidget btn = ButtonWidget.builder(spec.label(), b -> {
                if (spec.action() == -1) {
                    this.showingTopics = true;
                    this.clearAndInit();
                    return;
                }
                ClientPlayNetworking.send(new CompanionActionPayload(this.data.entityId(), spec.action(), ""));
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

    private static String formatAidCd(long sec) {
        return sec >= 60L ? ((sec + 59L) / 60L) + "m" : (sec + "s");
    }

    private static String stripIcon(String s) {
        int sp = s.indexOf(' ');
        return (sp > 0 && sp + 1 < s.length()) ? s.substring(sp + 1) : s;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int x0 = this.panelX;
        int y0 = this.panelY;
        int x1 = x0 + PANEL_WIDTH;
        int y1 = y0 + this.panelHeight;
        int borderArgb = 0xFF000000 | (this.data.accentColorRgb() & 0xFFFFFF);

        context.fill(x0, y0, x1, y1, COLOR_BG);
        context.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 34, COLOR_HEADER);
        context.drawBorder(x0, y0, PANEL_WIDTH, this.panelHeight, borderArgb);
        context.fill(x0 + 1, y0 + 34, x1 - 1, y0 + 35, 0x66FFFFFF);

        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal(this.data.displayName() + " · Nv." + Math.max(1, this.data.allyLevel()) + "/5").formatted(Formatting.WHITE),
                x0 + PANEL_WIDTH / 2,
                y0 + 7,
                0xFFFFF5DF
        );

        String subtitle = this.showingTopics ? "Elige una conversación" : (resolveStatusText() + " · ♥ " + formatHearts());
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal(subtitle).formatted(Formatting.GRAY),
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
        if (this.data.followingViewer()) {
            return "Siguiéndote";
        }
        if (this.data.mode() == ValiiUwuEntity.MODE_FOLLOW && !this.data.followedPlayerName().isEmpty()) {
            return "Siguiendo a " + this.data.followedPlayerName();
        }
        if (this.data.mode() == ValiiUwuEntity.MODE_WANDER) {
            return "Paseando";
        }
        return "Esperando";
    }
}
