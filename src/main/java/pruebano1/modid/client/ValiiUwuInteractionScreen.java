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
import pruebano1.modid.world.AllyProgressionManager;
import pruebano1.modid.world.NpcDialogueScripts;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Interfaz lateral izquierda para interactuar con Valii Uwu. */
public class ValiiUwuInteractionScreen extends Screen {

    private record MenuButtonSpec(Text label, int action, boolean active) {
    }

    private static final int PANEL_WIDTH = 198;
    private static final int BUTTON_WIDTH = 178;
    private static final int BUTTON_HEIGHT = 18;
    private static final int ROW_GAP = 21;

    private static final int COLOR_BG = 0xCC0D1117;
    private static final int COLOR_HEADER = 0xDD241422;
    private static final int COLOR_BORDER = 0xFFF7B7CD;

    private final ValiiUwuOpenMenuPayload data;
    private boolean showingTopics = false;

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
        List<NpcDialogueScripts.TopicOption> topics = NpcDialogueScripts.getTopicsForNpc("valii_uwu");
        List<MenuButtonSpec> actionButtons = new ArrayList<>();
        if (!this.showingTopics) {
            actionButtons.add(new MenuButtonSpec(
                    Text.literal("💬 Plática actual").formatted(Formatting.GOLD),
                    ValiiUwuActionPayload.ACTION_TALK,
                    true
            ));
            actionButtons.add(new MenuButtonSpec(
                    Text.literal("📜 Elegir conversación ▸").formatted(Formatting.AQUA),
                    -1,
                    true
            ));

            int lv = Math.max(1, this.data.allyLevel());
            if (lv < 2) {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("🔒 Recoger Loot (Nv. 2)").formatted(Formatting.DARK_GRAY),
                        ValiiUwuActionPayload.ACTION_RECOVER_LOOT,
                        false
                ));
            } else if (this.data.rescueCooldownSeconds() > 0L) {
                long min = (this.data.rescueCooldownSeconds() + 59L) / 60L;
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("⏳ Rescate (" + min + "m)").formatted(Formatting.GRAY),
                        ValiiUwuActionPayload.ACTION_RECOVER_LOOT,
                        false
                ));
            } else {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("🎒 Recoger Loot Perdido").formatted(Formatting.LIGHT_PURPLE),
                        ValiiUwuActionPayload.ACTION_RECOVER_LOOT,
                        true
                ));
            }

            if (this.data.aidCooldownSeconds() > 0L) {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("⏳ Bendición UwU (" + formatAidCd(this.data.aidCooldownSeconds()) + ")").formatted(Formatting.GRAY),
                        ValiiUwuActionPayload.ACTION_FAIRY_BLESSING,
                        false
                ));
            } else {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("✨ Bendición UwU").formatted(Formatting.LIGHT_PURPLE),
                        ValiiUwuActionPayload.ACTION_FAIRY_BLESSING,
                        true
                ));
            }

            if (!this.data.followingViewer()) {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("Sígueme").formatted(Formatting.AQUA),
                        ValiiUwuActionPayload.ACTION_FOLLOW,
                        true
                ));
            }
            if (this.data.mode() != ValiiUwuEntity.MODE_WANDER) {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("Pasear por el área").formatted(Formatting.GREEN),
                        ValiiUwuActionPayload.ACTION_WANDER,
                        true
                ));
            }
            if (this.data.followingViewer() || this.data.mode() != ValiiUwuEntity.MODE_STAY) {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("Esperar aquí").formatted(Formatting.YELLOW),
                        ValiiUwuActionPayload.ACTION_STAY,
                        true
                ));
            }
            actionButtons.add(new MenuButtonSpec(
                    Text.literal("Volver al Lobby").formatted(Formatting.LIGHT_PURPLE),
                    ValiiUwuActionPayload.ACTION_RETURN_LOBBY,
                    true
            ));

            int maxLv = AllyProgressionManager.getMaxLevel("valii_uwu");
            if (lv >= maxLv) {
                actionButtons.add(new MenuButtonSpec(
                        Text.literal("Nivel Máx. (Nv. " + maxLv + ")").formatted(Formatting.GOLD),
                        ValiiUwuActionPayload.ACTION_UPGRADE_LEVEL,
                        false
                ));
            } else {
                int coins = AllyProgressionManager.getUpgradeCostCoins("valii_uwu", lv);
                int diamonds = AllyProgressionManager.getUpgradeCostDiamonds("valii_uwu", lv);
                String label = "Subir Nv." + (lv + 1) + " (" + coins + " TC / " + diamonds + " Diam.)";
                actionButtons.add(new MenuButtonSpec(
                        Text.literal(label).formatted(Formatting.GREEN),
                        ValiiUwuActionPayload.ACTION_UPGRADE_LEVEL,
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
                    sendAction(ValiiUwuActionPayload.ACTION_START_TOPIC, topic.id());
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

    private void sendAction(int action, String topicId) {
        ClientPlayNetworking.send(new ValiiUwuActionPayload(this.data.entityId(), action, topicId));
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
        context.fill(x0 + 1, y0 + 34, x1 - 1, y0 + 35, 0x66F7B7CD);

        int maxLv = AllyProgressionManager.getMaxLevel("valii_uwu");
        int shownLv = Math.min(maxLv, Math.max(1, this.data.allyLevel()));
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("Valii Uwu · Nv." + shownLv + "/" + maxLv).formatted(Formatting.WHITE),
                x0 + PANEL_WIDTH / 2,
                y0 + 7,
                0xFFFFE6F0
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
        String rescueTag;
        if (this.data.allyLevel() < 2) {
            rescueTag = "Loot: Nv2";
        } else if (this.data.rescueCooldownSeconds() > 0L) {
            rescueTag = ((this.data.rescueCooldownSeconds() + 59L) / 60L) + "m";
        } else {
            rescueTag = "Loot✔";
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
