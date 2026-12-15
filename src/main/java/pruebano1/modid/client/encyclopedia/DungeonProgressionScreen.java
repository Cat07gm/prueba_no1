package pruebano1.modid.client.encyclopedia;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.sound.PositionedSoundInstance;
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
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1Client;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme.ButtonStyle;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme.NodeFrameKind;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme.NodeVisualState;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class DungeonProgressionScreen extends Screen {

    private static final class ProgressionNode {
        private final int index;
        private final String romanStep;
        @Nullable
        private final DungeonStage stage;
        @Nullable
        private final String bossEntityEntryId;
        private final boolean isMiniBoss;
        @Nullable
        private final String miniBossId;
        private final int connectFromIndex;
        private final int baseSize;
        private final String revealedTitle;
        private final String revealedBossLabel;
        private final String shortDescription;
        private final String howToReach;
        private final String revealedKeyName;
        private final Supplier<ItemStack> keyStackSupplier;
        @Nullable
        private final Supplier<EntityType<? extends LivingEntity>> bossEntitySupplier;
        private final float gridEntityScale;
        private final float showcaseEntityScale;
        private final float entityOffsetY;
        private final boolean twinMysteryBosses;
        private final boolean antiClone;
        @Nullable
        private final String encyclopediaEntryId;
        private final NodeFrameKind frameKind;
        private final int mapX;
        private final int mapY;
        @Nullable
        private ItemStack cachedKeyStack;

        ProgressionNode(
                int index,
                String romanStep,
                @Nullable DungeonStage stage,
                @Nullable String bossEntityEntryId,
                boolean isMiniBoss,
                @Nullable String miniBossId,
                int connectFromIndex,
                int baseSize,
                String revealedTitle,
                String revealedBossLabel,
                String shortDescription,
                String howToReach,
                String revealedKeyName,
                Supplier<ItemStack> keyStackSupplier,
                @Nullable Supplier<EntityType<? extends LivingEntity>> bossEntitySupplier,
                float gridEntityScale,
                float showcaseEntityScale,
                float entityOffsetY,
                boolean twinMysteryBosses,
                @Nullable String encyclopediaEntryId,
                NodeFrameKind frameKind,
                int mapX,
                int mapY
        ) {
            this(
                    index, romanStep, stage, bossEntityEntryId, isMiniBoss, miniBossId,
                    connectFromIndex, baseSize, revealedTitle, revealedBossLabel, shortDescription,
                    howToReach, revealedKeyName, keyStackSupplier, bossEntitySupplier,
                    gridEntityScale, showcaseEntityScale, entityOffsetY, twinMysteryBosses,
                    false, encyclopediaEntryId, frameKind, mapX, mapY
            );
        }

        ProgressionNode(
                int index,
                String romanStep,
                @Nullable DungeonStage stage,
                @Nullable String bossEntityEntryId,
                boolean isMiniBoss,
                @Nullable String miniBossId,
                int connectFromIndex,
                int baseSize,
                String revealedTitle,
                String revealedBossLabel,
                String shortDescription,
                String howToReach,
                String revealedKeyName,
                Supplier<ItemStack> keyStackSupplier,
                @Nullable Supplier<EntityType<? extends LivingEntity>> bossEntitySupplier,
                float gridEntityScale,
                float showcaseEntityScale,
                float entityOffsetY,
                boolean twinMysteryBosses,
                boolean antiClone,
                @Nullable String encyclopediaEntryId,
                NodeFrameKind frameKind,
                int mapX,
                int mapY
        ) {
            this.index = index;
            this.romanStep = romanStep;
            this.stage = stage;
            this.bossEntityEntryId = bossEntityEntryId;
            this.isMiniBoss = isMiniBoss;
            this.miniBossId = miniBossId;
            this.connectFromIndex = connectFromIndex;
            this.baseSize = baseSize;
            this.revealedTitle = revealedTitle;
            this.revealedBossLabel = revealedBossLabel;
            this.shortDescription = shortDescription;
            this.howToReach = howToReach;
            this.revealedKeyName = revealedKeyName;
            this.keyStackSupplier = keyStackSupplier;
            this.bossEntitySupplier = bossEntitySupplier;
            this.gridEntityScale = gridEntityScale;
            this.showcaseEntityScale = showcaseEntityScale;
            this.entityOffsetY = entityOffsetY;
            this.twinMysteryBosses = twinMysteryBosses;
            this.antiClone = antiClone;
            this.encyclopediaEntryId = encyclopediaEntryId;
            this.frameKind = frameKind;
            this.mapX = mapX;
            this.mapY = mapY;
        }

        int index() { return index; }
        String romanStep() { return romanStep; }
        @Nullable DungeonStage stage() { return stage; }
        @Nullable String bossEntityEntryId() { return bossEntityEntryId; }
        boolean isMiniBoss() { return isMiniBoss; }
        boolean isAntiClone() { return antiClone; }
        @Nullable String miniBossId() { return miniBossId; }
        int connectFromIndex() { return connectFromIndex; }
        int baseSize() { return baseSize; }
        String revealedTitle() { return revealedTitle; }
        String revealedBossLabel() { return revealedBossLabel; }
        String shortDescription() { return shortDescription; }
        String howToReach() { return howToReach; }
        String revealedKeyName() { return revealedKeyName; }
        @Nullable Supplier<EntityType<? extends LivingEntity>> bossEntitySupplier() { return bossEntitySupplier; }
        float gridEntityScale() { return gridEntityScale; }
        float showcaseEntityScale() { return showcaseEntityScale; }
        float entityOffsetY() { return entityOffsetY; }
        boolean twinMysteryBosses() { return twinMysteryBosses; }
        @Nullable String encyclopediaEntryId() { return encyclopediaEntryId; }
        NodeFrameKind frameKind() { return frameKind; }
        int mapX() { return mapX; }
        int mapY() { return mapY; }

        ItemStack getKeyStack() {
            if (cachedKeyStack == null) {
                ItemStack stack = keyStackSupplier.get();
                cachedKeyStack = stack == null ? ItemStack.EMPTY : stack;
            }
            return cachedKeyStack;
        }
    }

    private static final List<ProgressionNode> NODES = List.of(
            new ProgressionNode(
                    0, "I",
                    DungeonStage.ISLA_PENSTEIN,
                    "entity_jefri_penstein",
                    false, null, -1, 54,
                    "Isla Penstein",
                    "Jefri Penstein",
                    "Isla privada en medio del océano profundo, llena de patrullas hostiles, botín y una mansión principal.",
                    "Consigue el mapa de Isla Penstein con un Israelita, navega hacia la isla y entrega una Orden de arresto en el Buzón de Jefri.",
                    "Orden de arresto",
                    () -> new ItemStack(ModItem.ARREST_WARRANT),
                    () -> ModEntities.JEFRI_PENSTEIN,
                    15.5F, 44.0F, 1.05F, false,
                    "isla_penstein",
                    NodeFrameKind.TASK,
                    -270, -24
            ),
            new ProgressionNode(
                    1, "II",
                    DungeonStage.CASA_JOSE_TORRES,
                    "entity_jose_torres",
                    false, null, 0, 54,
                    "Casa de José Torres",
                    "José Torres",
                    "Mansión de dos pisos en tierra firme con patios amplios, piscina trasera y un escenario al aire libre.",
                    "Intercambia su mapa con un Israelita tras superar Isla Penstein y usa el Acordeon de José Torres en el Cassete de Podcast.",
                    "Acordeon de José Torres",
                    () -> new ItemStack(ModItem.JOSE_TORRES_ACCORDION),
                    () -> ModEntities.JOSE_TORRES,
                    15.5F, 44.0F, 1.05F, false,
                    "casa_jose_torres",
                    NodeFrameKind.GOAL,
                    -135, 36
            ),
            new ProgressionNode(
                    2, "III",
                    DungeonStage.CASA_BLANCA,
                    "entity_charlie_kirk",
                    false, null, 1, 54,
                    "La Casa Blanca",
                    "Charlie Kirk + Donald Trump (Fase 2)",
                    "Complejo presidencial amurallado con jardines, helipuerto, Oficina Oval y guardias armados del Servicio Secreto.",
                    "Presenta un Permiso para portar armas en el Buzón de la entrada Sur y entra al Salón Principal de Conferencias.",
                    "Permiso para portar armas",
                    () -> new ItemStack(ModItem.GUN_PERMIT),
                    () -> ModEntities.CHARLIE_KIRK,
                    15.5F, 44.0F, 1.05F, false,
                    "casa_blanca",
                    NodeFrameKind.GOAL,
                    0, -26
            ),
            new ProgressionNode(
                    3, "IV",
                    DungeonStage.PALACIO_NACIONAL,
                    "entity_claudia_sheinbaum",
                    false, null, 2, 54,
                    "El Palacio Nacional",
                    "Claudia Sheinbaum (Mini-Jefe: AMLO)",
                    "Sede histórica frente a la Plaza de la Constitución, dividida entre el duelo contra AMLO en el Zócalo y la batalla final frente a Claudia Sheinbaum en el Patio Central.",
                    "Derrota a Charlie Kirk para obtener la Cabecita de algodón, úsala en la Estatua de AMLO para conseguir la INE y colócala en la Casilla Electoral interior.",
                    "INE en la Casilla Electoral",
                    () -> new ItemStack(ModItem.INE),
                    () -> ModEntities.CLAUDIA_SHEINBAUM,
                    12.5F, 42.0F, 1.05F, false,
                    "palacio_nacional",
                    NodeFrameKind.CHALLENGE,
                    140, 34
            ),
            new ProgressionNode(
                    4, "V",
                    DungeonStage.CISTERNA,
                    "entity_dama_del_abismo",
                    false, null, 3, 54,
                    "La Cisterna",
                    "La Niña Futbolista (Superficie) + Debani",
                    "Bosque cubierto de niebla eterna con una cancha central cuya compuerta azul oculta un enorme depósito en espiral inundado en las profundidades.",
                    "Vence a La Niña Futbolista para obtener la Ubicación de Debani, abre la tapa azul, desciende la espiral submarina y úsala en Debani.",
                    "Ubicación de Debani",
                    () -> new ItemStack(ModItem.ABYSS_SCROLL),
                    () -> ModEntities.DAMA_DEL_ABISMO,
                    15.5F, 44.0F, 1.0F, false,
                    "cisterna",
                    NodeFrameKind.GOAL,
                    275, -20
            ),
            new ProgressionNode(
                    5, "VI",
                    DungeonStage.ANTI_LON_TERRY,
                    "entity_anti_lon_terry",
                    false, null, 14, 54,
                    "Zona Anti",
                    "Anti Lon Terry (3 Fases · 2100 Corazones)",
                    "Sexta y última dungeon en las islas exteriores del End: una explanada gigante rodeada por cubos flotantes de arte moderno y sellada por un campo de fuerza unidireccional.",
                    "Viaja a las islas exteriores del End tras vencer a Debani, cruza el gran puente hacia el cubo colosal, supera el parkour de cubos y entra a la explanada central.",
                    "Entrar a la Explanada (Campo de Fuerza)",
                    () -> new ItemStack(ModBlocks.ANTI_FORCE_FIELD),
                    () -> ModEntities.ANTI_LON_TERRY,
                    12.5F, 42.0F, 1.05F, false,
                    "anti_lon_terry_dungeon",
                    NodeFrameKind.CHALLENGE,
                    610, 22
            ),
            new ProgressionNode(
                    6, "I",
                    DungeonStage.ISLA_PENSTEIN,
                    "entity_pi_didi",
                    true, "entity_pi_didi", 0, 40,
                    "Pi Didi",
                    "Pi Didi (Subjefe de Mansión)",
                    "Mini-jefe que custodia el salón central de la Gran Residencia en Isla Penstein. Su combate antecede al enfrentamiento contra Jefri Penstein.",
                    "Desembarca en Isla Penstein tras recibir la misión de Etapa I y cruza los arcos principales hacia el salón interior.",
                    "Acceso libre a la mansión",
                    () -> new ItemStack(ModBlocks.JEFRI_MAILBOX),
                    () -> ModEntities.PI_DIDI,
                    12.5F, 42.0F, 1.05F, false,
                    "entity_pi_didi",
                    NodeFrameKind.MINI_BOSS,
                    -270, -112
            ),
            new ProgressionNode(
                    7, "III",
                    DungeonStage.CASA_BLANCA,
                    "entity_donald_trump",
                    true, "entity_donald_trump", 2, 40,
                    "Donald Trump",
                    "Donald Trump (Subjefe · Fase 2)",
                    "Subjefe de corbata roja que entra en combate en cuanto Charlie Kirk cae al 50% de vida. Lanza solo ataques especiales mientras Charlie actúa de respaldo.",
                    "Supera Casa de José Torres para abrir Etapa III, invoca a Charlie Kirk con el Permiso para portar armas y llévalo a Fase 2.",
                    "Invocado en Fase 2 de Charlie Kirk",
                    () -> new ItemStack(ModItem.DONALD_TRUMP_SPAWN_EGG),
                    () -> ModEntities.DONALD_TRUMP,
                    12.5F, 42.0F, 1.05F, false,
                    "entity_donald_trump",
                    NodeFrameKind.MINI_BOSS,
                    0, 68
            ),
            new ProgressionNode(
                    8, "IV",
                    DungeonStage.PALACIO_NACIONAL,
                    "entity_amlo",
                    true, "entity_amlo", 3, 40,
                    "AMLO",
                    "AMLO (Mini-Jefe · Zócalo)",
                    "Mini-jefe apostado en la explanada del Zócalo que solo ejecuta ataques especiales con misiles aéreos, abrazos con efecto Je je, Tarjetas del Bienestar y Despensas del DIF.",
                    "Coloca la Cabecita de algodón que suelta Charlie Kirk sobre la Estatua de AMLO frente al Palacio Nacional.",
                    "Cabecita de algodón en Estatua de AMLO",
                    () -> new ItemStack(ModItem.CABECITA_DE_ALGODON),
                    () -> ModEntities.AMLO,
                    12.5F, 42.0F, 1.05F, false,
                    "entity_amlo",
                    NodeFrameKind.MINI_BOSS,
                    140, -56
            ),
            new ProgressionNode(
                    9, "V",
                    DungeonStage.CISTERNA,
                    "entity_nina_fubolita",
                    true, "entity_nina_fubolita", 4, 40,
                    "La Niña Futbolista",
                    "La Niña Futbolista (Mini-Jefe, Cancha)",
                    "Mini-jefe de la superficie de La Cisterna. Aparece una sola vez al colocar en la cancha el balón que suelta Claudia; patea balones de poco daño y al caer revela la compuerta azul.",
                    "Llega al bosque de La Cisterna tras derrotar a Claudia Sheinbaum y coloca el Balón de Fútbol sobre el césped de la cancha.",
                    "Colocar Balón de Fútbol en la cancha",
                    () -> new ItemStack(ModItem.SOCCER_BALL),
                    () -> ModEntities.NINA_FUBOLITA,
                    12.5F, 42.0F, 1.0F, false,
                    "entity_nina_fubolita",
                    NodeFrameKind.MINI_BOSS,
                    275, 72
            ),
            new ProgressionNode(
                    10, "VI",
                    DungeonStage.ANTI_LON_TERRY,
                    "entity_jefri_penstein",
                    true, "anti_jefri_penstein", 4, 40,
                    "Anti Jefri Penstein",
                    "Anti Jefri Penstein (Modo Anti)",
                    "Eco corrupto de Jefri Penstein invocado por Anti Lon Terry en Ronda 1 de Zona Anti con textura e IA alteradas.",
                    "Alcanza la Etapa VI (Zona Anti) y supera la Fase 1 de Anti Lon Terry.",
                    "Eco de Etapa VI · Zona Anti",
                    () -> new ItemStack(ModBlocks.ANTI_ERROR_CORE),
                    () -> ModEntities.JEFRI_PENSTEIN,
                    14.5F, 42.0F, 1.05F, false, true,
                    "entity_jefri_penstein",
                    NodeFrameKind.CHALLENGE,
                    400, -76
            ),
            new ProgressionNode(
                    11, "VI",
                    DungeonStage.ANTI_LON_TERRY,
                    "entity_jose_torres",
                    true, "anti_jose_torres", 4, 40,
                    "Anti José Torres",
                    "Anti José Torres (Modo Anti)",
                    "Eco corrupto de José Torres que conserva sus ataques musicales con daño glitch en Ronda 1 de Zona Anti.",
                    "Alcanza la Etapa VI (Zona Anti) y supera la Fase 1 de Anti Lon Terry.",
                    "Eco de Etapa VI · Zona Anti",
                    () -> new ItemStack(ModBlocks.ANTI_ERROR_CORE),
                    () -> ModEntities.JOSE_TORRES,
                    14.5F, 42.0F, 1.05F, false, true,
                    "entity_jose_torres",
                    NodeFrameKind.CHALLENGE,
                    400, 22
            ),
            new ProgressionNode(
                    12, "VI",
                    DungeonStage.ANTI_LON_TERRY,
                    "entity_charlie_kirk",
                    true, "anti_charlie_kirk", 10, 40,
                    "Anti Charlie Kirk",
                    "Anti Charlie Kirk (Modo Anti)",
                    "Eco corrupto de Charlie Kirk desatado por Anti Lon Terry en Ronda 2 de Zona Anti.",
                    "Alcanza la Etapa VI (Zona Anti) y supera la Fase 2 de Anti Lon Terry.",
                    "Eco de Etapa VI · Zona Anti",
                    () -> new ItemStack(ModBlocks.ANTI_ERROR_CORE),
                    () -> ModEntities.CHARLIE_KIRK,
                    14.5F, 42.0F, 1.05F, false, true,
                    "entity_charlie_kirk",
                    NodeFrameKind.CHALLENGE,
                    500, -76
            ),
            new ProgressionNode(
                    13, "VI",
                    DungeonStage.ANTI_LON_TERRY,
                    "entity_donald_trump",
                    true, "anti_donald_trump", 15, 40,
                    "Anti Donald Trump",
                    "Anti Donald Trump (Modo Anti)",
                    "Eco corrupto de Donald Trump en versión Anti con oleadas de choque glitcheadas en Ronda 2 de Zona Anti.",
                    "Alcanza la Etapa VI (Zona Anti) y supera la Fase 2 de Anti Lon Terry.",
                    "Eco de Etapa VI · Zona Anti",
                    () -> new ItemStack(ModBlocks.ANTI_ERROR_CORE),
                    () -> ModEntities.DONALD_TRUMP,
                    14.5F, 42.0F, 1.05F, false, true,
                    "entity_donald_trump",
                    NodeFrameKind.CHALLENGE,
                    500, 120
            ),
            new ProgressionNode(
                    14, "VI",
                    DungeonStage.ANTI_LON_TERRY,
                    "entity_claudia_sheinbaum",
                    true, "anti_claudia_sheinbaum", 11, 40,
                    "Anti Claudia Sheinbaum",
                    "Anti Claudia Sheinbaum (Modo Anti)",
                    "Eco corrupto de Claudia Sheinbaum replicando la batalla del Palacio en Ronda 2 de Zona Anti.",
                    "Alcanza la Etapa VI (Zona Anti) y supera la Fase 2 de Anti Lon Terry.",
                    "Eco de Etapa VI · Zona Anti",
                    () -> new ItemStack(ModBlocks.ANTI_ERROR_CORE),
                    () -> ModEntities.CLAUDIA_SHEINBAUM,
                    12.5F, 40.0F, 1.05F, false, true,
                    "entity_claudia_sheinbaum",
                    NodeFrameKind.CHALLENGE,
                    500, 22
            ),
            new ProgressionNode(
                    15, "VI",
                    DungeonStage.ANTI_LON_TERRY,
                    "entity_dama_del_abismo",
                    true, "anti_dama_del_abismo", 4, 40,
                    "Anti Debani",
                    "Anti Debani (Modo Anti)",
                    "Eco corrupto de Debani materializado como clon Modo Anti en Ronda 1 de Zona Anti.",
                    "Alcanza la Etapa VI (Zona Anti) y supera la Fase 1 de Anti Lon Terry.",
                    "Eco de Etapa VI · Zona Anti",
                    () -> new ItemStack(ModBlocks.ANTI_ERROR_CORE),
                    () -> ModEntities.DAMA_DEL_ABISMO,
                    14.5F, 42.0F, 1.0F, false, true,
                    "entity_dama_del_abismo",
                    NodeFrameKind.CHALLENGE,
                    400, 120
            )
    );

    private static final int NODE_BASE_SIZE = 54;

    @Nullable
    private final Screen parentScreen;

    private int winX, winY, winW, winH;
    private final int topBarH = 30;
    private final int bottomBarH = 20;
    private int mapViewX, mapViewY, mapViewW, mapViewH;
    private int spineX;
    private int detailX, detailY, detailW, detailH;

    // Botones superiores
    private int backBtnX, backBtnY, backBtnW, backBtnH;
    private int centerBtnX, centerBtnY, centerBtnW, centerBtnH;
    private int closeBtnX, closeBtnY, closeBtnW, closeBtnH;

    // Botón de ir a ficha en el panel derecho
    private int guideBtnX, guideBtnY, guideBtnW, guideBtnH;
    private boolean guideBtnEnabled = false;

    // Estado de cámara del mapa arrastrable
    private float panX = 45.0F;
    private float panY = 0.0F;
    private float targetPanX = 45.0F;
    private float targetPanY = 0.0F;
    private float zoom = 1.0F;
    private float targetZoom = 1.0F;
    private boolean draggingMap = false;
    private double dragStartMouseX, dragStartMouseY;
    private boolean movedDuringDrag = false;

    // Selección y rotación 3D del jefe inspeccionado
    private int selectedNodeIndex = 0;
    private int hoveredNodeIndex = -1;
    private final Map<EntityType<?>, LivingEntity> entityCache = new HashMap<>();
    @Nullable
    private net.minecraft.client.world.ClientWorld cachedEntityWorld = null;
    private final Vector3f scratchPreviewTranslation = new Vector3f();
    private final ItemStack headerSwordIcon = new ItemStack(ModItem.SCARLET_SWORD);
    private float previewYawDeg = 22.0F;
    private float previewPitchDeg = 8.0F;
    private boolean autoRotateBoss3D = true;
    private boolean draggingBossStage = false;
    private int stageBoxX, stageBoxY, stageBoxW, stageBoxH;

    private float animTimeSec = 0.0F;
    private int detailScroll = 0;
    private int detailMaxScroll = 0;
    private record BatchNodePreview(
            int scL,
            int scT,
            int scR,
            int scB,
            float centerX,
            float centerY,
            float entityScale,
            float entityOffsetY,
            LivingEntity entity,
            boolean silhouette,
            boolean antiClone
    ) {}

    private record BatchNodeBadge(int nx, int ny, int scaledSize, NodeVisualState state) {}

    private final List<BatchNodePreview> batchNodePreviews = new ArrayList<>(24);
    private final List<BatchNodeBadge> batchNodeBadges = new ArrayList<>(24);

    @Nullable
    private ItemStack pendingTooltipStack = null;
    @Nullable
    private List<Text> pendingTooltipLines = null;

    public DungeonProgressionScreen(@Nullable Screen parentScreen) {
        super(Text.literal("Progresión de Dungeons"));
        this.parentScreen = parentScreen;
        // Seleccionar por defecto la siguiente dungeon activa por conquistar
        int initialIdx = 0;
        for (int i = 0; i < NODES.size(); i++) {
            ProgressionNode n = NODES.get(i);
            if (!n.isMiniBoss() && n.stage() != null && ClientDungeonProgression.isRevealed(n.stage())) {
                initialIdx = i;
                if (!ClientDungeonProgression.isCompleted(n.stage())) {
                    break;
                }
            }
        }
        this.selectedNodeIndex = initialIdx;
        ProgressionNode target = NODES.get(initialIdx);
        this.panX = -target.mapX() * 0.55F;
        this.targetPanX = this.panX;
    }

    @Override
    public boolean shouldPause() {
        return true;
    }

    @Override
    public void removed() {
        this.entityCache.clear();
        this.batchNodePreviews.clear();
        this.batchNodeBadges.clear();
        this.cachedEntityWorld = null;
        com.mojang.blaze3d.systems.RenderSystem.disableScissor();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        super.removed();
    }

    @Override
    protected void init() {
        super.init();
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

        this.backBtnW = 114;
        this.backBtnH = 18;
        this.backBtnX = closeBtnX - backBtnW - 6;
        this.backBtnY = closeBtnY;

        this.centerBtnW = 74;
        this.centerBtnH = 18;
        this.centerBtnX = backBtnX - centerBtnW - 6;
        this.centerBtnY = closeBtnY;

        int bodyY = winY + topBarH + 2;
        int bodyH = winH - topBarH - bottomBarH - 6;

        int innerLeft = winX + 9;
        int innerRight = winX + winW - 9;
        int totalInnerW = innerRight - innerLeft;

        this.detailW = MathHelper.clamp((int) (totalInnerW * 0.34F), 200, 320);
        this.spineX = innerRight - detailW - 4;

        this.mapViewX = innerLeft;
        this.mapViewY = bodyY;
        this.mapViewW = (spineX - 3) - innerLeft;
        this.mapViewH = bodyH;

        this.detailX = spineX + 4;
        this.detailY = bodyY;
        this.detailH = bodyH;
    }

    @Override
    public void tick() {
        super.tick();
        if (autoRotateBoss3D && !draggingBossStage) {
            previewYawDeg = (previewYawDeg + 1.2F) % 360.0F;
        }
        ProgressionNode node = NODES.get(MathHelper.clamp(selectedNodeIndex, 0, NODES.size() - 1));
        if (node.bossEntitySupplier() != null && client != null && client.world != null) {
            LivingEntity selectedEntity = entityCache.get(node.bossEntitySupplier().get());
            if (selectedEntity != null) {
                selectedEntity.age++;
            }
        }
    }

    private NodeVisualState getNodeState(ProgressionNode node) {
        if (node.stage() == null) {
            return NodeVisualState.FUTURE_DEV;
        }
        if (node.isMiniBoss()) {
            if (node.miniBossId() != null && ClientDungeonProgression.isMiniBossDefeated(node.miniBossId())) {
                return NodeVisualState.COMPLETED;
            }
            if (ClientDungeonProgression.isRevealed(node.stage())) {
                return NodeVisualState.UNLOCKED_NEXT;
            }
            return NodeVisualState.LOCKED_SPOILER;
        }
        if (ClientDungeonProgression.isCompleted(node.stage())) {
            return NodeVisualState.COMPLETED;
        }
        if (ClientDungeonProgression.isRevealed(node.stage())) {
            return NodeVisualState.UNLOCKED_NEXT;
        }
        return NodeVisualState.LOCKED_SPOILER;
    }

    private boolean isBossDiscovered(ProgressionNode node) {
        if (node.stage() == null) {
            return false;
        }
        if (node.isAntiClone()) {
            return (node.miniBossId() != null && ClientDungeonProgression.isMiniBossDefeated(node.miniBossId()))
                    || ClientDungeonProgression.isRevealed(DungeonStage.ANTI_LON_TERRY);
        }
        if (node.isMiniBoss()) {
            if (node.miniBossId() != null && ClientDungeonProgression.isMiniBossDefeated(node.miniBossId())) {
                return true;
            }
            if (node.bossEntityEntryId() != null) {
                return ClientDungeonProgression.isEntityDiscovered(node.bossEntityEntryId());
            }
            return ClientDungeonProgression.isCompleted(node.stage());
        }
        if (ClientDungeonProgression.isCompleted(node.stage())) {
            return true;
        }
        return node.bossEntityEntryId() != null
                && ClientDungeonProgression.isEntityDiscovered(node.bossEntityEntryId());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fillGradient(0, 0, this.width, this.height, 0xCC120A06, 0xE60B0604);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.animTimeSec += delta / 20.0F;
        this.pendingTooltipStack = null;
        this.pendingTooltipLines = null;
        this.hoveredNodeIndex = -1;
        this.stageBoxW = 0;
        this.guideBtnW = 0;

        // Suavizado de paneo y zoom
        float smooth = Math.min(1.0F, delta * 0.32F);
        if (!draggingMap) {
            this.panX = MathHelper.lerp(smooth, this.panX, this.targetPanX);
            this.panY = MathHelper.lerp(smooth, this.panY, this.targetPanY);
        }
        this.zoom = MathHelper.lerp(smooth, this.zoom, this.targetZoom);

        this.renderBackground(context, mouseX, mouseY, delta);

        EncyclopediaTheme.drawBookOuterFrame(context, winX, winY, winW, winH);

        renderTopHeader(context, mouseX, mouseY);
        renderMapViewport(context, mouseX, mouseY);
        EncyclopediaTheme.drawBookSpine(context, spineX, mapViewY, mapViewH);
        renderInspectionPage(context, mouseX, mouseY);
        renderBottomFooter(context);

        if (pendingTooltipStack != null && !pendingTooltipStack.isEmpty()) {
            context.drawItemTooltip(this.textRenderer, pendingTooltipStack, mouseX, mouseY);
        } else if (pendingTooltipLines != null && !pendingTooltipLines.isEmpty()) {
            context.drawTooltip(this.textRenderer, pendingTooltipLines, mouseX, mouseY);
        }
    }

    private void renderTopHeader(DrawContext context, int mouseX, int mouseY) {
        EncyclopediaTheme.drawScaledItem(context, this.headerSwordIcon, winX + 22, winY + 17.0F, 1.05F);
        Text title = Text.literal("PROGRESIÓN DE DUNGEONS");
        context.drawText(this.textRenderer, title, winX + 36, winY + 11, EncyclopediaTheme.GOLD_BRIGHT, false);

        int completed = ClientDungeonProgression.getCompletedCount();
        int total = ClientDungeonProgression.getTotalImplementedDungeons();
        String progressBadge = "Conquistadas: " + completed + " / " + total;
        int titleW = this.textRenderer.getWidth(title);
        if (winX + 44 + titleW + this.textRenderer.getWidth(progressBadge) < centerBtnX - 8) {
            context.drawText(this.textRenderer, "· " + progressBadge, winX + 42 + titleW, winY + 11, EncyclopediaTheme.CREAM_SECONDARY, false);
        }

        // Botón Centrar Mapa
        boolean hoverCenter = isOver(mouseX, mouseY, centerBtnX, centerBtnY, centerBtnW, centerBtnH);
        EncyclopediaTheme.drawMinecraftButton(context, centerBtnX, centerBtnY, centerBtnW, centerBtnH, hoverCenter, ButtonStyle.WOOD);
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, "Centrar",
                centerBtnX + centerBtnW / 2.0F, centerBtnY + 5.0F, 0.90F,
                hoverCenter ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY, false
        );

        // Botón Volver a Enciclopedia
        boolean hoverBack = isOver(mouseX, mouseY, backBtnX, backBtnY, backBtnW, backBtnH);
        EncyclopediaTheme.drawMinecraftButton(context, backBtnX, backBtnY, backBtnW, backBtnH, hoverBack, ButtonStyle.PARCHMENT);
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, "<- Enciclopedia",
                backBtnX + backBtnW / 2.0F, backBtnY + 5.0F, 0.90F,
                EncyclopediaTheme.INK_TITLE, false
        );

        // Botón Cerrar
        boolean hoverClose = isOver(mouseX, mouseY, closeBtnX, closeBtnY, closeBtnW, closeBtnH);
        EncyclopediaTheme.drawMinecraftButton(context, closeBtnX, closeBtnY, closeBtnW, closeBtnH, hoverClose, ButtonStyle.SCARLET_GOLD);
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, "× Cerrar",
                closeBtnX + closeBtnW / 2.0F, closeBtnY + 5.0F, 0.92F,
                0xFFFFFFFF, false
        );
    }

    private void renderMapViewport(DrawContext context, int mouseX, int mouseY) {
        EncyclopediaTheme.drawParchmentPage(context, mapViewX, mapViewY, mapViewW, mapViewH);

        int innerX = mapViewX + 4;
        int innerY = mapViewY + 4;
        int innerW = mapViewW - 8;
        int innerH = mapViewH - 8;

        context.enableScissor(innerX, innerY, innerX + innerW, innerY + innerH);
        try {
            float originX = innerX + innerW / 2.0F + panX;
            float originY = innerY + innerH / 2.0F + panY;

            // Cuadrícula cartográfica sutil que se mueve con el arrastre del mapa
            drawCartographicGrid(context, innerX, innerY, innerW, innerH, originX, originY);

            // Rosa de los vientos decorativa en la esquina del pergamino
            drawCompassWatermark(context, innerX + 26, innerY + innerH - 28);

            for (int i = 0; i < NODES.size(); i++) {
                ProgressionNode to = NODES.get(i);
                if (to.connectFromIndex() < 0 || to.connectFromIndex() >= NODES.size()) {
                    continue;
                }
                ProgressionNode from = NODES.get(to.connectFromIndex());
                int x1 = Math.round(originX + from.mapX() * zoom);
                int y1 = Math.round(originY + from.mapY() * zoom);
                int x2 = Math.round(originX + to.mapX() * zoom);
                int y2 = Math.round(originY + to.mapY() * zoom);

                NodeVisualState fromState = getNodeState(from);
                NodeVisualState toState = getNodeState(to);
                boolean lit = to.isMiniBoss()
                        ? (toState == NodeVisualState.COMPLETED || fromState == NodeVisualState.COMPLETED)
                        : (fromState == NodeVisualState.COMPLETED);
                boolean futureDash = (toState == NodeVisualState.FUTURE_DEV)
                        || (to.isMiniBoss() && to.bossEntitySupplier() == null && toState == NodeVisualState.LOCKED_SPOILER);
                drawAdvancementConnection(context, x1, y1, x2, y2, lit, futureDash);
            }

            // Nodos de cada Dungeon y Subjefe con retratos/siluetas 3D
            boolean mouseInsideMap = isOver(mouseX, mouseY, innerX, innerY, innerW, innerH);
            this.batchNodePreviews.clear();
            this.batchNodeBadges.clear();

            for (int i = 0; i < NODES.size(); i++) {
                ProgressionNode node = NODES.get(i);
                int minSize = node.isMiniBoss() ? 28 : 38;
                int scaledSize = Math.max(minSize, Math.round(node.baseSize() * zoom));
                int cx = Math.round(originX + node.mapX() * zoom);
                int cy = Math.round(originY + node.mapY() * zoom);
                int nx = cx - scaledSize / 2;
                int ny = cy - scaledSize / 2;

                if (nx + scaledSize < innerX - 20 || nx > innerX + innerW + 20
                        || ny + scaledSize < innerY - 20 || ny > innerY + innerH + 20) {
                    continue;
                }

                NodeVisualState state = getNodeState(node);
                boolean selected = (i == selectedNodeIndex);
                boolean hovered = mouseInsideMap && isOver(mouseX, mouseY, nx, ny, scaledSize, scaledSize);
                if (hovered) {
                    this.hoveredNodeIndex = i;
                    buildNodeHoverTooltip(node, state);
                }

                EncyclopediaTheme.drawAdvancementNodeFrame(
                        context, nx, ny, scaledSize,
                        node.frameKind(), state, hovered, selected, animTimeSec
                );

                renderNodePortraitContent(context, node, state, nx, ny, scaledSize, innerX, innerY, innerX + innerW, innerY + innerH);

                // Sello de número romano arriba del nodo
                String stepTag = node.isAntiClone()
                        ? "Modo Anti VI"
                        : ((node.isMiniBoss() ? "Subjefe " : "Etapa ") + node.romanStep());
                EncyclopediaTheme.drawCenteredScaledText(
                        context, this.textRenderer, stepTag,
                        cx, ny - 10, node.isMiniBoss() ? 0.72F : 0.78F, EncyclopediaTheme.INK_MUTED, false
                );

                boolean hideTitle = node.stage() == null
                        || (node.isAntiClone() && !isBossDiscovered(node));
                String displayTitle = hideTitle ? "???" : node.revealedTitle();
                float titleScale = node.isMiniBoss() ? 0.74F : 0.82F;
                int pillW = Math.round(this.textRenderer.getWidth(displayTitle) * titleScale) + 10;
                int pillX = cx - pillW / 2;
                int pillY = ny + scaledSize + 5;
                int pillBg = selected ? EncyclopediaTheme.WOOD_DARK : (node.isMiniBoss() ? 0xDDEEE1D2 : 0xDDF3E6CA);
                int pillBorder = selected ? EncyclopediaTheme.GOLD_MAIN : (node.isMiniBoss() ? 0xFF8C4962 : EncyclopediaTheme.PARCHMENT_BORDER);
                int pillText = selected ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.INK_TITLE;
                context.fill(pillX, pillY, pillX + pillW, pillY + 12, pillBg);
                context.drawBorder(pillX, pillY, pillW, 12, pillBorder);
                EncyclopediaTheme.drawCenteredScaledText(
                        context, this.textRenderer, displayTitle,
                        cx, pillY + 2.5F, titleScale, pillText, false
                );

                if (state == NodeVisualState.COMPLETED
                        || state == NodeVisualState.LOCKED_SPOILER
                        || state == NodeVisualState.FUTURE_DEV) {
                    this.batchNodeBadges.add(new BatchNodeBadge(nx, ny, scaledSize, state));
                }
            }

            if (!this.batchNodePreviews.isEmpty() && client != null && client.world != null) {
                VertexConsumerProvider.Immediate immediate = client.getBufferBuilders().getEntityVertexConsumers();
                EntityRenderDispatcher dispatcher = client.getEntityRenderDispatcher();
                EncyclopediaTheme.beginGridEntityBatch(context);
                try {
                    for (BatchNodePreview preview : this.batchNodePreviews) {
                        configurePreviewEntityMode(preview.entity(), preview.antiClone());
                        float maxW = Math.max(10.0F, (preview.scR() - preview.scL()) * 0.90F);
                        float maxH = (preview.scB() - preview.scT()) * 0.84F;
                        context.enableScissor(preview.scL(), preview.scT(), preview.scR(), preview.scB());
                        try {
                            EncyclopediaTheme.renderGridEntityDirect(
                                    context,
                                    immediate,
                                    dispatcher,
                                    preview.centerX(),
                                    preview.centerY(),
                                    preview.entityScale(),
                                    preview.entityOffsetY(),
                                    maxW,
                                    maxH,
                                    22.0F,
                                    8.0F,
                                    preview.entity(),
                                    preview.silhouette()
                            );
                            immediate.draw();
                        } finally {
                            context.disableScissor();
                        }
                    }
                } finally {
                    EncyclopediaTheme.endGridEntityBatch(immediate, dispatcher);
                }
            }

            // Insignia de estado en la esquina inferior derecha del marco (dibujada encima del retrato)
            for (BatchNodeBadge badge : this.batchNodeBadges) {
                if (badge.state() == NodeVisualState.COMPLETED) {
                    int bx = badge.nx() + badge.scaledSize() - 11;
                    int by = badge.ny() + badge.scaledSize() - 11;
                    context.fill(bx, by, bx + 12, by + 12, EncyclopediaTheme.WOOD_OUTER_BORDER);
                    context.fill(bx + 1, by + 1, bx + 11, by + 11, EncyclopediaTheme.EMERALD_MAIN);
                    context.fill(bx + 3, by + 6, bx + 4, by + 8, 0xFFFFFFFF);
                    context.fill(bx + 4, by + 7, bx + 6, by + 9, 0xFFFFFFFF);
                    context.fill(bx + 6, by + 5, bx + 7, by + 8, 0xFFFFFFFF);
                    context.fill(bx + 7, by + 3, bx + 9, by + 6, 0xFFFFFFFF);
                } else {
                    EncyclopediaTheme.drawPixelPadlock(
                            context,
                            badge.nx() + badge.scaledSize() - 5,
                            badge.ny() + badge.scaledSize() - 5
                    );
                }
            }
        } finally {
            context.disableScissor();
        }

        // Cinta informativa flotante en la esquina superior izquierda del mapa
        context.fill(innerX + 6, innerY + 6, innerX + 206, innerY + 20, 0xDD382214);
        context.drawBorder(innerX + 6, innerY + 6, 200, 14, EncyclopediaTheme.GOLD_DEEP);
        EncyclopediaTheme.drawScaledText(
                context, this.textRenderer,
                "Arrastra el mapa · Clic en un nodo",
                innerX + 12, innerY + 9.5F, 0.82F, EncyclopediaTheme.CREAM_PRIMARY, false
        );

        // Leyenda rápida en la parte baja del mapa con recuadros de color limpios
        int legY = innerY + innerH - 18;
        int legW = Math.min(innerW - 12, 316);
        int legX = innerX + innerW - legW - 6;
        context.fill(legX, legY, legX + legW, legY + 14, 0xE6EFE1C4);
        context.drawBorder(legX, legY, legW, 14, EncyclopediaTheme.PARCHMENT_BORDER);

        drawLegendSwatch(context, legX + 7, legY + 4, EncyclopediaTheme.EMERALD_MAIN, "Derrotado", EncyclopediaTheme.EMERALD_DARK);
        drawLegendSwatch(context, legX + 74, legY + 4, EncyclopediaTheme.SCARLET_MAIN, "Disponible", EncyclopediaTheme.INK_SCARLET);
        drawLegendSwatch(context, legX + 148, legY + 4, 0xFF9C3D6B, "Subjefe", 0xFF6B2344);
        drawLegendSwatch(context, legX + 216, legY + 4, EncyclopediaTheme.WOOD_DARK, "Misterio", EncyclopediaTheme.INK_MUTED);
    }

    private void drawLegendSwatch(DrawContext context, int x, int y, int boxColor, String label, int textColor) {
        context.fill(x, y, x + 6, y + 6, EncyclopediaTheme.WOOD_OUTER_BORDER);
        context.fill(x + 1, y + 1, x + 5, y + 5, boxColor);
        EncyclopediaTheme.drawScaledText(context, this.textRenderer, label, x + 9, y - 0.5F, 0.76F, textColor, false);
    }

    private void drawCartographicGrid(DrawContext context, int vx, int vy, int vw, int vh, float originX, float originY) {
        int step = Math.max(24, Math.round(36 * zoom));
        int gridColor = 0x268A683E;
        int majorColor = 0x428A683E;

        int startX = vx + Math.floorMod(Math.round(originX) - vx, step);
        int idxX = 0;
        for (int gx = startX; gx < vx + vw; gx += step, idxX++) {
            context.fill(gx, vy, gx + 1, vy + vh, (idxX % 4 == 0) ? majorColor : gridColor);
        }

        int startY = vy + Math.floorMod(Math.round(originY) - vy, step);
        int idxY = 0;
        for (int gy = startY; gy < vy + vh; gy += step, idxY++) {
            context.fill(vx, gy, vx + vw, gy + 1, (idxY % 4 == 0) ? majorColor : gridColor);
        }
    }

    private void drawCompassWatermark(DrawContext context, int cx, int cy) {
        int ink = 0x55755432;
        context.fill(cx - 12, cy, cx + 13, cy + 1, ink);
        context.fill(cx, cy - 12, cx + 1, cy + 13, ink);
        context.drawBorder(cx - 7, cy - 7, 15, 15, ink);
        EncyclopediaTheme.drawCenteredScaledText(context, this.textRenderer, "N", cx + 0.5F, cy - 18, 0.75F, EncyclopediaTheme.INK_MUTED, false);
    }

    private void drawAdvancementConnection(DrawContext context, int x1, int y1, int x2, int y2, boolean illuminated, boolean dashed) {
        int midX = (x1 + x2) / 2;

        int borderCol = illuminated ? EncyclopediaTheme.WOOD_OUTER_BORDER : 0xAA5E462D;
        int coreCol = illuminated ? EncyclopediaTheme.GOLD_MAIN : 0xFF9E8360;

        if (dashed && !illuminated) {
            drawDashedHorizontal(context, x1, midX, y1, coreCol);
            drawDashedVertical(context, midX, Math.min(y1, y2), Math.max(y1, y2), coreCol);
            drawDashedHorizontal(context, midX, x2, y2, coreCol);
            return;
        }

        // Borde grueso de 5px estilo sendero de Advancements de Minecraft
        drawOrthogonalSegment(context, x1, y1, midX, y2, x2, 3, borderCol);
        // Canal interior de 3px
        drawOrthogonalSegment(context, x1, y1, midX, y2, x2, 1, coreCol);

        // Pulso luminoso viajando por la línea cuando el tramo ya fue conquistado
        if (illuminated) {
            float t = (animTimeSec * 0.65F) % 1.0F;
            float len1 = Math.abs(midX - x1);
            float len2 = Math.abs(y2 - y1);
            float len3 = Math.abs(x2 - midX);
            float total = Math.max(1.0F, len1 + len2 + len3);
            float dist = t * total;
            int px, py;
            if (dist <= len1) {
                px = MathHelper.lerp(dist / Math.max(1.0F, len1), x1, midX);
                py = y1;
            } else if (dist <= len1 + len2) {
                px = midX;
                py = MathHelper.lerp((dist - len1) / Math.max(1.0F, len2), y1, y2);
            } else {
                px = MathHelper.lerp((dist - len1 - len2) / Math.max(1.0F, len3), midX, x2);
                py = y2;
            }
            context.fill(px - 3, py - 3, px + 3, py + 3, EncyclopediaTheme.SCARLET_BRIGHT);
            context.fill(px - 2, py - 2, px + 2, py + 2, EncyclopediaTheme.GOLD_BRIGHT);
        }
    }

    private void drawOrthogonalSegment(DrawContext context, int x1, int y1, int midX, int y2, int x2, int halfThick, int color) {
        int xa = Math.min(x1, midX);
        int xb = Math.max(x1, midX);
        context.fill(xa, y1 - halfThick, xb + halfThick, y1 + halfThick + 1, color);

        int ya = Math.min(y1, y2);
        int yb = Math.max(y1, y2);
        context.fill(midX - halfThick, ya, midX + halfThick + 1, yb + halfThick + 1, color);

        int xc = Math.min(midX, x2);
        int xd = Math.max(midX, x2);
        context.fill(xc, y2 - halfThick, xd + halfThick, y2 + halfThick + 1, color);
    }

    private void drawDashedHorizontal(DrawContext context, int x1, int x2, int y, int color) {
        int a = Math.min(x1, x2);
        int b = Math.max(x1, x2);
        for (int x = a; x < b; x += 8) {
            context.fill(x, y - 1, Math.min(b, x + 4), y + 2, color);
        }
    }

    private void drawDashedVertical(DrawContext context, int x, int y1, int y2, int color) {
        for (int y = y1; y < y2; y += 8) {
            context.fill(x - 1, y, x + 2, Math.min(y2, y + 4), color);
        }
    }

    private void renderNodePortraitContent(
            DrawContext context,
            ProgressionNode node,
            NodeVisualState state,
            int nx,
            int ny,
            int size,
            int clipL,
            int clipT,
            int clipR,
            int clipB
    ) {
        int scL = Math.max(clipL, nx + 5);
        int scT = Math.max(clipT, ny + 5);
        int scR = Math.min(clipR, nx + size - 5);
        int scB = Math.min(clipB, ny + size - 5);
        if (scR <= scL || scB <= scT) {
            return;
        }

        boolean spoilerSilhouette = !isBossDiscovered(node);
        if (node.bossEntitySupplier() != null && client != null && client.world != null) {
            LivingEntity entity = getOrCreatePreviewEntity(node.bossEntitySupplier().get());
            if (entity != null) {
                float entityScale = node.gridEntityScale() * (size / (float) NODE_BASE_SIZE);
                this.batchNodePreviews.add(new BatchNodePreview(
                        scL, scT, scR, scB,
                        nx + size / 2.0F, ny + size / 2.0F + 2.0F,
                        entityScale,
                        node.entityOffsetY(),
                        entity,
                        spoilerSilhouette,
                        node.isAntiClone()
                ));
                return;
            }
        }

        context.enableScissor(scL, scT, scR, scB);
        try {
            EncyclopediaTheme.drawMysteryBossEmblem(
                    context, this.textRenderer,
                    nx + size / 2, ny + size / 2 + 1,
                    (size / (float) NODE_BASE_SIZE) * 1.10F,
                    node.twinMysteryBosses() && node.stage() != null
            );
        } finally {
            context.disableScissor();
        }
    }

    private static void configurePreviewEntityMode(LivingEntity entity, boolean antiClone) {
        if (entity instanceof pruebano1.modid.entity.JefriPensteinEntity jefri) {
            jefri.setAntiClone(antiClone);
        } else if (entity instanceof pruebano1.modid.entity.JoseTorresEntity jose) {
            jose.setAntiClone(antiClone);
        } else if (entity instanceof pruebano1.modid.entity.CharlieKirkEntity charlie) {
            charlie.setAntiClone(antiClone);
        } else if (entity instanceof pruebano1.modid.entity.DonaldTrumpEntity trump) {
            trump.setAntiClone(antiClone);
        } else if (entity instanceof pruebano1.modid.entity.ClaudiaSheinbaumEntity claudia) {
            claudia.setAntiClone(antiClone);
        } else if (entity instanceof pruebano1.modid.entity.DamaDelAbismoEntity dama) {
            dama.setAntiClone(antiClone);
        }
    }

    private void renderInspectionPage(DrawContext context, int mouseX, int mouseY) {
        EncyclopediaTheme.drawParchmentPage(context, detailX, detailY, detailW, detailH);

        ProgressionNode node = NODES.get(MathHelper.clamp(selectedNodeIndex, 0, NODES.size() - 1));
        NodeVisualState state = getNodeState(node);
        boolean stageKnown = node.stage() != null;
        boolean bossDiscovered = isBossDiscovered(node);

        int pad = 12;
        int x = detailX + pad;
        int w = detailW - pad * 2 - 4;
        this.guideBtnH = 22;
        this.guideBtnW = w;
        this.guideBtnX = x;
        this.guideBtnY = detailY + detailH - guideBtnH - 10;
        this.guideBtnEnabled = stageKnown && node.encyclopediaEntryId() != null;

        int viewTop = detailY + 8;
        int viewBottom = this.guideBtnY - 6;
        int viewH = Math.max(40, viewBottom - viewTop);

        int y = viewTop - detailScroll;
        context.enableScissor(detailX + 4, viewTop, detailX + detailW - 4, viewBottom);
        try {
            // Cinta de Etapa / Subjefe y Título
            String headerTag = node.isAntiClone()
                    ? "ECO MODO ANTI · ETAPA " + node.romanStep()
                    : (node.isMiniBoss()
                            ? "SUBJEFE · ETAPA " + node.romanStep()
                            : "ETAPA " + node.romanStep() + " DE PROGRESIÓN");
            EncyclopediaTheme.drawScaledText(
                    context, this.textRenderer,
                    headerTag,
                    x, y, 0.80F, node.isAntiClone() ? 0xFF7B2CBF : (node.isMiniBoss() ? 0xFF8C365C : EncyclopediaTheme.INK_MUTED), false
            );
            y += 11;

            String titleStr = (stageKnown && (!node.isAntiClone() || bossDiscovered)) ? node.revealedTitle() : "???";
            context.drawText(this.textRenderer, titleStr, x, y, EncyclopediaTheme.INK_TITLE, false);
            y += 13;

            // Sello de Estado Global
            y = drawGlobalStatusBanner(context, state, x, y, w);
            y += 8;

            // Escenario de Retrato / Silueta 3D del Jefe
            int stageH = MathHelper.clamp((int) (detailH * 0.28F), 82, 118);
            if (bossDiscovered) {
                this.stageBoxX = x;
                this.stageBoxY = Math.max(y, viewTop);
                this.stageBoxW = w;
                this.stageBoxH = Math.max(0, Math.min(y + stageH, viewBottom) - this.stageBoxY);
                int alcBorder = state == NodeVisualState.COMPLETED
                        ? EncyclopediaTheme.GOLD_MAIN
                        : (node.isMiniBoss() ? 0xFF9C3D6B : EncyclopediaTheme.SCARLET_MAIN);
                EncyclopediaTheme.drawDarkShowcaseAlcove(context, x, y, w, stageH, alcBorder);
            } else {
                this.stageBoxW = 0;
                context.fill(x, y, x + w, y + stageH, EncyclopediaTheme.WOOD_OUTER_BORDER);
                context.fillGradient(x + 2, y + 2, x + w - 2, y + stageH - 2, 0xFFD4BE98, 0xFFB0966E);
                context.drawBorder(x + 1, y + 1, w - 2, stageH - 2, EncyclopediaTheme.PARCHMENT_SHADOW);
            }

            if (node.bossEntitySupplier() != null && client != null && client.world != null) {
                LivingEntity entity = getOrCreatePreviewEntity(node.bossEntitySupplier().get());
                if (entity != null) {
                    configurePreviewEntityMode(entity, node.isAntiClone());
                    int clipT = Math.max(viewTop, y + 3);
                    int clipB = Math.min(viewBottom, y + stageH - 3);
                    if (clipB > clipT) {
                        float sc = node.showcaseEntityScale() * (stageH / 122.0F);
                        EncyclopediaTheme.renderEntityViewport(
                                context,
                                x + 3, clipT, x + w - 3, clipB,
                                x + w / 2.0F, y + stageH / 2.0F + 4.0F,
                                sc,
                                this.scratchPreviewTranslation.set(0.0F, node.entityOffsetY(), 0.0F),
                                bossDiscovered ? previewYawDeg : 22.0F,
                                bossDiscovered ? previewPitchDeg : 8.0F,
                                entity,
                                !bossDiscovered,
                                Math.max(42.0F, stageH - 18.0F)
                        );
                    }
                }
            } else {
                int clipT = Math.max(viewTop, y + 3);
                int clipB = Math.min(viewBottom, y + stageH - 3);
                if (clipB > clipT) {
                    context.enableScissor(x + 3, clipT, x + w - 3, clipB);
                    try {
                        EncyclopediaTheme.drawMysteryBossEmblem(
                                context, this.textRenderer,
                                x + w / 2, y + stageH / 2 + 2,
                                2.10F,
                                stageKnown && node.twinMysteryBosses()
                        );
                    } finally {
                        context.disableScissor();
                    }
                }
            }

            String stageCaption = !stageKnown
                    ? "Etapa futura en desarrollo"
                    : (!bossDiscovered
                            ? (node.bossEntitySupplier() != null ? "Silueta en misterio · Recibe misión o usa la Lupa" : "Jefes por revelar")
                            : "Arrastra para rotar al jefe");
            EncyclopediaTheme.drawScaledText(
                    context, this.textRenderer, stageCaption,
                    x + 6, y + 5, 0.78F,
                    bossDiscovered ? EncyclopediaTheme.CREAM_SECONDARY : EncyclopediaTheme.INK_TITLE, false
            );

            y += stageH + 8;

            // Tarjeta de Jefe / Subjefe de la Dungeon
            String bossRowTitle = node.isMiniBoss() ? "SUBJEFE / MINI-JEFE" : "JEFE DE LA DUNGEON";
            String bossValue = !stageKnown
                    ? "???"
                    : (bossDiscovered
                            ? node.revealedBossLabel()
                            : "??? (Habla con un NPC o usa la Lupa)");
            y = drawInfoRowCard(context, bossRowTitle, bossValue, x, y, w,
                    bossDiscovered ? EncyclopediaTheme.INK_SCARLET : EncyclopediaTheme.INK_MUTED);
            y += 6;

            // Descripción breve del lugar / jefe
            y = drawInfoRowCard(context, "DESCRIPCIÓN", node.shortDescription(), x, y, w, EncyclopediaTheme.INK_BODY);
            y += 6;

            // Cómo llegar
            y = drawInfoRowCard(context, "CÓMO LLEGAR", node.howToReach(), x, y, w, EncyclopediaTheme.INK_BODY);
            y += 6;

            // Tarjeta de Llave de Invocación
            y = drawSummonKeyCard(context, node, stageKnown, x, y, w, mouseX, mouseY);
            y += 6;
        } finally {
            context.disableScissor();
        }

        int totalContentH = (y + detailScroll) - viewTop + 4;
        this.detailMaxScroll = Math.max(0, totalContentH - viewH);
        this.detailScroll = MathHelper.clamp(this.detailScroll, 0, this.detailMaxScroll);

        if (this.detailMaxScroll > 0) {
            EncyclopediaTheme.drawParchmentScrollbar(
                    context, detailX + detailW - 7, viewTop, viewH,
                    this.detailScroll, this.detailMaxScroll, viewH
            );
        }

        // Botón fijo inferior para ir a la ficha o pista en la Enciclopedia
        boolean hoverGuide = isOver(mouseX, mouseY, guideBtnX, guideBtnY, guideBtnW, guideBtnH);
        if (guideBtnEnabled) {
            EncyclopediaTheme.drawMinecraftButton(context, guideBtnX, guideBtnY, guideBtnW, guideBtnH, hoverGuide, ButtonStyle.SCARLET_GOLD);
            String btnText = bossDiscovered ? "Ver ficha en la Enciclopedia ->" : "Ver pista en la Enciclopedia ->";
            EncyclopediaTheme.drawCenteredScaledText(
                    context, this.textRenderer,
                    btnText,
                    guideBtnX + guideBtnW / 2.0F, guideBtnY + 7.0F, 0.90F,
                    0xFFFFFFFF, false
            );
        } else {
            EncyclopediaTheme.drawMinecraftButton(context, guideBtnX, guideBtnY, guideBtnW, guideBtnH, false, ButtonStyle.WOOD);
            EncyclopediaTheme.drawCenteredScaledText(
                    context, this.textRenderer,
                    "Próximamente por desarrollar",
                    guideBtnX + guideBtnW / 2.0F, guideBtnY + 7.0F, 0.80F,
                    EncyclopediaTheme.CREAM_MUTED, false
            );
        }
    }

    private int drawGlobalStatusBanner(DrawContext context, NodeVisualState state, int x, int y, int w) {
        int h = 18;
        int bg;
        int border;
        String text;
        int textColor;

        switch (state) {
            case COMPLETED -> {
                bg = EncyclopediaTheme.EMERALD_DARK;
                border = EncyclopediaTheme.GOLD_MAIN;
                text = "ESTADO GLOBAL: DERROTADO";
                textColor = EncyclopediaTheme.EMERALD_BRIGHT;
            }
            case UNLOCKED_NEXT -> {
                bg = EncyclopediaTheme.SCARLET_DARK;
                border = EncyclopediaTheme.GOLD_MAIN;
                text = "ESTADO GLOBAL: DISPONIBLE";
                textColor = EncyclopediaTheme.GOLD_BRIGHT;
            }
            case LOCKED_SPOILER -> {
                bg = EncyclopediaTheme.WOOD_DARK;
                border = EncyclopediaTheme.PARCHMENT_SHADOW;
                text = "ESTADO GLOBAL: ETAPA SIGUIENTE";
                textColor = EncyclopediaTheme.CREAM_SECONDARY;
            }
            default -> {
                bg = 0xFF2B2420;
                border = 0xFF5C5049;
                text = "FUTURA DUNGEON EN DESARROLLO";
                textColor = EncyclopediaTheme.CREAM_MUTED;
            }
        }

        context.fill(x, y, x + w, y + h, bg);
        context.drawBorder(x, y, w, h, border);
        EncyclopediaTheme.drawCenteredScaledText(context, this.textRenderer, text, x + w / 2.0F, y + 5.0F, 0.85F, textColor, false);
        return y + h;
    }

    private int drawInfoRowCard(DrawContext context, String label, String value, int x, int y, int w, int valueColor) {
        List<OrderedText> wrapped = this.textRenderer.wrapLines(Text.literal(value), w - 16);
        int h = Math.max(30, 16 + wrapped.size() * 10);
        EncyclopediaTheme.drawParchmentCard(context, x, y, w, h, false, false);
        EncyclopediaTheme.drawScaledText(context, this.textRenderer, label, x + 7, y + 5, 0.76F, EncyclopediaTheme.INK_MUTED, false);
        int vy = y + 15;
        for (OrderedText line : wrapped) {
            context.drawText(this.textRenderer, line, x + 7, vy, valueColor, false);
            vy += 10;
        }
        return y + h;
    }

    private int drawSummonKeyCard(
            DrawContext context,
            ProgressionNode node,
            boolean revealed,
            int x,
            int y,
            int w,
            int mouseX,
            int mouseY
    ) {
        int h = 36;
        EncyclopediaTheme.drawParchmentCard(context, x, y, w, h, false, false);

        int slotSize = 24;
        int sx = x + 6;
        int sy = y + (h - slotSize) / 2;
        ItemStack keyStack = revealed ? node.getKeyStack() : ItemStack.EMPTY;
        boolean hoverSlot = !keyStack.isEmpty() && isOver(mouseX, mouseY, sx, sy, slotSize, slotSize);

        EncyclopediaTheme.drawMinecraftSlot(context, sx, sy, slotSize, hoverSlot, false, EncyclopediaTheme.GOLD_DEEP);
        if (!keyStack.isEmpty()) {
            EncyclopediaTheme.drawScaledItem(context, keyStack, sx + slotSize / 2.0F, sy + slotSize / 2.0F, hoverSlot ? 1.15F : 1.0F);
            if (hoverSlot) {
                this.pendingTooltipStack = keyStack;
            }
        } else {
            EncyclopediaTheme.drawCenteredScaledText(
                    context, this.textRenderer, "?",
                    sx + slotSize / 2.0F, sy + 7.0F, 1.0F, EncyclopediaTheme.INK_MUTED, false
            );
        }

        EncyclopediaTheme.drawScaledText(
                context, this.textRenderer, "LLAVE DE INVOCACIÓN",
                sx + slotSize + 8, y + 6, 0.76F, EncyclopediaTheme.INK_MUTED, false
        );
        String keyLabel = revealed ? node.revealedKeyName() : "???";
        List<OrderedText> keyLines = this.textRenderer.wrapLines(Text.literal(keyLabel), w - slotSize - 20);
        if (!keyLines.isEmpty()) {
            context.drawText(this.textRenderer, keyLines.get(0), sx + slotSize + 8, y + 18, EncyclopediaTheme.INK_TITLE, false);
        }
        return y + h;
    }

    private void renderBottomFooter(DrawContext context) {
        int fy = winY + winH - bottomBarH + 2;
        String hints = "[Arrastrar] Mover Mapa   [Rueda] Zoom   [<- / ->] Cambiar Nodo   [Backspace] Enciclopedia   [ESC] Cerrar";
        if (this.textRenderer.getWidth(hints) > winW - 28) {
            hints = "[Arrastrar] Mapa · [<-/->] Nodo · [ESC] Cerrar";
        }
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, hints,
                winX + winW / 2.0F, fy + 3.0F, 0.84F, EncyclopediaTheme.CREAM_SECONDARY, false
        );
    }

    private void buildNodeHoverTooltip(ProgressionNode node, NodeVisualState state) {
        List<Text> lines = new ArrayList<>();
        boolean stageKnown = node.stage() != null;
        boolean bossDiscovered = isBossDiscovered(node);
        boolean hideTitle = !stageKnown || (node.isAntiClone() && !bossDiscovered);
        String prefix = node.isAntiClone()
                ? "Modo Anti · Etapa "
                : (node.isMiniBoss() ? "Subjefe · Etapa " : "Etapa ");
        lines.add(Text.literal(prefix + node.romanStep() + ": " + (hideTitle ? "???" : node.revealedTitle()))
                .formatted(Formatting.GOLD));
        switch (state) {
            case COMPLETED -> lines.add(Text.literal(node.isAntiClone() ? "Eco Anti derrotado" : (node.isMiniBoss() ? "Subjefe derrotado" : "Jefe derrotado")).formatted(Formatting.GREEN));
            case UNLOCKED_NEXT -> lines.add(Text.literal(bossDiscovered ? "Disponible · Objetivo localizado" : "Disponible · Sin descubrir").formatted(Formatting.RED));
            case LOCKED_SPOILER -> lines.add(Text.literal("Etapa siguiente · Pistas disponibles").formatted(Formatting.GRAY));
            case FUTURE_DEV -> lines.add(Text.literal("Próximamente por desarrollar").formatted(Formatting.DARK_GRAY));
        }
        lines.add(Text.literal("Clic para inspeccionar").formatted(Formatting.YELLOW));
        this.pendingTooltipLines = lines;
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

    private void selectAndFocusNode(int idx) {
        this.selectedNodeIndex = MathHelper.clamp(idx, 0, NODES.size() - 1);
        ProgressionNode node = NODES.get(this.selectedNodeIndex);
        this.targetPanX = -node.mapX() * this.targetZoom;
        this.targetPanY = -node.mapY() * this.targetZoom;
        this.previewYawDeg = 22.0F;
        this.previewPitchDeg = 8.0F;
        this.autoRotateBoss3D = true;
        this.detailScroll = 0;
        playPageSound();
    }

    private void returnToEncyclopedia(@Nullable String focusEntryId) {
        playPageSound();
        if (this.client == null) {
            return;
        }
        if (focusEntryId != null) {
            this.client.setScreen(new EncyclopediaScreen(focusEntryId));
        } else if (this.parentScreen instanceof EncyclopediaScreen) {
            this.client.setScreen(this.parentScreen);
        } else {
            this.client.setScreen(new EncyclopediaScreen());
        }
    }

    private void playPageSound() {
        if (this.client != null) {
            this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.0F));
        }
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

        if (isOver(mouseX, mouseY, backBtnX, backBtnY, backBtnW, backBtnH)) {
            returnToEncyclopedia(null);
            return true;
        }

        if (isOver(mouseX, mouseY, centerBtnX, centerBtnY, centerBtnW, centerBtnH)) {
            selectAndFocusNode(this.selectedNodeIndex);
            this.targetZoom = 1.0F;
            return true;
        }

        if (guideBtnEnabled && guideBtnW > 0 && isOver(mouseX, mouseY, guideBtnX, guideBtnY, guideBtnW, guideBtnH)) {
            ProgressionNode node = NODES.get(this.selectedNodeIndex);
            if (node.encyclopediaEntryId() != null) {
                returnToEncyclopedia(node.encyclopediaEntryId());
                return true;
            }
        }

        if (stageBoxW > 0 && isOver(mouseX, mouseY, stageBoxX, stageBoxY, stageBoxW, stageBoxH)) {
            if (isBossDiscovered(NODES.get(selectedNodeIndex))) {
                this.draggingBossStage = true;
                return true;
            }
        }

        if (isOver(mouseX, mouseY, mapViewX + 4, mapViewY + 4, mapViewW - 8, mapViewH - 8)) {
            this.draggingMap = true;
            this.movedDuringDrag = false;
            this.dragStartMouseX = mouseX;
            this.dragStartMouseY = mouseY;
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
        }

        if (draggingBossStage) {
            this.autoRotateBoss3D = false;
            this.previewYawDeg = (this.previewYawDeg + (float) deltaX * 1.3F) % 360.0F;
            this.previewPitchDeg = MathHelper.clamp(this.previewPitchDeg - (float) deltaY * 0.7F, -45.0F, 55.0F);
            return true;
        }

        if (draggingMap) {
            if (Math.hypot(mouseX - dragStartMouseX, mouseY - dragStartMouseY) > 4.0D) {
                this.movedDuringDrag = true;
            }
            this.panX = MathHelper.clamp(this.panX + (float) deltaX, -520.0F, 520.0F);
            this.panY = MathHelper.clamp(this.panY + (float) deltaY, -220.0F, 220.0F);
            this.targetPanX = this.panX;
            this.targetPanY = this.panY;
            return true;
        }

        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (draggingMap && !movedDuringDrag && hoveredNodeIndex >= 0) {
                selectAndFocusNode(hoveredNodeIndex);
            }
            this.draggingMap = false;
            this.draggingBossStage = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (isOver(mouseX, mouseY, detailX, detailY, detailW, detailH)) {
            this.detailScroll = MathHelper.clamp(this.detailScroll + (int) Math.round(-verticalAmount * 22.0), 0, this.detailMaxScroll);
            return true;
        }
        if (isOver(mouseX, mouseY, mapViewX, mapViewY, mapViewW, mapViewH)) {
            this.targetZoom = MathHelper.clamp(this.targetZoom + (float) verticalAmount * 0.10F, 0.75F, 1.35F);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (Prueba_no1Client.getEncyclopediaKey() != null
                && Prueba_no1Client.getEncyclopediaKey().matchesKey(keyCode, scanCode)) {
            this.close();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            returnToEncyclopedia(null);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_LEFT) {
            selectAndFocusNode(Math.max(0, selectedNodeIndex - 1));
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT) {
            selectAndFocusNode(Math.min(NODES.size() - 1, selectedNodeIndex + 1));
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private static boolean isOver(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
