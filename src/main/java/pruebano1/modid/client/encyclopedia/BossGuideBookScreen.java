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

/** Interfaz estilo libro clásico de Lon Terry para consultar ataques y defensas de jefes de un vistazo. */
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
    private final List<Text> closeTooltip = List.of(Text.literal("Cerrar").formatted(Formatting.GRAY));

    private final boolean[] chapterUnlocked = new boolean[BossGuideData.CHAPTERS.size()];
    private int unlockedChapterCount = 0;
    private int unlockedStoryCount = 0;
    @SuppressWarnings("unchecked")
    private final List<Text>[] tabTooltips = new List[BossGuideData.CHAPTERS.size()];

    private int cachedCh = -1;
    private int cachedBoss = -1;
    private int cachedAtk = -1;
    private int cachedLeftW = -1;
    private int cachedRightW = -1;
    private int cachedLeftH = -1;

    private String cachedStageHeader = "";
    private final List<String> cachedBossBtnLabels = new ArrayList<>();
    private String cachedBossTitle = "";
    private String cachedBossMeta = "";
    private List<OrderedText> cachedGearLines = List.of();
    private List<OrderedText> cachedBossSummaryLines = List.of();
    private final List<String> cachedAttackRowTitles = new ArrayList<>();
    private final List<String> cachedAttackRowTags = new ArrayList<>();
    private final List<Integer> cachedAttackRowTagWidths = new ArrayList<>();

    private String cachedAttackCounter = "";
    private String cachedDangerBadge = "";
    private int cachedDangerBadgeW = 0;
    private String cachedAttackTitle = "";
    private List<OrderedText> cachedAttackDescLines = List.of();
    private List<OrderedText> cachedAvoidLines = List.of();
    private List<OrderedText> cachedPunishLines = List.of();
    private String cachedDefTag = "";
    private int cachedDefTagW = 0;

    private List<OrderedText> cachedLockedIntroLines = List.of();
    private List<OrderedText> cachedLockedHint1Lines = List.of();
    private List<OrderedText> cachedLockedHint2Lines = List.of();

    @Nullable
    private List<Text> pendingTooltip = null;

    private record HitBox(int x, int y, int w, int h, @Nullable Runnable action) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final List<HitBox> interactiveBoxes = new ArrayList<>(32);

    public BossGuideBookScreen(@Nullable Screen parentScreen) {
        super(Text.literal("Guía de Jefes"));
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
        refreshChapterUnlockCache();
        validateSelection();
        invalidateTextCache();
        ensureTextCache();
    }

    private void computeLayout() {
        int sidePad = this.width >= 700 ? 18 : 8;
        int vertPad = this.height >= 400 ? 16 : 8;
        this.winW = MathHelper.clamp(this.width - sidePad * 2 - 22, 356, 696);
        this.winH = MathHelper.clamp(this.height - vertPad * 2, 236, 412);
        this.winX = (this.width - this.winW + 22) / 2;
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
        this.prevBtnW = 66;
        this.nextBtnW = 66;
        this.prevBtnH = navH;
        this.nextBtnH = navH;
        this.prevBtnY = this.rightPageY + this.rightPageH - navH - 6;
        this.nextBtnY = this.prevBtnY;
        this.prevBtnX = this.rightPageX + 8;
        this.nextBtnX = this.rightPageX + this.rightPageW - this.nextBtnW - 8;
    }

    private void refreshChapterUnlockCache() {
        int count = 0;
        int storyCount = 0;
        for (int i = 0; i < BossGuideData.CHAPTERS.size(); i++) {
            StageChapter ch = BossGuideData.CHAPTERS.get(i);
            boolean unlocked = BossGuideData.isChapterUnlocked(ch);
            this.chapterUnlocked[i] = unlocked;
            if (unlocked) {
                count++;
                if (!ch.alwaysUnlocked()) {
                    storyCount++;
                }
                if (ch.alwaysUnlocked()) {
                    int atkCount = ch.bosses().isEmpty() ? 0 : ch.bosses().get(0).attacks().size();
                    this.tabTooltips[i] = List.of(
                            Text.literal("Extra - " + ch.stageTitle()).formatted(Formatting.LIGHT_PURPLE),
                            Text.literal("Siempre disponible - " + atkCount + " ataques").formatted(Formatting.GREEN)
                    );
                } else {
                    this.tabTooltips[i] = List.of(
                            Text.literal("Etapa " + ch.romanNumeral() + " - " + ch.stageTitle()).formatted(Formatting.GOLD),
                            Text.literal(ch.bosses().size() == 1 ? "1 jefe disponible" : ch.bosses().size() + " jefes disponibles").formatted(Formatting.GREEN)
                    );
                }
            } else {
                this.tabTooltips[i] = List.of(
                        Text.literal("Etapa " + ch.romanNumeral() + " - Bloqueada").formatted(Formatting.RED),
                        Text.literal(ch.unlockMissionHint()).formatted(Formatting.GRAY)
                );
            }
        }
        this.unlockedChapterCount = count;
        this.unlockedStoryCount = storyCount;
    }

    private void validateSelection() {
        if (BossGuideData.CHAPTERS.isEmpty()) {
            return;
        }
        this.selectedChapterIdx = MathHelper.clamp(this.selectedChapterIdx, 0, BossGuideData.CHAPTERS.size() - 1);
        if (!this.chapterUnlocked[this.selectedChapterIdx]) {
            int fallback = BossGuideData.findDefaultChapterIndex();
            if (fallback >= 0) {
                this.selectedChapterIdx = fallback;
            }
        }
        StageChapter ch = BossGuideData.CHAPTERS.get(this.selectedChapterIdx);
        this.selectedBossIdx = MathHelper.clamp(this.selectedBossIdx, 0, Math.max(0, ch.bosses().size() - 1));
        BossChapter boss = ch.bosses().get(this.selectedBossIdx);
        this.selectedAttackIdx = MathHelper.clamp(this.selectedAttackIdx, 0, Math.max(0, boss.attacks().size() - 1));
    }

    private void invalidateTextCache() {
        this.cachedCh = -1;
        this.cachedBoss = -1;
        this.cachedAtk = -1;
    }

    private void ensureTextCache() {
        if (this.textRenderer == null) {
            return;
        }
        if (this.cachedCh == this.selectedChapterIdx
                && this.cachedBoss == this.selectedBossIdx
                && this.cachedAtk == this.selectedAttackIdx
                && this.cachedLeftW == this.leftPageW
                && this.cachedRightW == this.rightPageW
                && this.cachedLeftH == this.leftPageH) {
            return;
        }

        this.cachedCh = this.selectedChapterIdx;
        this.cachedBoss = this.selectedBossIdx;
        this.cachedAtk = this.selectedAttackIdx;
        this.cachedLeftW = this.leftPageW;
        this.cachedRightW = this.rightPageW;
        this.cachedLeftH = this.leftPageH;

        int lpw = Math.max(40, this.leftPageW - 20);
        int rpw = Math.max(40, this.rightPageW - 20);

        String intro = "Este manual sigue la misma progresión por etapas de la Enciclopedia.";
        String hint1 = "Al habilitar Isla Penstein se desbloquean Pi Didi y Jefri Penstein.";
        String hint2 = "Después, al vencer a cada jefe principal (Jefri, José Torres, Charlie Kirk, Claudia, Debani), se abre la siguiente etapa.";
        this.cachedLockedIntroLines = this.textRenderer.wrapLines(Text.literal(intro), Math.max(40, this.leftPageW - 24));
        this.cachedLockedHint1Lines = this.textRenderer.wrapLines(Text.literal(hint1), Math.max(40, this.rightPageW - 40));
        this.cachedLockedHint2Lines = this.textRenderer.wrapLines(Text.literal(hint2), Math.max(40, this.rightPageW - 40));

        if (BossGuideData.CHAPTERS.isEmpty()) {
            return;
        }
        StageChapter chapter = BossGuideData.CHAPTERS.get(this.selectedChapterIdx);
        BossChapter boss = chapter.bosses().get(this.selectedBossIdx);
        AttackGuidePage attack = boss.attacks().get(this.selectedAttackIdx);

        String headerPrefix = chapter.alwaysUnlocked() ? "Extra - " : "Etapa " + chapter.romanNumeral() + " - ";
        this.cachedStageHeader = trimToFit(headerPrefix + chapter.stageTitle(), lpw);

        this.cachedBossBtnLabels.clear();
        if (chapter.bosses().size() > 1) {
            int btnGap = 4;
            int btnW = (lpw - btnGap * (chapter.bosses().size() - 1)) / chapter.bosses().size();
            for (BossChapter candidate : chapter.bosses()) {
                this.cachedBossBtnLabels.add(trimToFit(candidate.name(), Math.max(16, btnW - 6)));
            }
        }

        int previewSize = this.leftPageH < 240 ? 48 : 54;
        int infoW = Math.max(40, lpw - previewSize - 7);
        this.cachedBossTitle = trimToFit(boss.name(), infoW);
        String metaStr = boss.hpLabel() > 0 ? boss.roleBadge() + " - " + boss.hpLabel() + " HP" : boss.roleBadge();
        this.cachedBossMeta = trimToFit(metaStr, infoW);
        this.cachedGearLines = this.textRenderer.wrapLines(Text.literal("Equipo: " + boss.recommendedGear()), infoW);
        this.cachedBossSummaryLines = this.textRenderer.wrapLines(Text.literal(boss.defeatSummary()), lpw - 14);

        this.cachedAttackRowTitles.clear();
        this.cachedAttackRowTags.clear();
        this.cachedAttackRowTagWidths.clear();
        boolean showRowTag = lpw >= 186;
        for (int i = 0; i < boss.attacks().size(); i++) {
            AttackGuidePage row = boss.attacks().get(i);
            String tag = showRowTag ? row.defenseTag() : "";
            int tagW = tag.isEmpty() ? 0 : Math.round(this.textRenderer.getWidth(tag) * 0.72F) + 8;
            int titleMax = Math.max(30, lpw - 18 - (tagW > 0 ? tagW + 6 : 0));
            this.cachedAttackRowTitles.add(trimToFit((i + 1) + ". " + row.title(), titleMax));
            this.cachedAttackRowTags.add(tag);
            this.cachedAttackRowTagWidths.add(tagW);
        }

        this.cachedAttackCounter = "Ataque " + (this.selectedAttackIdx + 1) + " de " + boss.attacks().size();
        int counterW = this.textRenderer.getWidth(this.cachedAttackCounter);
        int maxBadgeW = Math.max(40, rpw - counterW - 14);
        this.cachedDangerBadge = trimToFit(attack.dangerBadge(), maxBadgeW);
        this.cachedDangerBadgeW = this.textRenderer.getWidth(this.cachedDangerBadge);
        this.cachedAttackTitle = trimToFit(attack.title(), rpw);

        int cardTextW = Math.max(40, rpw - 16);
        this.cachedAttackDescLines = this.textRenderer.wrapLines(Text.literal(attack.description()), cardTextW);
        this.cachedAvoidLines = this.textRenderer.wrapLines(Text.literal(attack.avoidTips()), cardTextW);
        String counterPrefix = boss.hpLabel() > 0 ? "Para pegarle: " : "Consejo extra: ";
        this.cachedPunishLines = this.textRenderer.wrapLines(Text.literal(counterPrefix + attack.counterTips()), cardTextW);
        this.cachedDefTag = attack.defenseTag();
        this.cachedDefTagW = Math.round(this.textRenderer.getWidth(this.cachedDefTag) * 0.75F) + 8;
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
        int liveUnlocked = BossGuideData.getUnlockedChapterCount();
        int liveStoryUnlocked = BossGuideData.getUnlockedStoryChapterCount();
        if (liveUnlocked != this.unlockedChapterCount || liveStoryUnlocked != this.unlockedStoryCount) {
            refreshChapterUnlockCache();
            validateSelection();
            invalidateTextCache();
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
        ensureTextCache();

        this.renderBackground(context, mouseX, mouseY, delta);

        drawStageBookmarkTabs(context, mouseX, mouseY);

        EncyclopediaTheme.drawBookOuterFrame(context, this.winX, this.winY, this.winW, this.winH);
        drawTopHeader(context, mouseX, mouseY);

        EncyclopediaTheme.drawParchmentPage(context, this.leftPageX, this.leftPageY, this.leftPageW, this.leftPageH);
        EncyclopediaTheme.drawParchmentPage(context, this.rightPageX, this.rightPageY, this.rightPageW, this.rightPageH);
        EncyclopediaTheme.drawBookSpine(context, this.spineX, this.leftPageY + 2, this.leftPageH - 4);

        if (this.unlockedChapterCount == 0 || !this.chapterUnlocked[this.selectedChapterIdx]) {
            renderLockedWelcomeSpread(context);
        } else {
            StageChapter currentChapter = BossGuideData.CHAPTERS.get(this.selectedChapterIdx);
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

        int total = BossGuideData.getStoryChapterCount();
        String brand = "LON TERRY";
        int brandX = this.winX + 32;
        context.drawText(this.textRenderer, brand, brandX, this.winY + 10, EncyclopediaTheme.GOLD_BRIGHT, false);
        int brandW = this.textRenderer.getWidth(brand);
        String subtitle = " - Guía de Jefes";
        String progress = "Etapas: " + this.unlockedStoryCount + "/" + total;
        int pw = this.textRenderer.getWidth(progress);
        if (brandX + brandW + 4 + this.textRenderer.getWidth(subtitle) < this.closeBtnX - pw - 14) {
            context.drawText(this.textRenderer, subtitle, brandX + brandW + 2, this.winY + 10, EncyclopediaTheme.CREAM_SECONDARY, false);
        }
        context.drawText(this.textRenderer, progress, this.closeBtnX - pw - 10, this.winY + 10, EncyclopediaTheme.CREAM_SECONDARY, false);

        boolean closeHover = mouseX >= this.closeBtnX && mouseX < this.closeBtnX + this.closeBtnW
                && mouseY >= this.closeBtnY && mouseY < this.closeBtnY + this.closeBtnH;
        EncyclopediaTheme.drawMinecraftButton(context, this.closeBtnX, this.closeBtnY, this.closeBtnW, this.closeBtnH, closeHover, ButtonStyle.SCARLET_GOLD);
        int xw = this.textRenderer.getWidth("X");
        context.drawText(this.textRenderer, "X", this.closeBtnX + (this.closeBtnW - xw) / 2, this.closeBtnY + 3, 0xFFFFFFFF, false);
        if (closeHover) {
            this.pendingTooltip = this.closeTooltip;
        }
        this.interactiveBoxes.add(new HitBox(this.closeBtnX, this.closeBtnY, this.closeBtnW, this.closeBtnH, this::close));
    }

    private void drawStageBookmarkTabs(DrawContext context, int mouseX, int mouseY) {
        int tabW = 24;
        boolean compactTabs = this.winH < 276;
        int tabH = compactTabs ? 21 : 24;
        int gap = 3;
        int startY = this.winY + (compactTabs ? 28 : 30);
        int tabX = this.winX - tabW + 3;
        int curY = startY;

        for (int i = 0; i < BossGuideData.CHAPTERS.size(); i++) {
            StageChapter ch = BossGuideData.CHAPTERS.get(i);
            if (ch.alwaysUnlocked()) {
                curY += compactTabs ? 3 : 5;
            }
            int ty = curY;
            boolean unlocked = this.chapterUnlocked[i];
            boolean active = (i == this.selectedChapterIdx) && unlocked;
            boolean hovered = mouseX >= tabX && mouseX < this.winX + 3 && mouseY >= ty && mouseY < ty + tabH;

            EncyclopediaTheme.drawBookmarkTab(context, tabX, ty, tabW, tabH, active, hovered, unlocked);

            if (unlocked) {
                String num = ch.romanNumeral();
                int nw = this.textRenderer.getWidth(num);
                int labelColor = ch.alwaysUnlocked()
                        ? (active ? EncyclopediaTheme.GOLD_BRIGHT : 0xFFE9D5FF)
                        : (active ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY);
                context.drawText(this.textRenderer, num, tabX + 4 + (tabW - 6 - nw) / 2, ty + (tabH - 8) / 2,
                        labelColor, false);
            } else {
                EncyclopediaTheme.drawPixelPadlock(context, tabX + 13, ty + tabH / 2);
            }

            if (hovered) {
                this.pendingTooltip = this.tabTooltips[i];
            }

            final int idx = i;
            this.interactiveBoxes.add(new HitBox(tabX, ty, tabW, tabH, unlocked ? () -> {
                playPageTurn();
                this.selectedChapterIdx = idx;
                this.selectedBossIdx = 0;
                this.selectedAttackIdx = 0;
                this.detailScroll = 0;
                this.leftAttackScroll = 0;
                invalidateTextCache();
            } : null));

            curY += tabH + gap;
        }
    }

    private void renderLockedWelcomeSpread(DrawContext context) {
        context.drawText(this.textRenderer, "Guía de Jefes", this.leftPageX + 12, this.leftPageY + 14, EncyclopediaTheme.INK_TITLE, false);
        context.fill(this.leftPageX + 12, this.leftPageY + 25, this.leftPageX + this.leftPageW - 12, this.leftPageY + 26, EncyclopediaTheme.PARCHMENT_RULE);

        int alcoveW = this.leftPageW - 24;
        int alcoveH = 74;
        EncyclopediaTheme.drawDarkShowcaseAlcove(context, this.leftPageX + 12, this.leftPageY + 32, alcoveW, alcoveH, EncyclopediaTheme.GOLD_MAIN);
        EncyclopediaTheme.drawPixelPadlock(context, this.leftPageX + 12 + alcoveW / 2, this.leftPageY + 32 + alcoveH / 2 - 4);
        String lockMsg = "Aún sin etapas desbloqueadas";
        int lw = this.textRenderer.getWidth(lockMsg);
        context.drawText(this.textRenderer, lockMsg, this.leftPageX + 12 + (alcoveW - lw) / 2, this.leftPageY + 32 + alcoveH - 16, EncyclopediaTheme.GOLD_BRIGHT, false);

        int textY = this.leftPageY + 114;
        for (OrderedText line : this.cachedLockedIntroLines) {
            context.drawText(this.textRenderer, line, this.leftPageX + 12, textY, EncyclopediaTheme.INK_BODY, false);
            textY += 10;
        }

        context.drawText(this.textRenderer, "Cómo se desbloquean", this.rightPageX + 12, this.rightPageY + 14, EncyclopediaTheme.INK_SCARLET, false);
        context.fill(this.rightPageX + 12, this.rightPageY + 25, this.rightPageX + this.rightPageW - 12, this.rightPageY + 26, EncyclopediaTheme.PARCHMENT_RULE);

        int cardY = this.rightPageY + 32;
        EncyclopediaTheme.drawParchmentCard(context, this.rightPageX + 12, cardY, this.rightPageW - 24, 112, false, true);
        int ry = cardY + 10;
        for (OrderedText line : this.cachedLockedHint1Lines) {
            context.drawText(this.textRenderer, line, this.rightPageX + 20, ry, EncyclopediaTheme.INK_TITLE, false);
            ry += 10;
        }
        ry += 6;
        for (OrderedText line : this.cachedLockedHint2Lines) {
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

        context.drawText(this.textRenderer, this.cachedStageHeader, px, curY, EncyclopediaTheme.INK_MUTED, false);
        curY += 11;

        if (chapter.bosses().size() > 1) {
            int btnGap = 4;
            int btnW = (pw - btnGap * (chapter.bosses().size() - 1)) / chapter.bosses().size();
            for (int i = 0; i < chapter.bosses().size(); i++) {
                int bx = px + i * (btnW + btnGap);
                boolean active = (i == this.selectedBossIdx);
                boolean hov = mouseX >= bx && mouseX < bx + btnW && mouseY >= curY && mouseY < curY + 15;
                EncyclopediaTheme.drawMinecraftButton(context, bx, curY, btnW, 15, hov,
                        active ? ButtonStyle.SCARLET_GOLD : ButtonStyle.PARCHMENT);
                String label = i < this.cachedBossBtnLabels.size() ? this.cachedBossBtnLabels.get(i) : "";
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
                    invalidateTextCache();
                }));
            }
            curY += 19;
        }

        int previewBoxSize = this.leftPageH < 240 ? 48 : 54;
        int alcoveBorder = (boss.entityTypeSupplier() == null && chapter.alwaysUnlocked()) ? 0xFFA855F7 : EncyclopediaTheme.GOLD_MAIN;
        EncyclopediaTheme.drawDarkShowcaseAlcove(context, px, curY, previewBoxSize, previewBoxSize, alcoveBorder);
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
        } else if (chapter.alwaysUnlocked()) {
            drawGlitchMysteryEmblem(context, px + 3, curY + 3, previewBoxSize - 6);
        } else {
            EncyclopediaTheme.drawScaledItem(context, this.headerBookIcon, px + previewBoxSize / 2.0F, curY + previewBoxSize / 2.0F, 1.4F);
        }

        int infoX = px + previewBoxSize + 7;
        context.drawText(this.textRenderer, this.cachedBossTitle, infoX, curY + 2, EncyclopediaTheme.INK_TITLE, false);
        context.drawText(this.textRenderer, this.cachedBossMeta, infoX, curY + 13, EncyclopediaTheme.INK_SCARLET, false);

        int gearY = curY + 25;
        int maxGearLines = this.leftPageH < 240 ? 2 : 3;
        int shownGear = Math.min(maxGearLines, this.cachedGearLines.size());
        for (int i = 0; i < shownGear; i++) {
            context.drawText(this.textRenderer, this.cachedGearLines.get(i), infoX, gearY + i * 9, EncyclopediaTheme.INK_BODY, false);
        }
        curY += previewBoxSize + 6;

        // Tarjeta limpia con la clave general del combate (sin truncamientos)
        int maxSummaryLines = this.leftPageH < 250 ? 2 : 3;
        int visibleSummaryLines = Math.min(maxSummaryLines, this.cachedBossSummaryLines.size());
        int summaryBoxH = 18 + visibleSummaryLines * 9;
        EncyclopediaTheme.drawParchmentCard(context, px, curY, pw, summaryBoxH, false, false);
        context.fill(px + 1, curY + 1, px + 3, curY + summaryBoxH - 1, EncyclopediaTheme.GOLD_DEEP);
        context.drawText(this.textRenderer, "CONSEJO PRINCIPAL", px + 7, curY + 4, EncyclopediaTheme.INK_SCARLET, false);
        for (int i = 0; i < visibleSummaryLines; i++) {
            context.drawText(this.textRenderer, this.cachedBossSummaryLines.get(i), px + 7, curY + 15 + i * 9, EncyclopediaTheme.INK_BODY, false);
        }
        curY += summaryBoxH + 6;

        String listHeading = boss.hpLabel() > 0
                ? "Ataques del jefe (" + boss.attacks().size() + ")"
                : "Ataques posibles (" + boss.attacks().size() + ")";
        context.drawText(this.textRenderer, listHeading, px, curY, EncyclopediaTheme.INK_TITLE, false);
        curY += 11;

        int listTop = curY;
        int listBot = this.leftPageY + this.leftPageH - 7;
        int availH = Math.max(18, listBot - listTop);
        int gap = 3;
        int count = boss.attacks().size();
        int rowH = MathHelper.clamp((availH - Math.max(0, count - 1) * gap) / Math.max(1, count), 15, 21);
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

        int itemW = this.leftAttackMaxScroll > 0 ? pw - 7 : pw;
        context.enableScissor(px, listTop, px + pw, listBot);
        try {
            for (int i = 0; i < count; i++) {
                int ry = listTop - this.leftAttackScroll + i * (rowH + gap);
                if (ry + rowH <= listTop || ry >= listBot) {
                    continue;
                }
                boolean active = (i == this.selectedAttackIdx);
                boolean hov = mouseX >= px && mouseX < px + itemW
                        && mouseY >= Math.max(listTop, ry) && mouseY < Math.min(listBot, ry + rowH);
                EncyclopediaTheme.drawParchmentCard(context, px, ry, itemW, rowH, hov, active);

                String rowTitle = i < this.cachedAttackRowTitles.size() ? this.cachedAttackRowTitles.get(i) : "";
                context.drawText(this.textRenderer, rowTitle, px + 7, ry + (rowH - 8) / 2,
                        active ? EncyclopediaTheme.INK_SCARLET : EncyclopediaTheme.INK_TITLE, false);

                String rowTag = i < this.cachedAttackRowTags.size() ? this.cachedAttackRowTags.get(i) : "";
                int rowTagW = i < this.cachedAttackRowTagWidths.size() ? this.cachedAttackRowTagWidths.get(i) : 0;
                if (!rowTag.isEmpty() && rowTagW > 0) {
                    int tagX = px + itemW - rowTagW - 4;
                    int tagY = ry + (rowH - 11) / 2;
                    context.fill(tagX, tagY, tagX + rowTagW, tagY + 11, active ? 0xFF14532D : 0x2613592B);
                    EncyclopediaTheme.drawCenteredScaledText(
                            context, this.textRenderer, rowTag,
                            tagX + rowTagW / 2.0F, tagY + 2.5F, 0.72F,
                            active ? EncyclopediaTheme.EMERALD_BRIGHT : EncyclopediaTheme.EMERALD_DARK, false
                    );
                }

                final int aIdx = i;
                int hitTop = Math.max(listTop, ry);
                int hitBot = Math.min(listBot, ry + rowH);
                this.interactiveBoxes.add(new HitBox(px, hitTop, itemW, hitBot - hitTop, () -> {
                    playPageTurn();
                    this.selectedAttackIdx = aIdx;
                    this.detailScroll = 0;
                    invalidateTextCache();
                }));
            }
        } finally {
            context.disableScissor();
        }
        EncyclopediaTheme.drawParchmentScrollbar(context, px + pw - 4, listTop, availH, this.leftAttackScroll, this.leftAttackMaxScroll, availH);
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

        context.drawText(this.textRenderer, this.cachedAttackCounter, px, curY + 1, EncyclopediaTheme.INK_MUTED, false);
        int pillW = this.cachedDangerBadgeW + 8;
        int pillX = px + pw - pillW;
        context.fill(pillX, curY, pillX + pillW, curY + 11, 0x229E1620);
        context.drawBorder(pillX, curY, pillW, 11, 0x669E1620);
        context.drawText(this.textRenderer, this.cachedDangerBadge, pillX + 4, curY + 2, EncyclopediaTheme.INK_SCARLET, false);
        curY += 13;

        context.drawText(this.textRenderer, this.cachedAttackTitle, px, curY, EncyclopediaTheme.INK_TITLE, false);
        curY += 12;

        // Diagrama táctico amplio como protagonista
        int illuH = MathHelper.clamp(Math.round(this.rightPageH * 0.43F), 86, 144);
        BossAttackIllustrationRenderer.drawDynamicAttackIllustration(
                context, this.textRenderer,
                px, curY, pw, illuH,
                attack.animationKind(), attack.defenseTag(), attack.accentColor(), this.animTimeSec
        );
        curY += illuH + 7;

        // Dos tarjetas limpias: "COMO ES EL ATAQUE" y "COMO DEFENDERSE" + línea de castigo
        int areaTop = curY;
        int areaBot = this.prevBtnY - 6;
        int areaH = Math.max(28, areaBot - areaTop);

        int atkBoxH = 18 + this.cachedAttackDescLines.size() * 10 + 3;
        int defBoxH = 20 + this.cachedAvoidLines.size() * 10 + 4 + this.cachedPunishLines.size() * 10 + 3;
        int totalH = atkBoxH + 6 + defBoxH;
        this.detailMaxScroll = Math.max(0, totalH - areaH);
        this.detailScroll = MathHelper.clamp(this.detailScroll, 0, this.detailMaxScroll);

        int cardW = this.detailMaxScroll > 0 ? pw - 6 : pw;
        context.enableScissor(px, areaTop, px + pw, areaBot);
        try {
            int dy = areaTop - this.detailScroll;

            // Tarjeta 1: Cómo es el ataque
            EncyclopediaTheme.drawParchmentCard(context, px, dy, cardW, atkBoxH, false, false);
            context.fill(px + 1, dy + 1, px + 4, dy + atkBoxH - 1, EncyclopediaTheme.SCARLET_MAIN);
            context.drawText(this.textRenderer, "QUE HACE EL JEFE", px + 8, dy + 4, EncyclopediaTheme.INK_SCARLET, false);
            int ty = dy + 16;
            for (OrderedText line : this.cachedAttackDescLines) {
                context.drawText(this.textRenderer, line, px + 8, ty, EncyclopediaTheme.INK_BODY, false);
                ty += 10;
            }
            dy += atkBoxH + 6;

            // Tarjeta 2: Cómo defenderse + etiqueta rápida + castigo
            EncyclopediaTheme.drawParchmentCard(context, px, dy, cardW, defBoxH, false, false);
            context.fill(px + 1, dy + 1, px + 4, dy + defBoxH - 1, EncyclopediaTheme.EMERALD_MAIN);
            context.drawText(this.textRenderer, "COMO CUIDARTE", px + 8, dy + 5, EncyclopediaTheme.EMERALD_DARK, false);

            if (!this.cachedDefTag.isEmpty() && cardW > 130) {
                int tagX = px + cardW - this.cachedDefTagW - 5;
                int tagY = dy + 3;
                context.fill(tagX, tagY, tagX + this.cachedDefTagW, tagY + 12, 0xFF0D4A27);
                context.drawBorder(tagX, tagY, this.cachedDefTagW, 12, EncyclopediaTheme.EMERALD_MAIN);
                EncyclopediaTheme.drawCenteredScaledText(
                        context, this.textRenderer, this.cachedDefTag,
                        tagX + this.cachedDefTagW / 2.0F, tagY + 3.0F, 0.75F,
                        EncyclopediaTheme.EMERALD_BRIGHT, false
                );
            }

            int ay = dy + 18;
            for (OrderedText line : this.cachedAvoidLines) {
                context.drawText(this.textRenderer, line, px + 8, ay, EncyclopediaTheme.INK_TITLE, false);
                ay += 10;
            }
            context.fill(px + 8, ay + 1, px + cardW - 6, ay + 2, 0x448F6D43);
            ay += 4;
            for (OrderedText line : this.cachedPunishLines) {
                context.drawText(this.textRenderer, line, px + 8, ay, EncyclopediaTheme.INK_MUTED, false);
                ay += 10;
            }
        } finally {
            context.disableScissor();
        }
        EncyclopediaTheme.drawParchmentScrollbar(context, px + pw - 4, areaTop, areaH, this.detailScroll, this.detailMaxScroll, areaH);

        // Barra inferior de navegación limpia
        boolean prevHov = mouseX >= this.prevBtnX && mouseX < this.prevBtnX + this.prevBtnW
                && mouseY >= this.prevBtnY && mouseY < this.prevBtnY + this.prevBtnH;
        EncyclopediaTheme.drawMinecraftButton(context, this.prevBtnX, this.prevBtnY, this.prevBtnW, this.prevBtnH, prevHov, ButtonStyle.WOOD);
        String prevTxt = "Anterior";
        context.drawText(this.textRenderer, prevTxt, this.prevBtnX + (this.prevBtnW - this.textRenderer.getWidth(prevTxt)) / 2,
                this.prevBtnY + 4, EncyclopediaTheme.CREAM_PRIMARY, false);
        this.interactiveBoxes.add(new HitBox(this.prevBtnX, this.prevBtnY, this.prevBtnW, this.prevBtnH, () -> stepAttackPage(-1, chapter)));

        String pageRatio = (this.selectedAttackIdx + 1) + " / " + boss.attacks().size();
        int ratioW = this.textRenderer.getWidth(pageRatio);
        context.drawText(this.textRenderer, pageRatio, this.rightPageX + (this.rightPageW - ratioW) / 2,
                this.prevBtnY + 4, EncyclopediaTheme.INK_MUTED, false);

        boolean nextHov = mouseX >= this.nextBtnX && mouseX < this.nextBtnX + this.nextBtnW
                && mouseY >= this.nextBtnY && mouseY < this.nextBtnY + this.nextBtnH;
        EncyclopediaTheme.drawMinecraftButton(context, this.nextBtnX, this.nextBtnY, this.nextBtnW, this.nextBtnH, nextHov, ButtonStyle.WOOD);
        String nextTxt = "Siguiente";
        context.drawText(this.textRenderer, nextTxt, this.nextBtnX + (this.nextBtnW - this.textRenderer.getWidth(nextTxt)) / 2,
                this.nextBtnY + 4, EncyclopediaTheme.CREAM_PRIMARY, false);
        this.interactiveBoxes.add(new HitBox(this.nextBtnX, this.nextBtnY, this.nextBtnW, this.nextBtnH, () -> stepAttackPage(1, chapter)));
    }

    private void stepAttackPage(int delta, StageChapter chapter) {
        BossChapter currentBoss = chapter.bosses().get(this.selectedBossIdx);
        int nextAttack = this.selectedAttackIdx + delta;
        if (nextAttack >= 0 && nextAttack < currentBoss.attacks().size()) {
            this.selectedAttackIdx = nextAttack;
            this.detailScroll = 0;
            this.ensureSelectionVisible = true;
            invalidateTextCache();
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
        invalidateTextCache();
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

    private void drawGlitchMysteryEmblem(DrawContext context, int x, int y, int size) {
        context.fillGradient(x, y, x + size, y + size, 0xFF1A0B2E, 0xFF0A0514);
        context.drawBorder(x + 2, y + 2, size - 4, size - 4, 0x6600F5FF);
        int phase = Math.round(this.animTimeSec * 4.0F);
        for (int i = 0; i < 4; i++) {
            int barY = y + 6 + ((i * 11 + phase * 3) % Math.max(8, size - 14));
            int barW = 8 + ((i * 7) % Math.max(6, size - 16));
            int barX = x + 4 + (((i * 13 + phase * 5) % Math.max(4, size - barW - 8)));
            int color = (i % 2 == 0) ? 0x5500F5FF : 0x559D1EFF;
            context.fill(barX, barY, barX + barW, barY + 2, color);
        }
        float midX = x + size / 2.0F;
        float symY = y + (size - 16) / 2.0F;
        float jitter = MathHelper.sin(this.animTimeSec * 5.0F) * 0.9F;
        EncyclopediaTheme.drawCenteredScaledText(context, this.textRenderer, "?", midX - 1.0F + jitter, symY, 1.85F, 0x8800F5FF, false);
        EncyclopediaTheme.drawCenteredScaledText(context, this.textRenderer, "?", midX + 1.0F - jitter, symY, 1.85F, 0x88EC4899, false);
        EncyclopediaTheme.drawCenteredScaledText(context, this.textRenderer, "?", midX, symY, 1.85F, 0xFFF5F3FF, false);
    }

    @Nullable
    private LivingEntity getOrCreatePreviewEntity(BossChapter boss) {
        if (this.client == null || this.client.world == null || boss.entityTypeSupplier() == null) {
            return null;
        }
        if (this.cachedEntityWorld != this.client.world) {
            this.entityCache.clear();
            this.cachedEntityWorld = this.client.world;
        }
        EntityType<? extends LivingEntity> type = boss.entityTypeSupplier().get();
        if (type == null) {
            return null;
        }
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
            if (this.chapterUnlocked[this.selectedChapterIdx]) {
                stepAttackPage(1, BossGuideData.CHAPTERS.get(this.selectedChapterIdx));
                return true;
            }
        } else if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_A) {
            if (this.chapterUnlocked[this.selectedChapterIdx]) {
                stepAttackPage(-1, BossGuideData.CHAPTERS.get(this.selectedChapterIdx));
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
