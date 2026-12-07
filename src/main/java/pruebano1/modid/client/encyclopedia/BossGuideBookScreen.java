package pruebano1.modid.client.encyclopedia;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;
import pruebano1.modid.client.encyclopedia.BossGuideData.AttackGuidePage;
import pruebano1.modid.client.encyclopedia.BossGuideData.BossChapter;
import pruebano1.modid.client.encyclopedia.BossGuideData.StageChapter;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme.ButtonStyle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Interfaz estilo libro clásico de Lon Terry para consultar ataques y tácticas de jefes. */
public class BossGuideBookScreen extends Screen {

    @Nullable
    private final Screen parentScreen;

    private int selectedChapterIdx = 0;
    private int selectedBossIdx = 0;
    private int selectedAttackIdx = 0;

    private int winX, winY, winW, winH;
    private int leftPageX, leftPageY, leftPageW, leftPageH;
    private int rightPageX, rightPageY, rightPageW, rightPageH;
    private int spineX;
    private int closeBtnX, closeBtnY, closeBtnW, closeBtnH;
    private int prevBtnX, prevBtnY, prevBtnW, prevBtnH;
    private int nextBtnX, nextBtnY, nextBtnW, nextBtnH;
    private int detailScroll = 0;
    private int detailMaxScroll = 0;
    private int leftAttackScroll = 0;
    private int leftAttackMaxScroll = 0;
    private boolean ensureSelectionVisible = false;

    private float animTimeSec = 0.0F;
    private final Map<EntityType<?>, LivingEntity> entityCache = new HashMap<>();
    @Nullable
    private ClientWorld cachedEntityWorld = null;
    private final Vector3f scratchTranslation = new Vector3f();
    private final ItemStack headerBookIcon = new ItemStack(Items.WRITABLE_BOOK);

    @Nullable
    private List<Text> pendingTooltip = null;

    private record HitBox(int x, int y, int w, int h, @Nullable Runnable action, @Nullable List<Text> tooltip) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final List<HitBox> interactiveBoxes = new ArrayList<>();

    public BossGuideBookScreen(@Nullable Screen parentScreen) {
        super(Text.literal("Guía Táctica de Jefes"));
        this.parentScreen = parentScreen;
        int defIdx = BossGuideData.findDefaultChapterIndex();
        if (defIdx >= 0) {
            this.selectedChapterIdx = defIdx;
        }
    }

    @Override
    protected void init() {
        super.init();
        computeLayout();
        validateSelection();
    }

    private void computeLayout() {
        int marginX = Math.max(24, this.width / 12);
        int marginY = Math.max(14, this.height / 14);
        this.winW = MathHelper.clamp(this.width - marginX * 2, 360, 620);
        this.winH = MathHelper.clamp(this.height - marginY * 2, 232, 376);
        this.winX = (this.width - this.winW) / 2 + 8;
        this.winY = (this.height - this.winH) / 2;

        int topHeaderH = 26;
        int innerX = this.winX + 10;
        int innerY = this.winY + topHeaderH + 4;
        int innerW = this.winW - 20;
        int innerH = this.winH - topHeaderH - 14;

        this.spineX = this.winX + this.winW / 2;
        int gapHalf = 4;
        this.leftPageX = innerX;
        this.leftPageY = innerY;
        this.leftPageW = (this.spineX - gapHalf) - innerX;
        this.leftPageH = innerH;

        this.rightPageX = this.spineX + gapHalf;
        this.rightPageY = innerY;
        this.rightPageW = (innerX + innerW) - this.rightPageX;
        this.rightPageH = innerH;

        this.closeBtnW = 16;
        this.closeBtnH = 14;
        this.closeBtnX = this.winX + this.winW - this.closeBtnW - 9;
        this.closeBtnY = this.winY + 7;

        int navH = 16;
        this.prevBtnW = 68;
        this.nextBtnW = 68;
        this.prevBtnH = navH;
        this.nextBtnH = navH;
        this.prevBtnY = this.rightPageY + this.rightPageH - navH - 6;
        this.nextBtnY = this.prevBtnY;
        this.prevBtnX = this.rightPageX + 8;
        this.nextBtnX = this.rightPageX + this.rightPageW - this.nextBtnW - 8;
    }

    private void validateSelection() {
        if (BossGuideData.CHAPTERS.isEmpty()) {
            return;
        }
        this.selectedChapterIdx = MathHelper.clamp(this.selectedChapterIdx, 0, BossGuideData.CHAPTERS.size() - 1);
        StageChapter ch = BossGuideData.CHAPTERS.get(this.selectedChapterIdx);
        if (!BossGuideData.isChapterUnlocked(ch)) {
            int fallback = BossGuideData.findDefaultChapterIndex();
            if (fallback >= 0) {
                this.selectedChapterIdx = fallback;
                ch = BossGuideData.CHAPTERS.get(fallback);
            }
        }
        this.selectedBossIdx = MathHelper.clamp(this.selectedBossIdx, 0, Math.max(0, ch.bosses().size() - 1));
        BossChapter boss = ch.bosses().get(this.selectedBossIdx);
        this.selectedAttackIdx = MathHelper.clamp(this.selectedAttackIdx, 0, Math.max(0, boss.attacks().size() - 1));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.client != null && this.client.world != null) {
            for (LivingEntity e : this.entityCache.values()) {
                if (e != null) {
                    e.age++;
                }
            }
        }
    }

    @Override
    public void removed() {
        this.entityCache.clear();
        this.cachedEntityWorld = null;
        super.removed();
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fillGradient(0, 0, this.width, this.height, 0xCC120A06, 0xE60B0604);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.animTimeSec += Math.min(0.05F, delta / 20.0F);
        this.interactiveBoxes.clear();
        this.pendingTooltip = null;

        this.renderBackground(context, mouseX, mouseY, delta);

        // Pestañas de capítulos a la izquierda del tomo
        drawStageBookmarkTabs(context, mouseX, mouseY);

        // Marco exterior del libro en roble + herrajes dorados/escarlata
        EncyclopediaTheme.drawBookOuterFrame(context, this.winX, this.winY, this.winW, this.winH);
        drawTopHeader(context, mouseX, mouseY);

        // Dos hojas de pergamino y lomo central cosido
        EncyclopediaTheme.drawParchmentPage(context, this.leftPageX, this.leftPageY, this.leftPageW, this.leftPageH);
        EncyclopediaTheme.drawParchmentPage(context, this.rightPageX, this.rightPageY, this.rightPageW, this.rightPageH);
        EncyclopediaTheme.drawBookSpine(context, this.spineX, this.leftPageY + 2, this.leftPageH - 4);

        StageChapter currentChapter = BossGuideData.CHAPTERS.get(this.selectedChapterIdx);
        if (BossGuideData.getUnlockedChapterCount() == 0 || !BossGuideData.isChapterUnlocked(currentChapter)) {
            renderLockedWelcomeSpread(context);
        } else {
            BossChapter boss = currentChapter.bosses().get(this.selectedBossIdx);
            AttackGuidePage attack = boss.attacks().get(this.selectedAttackIdx);
            renderLeftBossPage(context, mouseX, mouseY, currentChapter, boss);
            renderRightAttackPage(context, mouseX, mouseY, currentChapter, boss, attack);
        }

        if (this.pendingTooltip != null && !this.pendingTooltip.isEmpty()) {
            context.drawTooltip(this.textRenderer, this.pendingTooltip, mouseX, mouseY);
        }
    }

    private void drawTopHeader(DrawContext context, int mouseX, int mouseY) {
        EncyclopediaTheme.drawScaledItem(context, this.headerBookIcon, this.winX + 20.0F, this.winY + 14.0F, 0.95F);

        int unlocked = BossGuideData.getUnlockedChapterCount();
        int total = BossGuideData.CHAPTERS.size();
        String brand = "LON TERRY";
        int brandX = this.winX + 32;
        context.drawText(this.textRenderer, brand, brandX, this.winY + 10, EncyclopediaTheme.GOLD_BRIGHT, false);
        int brandW = this.textRenderer.getWidth(brand);
        String subtitle = "· Guía de Jefes";
        String progress = "Capítulos: " + unlocked + "/" + total;
        int pw = this.textRenderer.getWidth(progress);
        if (brandX + brandW + 6 + this.textRenderer.getWidth(subtitle) < this.closeBtnX - pw - 14) {
            context.drawText(this.textRenderer, subtitle, brandX + brandW + 5, this.winY + 10, EncyclopediaTheme.CREAM_SECONDARY, false);
        }
        context.drawText(this.textRenderer, progress, this.closeBtnX - pw - 10, this.winY + 10, EncyclopediaTheme.CREAM_SECONDARY, false);

        boolean closeHover = mouseX >= this.closeBtnX && mouseX < this.closeBtnX + this.closeBtnW
                && mouseY >= this.closeBtnY && mouseY < this.closeBtnY + this.closeBtnH;
        EncyclopediaTheme.drawMinecraftButton(context, this.closeBtnX, this.closeBtnY, this.closeBtnW, this.closeBtnH, closeHover, ButtonStyle.SCARLET_GOLD);
        int xw = this.textRenderer.getWidth("X");
        context.drawText(this.textRenderer, "X", this.closeBtnX + (this.closeBtnW - xw) / 2, this.closeBtnY + 3, 0xFFFFFFFF, false);
        this.interactiveBoxes.add(new HitBox(
                this.closeBtnX, this.closeBtnY, this.closeBtnW, this.closeBtnH,
                this::close,
                List.of(Text.literal("Cerrar").formatted(Formatting.GRAY))
        ));
    }

    private void drawStageBookmarkTabs(DrawContext context, int mouseX, int mouseY) {
        int tabW = 24;
        int tabH = 26;
        int gap = 4;
        int startY = this.winY + 32;
        int tabX = this.winX - tabW + 3;

        for (int i = 0; i < BossGuideData.CHAPTERS.size(); i++) {
            StageChapter ch = BossGuideData.CHAPTERS.get(i);
            int ty = startY + i * (tabH + gap);
            boolean unlocked = BossGuideData.isChapterUnlocked(ch);
            boolean active = (i == this.selectedChapterIdx) && unlocked;
            boolean hovered = mouseX >= tabX && mouseX < this.winX + 3 && mouseY >= ty && mouseY < ty + tabH;

            EncyclopediaTheme.drawBookmarkTab(context, tabX, ty, tabW, tabH, active, hovered, unlocked);

            if (unlocked) {
                String num = ch.romanNumeral();
                int nw = this.textRenderer.getWidth(num);
                context.drawText(this.textRenderer, num, tabX + 4 + (tabW - 6 - nw) / 2, ty + 9,
                        active ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY, false);
            } else {
                EncyclopediaTheme.drawPixelPadlock(context, tabX + 13, ty + 13);
            }

            List<Text> tip = unlocked
                    ? List.of(
                            Text.literal("Etapa " + ch.romanNumeral() + " · " + ch.stageTitle()).formatted(Formatting.GOLD),
                            Text.literal(ch.bosses().size() == 1 ? "1 jefe disponible" : ch.bosses().size() + " jefes disponibles").formatted(Formatting.GREEN)
                    )
                    : List.of(
                            Text.literal("Etapa " + ch.romanNumeral() + " · Bloqueada").formatted(Formatting.RED),
                            Text.literal(ch.unlockMissionHint()).formatted(Formatting.GRAY)
                    );

            if (hovered) {
                this.pendingTooltip = tip;
            }

            final int idx = i;
            this.interactiveBoxes.add(new HitBox(tabX, ty, tabW, tabH, unlocked ? () -> {
                playPageTurn();
                this.selectedChapterIdx = idx;
                this.selectedBossIdx = 0;
                this.selectedAttackIdx = 0;
                this.detailScroll = 0;
                this.leftAttackScroll = 0;
            } : null, tip));
        }
    }

    private void renderLockedWelcomeSpread(DrawContext context) {
        // Página izquierda: portada explicativa
        context.drawText(this.textRenderer, "Manual Táctico de Jefes", this.leftPageX + 12, this.leftPageY + 14, EncyclopediaTheme.INK_TITLE, false);
        context.fill(this.leftPageX + 12, this.leftPageY + 25, this.leftPageX + this.leftPageW - 12, this.leftPageY + 26, EncyclopediaTheme.PARCHMENT_RULE);

        int alcoveW = this.leftPageW - 24;
        int alcoveH = 74;
        EncyclopediaTheme.drawDarkShowcaseAlcove(context, this.leftPageX + 12, this.leftPageY + 32, alcoveW, alcoveH, EncyclopediaTheme.GOLD_MAIN);
        EncyclopediaTheme.drawPixelPadlock(context, this.leftPageX + 12 + alcoveW / 2, this.leftPageY + 32 + alcoveH / 2 - 4);
        String lockMsg = "Aún sin etapas desbloqueadas";
        int lw = this.textRenderer.getWidth(lockMsg);
        context.drawText(this.textRenderer, lockMsg, this.leftPageX + 12 + (alcoveW - lw) / 2, this.leftPageY + 32 + alcoveH - 16, EncyclopediaTheme.GOLD_BRIGHT, false);

        int textY = this.leftPageY + 114;
        String intro = "Este manual sigue exactamente la misma progresión por etapas de la Enciclopedia.";
        for (OrderedText line : this.textRenderer.wrapLines(Text.literal(intro), this.leftPageW - 24)) {
            context.drawText(this.textRenderer, line, this.leftPageX + 12, textY, EncyclopediaTheme.INK_BODY, false);
            textY += 10;
        }

        // Página derecha: orden de desbloqueo de jefes
        context.drawText(this.textRenderer, "Cómo se desbloquean", this.rightPageX + 12, this.rightPageY + 14, EncyclopediaTheme.INK_SCARLET, false);
        context.fill(this.rightPageX + 12, this.rightPageY + 25, this.rightPageX + this.rightPageW - 12, this.rightPageY + 26, EncyclopediaTheme.PARCHMENT_RULE);

        int cardY = this.rightPageY + 32;
        EncyclopediaTheme.drawParchmentCard(context, this.rightPageX + 12, cardY, this.rightPageW - 24, 112, false, true);
        int ry = cardY + 8;
        String hint1 = "Al habilitar Isla Penstein se desbloquean Pi Didi y Jefri Penstein.";
        for (OrderedText line : this.textRenderer.wrapLines(Text.literal(hint1), this.rightPageW - 40)) {
            context.drawText(this.textRenderer, line, this.rightPageX + 20, ry, EncyclopediaTheme.INK_TITLE, false);
            ry += 10;
        }
        ry += 4;
        String hint2 = "Después, al derrotar a cada jefe principal (Jefri Penstein -> José Torres -> Charlie Kirk -> Claudia Sheinbaum -> Debani), se desbloquea automáticamente la guía del siguiente jefe.";
        for (OrderedText line : this.textRenderer.wrapLines(Text.literal(hint2), this.rightPageW - 40)) {
            context.drawText(this.textRenderer, line, this.rightPageX + 20, ry, EncyclopediaTheme.INK_BODY, false);
            ry += 10;
        }
    }

    private void renderLeftBossPage(
            DrawContext context,
            int mouseX,
            int mouseY,
            StageChapter chapter,
            BossChapter boss
    ) {
        int px = this.leftPageX + 10;
        int pw = this.leftPageW - 20;
        int curY = this.leftPageY + 8;

        // Cabecera de etapa + selector de jefe si el capítulo tiene mini-jefe y jefe
        context.drawText(this.textRenderer, "Etapa " + chapter.romanNumeral() + " · " + chapter.stageTitle(), px, curY, EncyclopediaTheme.INK_MUTED, false);
        curY += 11;

        if (chapter.bosses().size() > 1) {
            int btnGap = 4;
            int btnW = (pw - btnGap * (chapter.bosses().size() - 1)) / chapter.bosses().size();
            for (int i = 0; i < chapter.bosses().size(); i++) {
                BossChapter candidate = chapter.bosses().get(i);
                int bx = px + i * (btnW + btnGap);
                boolean active = (i == this.selectedBossIdx);
                boolean hov = mouseX >= bx && mouseX < bx + btnW && mouseY >= curY && mouseY < curY + 15;
                EncyclopediaTheme.drawMinecraftButton(context, bx, curY, btnW, 15, hov,
                        active ? ButtonStyle.SCARLET_GOLD : ButtonStyle.PARCHMENT);
                String label = candidate.name();
                if (this.textRenderer.getWidth(label) > btnW - 6) {
                    label = this.textRenderer.trimToWidth(label, btnW - 10) + "..";
                }
                int lw = this.textRenderer.getWidth(label);
                context.drawText(this.textRenderer, label, bx + (btnW - lw) / 2, curY + 4,
                        active ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.INK_TITLE, false);

                final int bIdx = i;
                this.interactiveBoxes.add(new HitBox(bx, curY, btnW, 15, () -> {
                    playPageTurn();
                    this.selectedBossIdx = bIdx;
                    this.selectedAttackIdx = 0;
                    this.detailScroll = 0;
                    this.leftAttackScroll = 0;
                }, null));
            }
            curY += 19;
        }

        // Vitrina 3D giratoria + ficha rápida del jefe
        int previewBoxSize = this.leftPageH < 230 ? 46 : 54;
        EncyclopediaTheme.drawDarkShowcaseAlcove(context, px, curY, previewBoxSize, previewBoxSize, EncyclopediaTheme.GOLD_MAIN);
        LivingEntity previewEntity = getOrCreatePreviewEntity(boss);
        if (previewEntity != null) {
            if (previewEntity instanceof pruebano1.modid.entity.DamaDelAbismoEntity dama) {
                dama.setAntiClone(false);
                boolean phase2Page = !boss.attacks().isEmpty()
                        && boss.attacks().get(this.selectedAttackIdx).animationKind()
                        == BossGuideData.AttackAnimationKind.DEBANI_ABYSSAL_BLACKOUT;
                dama.setClientPreviewPhase2(phase2Page);
            }
            float yaw = 20.0F + this.animTimeSec * 28.0F;
            this.scratchTranslation.set(0.0F, 0.05F, 0.0F);
            EncyclopediaTheme.renderEntityViewport(
                    context,
                    px + 4, curY + 4, px + previewBoxSize - 4, curY + previewBoxSize - 4,
                    px + previewBoxSize / 2.0F, curY + previewBoxSize / 2.0F,
                    24.0F, this.scratchTranslation, yaw, 8.0F,
                    previewEntity, false, previewBoxSize - 10.0F
            );
        } else {
            EncyclopediaTheme.drawScaledItem(context, this.headerBookIcon, px + previewBoxSize / 2.0F, curY + previewBoxSize / 2.0F, 1.4F);
        }

        int infoX = px + previewBoxSize + 6;
        int infoW = Math.max(40, pw - previewBoxSize - 6);
        String bossTitle = trimToFit(boss.name(), infoW);
        String bossRole = trimToFit(boss.roleBadge(), infoW);
        String hpTxt = trimToFit("Vida base: " + boss.hpLabel() + " HP", infoW);
        context.drawText(this.textRenderer, bossTitle, infoX, curY + 1, EncyclopediaTheme.INK_TITLE, false);
        context.drawText(this.textRenderer, bossRole, infoX, curY + 11, EncyclopediaTheme.INK_SCARLET, false);
        context.drawText(this.textRenderer, hpTxt, infoX, curY + 21, EncyclopediaTheme.INK_MUTED, false);

        int gearY = curY + 31;
        int maxGearLines = this.leftPageH < 230 ? 2 : 3;
        List<OrderedText> gearLines = this.textRenderer.wrapLines(Text.literal("Equipo: " + boss.recommendedGear()), infoW);
        for (int i = 0; i < Math.min(maxGearLines, gearLines.size()); i++) {
            context.drawText(this.textRenderer, gearLines.get(i), infoX, gearY + i * 9, EncyclopediaTheme.INK_BODY, false);
        }
        curY += previewBoxSize + 5;

        // Tarjeta "Cómo derrotarlo"
        List<OrderedText> summaryLines = this.textRenderer.wrapLines(Text.literal(boss.defeatSummary()), pw - 12);
        int maxSummaryLines = this.leftPageH < 245 ? 2 : 3;
        int visibleSummaryLines = Math.min(maxSummaryLines, summaryLines.size());
        int summaryBoxH = 16 + visibleSummaryLines * 9;
        boolean summaryHov = mouseX >= px && mouseX < px + pw && mouseY >= curY && mouseY < curY + summaryBoxH;
        EncyclopediaTheme.drawParchmentCard(context, px, curY, pw, summaryBoxH, summaryHov && summaryLines.size() > maxSummaryLines, false);
        context.drawText(this.textRenderer, "CÓMO DERROTARLO", px + 6, curY + 4, EncyclopediaTheme.INK_SCARLET, false);
        for (int i = 0; i < visibleSummaryLines; i++) {
            context.drawText(this.textRenderer, summaryLines.get(i), px + 6, curY + 14 + i * 9, EncyclopediaTheme.INK_BODY, false);
        }
        if (summaryHov && summaryLines.size() > maxSummaryLines) {
            List<Text> tip = new ArrayList<>();
            tip.add(Text.literal("Estrategia contra " + boss.name()).formatted(Formatting.GOLD));
            for (OrderedText ot : this.textRenderer.wrapLines(Text.literal(boss.defeatSummary()), 190)) {
                tip.add(Text.literal(orderedTextToString(ot)).formatted(Formatting.WHITE));
            }
            this.pendingTooltip = tip;
        }
        curY += summaryBoxH + 5;

        // Índice clicable y desplazable de ataques
        context.drawText(this.textRenderer, "Ataques (" + boss.attacks().size() + "):", px, curY, EncyclopediaTheme.INK_TITLE, false);
        curY += 10;

        int listTop = curY;
        int listBot = this.leftPageY + this.leftPageH - 6;
        int availH = Math.max(16, listBot - listTop);
        int gap = 2;
        int count = boss.attacks().size();
        int rowH = MathHelper.clamp((availH - Math.max(0, count - 1) * gap) / Math.max(1, count), 14, 20);
        int totalListH = count * rowH + Math.max(0, count - 1) * gap;
        this.leftAttackMaxScroll = Math.max(0, totalListH - availH);
        if (this.ensureSelectionVisible) {
            this.ensureSelectionVisible = false;
            int selTop = this.selectedAttackIdx * (rowH + gap);
            int selBot = selTop + rowH;
            if (selTop < this.leftAttackScroll) {
                this.leftAttackScroll = selTop;
            } else if (selBot > this.leftAttackScroll + availH) {
                this.leftAttackScroll = selBot - availH;
            }
        }
        this.leftAttackScroll = MathHelper.clamp(this.leftAttackScroll, 0, this.leftAttackMaxScroll);

        int itemW = this.leftAttackMaxScroll > 0 ? pw - 6 : pw;
        context.enableScissor(px, listTop, px + pw, listBot);
        try {
            for (int i = 0; i < count; i++) {
                AttackGuidePage atk = boss.attacks().get(i);
                int ry = listTop - this.leftAttackScroll + i * (rowH + gap);
                if (ry + rowH <= listTop || ry >= listBot) {
                    continue;
                }
                boolean active = (i == this.selectedAttackIdx);
                boolean hov = mouseX >= px && mouseX < px + itemW
                        && mouseY >= Math.max(listTop, ry) && mouseY < Math.min(listBot, ry + rowH);
                EncyclopediaTheme.drawParchmentCard(context, px, ry, itemW, rowH, hov, active);

                String label = trimToFit((i + 1) + ". " + atk.title(), itemW - 14);
                context.drawText(this.textRenderer, label, px + 7, ry + (rowH - 8) / 2,
                        active ? EncyclopediaTheme.INK_SCARLET : EncyclopediaTheme.INK_TITLE, false);

                final int aIdx = i;
                int hitTop = Math.max(listTop, ry);
                int hitBot = Math.min(listBot, ry + rowH);
                this.interactiveBoxes.add(new HitBox(px, hitTop, itemW, hitBot - hitTop, () -> {
                    playPageTurn();
                    this.selectedAttackIdx = aIdx;
                    this.detailScroll = 0;
                }, null));
            }
        } finally {
            context.disableScissor();
        }
        if (this.leftAttackMaxScroll > 0) {
            int barX = px + pw - 4;
            context.fill(barX, listTop, barX + 3, listBot, 0x448F6D43);
            int thumbH = Math.max(12, Math.round((availH / (float) totalListH) * availH));
            int thumbY = listTop + Math.round((this.leftAttackScroll / (float) this.leftAttackMaxScroll) * (availH - thumbH));
            context.fill(barX, thumbY, barX + 3, thumbY + thumbH, EncyclopediaTheme.GOLD_DEEP);
        }
    }

    private void renderRightAttackPage(
            DrawContext context,
            int mouseX,
            int mouseY,
            StageChapter chapter,
            BossChapter boss,
            AttackGuidePage attack
    ) {
        int px = this.rightPageX + 10;
        int pw = this.rightPageW - 20;
        int curY = this.rightPageY + 8;

        String counter = "Ataque " + (this.selectedAttackIdx + 1) + "/" + boss.attacks().size();
        context.drawText(this.textRenderer, counter, px, curY, EncyclopediaTheme.INK_MUTED, false);
        int maxBadgeW = Math.max(36, pw - this.textRenderer.getWidth(counter) - 8);
        String badge = trimToFit(attack.dangerBadge(), maxBadgeW);
        int dw = this.textRenderer.getWidth(badge);
        context.drawText(this.textRenderer, badge, px + pw - dw, curY, EncyclopediaTheme.INK_SCARLET, false);
        curY += 10;

        String title = attack.title();
        if (this.textRenderer.getWidth(title) > pw) {
            title = this.textRenderer.trimToWidth(title, pw - 6) + "..";
        }
        context.drawText(this.textRenderer, title, px, curY, EncyclopediaTheme.INK_TITLE, false);
        curY += 11;

        // Vitrina con ilustración dinámica animada en tiempo real
        int illuH = MathHelper.clamp((this.rightPageH - 135), 78, 112);
        BossAttackIllustrationRenderer.drawDynamicAttackIllustration(
                context, this.textRenderer,
                px, curY, pw, illuH,
                attack.animationKind(), attack.accentColor(), this.animTimeSec
        );
        curY += illuH + 6;

        // Zona de texto desplazable con descripción, cómo evitar y cómo derrotar/castigar
        int scrollAreaTop = curY;
        int scrollAreaBot = this.prevBtnY - 5;
        int scrollAreaH = Math.max(24, scrollAreaBot - scrollAreaTop);

        List<OrderedText> descLines = this.textRenderer.wrapLines(Text.literal(attack.description()), pw - 10);
        List<OrderedText> avoidLines = this.textRenderer.wrapLines(Text.literal(attack.avoidTips()), pw - 12);
        List<OrderedText> counterLines = this.textRenderer.wrapLines(Text.literal(attack.counterTips()), pw - 12);

        int descBlockH = descLines.size() * 9 + 4;
        int avoidBoxH = 15 + avoidLines.size() * 9 + 4;
        int counterBoxH = 15 + counterLines.size() * 9 + 4;
        int totalContentH = descBlockH + avoidBoxH + counterBoxH + 8;

        this.detailMaxScroll = Math.max(0, totalContentH - scrollAreaH);
        this.detailScroll = MathHelper.clamp(this.detailScroll, 0, this.detailMaxScroll);

        context.enableScissor(px, scrollAreaTop, px + pw, scrollAreaBot);
        try {
            int dy = scrollAreaTop - this.detailScroll;
            for (OrderedText line : descLines) {
                context.drawText(this.textRenderer, line, px + 3, dy, EncyclopediaTheme.INK_BODY, false);
                dy += 9;
            }
            dy += 4;

            // Tarjeta Cómo evitarlo
            EncyclopediaTheme.drawParchmentCard(context, px, dy, pw, avoidBoxH, false, false);
            context.fill(px + 1, dy + 1, px + 3, dy + avoidBoxH - 1, EncyclopediaTheme.EMERALD_MAIN);
            context.drawText(this.textRenderer, "CÓMO EVITARLO", px + 7, dy + 4, EncyclopediaTheme.EMERALD_DARK, false);
            int ay = dy + 14;
            for (OrderedText line : avoidLines) {
                context.drawText(this.textRenderer, line, px + 7, ay, EncyclopediaTheme.INK_BODY, false);
                ay += 9;
            }
            dy += avoidBoxH + 4;

            // Tarjeta Cómo derrotarlo / Contraataque
            EncyclopediaTheme.drawParchmentCard(context, px, dy, pw, counterBoxH, false, false);
            context.fill(px + 1, dy + 1, px + 3, dy + counterBoxH - 1, EncyclopediaTheme.SCARLET_MAIN);
            context.drawText(this.textRenderer, "CONTRAATAQUE", px + 7, dy + 4, EncyclopediaTheme.INK_SCARLET, false);
            int cy = dy + 14;
            for (OrderedText line : counterLines) {
                context.drawText(this.textRenderer, line, px + 7, cy, EncyclopediaTheme.INK_BODY, false);
                cy += 9;
            }
        } finally {
            context.disableScissor();
        }

        // Botones inferiores de navegación entre páginas
        boolean prevHov = mouseX >= this.prevBtnX && mouseX < this.prevBtnX + this.prevBtnW
                && mouseY >= this.prevBtnY && mouseY < this.prevBtnY + this.prevBtnH;
        EncyclopediaTheme.drawMinecraftButton(context, this.prevBtnX, this.prevBtnY, this.prevBtnW, this.prevBtnH, prevHov, ButtonStyle.WOOD);
        String prevTxt = "< Anterior";
        context.drawText(this.textRenderer, prevTxt, this.prevBtnX + (this.prevBtnW - this.textRenderer.getWidth(prevTxt)) / 2,
                this.prevBtnY + 4, EncyclopediaTheme.CREAM_PRIMARY, false);
        this.interactiveBoxes.add(new HitBox(this.prevBtnX, this.prevBtnY, this.prevBtnW, this.prevBtnH, () -> stepAttackPage(-1, chapter), null));

        boolean nextHov = mouseX >= this.nextBtnX && mouseX < this.nextBtnX + this.nextBtnW
                && mouseY >= this.nextBtnY && mouseY < this.nextBtnY + this.nextBtnH;
        EncyclopediaTheme.drawMinecraftButton(context, this.nextBtnX, this.nextBtnY, this.nextBtnW, this.nextBtnH, nextHov, ButtonStyle.WOOD);
        String nextTxt = "Siguiente >";
        context.drawText(this.textRenderer, nextTxt, this.nextBtnX + (this.nextBtnW - this.textRenderer.getWidth(nextTxt)) / 2,
                this.nextBtnY + 4, EncyclopediaTheme.CREAM_PRIMARY, false);
        this.interactiveBoxes.add(new HitBox(this.nextBtnX, this.nextBtnY, this.nextBtnW, this.nextBtnH, () -> stepAttackPage(1, chapter), null));
    }

    private void stepAttackPage(int delta, StageChapter chapter) {
        BossChapter currentBoss = chapter.bosses().get(this.selectedBossIdx);
        int nextAttack = this.selectedAttackIdx + delta;
        if (nextAttack >= 0 && nextAttack < currentBoss.attacks().size()) {
            this.selectedAttackIdx = nextAttack;
            this.detailScroll = 0;
            this.ensureSelectionVisible = true;
            playPageTurn();
            return;
        }
        int nextBoss = (this.selectedBossIdx + delta + chapter.bosses().size()) % chapter.bosses().size();
        this.selectedBossIdx = nextBoss;
        BossChapter targetBoss = chapter.bosses().get(nextBoss);
        this.selectedAttackIdx = delta > 0 ? 0 : Math.max(0, targetBoss.attacks().size() - 1);
        this.detailScroll = 0;
        this.leftAttackScroll = 0;
        this.ensureSelectionVisible = true;
        playPageTurn();
    }

    private String trimToFit(String text, int maxWidth) {
        if (this.textRenderer.getWidth(text) <= maxWidth) {
            return text;
        }
        if (maxWidth <= 12) {
            return "";
        }
        return this.textRenderer.trimToWidth(text, maxWidth - 7) + "..";
    }

    private static String orderedTextToString(OrderedText ordered) {
        StringBuilder sb = new StringBuilder();
        ordered.accept((index, style, codePoint) -> {
            sb.appendCodePoint(codePoint);
            return true;
        });
        return sb.toString();
    }

    @Nullable
    private LivingEntity getOrCreatePreviewEntity(BossChapter boss) {
        if (this.client == null || this.client.world == null) {
            return null;
        }
        if (this.cachedEntityWorld != this.client.world) {
            this.entityCache.clear();
            this.cachedEntityWorld = this.client.world;
        }
        EntityType<? extends LivingEntity> type = boss.entityTypeSupplier().get();
        return this.entityCache.computeIfAbsent(type, t -> {
            Entity created = t.create(this.client.world, SpawnReason.LOAD);
            return created instanceof LivingEntity living ? living : null;
        });
    }

    private void playPageTurn() {
        if (this.client != null) {
            this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.0F));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            for (int i = this.interactiveBoxes.size() - 1; i >= 0; i--) {
                HitBox box = this.interactiveBoxes.get(i);
                if (box.contains(mouseX, mouseY) && box.action() != null) {
                    box.action().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX >= this.leftPageX && mouseX <= this.leftPageX + this.leftPageW
                && mouseY >= this.leftPageY && mouseY <= this.leftPageY + this.leftPageH
                && this.leftAttackMaxScroll > 0) {
            int delta = (int) Math.round(-verticalAmount * 14.0D);
            this.leftAttackScroll = MathHelper.clamp(this.leftAttackScroll + delta, 0, this.leftAttackMaxScroll);
            return true;
        }
        if (mouseX >= this.rightPageX && mouseX <= this.rightPageX + this.rightPageW
                && mouseY >= this.rightPageY && mouseY <= this.rightPageY + this.rightPageH
                && this.detailMaxScroll > 0) {
            int delta = (int) Math.round(-verticalAmount * 14.0D);
            this.detailScroll = MathHelper.clamp(this.detailScroll + delta, 0, this.detailMaxScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || (this.client != null && this.client.options.inventoryKey.matchesKey(keyCode, scanCode))) {
            this.close();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT || keyCode == GLFW.GLFW_KEY_D) {
            StageChapter ch = BossGuideData.CHAPTERS.get(this.selectedChapterIdx);
            if (BossGuideData.isChapterUnlocked(ch)) {
                stepAttackPage(1, ch);
                return true;
            }
        } else if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_A) {
            StageChapter ch = BossGuideData.CHAPTERS.get(this.selectedChapterIdx);
            if (BossGuideData.isChapterUnlocked(ch)) {
                stepAttackPage(-1, ch);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parentScreen);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
