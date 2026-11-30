package pruebano1.modid.client;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.block.DeathMuralBlock;
import pruebano1.modid.block.DeathMuralBlockEntity;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Renderiza el tótem publicitario vertical completo del Mural de Muertes en la Torre ADN:
 * pedestal central de acero cepillado, doble bastidor negro mate con ranura lateral
 * y vitrina frontal retroiluminada con el ranking de Los MoMos más papeados y bajas por jefe.
 */
public class DeathMuralBlockEntityRenderer implements BlockEntityRenderer<DeathMuralBlockEntity> {

    private static final Identifier TOTEM_TEXTURE = Identifier.of(Prueba_no1.MOD_ID, "textures/block/death_mural_totem.png");

    // Coordenadas UV del atlas 64x64 (con pequeño margen interno para evitar sangrado de mipmaps)
    private static final float STEEL_U0 = 0.02F, STEEL_V0 = 0.02F, STEEL_U1 = 0.48F, STEEL_V1 = 0.48F;
    private static final float FRAME_U0 = 0.52F, FRAME_V0 = 0.02F, FRAME_U1 = 0.98F, FRAME_V1 = 0.48F;
    private static final float GROOVE_U0 = 0.02F, GROOVE_V0 = 0.52F, GROOVE_U1 = 0.48F, GROOVE_V1 = 0.98F;
    private static final float POSTER_U0 = 0.52F, POSTER_V0 = 0.52F, POSTER_U1 = 0.98F, POSTER_V1 = 0.98F;

    private static final int RENDER_DISTANCE = 36;
    private static final double RENDER_DISTANCE_SQ = RENDER_DISTANCE * RENDER_DISTANCE;
    private static final double TEXT_RENDER_DISTANCE_SQ = 28.0D * 28.0D;

    private static final OrderedText TITLE_TEXT = Text.literal("Papeados").asOrderedText();
    private static final OrderedText NO_RECORDS_TEXT = Text.literal("Sin registros todavía").asOrderedText();
    private static final OrderedText NO_KILLS_TEXT = Text.literal("Sin bajas").asOrderedText();

    private final TextRenderer textRenderer;
    private final float titleHalfWidth;
    private final float noRecordsHalfWidth;
    private final float noKillsHalfWidth;
    private final Map<DeathMuralBlockEntity, CachedPosterText> textCache = new WeakHashMap<>();

    private static final class CachedPosterText {
        final int version;
        final int maxRows;
        final OrderedText[] rowNames;
        final OrderedText[] rowCounts;
        final float[] rowCountWidths;
        final int[] rowColors;
        final int[] countColors;
        final OrderedText[] bossLines;
        final float[] bossHalfWidths;
        final OrderedText totalLine;
        final float totalHalfWidth;

        CachedPosterText(DeathMuralBlockEntity entity, TextRenderer textRenderer) {
            this.version = entity.getRenderDataVersion();
            List<String> lines = entity.getTopLines();
            List<Integer> counts = entity.getTopCounts();
            this.maxRows = Math.min(5, lines.size());
            this.rowNames = new OrderedText[this.maxRows];
            this.rowCounts = new OrderedText[this.maxRows];
            this.rowCountWidths = new float[this.maxRows];
            this.rowColors = new int[this.maxRows];
            this.countColors = new int[this.maxRows];

            for (int i = 0; i < this.maxRows; i++) {
                int count = i < counts.size() ? counts.get(i) : 0;
                boolean isLeader = i == 0 && count > 0;
                this.rowColors[i] = isLeader ? EncyclopediaTheme.INK_SCARLET : EncyclopediaTheme.INK_TITLE;
                this.countColors[i] = isLeader ? EncyclopediaTheme.INK_SCARLET : EncyclopediaTheme.INK_BODY;
                this.rowNames[i] = Text.literal(lines.get(i)).asOrderedText();
                OrderedText countText = Text.literal(String.valueOf(count)).asOrderedText();
                this.rowCounts[i] = countText;
                this.rowCountWidths[i] = textRenderer.getWidth(countText) * 0.0118F;
            }

            List<String> bosses = entity.getTopBossLines();
            int bossCount = Math.min(2, bosses.size());
            this.bossLines = new OrderedText[bossCount];
            this.bossHalfWidths = new float[bossCount];
            for (int i = 0; i < bossCount; i++) {
                OrderedText bossText = Text.literal(bosses.get(i)).asOrderedText();
                this.bossLines[i] = bossText;
                this.bossHalfWidths[i] = textRenderer.getWidth(bossText) * 0.0098F * 0.5F;
            }

            this.totalLine = Text.literal("Total: " + entity.getTotalDeaths()).asOrderedText();
            this.totalHalfWidth = textRenderer.getWidth(this.totalLine) * 0.0098F * 0.5F;
        }
    }

    public DeathMuralBlockEntityRenderer(BlockEntityRendererFactory.Context context) {
        this.textRenderer = context.getTextRenderer();
        this.titleHalfWidth = this.textRenderer.getWidth(TITLE_TEXT) * 0.0155F * 0.5F;
        this.noRecordsHalfWidth = this.textRenderer.getWidth(NO_RECORDS_TEXT) * 0.0110F * 0.5F;
        this.noKillsHalfWidth = this.textRenderer.getWidth(NO_KILLS_TEXT) * 0.0095F * 0.5F;
    }

    @Override
    public boolean rendersOutsideBoundingBox(DeathMuralBlockEntity entity) {
        return false;
    }

    @Override
    public int getRenderDistance() {
        return RENDER_DISTANCE;
    }

    @Override
    public boolean isInRenderDistance(DeathMuralBlockEntity entity, Vec3d cameraPos) {
        BlockState state = entity.getCachedState();
        if (!(state.getBlock() instanceof DeathMuralBlock) || !state.get(DeathMuralBlock.CONTROLLER)) {
            return false;
        }
        BlockPos pos = entity.getPos();
        double dx = cameraPos.x - (pos.getX() + 0.5D);
        double dy = cameraPos.y - (pos.getY() + 0.5D);
        double dz = cameraPos.z - (pos.getZ() + 0.5D);
        return (dx * dx + dy * dy + dz * dz) <= RENDER_DISTANCE_SQ;
    }

    @Override
    public void render(DeathMuralBlockEntity entity, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light, int overlay) {
        BlockState state = entity.getCachedState();
        if (!(state.getBlock() instanceof DeathMuralBlock) || !state.get(DeathMuralBlock.CONTROLLER)) {
            return;
        }
        Direction facing = state.get(DeathMuralBlock.FACING);

        boolean showFront = true;
        boolean showText = true;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.gameRenderer != null && mc.gameRenderer.getCamera() != null) {
            Vec3d camPos = mc.gameRenderer.getCamera().getPos();
            BlockPos pos = entity.getPos();
            double dx = camPos.x - (pos.getX() + 0.5D);
            double dy = camPos.y - (pos.getY() + 1.8D);
            double dz = camPos.z - (pos.getZ() + 0.5D);
            double distSq = dx * dx + dy * dy + dz * dz;
            double frontDot = dx * facing.getOffsetX() + dz * facing.getOffsetZ();
            showFront = frontDot > -0.25D;
            showText = frontDot > -0.15D && distSq <= TEXT_RENDER_DISTANCE_SQ;
        }

        matrices.push();
        matrices.translate(0.5D, 0.0D, 0.5D);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-facing.getPositiveHorizontalDegrees()));

        VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntitySolid(TOTEM_TEXTURE));
        MatrixStack.Entry entry = matrices.peek();

        // 1. Placa base y pedestal de madera oscura / bronce acorde a la Enciclopedia (altura 0.00..0.92)
        fillCuboid(vc, entry, light, -0.54F, 0.00F, -0.19F, 0.54F, 0.05F, 0.19F,
                FRAME_U0, FRAME_V0, FRAME_U1, FRAME_V1, 255, 255, 255);
        fillCuboid(vc, entry, light, -0.46F, 0.05F, -0.14F, 0.46F, 0.92F, 0.14F,
                STEEL_U0, STEEL_V0, STEEL_U1, STEEL_V1, 255, 255, 255);

        // 2. Carcasa trasera negra mate y ranura central profunda (perfil icónico del MUPI)
        fillCuboid(vc, entry, light, -1.18F, 0.90F, -0.18F, 1.18F, 3.86F, -0.04F,
                FRAME_U0, FRAME_V0, FRAME_U1, FRAME_V1, 255, 255, 255);
        fillCuboid(vc, entry, light, -1.12F, 0.95F, -0.04F, 1.12F, 3.81F, 0.03F,
                GROOVE_U0, GROOVE_V0, GROOVE_U1, GROOVE_V1, 255, 255, 255);

        // 3. Marco frontal negro mate en 4 barras alrededor de la vitrina [-1.02..1.02, 1.06..3.70]
        // Barra inferior
        fillCuboid(vc, entry, light, -1.18F, 0.90F, 0.03F, 1.18F, 1.06F, 0.18F,
                FRAME_U0, FRAME_V0, FRAME_U1, FRAME_V1, 255, 255, 255);
        // Barra superior
        fillCuboid(vc, entry, light, -1.18F, 3.70F, 0.03F, 1.18F, 3.86F, 0.18F,
                FRAME_U0, FRAME_V0, FRAME_U1, FRAME_V1, 255, 255, 255);
        // Montante izquierdo
        fillCuboid(vc, entry, light, -1.18F, 1.06F, 0.03F, -1.02F, 3.70F, 0.18F,
                FRAME_U0, FRAME_V0, FRAME_U1, FRAME_V1, 255, 255, 255);
        // Montante derecho
        fillCuboid(vc, entry, light, 1.02F, 1.06F, 0.03F, 1.18F, 3.70F, 0.18F,
                FRAME_U0, FRAME_V0, FRAME_U1, FRAME_V1, 255, 255, 255);

        CachedPosterText cached = null;
        if (showFront) {
            // 4. Hoja de pergamino iluminada directamente, estilo simple y limpio de la Enciclopedia
            int fullBright = LightmapTextureManager.MAX_LIGHT_COORDINATE;
            fillFrontQuad(vc, entry, fullBright, -1.02F, 1.06F, 1.02F, 3.70F, 0.135F,
                    POSTER_U0, POSTER_V0, POSTER_U1, POSTER_V1, 255, 255, 255);

            // Filete fino dorado/tinta en el borde interior de la hoja
            float bx0 = -0.95F, bx1 = 0.95F, by0 = 1.14F, by1 = 3.62F, t = 0.012F;
            fillFrontQuad(vc, entry, fullBright, bx0, by1 - t, bx1, by1, 0.137F,
                    POSTER_U0, POSTER_V0, POSTER_U1, POSTER_V1, 181, 147, 102);
            fillFrontQuad(vc, entry, fullBright, bx0, by0, bx1, by0 + t, 0.137F,
                    POSTER_U0, POSTER_V0, POSTER_U1, POSTER_V1, 181, 147, 102);
            fillFrontQuad(vc, entry, fullBright, bx0, by0, bx0 + t, by1, 0.137F,
                    POSTER_U0, POSTER_V0, POSTER_U1, POSTER_V1, 181, 147, 102);
            fillFrontQuad(vc, entry, fullBright, bx1 - t, by0, bx1, by1, 0.137F,
                    POSTER_U0, POSTER_V0, POSTER_U1, POSTER_V1, 181, 147, 102);

            // Línea divisoria bajo el título y sobre el resumen inferior
            fillFrontQuad(vc, entry, fullBright, -0.84F, 3.31F, 0.84F, 3.322F, 0.138F,
                    POSTER_U0, POSTER_V0, POSTER_U1, POSTER_V1, 158, 22, 32);
            fillFrontQuad(vc, entry, fullBright, -0.84F, 1.76F, 0.84F, 1.772F, 0.138F,
                    POSTER_U0, POSTER_V0, POSTER_U1, POSTER_V1, 181, 147, 102);

            cached = getOrBuildTextCache(entity);
            int maxRows = cached.maxRows;
            // Emitir todas las líneas separadoras antes de dibujar texto para no invalidar vc al cambiar de RenderLayer
            for (int i = 0; i + 1 < maxRows; i++) {
                float rowTop = 3.16F - i * 0.255F;
                fillFrontQuad(vc, entry, fullBright, -0.82F, rowTop - 0.175F, 0.82F, rowTop - 0.167F, 0.138F,
                        POSTER_U0, POSTER_V0, POSTER_U1, POSTER_V1, 214, 194, 158);
            }
        }

        if (showText) {
            if (cached == null) {
                cached = getOrBuildTextCache(entity);
            }
            // 5. Textos limpios en tinta sobre el pergamino (sin tarjetas ni causas bajo el nombre)
            drawOrderedLeft(matrices, vertexConsumers, TITLE_TEXT, -this.titleHalfWidth, 3.52F, 0.144F,
                    0.0155F, EncyclopediaTheme.INK_TITLE);

            if (cached.maxRows == 0) {
                drawOrderedLeft(matrices, vertexConsumers, NO_RECORDS_TEXT, -this.noRecordsHalfWidth, 2.75F, 0.144F,
                        0.0110F, EncyclopediaTheme.INK_MUTED);
            } else {
                for (int i = 0; i < cached.maxRows; i++) {
                    float rowTop = 3.16F - i * 0.255F;
                    drawOrderedLeft(matrices, vertexConsumers, cached.rowNames[i], -0.82F, rowTop, 0.144F,
                            0.0118F, cached.rowColors[i]);
                    drawOrderedLeft(matrices, vertexConsumers, cached.rowCounts[i], 0.82F - cached.rowCountWidths[i], rowTop, 0.144F,
                            0.0118F, cached.countColors[i]);
                }
            }

            if (cached.bossLines.length == 0) {
                drawOrderedLeft(matrices, vertexConsumers, NO_KILLS_TEXT, -this.noKillsHalfWidth, 1.56F, 0.144F,
                        0.0095F, EncyclopediaTheme.INK_MUTED);
            } else {
                for (int i = 0; i < cached.bossLines.length; i++) {
                    drawOrderedLeft(matrices, vertexConsumers, cached.bossLines[i], -cached.bossHalfWidths[i], 1.62F - i * 0.135F, 0.144F,
                            0.0098F, EncyclopediaTheme.INK_BODY);
                }
            }
            drawOrderedLeft(matrices, vertexConsumers, cached.totalLine, -cached.totalHalfWidth, 1.30F, 0.144F,
                    0.0098F, EncyclopediaTheme.INK_MUTED);
        }

        matrices.pop();
    }

    private CachedPosterText getOrBuildTextCache(DeathMuralBlockEntity entity) {
        CachedPosterText cached = this.textCache.get(entity);
        int ver = entity.getRenderDataVersion();
        if (cached == null || cached.version != ver) {
            cached = new CachedPosterText(entity, this.textRenderer);
            this.textCache.put(entity, cached);
        }
        return cached;
    }

    private void drawOrderedLeft(MatrixStack matrices, VertexConsumerProvider buffers,
                                 OrderedText text, float x, float topY, float z, float scale, int color) {
        matrices.push();
        matrices.translate(x, topY, z);
        matrices.scale(scale, -scale, scale);
        Matrix4f mat = matrices.peek().getPositionMatrix();
        this.textRenderer.draw(
                text, 0.0F, 0.0F, color, false, mat, buffers,
                TextRenderer.TextLayerType.NORMAL, 0, LightmapTextureManager.MAX_LIGHT_COORDINATE
        );
        matrices.pop();
    }

    private static void fillFrontQuad(VertexConsumer vc, MatrixStack.Entry entry, int light,
                                      float x0, float y0, float x1, float y1, float z,
                                      float u0, float v0, float u1, float v1, int r, int g, int b) {
        Matrix4f mat = entry.getPositionMatrix();
        vc.vertex(mat, x0, y1, z).color(r, g, b, 255).texture(u0, v0)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0.0F, 0.0F, 1.0F);
        vc.vertex(mat, x0, y0, z).color(r, g, b, 255).texture(u0, v1)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0.0F, 0.0F, 1.0F);
        vc.vertex(mat, x1, y0, z).color(r, g, b, 255).texture(u1, v1)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0.0F, 0.0F, 1.0F);
        vc.vertex(mat, x1, y1, z).color(r, g, b, 255).texture(u1, v0)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0.0F, 0.0F, 1.0F);
    }

    private static void fillCuboid(VertexConsumer vc, MatrixStack.Entry entry, int light,
                                   float x0, float y0, float z0, float x1, float y1, float z1,
                                   float u0, float v0, float u1, float v1, int r, int g, int b) {
        Matrix4f mat = entry.getPositionMatrix();
        // Front (+Z)
        emitQuad(vc, mat, entry, light,
                x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1,
                u0, v0, u1, v1, Math.round(r * 0.96F), Math.round(g * 0.96F), Math.round(b * 0.96F),
                0.0F, 0.0F, 1.0F);
        // Back (-Z)
        emitQuad(vc, mat, entry, light,
                x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0,
                u0, v0, u1, v1, Math.round(r * 0.88F), Math.round(g * 0.88F), Math.round(b * 0.88F),
                0.0F, 0.0F, -1.0F);
        // Left (-X)
        emitQuad(vc, mat, entry, light,
                x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1,
                u0, v0, u1, v1, Math.round(r * 0.84F), Math.round(g * 0.84F), Math.round(b * 0.84F),
                -1.0F, 0.0F, 0.0F);
        // Right (+X)
        emitQuad(vc, mat, entry, light,
                x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0,
                u0, v0, u1, v1, Math.round(r * 0.84F), Math.round(g * 0.84F), Math.round(b * 0.84F),
                1.0F, 0.0F, 0.0F);
        // Top (+Y)
        emitQuad(vc, mat, entry, light,
                x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0,
                u0, v0, u1, v1, r, g, b,
                0.0F, 1.0F, 0.0F);
        // Bottom (-Y)
        emitQuad(vc, mat, entry, light,
                x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1,
                u0, v0, u1, v1, Math.round(r * 0.68F), Math.round(g * 0.68F), Math.round(b * 0.68F),
                0.0F, -1.0F, 0.0F);
    }

    private static void emitQuad(VertexConsumer vc, Matrix4f mat, MatrixStack.Entry entry, int light,
                                 float x0, float y0, float z0,
                                 float x1, float y1, float z1,
                                 float x2, float y2, float z2,
                                 float x3, float y3, float z3,
                                 float u0, float v0, float u1, float v1,
                                 int r, int g, int b, float nx, float ny, float nz) {
        vc.vertex(mat, x0, y0, z0).color(r, g, b, 255).texture(u0, v0)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
        vc.vertex(mat, x1, y1, z1).color(r, g, b, 255).texture(u0, v1)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
        vc.vertex(mat, x2, y2, z2).color(r, g, b, 255).texture(u1, v1)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
        vc.vertex(mat, x3, y3, z3).color(r, g, b, 255).texture(u1, v0)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
    }
}
