package pruebano1.modid.client.encyclopedia;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1Client;
import pruebano1.modid.client.ClientDailyMissionState;
import pruebano1.modid.network.DailyMissionJokeCompletePayload;
import pruebano1.modid.world.DailyMissionCatalog;
import pruebano1.modid.world.DailyMissionCatalog.DailyMissionDef;

import java.util.List;

/** Interfaz gráfica y superposición en cliente. */
public class DailyMissionScreen extends Screen {

    @Nullable
    private final Screen parent;

    private final ItemStack maskStack = new ItemStack(ModItem.LON_TERRY_MASK);

    private int winX, winY, winW, winH;
    private final int topBarH = 30;
    private final int bottomBarH = 20;
    private int leftX, leftY, leftW, leftH;
    private int spineX;
    private int rightX, rightY, rightW, rightH;
    private int closeBtnX, closeBtnY, closeBtnW, closeBtnH;
    private int tabDailyX, tabDailyY, tabDailyW, tabDailyH;
    private int tabFiveX, tabFiveY, tabFiveW, tabFiveH;
    private boolean viewingFiveDay = false;
    private int rewardScroll = 0;
    private int rewardMaxScroll = 0;
    private float animTimeSec = 0.0F;
    private int jokeBtnX, jokeBtnY, jokeBtnW, jokeBtnH;
    private boolean jokeBtnVisible = false;

    @Nullable
    private ItemStack hoveredRewardStack = null;

    public DailyMissionScreen(@Nullable Screen parent) {
        super(Text.translatable("gui.prueba_no1.daily_mission.title"));
        this.parent = parent;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        computeLayout();
    }

    private void computeLayout() {
        int marginX = width >= 660 ? 20 : 8;
        int marginY = height >= 380 ? 16 : 8;
        this.winW = Math.min(width - marginX * 2, 760);
        this.winH = Math.min(height - marginY * 2, 420);
        this.winX = (width - winW) / 2;
        this.winY = (height - winH) / 2;

        this.closeBtnW = parent != null ? 72 : 64;
        this.closeBtnH = 18;
        this.closeBtnX = winX + winW - closeBtnW - 12;
        this.closeBtnY = winY + (topBarH - closeBtnH) / 2 + 2;

        int bodyY = winY + topBarH + 2;
        int bodyH = winH - topBarH - bottomBarH - 6;
        int innerW = winW - 24;

        this.leftW = (innerW - 8) / 2;
        this.leftX = winX + 10;
        this.leftY = bodyY;
        this.leftH = bodyH;

        this.spineX = leftX + leftW + 4;
        this.rightX = spineX + 4;
        this.rightY = bodyY;
        this.rightW = winX + winW - 10 - rightX;
        this.rightH = bodyH;

        int px = leftX + 12;
        int pw = leftW - 24;
        int halfW = (pw - 6) / 2;
        this.tabDailyX = px;
        this.tabDailyY = leftY + 26;
        this.tabDailyW = halfW;
        this.tabDailyH = 18;

        this.tabFiveX = px + halfW + 6;
        this.tabFiveY = leftY + 26;
        this.tabFiveW = pw - halfW - 6;
        this.tabFiveH = 18;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.animTimeSec += delta / 20.0F;
        this.hoveredRewardStack = null;

        this.renderBackground(context, mouseX, mouseY, delta);
        EncyclopediaTheme.drawBookOuterFrame(context, winX, winY, winW, winH);
        renderTopBar(context, mouseX, mouseY);

        EncyclopediaTheme.drawParchmentPage(context, leftX, leftY, leftW, leftH);
        EncyclopediaTheme.drawBookSpine(context, spineX, leftY, leftH);
        EncyclopediaTheme.drawParchmentPage(context, rightX, rightY, rightW, rightH);

        renderLeftMissionPage(context, mouseX, mouseY);
        renderRightRewardPage(context, mouseX, mouseY);
        renderBottomBar(context);

        if (hoveredRewardStack != null && !hoveredRewardStack.isEmpty()) {
            context.drawItemTooltip(this.textRenderer, hoveredRewardStack, mouseX, mouseY);
        }
    }

    private void renderTopBar(DrawContext context, int mouseX, int mouseY) {
        EncyclopediaTheme.drawScaledItem(context, this.maskStack, winX + 22, winY + 17.0F, 1.05F);
        context.drawText(this.textRenderer, Text.translatable("gui.prueba_no1.daily_mission.title"),
                winX + 36, winY + 11, EncyclopediaTheme.GOLD_BRIGHT, false);

        boolean hoverClose = isOver(mouseX, mouseY, closeBtnX, closeBtnY, closeBtnW, closeBtnH);
        EncyclopediaTheme.drawMinecraftButton(context, closeBtnX, closeBtnY, closeBtnW, closeBtnH, hoverClose, EncyclopediaTheme.ButtonStyle.WOOD);
        String closeLabel = parent != null ? "× Volver" : "× Cerrar";
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, closeLabel,
                closeBtnX + closeBtnW / 2.0F, closeBtnY + 5.0F, 0.90F,
                hoverClose ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY, false
        );
    }

    private void renderLeftMissionPage(DrawContext context, int mouseX, int mouseY) {
        this.jokeBtnVisible = false;
        int px = leftX + 12;
        int py = leftY + 10;
        int pw = leftW - 24;

        context.drawText(this.textRenderer, Text.translatable("gui.prueba_no1.daily_mission.left_header"),
                px, py, EncyclopediaTheme.INK_TITLE, false);
        context.fill(px, py + 11, px + pw, py + 12, EncyclopediaTheme.PARCHMENT_RULE);

        // Selector de pestaña dual: Misión Diaria | Cada 5 Días
        boolean hoverD = isOver(mouseX, mouseY, tabDailyX, tabDailyY, tabDailyW, tabDailyH);
        boolean hoverF = isOver(mouseX, mouseY, tabFiveX, tabFiveY, tabFiveW, tabFiveH);
        boolean darkDailyTab = ClientDailyMissionState.isDailyReadyToClaim() || !viewingFiveDay;
        EncyclopediaTheme.drawMinecraftButton(
                context, tabDailyX, tabDailyY, tabDailyW, tabDailyH,
                hoverD || !viewingFiveDay,
                ClientDailyMissionState.isDailyReadyToClaim()
                        ? EncyclopediaTheme.ButtonStyle.EMERALD
                        : (!viewingFiveDay ? EncyclopediaTheme.ButtonStyle.WOOD : EncyclopediaTheme.ButtonStyle.PARCHMENT)
        );
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer,
                (ClientDailyMissionState.isDailyReadyToClaim() ? "★ " : "") + "Misión Diaria",
                tabDailyX + tabDailyW / 2.0F, tabDailyY + 5.0F, 0.78F,
                !viewingFiveDay ? EncyclopediaTheme.GOLD_BRIGHT : (darkDailyTab ? EncyclopediaTheme.CREAM_PRIMARY : EncyclopediaTheme.INK_TITLE), false
        );

        boolean darkFiveTab = ClientDailyMissionState.isFiveDayReadyToClaim() || viewingFiveDay;
        EncyclopediaTheme.drawMinecraftButton(
                context, tabFiveX, tabFiveY, tabFiveW, tabFiveH,
                hoverF || viewingFiveDay,
                ClientDailyMissionState.isFiveDayReadyToClaim()
                        ? EncyclopediaTheme.ButtonStyle.EMERALD
                        : (viewingFiveDay ? EncyclopediaTheme.ButtonStyle.WOOD : EncyclopediaTheme.ButtonStyle.PARCHMENT)
        );
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer,
                (ClientDailyMissionState.isFiveDayReadyToClaim() ? "★ " : "") + "Cada 5 Días",
                tabFiveX + tabFiveW / 2.0F, tabFiveY + 5.0F, 0.78F,
                viewingFiveDay ? EncyclopediaTheme.GOLD_BRIGHT : (darkFiveTab ? EncyclopediaTheme.CREAM_PRIMARY : EncyclopediaTheme.INK_TITLE), false
        );

        boolean active = viewingFiveDay ? ClientDailyMissionState.isFiveDayActive() : ClientDailyMissionState.isActive();
        int cycleId = viewingFiveDay ? ClientDailyMissionState.getFiveDayCycleId() : ClientDailyMissionState.getCycleId();
        String label = viewingFiveDay ? ClientDailyMissionState.getFiveDayLabel() : ClientDailyMissionState.getDateLabel();
        String missionId = viewingFiveDay ? ClientDailyMissionState.getFiveDayMissionId() : ClientDailyMissionState.getMissionId();
        int prog = viewingFiveDay ? ClientDailyMissionState.getFiveDayProgress() : ClientDailyMissionState.getProgress();
        int tgt = viewingFiveDay ? ClientDailyMissionState.getFiveDayTarget() : ClientDailyMissionState.getTarget();
        boolean completed = viewingFiveDay ? ClientDailyMissionState.isFiveDayCompleted() : ClientDailyMissionState.isCompleted();
        boolean claimed = viewingFiveDay ? ClientDailyMissionState.isFiveDayClaimed() : ClientDailyMissionState.isClaimed();
        boolean ready = active && completed && !claimed;

        int badgeY = tabDailyY + tabDailyH + 6;
        String cycleBadge = active
                ? ("Ciclo #" + cycleId + (label.isEmpty() ? "" : " · " + label))
                : "Sin ciclo activo aún";
        context.fill(px, badgeY, px + pw, badgeY + 16, 0xFFDEC9A4);
        context.drawBorder(px, badgeY, pw, 16, EncyclopediaTheme.PARCHMENT_BORDER);
        context.drawText(this.textRenderer, cycleBadge, px + 6, badgeY + 4, EncyclopediaTheme.INK_BODY, false);
        String tierTag = viewingFiveDay ? "Cada 5 Días" : "Diaria";
        int tagW = this.textRenderer.getWidth(tierTag);
        context.drawText(this.textRenderer, tierTag, px + pw - tagW - 6, badgeY + 4, EncyclopediaTheme.INK_MUTED, false);

        int curY = badgeY + 22;

        if (!active) {
            EncyclopediaTheme.drawDarkShowcaseAlcove(context, px, curY, pw, 62, EncyclopediaTheme.GOLD_DARK);
            EncyclopediaTheme.drawScaledItem(context, this.maskStack, px + pw / 2.0F, curY + 31.0F, 2.05F, true);
            curY += 72;

            context.drawText(this.textRenderer, Text.translatable("gui.prueba_no1.daily_mission.inactive_title"),
                    px, curY, EncyclopediaTheme.INK_SCARLET, false);
            curY += 14;
            drawWrappedParchmentText(context, Text.translatable("gui.prueba_no1.daily_mission.lobby_hint"),
                    px, curY, pw, EncyclopediaTheme.INK_MUTED);
            return;
        }

        DailyMissionDef def = DailyMissionCatalog.byId(missionId);
        boolean isJoke = def != null && def.isJoke() && !claimed;
        ItemStack iconStack = def != null ? def.createIconStack() : this.maskStack;
        Text missionTitle = def != null ? Text.translatable(def.titleKey()) : Text.literal(missionId);
        Text missionDesc = def != null
                ? Text.translatable(def.descKey(), tgt)
                : Text.literal("Progreso: " + prog + " / " + tgt);

        EncyclopediaTheme.drawDarkShowcaseAlcove(context, px, curY, pw, 52,
                completed ? EncyclopediaTheme.EMERALD_MAIN : EncyclopediaTheme.SCARLET_MAIN);
        EncyclopediaTheme.drawScaledItem(context, iconStack, px + 26, curY + 26.0F, 1.85F);

        int tx = px + 50;
        int tw = pw - 56;
        context.drawText(this.textRenderer, missionTitle, tx, curY + 9, EncyclopediaTheme.GOLD_BRIGHT, false);
        List<OrderedText> descLines = this.textRenderer.wrapLines(missionDesc, Math.max(60, tw));
        int dly = curY + 22;
        for (int i = 0; i < Math.min(2, descLines.size()); i++) {
            context.drawText(this.textRenderer, descLines.get(i), tx, dly, EncyclopediaTheme.CREAM_PRIMARY, false);
            dly += 10;
        }
        curY += 60;

        float ratio = MathHelper.clamp(prog / (float) Math.max(1, tgt), 0.0F, 1.0F);
        int pct = Math.round(ratio * 100.0F);
        context.drawText(this.textRenderer, "Progreso: " + prog + " / " + tgt + " (" + pct + "%)",
                px, curY, EncyclopediaTheme.INK_TITLE, false);
        curY += 12;

        int barH = 13;
        context.fill(px, curY, px + pw, curY + barH, EncyclopediaTheme.WOOD_OUTER_BORDER);
        context.fill(px + 1, curY + 1, px + pw - 1, curY + barH - 1, 0xFF281910);
        int fillW = Math.round((pw - 4) * ratio);
        if (fillW > 0) {
            int barTop = completed ? EncyclopediaTheme.EMERALD_BRIGHT : EncyclopediaTheme.GOLD_BRIGHT;
            int barBot = completed ? EncyclopediaTheme.EMERALD_DARK : EncyclopediaTheme.GOLD_DEEP;
            context.fillGradient(px + 2, curY + 2, px + 2 + fillW, curY + barH - 2, barTop, barBot);
        }
        curY += barH + 10;

        int cardH = Math.max(52, leftY + leftH - 12 - curY);
        int cardBg = claimed ? 0xFFD9EBCD : (ready ? 0xFFF5E6C4 : EncyclopediaTheme.PARCHMENT_CARD);
        int cardBorder = claimed ? EncyclopediaTheme.EMERALD_DARK : (ready ? EncyclopediaTheme.EMERALD_MAIN : EncyclopediaTheme.PARCHMENT_BORDER);
        context.fill(px, curY, px + pw, curY + cardH, cardBg);
        context.drawBorder(px, curY, pw, cardH, cardBorder);

        if (isJoke) {
            Text statusHead = Text.translatable("gui.prueba_no1.daily_mission.joke_status");
            context.drawText(this.textRenderer, statusHead, px + 8, curY + 7, EncyclopediaTheme.INK_SCARLET, false);
            Text detailText = Text.translatable("gui.prueba_no1.daily_mission.joke_hint");
            int afterDetailY = drawWrappedParchmentText(context, detailText, px + 8, curY + 20, pw - 16, EncyclopediaTheme.INK_BODY);

            this.jokeBtnW = Math.min(pw - 16, 176);
            this.jokeBtnH = 22;
            this.jokeBtnX = px + (pw - this.jokeBtnW) / 2;
            this.jokeBtnY = Math.max(afterDetailY + 4, curY + cardH - this.jokeBtnH - 8);
            this.jokeBtnVisible = true;
            boolean hoverJoke = isOver(mouseX, mouseY, this.jokeBtnX, this.jokeBtnY, this.jokeBtnW, this.jokeBtnH);
            EncyclopediaTheme.drawMinecraftButton(
                    context, this.jokeBtnX, this.jokeBtnY, this.jokeBtnW, this.jokeBtnH,
                    hoverJoke, EncyclopediaTheme.ButtonStyle.EMERALD
            );
            EncyclopediaTheme.drawCenteredScaledText(
                    context, this.textRenderer,
                    Text.translatable("gui.prueba_no1.daily_mission.joke_button").getString(),
                    this.jokeBtnX + this.jokeBtnW / 2.0F, this.jokeBtnY + 7.0F, 0.88F,
                    hoverJoke ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY, false
            );
        } else {
            Text statusHead = claimed
                    ? Text.translatable("gui.prueba_no1.daily_mission.status_claimed")
                    : (ready
                            ? Text.translatable("gui.prueba_no1.daily_mission.status_ready")
                            : Text.translatable("gui.prueba_no1.daily_mission.status_active"));
            int headColor = claimed || ready ? 0xFF125A26 : EncyclopediaTheme.INK_SCARLET;
            context.drawText(this.textRenderer, statusHead, px + 8, curY + 7, headColor, false);

            Text detailText = claimed
                    ? Text.translatable("gui.prueba_no1.daily_mission.claimed_hint")
                    : (ready
                            ? Text.translatable("gui.prueba_no1.daily_mission.ready_hint")
                            : Text.translatable("gui.prueba_no1.daily_mission.lobby_hint"));
            drawWrappedParchmentText(context, detailText, px + 8, curY + 20, pw - 16, EncyclopediaTheme.INK_BODY);
        }
    }

    private void renderRightRewardPage(DrawContext context, int mouseX, int mouseY) {
        int px = rightX + 12;
        int py = rightY + 10;
        int pw = rightW - 24;

        context.drawText(this.textRenderer, Text.translatable("gui.prueba_no1.daily_mission.right_header"),
                px, py, EncyclopediaTheme.INK_TITLE, false);
        context.fill(px, py + 11, px + pw, py + 12, EncyclopediaTheme.PARCHMENT_RULE);

        int curY = py + 18;
        boolean active = viewingFiveDay ? ClientDailyMissionState.isFiveDayActive() : ClientDailyMissionState.isActive();
        boolean claimed = active && (viewingFiveDay ? ClientDailyMissionState.isFiveDayClaimed() : ClientDailyMissionState.isClaimed());

        if (!claimed) {
            EncyclopediaTheme.drawDarkShowcaseAlcove(context, px, curY, pw, 72, EncyclopediaTheme.GOLD_DARK);
            float floatY = MathHelper.sin(this.animTimeSec * 2.4F) * 2.5F;
            EncyclopediaTheme.drawScaledItem(context, this.maskStack, px + pw / 2.0F, curY + 34.0F + floatY, 2.1F, true);
            EncyclopediaTheme.drawCenteredScaledText(context, this.textRenderer, "???",
                    px + pw / 2.0F, curY + 52.0F, 1.15F, EncyclopediaTheme.GOLD_BRIGHT, false);
            curY += 80;

            int slotSize = 26;
            int totalSlotsW = 3 * slotSize + 2 * 10;
            int sx0 = px + (pw - totalSlotsW) / 2;
            for (int i = 0; i < 3; i++) {
                int sx = sx0 + i * (slotSize + 10);
                EncyclopediaTheme.drawMinecraftSlot(context, sx, curY, slotSize, false, false, EncyclopediaTheme.GOLD_DEEP);
                EncyclopediaTheme.drawCenteredScaledText(context, this.textRenderer, "?",
                        sx + slotSize / 2.0F, curY + 8.0F, 1.15F, EncyclopediaTheme.INK_TITLE, false);
            }
            curY += slotSize + 12;

            context.drawText(this.textRenderer, Text.translatable("gui.prueba_no1.daily_mission.secret_title"),
                    px, curY, EncyclopediaTheme.INK_SCARLET, false);
            curY += 13;
            curY = drawWrappedParchmentText(context, Text.translatable("gui.prueba_no1.daily_mission.secret_desc"),
                    px, curY, pw, EncyclopediaTheme.INK_BODY);
            curY += 6;
            drawWrappedParchmentText(context, Text.translatable("gui.prueba_no1.daily_mission.secret_rare_hint"),
                    px, curY, pw, EncyclopediaTheme.INK_MUTED);
            return;
        }

        List<ItemStack> sourceRewards = viewingFiveDay
                ? ClientDailyMissionState.getFiveDayRevealedRewards()
                : ClientDailyMissionState.getRevealedRewards();
        List<ItemStack> rewards = sourceRewards.stream()
                .filter(s -> s != null && !s.isEmpty())
                .toList();
        context.fill(px, curY, px + pw, curY + 18, 0xFF1B4527);
        context.drawBorder(px, curY, pw, 18, EncyclopediaTheme.EMERALD_MAIN);
        EncyclopediaTheme.drawCenteredScaledText(context, this.textRenderer,
                Text.translatable("gui.prueba_no1.daily_mission.revealed_banner").getString(),
                px + pw / 2.0F, curY + 5.0F, 0.92F, EncyclopediaTheme.GOLD_BRIGHT, false);
        curY += 24;

        int listTop = curY;
        int listBottom = rightY + rightH - 10;
        int viewH = Math.max(30, listBottom - listTop);
        int rowH = (rewards.size() * 34 <= viewH) ? 30 : 24;
        int gap = (rowH == 30) ? 4 : 3;
        int totalH = rewards.isEmpty() ? 0 : (rewards.size() * (rowH + gap) - gap);
        this.rewardMaxScroll = Math.max(0, totalH - viewH);
        this.rewardScroll = MathHelper.clamp(this.rewardScroll, 0, this.rewardMaxScroll);

        int listW = this.rewardMaxScroll > 0 ? pw - 7 : pw;
        int slotSize = rowH - 6;
        float itemScale = rowH == 30 ? 1.0F : 0.85F;

        context.enableScissor(px - 1, listTop, px + pw + 6, listBottom);
        for (int idx = 0; idx < rewards.size(); idx++) {
            ItemStack stack = rewards.get(idx);
            int ry = listTop + idx * (rowH + gap) - this.rewardScroll;
            if (ry + rowH < listTop || ry > listBottom) {
                continue;
            }
            boolean hoveredRow = mouseY >= listTop && mouseY < listBottom
                    && isOver(mouseX, mouseY, px, ry, listW, rowH);
            EncyclopediaTheme.drawParchmentCard(context, px, ry, listW, rowH, hoveredRow, false);

            int sx = px + 4;
            int sy = ry + 3;
            EncyclopediaTheme.drawMinecraftSlot(context, sx, sy, slotSize, hoveredRow, false, EncyclopediaTheme.GOLD_MAIN);
            EncyclopediaTheme.drawScaledItem(context, stack, sx + slotSize / 2.0F, sy + slotSize / 2.0F, itemScale);
            if (hoveredRow) {
                this.hoveredRewardStack = stack;
            }

            int textX = sx + slotSize + 6;
            int nameY = rowH == 30 ? ry + 5 : ry + 3;
            int qtyY = rowH == 30 ? ry + 17 : ry + 13;
            String itemName = stack.getName().getString();
            context.drawText(this.textRenderer, itemName, textX, nameY, EncyclopediaTheme.INK_TITLE, false);
            String qtyLabel = "Cantidad: x" + stack.getCount();
            context.drawText(this.textRenderer, qtyLabel, textX, qtyY, EncyclopediaTheme.INK_MUTED, false);
        }
        context.disableScissor();
        EncyclopediaTheme.drawParchmentScrollbar(context, px + listW + 2, listTop, viewH,
                this.rewardScroll, this.rewardMaxScroll, viewH);
    }

    private void renderBottomBar(DrawContext context) {
        int barY = winY + winH - bottomBarH + 1;
        context.drawText(this.textRenderer,
                Text.literal("[H] / [ESC] Cerrar   ·   Reclama ambas misiones en la Torre ADN del Lobby"),
                winX + 14, barY + 4, EncyclopediaTheme.CREAM_SECONDARY, false);
    }

    private int drawWrappedParchmentText(DrawContext context, Text text, int x, int y, int width, int color) {
        int curY = y;
        for (OrderedText line : this.textRenderer.wrapLines(text, Math.max(40, width))) {
            context.drawText(this.textRenderer, line, x, curY, color, false);
            curY += 11;
        }
        return curY;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (this.jokeBtnVisible && isOver(mouseX, mouseY, this.jokeBtnX, this.jokeBtnY, this.jokeBtnW, this.jokeBtnH)) {
                if (this.client != null) {
                    this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F));
                }
                ClientPlayNetworking.send(new DailyMissionJokeCompletePayload(this.viewingFiveDay));
                return true;
            }
            if (isOver(mouseX, mouseY, closeBtnX, closeBtnY, closeBtnW, closeBtnH)) {
                if (this.client != null) {
                    this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.0F));
                }
                this.close();
                return true;
            }
            if (isOver(mouseX, mouseY, tabDailyX, tabDailyY, tabDailyW, tabDailyH)) {
                this.viewingFiveDay = false;
                this.rewardScroll = 0;
                if (this.client != null) {
                    this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.1F));
                }
                return true;
            }
            if (isOver(mouseX, mouseY, tabFiveX, tabFiveY, tabFiveW, tabFiveH)) {
                this.viewingFiveDay = true;
                this.rewardScroll = 0;
                if (this.client != null) {
                    this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.1F));
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (this.rewardMaxScroll > 0 && mouseX >= rightX && mouseX < rightX + rightW) {
            int step = (int) Math.round(-verticalAmount * 18.0);
            this.rewardScroll = MathHelper.clamp(this.rewardScroll + step, 0, this.rewardMaxScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (Prueba_no1Client.getDailyMissionsKey() != null
                && Prueba_no1Client.getDailyMissionsKey().matchesKey(keyCode, scanCode)) {
            this.close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }

    private static boolean isOver(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
