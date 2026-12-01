package pruebano1.modid.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ModelTransformationMode;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.AntiLonTerryEntity;

/** Renderizador 3D de reliquias y haces de energía para cinemáticas. */
public final class AntiLonTerryCinematicRenderer {

    private static final Identifier WHITE_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID, "textures/entity/guard_projectile_white.png"
    );
    private static final int LIGHT_FULL = LightmapTextureManager.MAX_LIGHT_COORDINATE;
    private static final int OVERLAY_DEFAULT = OverlayTexture.DEFAULT_UV;

    private static ItemStack[] sixSpecialStacks = null;
    private static ItemStack stackToken = ItemStack.EMPTY;
    private static ItemStack stackTop1 = ItemStack.EMPTY;

    private AntiLonTerryCinematicRenderer() {
    }

    private static void ensureStacks() {
        if (sixSpecialStacks != null) {
            return;
        }
        sixSpecialStacks = new ItemStack[]{
                new ItemStack(ModItem.MILOFANS),
                new ItemStack(ModItem.GTA6_FISICO),
                new ItemStack(ModItem.PORMHUB),
                new ItemStack(ModItem.MOTO_DE_ROQUE),
                new ItemStack(ModItem.SIXSEVEN),
                new ItemStack(ModItem.TOKEN_PIRATA)
        };
        stackToken = sixSpecialStacks[5];
        stackTop1 = new ItemStack(ModItem.TITULO_TOP1_REYNOSA);
    }

    public static void renderWorld(WorldRenderContext context) {
        if (!AntiLonTerryCinematicController.isCameraOverrideActive() || context.world() == null) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getItemRenderer() == null) {
            return;
        }
        VertexConsumerProvider consumers = context.consumers();
        if (consumers == null) {
            return;
        }
        MatrixStack matrices = context.matrixStack();
        if (matrices == null) {
            return;
        }

        ensureStacks();
        float tickDelta = context.tickCounter().getTickDelta(false);
        float t = AntiLonTerryCinematicController.getSmoothTicks(tickDelta);
        int scene = AntiLonTerryCinematicController.getActiveScene();
        Vec3d anchor = AntiLonTerryCinematicController.getAnchorCenterVec();
        Vec3d cam = context.camera().getPos();
        ItemRenderer itemRenderer = client.getItemRenderer();

        if (scene == AntiLonTerryEntity.SCENE_ZONA_ANTI_INTRO) {
            renderIntroRelics(matrices, consumers, itemRenderer, context.world(), cam, anchor, t);
        } else if (scene == AntiLonTerryEntity.SCENE_PHASE3_ASCENSION) {
            renderPhase3AscensionVisuals(matrices, consumers, itemRenderer, context.world(), cam, anchor, t);
        } else if (scene == AntiLonTerryEntity.SCENE_FINAL_DEFEAT) {
            renderFinalDefeatVisuals(matrices, consumers, itemRenderer, context.world(), cam, anchor, t);
        }
    }

    private static void renderIntroRelics(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            ItemRenderer itemRenderer,
            net.minecraft.world.World world,
            Vec3d cam,
            Vec3d anchor,
            float t
    ) {
        if (t >= 115.0F && t < 365.0F) {
            float bob = MathHelper.sin(t * 0.14F) * 0.08F;
            drawFloatingItem(matrices, consumers, itemRenderer, world, cam, stackToken,
                    anchor.x - 0.72D, anchor.y + 1.45D + bob, anchor.z + 0.55D,
                    0.55F, t * 4.5F);
        }

        if (t >= 230.0F && t < 365.0F) {
            float u = MathHelper.clamp((t - 230.0F) / 130.0F, 0.0F, 1.0F);
            float gather = u < 0.75F ? (u / 0.75F) : 1.0F;
            float absorb = u >= 0.85F ? MathHelper.clamp((u - 0.85F) / 0.15F, 0.0F, 1.0F) : 0.0F;
            float itemScale = 0.72F * (1.0F - absorb * 0.85F);

            for (int i = 0; i < 5; i++) {
                double ang = (i * (Math.PI * 2.0D / 5.0D)) + t * 0.095D;
                double radius = MathHelper.lerp(gather, 6.2D, 1.35D) * (1.0F - absorb * 0.85F);
                double startX = anchor.x + (i - 2) * 1.8D;
                double startY = anchor.y + 1.1D;
                double startZ = anchor.z + 11.5D;
                double orbitX = anchor.x + Math.cos(ang) * radius;
                double orbitY = anchor.y + MathHelper.lerp(gather, 1.4D, 2.35D) + Math.sin(t * 0.12F + i) * 0.18D;
                double orbitZ = anchor.z + Math.sin(ang) * radius;

                double ix = MathHelper.lerp(gather, startX, orbitX);
                double iy = MathHelper.lerp(gather, startY, orbitY);
                double iz = MathHelper.lerp(gather, startZ, orbitZ);
                drawFloatingItem(matrices, consumers, itemRenderer, world, cam, sixSpecialStacks[i],
                        ix, iy, iz, itemScale, t * 6.0F + i * 35.0F);
            }

            if (u > 0.25F) {
                float beamAlpha = MathHelper.sin(MathHelper.clamp((u - 0.25F) / 0.75F, 0.0F, 1.0F) * (float) Math.PI);
                renderVerticalPillar(matrices, consumers, cam, anchor.x, anchor.y, anchor.z,
                        0.45F + beamAlpha * 0.35F, 14.0F, 210, 60, 255, Math.round(beamAlpha * 115.0F), t);
            }
        }
    }

    private static void renderPhase3AscensionVisuals(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            ItemRenderer itemRenderer,
            net.minecraft.world.World world,
            Vec3d cam,
            Vec3d anchor,
            float t
    ) {
        if (t < 15.0F || t > 260.0F) {
            return;
        }
        float fadeOut = t <= 235.0F ? 1.0F : 1.0F - MathHelper.clamp((t - 235.0F) / 25.0F, 0.0F, 1.0F);
        float rampIn = MathHelper.clamp((t - 15.0F) / 30.0F, 0.0F, 1.0F);
        float pillarWidth = MathHelper.lerp(rampIn, 0.35F, 1.45F);
        int pillarAlpha = Math.round(115.0F * rampIn * fadeOut);
        if (pillarAlpha > 3) {
            renderVerticalPillar(matrices, consumers, cam, anchor.x, anchor.y, anchor.z,
                    pillarWidth, 42.0F, 235, 80, 255, pillarAlpha, t);
            renderVerticalPillar(matrices, consumers, cam, anchor.x, anchor.y, anchor.z,
                    pillarWidth * 0.45F, 42.0F, 255, 225, 110, Math.round(pillarAlpha * 0.85F), -t * 1.4F);
        }

        if (t < 208.0F) {
            float u = MathHelper.clamp((t - 15.0F) / 185.0F, 0.0F, 1.0F);
            float compress = u < 0.80F ? 0.0F : (u - 0.80F) / 0.20F;
            double radius = MathHelper.lerp(u, 4.8D, 1.6D) * (1.0F - compress * 0.92F);
            double orbitY = anchor.y + MathHelper.lerp(u, 2.2D, 7.2D);
            float scale = 0.88F * (1.0F - compress * 0.78F);

            for (int i = 0; i < sixSpecialStacks.length; i++) {
                double ang = (i * (Math.PI * 2.0D / 6.0D)) + t * 0.11D;
                drawFloatingItem(matrices, consumers, itemRenderer, world, cam, sixSpecialStacks[i],
                        anchor.x + Math.cos(ang) * radius,
                        orbitY + Math.sin(t * 0.16F + i) * 0.35D,
                        anchor.z + Math.sin(ang) * radius,
                        scale, t * 7.5F + i * 60.0F);
            }
        }

        if (t >= 145.0F && t < 212.0F) {
            float crownFrac = MathHelper.clamp((t - 145.0F) / 60.0F, 0.0F, 1.0F);
            double crownY = MathHelper.lerp(crownFrac, anchor.y + 19.5D, anchor.y + 8.6D);
            float crownScale = t < 205.0F ? 1.85F : 1.85F * (1.0F - MathHelper.clamp((t - 205.0F) / 7.0F, 0.0F, 1.0F));
            drawFloatingItem(matrices, consumers, itemRenderer, world, cam, stackTop1,
                    anchor.x, crownY, anchor.z, crownScale, t * 4.0F);
        }
    }

    private static void renderFinalDefeatVisuals(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            ItemRenderer itemRenderer,
            net.minecraft.world.World world,
            Vec3d cam,
            Vec3d anchor,
            float t
    ) {
        if (t < 260.0F) {
            return;
        }
        float alphaScale;
        if (t < 285.0F) {
            alphaScale = MathHelper.clamp((t - 260.0F) / 25.0F, 0.0F, 1.0F);
        } else if (t <= 445.0F) {
            alphaScale = 1.0F;
        } else {
            alphaScale = 1.0F - MathHelper.clamp((t - 445.0F) / 48.0F, 0.0F, 1.0F);
        }

        int beamAlpha = Math.round(135.0F * alphaScale);
        if (beamAlpha > 4) {
            renderVerticalPillar(matrices, consumers, cam, anchor.x, anchor.y, anchor.z,
                    1.35F, 52.0F, 120, 245, 255, beamAlpha, t);
            renderVerticalPillar(matrices, consumers, cam, anchor.x, anchor.y, anchor.z,
                    0.58F, 52.0F, 255, 232, 130, Math.round(beamAlpha * 0.9F), -t * 1.25F);
        }

        if (t < 445.0F) {
            float prog = MathHelper.clamp((t - 260.0F) / 185.0F, 0.0F, 1.0F);
            double spread = prog < 0.70F
                    ? MathHelper.lerp(prog / 0.70F, 0.4D, 3.4D)
                    : MathHelper.lerp((prog - 0.70F) / 0.30F, 3.4D, 1.35D);
            double ringY = prog < 0.70F
                    ? MathHelper.lerp(prog / 0.70F, anchor.y + 3.2D, anchor.y + 4.4D)
                    : MathHelper.lerp((prog - 0.70F) / 0.30F, anchor.y + 4.4D, anchor.y + 0.85D);

            for (int i = 0; i < sixSpecialStacks.length; i++) {
                double ang = (i * (Math.PI * 2.0D / 6.0D)) + t * 0.09D;
                drawFloatingItem(matrices, consumers, itemRenderer, world, cam, sixSpecialStacks[i],
                        anchor.x + Math.cos(ang) * spread,
                        ringY + Math.sin(t * 0.14F + i) * 0.2D,
                        anchor.z + Math.sin(ang) * spread,
                        0.82F, t * 5.0F + i * 60.0F);
            }

            double topY = prog < 0.70F
                    ? MathHelper.lerp(prog / 0.70F, anchor.y + 4.8D, anchor.y + 6.4D)
                    : MathHelper.lerp((prog - 0.70F) / 0.30F, anchor.y + 6.4D, anchor.y + 1.25D);
            drawFloatingItem(matrices, consumers, itemRenderer, world, cam, stackTop1,
                    anchor.x, topY, anchor.z, 1.35F, t * 4.5F);
        }
    }

    private static void drawFloatingItem(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            ItemRenderer itemRenderer,
            net.minecraft.world.World world,
            Vec3d cam,
            ItemStack stack,
            double x,
            double y,
            double z,
            float scale,
            float spinDeg
    ) {
        if (stack.isEmpty() || scale <= 0.02F) {
            return;
        }
        matrices.push();
        matrices.translate(x - cam.x, y - cam.y, z - cam.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spinDeg));
        matrices.scale(scale, scale, scale);
        itemRenderer.renderItem(stack, ModelTransformationMode.FIXED, LIGHT_FULL, OVERLAY_DEFAULT, matrices, consumers, world, 0);
        matrices.pop();
    }

    private static void renderVerticalPillar(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            Vec3d cam,
            double cx,
            double baseY,
            double cz,
            float halfW,
            float height,
            int r,
            int g,
            int b,
            int alpha,
            float rotSeed
    ) {
        if (alpha <= 2) {
            return;
        }
        RenderLayer layer = RenderLayer.getEntityTranslucentEmissive(WHITE_TEXTURE, false);
        VertexConsumer vc = consumers.getBuffer(layer);

        matrices.push();
        matrices.translate(cx - cam.x, baseY - cam.y, cz - cam.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(rotSeed * 3.0F));
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f mat = entry.getPositionMatrix();

        emitVerticalQuad(vc, mat, entry, -halfW, 0.0F, -halfW, halfW, height, halfW, r, g, b, alpha);
        emitVerticalQuad(vc, mat, entry, -halfW, 0.0F, halfW, halfW, height, -halfW, r, g, b, alpha);

        matrices.pop();
        if (consumers instanceof VertexConsumerProvider.Immediate imm) {
            imm.draw(layer);
        }
    }

    private static void emitVerticalQuad(
            VertexConsumer vc,
            Matrix4f mat,
            MatrixStack.Entry entry,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            int r, int g, int b, int a
    ) {
        vc.vertex(mat, x0, y0, z0).color(r, g, b, a).texture(0.0F, 0.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0.0F, 1.0F, 0.0F);
        vc.vertex(mat, x1, y0, z1).color(r, g, b, a).texture(1.0F, 0.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0.0F, 1.0F, 0.0F);
        vc.vertex(mat, x1, y1, z1).color(r, g, b, Math.max(0, a / 3)).texture(1.0F, 1.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0.0F, 1.0F, 0.0F);
        vc.vertex(mat, x0, y1, z0).color(r, g, b, Math.max(0, a / 3)).texture(0.0F, 1.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0.0F, 1.0F, 0.0F);

        vc.vertex(mat, x0, y1, z0).color(r, g, b, Math.max(0, a / 3)).texture(0.0F, 1.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0.0F, -1.0F, 0.0F);
        vc.vertex(mat, x1, y1, z1).color(r, g, b, Math.max(0, a / 3)).texture(1.0F, 1.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0.0F, -1.0F, 0.0F);
        vc.vertex(mat, x1, y0, z1).color(r, g, b, a).texture(1.0F, 0.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0.0F, -1.0F, 0.0F);
        vc.vertex(mat, x0, y0, z0).color(r, g, b, a).texture(0.0F, 0.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0.0F, -1.0F, 0.0F);
    }
}
