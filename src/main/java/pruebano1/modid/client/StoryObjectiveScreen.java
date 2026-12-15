package pruebano1.modid.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1Client;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;
import pruebano1.modid.item.Top1SpecialItemHelper;
import pruebano1.modid.network.RefreshRenderedBlocksPayload;
import pruebano1.modid.network.StoryAdminActionPayload;
import pruebano1.modid.network.StoryDialogueAdminPayload;
import pruebano1.modid.world.StoryProgressionState.StoryStep;
import pruebano1.modid.world.StorySideQuestManager;

import java.util.ArrayList;
import java.util.List;

public class StoryObjectiveScreen extends Screen {

    private static final int ADMIN_STEP_ROW_H = 22;
    private static final int ADMIN_STEP_ROW_GAP = 3;
    private static final int ADMIN_STEP_PITCH = ADMIN_STEP_ROW_H + ADMIN_STEP_ROW_GAP;

    private int winX, winY, winW, winH;
    private final int topBarH = 30;
    private final int bottomBarH = 20;
    private int leftX, leftY, leftW, leftH;
    private int spineX;
    private int rightX, rightY, rightW, rightH;
    private int closeBtnX, closeBtnY, closeBtnW, closeBtnH;
    private int adminBtnX, adminBtnY, adminBtnW, adminBtnH;
    private boolean adminMode = false;
    private int stepListScroll = 0;
    private int stepListMaxScroll = 0;
    private int sideQuestScroll = 0;
    private int sideQuestMaxScroll = 0;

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

        this.adminBtnW = 98;
        this.adminBtnH = 18;
        this.adminBtnX = closeBtnX - adminBtnW - 6;
        this.adminBtnY = closeBtnY;
        if (!canUseAdminPanel()) {
            this.adminMode = false;
        }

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

        boolean showAdmin = this.adminMode && canUseAdminPanel();
        if (showAdmin) {
            renderAdminLeftStepsPage(context, mouseX, mouseY);
            renderAdminRightActionsPage(context, mouseX, mouseY);
        } else {
            renderLeftObjectivePage(context);
            renderRightTop1Page(context, mouseX, mouseY);
        }
        renderBottomBar(context, showAdmin);

        if (this.hoveredSpecialStack != null && !this.hoveredSpecialStack.isEmpty()) {
            context.drawItemTooltip(this.textRenderer, this.hoveredSpecialStack, mouseX, mouseY);
        }
    }

    private void renderTopBar(DrawContext context, int mouseX, int mouseY) {
        ItemStack icon = new ItemStack(
                ClientStoryProgression.isTop1TitleObtained() ? ModItem.TITULO_TOP1_REYNOSA : ModItem.LUPA
        );
        EncyclopediaTheme.drawScaledItem(context, icon, winX + 22, winY + 17.0F, 1.05F);
        context.drawText(
                this.textRenderer,
                Text.translatable("gui.prueba_no1.story_objectives.title"),
                winX + 36,
                winY + 11,
                EncyclopediaTheme.GOLD_BRIGHT,
                false
        );

        if (canUseAdminPanel()) {
            boolean hoverAdmin = isOver(mouseX, mouseY, adminBtnX, adminBtnY, adminBtnW, adminBtnH);
            EncyclopediaTheme.ButtonStyle adminStyle = this.adminMode
                    ? EncyclopediaTheme.ButtonStyle.SCARLET_GOLD
                    : EncyclopediaTheme.ButtonStyle.EMERALD;
            EncyclopediaTheme.drawMinecraftButton(context, adminBtnX, adminBtnY, adminBtnW, adminBtnH, hoverAdmin, adminStyle);
            String adminLabel = this.adminMode ? "<- Vista Normal" : "Admin Test";
            EncyclopediaTheme.drawCenteredScaledText(
                    context, this.textRenderer, adminLabel,
                    adminBtnX + adminBtnW / 2.0F, adminBtnY + 5.5F, 0.84F,
                    hoverAdmin ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY, false
            );
        }

        boolean hoverClose = isOver(mouseX, mouseY, closeBtnX, closeBtnY, closeBtnW, closeBtnH);
        EncyclopediaTheme.drawMinecraftButton(context, closeBtnX, closeBtnY, closeBtnW, closeBtnH, hoverClose, EncyclopediaTheme.ButtonStyle.WOOD);
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, "× Cerrar",
                closeBtnX + closeBtnW / 2.0F, closeBtnY + 5.0F, 0.90F,
                hoverClose ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY, false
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
        ItemStack displayIcon = switch (step) {
            case STOCK_URBAN_SUPPLIES -> new ItemStack(ModItem.SCARLET_BOW);
            case RECOVER_MAZI_DOSSIER -> new ItemStack(ModItem.EXPEDIENTE_CIFRADO_MAZI);
            case BUILD_TERRY_BEACON -> new ItemStack(pruebano1.modid.ModBlocks.BALIZA_TERRY);
            case TALK_TONY_KOTEX_INTEL -> new ItemStack(ModItem.TOALLA_KOTEX);
            case TALK_VALII_NETHER_HEAT, CHECK_JOTWILS_THERMAL_GEAR -> new ItemStack(ModItem.HEAT_DIAMOND);
            case FORGE_SQUAD_MIONLIR -> new ItemStack(ModItem.MIONLIR);
            case TALK_TONY_WHITE_HOUSE_TIPS -> new ItemStack(ModItem.MARIJUANA);
            case INTERCEPT_MAZI_COMMANDER -> new ItemStack(ModItem.CREDENCIAL_DIPLOMATICA);
            case FORGE_REFINED_SCARLET_GEAR -> new ItemStack(ModItem.REFINED_SCARLET_CHESTPLATE);
            case PREPARE_COMBAT_RATIONS_ROQUE -> new ItemStack(ModItem.BOTIQUIN_TACTICO);
            case SMUGGLE_MADURO_CONTRABAND -> new ItemStack(ModItem.SALARIADO_MINIMO);
            case FORGE_IMPERIAL_ARSENAL -> new ItemStack(ModItem.SALARIO_IMPERIAL_BOW);
            case TALK_TONY_PALACIO_BRIEFING -> new ItemStack(ModItem.TACO_CARNE_ASADA);
            case TALK_ROQUE_MOTO_REUNION -> new ItemStack(ModItem.MOTO_DE_ROQUE);
            case TALK_ZIOX_CISTERNA_TRAIL, FORGE_ANORITA_ALLOY_VALII -> new ItemStack(ModItem.RAW_ANORITA);
            case STOCK_CISTERNA_UTILITIES_TONY -> new ItemStack(ModItem.GANCHO_IMPULSO);
            case CHECK_CISTERNA_ARMOR_CHARLIE -> new ItemStack(ModItem.ANORITA_CHESTPLATE);
            case PREPARE_ABYSSAL_EXPEDITION -> new ItemStack(ModItem.ANORITA_TRIDENT);
            case SEAL_GLITCH_BREACHES -> new ItemStack(pruebano1.modid.ModBlocks.BRECHA_GLITCH);
            case TALK_ZIOX_ASTRAL_FORGE -> new ItemStack(ModItem.ASTRALITA_CROMICA_INGOT);
            case HARVEST_CHROMIC_LIGHTNING -> new ItemStack(Items.LIGHTNING_ROD);
            case CHECK_SCARTY_AND_CROMICA_ROQUE -> new ItemStack(ModItem.SCARTY);
            case TALK_ZIOX_PRE_ZONA_ANTI -> new ItemStack(ModItem.ASTRALITA_ANTI_BOW);
            case COMPLETED -> new ItemStack(ModItem.TITULO_TOP1_REYNOSA);
            default -> new ItemStack(ModItem.LUPA);
        };
        EncyclopediaTheme.drawScaledItem(context, displayIcon, px + 24, cardY + 27.0F, 1.75F);
        int tx = px + 46;
        String liveTitle = step.getShortTitle();
        if (step == StoryStep.INVESTIGATE_WORLD_LUPA) {
            liveTitle += " (" + ClientStoryProgression.getLupaInvestigatedCount() + "/5)";
        } else if (step == StoryStep.SEAL_GLITCH_BREACHES) {
            liveTitle += " (" + ClientStoryProgression.getSealedGlitchBreaches() + "/4)";
        } else if (step == StoryStep.HARVEST_CHROMIC_LIGHTNING) {
            liveTitle += " (" + ClientStoryProgression.getChromicLightningStrikes() + "/3)";
        }
        context.drawText(this.textRenderer, liveTitle, tx, cardY + 11, EncyclopediaTheme.GOLD_BRIGHT, false);
        String subTarget = step.getTargetName().isEmpty()
                ? "Todo completado"
                : (step.expectsNpcDialogue() ? "Hablar con: " + step.getTargetName() : "Enfrentar: " + step.getTargetName());
        context.drawText(this.textRenderer, subTarget, tx, cardY + 25, EncyclopediaTheme.CREAM_PRIMARY, false);

        // Ubicación y detalle
        boolean showArmandoQuest = ClientStoryProgression.isArmandoQuestAccepted()
                || ClientStoryProgression.isArmandoQuestCompleted()
                || ArmandoElOrdenClient.isActive();
        boolean showDesarmandoQuest = DesarmandoClient.isEverStarted()
                || DesarmandoClient.isActive()
                || DesarmandoClient.isQuestCompleted();
        boolean showNocheRedsQuest = NocheRedsClient.isEverStarted()
                || NocheRedsClient.isActive()
                || NocheRedsClient.isQuestCompleted();
        boolean hasSideQuest = showArmandoQuest
                || showDesarmandoQuest
                || showNocheRedsQuest
                || ClientStoryProgression.isChapitoQuestAccepted()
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
            this.sideQuestMaxScroll = 0;
            this.sideQuestScroll = 0;
            context.fill(px, curY, px + pw, curY + 52, 0xFFE3CEA8);
            context.drawBorder(px, curY, pw, 52, EncyclopediaTheme.PARCHMENT_BORDER);
            String ruleNote = step.expectsNpcDialogue()
                    ? "Recuerda: todos Los MoMos conectados deben estar cerca del NPC para arrancar un diálogo nuevo de historia. Los mapas los vende Netanyahu en aldeas israelitas."
                    : "Tip: Netanyahu vende los mapas de dungeons en las aldeas israelitas. Enciende tu Lupa o revisa la Enciclopedia con la tecla G para ver recetas y drops.";
            drawWrappedParchmentText(context, ruleNote, px + 6, curY + 6, pw - 12, EncyclopediaTheme.INK_MUTED);
        } else {
            context.drawText(this.textRenderer, "Misiones Secundarias (Equipo):", px, curY, EncyclopediaTheme.INK_TITLE, false);
            curY += 10;

            List<SideQuestCardSpec> cards = new ArrayList<>();
            if (showArmandoQuest) {
                boolean done = ClientStoryProgression.isArmandoQuestCompleted();
                int req = Math.max(20, ArmandoElOrdenClient.getRequired());
                String statusTag = done ? "Lista"
                        : (ArmandoElOrdenClient.isActive() ? Math.min(ArmandoElOrdenClient.getKills(), req) + "/" + req : "Cada 7 días");
                String line2 = done
                        ? "Superada en este ciclo (se renueva cada 20 días)."
                        : "Derrota " + req + " mobs y sobrevive la noche.";
                cards.add(new SideQuestCardSpec("Armando el Orden", statusTag, line2, done));
            }

            if (showDesarmandoQuest) {
                boolean done = DesarmandoClient.isQuestCompleted();
                int req = Math.max(1, DesarmandoClient.getRequired());
                String statusTag = done ? "Lista"
                        : (DesarmandoClient.isActive() ? Math.min(DesarmandoClient.getKills(), req) + "/" + req : "Pendiente");
                String line2 = done
                        ? "Superada en este ciclo (se renueva cada 20 días)."
                        : "Derrota " + req + " mobs y sobrevive la noche.";
                cards.add(new SideQuestCardSpec("Desarmando el Desorden", statusTag, line2, done));
            }

            if (showNocheRedsQuest) {
                boolean done = NocheRedsClient.isQuestCompleted();
                int req = Math.max(20, NocheRedsClient.getRequired());
                String statusTag = done ? "Lista"
                        : (NocheRedsClient.isActive() ? Math.min(NocheRedsClient.getKills(), req) + "/" + req : "Pendiente");
                String line2 = done
                        ? "Superada en este ciclo (se renueva cada 20 días)."
                        : "Derrota " + req + " mobs y sobrevive la noche.";
                cards.add(new SideQuestCardSpec("Noche reds", statusTag, line2, done));
            }

            if (ClientStoryProgression.isRoqueQuestAccepted()) {
                boolean done = ClientStoryProgression.isRoqueQuestCompleted();
                int kits = ClientStoryProgression.getRoqueKitsDelivered();
                String statusTag = done ? "Lista" : (kits + "/2");
                String line2 = done
                        ? "+5% Velocidad y suministros para Los MoMos."
                        : "Lleva 2 Kits de Tuneo a Roque (Taquerías/Draftea).";
                cards.add(new SideQuestCardSpec("Roque: Tuneo de Moto", statusTag, line2, done));
            }

            if (ClientStoryProgression.isChapitoQuestAccepted()) {
                boolean done = ClientStoryProgression.isChapitoQuestCompleted();
                int delivered = ClientStoryProgression.getChapitoMercanciaDelivered();
                String statusTag = done ? "Lista" : (delivered + "/" + StorySideQuestManager.CHAPITO_REQUIRED_MERCANCIA);
                String line2 = done
                        ? "Mercancía entregada (+8 protección permanente)."
                        : "Entrega Mercancía a El Chapito (+8 protección).";
                cards.add(new SideQuestCardSpec("El Chapito: Mercancía", statusTag, line2, done));
            }

            if (ClientStoryProgression.isPiDidiQuestAccepted()) {
                boolean done = ClientStoryProgression.isPiDidiQuestCompleted();
                String statusTag = done ? "Lista" : "Activa";
                String line2 = done
                        ? "Disco devuelto (+3 corazones permanentes)."
                        : "Baja a Hipler en raid y da el Disco (+3 corazones).";
                cards.add(new SideQuestCardSpec("Pi Didi: Disco de Platino", statusTag, line2, done));
            }

            int listH = Math.max(24, (leftY + leftH - 6) - curY);
            int cardPitch = 26;
            int totalH = Math.max(0, cards.size() * cardPitch - 2);
            this.sideQuestMaxScroll = Math.max(0, totalH - listH);
            this.sideQuestScroll = MathHelper.clamp(this.sideQuestScroll, 0, this.sideQuestMaxScroll);
            int cardW = this.sideQuestMaxScroll > 0 ? pw - 8 : pw;

            context.enableScissor(px, curY, px + pw, curY + listH);
            try {
                int drawY = curY - this.sideQuestScroll;
                for (SideQuestCardSpec card : cards) {
                    if (drawY + 24 >= curY && drawY <= curY + listH) {
                        renderCompactSideQuestCard(context, px, drawY, cardW, card.title(), card.statusTag(), card.detail(), card.completed());
                    }
                    drawY += cardPitch;
                }
            } finally {
                context.disableScissor();
            }

            if (this.sideQuestMaxScroll > 0) {
                EncyclopediaTheme.drawParchmentScrollbar(
                        context, px + pw - 4, curY, listH, this.sideQuestScroll, this.sideQuestMaxScroll, listH
                );
            }
        }
    }

    private record SideQuestCardSpec(String title, String statusTag, String detail, boolean completed) {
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
        int cardH = 24;
        int fill = completed ? 0xFFD9E6C3 : 0xFFE3CEA8;
        int titleColor = completed ? 0xFF1E5A1E : EncyclopediaTheme.INK_TITLE;
        int tagColor = completed ? 0xFF1E5A1E : EncyclopediaTheme.INK_SCARLET;
        context.fill(px, curY, px + pw, curY + cardH, fill);
        context.drawBorder(px, curY, pw, cardH, EncyclopediaTheme.PARCHMENT_BORDER);
        context.drawText(this.textRenderer, title, px + 6, curY + 2, titleColor, false);
        int tagW = this.textRenderer.getWidth(statusTag);
        context.drawText(this.textRenderer, statusTag, px + pw - tagW - 6, curY + 2, tagColor, false);
        drawWrappedParchmentText(context, detail, px + 6, curY + 12, pw - 12, EncyclopediaTheme.INK_BODY);
        return curY + cardH + 2;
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
        context.drawText(
                this.textRenderer,
                hasTitle ? "Título TOP 1 de Reynosa Tamaulipas" : "Título TOP 1 (Bloqueado)",
                tsx + 32,
                titleBoxY + 10,
                hasTitle ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_MUTED,
                false
        );
        context.drawText(
                this.textRenderer,
                hasTitle ? "Equipable en cabeza - Escarlata + Hambre infinita" : "Aún sin desbloquear",
                tsx + 32,
                titleBoxY + 23,
                hasTitle ? EncyclopediaTheme.CREAM_PRIMARY : EncyclopediaTheme.CREAM_MUTED,
                false
        );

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

    private void renderAdminLeftStepsPage(DrawContext context, int mouseX, int mouseY) {
        int px = leftX + 12;
        int py = leftY + 12;
        int pw = leftW - 24;

        StoryStep[] steps = StoryStep.values();
        StoryStep current = ClientStoryProgression.getCurrentStep();

        context.drawText(this.textRenderer, "Selector de Paso (" + steps.length + " pasos)", px, py, EncyclopediaTheme.INK_TITLE, false);
        context.fill(px, py + 11, px + pw, py + 12, EncyclopediaTheme.PARCHMENT_RULE);
        EncyclopediaTheme.drawScaledText(
                context, this.textRenderer, "Clic en cualquier paso para activarlo al instante",
                px, py + 15.0F, 0.78F, EncyclopediaTheme.INK_MUTED, false
        );

        int listX = adminStepListX();
        int listY = adminStepListY();
        int listW = adminStepListW();
        int listH = adminStepListH();
        int totalH = steps.length * ADMIN_STEP_PITCH - ADMIN_STEP_ROW_GAP;
        this.stepListMaxScroll = Math.max(0, totalH - listH);
        this.stepListScroll = MathHelper.clamp(this.stepListScroll, 0, this.stepListMaxScroll);

        context.enableScissor(listX, listY, listX + listW, listY + listH);
        try {
            for (int i = 0; i < steps.length; i++) {
                StoryStep step = steps[i];
                int rowY = listY + i * ADMIN_STEP_PITCH - this.stepListScroll;
                if (rowY + ADMIN_STEP_ROW_H < listY || rowY > listY + listH) {
                    continue;
                }
                boolean isCurrent = step == current;
                boolean isDone = step.ordinal() < current.ordinal();
                boolean hovered = mouseX >= listX && mouseX < listX + listW
                        && mouseY >= Math.max(listY, rowY) && mouseY < Math.min(listY + listH, rowY + ADMIN_STEP_ROW_H);

                EncyclopediaTheme.drawParchmentCard(context, listX, rowY, listW, ADMIN_STEP_ROW_H, hovered, isCurrent);
                if (isDone && !isCurrent) {
                    context.fill(listX + 1, rowY + 1, listX + 3, rowY + ADMIN_STEP_ROW_H - 1, EncyclopediaTheme.EMERALD_MAIN);
                }

                String prefix = isCurrent ? "► " : (isDone ? "✓ " : "");
                String title = prefix + "#" + (i + 1) + " " + step.getShortTitle();
                int titleColor = isCurrent
                        ? EncyclopediaTheme.INK_SCARLET
                        : (isDone ? EncyclopediaTheme.EMERALD_DARK : EncyclopediaTheme.INK_TITLE);
                EncyclopediaTheme.drawScaledText(
                        context, this.textRenderer, title,
                        listX + 6.0F, rowY + 3.0F, 0.82F, titleColor, false
                );

                String meta = step.getStageLabel() + (isCurrent ? " · ACTUAL" : (isDone ? " · Listo" : ""));
                int metaColor = isCurrent ? EncyclopediaTheme.INK_SCARLET : EncyclopediaTheme.INK_MUTED;
                EncyclopediaTheme.drawScaledText(
                        context, this.textRenderer, meta,
                        listX + 6.0F, rowY + 13.0F, 0.70F, metaColor, false
                );
            }
        } finally {
            context.disableScissor();
        }

        EncyclopediaTheme.drawParchmentScrollbar(
                context, listX + listW + 4, listY, listH, this.stepListScroll, this.stepListMaxScroll, listH
        );
    }

    private void renderAdminRightActionsPage(DrawContext context, int mouseX, int mouseY) {
        int px = rightX + 12;
        int py = rightY + 12;
        int pw = rightW - 24;

        context.drawText(this.textRenderer, "Panel Admin de Pruebas", px, py, EncyclopediaTheme.INK_TITLE, false);
        context.fill(px, py + 11, px + pw, py + 12, EncyclopediaTheme.PARCHMENT_RULE);

        StoryStep current = ClientStoryProgression.getCurrentStep();
        int cardY = py + 16;
        EncyclopediaTheme.drawDarkShowcaseAlcove(context, px, cardY, pw, 42, EncyclopediaTheme.GOLD_MAIN);
        String line1 = "Paso " + (current.ordinal() + 1) + "/" + StoryStep.values().length + ": " + current.getShortTitle();
        EncyclopediaTheme.drawScaledText(
                context, this.textRenderer, line1,
                px + 7.0F, cardY + 7.0F, 0.88F, EncyclopediaTheme.GOLD_BRIGHT, false
        );
        String target = current.getTargetName().isEmpty()
                ? "Todo completado"
                : (current.expectsNpcDialogue() ? "NPC: " + current.getTargetName() : "Jefe: " + current.getTargetName());
        EncyclopediaTheme.drawScaledText(
                context, this.textRenderer, current.getStageLabel() + " · " + target,
                px + 7.0F, cardY + 21.0F, 0.78F, EncyclopediaTheme.CREAM_PRIMARY, false
        );

        List<AdminButtonSpec> buttons = buildAdminActionButtons();
        int maxBottomY = rightY + rightH - 10;
        int lastBtnBottom = cardY + 42;
        for (AdminButtonSpec btn : buttons) {
            boolean hover = isOver(mouseX, mouseY, btn.x(), btn.y(), btn.w(), btn.h());
            EncyclopediaTheme.drawMinecraftButton(context, btn.x(), btn.y(), btn.w(), btn.h(), hover, btn.style());
            boolean isParchment = btn.style() == EncyclopediaTheme.ButtonStyle.PARCHMENT;
            int textColor = isParchment
                    ? (hover ? EncyclopediaTheme.INK_SCARLET : EncyclopediaTheme.INK_TITLE)
                    : (hover ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY);
            EncyclopediaTheme.drawCenteredScaledText(
                    context, this.textRenderer, btn.label(),
                    btn.x() + btn.w() / 2.0F, btn.y() + 7.0F, 0.82F, textColor, false
            );
            lastBtnBottom = Math.max(lastBtnBottom, btn.y() + btn.h());
        }

        int noteY = lastBtnBottom + 6;
        int availH = maxBottomY - noteY;
        if (availH >= 32) {
            context.fill(px, noteY, px + pw, maxBottomY, 0xFFE3CEA8);
            context.drawBorder(px, noteY, pw, maxBottomY - noteY, EncyclopediaTheme.PARCHMENT_BORDER);
            drawWrappedParchmentText(
                    context,
                    "Comandos: /historia estado | ir <paso> | siguiente | tp [lugar] | kit | dialogos | reiniciar | /actualizarbloques",
                    px + 5, noteY + 5, pw - 10, EncyclopediaTheme.INK_MUTED
            );
        }
    }

    private static final int LOCAL_ACTION_OPEN_DIALOGUE_EDITOR = -1;
    private static final int LOCAL_ACTION_REFRESH_RENDERED_BLOCKS = -2;

    private List<AdminButtonSpec> buildAdminActionButtons() {
        int px = rightX + 12;
        int pw = rightW - 24;
        int startY = rightY + 76;
        int btnH = 19;
        int gap = 3;
        int halfW = (pw - 6) / 2;

        List<AdminButtonSpec> buttons = new ArrayList<>(9);
        buttons.add(new AdminButtonSpec(
                px, startY, halfW, btnH,
                "<- Paso Anterior", EncyclopediaTheme.ButtonStyle.WOOD, StoryAdminActionPayload.ACTION_PREV_STEP
        ));
        buttons.add(new AdminButtonSpec(
                px + halfW + 6, startY, pw - halfW - 6, btnH,
                "Completar Paso ->", EncyclopediaTheme.ButtonStyle.EMERALD, StoryAdminActionPayload.ACTION_COMPLETE_CURRENT
        ));
        int y = startY + btnH + gap;
        buttons.add(new AdminButtonSpec(
                px, y, pw, btnH,
                "Ir al Objetivo Actual (TP)", EncyclopediaTheme.ButtonStyle.PARCHMENT, StoryAdminActionPayload.ACTION_TP_CURRENT
        ));
        y += btnH + gap;
        buttons.add(new AdminButtonSpec(
                px, y, pw, btnH,
                "Dar Objetos del Paso Actual", EncyclopediaTheme.ButtonStyle.PARCHMENT, StoryAdminActionPayload.ACTION_GIVE_STEP_KIT
        ));
        y += btnH + gap;
        buttons.add(new AdminButtonSpec(
                px, y, pw, btnH,
                "Kit Combate + Llaves de Jefes", EncyclopediaTheme.ButtonStyle.EMERALD, StoryAdminActionPayload.ACTION_GIVE_COMBAT_KIT
        ));
        y += btnH + gap;
        buttons.add(new AdminButtonSpec(
                px, y, pw, btnH,
                "Saltar Descanso / Oleada Zona Anti", EncyclopediaTheme.ButtonStyle.WOOD, StoryAdminActionPayload.ACTION_SKIP_ANTI_TIMER
        ));
        y += btnH + gap;
        buttons.add(new AdminButtonSpec(
                px, y, pw, btnH,
                "Editar Diálogos de Historia", EncyclopediaTheme.ButtonStyle.EMERALD, LOCAL_ACTION_OPEN_DIALOGUE_EDITOR
        ));
        y += btnH + gap;
        buttons.add(new AdminButtonSpec(
                px, y, pw, btnH,
                "Actualizar Bloques Renderizados", EncyclopediaTheme.ButtonStyle.PARCHMENT, LOCAL_ACTION_REFRESH_RENDERED_BLOCKS
        ));
        y += btnH + gap;
        buttons.add(new AdminButtonSpec(
                px, y, pw, btnH,
                "Reiniciar Toda la Historia", EncyclopediaTheme.ButtonStyle.SCARLET_GOLD, StoryAdminActionPayload.ACTION_RESET_ALL
        ));
        return buttons;
    }

    private int adminStepListX() {
        return leftX + 12;
    }

    private int adminStepListY() {
        return leftY + 39;
    }

    private int adminStepListW() {
        return leftW - 32;
    }

    private int adminStepListH() {
        return Math.max(60, leftY + leftH - 10 - adminStepListY());
    }

    private boolean canUseAdminPanel() {
        return this.client != null
                && this.client.player != null
                && this.client.player.isCreative()
                && this.client.player.hasPermissionLevel(2);
    }

    private void playUiClickSound() {
        if (this.client != null) {
            this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    private void renderBottomBar(DrawContext context, boolean showAdmin) {
        String keyLabel = "J";
        if (Prueba_no1Client.getStoryObjectivesKey() != null) {
            keyLabel = Prueba_no1Client.getStoryObjectivesKey().getBoundKeyLocalizedText().getString().toUpperCase();
        }
        String hint = showAdmin
                ? "Clic en paso: activar · Rueda: scroll · /historia <subcomando> · [ESC] Cerrar"
                : "[" + keyLabel + "] Objetivos de Historia · [G] Enciclopedia · [ESC] Cerrar";
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, hint,
                winX + winW / 2.0F, winY + winH - 13.5F, 0.85F, EncyclopediaTheme.CREAM_SECONDARY, false
        );
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (isOver(mouseX, mouseY, closeBtnX, closeBtnY, closeBtnW, closeBtnH)) {
            playUiClickSound();
            this.close();
            return true;
        }
        boolean canAdmin = canUseAdminPanel();
        if (canAdmin && isOver(mouseX, mouseY, adminBtnX, adminBtnY, adminBtnW, adminBtnH)) {
            playUiClickSound();
            this.adminMode = !this.adminMode;
            return true;
        }
        if (this.adminMode && canAdmin) {
            for (AdminButtonSpec btn : buildAdminActionButtons()) {
                if (isOver(mouseX, mouseY, btn.x(), btn.y(), btn.w(), btn.h())) {
                    playUiClickSound();
                    if (btn.payloadAction() == LOCAL_ACTION_OPEN_DIALOGUE_EDITOR) {
                        ClientPlayNetworking.send(new StoryDialogueAdminPayload(
                                StoryDialogueAdminPayload.ACTION_REQUEST_OPEN,
                                "",
                                List.of()
                        ));
                    } else if (btn.payloadAction() == LOCAL_ACTION_REFRESH_RENDERED_BLOCKS) {
                        if (ClientPlayNetworking.canSend(RefreshRenderedBlocksPayload.ID)) {
                            int viewDist = this.client != null && this.client.options != null
                                    ? this.client.options.getClampedViewDistance()
                                    : 0;
                            ClientPlayNetworking.send(new RefreshRenderedBlocksPayload(viewDist));
                        }
                    } else {
                        ClientPlayNetworking.send(new StoryAdminActionPayload(btn.payloadAction(), 0));
                    }
                    return true;
                }
            }
            int listX = adminStepListX();
            int listY = adminStepListY();
            int listW = adminStepListW();
            int listH = adminStepListH();
            if (isOver(mouseX, mouseY, listX, listY, listW, listH)) {
                double relY = mouseY - listY + this.stepListScroll;
                int idx = (int) Math.floor(relY / ADMIN_STEP_PITCH);
                double inRowY = relY - idx * (double) ADMIN_STEP_PITCH;
                StoryStep[] steps = StoryStep.values();
                if (idx >= 0 && idx < steps.length && inRowY < ADMIN_STEP_ROW_H) {
                    playUiClickSound();
                    ClientPlayNetworking.send(new StoryAdminActionPayload(StoryAdminActionPayload.ACTION_SET_STEP, idx));
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (this.adminMode && canUseAdminPanel() && isOver(mouseX, mouseY, leftX, leftY, leftW, leftH)) {
            this.stepListScroll = MathHelper.clamp(
                    this.stepListScroll - (int) Math.round(verticalAmount * ADMIN_STEP_PITCH),
                    0,
                    this.stepListMaxScroll
            );
            return true;
        }
        if (!this.adminMode && this.sideQuestMaxScroll > 0 && isOver(mouseX, mouseY, leftX, leftY, leftW, leftH)) {
            this.sideQuestScroll = MathHelper.clamp(
                    this.sideQuestScroll - (int) Math.round(verticalAmount * 18.0D),
                    0,
                    this.sideQuestMaxScroll
            );
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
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

    private record AdminButtonSpec(
            int x,
            int y,
            int w,
            int h,
            String label,
            EncyclopediaTheme.ButtonStyle style,
            int payloadAction
    ) {
    }
}
