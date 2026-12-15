package pruebano1.modid.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import pruebano1.modid.Prueba_no1;

import java.util.Map;
import java.util.UUID;

/** Campo de fuerza esférico translúcido azul/dorado que aparece brevemente al absorber explosiones de Creeper. */
public final class CreeperForceFieldRenderer {

    private static final Identifier FORCE_FIELD_TEX = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/misc/creeper_force_field.png"
    );
    private static final RenderLayer FORCE_FIELD_LAYER = RenderLayer.getEntityTranslucentEmissive(FORCE_FIELD_TEX, false);

    private static final int LAT_BANDS = 14;
    private static final int LON_SEGMENTS = 24;
    private static final int GRID_COLS = LON_SEGMENTS + 1;
    private static final int GRID_ROWS = LAT_BANDS + 1;

    private static final float[] SPHERE_X = new float[GRID_ROWS * GRID_COLS];
    private static final float[] SPHERE_Y = new float[GRID_ROWS * GRID_COLS];
    private static final float[] SPHERE_Z = new float[GRID_ROWS * GRID_COLS];
    private static final float[] SPHERE_U = new float[GRID_ROWS * GRID_COLS];
    private static final float[] SPHERE_V = new float[GRID_ROWS * GRID_COLS];

    static {
        for (int r = 0; r < GRID_ROWS; r++) {
            float v = r / (float) LAT_BANDS;
            double phi = Math.PI * v;
            float sinPhi = (float) Math.sin(phi);
            float cosPhi = (float) Math.cos(phi);
            for (int c = 0; c < GRID_COLS; c++) {
                float u = c / (float) LON_SEGMENTS;
                double theta = (Math.PI * 2.0D) * u;
                int idx = r * GRID_COLS + c;
                SPHERE_X[idx] = sinPhi * (float) Math.cos(theta);
                SPHERE_Y[idx] = cosPhi;
                SPHERE_Z[idx] = sinPhi * (float) Math.sin(theta);
                SPHERE_U[idx] = u * 6.0F;
                SPHERE_V[idx] = v * 3.0F;
            }
        }
    }

    private CreeperForceFieldRenderer() {
    }

    public static void render(WorldRenderContext context) {
        if (!CreeperShieldClientState.hasActiveAnimations() || context == null || context.world() == null) {
            return;
        }
        VertexConsumerProvider consumers = context.consumers();
        if (consumers == null) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        float tickDelta = context.tickCounter().getTickDelta(false);
        MatrixStack matrices = context.matrixStack();
        if (matrices == null) {
            matrices = new MatrixStack();
        }
        Vec3d cam = context.camera().getPos();
        boolean firstPerson = mc != null && mc.options.getPerspective().isFirstPerson();

        VertexConsumer vc = consumers.getBuffer(FORCE_FIELD_LAYER);
        boolean renderedAny = false;

        for (Map.Entry<UUID, CreeperShieldClientState.TriggerAnim> entry : CreeperShieldClientState.getActiveAnimations().entrySet()) {
            PlayerEntity player = context.world().getPlayerByUuid(entry.getKey());
            if (player == null || !player.isAlive()) {
                continue;
            }
            CreeperShieldClientState.TriggerAnim anim = entry.getValue();
            float age = anim.ageTicks + tickDelta;
            float progress = MathHelper.clamp(age / CreeperShieldClientState.MAX_ANIM_TICKS, 0.0F, 1.0F);
            if (progress >= 1.0F) {
                continue;
            }

            // Expansión rápida en los primeros ~3.6 ticks y suave estabilización
            float expandT = MathHelper.clamp(progress / 0.22F, 0.0F, 1.0F);
            float easeOut = 1.0F - (1.0F - expandT) * (1.0F - expandT) * (1.0F - expandT);
            float radius = MathHelper.lerp(easeOut, 0.45F, 1.24F) + progress * 0.08F;

            // Baja opacidad: aparición veloz + breve sostén + desvanecimiento limpio
            float fadeIn = MathHelper.clamp(progress / 0.14F, 0.0F, 1.0F);
            float fadeOut = progress < 0.42F
                    ? 1.0F
                    : 1.0F - ((progress - 0.42F) / 0.58F);
            fadeOut = fadeOut * fadeOut;
            float visibility = fadeIn * fadeOut;
            float baseAlpha = 152.0F * visibility;
            if (mc != null && player == mc.player && firstPerson) {
                baseAlpha *= 0.58F;
            }
            if (baseAlpha < 1.0F) {
                continue;
            }

            Vec3d center = player.getLerpedPos(tickDelta).add(0.0D, player.getHeight() * 0.5D, 0.0D);
            int baseR = anim.golden ? 255 : 48;
            int baseG = anim.golden ? 205 : 182;
            int baseB = anim.golden ? 42 : 255;

            matrices.push();
            matrices.translate(center.x - cam.x, center.y - cam.y, center.z - cam.z);
            MatrixStack.Entry matEntry = matrices.peek();
            Matrix4f mat = matEntry.getPositionMatrix();

            float scrollU = (age * 0.035F) % 1.0F;
            float scrollV = (-age * 0.025F) % 1.0F;
            int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
            int ov = OverlayTexture.DEFAULT_UV;

            for (int r = 0; r < LAT_BANDS; r++) {
                float rippleR0 = 0.72F + 0.28F * MathHelper.sin(r * 0.70F - age * 0.90F);
                float rippleR1 = 0.72F + 0.28F * MathHelper.sin((r + 1) * 0.70F - age * 0.90F);
                int a0 = MathHelper.clamp(Math.round(baseAlpha * rippleR0), 0, 185);
                int a1 = MathHelper.clamp(Math.round(baseAlpha * rippleR1), 0, 185);

                for (int c = 0; c < LON_SEGMENTS; c++) {
                    int i00 = r * GRID_COLS + c;
                    int i10 = (r + 1) * GRID_COLS + c;
                    int i11 = i10 + 1;
                    int i01 = i00 + 1;

                    float nx00 = SPHERE_X[i00], ny00 = SPHERE_Y[i00], nz00 = SPHERE_Z[i00];
                    float nx10 = SPHERE_X[i10], ny10 = SPHERE_Y[i10], nz10 = SPHERE_Z[i10];
                    float nx11 = SPHERE_X[i11], ny11 = SPHERE_Y[i11], nz11 = SPHERE_Z[i11];
                    float nx01 = SPHERE_X[i01], ny01 = SPHERE_Y[i01], nz01 = SPHERE_Z[i01];

                    vc.vertex(mat, nx00 * radius, ny00 * radius, nz00 * radius)
                            .color(baseR, baseG, baseB, a0)
                            .texture(SPHERE_U[i00] + scrollU, SPHERE_V[i00] + scrollV)
                            .overlay(ov).light(light).normal(matEntry, nx00, ny00, nz00);
                    vc.vertex(mat, nx10 * radius, ny10 * radius, nz10 * radius)
                            .color(baseR, baseG, baseB, a1)
                            .texture(SPHERE_U[i10] + scrollU, SPHERE_V[i10] + scrollV)
                            .overlay(ov).light(light).normal(matEntry, nx10, ny10, nz10);
                    vc.vertex(mat, nx11 * radius, ny11 * radius, nz11 * radius)
                            .color(baseR, baseG, baseB, a1)
                            .texture(SPHERE_U[i11] + scrollU, SPHERE_V[i11] + scrollV)
                            .overlay(ov).light(light).normal(matEntry, nx11, ny11, nz11);
                    vc.vertex(mat, nx01 * radius, ny01 * radius, nz01 * radius)
                            .color(baseR, baseG, baseB, a0)
                            .texture(SPHERE_U[i01] + scrollU, SPHERE_V[i01] + scrollV)
                            .overlay(ov).light(light).normal(matEntry, nx01, ny01, nz01);
                }
            }

            matrices.pop();
            renderedAny = true;
        }

        if (renderedAny && consumers instanceof VertexConsumerProvider.Immediate immediate) {
            immediate.draw(FORCE_FIELD_LAYER);
        }
    }
}
