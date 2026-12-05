package pruebano1.modid.client.encyclopedia;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ConfirmLinkScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.Item;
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
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1Client;
import pruebano1.modid.client.ArmandoElOrdenClient;
import pruebano1.modid.client.ClientDailyMissionState;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.DropInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.EffectInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.EntityPreviewConfig;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.ObtainingMethod;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.ObtainingType;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.SlotRef;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.StatInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.StructureFeatureInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.StructureStepInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme.ButtonStyle;
import pruebano1.modid.entity.AntiLonTerryEntity;
import pruebano1.modid.entity.DamaDelAbismoEntity;
import pruebano1.modid.entity.JefriPensteinEntity;
import pruebano1.modid.entity.JoseTorresEntity;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Interfaz gráfica y superposición en cliente. */
public class EncyclopediaScreen extends Screen {

    private static final int SIDEBAR_CARD_GAP = 3;
    private static final int SIDEBAR_SECTION_DIVIDER_H = 14;
    private static final int SIDEBAR_COLLAPSED_W = 18;

    private static EncyclopediaCategory lastCategory = EncyclopediaCategory.ALL;
    @Nullable
    private static String lastSelectedId = null;
    private static boolean sidebarCollapsed = false;

    @Nullable
    private String pendingInitialEntryId;

    private EncyclopediaCategory selectedCategory = lastCategory;
    private String searchQuery = "";
    private List<EncyclopediaEntry> filteredEntries = List.of();
    @Nullable
    private EncyclopediaEntry selectedEntry;
    @Nullable
    private EncyclopediaEntry hoveredGridEntry;

    private TextFieldWidget searchField;

    // Geometría general del libro abierto
    private int winX, winY, winW, winH;
    private final int topBarH = 30;
    private final int bottomBarH = 20;
    private int sidebarX, sidebarY, sidebarW, sidebarH;
    private int centerX, centerY, centerW, centerH;
    private int spineX;
    private int gridX, gridY, gridW, gridH;
    private int detailX, detailY, detailW, detailH;

    // Controles superiores, índice plegable y búsqueda
    private int dailyBtnX, dailyBtnY, dailyBtnW, dailyBtnH;
    private int progressionBtnX, progressionBtnY, progressionBtnW, progressionBtnH;
    private int closeBtnX, closeBtnY, closeBtnW, closeBtnH;
    private int sidebarToggleX, sidebarToggleY, sidebarToggleW, sidebarToggleH;
    private int searchBoxX, searchBoxY, searchBoxW, searchBoxH;
    private int clearSearchX, clearSearchY, clearSearchSize;

    // Estado de desplazamiento (scroll)
    private int sidebarScroll = 0;
    private int sidebarMaxScroll = 0;
    private int gridScroll = 0;
    private int gridMaxScroll = 0;
    private int detailScroll = 0;
    private int detailMaxScroll = 0;

    // Animaciones suaves al pasar el cursor
    private final Map<String, Float> gridHoverAnim = new HashMap<>();
    private final Map<EncyclopediaCategory, Float> sidebarHoverAnim = new HashMap<>();
    private float itemShowcaseHoverAnim = 0.0F;

    // Cachés por sesión de pantalla para evitar trabajo repetido por frame
    private final Map<Item, ItemStack> plainStackCache = new HashMap<>();
    private final Map<Object, List<OrderedText>> cachedWrappedLines = new HashMap<>();
    @Nullable
    private String cachedWrapEntryId = null;
    private int cachedWrapWidth = -1;
    private boolean cachedWrapLocked = false;
    private final List<GridSlotDraw> deferredHoveredDraws = new ArrayList<>();
    private final List<GridItemBatchDraw> batchUnlockedItems = new ArrayList<>();
    private final List<GridItemBatchDraw> batchLockedItems = new ArrayList<>();
    private final List<GridSlotDraw> batchEntitySlots = new ArrayList<>();

    // Vista previa 3D de entidades
    private final Map<EntityType<?>, LivingEntity> entityCache = new HashMap<>();
    @Nullable
    private net.minecraft.client.world.ClientWorld cachedEntityWorld = null;
    private final Vector3f scratchPreviewTranslation = new Vector3f();
    private final ItemStack headerBookIcon = new ItemStack(Items.WRITABLE_BOOK);
    private final ItemStack searchSpyglassIcon = new ItemStack(Items.SPYGLASS);
    private final ItemStack mysteryCompassIcon = new ItemStack(Items.COMPASS);
    private final ItemStack mysteryMapIcon = new ItemStack(Items.FILLED_MAP);
    private final ItemStack mysteryLupaIcon = new ItemStack(ModItem.LUPA);
    private float previewYawDeg = 20.0F;
    private float previewPitchDeg = 8.0F;
    private boolean autoRotate3D = true;
    private boolean jefriDevilModePreview = false;
    private boolean draggingStage3D = false;
    private int stageBoxX, stageBoxY, stageBoxW, stageBoxH;

    private float animTimeSec = 0.0F;
    private int currentMouseX = 0;
    private int currentMouseY = 0;
    @Nullable
    private ItemStack pendingTooltipStack = null;
    @Nullable
    private List<Text> pendingTooltipLines = null;

    private final List<HitTarget> detailTargets = new ArrayList<>();
    private final List<HitTarget> socialTargets = new ArrayList<>();

    private record SocialLink(String label, String url, int accentColor) {
    }

    private static final List<SocialLink> SOCIAL_LINKS = List.of(
            new SocialLink("Instagram", "https://www.instagram.com/milokgms?srtk=MXNlOHRmMjlqNWltaA==", 0xFFC2255C),
            new SocialLink("Canal Lon Terry", "https://whatsapp.com/channel/0029Vaz9S5VIiRowWW7Zwy2b", 0xFF1E8E48),
            new SocialLink("Canal Milofans", "https://whatsapp.com/channel/0029Vb7yf8e8fewuDpPhlO1b", 0xFF1E8E48)
    );

    private record HitTarget(
            int x, int y, int w, int h,
            @Nullable Runnable onClick,
            @Nullable ItemStack tooltipStack,
            @Nullable List<Text> customTooltip
    ) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private record GridSlotDraw(
            EncyclopediaEntry entry,
            int x,
            int y,
            int size,
            float hoverAnim,
            boolean selected,
            boolean spoilerLocked
    ) {
    }

    private record GridItemBatchDraw(
            ItemStack stack,
            float cx,
            float cy,
            float scale,
            int padlockX,
            int padlockY
    ) {
    }

    private record GridHeaderLayout(String title, @Nullable DungeonStage stage, int y) {
    }

    private record GridSlotLayout(EncyclopediaEntry entry, int x, int y) {
    }

    private final List<GridHeaderLayout> gridHeaders = new ArrayList<>();
    private final List<GridSlotLayout> gridSlots = new ArrayList<>();
    private int gridContentH = 0;

    public EncyclopediaScreen() {
        this(null);
    }

    public EncyclopediaScreen(@Nullable String initialEntryId) {
        super(Text.literal("Enciclopedia Lon Terry"));
        this.pendingInitialEntryId = initialEntryId;
    }

    @Override
    public boolean shouldPause() {
        return true;
    }

    @Override
    protected void init() {
        super.init();
        computeLayout();

        String prevText = this.searchField != null ? this.searchField.getText() : this.searchQuery;
        this.searchField = new TextFieldWidget(
                this.textRenderer,
                searchBoxX + 18,
                searchBoxY + (searchBoxH - 8) / 2,
                Math.max(40, searchBoxW - 34),
                12,
                Text.literal("Buscar en el códice")
        );
        this.searchField.setMaxLength(48);
        this.searchField.setDrawsBackground(false);
        this.searchField.setEditableColor(EncyclopediaTheme.INK_TITLE);
        this.searchField.setPlaceholder(Text.literal("Buscar en el códice...").withColor(EncyclopediaTheme.INK_MUTED));
        if ((Object) this.searchField instanceof pruebano1.modid.client.TextFieldShadowAccess access) {
            access.pruebano1$setTextShadow(false);
        }
        this.searchField.setText(prevText);
        this.searchField.setChangedListener(text -> {
            this.searchQuery = text;
            this.gridScroll = 0;
            refreshFilteredEntries(false);
        });
        addSelectableChild(this.searchField);

        if (this.pendingInitialEntryId != null) {
            String target = this.pendingInitialEntryId;
            this.pendingInitialEntryId = null;
            navigateToEntryId(target);
        } else {
            refreshFilteredEntries(true);
        }
    }

    private void computeLayout() {
        int marginX = width >= 680 ? 12 : 6;
        int marginY = height >= 400 ? 10 : 6;
        this.winW = Math.min(width - marginX * 2, 1080);
        this.winH = Math.min(height - marginY * 2, 640);
        this.winX = (width - winW) / 2;
        this.winY = (height - winH) / 2;

        this.closeBtnW = 62;
        this.closeBtnH = 18;
        this.closeBtnX = winX + winW - closeBtnW - 12;
        this.closeBtnY = winY + (topBarH - closeBtnH) / 2 + 2;

        this.progressionBtnW = winW >= 620 ? 172 : 124;
        this.progressionBtnH = 18;
        this.progressionBtnX = closeBtnX - progressionBtnW - 8;
        this.progressionBtnY = closeBtnY;

        this.dailyBtnW = winW >= 680 ? 128 : 96;
        this.dailyBtnH = 18;
        this.dailyBtnX = progressionBtnX - dailyBtnW - 6;
        this.dailyBtnY = closeBtnY;

        int bodyY = winY + topBarH + 2;
        int bodyH = winH - topBarH - bottomBarH - 6;

        this.sidebarX = winX + 8;
        this.sidebarY = bodyY;
        this.sidebarH = bodyH;
        if (sidebarCollapsed) {
            this.sidebarW = SIDEBAR_COLLAPSED_W;
            this.sidebarToggleX = sidebarX;
            this.sidebarToggleY = sidebarY;
            this.sidebarToggleW = sidebarW;
            this.sidebarToggleH = sidebarH;
        } else {
            this.sidebarW = MathHelper.clamp((int) (winW * 0.12F), 70, 90);
            this.sidebarToggleX = sidebarX + 3;
            this.sidebarToggleY = sidebarY + 2;
            this.sidebarToggleW = sidebarW - 6;
            this.sidebarToggleH = 14;
        }

        int pagesLeft = sidebarX + sidebarW + 4;
        int pagesRight = winX + winW - 9;
        int pagesTotalW = pagesRight - pagesLeft;

        this.centerW = MathHelper.clamp((int) (pagesTotalW * 0.44F), 172, 460);
        this.centerX = pagesLeft;
        this.centerY = bodyY;
        this.centerH = bodyH;

        this.spineX = centerX + centerW + 3;

        this.detailX = spineX + 4;
        this.detailY = bodyY;
        this.detailW = pagesRight - detailX;
        this.detailH = bodyH;

        this.searchBoxX = centerX + 10;
        this.searchBoxY = centerY + 47;
        this.searchBoxW = centerW - 20;
        this.searchBoxH = 18;
        this.clearSearchSize = 14;
        this.clearSearchX = searchBoxX + searchBoxW - clearSearchSize - 2;
        this.clearSearchY = searchBoxY + (searchBoxH - clearSearchSize) / 2;

        if (this.searchField != null) {
            this.searchField.setX(searchBoxX + 18);
            this.searchField.setY(searchBoxY + (searchBoxH - 8) / 2);
            this.searchField.setWidth(Math.max(40, searchBoxW - 34));
        }

        this.gridX = centerX + 10;
        this.gridY = searchBoxY + searchBoxH + 6;
        this.gridW = centerW - 20;
        this.gridH = centerY + centerH - gridY - 8;
        rebuildGridLayout();
    }

    private void toggleSidebar() {
        sidebarCollapsed = !sidebarCollapsed;
        playBookTurnSound();
        computeLayout();
        ensureSelectedVisibleInGrid();
    }

    private void openDungeonProgressionMap() {
        playBookTurnSound();
        if (this.client != null) {
            this.client.setScreen(new DungeonProgressionScreen(this));
        }
    }

    private void openDailyMissionsScreen() {
        playBookTurnSound();
        if (this.client != null) {
            this.client.setScreen(new DailyMissionScreen(this));
        }
    }

    private void playBookTurnSound() {
        if (this.client != null) {
            this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.0F));
        }
    }

    private void refreshFilteredEntries(boolean tryRestoreLast) {
        this.filteredEntries = EncyclopediaRegistry.filter(this.selectedCategory, this.searchQuery);
        rebuildGridLayout();
        if (this.filteredEntries.isEmpty()) {
            this.selectedEntry = null;
            return;
        }

        if (tryRestoreLast && lastSelectedId != null) {
            for (EncyclopediaEntry entry : filteredEntries) {
                if (entry.getId().equals(lastSelectedId)) {
                    selectEntry(entry, false);
                    return;
                }
            }
        }

        if (this.selectedEntry != null && this.filteredEntries.contains(this.selectedEntry)) {
            return;
        }
        selectEntry(this.filteredEntries.get(0), false);
    }

    private void selectCategory(EncyclopediaCategory category) {
        if (this.selectedCategory != category) {
            playBookTurnSound();
        }
        this.selectedCategory = category;
        lastCategory = category;
        this.gridScroll = 0;
        refreshFilteredEntries(false);
    }

    private void selectEntry(@Nullable EncyclopediaEntry entry, boolean resetDetailScroll) {
        if (entry == null) {
            return;
        }
        this.selectedEntry = entry;
        lastSelectedId = entry.getId();
        if (resetDetailScroll) {
            this.detailScroll = 0;
        }
        EntityPreviewConfig preview = entry.getEntityPreview();
        if (preview != null) {
            this.previewYawDeg = preview.defaultYawDeg();
            this.previewPitchDeg = preview.defaultPitchDeg();
            if (!preview.supportsDevilMode()) {
                this.jefriDevilModePreview = false;
            }
        }
    }

    private static boolean isHiddenEntry(@Nullable String targetId) {
        if (targetId == null || targetId.isEmpty()) {
            return false;
        }
        EncyclopediaEntry rel = EncyclopediaRegistry.getById(targetId);
        return rel != null && rel.isHiddenUntilDiscovered() && !ClientDungeonProgression.isEntryUnlocked(rel);
    }

    private void navigateToEntryId(@Nullable String targetId) {
        if (targetId == null || isHiddenEntry(targetId)) {
            return;
        }
        EncyclopediaEntry target = EncyclopediaRegistry.getById(targetId);
        if (target == null) {
            return;
        }
        if (!target.belongsTo(this.selectedCategory)) {
            if (target.belongsTo(EncyclopediaCategory.STRUCTURES)) {
                this.selectedCategory = EncyclopediaCategory.STRUCTURES;
                lastCategory = EncyclopediaCategory.STRUCTURES;
            } else if (target.getCategory() == EncyclopediaCategory.EXPLORATION) {
                this.selectedCategory = EncyclopediaCategory.EXPLORATION;
                lastCategory = EncyclopediaCategory.EXPLORATION;
            } else {
                this.selectedCategory = EncyclopediaCategory.ALL;
                lastCategory = EncyclopediaCategory.ALL;
            }
        }
        if (this.searchField != null && !this.searchQuery.isEmpty()) {
            this.searchQuery = "";
            this.searchField.setText("");
        }
        this.filteredEntries = EncyclopediaRegistry.filter(this.selectedCategory, "");
        rebuildGridLayout();
        selectEntry(target, true);
        ensureSelectedVisibleInGrid();
    }

    private void rebuildGridLayout() {
        this.gridHeaders.clear();
        this.gridSlots.clear();
        this.gridContentH = 0;
        if (this.filteredEntries.isEmpty() || this.gridW <= 0) {
            this.gridMaxScroll = 0;
            this.gridScroll = 0;
            return;
        }

        int slotSize = getSlotSize();
        int slotGap = getSlotGap();
        int cols = getGridColumns();
        boolean showStageHeaders = (this.selectedCategory == EncyclopediaCategory.ALL && this.searchQuery.isEmpty());

        int curY = 0;
        int col = 0;
        int currentGroup = Integer.MIN_VALUE;

        for (EncyclopediaEntry entry : this.filteredEntries) {
            DungeonStage st = entry.getStage();
            int groupKey = st == null ? -1 : st.ordinal();
            if (showStageHeaders && groupKey != currentGroup) {
                if (col > 0) {
                    curY += slotSize + slotGap;
                    col = 0;
                }
                if (currentGroup != Integer.MIN_VALUE) {
                    curY += 6;
                }
                currentGroup = groupKey;
                this.gridHeaders.add(new GridHeaderLayout(formatStageHeaderTitle(st), st, curY));
                curY += 18;
            }
            int sx = this.gridX + col * (slotSize + slotGap);
            this.gridSlots.add(new GridSlotLayout(entry, sx, curY));
            col++;
            if (col >= cols) {
                col = 0;
                curY += slotSize + slotGap;
            }
        }
        if (col > 0) {
            curY += slotSize;
        } else if (curY > 0) {
            curY -= slotGap;
        }

        this.gridContentH = Math.max(0, curY);
        this.gridMaxScroll = Math.max(0, this.gridContentH - this.gridH);
        this.gridScroll = MathHelper.clamp(this.gridScroll, 0, this.gridMaxScroll);
    }

    private static String formatStageHeaderTitle(@Nullable DungeonStage stage) {
        if (stage == null) {
            return "INICIO";
        }
        return switch (stage) {
            case ISLA_PENSTEIN -> "ETAPA I · OBJETIVO: JEFRI PENSTEIN";
            case CASA_JOSE_TORRES -> "ETAPA II · OBJETIVO: JOSÉ TORRES";
            case CASA_BLANCA -> "ETAPA III · OBJETIVO: CHARLIE KIRK";
            case PALACIO_NACIONAL -> "ETAPA IV · EL PALACIO NACIONAL";
            case CISTERNA -> "ETAPA V · OBJETIVO: DEBANI";
            case ANTI_LON_TERRY -> "ETAPA VI · ANTI-LON TERRY";
        };
    }

    private void ensureSelectedVisibleInGrid() {
        if (selectedEntry == null || gridSlots.isEmpty()) {
            return;
        }
        int slotSize = getSlotSize();
        for (GridSlotLayout slot : gridSlots) {
            if (slot.entry().equals(selectedEntry)) {
                int slotTop = slot.y();
                int slotBottom = slotTop + slotSize;
                if (slotTop < gridScroll) {
                    gridScroll = Math.max(0, slotTop - 20);
                } else if (slotBottom > gridScroll + gridH) {
                    gridScroll = slotBottom - gridH;
                }
                gridScroll = MathHelper.clamp(gridScroll, 0, Math.max(0, gridMaxScroll));
                return;
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (selectedEntry != null && selectedEntry.isEntityEntry()) {
            if (autoRotate3D && !draggingStage3D) {
                previewYawDeg = (previewYawDeg + 1.15F) % 360.0F;
            }
            EntityPreviewConfig preview = selectedEntry.getEntityPreview();
            if (preview != null && client != null && client.world != null) {
                LivingEntity selectedEntity = entityCache.get(preview.entityTypeSupplier().get());
                if (selectedEntity != null) {
                    selectedEntity.age++;
                }
            }
        }
    }

    @Override
    public void removed() {
        this.entityCache.clear();
        this.cachedEntityWorld = null;
        this.plainStackCache.clear();
        this.cachedWrappedLines.clear();
        this.cachedWrapEntryId = null;
        this.deferredHoveredDraws.clear();
        this.batchUnlockedItems.clear();
        this.batchLockedItems.clear();
        this.batchEntitySlots.clear();
        com.mojang.blaze3d.systems.RenderSystem.disableScissor();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        super.removed();
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fillGradient(0, 0, this.width, this.height, 0xCC120A06, 0xE60B0604);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.animTimeSec += delta / 20.0F;
        this.currentMouseX = mouseX;
        this.currentMouseY = mouseY;
        this.pendingTooltipStack = null;
        this.pendingTooltipLines = null;
        this.hoveredGridEntry = null;
        this.stageBoxW = 0;

        this.renderBackground(context, mouseX, mouseY, delta);

        // Sección auxiliar
        EncyclopediaTheme.drawBookOuterFrame(context, winX, winY, winW, winH);

        renderTopBar(context, mouseX, mouseY);
        renderSidebar(context, mouseX, mouseY, delta);
        renderCenterPage(context, mouseX, mouseY, delta);
        EncyclopediaTheme.drawBookSpine(context, spineX, centerY, centerH);
        renderDetailPage(context, mouseX, mouseY, delta);
        renderBottomBar(context);

        if (pendingTooltipStack != null && !pendingTooltipStack.isEmpty()) {
            context.drawItemTooltip(this.textRenderer, pendingTooltipStack, mouseX, mouseY);
        } else if (pendingTooltipLines != null && !pendingTooltipLines.isEmpty()) {
            context.drawTooltip(this.textRenderer, pendingTooltipLines, mouseX, mouseY);
        } else if (hoveredGridEntry != null) {
            renderGridEntryTooltip(context, hoveredGridEntry, mouseX, mouseY);
        }
    }

    private void renderTopBar(DrawContext context, int mouseX, int mouseY) {
        EncyclopediaTheme.drawScaledItem(context, this.headerBookIcon, winX + 22, winY + 17.0F, 1.05F);
        Text brandText = Text.literal("LON TERRY");
        int brandX = winX + 35;
        context.drawText(this.textRenderer, brandText, brandX, winY + 11, EncyclopediaTheme.GOLD_BRIGHT, false);
        int brandW = this.textRenderer.getWidth(brandText);
        String topSub = selectedCategory == EncyclopediaCategory.STRUCTURES
                ? "· Códice de Estructuras"
                : "· Códice & Enciclopedia";
        if (brandX + brandW + 8 + this.textRenderer.getWidth(topSub) < dailyBtnX - 10) {
            context.drawText(this.textRenderer, topSub, brandX + brandW + 6, winY + 11, EncyclopediaTheme.CREAM_SECONDARY, false);
        }

        // Botón destacado: Misiones Diarias
        boolean hoverDaily = isOver(mouseX, mouseY, dailyBtnX, dailyBtnY, dailyBtnW, dailyBtnH);
        boolean dailyReady = ClientDailyMissionState.isReadyToClaim();
        EncyclopediaTheme.drawMinecraftButton(
                context, dailyBtnX, dailyBtnY, dailyBtnW, dailyBtnH,
                hoverDaily, dailyReady ? ButtonStyle.EMERALD : ButtonStyle.PARCHMENT
        );
        String dailyLabel = dailyBtnW >= 120
                ? (dailyReady ? "★ MISIONES DIARIAS" : "MISIONES DIARIAS")
                : (dailyReady ? "★ DIARIAS" : "DIARIAS");
        int dailyTextColor = dailyReady
                ? (hoverDaily ? EncyclopediaTheme.GOLD_BRIGHT : 0xFFFFFFFF)
                : (hoverDaily ? EncyclopediaTheme.INK_SCARLET : EncyclopediaTheme.INK_TITLE);
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, dailyLabel,
                dailyBtnX + dailyBtnW / 2.0F, dailyBtnY + 5.0F, 0.84F,
                dailyTextColor, false
        );
        if (hoverDaily) {
            this.pendingTooltipLines = List.of(
                    Text.literal("Misiones Diarias").formatted(Formatting.GOLD),
                    Text.literal(dailyReady
                            ? "Lista para reclamar afuera de la Torre ADN del Lobby"
                            : "Consulta tu misión diaria actual y tus recompensas").formatted(dailyReady ? Formatting.GREEN : Formatting.YELLOW)
            );
        }

        // Botón destacado: Progresión de Dungeons
        boolean hoverProg = isOver(mouseX, mouseY, progressionBtnX, progressionBtnY, progressionBtnW, progressionBtnH);
        EncyclopediaTheme.drawMinecraftButton(
                context, progressionBtnX, progressionBtnY, progressionBtnW, progressionBtnH,
                hoverProg, ButtonStyle.SCARLET_GOLD
        );
        int comp = ClientDungeonProgression.getCompletedCount();
        int tot = ClientDungeonProgression.getTotalImplementedDungeons();
        String progLabel = progressionBtnW >= 165
                ? "PROGRESIÓN DUNGEONS (" + comp + "/" + tot + ")"
                : "PROGRESIÓN (" + comp + "/" + tot + ")";
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, progLabel,
                progressionBtnX + progressionBtnW / 2.0F, progressionBtnY + 5.0F, 0.86F,
                hoverProg ? EncyclopediaTheme.GOLD_BRIGHT : 0xFFFFFFFF, false
        );
        if (hoverProg) {
            this.pendingTooltipLines = List.of(
                    Text.literal("Mapa de Progresión de Dungeons").formatted(Formatting.GOLD),
                    Text.literal("Visualiza el orden de etapas, subjefes y tu avance").formatted(Formatting.YELLOW)
            );
        }

        // Botón Cerrar
        boolean hoverClose = isOver(mouseX, mouseY, closeBtnX, closeBtnY, closeBtnW, closeBtnH);
        EncyclopediaTheme.drawMinecraftButton(context, closeBtnX, closeBtnY, closeBtnW, closeBtnH, hoverClose, ButtonStyle.WOOD);
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, "× Cerrar",
                closeBtnX + closeBtnW / 2.0F, closeBtnY + 5.0F, 0.90F,
                hoverClose ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY, false
        );
    }

    private void renderBottomBar(DrawContext context) {
        int barY = winY + winH - bottomBarH + 1;
        this.socialTargets.clear();
        int rightCursor = winX + winW - 14;

        if (winW > 460) {
            for (int i = SOCIAL_LINKS.size() - 1; i >= 0; i--) {
                SocialLink link = SOCIAL_LINKS.get(i);
                int btnW = this.textRenderer.getWidth(link.label()) + 12;
                int btnH = 13;
                int btnX = rightCursor - btnW;
                int btnY = barY + 2;
                boolean hovered = isOver(this.currentMouseX, this.currentMouseY, btnX, btnY, btnW, btnH);
                EncyclopediaTheme.drawMinecraftButton(context, btnX, btnY, btnW, btnH, hovered, ButtonStyle.PARCHMENT);
                context.drawText(
                        this.textRenderer, link.label(), btnX + 6, btnY + 3,
                        hovered ? EncyclopediaTheme.INK_SCARLET : link.accentColor(), false
                );
                this.socialTargets.add(new HitTarget(
                        btnX, btnY, btnW, btnH,
                        () -> ConfirmLinkScreen.open(this, link.url()),
                        null,
                        List.of(Text.literal(link.label()), Text.literal("Clic para abrir enlace").formatted(Formatting.GRAY))
                ));
                if (hovered) {
                    this.pendingTooltipLines = List.of(
                            Text.literal(link.label()).formatted(Formatting.GOLD),
                            Text.literal("Clic para abrir en el navegador").formatted(Formatting.YELLOW)
                    );
                }
                rightCursor = btnX - 5;
            }
        }

        StringBuilder hints = new StringBuilder("[G] Cerrar   [Tab] Índice   [P] Progresión   [Flechas] Navegar");
        if (selectedEntry != null && selectedEntry.isEntityEntry()) {
            hints.append("   [Arrastrar] Rotar");
        }
        String hintStr = hints.toString();
        int maxHintW = Math.max(80, rightCursor - (winX + 18));
        if (this.textRenderer.getWidth(hintStr) > maxHintW) {
            hintStr = "[G] Cerrar · [Tab] Índice · [P] Progresión";
            if (this.textRenderer.getWidth(hintStr) > maxHintW) {
                hintStr = "[G] Cerrar · [P] Progresión";
            }
        }
        context.drawText(this.textRenderer, hintStr, winX + 14, barY + 4, EncyclopediaTheme.CREAM_SECONDARY, false);
    }

    private void renderSidebar(DrawContext context, int mouseX, int mouseY, float delta) {
        boolean hoverToggle = isOver(mouseX, mouseY, sidebarToggleX, sidebarToggleY, sidebarToggleW, sidebarToggleH);

        if (sidebarCollapsed) {
            context.fill(sidebarX, sidebarY, sidebarX + sidebarW, sidebarY + sidebarH,
                    hoverToggle ? EncyclopediaTheme.WOOD_BASE : EncyclopediaTheme.WOOD_SHADOW);
            context.drawBorder(sidebarX, sidebarY, sidebarW, sidebarH,
                    hoverToggle ? EncyclopediaTheme.GOLD_MAIN : EncyclopediaTheme.GOLD_DARK);
            context.fill(sidebarX + sidebarW - 2, sidebarY + 2, sidebarX + sidebarW - 1, sidebarY + sidebarH - 2,
                    hoverToggle ? EncyclopediaTheme.SCARLET_BRIGHT : EncyclopediaTheme.SCARLET_MAIN);

            EncyclopediaTheme.drawCenteredScaledText(
                    context, this.textRenderer, "»",
                    sidebarX + sidebarW / 2.0F, sidebarY + 6, 0.90F,
                    hoverToggle ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY, false
            );

            EncyclopediaTheme.drawScaledItem(
                    context, selectedCategory.getIcon(),
                    sidebarX + sidebarW / 2.0F, sidebarY + 24.0F, 0.72F
            );

            String[] letters = {"Í", "N", "D", "I", "C", "E"};
            int textStartY = Math.max(sidebarY + 38, sidebarY + (sidebarH - letters.length * 10) / 2);
            for (int i = 0; i < letters.length; i++) {
                int ly = textStartY + i * 10;
                if (ly + 8 > sidebarY + sidebarH - 4) {
                    break;
                }
                EncyclopediaTheme.drawCenteredScaledText(
                        context, this.textRenderer, letters[i],
                        sidebarX + sidebarW / 2.0F, ly, 0.78F,
                        hoverToggle ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_SECONDARY, false
                );
            }

            if (hoverToggle) {
                this.pendingTooltipLines = List.of(
                        Text.literal("Mostrar índice").formatted(Formatting.GOLD),
                        Text.literal("Categoría actual: " + selectedCategory.getHeaderTitle()).formatted(Formatting.YELLOW),
                        Text.literal("Clic o [Tab] para desplegar").formatted(Formatting.GRAY)
                );
            }
            return;
        }

        // Canal interior de cuero/madera oscura para los separadores del libro
        context.fill(sidebarX, sidebarY, sidebarX + sidebarW, sidebarY + sidebarH, EncyclopediaTheme.WOOD_SHADOW);
        context.drawBorder(sidebarX, sidebarY, sidebarW, sidebarH, EncyclopediaTheme.GOLD_DARK);

        EncyclopediaTheme.drawMinecraftButton(
                context, sidebarToggleX, sidebarToggleY, sidebarToggleW, sidebarToggleH,
                hoverToggle, ButtonStyle.WOOD
        );
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, "« ÍNDICE",
                sidebarToggleX + sidebarToggleW / 2.0F, sidebarToggleY + 3.5F, 0.78F,
                hoverToggle ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY, false
        );
        if (hoverToggle) {
            this.pendingTooltipLines = List.of(
                    Text.literal("Ocultar índice").formatted(Formatting.GOLD),
                    Text.literal("Clic o [Tab] para contraer").formatted(Formatting.GRAY)
            );
        }

        int listTop = sidebarY + 18;
        int listBottom = sidebarY + sidebarH - 4;
        EncyclopediaCategory[] cats = EncyclopediaCategory.values();
        int cardH = getSidebarCardHeight();
        int totalH = getSidebarTotalHeight(cats, cardH);
        this.sidebarMaxScroll = Math.max(0, totalH - (listBottom - listTop));
        this.sidebarScroll = MathHelper.clamp(this.sidebarScroll, 0, this.sidebarMaxScroll);

        context.enableScissor(sidebarX + 1, listTop, sidebarX + sidebarW - 1, listBottom);
        try {
            int cardW = sidebarW - 10;
            int cardX = sidebarX + 5;
            float hoverStep = Math.min(1.0F, delta * 0.45F);

            for (int i = 0; i < cats.length; i++) {
                EncyclopediaCategory cat = cats[i];
                int cy = listTop + getSidebarCardTop(cats, i, cardH) - sidebarScroll;

                if (cat.isSeparateSection() && i > 0 && !cats[i - 1].isSeparateSection()) {
                    int divY = cy - SIDEBAR_SECTION_DIVIDER_H;
                    context.fill(cardX + 2, divY + 3, cardX + cardW - 2, divY + 4, EncyclopediaTheme.GOLD_DARK);
                    EncyclopediaTheme.drawCenteredScaledText(
                            context, this.textRenderer, "MUNDO",
                            cardX + cardW / 2.0F, divY + 6, 0.72F, EncyclopediaTheme.GOLD_BRIGHT, false
                    );
                }

                if (cy + cardH < listTop || cy > listBottom) {
                    continue;
                }
                boolean active = (cat == selectedCategory);
                boolean hover = mouseY >= listTop && mouseY < listBottom && isOver(mouseX, mouseY, cardX, cy, cardW, cardH);

                float prevAnim = sidebarHoverAnim.getOrDefault(cat, 0.0F);
                float hoverAnim = MathHelper.lerp(hoverStep, prevAnim, hover ? 1.0F : 0.0F);
                sidebarHoverAnim.put(cat, hoverAnim);

                EncyclopediaTheme.drawBookmarkTab(context, cardX, cy, cardW, cardH, active, hover, cat.isSeparateSection());

                float baseIconScale = cardH >= 30 ? 0.90F : 0.74F;
                float iconScale = baseIconScale * (1.0F + 0.20F * hoverAnim);
                EncyclopediaTheme.drawScaledItem(context, cat.getIcon(), cardX + cardW / 2.0F + 1.0F, cy + cardH * 0.36F, iconScale);

                float labelScale = Math.min(cardH >= 30 ? 0.74F : 0.66F, (cardW - 8.0F) / Math.max(1.0F, textRenderer.getWidth(cat.getShortLabel())));
                EncyclopediaTheme.drawCenteredScaledText(
                        context, this.textRenderer,
                        cat.getShortLabel(),
                        cardX + cardW / 2.0F + 1.0F,
                        cy + cardH * 0.68F,
                        Math.max(0.54F, labelScale),
                        active ? EncyclopediaTheme.GOLD_BRIGHT : (hover ? EncyclopediaTheme.CREAM_PRIMARY : EncyclopediaTheme.CREAM_SECONDARY),
                        false
                );
            }
        } finally {
            context.disableScissor();
        }

        if (sidebarMaxScroll > 0) {
            EncyclopediaTheme.drawParchmentScrollbar(context, sidebarX + sidebarW - 5, listTop, listBottom - listTop, sidebarScroll, sidebarMaxScroll, listBottom - listTop);
        }
    }

    private int getSidebarCardHeight() {
        int listH = Math.max(120, (sidebarY + sidebarH - 4) - (sidebarY + 18));
        EncyclopediaCategory[] cats = EncyclopediaCategory.values();
        int fitH = (listH - SIDEBAR_SECTION_DIVIDER_H - (cats.length - 1) * SIDEBAR_CARD_GAP) / cats.length;
        return MathHelper.clamp(fitH, 25, 34);
    }

    private int getSidebarCardTop(EncyclopediaCategory[] cats, int index, int cardH) {
        int y = 0;
        for (int i = 0; i < index; i++) {
            y += cardH + SIDEBAR_CARD_GAP;
        }
        if (cats[index].isSeparateSection()) {
            y += SIDEBAR_SECTION_DIVIDER_H;
        }
        return y;
    }

    private int getSidebarTotalHeight(EncyclopediaCategory[] cats, int cardH) {
        if (cats.length == 0) {
            return 0;
        }
        return getSidebarCardTop(cats, cats.length - 1, cardH) + cardH;
    }

    private void renderCenterPage(DrawContext context, int mouseX, int mouseY, float delta) {
        EncyclopediaTheme.drawParchmentPage(context, centerX, centerY, centerW, centerH);

        context.drawText(
                this.textRenderer,
                selectedCategory.getHeaderTitle().toUpperCase(),
                centerX + 10, centerY + 8, EncyclopediaTheme.INK_TITLE, false
        );
        String countText = filteredEntries.size() + (selectedCategory == EncyclopediaCategory.STRUCTURES
                ? (filteredEntries.size() == 1 ? " lugar" : " lugares")
                : " entradas");
        int cw = this.textRenderer.getWidth(countText);
        if (centerX + 28 + this.textRenderer.getWidth(selectedCategory.getHeaderTitle().toUpperCase()) < centerX + centerW - cw - 12) {
            context.drawText(this.textRenderer, countText, centerX + centerW - cw - 10, centerY + 8, EncyclopediaTheme.INK_MUTED, false);
        }

        // Barra legible de porcentaje individual de progreso del códice y exploración
        int barX = centerX + 10;
        int barY = centerY + 20;
        int barW = centerW - 20;
        int barH = 22;
        boolean exploreMode = (selectedCategory == EncyclopediaCategory.EXPLORATION);
        int expDisc = ClientDungeonProgression.getExplorationDiscoveredCount();
        int expTot = ClientDungeonProgression.getExplorationTotalCount();
        int expPct = ClientDungeonProgression.getExplorationPercent();
        int tier = ClientDungeonProgression.getPersonalBuffTier();
        int codexPct = ClientDungeonProgression.getCodexPercent();
        int codexDisc = ClientDungeonProgression.getCodexDiscoveredCount();
        int codexTot = ClientDungeonProgression.getCodexTotalCount();
        int barPct = exploreMode ? expPct : codexPct;
        int fillW = MathHelper.clamp((int) ((barW - 2) * (barPct / 100.0F)), 0, Math.max(0, barW - 2));

        context.fill(barX, barY, barX + barW, barY + barH, 0xFF281910);
        if (fillW > 0) {
            int fillColor = exploreMode
                    ? (tier >= 4 ? 0xFFA67312 : 0xFF1B7A3B)
                    : (barPct >= 100 ? 0xFFA67312 : 0xFFA81922);
            context.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + barH - 1, fillColor);
            context.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + 3, 0x33FFFFFF);
        }
        context.drawBorder(barX, barY, barW, barH, EncyclopediaTheme.GOLD_MAIN);
        String barLabel;
        if (exploreMode) {
            barLabel = barW >= 255
                    ? ("Exploración: " + expPct + "% (" + expDisc + "/" + expTot + ")" + (tier > 0 ? " · Buff Nv." + tier : " · Lupa"))
                    : ("Exploración: " + expPct + "% (" + expDisc + "/" + expTot + ")");
        } else if (barW >= 275) {
            barLabel = "Códice: " + codexPct + "% (" + codexDisc + "/" + codexTot + ") · Exp: " + expPct + "%";
        } else if (barW >= 205) {
            barLabel = "Códice: " + codexPct + "% (" + codexDisc + "/" + codexTot + ")";
        } else {
            barLabel = "Códice: " + codexPct + "%";
        }
        float maxBarScale = barW >= 290 ? 1.08F : 1.0F;
        float fitBarScale = (barW - 12.0F) / Math.max(1.0F, this.textRenderer.getWidth(barLabel));
        float barScale = MathHelper.clamp(fitBarScale, 0.72F, maxBarScale);
        float barTextY = barY + (barH - 8.0F * barScale) / 2.0F;
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, barLabel,
                barX + barW / 2.0F, barTextY, barScale,
                0xFFFFFFFF, false
        );
        if (isOver(mouseX, mouseY, barX, barY, barW, barH)) {
            this.pendingTooltipLines = List.of(
                    Text.literal("Progreso Individual con la Lupa (" + expPct + "% · " + expDisc + "/" + expTot + ")").formatted(Formatting.GOLD),
                    Text.literal("Cada jugador sube su propio % al analizar árboles, tiendas, comidas, israelitas, mazis y sombras.").formatted(Formatting.GRAY),
                    Text.literal((expPct >= 25 ? "✓ " : "○ ") + "25%: +1 ♥ Vida Máx. y +4% Velocidad").formatted(expPct >= 25 ? Formatting.GREEN : Formatting.DARK_GRAY),
                    Text.literal((expPct >= 50 ? "✓ " : "○ ") + "50%: +2 ♥ Vida Máx., +6% Vel. y Prisa I").formatted(expPct >= 50 ? Formatting.GREEN : Formatting.DARK_GRAY),
                    Text.literal((expPct >= 75 ? "✓ " : "○ ") + "75%: +3 ♥ Vida Máx., +8% Vel., Prisa I y Suerte I").formatted(expPct >= 75 ? Formatting.GREEN : Formatting.DARK_GRAY),
                    Text.literal((expPct >= 100 ? "✓ " : "○ ") + "100%: +4 ♥ Vida Máx., +10% Vel., Prisa II, Suerte II y Fuerza I").formatted(expPct >= 100 ? Formatting.AQUA : Formatting.DARK_GRAY)
            );
        }

        // Caja de búsqueda estilo ranura de pergamino hundida
        boolean searchFocused = this.searchField != null && this.searchField.isFocused();
        context.fill(searchBoxX, searchBoxY, searchBoxX + searchBoxW, searchBoxY + searchBoxH,
                searchFocused ? EncyclopediaTheme.PARCHMENT_BRIGHT : EncyclopediaTheme.PARCHMENT_SLOT_BG);
        context.drawBorder(searchBoxX, searchBoxY, searchBoxW, searchBoxH,
                searchFocused ? EncyclopediaTheme.SCARLET_MAIN : EncyclopediaTheme.PARCHMENT_SHADOW);
        EncyclopediaTheme.drawScaledItem(context, this.searchSpyglassIcon, searchBoxX + 9.0F, searchBoxY + searchBoxH / 2.0F, 0.68F);
        if (this.searchField != null) {
            this.searchField.render(context, mouseX, mouseY, delta);
        }

        if (!this.searchQuery.isEmpty()) {
            boolean hoverClear = isOver(mouseX, mouseY, clearSearchX, clearSearchY, clearSearchSize, clearSearchSize);
            context.fill(clearSearchX, clearSearchY, clearSearchX + clearSearchSize, clearSearchY + clearSearchSize,
                    hoverClear ? EncyclopediaTheme.SCARLET_MAIN : EncyclopediaTheme.PARCHMENT_AGED);
            EncyclopediaTheme.drawCenteredScaledText(
                    context, this.textRenderer, "×",
                    clearSearchX + clearSearchSize / 2.0F, clearSearchY + 3.0F, 1.0F,
                    hoverClear ? 0xFFFFFFFF : EncyclopediaTheme.INK_TITLE, false
            );
        }

        if (filteredEntries.isEmpty()) {
            EncyclopediaTheme.drawCenteredScaledText(
                    context, this.textRenderer, "Sin resultados en el códice",
                    centerX + centerW / 2.0F, gridY + 36, 0.95F, EncyclopediaTheme.INK_MUTED, false
            );
            this.gridMaxScroll = 0;
            return;
        }

        this.gridMaxScroll = Math.max(0, this.gridContentH - gridH);
        this.gridScroll = MathHelper.clamp(this.gridScroll, 0, this.gridMaxScroll);

        int slotSize = getSlotSize();
        int gridBottom = gridY + gridH;
        float hoverStep = Math.min(1.0F, delta * 0.45F);
        this.deferredHoveredDraws.clear();
        this.batchUnlockedItems.clear();
        this.batchLockedItems.clear();
        this.batchEntitySlots.clear();

        context.enableScissor(gridX - 2, gridY - 2, gridX + gridW + 2, gridBottom + 2);
        try {
            for (GridHeaderLayout header : this.gridHeaders) {
                int hy = gridY + header.y() - gridScroll;
                if (hy + 15 < gridY || hy > gridBottom) {
                    continue;
                }
                boolean stageUnlocked = ClientDungeonProgression.isStageUnlocked(header.stage());
                int bgCol = stageUnlocked ? 0xFF3A2215 : 0xFF281D16;
                int borderCol = stageUnlocked ? EncyclopediaTheme.GOLD_MAIN : EncyclopediaTheme.PARCHMENT_SHADOW;
                int accentCol = stageUnlocked
                        ? (header.stage() == null ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.SCARLET_MAIN)
                        : EncyclopediaTheme.WOOD_HIGHLIGHT;

                context.fill(gridX, hy, gridX + gridW, hy + 14, bgCol);
                context.drawBorder(gridX, hy, gridW, 14, borderCol);
                context.fill(gridX + 1, hy + 1, gridX + 4, hy + 13, accentCol);

                String statusTag = header.stage() == null ? "" : (stageUnlocked ? "ABIERTA" : "OCULTA");
                int tagW = statusTag.isEmpty() ? 0 : Math.round(this.textRenderer.getWidth(statusTag) * 0.68F) + 8;
                int maxTitleW = Math.max(40, gridW - 14 - tagW);
                float titleScale = Math.min(0.76F, maxTitleW / Math.max(1.0F, this.textRenderer.getWidth(header.title())));
                EncyclopediaTheme.drawScaledText(
                        context, this.textRenderer, header.title(),
                        gridX + 7.0F, hy + 4.0F, Math.max(0.54F, titleScale),
                        stageUnlocked ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_MUTED, false
                );
                if (!statusTag.isEmpty()) {
                    EncyclopediaTheme.drawScaledText(
                            context, this.textRenderer, statusTag,
                            gridX + gridW - tagW + 2.0F, hy + 4.5F, 0.68F,
                            stageUnlocked ? EncyclopediaTheme.EMERALD_BRIGHT : EncyclopediaTheme.CREAM_MUTED, false
                    );
                }
            }

            // Paso 1: fondos de todas las ranuras y clasificación para dibujado por lotes
            for (GridSlotLayout slotPos : this.gridSlots) {
                int sx = slotPos.x();
                int sy = gridY + slotPos.y() - gridScroll;

                if (sy + slotSize < gridY || sy > gridBottom) {
                    continue;
                }

                EncyclopediaEntry entry = slotPos.entry();
                boolean isSelected = entry.equals(this.selectedEntry);
                boolean isHovered = mouseY >= gridY && mouseY < gridBottom && isOver(mouseX, mouseY, sx, sy, slotSize, slotSize);
                if (isHovered) {
                    this.hoveredGridEntry = entry;
                }

                float prevAnim = gridHoverAnim.getOrDefault(entry.getId(), 0.0F);
                float hoverAnim;
                if (!isHovered && prevAnim == 0.0F) {
                    hoverAnim = 0.0F;
                } else {
                    hoverAnim = MathHelper.lerp(hoverStep, prevAnim, isHovered ? 1.0F : 0.0F);
                    if (hoverAnim < 0.005F && !isHovered) {
                        hoverAnim = 0.0F;
                        gridHoverAnim.remove(entry.getId());
                    } else {
                        gridHoverAnim.put(entry.getId(), hoverAnim);
                    }
                }

                boolean entryLocked = isEntryLocked(entry);
                GridSlotDraw slotDraw = new GridSlotDraw(entry, sx, sy, slotSize, hoverAnim, isSelected, entryLocked);
                drawGridSlotBackground(context, slotDraw);

                if (hoverAnim > 0.01F) {
                    deferredHoveredDraws.add(slotDraw);
                } else if (entry.isEntityEntry()) {
                    batchEntitySlots.add(slotDraw);
                } else {
                    ItemStack iconStack = entry.getIcon();
                    boolean cyclingItemLocked = !entryLocked
                            && entry.isDynamicIcon()
                            && ClientDungeonProgression.isItemSpoilerLocked(iconStack);
                    boolean silhouette = entryLocked || cyclingItemLocked;
                    ItemStack drawnStack = cyclingItemLocked ? getPlainStack(iconStack.getItem()) : iconStack;
                    float cx = sx + slotSize / 2.0F;
                    float cy = sy + slotSize / 2.0F;
                    float baseScale = (slotSize - 8) / 16.0F * 0.85F;
                    GridItemBatchDraw itemDraw = new GridItemBatchDraw(
                            drawnStack, cx, cy, baseScale, sx + slotSize - 5, sy + slotSize - 5
                    );
                    if (silhouette) {
                        batchLockedItems.add(itemDraw);
                    } else {
                        batchUnlockedItems.add(itemDraw);
                    }
                }
            }

            // Paso 2: íconos 2D desbloqueados en un solo lote
            for (GridItemBatchDraw itemDraw : batchUnlockedItems) {
                EncyclopediaTheme.drawScaledItemDirect(context, itemDraw.stack(), itemDraw.cx(), itemDraw.cy(), itemDraw.scale());
            }

            // Paso 3: siluetas 2D bloqueadas compartiendo cambio de shader
            if (!batchLockedItems.isEmpty()) {
                context.draw();
                RenderSystem.setShaderColor(0.05F, 0.03F, 0.025F, 1.0F);
                try {
                    for (GridItemBatchDraw itemDraw : batchLockedItems) {
                        EncyclopediaTheme.drawScaledItemDirect(context, itemDraw.stack(), itemDraw.cx(), itemDraw.cy(), itemDraw.scale());
                    }
                    context.draw();
                } finally {
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                }
                for (GridItemBatchDraw itemDraw : batchLockedItems) {
                    EncyclopediaTheme.drawPixelPadlock(context, itemDraw.padlockX(), itemDraw.padlockY());
                }
            }

            // Paso 4: miniaturas 3D de entidades con recorte estricto por ranura para evitar desbordes
            if (!batchEntitySlots.isEmpty() && client != null && client.world != null) {
                VertexConsumerProvider.Immediate immediate = client.getBufferBuilders().getEntityVertexConsumers();
                EntityRenderDispatcher dispatcher = client.getEntityRenderDispatcher();
                EncyclopediaTheme.beginGridEntityBatch(context);
                try {
                    for (GridSlotDraw slot : batchEntitySlots) {
                        int clipL = Math.max(gridX, slot.x() + 2);
                        int clipT = Math.max(gridY, slot.y() + 2);
                        int clipR = Math.min(gridX + gridW, slot.x() + slot.size() - 2);
                        int clipB = Math.min(gridBottom, slot.y() + slot.size() - 2);
                        if (clipR <= clipL || clipB <= clipT) {
                            continue;
                        }
                        EntityPreviewConfig preview = slot.entry().getEntityPreview();
                        if (preview == null) {
                            continue;
                        }
                        LivingEntity entity = getOrCreatePreviewEntity(preview);
                        if (entity == null) {
                            continue;
                        }
                        configureGridEntityVariant(entity);
                        float cx = slot.x() + slot.size() / 2.0F;
                        float cy = slot.y() + slot.size() / 2.0F;
                        float miniScale = preview.gridScale() * (slot.size() / 34.0F);
                        float maxEntityBox = Math.max(12.0F, slot.size() - 8.0F);
                        ArmandoElOrdenClient.setPreviewShadowOverride(preview.shadowPreview() && !slot.spoilerLocked());
                        context.enableScissor(clipL, clipT, clipR, clipB);
                        try {
                            EncyclopediaTheme.renderGridEntityDirect(
                                    context,
                                    immediate,
                                    dispatcher,
                                    cx,
                                    cy + 1.5F,
                                    miniScale,
                                    preview.offsetY(),
                                    maxEntityBox,
                                    maxEntityBox,
                                    preview.defaultYawDeg(),
                                    preview.defaultPitchDeg(),
                                    entity,
                                    slot.spoilerLocked()
                            );
                            immediate.draw();
                        } finally {
                            ArmandoElOrdenClient.setPreviewShadowOverride(null);
                            context.disableScissor();
                        }
                    }
                } finally {
                    EncyclopediaTheme.endGridEntityBatch(immediate, dispatcher);
                }
            }

            // Paso 5: ranuras destacadas bajo el cursor
            for (GridSlotDraw slotDraw : deferredHoveredDraws) {
                drawGridSlotBackground(context, slotDraw);
                drawGridSlotContent(context, slotDraw);
            }
        } finally {
            context.disableScissor();
        }

        if (gridMaxScroll > 0) {
            EncyclopediaTheme.drawParchmentScrollbar(context, centerX + centerW - 7, gridY, gridH, gridScroll, gridMaxScroll, gridH);
        }
    }

    private static boolean isEntryLocked(@Nullable EncyclopediaEntry entry) {
        return entry != null && !ClientDungeonProgression.isEntryUnlocked(entry);
    }

    private void drawGridSlotBackground(DrawContext context, GridSlotDraw slot) {
        boolean hidden = slot.spoilerLocked();
        int rarityBorder = hidden
                ? EncyclopediaTheme.PARCHMENT_SHADOW
                : slot.entry().getRarity().getDynamicBorderColor(slot.selected() || slot.hoverAnim() > 0.2F, animTimeSec);
        EncyclopediaTheme.drawMinecraftSlot(
                context, slot.x(), slot.y(), slot.size(),
                slot.hoverAnim() > 0.2F, slot.selected(), rarityBorder
        );
    }

    private static void configureGridEntityVariant(LivingEntity entity) {
        if (entity instanceof JefriPensteinEntity jefri) {
            jefri.setClientPreviewDevilMode(false);
        } else if (entity instanceof JoseTorresEntity jose) {
            jose.setClientPreviewPhase2(false);
        } else if (entity instanceof DamaDelAbismoEntity dama) {
            dama.setClientPreviewPhase2(false);
        } else if (entity instanceof AntiLonTerryEntity anti) {
            anti.setClientPreviewPhase(1);
        }
    }

    private ItemStack getPlainStack(Item item) {
        return this.plainStackCache.computeIfAbsent(item, ItemStack::new);
    }

    private void syncWrapCache(EncyclopediaEntry entry, int wrapWidth, boolean locked) {
        String entryId = entry.getId();
        if (!entryId.equals(this.cachedWrapEntryId)
                || this.cachedWrapWidth != wrapWidth
                || this.cachedWrapLocked != locked) {
            this.cachedWrapEntryId = entryId;
            this.cachedWrapWidth = wrapWidth;
            this.cachedWrapLocked = locked;
            this.cachedWrappedLines.clear();
        }
    }

    private List<OrderedText> getCachedWrappedLines(Object key, String text, int maxWidth) {
        return this.cachedWrappedLines.computeIfAbsent(
                key, k -> this.textRenderer.wrapLines(Text.literal(text), maxWidth)
        );
    }

    private List<OrderedText> getCachedWrappedLines(Object key, Text text, int maxWidth) {
        return this.cachedWrappedLines.computeIfAbsent(
                key, k -> this.textRenderer.wrapLines(text, maxWidth)
        );
    }

    private void drawGridSlotContent(DrawContext context, GridSlotDraw slot) {
        float cx = slot.x() + slot.size() / 2.0F;
        float cy = slot.y() + slot.size() / 2.0F;

        if (slot.entry().isEntityEntry() && client != null && client.world != null) {
            int gridBottom = gridY + gridH;
            int clipL = Math.max(gridX, slot.x() + 2);
            int clipT = Math.max(gridY, slot.y() + 2);
            int clipR = Math.min(gridX + gridW, slot.x() + slot.size() - 2);
            int clipB = Math.min(gridBottom, slot.y() + slot.size() - 2);
            if (clipR <= clipL || clipB <= clipT) {
                return;
            }
            boolean silhouette = slot.spoilerLocked();
            float zoom = silhouette ? 1.0F : (1.0F + 0.26F * slot.hoverAnim());
            EntityPreviewConfig preview = slot.entry().getEntityPreview();
            LivingEntity entity = getOrCreatePreviewEntity(preview);
            if (entity != null) {
                configureGridEntityVariant(entity);
                float miniScale = preview.gridScale() * (slot.size() / 34.0F) * zoom;
                float maxEntityBox = Math.max(12.0F, slot.size() - 8.0F);
                ArmandoElOrdenClient.setPreviewShadowOverride(preview.shadowPreview() && !silhouette);
                try {
                    EncyclopediaTheme.renderEntityViewport(
                            context,
                            clipL, clipT, clipR, clipB,
                            cx, cy + 1.5F, miniScale,
                            this.scratchPreviewTranslation.set(0.0F, preview.offsetY(), 0.0F),
                            preview.defaultYawDeg(), preview.defaultPitchDeg(),
                            entity, silhouette,
                            maxEntityBox
                    );
                } finally {
                    ArmandoElOrdenClient.setPreviewShadowOverride(null);
                }
            }
        } else {
            ItemStack iconStack = slot.entry().getIcon();
            boolean cyclingItemLocked = !slot.spoilerLocked()
                    && slot.entry().isDynamicIcon()
                    && ClientDungeonProgression.isItemSpoilerLocked(iconStack);
            boolean silhouette = slot.spoilerLocked() || cyclingItemLocked;
            ItemStack drawnStack = cyclingItemLocked ? getPlainStack(iconStack.getItem()) : iconStack;
            float zoom = silhouette ? 1.0F : (1.0F + 0.26F * slot.hoverAnim());
            float baseScale = (slot.size() - 8) / 16.0F * 0.85F;
            EncyclopediaTheme.drawScaledItem(context, drawnStack, cx, cy, baseScale * zoom, silhouette);
            if (silhouette) {
                EncyclopediaTheme.drawPixelPadlock(context, slot.x() + slot.size() - 5, slot.y() + slot.size() - 5);
            }
        }
    }

    private void renderDetailPage(DrawContext context, int mouseX, int mouseY, float delta) {
        this.detailTargets.clear();
        this.stageBoxW = 0;
        EncyclopediaTheme.drawParchmentPage(context, detailX, detailY, detailW, detailH);

        if (selectedEntry == null) {
            EncyclopediaTheme.drawCenteredScaledText(
                    context, this.textRenderer, "Selecciona una página del códice",
                    detailX + detailW / 2.0F, detailY + detailH / 2.0F, 1.0F, EncyclopediaTheme.INK_MUTED, false
            );
            return;
        }

        boolean lockedEntry = isEntryLocked(selectedEntry);
        syncWrapCache(selectedEntry, detailW, lockedEntry);
        if (lockedEntry) {
            if (selectedEntry.getCategory() == EncyclopediaCategory.STRUCTURES && selectedEntry.getStage() != null) {
                renderSpoilerLockedDetailPage(context, mouseX, mouseY);
                return;
            }
            int pad = 12;
            int contentX = detailX + pad;
            int contentW = detailW - pad * 2 - 4;
            int viewTop = detailY + 7;
            int viewBottom = detailY + detailH - 7;
            int viewH = viewBottom - viewTop;
            int y = viewTop - detailScroll;
            context.enableScissor(detailX + 4, viewTop, detailX + detailW - 4, viewBottom);
            try {
                if (selectedEntry.isEntityEntry()) {
                    y = renderEntityUndiscoveredPage(context, selectedEntry, contentX, y, contentW, mouseX, mouseY, viewTop, viewBottom);
                } else {
                    y = renderItemUndiscoveredPage(context, selectedEntry, contentX, y, contentW);
                }
            } finally {
                context.disableScissor();
            }
            int totalContentH = (y + detailScroll) - viewTop + 8;
            this.detailMaxScroll = Math.max(0, totalContentH - viewH);
            this.detailScroll = MathHelper.clamp(this.detailScroll, 0, this.detailMaxScroll);
            if (detailMaxScroll > 0) {
                EncyclopediaTheme.drawParchmentScrollbar(context, detailX + detailW - 7, viewTop, viewH, detailScroll, detailMaxScroll, viewH);
            }
            return;
        }

        int pad = 12;
        int contentX = detailX + pad;
        int contentW = detailW - pad * 2 - 4;
        int viewTop = detailY + 7;
        int viewBottom = detailY + detailH - 7;
        int viewH = viewBottom - viewTop;

        int y = viewTop - detailScroll;
        context.enableScissor(detailX + 4, viewTop, detailX + detailW - 4, viewBottom);
        try {
            EncyclopediaRarity rarity = selectedEntry.getRarity();

            if (selectedEntry.isEntityEntry()) {
                y = renderEntityDetailHeader(context, selectedEntry, rarity, contentX, y, contentW, mouseX, mouseY, viewTop, viewBottom);
            } else {
                y = renderItemDetailHeader(context, selectedEntry, rarity, contentX, y, contentW, mouseX, mouseY, viewTop, viewBottom, delta);
            }
            y += 8;

            // Bloque descriptivo de la ficha
            List<OrderedText> descLines = getCachedWrappedLines("desc", selectedEntry.getDescription(), contentW - 18);
            int descH = Math.max(24, descLines.size() * 10 + 12);
            EncyclopediaTheme.drawParchmentCard(context, contentX, y, contentW, descH, false, false);
            context.fill(contentX + 1, y + 1, contentX + 4, y + descH - 1, EncyclopediaTheme.SCARLET_MAIN);
            int lineY = y + 6;
            for (OrderedText line : descLines) {
                context.drawText(this.textRenderer, line, contentX + 10, lineY, EncyclopediaTheme.INK_BODY, false);
                lineY += 10;
            }
            y += descH + 10;

            List<StatInfo> stats = selectedEntry.getStats();
            if (!stats.isEmpty()) {
                y = drawSectionHeader(context, "ESTADÍSTICAS", contentX, y, contentW);
                int colGap = 6;
                int cardW = (contentW - colGap) / 2;
                int cardH = 30;
                for (int i = 0; i < stats.size(); i += 2) {
                    drawStatCard(context, stats.get(i), contentX, y, cardW, cardH);
                    if (i + 1 < stats.size()) {
                        drawStatCard(context, stats.get(i + 1), contentX + cardW + colGap, y, cardW, cardH);
                    }
                    y += cardH + 5;
                }
                y += 5;
            }

            // Contenido de Estructuras
            List<StructureFeatureInfo> structureContents = selectedEntry.getStructureContents();
            if (!structureContents.isEmpty()) {
                y = drawSectionHeader(context, "QUÉ CONTIENE LA ESTRUCTURA", contentX, y, contentW);
                for (StructureFeatureInfo feature : structureContents) {
                    y = drawStructureFeatureCard(context, feature, contentX, y, contentW, mouseX, mouseY, viewTop, viewBottom);
                }
                y += 5;
            }

            // Pasos de Conquista de Estructuras
            List<StructureStepInfo> structureSteps = selectedEntry.getStructureSteps();
            if (!structureSteps.isEmpty()) {
                y = drawSectionHeader(context, "CÓMO EXPLORARLA Y VENCERLA", contentX, y, contentW);
                for (StructureStepInfo step : structureSteps) {
                    y = drawStructureStepCard(context, step, contentX, y, contentW, mouseX, mouseY, viewTop, viewBottom);
                }
                y += 5;
            }

            // Efectos y Habilidades
            List<EffectInfo> effects = selectedEntry.getEffects();
            if (!effects.isEmpty()) {
                y = drawSectionHeader(context, "EFECTOS / HABILIDADES", contentX, y, contentW);
                for (EffectInfo effect : effects) {
                    y = drawEffectCard(context, effect, contentX, y, contentW);
                }
                y += 5;
            }

            // Drops / Premios
            List<DropInfo> drops = selectedEntry.getDrops();
            if (!drops.isEmpty()) {
                y = drawSectionHeader(context, "DROPS / PREMIOS", contentX, y, contentW);
                for (DropInfo drop : drops) {
                    y = drawDropCard(context, drop, contentX, y, contentW, mouseX, mouseY, viewTop, viewBottom);
                }
                y += 5;
            }

            // Crafteo / Obtención con ranuras clásicas de Minecraft
            List<ObtainingMethod> methods = selectedEntry.getObtainingMethods();
            if (!methods.isEmpty()) {
                String sectionTitle = selectedEntry.belongsTo(EncyclopediaCategory.STRUCTURES)
                        ? "LOCALIZACIÓN EN EL MUNDO"
                        : "CRAFTEO / OBTENCIÓN";
                y = drawSectionHeader(context, sectionTitle, contentX, y, contentW);
                for (ObtainingMethod method : methods) {
                    y = drawObtainingCard(context, method, contentX, y, contentW, mouseX, mouseY, viewTop, viewBottom);
                }
            }
        } finally {
            context.disableScissor();
        }

        int totalContentH = (y + detailScroll) - viewTop + 8;
        this.detailMaxScroll = Math.max(0, totalContentH - viewH);
        this.detailScroll = MathHelper.clamp(this.detailScroll, 0, this.detailMaxScroll);

        if (detailMaxScroll > 0) {
            EncyclopediaTheme.drawParchmentScrollbar(context, detailX + detailW - 7, viewTop, viewH, detailScroll, detailMaxScroll, viewH);
        }
    }

    private int renderEntityUndiscoveredPage(
            DrawContext context,
            EncyclopediaEntry entry,
            int x,
            int y,
            int width,
            int mouseX,
            int mouseY,
            int viewTop,
            int viewBottom
    ) {
        context.drawText(this.textRenderer, "???", x, y + 1, EncyclopediaTheme.INK_TITLE, false);

        String unknownBadge = "SIN DESCUBRIR";
        int bw = Math.round(this.textRenderer.getWidth(unknownBadge) * 0.85F) + 8;
        int bh = 11;
        context.fill(x, y + 14, x + bw, y + 14 + bh, EncyclopediaTheme.WOOD_DARK);
        context.drawBorder(x, y + 14, bw, bh, EncyclopediaTheme.PARCHMENT_SHADOW);
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, unknownBadge,
                x + bw / 2.0F, y + 16.5F, 0.85F, EncyclopediaTheme.CREAM_SECONDARY, false
        );
        context.drawText(this.textRenderer, entry.getTypeLabel(), x + bw + 6, y + 16, EncyclopediaTheme.INK_MUTED, false);

        if (entry.getRelatedEntryId() != null && entry.getRelatedButtonLabel() != null && !isHiddenEntry(entry.getRelatedEntryId())) {
            String btnLabel = entry.getRelatedButtonLabel();
            int btnW = this.textRenderer.getWidth(btnLabel) + 12;
            drawActionPill(
                    context, x + width - btnW, y + 12, btnLabel,
                    ButtonStyle.PARCHMENT, EncyclopediaTheme.INK_SCARLET,
                    () -> navigateToEntryId(entry.getRelatedEntryId()),
                    mouseX, mouseY, viewTop, viewBottom
            );
        }

        int stageY = y + 32;
        int stageH = MathHelper.clamp((int) (detailH * 0.38F), 118, 160);
        this.stageBoxW = 0;

        context.fill(x, stageY, x + width, stageY + stageH, EncyclopediaTheme.WOOD_OUTER_BORDER);
        context.fillGradient(x + 2, stageY + 2, x + width - 2, stageY + stageH - 2, 0xFFD4BE98, 0xFFB0966E);
        context.drawBorder(x + 1, stageY + 1, width - 2, stageH - 2, EncyclopediaTheme.PARCHMENT_SHADOW);

        int floorY = stageY + stageH - 22;
        context.fill(x + 18, floorY, x + width - 18, floorY + 1, 0x66694D2C);

        EntityPreviewConfig preview = entry.getEntityPreview();
        if (preview != null && client != null && client.world != null) {
            LivingEntity entity = getOrCreatePreviewEntity(preview);
            if (entity != null) {
                float dynamicScale = preview.showcaseScale() * (stageH / 128.0F);
                int clipT = Math.max(viewTop, stageY + 3);
                int clipB = Math.min(viewBottom, stageY + stageH - 3);
                float maxEntityPx = Math.max(48.0F, stageH - 34.0F);
                float entityCenterY = stageY + 14.0F + maxEntityPx / 2.0F;
                if (clipB > clipT) {
                    ArmandoElOrdenClient.setPreviewShadowOverride(Boolean.FALSE);
                    try {
                        EncyclopediaTheme.renderEntityViewport(
                                context,
                                x + 3, clipT, x + width - 3, clipB,
                                x + width / 2.0F, entityCenterY,
                                dynamicScale,
                                this.scratchPreviewTranslation.set(0.0F, preview.offsetY(), 0.0F),
                                preview.defaultYawDeg(), preview.defaultPitchDeg(),
                                entity, true,
                                maxEntityPx
                        );
                    } finally {
                        ArmandoElOrdenClient.setPreviewShadowOverride(null);
                    }
                }
            }
        }

        EncyclopediaTheme.drawScaledText(
                context, this.textRenderer, "Silueta en misterio · Aún no descubierto",
                x + 8, stageY + 6, 0.78F, EncyclopediaTheme.INK_TITLE, false
        );

        int curY = stageY + stageH + 10;

        String hintText = entry.getMysteryHint() != null
                ? entry.getMysteryHint()
                : "Todavía no te has cruzado con esta figura en tu recorrido.";
        List<OrderedText> hintLines = getCachedWrappedLines("hint_entity", hintText, width - 18);
        int hintH = Math.max(24, hintLines.size() * 10 + 12);
        EncyclopediaTheme.drawParchmentCard(context, x, curY, width, hintH, false, false);
        context.fill(x + 1, curY + 1, x + 4, curY + hintH - 1, EncyclopediaTheme.GOLD_DEEP);
        int lineY = curY + 6;
        for (OrderedText line : hintLines) {
            context.drawText(this.textRenderer, line, x + 10, lineY, EncyclopediaTheme.INK_BODY, false);
            lineY += 10;
        }
        curY += hintH + 10;

        String howToReach = entry.getMysteryHowToReach() != null
                ? entry.getMysteryHowToReach()
                : "Explora el mundo y avanza por las dungeons para encontrarte con él.";
        curY = drawSectionHeader(context, "CÓMO LLEGAR A ÉL", x, curY, width);
        curY = drawMysteryInfoCard(context, "Pista de ubicación", howToReach, this.mysteryCompassIcon, x, curY, width);
        curY = drawMysteryInfoCard(
                context,
                "Análisis anticipado con Lupa",
                "Si te cruzas antes con esta entidad, apúntale de frente y mantén clic derecho con la Lupa para registrar su ficha.",
                this.mysteryLupaIcon,
                x, curY, width
        );
        return curY;
    }

    private int renderItemUndiscoveredPage(
            DrawContext context,
            EncyclopediaEntry entry,
            int x,
            int y,
            int width
    ) {
        context.drawText(this.textRenderer, "???", x, y + 1, EncyclopediaTheme.INK_TITLE, false);

        String unknownBadge = "SIN DESCUBRIR";
        int bw = Math.round(this.textRenderer.getWidth(unknownBadge) * 0.85F) + 8;
        int bh = 11;
        context.fill(x, y + 14, x + bw, y + 14 + bh, EncyclopediaTheme.WOOD_DARK);
        context.drawBorder(x, y + 14, bw, bh, EncyclopediaTheme.PARCHMENT_SHADOW);
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, unknownBadge,
                x + bw / 2.0F, y + 16.5F, 0.85F, EncyclopediaTheme.CREAM_SECONDARY, false
        );
        context.drawText(this.textRenderer, entry.getTypeLabel(), x + bw + 6, y + 16, EncyclopediaTheme.INK_MUTED, false);

        int stageY = y + 32;
        int stageH = MathHelper.clamp((int) (detailH * 0.29F), 84, 118);
        this.stageBoxW = 0;

        context.fill(x, stageY, x + width, stageY + stageH, EncyclopediaTheme.WOOD_OUTER_BORDER);
        context.fillGradient(x + 2, stageY + 2, x + width - 2, stageY + stageH - 2, 0xFFD4BE98, 0xFFB0966E);
        context.drawBorder(x + 1, stageY + 1, width - 2, stageH - 2, EncyclopediaTheme.PARCHMENT_SHADOW);

        float largeScale = MathHelper.clamp(stageH * 0.042F, 3.2F, 4.6F);
        EncyclopediaTheme.drawScaledItem(context, entry.getIcon(), x + width / 2.0F, stageY + stageH / 2.0F + 2.0F, largeScale, true);
        EncyclopediaTheme.drawPixelPadlock(context, x + width - 12, stageY + 12);
        EncyclopediaTheme.drawScaledText(
                context, this.textRenderer, "Silueta bloqueada · Elemento sin registrar",
                x + 8, stageY + 6, 0.78F, EncyclopediaTheme.INK_TITLE, false
        );

        int curY = stageY + stageH + 10;

        String hintText = entry.getMysteryHint() != null
                ? entry.getMysteryHint()
                : (entry.getStage() != null
                        ? "Elemento vinculado a " + entry.getStage().getDungeonDisplayName() + ". Su ficha completa se abrirá al alcanzar esa etapa."
                        : "Objeto pendiente de análisis en el códice.");
        List<OrderedText> hintLines = getCachedWrappedLines("hint_item", hintText, width - 18);
        int hintH = Math.max(24, hintLines.size() * 10 + 12);
        EncyclopediaTheme.drawParchmentCard(context, x, curY, width, hintH, false, false);
        context.fill(x + 1, curY + 1, x + 4, curY + hintH - 1, EncyclopediaTheme.GOLD_DEEP);
        int lineY = curY + 6;
        for (OrderedText line : hintLines) {
            context.drawText(this.textRenderer, line, x + 10, lineY, EncyclopediaTheme.INK_BODY, false);
            lineY += 10;
        }
        curY += hintH + 10;

        String howToReach = entry.getMysteryHowToReach() != null
                ? entry.getMysteryHowToReach()
                : (entry.getStage() != null
                        ? "Desbloquea " + entry.getStage().getDungeonDisplayName() + " por misión o progreso de etapa."
                        : "Investígalo en el mundo para registrarlo.");
        boolean explorationStructure = entry.belongsTo(EncyclopediaCategory.STRUCTURES) && entry.getStage() == null;
        curY = drawSectionHeader(context, "CÓMO DESBLOQUEARLO", x, curY, width);
        String firstCardSubtitle = explorationStructure ? "Cómo encontrarla en el mundo" : "Por progresión de etapa";
        String lupaHint = explorationStructure
                ? "Acércate a la estructura y apunta a sus bloques con la Lupa manteniendo clic derecho para registrarla en tu Enciclopedia."
                : "Apunta al bloque u objeto (o sostenlo en la mano secundaria) y mantén clic derecho con la Lupa para revelarlo antes en tu Enciclopedia.";
        curY = drawMysteryInfoCard(context, firstCardSubtitle, howToReach, this.mysteryMapIcon, x, curY, width);
        curY = drawMysteryInfoCard(
                context,
                "Análisis anticipado con Lupa",
                lupaHint,
                this.mysteryLupaIcon,
                x, curY, width
        );
        return curY;
    }

    private int drawMysteryInfoCard(DrawContext context, String label, String text, ItemStack icon, int x, int y, int w) {
        int innerPad = 8;
        int slot = 24;
        List<OrderedText> wrapped = getCachedWrappedLines("mystery_" + label, text, w - innerPad * 2 - slot - 8);
        int textH = Math.max(slot, wrapped.size() * 9 + 4);
        int cardH = 18 + textH + 8;
        EncyclopediaTheme.drawParchmentCard(context, x, y, w, cardH, false, false);
        context.drawText(this.textRenderer, label, x + innerPad, y + 5, EncyclopediaTheme.INK_MUTED, false);
        EncyclopediaTheme.drawMinecraftSlot(context, x + innerPad, y + 18, slot, false, false, EncyclopediaTheme.GOLD_DEEP);
        EncyclopediaTheme.drawScaledItem(context, icon, x + innerPad + slot / 2.0F, y + 18 + slot / 2.0F, 1.0F);
        int ty = y + 19;
        for (OrderedText line : wrapped) {
            context.drawText(this.textRenderer, line, x + innerPad + slot + 8, ty, EncyclopediaTheme.INK_BODY, false);
            ty += 9;
        }
        return y + cardH + 5;
    }

    private void renderSpoilerLockedDetailPage(DrawContext context, int mouseX, int mouseY) {
        if (selectedEntry == null) {
            return;
        }
        int pad = 12;
        int x = detailX + pad;
        int w = detailW - pad * 2 - 4;
        int viewTop = detailY + 7;
        int viewBottom = detailY + detailH - 7;
        int viewH = viewBottom - viewTop;

        int y = viewTop - detailScroll;
        context.enableScissor(detailX + 4, viewTop, detailX + detailW - 4, viewBottom);
        try {
            context.drawText(this.textRenderer, selectedEntry.getName(), x, y + 1, EncyclopediaTheme.INK_TITLE, false);
            int bw = drawRarityBadge(context, selectedEntry.getRarity(), x, y + 14);
            context.drawText(this.textRenderer, "Etapa pendiente", x + bw + 6, y + 16, EncyclopediaTheme.INK_MUTED, false);
            y += 32;

            int boxH = 82;
            context.fill(x, y, x + w, y + boxH, EncyclopediaTheme.WOOD_OUTER_BORDER);
            context.fillGradient(x + 2, y + 2, x + w - 2, y + boxH - 2, 0xFFD4BE98, 0xFFB0966E);
            context.drawBorder(x + 1, y + 1, w - 2, boxH - 2, EncyclopediaTheme.PARCHMENT_SHADOW);
            EncyclopediaTheme.drawMysteryBossEmblem(context, this.textRenderer, x + w / 2, y + 34, 1.75F,
                    "palacio_nacional".equals(selectedEntry.getId()));
            EncyclopediaTheme.drawCenteredScaledText(
                    context, this.textRenderer,
                    "Jefes y salas interiores aún por descubrir",
                    x + w / 2.0F, y + 66, 0.80F, EncyclopediaTheme.INK_TITLE, false
            );
            y += boxH + 10;

            String hint = selectedEntry.getMysteryHint() != null
                    ? selectedEntry.getMysteryHint()
                    : selectedEntry.getDescription();
            List<OrderedText> hintLines = getCachedWrappedLines("hint_struct", hint, w - 18);
            int hintH = Math.max(24, hintLines.size() * 10 + 12);
            EncyclopediaTheme.drawParchmentCard(context, x, y, w, hintH, false, false);
            context.fill(x + 1, y + 1, x + 4, y + hintH - 1, EncyclopediaTheme.SCARLET_MAIN);
            int ly = y + 6;
            for (OrderedText line : hintLines) {
                context.drawText(this.textRenderer, line, x + 10, ly, EncyclopediaTheme.INK_BODY, false);
                ly += 10;
            }
            y += hintH + 10;

            if (selectedEntry.getMysteryHowToReach() != null) {
                y = drawSectionHeader(context, "CÓMO LLEGAR", x, y, w);
                y = drawMysteryInfoCard(context, "Acceso a la etapa", selectedEntry.getMysteryHowToReach(), selectedEntry.getIcon(), x, y, w);
                y += 4;
            }

            int btnW = Math.min(w, 210);
            int btnH = 20;
            int btnX = x + (w - btnW) / 2;
            int btnY = y + 4;
            boolean hover = isOver(mouseX, mouseY, btnX, btnY, btnW, btnH);
            EncyclopediaTheme.drawMinecraftButton(context, btnX, btnY, btnW, btnH, hover, ButtonStyle.SCARLET_GOLD);
            EncyclopediaTheme.drawCenteredScaledText(
                    context, this.textRenderer, "Ver Mapa de Progresión ->",
                    btnX + btnW / 2.0F, btnY + 6.0F, 0.90F, 0xFFFFFFFF, false
            );
            registerDetailTarget(btnX, btnY, btnW, btnH, this::openDungeonProgressionMap, null, null, viewTop, viewBottom);
            y = btnY + btnH + 8;
        } finally {
            context.disableScissor();
        }
        int totalContentH = (y + detailScroll) - viewTop + 4;
        this.detailMaxScroll = Math.max(0, totalContentH - viewH);
        this.detailScroll = MathHelper.clamp(this.detailScroll, 0, this.detailMaxScroll);
        if (detailMaxScroll > 0) {
            EncyclopediaTheme.drawParchmentScrollbar(context, detailX + detailW - 7, viewTop, viewH, detailScroll, detailMaxScroll, viewH);
        }
    }

    private int renderItemDetailHeader(
            DrawContext context, EncyclopediaEntry entry, EncyclopediaRarity rarity,
            int x, int y, int width, int mouseX, int mouseY, int viewTop, int viewBottom, float delta
    ) {
        context.drawText(this.textRenderer, entry.getName(), x, y + 1, EncyclopediaTheme.INK_TITLE, false);
        int badgeW = drawRarityBadge(context, rarity, x, y + 14);
        context.drawText(this.textRenderer, entry.getTypeLabel(), x + badgeW + 6, y + 16, EncyclopediaTheme.INK_MUTED, false);

        if (entry.getRelatedEntryId() != null && entry.getRelatedButtonLabel() != null && !isHiddenEntry(entry.getRelatedEntryId())) {
            String btnLabel = entry.getRelatedButtonLabel();
            int btnW = this.textRenderer.getWidth(btnLabel) + 12;
            drawActionPill(
                    context, x + width - btnW, y + 12, btnLabel,
                    ButtonStyle.PARCHMENT, EncyclopediaTheme.INK_SCARLET,
                    () -> navigateToEntryId(entry.getRelatedEntryId()),
                    mouseX, mouseY, viewTop, viewBottom
            );
        }

        int showcaseY = y + 31;
        int showcaseH = MathHelper.clamp((int) (detailH * 0.29F), 84, 118);
        boolean hoverShowcase = mouseY >= viewTop && mouseY < viewBottom && isOver(mouseX, mouseY, x, showcaseY, width, showcaseH);
        this.itemShowcaseHoverAnim = MathHelper.lerp(Math.min(1.0F, delta * 0.45F), this.itemShowcaseHoverAnim, hoverShowcase ? 1.0F : 0.0F);

        int border = rarity.getDynamicBorderColor(hoverShowcase, animTimeSec);
        EncyclopediaTheme.drawDarkShowcaseAlcove(context, x, showcaseY, width, showcaseH, border);

        int pedestalY = showcaseY + showcaseH - 16;
        context.fill(x + 28, pedestalY, x + width - 28, pedestalY + 1, EncyclopediaTheme.GOLD_DEEP);

        EncyclopediaTheme.drawScaledText(context, this.textRenderer, "RELIQUIA / DETALLE", x + 8, showcaseY + 6, 0.78F, EncyclopediaTheme.CREAM_MUTED, false);

        ItemStack showcaseIcon = entry.getIcon();
        boolean itemLocked = entry.isDynamicIcon() && ClientDungeonProgression.isItemSpoilerLocked(showcaseIcon);
        ItemStack drawnShowcase = itemLocked ? getPlainStack(showcaseIcon.getItem()) : showcaseIcon;
        float largeScale = MathHelper.clamp(showcaseH * 0.045F, 3.5F, 5.0F) * (itemLocked ? 1.0F : (1.0F + 0.12F * itemShowcaseHoverAnim));
        EncyclopediaTheme.drawScaledItem(context, drawnShowcase, x + width / 2.0F, showcaseY + showcaseH / 2.0F - 1.0F, largeScale, itemLocked);
        if (itemLocked) {
            EncyclopediaTheme.drawPixelPadlock(context, x + width - 10, showcaseY + showcaseH - 10);
            registerDetailTarget(
                    x, showcaseY, width, showcaseH, null, null,
                    List.of(
                            Text.literal("??? · Comida sin descubrir").formatted(Formatting.GOLD),
                            Text.literal("Avanza de etapa o analízala con la Lupa para revelarla.").formatted(Formatting.GRAY)
                    ),
                    viewTop, viewBottom
            );
        } else {
            registerDetailTarget(x, showcaseY, width, showcaseH, null, showcaseIcon, null, viewTop, viewBottom);
        }

        return showcaseY + showcaseH;
    }

    private int renderEntityDetailHeader(
            DrawContext context, EncyclopediaEntry entry, EncyclopediaRarity rarity,
            int x, int y, int width, int mouseX, int mouseY, int viewTop, int viewBottom
    ) {
        context.drawText(this.textRenderer, entry.getName(), x, y + 1, EncyclopediaTheme.INK_TITLE, false);
        int badgeW = drawRarityBadge(context, rarity, x, y + 14);
        context.drawText(this.textRenderer, entry.getTypeLabel(), x + badgeW + 6, y + 16, EncyclopediaTheme.INK_MUTED, false);

        if (entry.getRelatedEntryId() != null && entry.getRelatedButtonLabel() != null && !isHiddenEntry(entry.getRelatedEntryId())) {
            String btnLabel = entry.getRelatedButtonLabel();
            int btnW = this.textRenderer.getWidth(btnLabel) + 12;
            drawActionPill(
                    context, x + width - btnW, y + 12, btnLabel,
                    ButtonStyle.PARCHMENT, EncyclopediaTheme.INK_SCARLET,
                    () -> navigateToEntryId(entry.getRelatedEntryId()),
                    mouseX, mouseY, viewTop, viewBottom
            );
        }

        int stageY = y + 32;
        int stageH = MathHelper.clamp((int) (detailH * 0.38F), 118, 160);
        this.stageBoxX = x;
        this.stageBoxY = stageY;
        this.stageBoxW = width;
        this.stageBoxH = stageH;

        int border = rarity.getDynamicBorderColor(draggingStage3D, animTimeSec);
        EncyclopediaTheme.drawDarkShowcaseAlcove(context, x, stageY, width, stageH, border);

        int floorY = stageY + stageH - 22;
        context.fill(x + 18, floorY, x + width - 18, floorY + 1, 0x88E6AF35);

        EntityPreviewConfig preview = entry.getEntityPreview();
        if (preview != null && client != null && client.world != null) {
            LivingEntity entity = getOrCreatePreviewEntity(preview);
            if (entity != null) {
                boolean devilMode = preview.supportsDevilMode() && this.jefriDevilModePreview;
                if (entity instanceof JefriPensteinEntity jefri) {
                    jefri.setClientPreviewDevilMode(devilMode);
                } else if (entity instanceof JoseTorresEntity jose) {
                    jose.setClientPreviewPhase2(devilMode);
                } else if (entity instanceof DamaDelAbismoEntity dama) {
                    dama.setClientPreviewPhase2(devilMode);
                } else if (entity instanceof AntiLonTerryEntity anti) {
                    anti.setClientPreviewPhase(devilMode ? 3 : 1);
                }
                float dynamicScale = preview.showcaseScale() * (stageH / 128.0F);
                int clipT = Math.max(viewTop, stageY + 3);
                int clipB = Math.min(viewBottom, stageY + stageH - 3);
                float maxEntityPx = Math.max(48.0F, stageH - 34.0F);
                float entityCenterY = stageY + 14.0F + maxEntityPx / 2.0F;
                if (clipB > clipT) {
                    ArmandoElOrdenClient.setPreviewShadowOverride(preview.shadowPreview());
                    try {
                        EncyclopediaTheme.renderEntityViewport(
                                context,
                                x + 3, clipT, x + width - 3, clipB,
                                x + width / 2.0F, entityCenterY,
                                dynamicScale,
                                this.scratchPreviewTranslation.set(0.0F, preview.offsetY(), 0.0F),
                                this.previewYawDeg, this.previewPitchDeg,
                                entity, false,
                                maxEntityPx
                        );
                    } finally {
                        ArmandoElOrdenClient.setPreviewShadowOverride(null);
                    }
                }
            }
        }

        EncyclopediaTheme.drawScaledText(
                context, this.textRenderer, "Arrastra para rotar",
                x + 8, stageY + 6, 0.78F, EncyclopediaTheme.CREAM_MUTED, false
        );

        int btnY = stageY + stageH - 18;
        int bx = x + 6;
        String autoLabel = autoRotate3D ? "Auto: ON" : "Auto: OFF";
        int autoW = drawActionPill(
                context, bx, btnY, autoLabel,
                autoRotate3D ? ButtonStyle.EMERALD : ButtonStyle.WOOD,
                0xFFFFFFFF,
                () -> this.autoRotate3D = !this.autoRotate3D,
                mouseX, mouseY, viewTop, viewBottom
        );
        bx += autoW + 4;

        int resetW = drawActionPill(
                context, bx, btnY, "Reset",
                ButtonStyle.WOOD, EncyclopediaTheme.CREAM_PRIMARY,
                () -> {
                    if (preview != null) {
                        this.previewYawDeg = preview.defaultYawDeg();
                        this.previewPitchDeg = preview.defaultPitchDeg();
                    }
                    this.autoRotate3D = true;
                },
                mouseX, mouseY, viewTop, viewBottom
        );
        int leftButtonsEnd = bx + resetW + 6;

        if (preview != null && preview.supportsDevilMode()) {
            String phaseName = preview.phase2Label() != null ? preview.phase2Label() : "Modo Diablo";
            String devilLabel = phaseName + (jefriDevilModePreview ? ": ON" : ": OFF");
            int maxPhaseW = Math.max(68, (x + width - 6) - leftButtonsEnd);
            int naturalW = Math.round(this.textRenderer.getWidth(devilLabel) * 0.90F) + 12;
            int dw = Math.min(naturalW, maxPhaseW);
            int dx = x + width - dw - 6;
            int dh = 14;
            boolean hover = mouseY >= viewTop && mouseY < viewBottom && isOver(mouseX, mouseY, dx, btnY, dw, dh);
            ButtonStyle style = jefriDevilModePreview ? ButtonStyle.SCARLET_GOLD : ButtonStyle.WOOD;
            EncyclopediaTheme.drawMinecraftButton(context, dx, btnY, dw, dh, hover, style);
            float textScale = Math.min(0.90F, (dw - 8.0F) / Math.max(1, this.textRenderer.getWidth(devilLabel)));
            EncyclopediaTheme.drawCenteredScaledText(
                    context, this.textRenderer, devilLabel,
                    dx + dw / 2.0F, btnY + 3.5F, textScale, 0xFFFFFFFF, false
            );
            registerDetailTarget(
                    dx, btnY, dw, dh,
                    () -> this.jefriDevilModePreview = !this.jefriDevilModePreview,
                    null, null, viewTop, viewBottom
            );
        }

        return stageY + stageH;
    }

    @Nullable
    private LivingEntity getOrCreatePreviewEntity(@Nullable EntityPreviewConfig preview) {
        if (preview == null) {
            return null;
        }
        LivingEntity entity = getOrCreatePreviewEntity(preview.entityTypeSupplier().get());
        if (entity != null) {
            // La entidad de vista previa se comparte entre la versión normal y la Anti.
            boolean anti = preview.antiClonePreview();
            if (entity instanceof pruebano1.modid.entity.JefriPensteinEntity e) {
                e.setAntiClone(anti);
            } else if (entity instanceof pruebano1.modid.entity.JoseTorresEntity e) {
                e.setAntiClone(anti);
            } else if (entity instanceof pruebano1.modid.entity.CharlieKirkEntity e) {
                e.setAntiClone(anti);
            } else if (entity instanceof pruebano1.modid.entity.DonaldTrumpEntity e) {
                e.setAntiClone(anti);
            } else if (entity instanceof pruebano1.modid.entity.ClaudiaSheinbaumEntity e) {
                e.setAntiClone(anti);
            } else if (entity instanceof pruebano1.modid.entity.DamaDelAbismoEntity e) {
                e.setAntiClone(anti);
            } else if (entity instanceof net.minecraft.entity.passive.VillagerEntity villager) {
                // Netanyahu e Israelita comparten la misma entidad de vista previa (aldeano).
                boolean netanyahu = "netanyahu".equals(preview.variant());
                villager.setVillagerData(villager.getVillagerData().withProfession(
                        netanyahu ? pruebano1.modid.village.ModVillagers.PRIMER_MINISTRO
                                : net.minecraft.village.VillagerProfession.NONE));
            }
        }
        return entity;
    }

    @Nullable
    private LivingEntity getOrCreatePreviewEntity(EntityType<? extends LivingEntity> type) {
        if (client == null || client.world == null) {
            return null;
        }
        if (this.cachedEntityWorld != client.world) {
            this.entityCache.clear();
            this.cachedEntityWorld = client.world;
        }
        return entityCache.computeIfAbsent(type, t -> {
            Entity created = t.create(client.world, SpawnReason.LOAD);
            return created instanceof LivingEntity living ? living : null;
        });
    }

    private int drawSectionHeader(DrawContext context, String title, int x, int y, int w) {
        context.drawText(this.textRenderer, title, x, y, EncyclopediaTheme.INK_TITLE, false);
        int tw = this.textRenderer.getWidth(title) + 6;
        if (tw < w - 8) {
            context.fill(x + tw, y + 4, x + w, y + 5, EncyclopediaTheme.PARCHMENT_RULE);
        }
        return y + 13;
    }

    private void drawStatCard(DrawContext context, StatInfo stat, int x, int y, int w, int h) {
        EncyclopediaTheme.drawParchmentCard(context, x, y, w, h, false, false);
        EncyclopediaTheme.drawScaledText(context, this.textRenderer, stat.label(), x + 6, y + 4, 0.80F, EncyclopediaTheme.INK_MUTED, false);
        // Sección auxiliar
        context.fill(x + 3, y + 14, x + w - 3, y + h - 3, EncyclopediaTheme.WOOD_DARK);
        EncyclopediaTheme.drawScaledText(context, this.textRenderer, stat.value(), x + 6, y + 16.5F, 0.86F, stat.valueColor(), false);
    }

    private int drawStructureFeatureCard(
            DrawContext context, StructureFeatureInfo feature,
            int x, int y, int w, int mouseX, int mouseY, int viewTop, int viewBottom
    ) {
        List<OrderedText> detailLines = getCachedWrappedLines(feature, feature.detail(), w - 38);
        int h = Math.max(30, 18 + detailLines.size() * 9);
        boolean clickable = feature.targetEntryId() != null && !isHiddenEntry(feature.targetEntryId());
        boolean hover = mouseY >= viewTop && mouseY < viewBottom && isOver(mouseX, mouseY, x, y, w, h);

        EncyclopediaTheme.drawParchmentCard(context, x, y, w, h, hover && clickable, false);
        context.fill(x + 1, y + 1, x + 3, y + h - 1, EncyclopediaTheme.GOLD_DEEP);

        ItemStack icon = feature.getIcon();
        EncyclopediaTheme.drawScaledItem(context, icon, x + 16, y + 15.0F, hover ? 1.12F : 0.95F);

        context.drawText(this.textRenderer, feature.title(), x + 30, y + 5, EncyclopediaTheme.INK_TITLE, false);
        if (clickable) {
            String linkTag = "Ver →";
            int lw = this.textRenderer.getWidth(linkTag);
            context.drawText(this.textRenderer, linkTag, x + w - lw - 6, y + 5, EncyclopediaTheme.INK_SCARLET, false);
        }

        int dy = y + 16;
        for (OrderedText line : detailLines) {
            context.drawText(this.textRenderer, line, x + 30, dy, EncyclopediaTheme.INK_BODY, false);
            dy += 9;
        }

        registerDetailTarget(
                x, y, w, h,
                clickable ? () -> navigateToEntryId(feature.targetEntryId()) : null,
                icon,
                null,
                viewTop, viewBottom
        );
        return y + h + 5;
    }

    private int drawStructureStepCard(
            DrawContext context, StructureStepInfo step,
            int x, int y, int w, int mouseX, int mouseY, int viewTop, int viewBottom
    ) {
        ItemStack icon = step.getIcon();
        List<OrderedText> lines = getCachedWrappedLines(step, step.instruction(), w - 42);
        int h = Math.max(icon.isEmpty() ? 32 : 44, 22 + lines.size() * 9);
        boolean clickable = step.targetEntryId() != null && !isHiddenEntry(step.targetEntryId());
        boolean hover = mouseY >= viewTop && mouseY < viewBottom && isOver(mouseX, mouseY, x, y, w, h);

        EncyclopediaTheme.drawParchmentCard(context, x, y, w, h, hover && clickable, false);

        int badgeSize = 14;
        int bx = x + 6;
        int by = y + 6;
        context.fill(bx, by, bx + badgeSize, by + badgeSize, EncyclopediaTheme.SCARLET_MAIN);
        context.drawBorder(bx, by, badgeSize, badgeSize, EncyclopediaTheme.GOLD_MAIN);
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, String.valueOf(step.stepNumber()),
                bx + badgeSize / 2.0F, by + 3.0F, 0.95F, 0xFFFFFFFF, false
        );

        if (!icon.isEmpty()) {
            EncyclopediaTheme.drawScaledItem(context, icon, bx + badgeSize / 2.0F, by + badgeSize + 10.0F, hover ? 1.05F : 0.85F);
        }

        context.drawText(this.textRenderer, step.title(), x + 28, y + 6, EncyclopediaTheme.INK_SCARLET, false);
        int ty = y + 17;
        for (OrderedText line : lines) {
            context.drawText(this.textRenderer, line, x + 28, ty, EncyclopediaTheme.INK_BODY, false);
            ty += 9;
        }

        registerDetailTarget(
                x, y, w, h,
                clickable ? () -> navigateToEntryId(step.targetEntryId()) : null,
                icon,
                null,
                viewTop, viewBottom
        );
        return y + h + 5;
    }

    private int drawEffectCard(DrawContext context, EffectInfo effect, int x, int y, int w) {
        List<OrderedText> detailLines = getCachedWrappedLines(effect, effect.detail(), w - 16);
        int h = 16 + detailLines.size() * 9;
        EncyclopediaTheme.drawParchmentCard(context, x, y, w, h, false, false);
        context.fill(x + 1, y + 1, x + 4, y + h - 1, effect.accentColor());

        context.drawText(this.textRenderer, effect.name(), x + 8, y + 4, EncyclopediaTheme.INK_TITLE, false);
        int dy = y + 14;
        for (OrderedText line : detailLines) {
            context.drawText(this.textRenderer, line, x + 8, dy, EncyclopediaTheme.INK_BODY, false);
            dy += 9;
        }
        return y + h + 4;
    }

    private boolean isDropSpoilerLocked(DropInfo drop, ItemStack icon) {
        if (drop.targetEntryId() != null && isHiddenEntry(drop.targetEntryId())) {
            return true;
        }
        return !icon.isEmpty() && ClientDungeonProgression.isItemSpoilerLocked(icon);
    }

    private int drawDropCard(
            DrawContext context, DropInfo drop,
            int x, int y, int w, int mouseX, int mouseY, int viewTop, int viewBottom
    ) {
        int h = 24;
        ItemStack icon = drop.getIcon();
        boolean locked = isDropSpoilerLocked(drop, icon);
        boolean clickable = !locked && drop.targetEntryId() != null;
        boolean hover = mouseY >= viewTop && mouseY < viewBottom && isOver(mouseX, mouseY, x, y, w, h);

        EncyclopediaTheme.drawParchmentCard(context, x, y, w, h, hover && clickable, locked);

        if (locked) {
            ItemStack silhouetteStack = icon.isEmpty() ? ItemStack.EMPTY : getPlainStack(icon.getItem());
            EncyclopediaTheme.drawScaledItem(context, silhouetteStack, x + 13, y + h / 2.0F, 0.90F, true);
            EncyclopediaTheme.drawPixelPadlock(context, x + 20, y + h - 5);
            context.drawText(this.textRenderer, "???", x + 27, y + 8, EncyclopediaTheme.INK_MUTED, false);
        } else {
            EncyclopediaTheme.drawScaledItem(context, icon, x + 13, y + h / 2.0F, hover ? 1.12F : 0.90F);
            context.drawText(this.textRenderer, drop.name(), x + 27, y + 8, EncyclopediaTheme.INK_TITLE, false);
        }

        String right = drop.detail() + (clickable ? " →" : "");
        int rw = this.textRenderer.getWidth(right);
        context.drawText(
                this.textRenderer, right, x + w - rw - 6, y + 8,
                locked ? EncyclopediaTheme.INK_MUTED
                        : (clickable ? EncyclopediaTheme.INK_LINK : EncyclopediaTheme.INK_SCARLET),
                false
        );

        registerDetailTarget(
                x, y, w, h,
                clickable ? () -> navigateToEntryId(drop.targetEntryId()) : null,
                locked ? null : icon,
                locked ? List.of(
                        Text.literal("???").formatted(Formatting.GOLD),
                        Text.literal("Premio sin descubrir").formatted(Formatting.GRAY)
                ) : null,
                viewTop, viewBottom
        );
        return y + h + 4;
    }

    private int drawObtainingCard(
            DrawContext context, ObtainingMethod method,
            int x, int y, int w, int mouseX, int mouseY, int viewTop, int viewBottom
    ) {
        int innerPad = 8;
        List<OrderedText> noteLines = method.note().isEmpty()
                ? List.of()
                : getCachedWrappedLines(method, method.note(), w - innerPad * 2);

        if (method.type() == ObtainingType.CRAFTING_SHAPED || method.type() == ObtainingType.CRAFTING_SHAPELESS) {
            int slot = 22;
            int gap = 2;
            int gridSize = slot * 3 + gap * 2;
            boolean compact = w < 220;
            int contentH = compact ? (gridSize + 36) : Math.max(gridSize, 32);
            int noteH = noteLines.isEmpty() ? 0 : (noteLines.size() * 9 + 6);
            int cardH = 18 + contentH + noteH + 6;

            EncyclopediaTheme.drawParchmentCard(context, x, y, w, cardH, false, false);
            context.drawText(this.textRenderer, method.title(), x + innerPad, y + 5, EncyclopediaTheme.INK_MUTED, false);

            int gx = x + innerPad;
            int gy = y + 17;
            for (int idx = 0; idx < 9; idx++) {
                SlotRef ref = idx < method.inputs().size() ? method.inputs().get(idx) : SlotRef.empty();
                int col = idx % 3;
                int row = idx / 3;
                drawRecipeSlot(context, ref, gx + col * (slot + gap), gy + row * (slot + gap), slot, mouseX, mouseY, viewTop, viewBottom);
            }

            int arrowX = compact ? (gx + 10) : (gx + gridSize + 10);
            int arrowY = compact ? (gy + gridSize + 10) : (gy + gridSize / 2 - 4);
            context.drawText(this.textRenderer, "⟹", arrowX, arrowY, EncyclopediaTheme.INK_SCARLET, false);

            int outSize = 26;
            int outX = arrowX + 18;
            int outY = compact ? (gy + gridSize + 2) : (gy + (gridSize - outSize) / 2);
            drawRecipeSlot(context, method.output(), outX, outY, outSize, mouseX, mouseY, viewTop, viewBottom);

            if (!compact) {
                ItemStack outStack = method.output().getStack();
                if (!outStack.isEmpty()) {
                    boolean outLocked = method.output().isDynamic() && ClientDungeonProgression.isItemSpoilerLocked(outStack);
                    String outPlain = outLocked
                            ? "??? (Potenciada)"
                            : outStack.getName().getString();
                    int outColor = outLocked ? EncyclopediaTheme.INK_MUTED : EncyclopediaTheme.INK_TITLE;
                    int labelX = outX + outSize + 8;
                    int labelMaxW = Math.max(30, x + w - labelX - innerPad);
                    List<OrderedText> outLines = method.output().isDynamic()
                            ? this.textRenderer.wrapLines(Text.literal(outPlain), labelMaxW)
                            : getCachedWrappedLines("out_" + method.title() + "_" + outPlain, outPlain, labelMaxW);
                    int ly = outY + 4;
                    for (OrderedText ol : outLines) {
                        context.drawText(this.textRenderer, ol, labelX, ly, outColor, false);
                        ly += 10;
                    }
                    if (outStack.getCount() > 1) {
                        context.drawText(this.textRenderer, "x" + outStack.getCount(), labelX, ly, EncyclopediaTheme.INK_SCARLET, false);
                    }
                }
            }

            int ny = gy + contentH + 4;
            for (OrderedText nl : noteLines) {
                context.drawText(this.textRenderer, nl, x + innerPad, ny, EncyclopediaTheme.INK_MUTED, false);
                ny += 9;
            }
            return y + cardH + 5;
        }

        if (method.type() == ObtainingType.SMITHING) {
            int slot = 22;
            boolean compact = w < 220;
            int rowH = compact ? (slot * 2 + 12) : slot;
            int noteH = noteLines.isEmpty() ? 0 : (noteLines.size() * 9 + 5);
            int cardH = 18 + rowH + 6 + noteH + 6;
            EncyclopediaTheme.drawParchmentCard(context, x, y, w, cardH, false, false);
            context.drawText(this.textRenderer, method.title(), x + innerPad, y + 5, EncyclopediaTheme.INK_MUTED, false);

            SlotRef template = method.inputs().size() > 0 ? method.inputs().get(0) : SlotRef.empty();
            SlotRef base = method.inputs().size() > 1 ? method.inputs().get(1) : SlotRef.empty();
            SlotRef addition = method.inputs().size() > 2 ? method.inputs().get(2) : SlotRef.empty();

            int sx = x + innerPad;
            int sy = y + 17;
            drawRecipeSlot(context, template, sx, sy, slot, mouseX, mouseY, viewTop, viewBottom);
            context.drawText(this.textRenderer, "+", sx + slot + 3, sy + 7, EncyclopediaTheme.INK_MUTED, false);
            int bx = sx + slot + 12;
            drawRecipeSlot(context, base, bx, sy, slot, mouseX, mouseY, viewTop, viewBottom);
            context.drawText(this.textRenderer, "+", bx + slot + 3, sy + 7, EncyclopediaTheme.INK_MUTED, false);
            int ax = bx + slot + 12;
            drawRecipeSlot(context, addition, ax, sy, slot, mouseX, mouseY, viewTop, viewBottom);

            int arrowX = compact ? sx : (ax + slot + 8);
            int arrowY = compact ? (sy + slot + 10) : (sy + 7);
            context.drawText(this.textRenderer, "=>", arrowX, arrowY, EncyclopediaTheme.INK_SCARLET, false);

            int outSize = 24;
            int outX = arrowX + 18;
            int outY = compact ? (sy + slot + 3) : (sy - 1);
            drawRecipeSlot(context, method.output(), outX, outY, outSize, mouseX, mouseY, viewTop, viewBottom);

            ItemStack outStack = method.output().getStack();
            if (!outStack.isEmpty()) {
                int labelX = outX + outSize + 6;
                int labelMaxW = x + w - labelX - innerPad;
                if (labelMaxW >= 42) {
                    String outPlain = outStack.getName().getString();
                    List<OrderedText> outLines = getCachedWrappedLines("sm_" + outPlain, outPlain, labelMaxW);
                    int ly = outY + 3;
                    for (OrderedText ol : outLines) {
                        context.drawText(this.textRenderer, ol, labelX, ly, EncyclopediaTheme.INK_TITLE, false);
                        ly += 10;
                    }
                }
            }

            int ny = sy + rowH + 6;
            for (OrderedText nl : noteLines) {
                context.drawText(this.textRenderer, nl, x + innerPad, ny, EncyclopediaTheme.INK_MUTED, false);
                ny += 9;
            }
            return y + cardH + 5;
        }

        if (method.type() == ObtainingType.SMELTING || method.type() == ObtainingType.BLASTING) {
            int slot = 24;
            int noteH = noteLines.isEmpty() ? 0 : (noteLines.size() * 9 + 4);
            int cardH = 18 + slot + 6 + noteH + 6;
            EncyclopediaTheme.drawParchmentCard(context, x, y, w, cardH, false, false);
            context.drawText(this.textRenderer, method.title(), x + innerPad, y + 5, EncyclopediaTheme.INK_MUTED, false);

            int rowY = y + 17;
            SlotRef input = method.inputs().isEmpty() ? SlotRef.empty() : method.inputs().get(0);
            drawRecipeSlot(context, input, x + innerPad, rowY, slot, mouseX, mouseY, viewTop, viewBottom);
            context.drawText(this.textRenderer, "=>", x + innerPad + slot + 10, rowY + 8, EncyclopediaTheme.INK_SCARLET, false);
            drawRecipeSlot(context, method.output(), x + innerPad + slot + 36, rowY, slot, mouseX, mouseY, viewTop, viewBottom);

            ItemStack outStack = method.output().getStack();
            if (!outStack.isEmpty()) {
                context.drawText(this.textRenderer, outStack.getName().getString(), x + innerPad + slot + 66, rowY + 8, EncyclopediaTheme.INK_TITLE, false);
            }

            int ny = rowY + slot + 5;
            for (OrderedText nl : noteLines) {
                context.drawText(this.textRenderer, nl, x + innerPad, ny, EncyclopediaTheme.INK_MUTED, false);
                ny += 9;
            }
            return y + cardH + 5;
        }

        int slot = 24;
        List<OrderedText> infoWrapped = getCachedWrappedLines("info_" + method.note(), method.note(), w - innerPad * 2 - slot - 8);
        int textH = Math.max(slot, infoWrapped.size() * 9 + 4);
        int cardH = 18 + textH + 8;
        EncyclopediaTheme.drawParchmentCard(context, x, y, w, cardH, false, false);
        context.drawText(this.textRenderer, method.title(), x + innerPad, y + 5, EncyclopediaTheme.INK_MUTED, false);

        SlotRef iconRef = method.inputs().isEmpty() ? SlotRef.empty() : method.inputs().get(0);
        drawRecipeSlot(context, iconRef, x + innerPad, y + 18, slot, mouseX, mouseY, viewTop, viewBottom);
        int ty = y + 19;
        for (OrderedText line : infoWrapped) {
            context.drawText(this.textRenderer, line, x + innerPad + slot + 8, ty, EncyclopediaTheme.INK_BODY, false);
            ty += 9;
        }
        return y + cardH + 5;
    }

    private void drawRecipeSlot(
            DrawContext context, SlotRef ref,
            int x, int y, int size, int mouseX, int mouseY, int viewTop, int viewBottom
    ) {
        ItemStack stack = ref.getStack();
        boolean itemLocked = ref.isDynamic() && ClientDungeonProgression.isItemSpoilerLocked(stack);
        boolean hasLink = !itemLocked && ref.targetEntryId() != null && !stack.isEmpty() && !isHiddenEntry(ref.targetEntryId());
        boolean hover = !stack.isEmpty() && mouseY >= viewTop && mouseY < viewBottom && isOver(mouseX, mouseY, x, y, size, size);

        EncyclopediaTheme.drawMinecraftSlot(
                context, x, y, size, hover, false,
                hasLink ? EncyclopediaTheme.SCARLET_MAIN : EncyclopediaTheme.GOLD_DEEP
        );

        if (!stack.isEmpty()) {
            ItemStack drawnStack = itemLocked ? getPlainStack(stack.getItem()) : stack;
            float zoom = (!itemLocked && hover) ? 1.22F : 1.0F;
            EncyclopediaTheme.drawScaledItem(context, drawnStack, x + size / 2.0F, y + size / 2.0F, ((size - 4) / 16.0F) * zoom, itemLocked);
            if (itemLocked) {
                EncyclopediaTheme.drawPixelPadlock(context, x + size - 5, y + size - 5);
            } else if (stack.getCount() > 1) {
                String cnt = String.valueOf(stack.getCount());
                int cw = this.textRenderer.getWidth(cnt);
                context.fill(x + size - cw - 2, y + size - 10, x + size, y + size - 1, 0xCC140B06);
                context.drawText(this.textRenderer, cnt, x + size - cw - 1, y + size - 9, 0xFFFFFFFF, false);
            }
            if (itemLocked) {
                registerDetailTarget(
                        x, y, size, size,
                        null, null,
                        List.of(
                                Text.literal("??? · Comida sin descubrir").formatted(Formatting.GOLD),
                                Text.literal("Avanza de etapa o analízala con la Lupa para revelarla.").formatted(Formatting.GRAY)
                        ),
                        viewTop, viewBottom
                );
            } else {
                registerDetailTarget(
                        x, y, size, size,
                        hasLink ? () -> navigateToEntryId(ref.targetEntryId()) : null,
                        stack,
                        null,
                        viewTop, viewBottom
                );
            }
        }
    }

    private int drawRarityBadge(DrawContext context, EncyclopediaRarity rarity, int x, int y) {
        String label = rarity.getDisplayName();
        int w = Math.round(this.textRenderer.getWidth(label) * 0.85F) + 8;
        int h = 11;
        context.fill(x, y, x + w, y + h, rarity.getBadgeBackground());
        context.drawBorder(x, y, w, h, rarity.getBorderColor());
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, label,
                x + w / 2.0F, y + 2.5F, 0.85F, rarity.getTextColor(), false
        );
        return w;
    }

    private int drawActionPill(
            DrawContext context, int x, int y, String label,
            ButtonStyle style, int textColor, Runnable onClick,
            int mouseX, int mouseY, int viewTop, int viewBottom
    ) {
        int w = this.textRenderer.getWidth(label) + 12;
        int h = 14;
        boolean hover = mouseY >= viewTop && mouseY < viewBottom && isOver(mouseX, mouseY, x, y, w, h);
        EncyclopediaTheme.drawMinecraftButton(context, x, y, w, h, hover, style);
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, label,
                x + w / 2.0F, y + 3.5F, 0.90F, textColor, false
        );
        registerDetailTarget(x, y, w, h, onClick, null, null, viewTop, viewBottom);
        return w;
    }

    private void registerDetailTarget(
            int x, int y, int w, int h,
            @Nullable Runnable onClick,
            @Nullable ItemStack tooltipStack,
            @Nullable List<Text> customTooltip,
            int viewTop, int viewBottom
    ) {
        int cy1 = Math.max(y, viewTop);
        int cy2 = Math.min(y + h, viewBottom);
        if (cy2 <= cy1) {
            return;
        }
        HitTarget target = new HitTarget(x, cy1, w, cy2 - cy1, onClick, tooltipStack, customTooltip);
        this.detailTargets.add(target);
        if (target.contains(this.currentMouseX, this.currentMouseY)) {
            if (tooltipStack != null && !tooltipStack.isEmpty()) {
                this.pendingTooltipStack = tooltipStack;
            } else if (customTooltip != null) {
                this.pendingTooltipLines = customTooltip;
            }
        }
    }

    private void renderGridEntryTooltip(DrawContext context, EncyclopediaEntry entry, int mouseX, int mouseY) {
        if (isEntryLocked(entry)) {
            List<Text> lockedLines = new ArrayList<>();
            lockedLines.add(Text.literal("??? · " + entry.getTypeLabel()).formatted(Formatting.GOLD));
            if (entry.getStage() != null) {
                lockedLines.add(Text.literal("Etapa: " + entry.getStage().getDungeonDisplayName()).formatted(Formatting.GRAY));
            }
            lockedLines.add(Text.literal("Usa la Lupa o avanza etapa · Clic para ver pista").formatted(Formatting.YELLOW));
            context.drawTooltip(this.textRenderer, lockedLines, mouseX, mouseY);
            return;
        }

        List<Text> lines = new ArrayList<>();
        lines.add(Text.literal(entry.getName()));
        lines.add(Text.literal(entry.getRarity().getDisplayName() + " · " + entry.getTypeLabel()).withColor(entry.getRarity().getTextColor()));
        if (entry.isEntityEntry()) {
            lines.add(Text.literal("Clic para inspeccionar").formatted(Formatting.AQUA));
        } else if (entry.belongsTo(EncyclopediaCategory.STRUCTURES)) {
            lines.add(Text.literal("Clic para ver guía y contenido").formatted(Formatting.GOLD));
        }
        context.drawTooltip(this.textRenderer, lines, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        if (isOver(mouseX, mouseY, closeBtnX, closeBtnY, closeBtnW, closeBtnH)) {
            this.close();
            return true;
        }

        if (isOver(mouseX, mouseY, progressionBtnX, progressionBtnY, progressionBtnW, progressionBtnH)) {
            openDungeonProgressionMap();
            return true;
        }

        if (isOver(mouseX, mouseY, dailyBtnX, dailyBtnY, dailyBtnW, dailyBtnH)) {
            openDailyMissionsScreen();
            return true;
        }

        if (!searchQuery.isEmpty() && isOver(mouseX, mouseY, clearSearchX, clearSearchY, clearSearchSize, clearSearchSize)) {
            this.searchQuery = "";
            if (this.searchField != null) {
                this.searchField.setText("");
                this.searchField.setFocused(true);
            }
            return true;
        }

        if (isOver(mouseX, mouseY, searchBoxX, searchBoxY, searchBoxW, searchBoxH)) {
            if (this.searchField != null) {
                this.searchField.setFocused(true);
                this.setFocused(this.searchField);
            }
            return super.mouseClicked(mouseX, mouseY, button);
        } else if (this.searchField != null && this.searchField.isFocused()) {
            this.searchField.setFocused(false);
        }

        if (isOver(mouseX, mouseY, sidebarToggleX, sidebarToggleY, sidebarToggleW, sidebarToggleH)) {
            toggleSidebar();
            return true;
        }

        int listTop = sidebarY + 18;
        int listBottom = sidebarY + sidebarH - 4;
        if (!sidebarCollapsed && mouseX >= sidebarX && mouseX < sidebarX + sidebarW && mouseY >= listTop && mouseY < listBottom) {
            EncyclopediaCategory[] cats = EncyclopediaCategory.values();
            int cardH = getSidebarCardHeight();
            int cardW = sidebarW - 10;
            int cardX = sidebarX + 5;
            for (int i = 0; i < cats.length; i++) {
                int cy = listTop + getSidebarCardTop(cats, i, cardH) - sidebarScroll;
                if (isOver(mouseX, mouseY, cardX, cy, cardW, cardH)) {
                    selectCategory(cats[i]);
                    return true;
                }
            }
        }

        if (mouseX >= gridX && mouseX < gridX + gridW && mouseY >= gridY && mouseY < gridY + gridH) {
            int slotSize = getSlotSize();
            for (GridSlotLayout slot : this.gridSlots) {
                int sx = slot.x();
                int sy = gridY + slot.y() - gridScroll;
                if (isOver(mouseX, mouseY, sx, sy, slotSize, slotSize)) {
                    playBookTurnSound();
                    selectEntry(slot.entry(), true);
                    return true;
                }
            }
        }

        for (int i = socialTargets.size() - 1; i >= 0; i--) {
            HitTarget target = socialTargets.get(i);
            if (target.onClick() != null && target.contains(mouseX, mouseY)) {
                target.onClick().run();
                return true;
            }
        }

        for (int i = detailTargets.size() - 1; i >= 0; i--) {
            HitTarget target = detailTargets.get(i);
            if (target.onClick() != null && target.contains(mouseX, mouseY)) {
                playBookTurnSound();
                target.onClick().run();
                return true;
            }
        }

        if (stageBoxW > 0 && !isEntryLocked(selectedEntry) && isOver(mouseX, mouseY, stageBoxX, stageBoxY, stageBoxW, stageBoxH)) {
            this.draggingStage3D = true;
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            this.draggingStage3D = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (draggingStage3D && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            this.autoRotate3D = false;
            this.previewYawDeg = (this.previewYawDeg + (float) deltaX * 1.25F) % 360.0F;
            this.previewPitchDeg = MathHelper.clamp(this.previewPitchDeg - (float) deltaY * 0.70F, -45.0F, 55.0F);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int step = (int) Math.round(-verticalAmount * 24.0);
        if (!sidebarCollapsed && mouseX >= sidebarX && mouseX < sidebarX + sidebarW) {
            sidebarScroll = MathHelper.clamp(sidebarScroll + step, 0, sidebarMaxScroll);
            return true;
        }
        if (mouseX >= centerX && mouseX < centerX + centerW) {
            gridScroll = MathHelper.clamp(gridScroll + step, 0, gridMaxScroll);
            return true;
        }
        if (mouseX >= detailX && mouseX < detailX + detailW) {
            detailScroll = MathHelper.clamp(detailScroll + step, 0, detailMaxScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.searchField != null && this.searchField.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                this.searchField.setFocused(false);
                this.setFocused(null);
                return true;
            }
            if (this.searchField.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
            return true;
        }

        if (Prueba_no1Client.getEncyclopediaKey() != null && Prueba_no1Client.getEncyclopediaKey().matchesKey(keyCode, scanCode)) {
            this.close();
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_TAB) {
            toggleSidebar();
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_P) {
            openDungeonProgressionMap();
            return true;
        }

        if (Prueba_no1Client.getDailyMissionsKey() != null
                && Prueba_no1Client.getDailyMissionsKey().matchesKey(keyCode, scanCode)) {
            openDailyMissionsScreen();
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_SLASH || (keyCode == GLFW.GLFW_KEY_F && hasControlDown())) {
            if (this.searchField != null) {
                this.searchField.setFocused(true);
                this.setFocused(this.searchField);
                return true;
            }
        }

        if (!gridSlots.isEmpty() && handleArrowNavigation(keyCode)) {
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private boolean handleArrowNavigation(int keyCode) {
        if (gridSlots.isEmpty()) {
            return false;
        }
        int curIdx = 0;
        if (selectedEntry != null) {
            for (int i = 0; i < gridSlots.size(); i++) {
                if (gridSlots.get(i).entry().equals(selectedEntry)) {
                    curIdx = i;
                    break;
                }
            }
        }
        int nextIdx;
        if (keyCode == GLFW.GLFW_KEY_LEFT) {
            nextIdx = Math.max(0, curIdx - 1);
        } else if (keyCode == GLFW.GLFW_KEY_RIGHT) {
            nextIdx = Math.min(gridSlots.size() - 1, curIdx + 1);
        } else if (keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_DOWN) {
            GridSlotLayout cur = gridSlots.get(curIdx);
            int bestIdx = curIdx;
            int targetRowY = -1;
            if (keyCode == GLFW.GLFW_KEY_UP) {
                for (int i = curIdx - 1; i >= 0; i--) {
                    int sy = gridSlots.get(i).y();
                    if (sy < cur.y()) {
                        if (targetRowY == -1 || sy == targetRowY) {
                            targetRowY = sy;
                            if (bestIdx == curIdx || Math.abs(gridSlots.get(i).x() - cur.x()) < Math.abs(gridSlots.get(bestIdx).x() - cur.x())) {
                                bestIdx = i;
                            }
                        } else {
                            break;
                        }
                    }
                }
            } else {
                for (int i = curIdx + 1; i < gridSlots.size(); i++) {
                    int sy = gridSlots.get(i).y();
                    if (sy > cur.y()) {
                        if (targetRowY == -1 || sy == targetRowY) {
                            targetRowY = sy;
                            if (bestIdx == curIdx || Math.abs(gridSlots.get(i).x() - cur.x()) < Math.abs(gridSlots.get(bestIdx).x() - cur.x())) {
                                bestIdx = i;
                            }
                        } else {
                            break;
                        }
                    }
                }
            }
            nextIdx = bestIdx;
        } else {
            return false;
        }
        if (nextIdx != curIdx) {
            playBookTurnSound();
        }
        selectEntry(gridSlots.get(nextIdx).entry(), true);
        ensureSelectedVisibleInGrid();
        return true;
    }

    private int getSlotSize() {
        return gridW >= 260 ? 36 : 32;
    }

    private int getSlotGap() {
        return 4;
    }

    private int getGridColumns() {
        int available = Math.max(32, gridW - 8);
        int step = getSlotSize() + getSlotGap();
        return Math.max(1, (available + getSlotGap()) / step);
    }

    private static boolean isOver(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
