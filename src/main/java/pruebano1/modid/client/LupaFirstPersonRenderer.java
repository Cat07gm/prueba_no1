package pruebano1.modid.client;

import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerModelPart;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;

/**
 * Renderiza en primera persona la Lupa 3D centrada en pantalla con su lente translúcido
 * y el brazo/mano real del jugador agarrando el mango al analizar.
 */
public final class LupaFirstPersonRenderer {

    public static final float LENS_FOCUS_DEPTH = 0.90F;
    public static final float LENS_INNER_RADIUS = 0.184F;
    public static final float LENS_OUTER_RADIUS = 0.232F;

    private static final float BEZEL_MID_RADIUS = 0.224F;
    private static final int RING_SEGMENTS = 24;
    private static final float RELEASE_DURATION_MS = 140.0F;
    private static final float HANDLE_GRIP_RADIUS = 0.440F;
    private static final float INV_SQRT_2 = 0.70710677F;

    private static final Identifier WHITE_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/guard_projectile_white.png"
    );
    private static final RenderLayer CUTOUT_LAYER = RenderLayer.getEntityCutoutNoCull(WHITE_TEXTURE);
    private static final RenderLayer TRANSLUCENT_LAYER = RenderLayer.getEntityTranslucent(WHITE_TEXTURE);

    private static Hand lastHand = Hand.MAIN_HAND;
    private static float lastPeakEase = 0.0F;
    private static long lastReleaseStartMs = 0L;

    private LupaFirstPersonRenderer() {
    }

    /** Proyecta un radio 3D en el plano del lente a píxeles de pantalla escalados. */
    public static float computeProjectedRadiusPx(MinecraftClient mc, int scaledWindowHeight, float radius3d) {
        float fovDeg = 70.0F;
        if (mc != null && mc.gameRenderer != null && mc.gameRenderer.getCamera() != null) {
            CameraSubmersionType submersion = mc.gameRenderer.getCamera().getSubmersionType();
            if (submersion == CameraSubmersionType.LAVA || submersion == CameraSubmersionType.WATER) {
                fovDeg *= (60.0F / 70.0F);
            }
        }
        float halfTan = (float) Math.tan(Math.toRadians(fovDeg * 0.5D));
        return (scaledWindowHeight * 0.5F) * (radius3d / (LENS_FOCUS_DEPTH * halfTan));
    }

    /** Renderiza la Lupa centrada y el brazo sujetando el mango si está activa o retrayéndose. */
    public static boolean renderFirstPersonIfFocusing(
            float tickDelta,
            MatrixStack matrices,
            VertexConsumerProvider.Immediate vertexConsumers,
            ClientPlayerEntity player,
            int light,
            EntityRenderDispatcher entityRenderDispatcher
    ) {
        if (player == null) {
            return false;
        }

        long nowMs = Util.getMeasuringTimeMs();
        boolean active = player.isUsingItem() && player.getActiveItem().isOf(ModItem.LUPA);
        float ease;

        if (active) {
            lastHand = player.getActiveHand();
            lastReleaseStartMs = 0L;
            float useTicks = player.getItemUseTime() + tickDelta;
            float rawT = MathHelper.clamp(useTicks / 5.0F, 0.0F, 1.0F);
            lastPeakEase = rawT * rawT * (3.0F - 2.0F * rawT);
            ease = lastPeakEase;
        } else {
            if (lastPeakEase > 0.02F && player.getStackInHand(lastHand).isOf(ModItem.LUPA)) {
                if (lastReleaseStartMs == 0L) {
                    lastReleaseStartMs = nowMs;
                }
                float rel = MathHelper.clamp((nowMs - lastReleaseStartMs) / RELEASE_DURATION_MS, 0.0F, 1.0F);
                float inv = 1.0F - rel;
                ease = lastPeakEase * (inv * inv * (3.0F - 2.0F * inv));
                if (rel >= 1.0F || ease <= 0.01F) {
                    lastPeakEase = 0.0F;
                    lastReleaseStartMs = 0L;
                    return false;
                }
            } else {
                lastPeakEase = 0.0F;
                lastReleaseStartMs = 0L;
                return false;
            }
        }

        Arm arm = (lastHand == Hand.MAIN_HAND) ? player.getMainArm() : player.getMainArm().getOpposite();
        float armSign = (arm == Arm.RIGHT) ? 1.0F : -1.0F;

        matrices.push();

        float lerpedPitch = MathHelper.lerp(tickDelta, player.lastRenderPitch, player.renderPitch);
        float lerpedYaw = MathHelper.lerp(tickDelta, player.lastRenderYaw, player.renderYaw);
        float swayPitch = MathHelper.clamp((player.getPitch(tickDelta) - lerpedPitch) * 0.02F, -0.6F, 0.6F);
        float swayYaw = MathHelper.clamp((player.getYaw(tickDelta) - lerpedYaw) * 0.02F, -0.6F, 0.6F);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(swayPitch));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(swayYaw));

        float breathT = (nowMs % 4000L) / 4000.0F * MathHelper.TAU;
        float breathX = MathHelper.cos(breathT) * 0.0018F * ease;
        float breathY = MathHelper.sin(breathT * 2.0F) * 0.0018F * ease;

        float posX = MathHelper.lerp(ease, armSign * 0.42F, 0.0F) + breathX;
        float posY = MathHelper.lerp(ease, -0.34F, 0.0F) + breathY;
        float posZ = MathHelper.lerp(ease, -0.76F, -LENS_FOCUS_DEPTH);
        matrices.translate(posX, posY, posZ);

        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(MathHelper.lerp(ease, -armSign * 22.0F, 0.0F)));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(MathHelper.lerp(ease, 16.0F, 0.0F)));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.lerp(ease, -armSign * 12.0F, 0.0F)));

        // Pasada 1: bisel dorado, cuello, mango de madera y mano real del jugador
        VertexConsumer cutout = vertexConsumers.getBuffer(CUTOUT_LAYER);
        MatrixStack.Entry rimEntry = matrices.peek();
        drawGoldBezel(rimEntry, cutout, light);
        drawOuterTrim(rimEntry, cutout, light);
        drawHandleAssembly(matrices, cutout, light, armSign);

        renderGrippingPlayerArm(matrices, vertexConsumers, player, arm, armSign, light, entityRenderDispatcher);
        vertexConsumers.draw();

        // Pasada 2: cristal translúcido muy limpio dentro del lente + reflejo especular
        VertexConsumer glass = vertexConsumers.getBuffer(TRANSLUCENT_LAYER);
        MatrixStack.Entry glassEntry = matrices.peek();
        drawLensGlass(glassEntry, glass, light);
        drawSpecularHighlight(glassEntry, glass, LightmapTextureManager.MAX_LIGHT_COORDINATE);

        matrices.pop();
        vertexConsumers.draw();
        return true;
    }

    private static void drawGoldBezel(MatrixStack.Entry entry, VertexConsumer vc, int light) {
        drawRingBand(entry, vc, light, LENS_INNER_RADIUS, BEZEL_MID_RADIUS, -0.022F, 0.022F, true);
    }

    private static void drawOuterTrim(MatrixStack.Entry entry, VertexConsumer vc, int light) {
        drawRingBand(entry, vc, light, BEZEL_MID_RADIUS, LENS_OUTER_RADIUS, -0.015F, 0.015F, false);
    }

    private static void drawRingBand(
            MatrixStack.Entry entry,
            VertexConsumer vc,
            int light,
            float rInner,
            float rOuter,
            float zBack,
            float zFront,
            boolean goldPalette
    ) {
        for (int i = 0; i < RING_SEGMENTS; i++) {
            double a0 = (i * MathHelper.TAU) / RING_SEGMENTS;
            double a1 = ((i + 1) * MathHelper.TAU) / RING_SEGMENTS;
            double aMid = (a0 + a1) * 0.5D;

            float c0 = (float) Math.cos(a0);
            float s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1);
            float s1 = (float) Math.sin(a1);
            float cm = (float) Math.cos(aMid);
            float sm = (float) Math.sin(aMid);

            // Luz desde arriba-izquierda para imitar la paleta exacta de lupa.png
            float highlight = MathHelper.clamp((-cm * 0.55F + sm * 0.80F) * 0.5F + 0.5F, 0.0F, 1.0F);
            int r;
            int g;
            int b;
            if (goldPalette) {
                if (highlight > 0.68F) {
                    r = 255; g = 240; b = 153; // #FFF099
                } else if (highlight > 0.30F) {
                    r = 230; g = 184; b = 62;  // #E6B83E
                } else {
                    r = 156; g = 111; b = 23;  // #9C6F17
                }
            } else {
                if (highlight > 0.45F) {
                    r = 156; g = 111; b = 23;  // #9C6F17
                } else {
                    r = 107; g = 71;  b = 18;  // #6B4712
                }
            }

            float xi0 = c0 * rInner;
            float yi0 = s0 * rInner;
            float xo0 = c0 * rOuter;
            float yo0 = s0 * rOuter;
            float xi1 = c1 * rInner;
            float yi1 = s1 * rInner;
            float xo1 = c1 * rOuter;
            float yo1 = s1 * rOuter;

            // Cara frontal (+Z) y cara trasera (-Z)
            drawQuad(entry, vc, light, xi0, yi0, zFront, xo0, yo0, zFront, xo1, yo1, zFront, xi1, yi1, zFront, 0.0F, 0.0F, 1.0F, r, g, b, 255);
            drawQuad(entry, vc, light, xi1, yi1, zBack, xo1, yo1, zBack, xo0, yo0, zBack, xi0, yi0, zBack, 0.0F, 0.0F, -1.0F, r, g, b, 255);
            // Pared interior y pared exterior
            drawQuad(entry, vc, light, xi0, yi0, zBack, xi0, yi0, zFront, xi1, yi1, zFront, xi1, yi1, zBack, -cm, -sm, 0.0F, r, g, b, 255);
            drawQuad(entry, vc, light, xo1, yo1, zBack, xo1, yo1, zFront, xo0, yo0, zFront, xo0, yo0, zBack, cm, sm, 0.0F, r, g, b, 255);
        }
    }

    private static void drawHandleAssembly(MatrixStack matrices, VertexConsumer vc, int light, float armSign) {
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(armSign * 45.0F));
        MatrixStack.Entry entry = matrices.peek();

        // Cuello de latón (#C9962B)
        drawBox(entry, vc, light, -0.028F, -0.272F, -0.024F, 0.028F, -0.220F, 0.024F, 201, 150, 43, 255);
        // Collarín dorado brillante (#FFF099 / #E6B83E)
        drawBox(entry, vc, light, -0.036F, -0.294F, -0.032F, 0.036F, -0.272F, 0.032F, 240, 204, 96, 255);
        // Mango de madera cálida (#8F562E) + núcleo/borde (#6E3E1E)
        drawBox(entry, vc, light, -0.030F, -0.575F, -0.030F, 0.030F, -0.294F, 0.030F, 143, 86, 46, 255);
        drawBox(entry, vc, light, -0.032F, -0.575F, -0.012F, 0.032F, -0.294F, 0.012F, 110, 62, 30, 255);
        // Pomo inferior de madera oscura y bronce (#45230F / #9C6F17)
        drawBox(entry, vc, light, -0.036F, -0.598F, -0.036F, 0.036F, -0.575F, 0.036F, 69, 35, 15, 255);
        drawBox(entry, vc, light, -0.030F, -0.608F, -0.030F, 0.030F, -0.598F, 0.030F, 156, 111, 23, 255);

        matrices.pop();
    }

    private static void renderGrippingPlayerArm(
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            ClientPlayerEntity player,
            Arm arm,
            float armSign,
            int light,
            EntityRenderDispatcher entityRenderDispatcher
    ) {
        if (player.isInvisible() || entityRenderDispatcher == null) {
            return;
        }
        EntityRenderer<? super AbstractClientPlayerEntity, ?> rawRenderer = entityRenderDispatcher.getRenderer(player);
        if (!(rawRenderer instanceof PlayerEntityRenderer playerRenderer)) {
            return;
        }

        matrices.push();

        float gripX = armSign * (HANDLE_GRIP_RADIUS * INV_SQRT_2);
        float gripY = -(HANDLE_GRIP_RADIUS * INV_SQRT_2);
        matrices.translate(gripX, gripY, 0.0F);

        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(armSign * 36.0F));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-34.0F));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(armSign * 20.0F));
        matrices.scale(1.02F, 1.02F, 1.02F);

        // Cancelar el pivote interno de PlayerEntityRenderer.renderArm (∓5, 2, 0 px y roll ±0.1 rad)
        matrices.translate(armSign * (0.85F / 16.0F), -(8.2F / 16.0F), 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-armSign * 0.1F * MathHelper.DEGREES_PER_RADIAN));
        matrices.translate(armSign * (5.0F / 16.0F), -(2.0F / 16.0F), 0.0F);

        Identifier skinTex = player.getSkinTextures().texture();
        if (arm == Arm.RIGHT) {
            playerRenderer.renderRightArm(
                    matrices,
                    vertexConsumers,
                    light,
                    skinTex,
                    player.isPartVisible(PlayerModelPart.RIGHT_SLEEVE)
            );
        } else {
            playerRenderer.renderLeftArm(
                    matrices,
                    vertexConsumers,
                    light,
                    skinTex,
                    player.isPartVisible(PlayerModelPart.LEFT_SLEEVE)
            );
        }

        matrices.pop();
    }

    private static void drawLensGlass(MatrixStack.Entry entry, VertexConsumer vc, int light) {
        for (int i = 0; i < RING_SEGMENTS; i++) {
            double a0 = (i * MathHelper.TAU) / RING_SEGMENTS;
            double a1 = ((i + 1) * MathHelper.TAU) / RING_SEGMENTS;
            float x0 = (float) Math.cos(a0) * LENS_INNER_RADIUS;
            float y0 = (float) Math.sin(a0) * LENS_INNER_RADIUS;
            float x1 = (float) Math.cos(a1) * LENS_INNER_RADIUS;
            float y1 = (float) Math.sin(a1) * LENS_INNER_RADIUS;

            drawQuad(entry, vc, light, 0.0F, 0.0F, 0.0F, x0, y0, 0.0F, x1, y1, 0.0F, 0.0F, 0.0F, 0.0F,
                    0.0F, 0.0F, 1.0F, 140, 230, 255, 16);
        }
    }

    private static void drawSpecularHighlight(MatrixStack.Entry entry, VertexConsumer vc, int light) {
        int arcSteps = 4;
        double startRad = Math.toRadians(118.0D);
        double endRad = Math.toRadians(158.0D);
        float rIn = 0.135F;
        float rOut = 0.166F;
        float z = 0.002F;

        for (int i = 0; i < arcSteps; i++) {
            double a0 = MathHelper.lerp(i / (double) arcSteps, startRad, endRad);
            double a1 = MathHelper.lerp((i + 1) / (double) arcSteps, startRad, endRad);
            float xi0 = (float) Math.cos(a0) * rIn;
            float yi0 = (float) Math.sin(a0) * rIn;
            float xo0 = (float) Math.cos(a0) * rOut;
            float yo0 = (float) Math.sin(a0) * rOut;
            float xi1 = (float) Math.cos(a1) * rIn;
            float yi1 = (float) Math.sin(a1) * rIn;
            float xo1 = (float) Math.cos(a1) * rOut;
            float yo1 = (float) Math.sin(a1) * rOut;

            drawQuad(entry, vc, light, xi0, yi0, z, xo0, yo0, z, xo1, yo1, z, xi1, yi1, z,
                    0.0F, 0.0F, 1.0F, 235, 250, 255, 50);
        }
    }

    private static void drawBox(
            MatrixStack.Entry entry,
            VertexConsumer vc,
            int light,
            float minX, float minY, float minZ,
            float maxX, float maxY, float maxZ,
            int r, int g, int b, int a
    ) {
        drawQuad(entry, vc, light, minX, maxY, minZ, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, 0.0F, 1.0F, 0.0F, r, g, b, a);
        drawQuad(entry, vc, light, minX, minY, maxZ, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, 0.0F, -1.0F, 0.0F, r, g, b, a);
        drawQuad(entry, vc, light, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, 0.0F, 0.0F, 1.0F, r, g, b, a);
        drawQuad(entry, vc, light, maxX, minY, minZ, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, 0.0F, 0.0F, -1.0F, r, g, b, a);
        drawQuad(entry, vc, light, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, -1.0F, 0.0F, 0.0F, r, g, b, a);
        drawQuad(entry, vc, light, maxX, minY, maxZ, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, 1.0F, 0.0F, 0.0F, r, g, b, a);
    }

    private static void drawQuad(
            MatrixStack.Entry entry,
            VertexConsumer vc,
            int light,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float x4, float y4, float z4,
            float nx, float ny, float nz,
            int r, int g, int b, int a
    ) {
        vc.vertex(entry, x1, y1, z1).color(r, g, b, a).texture(0.0F, 0.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
        vc.vertex(entry, x2, y2, z2).color(r, g, b, a).texture(0.0F, 1.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
        vc.vertex(entry, x3, y3, z3).color(r, g, b, a).texture(1.0F, 1.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
        vc.vertex(entry, x4, y4, z4).color(r, g, b, a).texture(1.0F, 0.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
    }
}
