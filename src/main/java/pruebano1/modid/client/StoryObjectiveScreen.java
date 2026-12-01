package pruebano1.modid.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1Client;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;
import pruebano1.modid.item.Top1SpecialItemHelper;
import pruebano1.modid.world.StoryProgressionState.StoryStep;

import java.util.List;

/** Interfaz gráfica y superposición en cliente. */
public class StoryObjectiveScreen extends Screen {

    private int winX, winY, winW, winH;
    private final int topBarH = 30;
    private final int bottomBarH = 20;
    private int leftX, leftY, leftW, leftH;
    private int spineX;
    private int rightX, rightY, rightW, rightH;
    private int closeBtnX, closeBtnY, closeBtnW, closeBtnH;

    @Nullable
    private ItemStack hoveredSpecialStack = null;

    public StoryObjectiveScreen() {
        super(Text.translatable("gui.prueba_no1.story_objectives.title"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        int marginX = width >= 660 ? 20 : 8;
        int marginY = height >= 380 ? 16 : 8;
        this.winW = Math.min(width - marginX * 2, 740);
        this.winH = Math.min(height - marginY * 2, 410);
        this.winX = (width - winW) / 2;
        this.winY = (height - winH) / 2;

        this.closeBtnW = 64;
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
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.hoveredSpecialStack = null;

        this.renderBackground(context, mouseX, mouseY, delta);
        EncyclopediaTheme.drawBookOuterFrame(context, winX, winY, winW, winH);
        renderTopBar(context, mouseX, mouseY);

        EncyclopediaTheme.drawParchmentPage(context, leftX, leftY, leftW, leftH);
        EncyclopediaTheme.drawBookSpine(context, spineX, leftY, leftH);
        EncyclopediaTheme.drawParchmentPage(context, rightX, rightY, rightW, rightH);

        renderLeftObjectivePage(context);
        renderRightTop1Page(context, mouseX, mouseY);
        renderBottomBar(context);

        if (this.hoveredSpecialStack != null && !this.hoveredSpecialStack.isEmpty()) {
            context.drawItemTooltip(this.textRenderer, this.hoveredSpecialStack, mouseX, mouseY);
        }
    }

    private void renderTopBar(DrawContext context, int mouseX, int mouseY) {
        ItemStack icon = new ItemStack(
                ClientStoryProgression.isTop1TitleObtained() ? ModItem.TITULO_TOP1_REYNOSA : ModItem.LUPA
        );
        EncyclopediaTheme.drawScaledItem(context, icon, winX + 22, winY + 17.0F, 1.05F);
        context.drawTextWithShadow(
                this.textRenderer,
                Text.translatable("gui.prueba_no1.story_objectives.title"),
                winX + 36,
                winY + 11,
                EncyclopediaTheme.GOLD_BRIGHT
        );

        boolean hoverClose = isOver(mouseX, mouseY, closeBtnX, closeBtnY, closeBtnW, closeBtnH);
        EncyclopediaTheme.drawMinecraftButton(context, closeBtnX, closeBtnY, closeBtnW, closeBtnH, hoverClose, EncyclopediaTheme.ButtonStyle.WOOD);
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, "× Cerrar",
                closeBtnX + closeBtnW / 2.0F, closeBtnY + 5.0F, 0.90F,
                hoverClose ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY, true
        );
    }

    private void renderLeftObjectivePage(DrawContext context) {
        StoryStep step = ClientStoryProgression.getCurrentStep();
        int px = leftX + 12;
        int py = leftY + 12;
        int pw = leftW - 24;

        context.drawText(this.textRenderer, "Objetivo Principal Actual", px, py, EncyclopediaTheme.INK_TITLE, false);
        context.fill(px, py + 11, px + pw, py + 12, EncyclopediaTheme.PARCHMENT_RULE);

        // Cinta con la etapa y número de paso
        int badgeY = py + 17;
        context.fill(px, badgeY, px + pw, badgeY + 16, 0xFFDEC9A4);
        context.drawBorder(px, badgeY, pw, 16, EncyclopediaTheme.PARCHMENT_BORDER);
        context.drawText(this.textRenderer, step.getStageLabel(), px + 6, badgeY + 4, EncyclopediaTheme.INK_SCARLET, false);
        String stepCount = "Paso " + (step.ordinal() + 1) + "/" + StoryStep.values().length;
        int scw = this.textRenderer.getWidth(stepCount);
        context.drawText(this.textRenderer, stepCount, px + pw - scw - 6, badgeY + 4, EncyclopediaTheme.INK_MUTED, false);

        // Alcoba oscura con título del objetivo
        int cardY = badgeY + 24;
        EncyclopediaTheme.drawDarkShowcaseAlcove(context, px, cardY, pw, 54, EncyclopediaTheme.GOLD_MAIN);
        ItemStack displayIcon = new ItemStack(step == StoryStep.COMPLETED ? ModItem.TITULO_TOP1_REYNOSA : ModItem.LUPA);
        EncyclopediaTheme.drawScaledItem(context, displayIcon, px + 24, cardY + 27.0F, 1.75F);
        int tx = px + 46;
        String liveTitle = step.getShortTitle();
        if (step == StoryStep.INVESTIGATE_WORLD_LUPA) {
            liveTitle += " (" + ClientStoryProgression.getLupaInvestigatedCount() + "/3)";
        } else if (step == StoryStep.SEAL_GLITCH_BREACHES) {
            liveTitle += " (" + ClientStoryProgression.getSealedGlitchBreaches() + "/3)";
        }
        context.drawTextWithShadow(this.textRenderer, liveTitle, tx, cardY + 11, EncyclopediaTheme.GOLD_BRIGHT);
        String subTarget = step.getTargetName().isEmpty()
                ? "Todo completado"
                : (step.expectsNpcDialogue() ? "Hablar con: " + step.getTargetName() : "Enfrentar: " + step.getTargetName());
        context.drawTextWithShadow(this.textRenderer, subTarget, tx, cardY + 25, EncyclopediaTheme.CREAM_PRIMARY);

        // Ubicación y detalle
        boolean hasSideQuest = ClientStoryProgression.isChapitoQuestAccepted()
                || ClientStoryProgression.isPiDidiQuestAccepted()
                || ClientStoryProgression.isRoqueQuestAccepted();
        int curY = cardY + (hasSideQuest ? 56 : 64);
        context.drawText(this.textRenderer, "Dónde ir:", px, curY, EncyclopediaTheme.INK_TITLE, false);
        curY += 10;
        curY = drawWrappedParchmentText(context, step.getLocationHint(), px, curY, pw, EncyclopediaTheme.INK_SCARLET);
        curY += hasSideQuest ? 4 : 10;

        context.drawText(this.textRenderer, "Qué hay que hacer:", px, curY, EncyclopediaTheme.INK_TITLE, false);
        curY += 10;
        curY = drawWrappedParchmentText(context, step.getDetailDescription(), px, curY, pw, EncyclopediaTheme.INK_BODY);
        curY += hasSideQuest ? 5 : 12;

        if (!hasSideQuest) {
            // Sección auxiliar
            context.fill(px, curY, px + pw, curY + 52, 0xFFE3CEA8);
            context.drawBorder(px, curY, pw, 52, EncyclopediaTheme.PARCHMENT_BORDER);
            String ruleNote = step.expectsNpcDialogue()
                    ? "Recuerda: todos Los MoMos conectados deben estar cerca del NPC para arrancar un diálogo nuevo de historia. Los mapas los vende Netanyahu en aldeas israelitas."
                    : "Tip: Netanyahu vende los mapas de dungeons en las aldeas israelitas. Enciende tu Lupa o revisa la Enciclopedia con [G] para ver recetas y drops.";
            drawWrappedParchmentText(context, ruleNote, px + 6, curY + 6, pw - 12, EncyclopediaTheme.INK_MUTED);
        } else {
            context.drawText(this.textRenderer, "Misiones Secundarias (Equipo):", px, curY, EncyclopediaTheme.INK_TITLE, false);
            curY += 10;

            if (ClientStoryProgression.isRoqueQuestAccepted()) {
                boolean done = ClientStoryProgression.isRoqueQuestCompleted();
                int kits = ClientStoryProgression.getRoqueKitsDelivered();
                String statusTag = done ? "Lista" : (kits + "/2");
                String line2 = done
                        ? "+5% Velocidad y suministros para Los MoMos."
                        : "Lleva 2 Kits de Tuneo a Roque (Taquerías/Draftea).";
                curY = renderCompactSideQuestCard(context, px, curY, pw, "Roque: Tuneo de Moto", statusTag, line2, done);
            }

            if (ClientStoryProgression.isChapitoQuestAccepted()) {
                boolean done = ClientStoryProgression.isChapitoQuestCompleted();
                int delivered = ClientStoryProgression.getChapitoMercanciaDelivered();
                String statusTag = done ? "Lista" : (delivered + "/16");
                String line2 = done
                        ? "16 bloques de Mercancía entregados a El Chapito."
                        : "Entrega Mercancía a El Chapito (crafteo/bases mazis).";
                curY = renderCompactSideQuestCard(context, px, curY, pw, "El Chapito: Mercancía", statusTag, line2, done);
            }

            if (ClientStoryProgression.isPiDidiQuestAccepted()) {
                boolean done = ClientStoryProgression.isPiDidiQuestCompleted();
                String statusTag = done ? "Lista" : "Activa";
                String line2 = done
                        ? "Disco devuelto (+3 corazones permanentes)."
                        : "Baja a Hipler en raid y da el Disco (+3 corazones).";
                renderCompactSideQuestCard(context, px, curY, pw, "Pi Didi: Disco de Platino", statusTag, line2, done);
            }
        }
    }

    private int renderCompactSideQuestCard(
            DrawContext context,
            int px,
            int curY,
            int pw,
            String title,
            String statusTag,
            String detail,
            boolean completed
    ) {
        int cardH = 26;
        int fill = completed ? 0xFFD9E6C3 : 0xFFE3CEA8;
        int titleColor = completed ? 0xFF1E5A1E : EncyclopediaTheme.INK_TITLE;
        int tagColor = completed ? 0xFF1E5A1E : EncyclopediaTheme.INK_SCARLET;
        context.fill(px, curY, px + pw, curY + cardH, fill);
        context.drawBorder(px, curY, pw, cardH, EncyclopediaTheme.PARCHMENT_BORDER);
        context.drawText(this.textRenderer, title, px + 6, curY + 3, titleColor, false);
        int tagW = this.textRenderer.getWidth(statusTag);
        context.drawText(this.textRenderer, statusTag, px + pw - tagW - 6, curY + 3, tagColor, false);
        drawWrappedParchmentText(context, detail, px + 6, curY + 13, pw - 12, EncyclopediaTheme.INK_BODY);
        return curY + cardH + 3;
    }

    private void renderRightTop1Page(DrawContext context, int mouseX, int mouseY) {
        int px = rightX + 12;
        int py = rightY + 12;
        int pw = rightW - 24;

        int count = ClientStoryProgression.getCollectedObjectCount();
        context.drawText(this.textRenderer, "Objetos TOP 1 de Reynosa (" + count + "/6)", px, py, EncyclopediaTheme.INK_TITLE, false);
        context.fill(px, py + 11, px + pw, py + 12, EncyclopediaTheme.PARCHMENT_RULE);

        int gridTop = py + 20;
        int cols = 3;
        int slotSize = 26;
        int gapX = Math.max(10, (pw - cols * slotSize) / 4);
        int gapY = 16;

        List<String> keys = Top1SpecialItemHelper.ORDERED_OBJECT_KEYS;
        for (int i = 0; i < keys.size(); i++) {
            String key = keys.get(i);
            int col = i % cols;
            int row = i / cols;
            int sx = px + gapX + col * (slotSize + gapX);
            int sy = gridTop + row * (slotSize + gapY);

            boolean unlocked = ClientStoryProgression.hasObject(key);
            boolean hovered = isOver(mouseX, mouseY, sx, sy, slotSize, slotSize);
            EncyclopediaTheme.drawMinecraftSlot(
                    context, sx, sy, slotSize, hovered && unlocked, false,
                    unlocked ? EncyclopediaTheme.GOLD_MAIN : 0
            );

            ItemStack stack = new ItemStack(Top1SpecialItemHelper.itemForKey(key));
            EncyclopediaTheme.drawScaledItem(context, stack, sx + slotSize / 2.0F, sy + slotSize / 2.0F, 1.15F, !unlocked);
            String label = unlocked ? shortObjectLabel(key) : "???";
            int lw = this.textRenderer.getWidth(label);
            context.drawText(
                    this.textRenderer,
                    label,
                    sx + (slotSize - lw) / 2,
                    sy + slotSize + 3,
                    unlocked ? EncyclopediaTheme.INK_TITLE : EncyclopediaTheme.INK_MUTED,
                    false
            );
            if (hovered && unlocked) {
                this.hoveredSpecialStack = stack;
            }
        }

        // Título Final TOP 1
        int titleBoxY = gridTop + 2 * (slotSize + gapY) + 8;
        boolean hasTitle = ClientStoryProgression.isTop1TitleObtained();
        EncyclopediaTheme.drawDarkShowcaseAlcove(context, px, titleBoxY, pw, 42, hasTitle ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.GOLD_DARK);
        int tsx = px + 8;
        int tsy = titleBoxY + 9;
        ItemStack titleStack = new ItemStack(ModItem.TITULO_TOP1_REYNOSA);
        boolean titleHovered = isOver(mouseX, mouseY, tsx, tsy, 24, 24);
        EncyclopediaTheme.drawMinecraftSlot(context, tsx, tsy, 24, titleHovered && hasTitle, hasTitle, EncyclopediaTheme.GOLD_BRIGHT);
        EncyclopediaTheme.drawScaledItem(context, titleStack, tsx + 12.0F, tsy + 12.0F, 1.15F, !hasTitle);
        if (titleHovered && hasTitle) {
            this.hoveredSpecialStack = titleStack;
        }
        context.drawTextWithShadow(
                this.textRenderer,
                hasTitle ? "Título TOP 1 de Reynosa Tamaulipas" : "Título TOP 1 (Bloqueado)",
                tsx + 32,
                titleBoxY + 10,
                hasTitle ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_MUTED
        );
        context.drawText(
                this.textRenderer,
                hasTitle ? "Equipable en cabeza - Escarlata + Hambre infinita" : "Aún sin desbloquear",
                tsx + 32,
                titleBoxY + 23,
                hasTitle ? EncyclopediaTheme.CREAM_PRIMARY : EncyclopediaTheme.CREAM_MUTED,
                false
        );

        // Sección auxiliar
        int allyY = titleBoxY + 52;
        context.drawText(this.textRenderer, "Aliados de Los MoMos", px, allyY, EncyclopediaTheme.INK_TITLE, false);
        context.fill(px, allyY + 11, px + pw, allyY + 12, EncyclopediaTheme.PARCHMENT_RULE);
        allyY += 16;

        StoryStep step = ClientStoryProgression.getCurrentStep();
        boolean anyAllyShown = false;

        if (step.ordinal() > StoryStep.TALK_PIBBLE_INTRO.ordinal()) {
            drawAllyStatusLine(context, px, allyY, "Pibble", "En la Torre del Lobby", EncyclopediaTheme.EMERALD_DARK);
            allyY += 12;
            anyAllyShown = true;
        }
        if (step.ordinal() > StoryStep.TALK_VALII_INTRO.ordinal()) {
            drawAllyStatusLine(context, px, allyY, "Valii Uwu", "Aliada (Torre del Lobby)", EncyclopediaTheme.EMERALD_DARK);
            allyY += 12;
            anyAllyShown = true;
        }
        if (step.ordinal() > StoryStep.TALK_ROQUE_INTRO.ordinal()) {
            drawAllyStatusLine(
                    context, px, allyY, "Roque",
                    ClientStoryProgression.hasObject(Top1SpecialItemHelper.KEY_MOTO_DE_ROQUE) ? "Moto recuperada" : "Buscando su moto (Lobby)",
                    EncyclopediaTheme.INK_BODY
            );
            allyY += 12;
            anyAllyShown = true;
        }
        if (ClientStoryProgression.isZioxRescued() || ClientStoryProgression.isZioxDead()) {
            String zioxTxt = ClientStoryProgression.isZioxDead() ? "Caído en Zona Anti" : "En la Torre del Lobby";
            int zioxCol = ClientStoryProgression.isZioxDead() ? EncyclopediaTheme.INK_SCARLET : EncyclopediaTheme.EMERALD_DARK;
            drawAllyStatusLine(context, px, allyY, "Ziox", zioxTxt, zioxCol);
            allyY += 12;
            anyAllyShown = true;
        }
        if (ClientStoryProgression.isCharlieUnlocked()) {
            drawAllyStatusLine(context, px, allyY, "Charlie Kirk", "Aliado (Torre del Lobby)", EncyclopediaTheme.EMERALD_DARK);
            allyY += 12;
            anyAllyShown = true;
        }
        if (ClientStoryProgression.isAmloUnlocked()) {
            drawAllyStatusLine(context, px, allyY, "AMLO", "Aliado (Torre del Lobby)", EncyclopediaTheme.EMERALD_DARK);
            allyY += 12;
            anyAllyShown = true;
        }
        if (!anyAllyShown) {
            context.drawText(this.textRenderer, "Aún sin aliados registrados", px, allyY, EncyclopediaTheme.INK_MUTED, false);
        }
    }

    private void drawAllyStatusLine(DrawContext context, int x, int y, String name, String status, int statusColor) {
        context.drawText(this.textRenderer, name + ": ", x, y, EncyclopediaTheme.INK_TITLE, false);
        int w = this.textRenderer.getWidth(name + ": ");
        context.drawText(this.textRenderer, status, x + w, y, statusColor, false);
    }

    private static String shortObjectLabel(String key) {
        return switch (key) {
            case Top1SpecialItemHelper.KEY_MILOFANS -> "Milofans";
            case Top1SpecialItemHelper.KEY_GTA6_FISICO -> "GTA6";
            case Top1SpecialItemHelper.KEY_PORMHUB -> "Pormhub";
            case Top1SpecialItemHelper.KEY_MOTO_DE_ROQUE -> "Moto";
            case Top1SpecialItemHelper.KEY_SIXSEVEN -> "Sixseven";
            case Top1SpecialItemHelper.KEY_TOKEN_PIRATA -> "Token";
            default -> key;
        };
    }

    private int drawWrappedParchmentText(DrawContext context, String raw, int x, int y, int maxW, int color) {
        List<OrderedText> lines = this.textRenderer.wrapLines(Text.literal(raw), Math.max(40, maxW));
        for (OrderedText ot : lines) {
            context.drawText(this.textRenderer, ot, x, y, color, false);
            y += 10;
        }
        return y;
    }

    private void renderBottomBar(DrawContext context) {
        String keyLabel = "J";
        if (Prueba_no1Client.getStoryObjectivesKey() != null) {
            keyLabel = Prueba_no1Client.getStoryObjectivesKey().getBoundKeyLocalizedText().getString().toUpperCase();
        }
        String hint = "[" + keyLabel + "] Objetivos de Historia · [G] Enciclopedia · [ESC] Cerrar";
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, hint,
                winX + winW / 2.0F, winY + winH - 13.5F, 0.85F, EncyclopediaTheme.CREAM_SECONDARY, true
        );
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && isOver(mouseX, mouseY, closeBtnX, closeBtnY, closeBtnW, closeBtnH)) {
            if (this.client != null) {
                this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            }
            this.close();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (Prueba_no1Client.getStoryObjectivesKey() != null
                && Prueba_no1Client.getStoryObjectivesKey().matchesKey(keyCode, scanCode)) {
            this.close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private static boolean isOver(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
