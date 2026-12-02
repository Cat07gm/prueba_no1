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
        if (t >= 150.0F && t < 465.0F) {
            float bob = MathHelper.sin(t * 0.14F) * 0.08F;
            drawFloatingItem(matrices, consumers, itemRenderer, world, cam, stackToken,
                    anchor.x - 0.72D, anchor.y + 1.45D + bob, anchor.z + 0.55D,
                    0.55F, t * 4.5F);
        }

        if (t >= 310.0F && t < 465.0F) {
            float u = MathHelper.clamp((t - 310.0F) / 150.0F, 0.0F, 1.0F);
            float gather = u < 0.76F ? (u / 0.76F) : 1.0F;
            float absorb = u >= 0.85F ? MathHelper.clamp((u - 0.85F) / 0.15F, 0.0F, 1.0F) : 0.0F;
            float itemScale = 0.72F * (1.0F - absorb * 0.85F);

            for (int i = 0; i < 5; i++) {
                double ang = (i * (Math.PI * 2.0D / 5.0D)) + t * 0.095D;
                double radius = MathHelper.lerp(gather, 6.2D, 1.35D) * (1.0F - absorb * 0.85F);
                double startX = anchor.x + (i - 2) * 1.8D;
                double startY = anchor.y + 1.1D;
                double startZ = anchor.z + 12.2D;
                double orbitX = anchor.x + Math.cos(ang) * radius;
                double orbitY = anchor.y + MathHelper.lerp(gather, 1.4D, 2.35D) + Math.sin(t * 0.12F + i) * 0.18D;
                double orbitZ = anchor.z + Math.sin(ang) * radius;

                double ix = MathHelper.lerp(gather, startX, orbitX);
                double iy = MathHelper.lerp(gather, startY, orbitY);
                double iz = MathHelper.lerp(gather, startZ, orbitZ);
                drawFloatingItem(matrices, consumers, itemRenderer, world, cam, sixSpecialStacks[i],
                        ix, iy, iz, itemScale, t * 6.0F + i * 35.0F);
            }

            if (u > 0.20F) {
                float beamAlpha = MathHelper.sin(MathHelper.clamp((u - 0.20F) / 0.80F, 0.0F, 1.0F) * (float) Math.PI);
                renderVerticalPillar(matrices, consumers, cam, anchor.x, anchor.y, anchor.z,
                        0.45F + beamAlpha * 0.42F, 16.0F, 210, 60, 255, Math.round(beamAlpha * 125.0F), t);
            }
        }

        if (t >= 668.0F && t < 710.0F) {
            float su = MathHelper.clamp((t - 668.0F) / 42.0F, 0.0F, 1.0F);
            renderXSlashEffect(matrices, consumers, cam, anchor.x, anchor.y + 1.35D, anchor.z + 5.2D, su);
        }

        if (t >= 960.0F && t < 1038.0F) {
            float pu = MathHelper.clamp((t - 960.0F) / 78.0F, 0.0F, 1.0F);
            float fadeIn = MathHelper.clamp(pu / 0.20F, 0.0F, 1.0F);
            float fadeOut = pu <= 0.65F ? 1.0F : 1.0F - MathHelper.clamp((pu - 0.65F) / 0.35F, 0.0F, 1.0F);
            float height = 6.0F + Math.min(1.0F, pu * 1.4F) * 32.0F;
            double soulX = anchor.x;
            double soulY = anchor.y;
            double soulZ = anchor.z + 7.2D;
            int goldAlpha = Math.round(150.0F * fadeIn * fadeOut);
            int cyanAlpha = Math.round(115.0F * fadeIn * fadeOut);
            renderVerticalPillar(matrices, consumers, cam, soulX, soulY, soulZ, 0.92F, height, 255, 224, 110, goldAlpha, t * 0.8F);
            renderVerticalPillar(matrices, consumers, cam, soulX, soulY, soulZ, 0.46F, height * 1.15F, 145, 250, 255, cyanAlpha, -t * 1.2F);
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
        if (t < 15.0F || t > 365.0F) {
            return;
        }
        float fadeOut = t <= 330.0F ? 1.0F : 1.0F - MathHelper.clamp((t - 330.0F) / 35.0F, 0.0F, 1.0F);
        float rampIn = MathHelper.clamp((t - 15.0F) / 35.0F, 0.0F, 1.0F);
        float pillarWidth = MathHelper.lerp(rampIn, 0.35F, 1.55F);
        int pillarAlpha = Math.round(125.0F * rampIn * fadeOut);
        if (pillarAlpha > 3) {
            renderVerticalPillar(matrices, consumers, cam, anchor.x, anchor.y, anchor.z,
                    pillarWidth, 44.0F, 235, 80, 255, pillarAlpha, t);
            renderVerticalPillar(matrices, consumers, cam, anchor.x, anchor.y, anchor.z,
                    pillarWidth * 0.45F, 44.0F, 255, 225, 110, Math.round(pillarAlpha * 0.85F), -t * 1.4F);
        }

        if (t < 280.0F) {
            float u = MathHelper.clamp((t - 15.0F) / 255.0F, 0.0F, 1.0F);
            float compress = u < 0.80F ? 0.0F : (u - 0.80F) / 0.20F;
            double radius = MathHelper.lerp(u, 4.9D, 1.6D) * (1.0F - compress * 0.92F);
            double orbitY = anchor.y + MathHelper.lerp(u, 2.2D, 7.6D);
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

        if (t >= 185.0F && t < 285.0F) {
            float crownFrac = MathHelper.clamp((t - 185.0F) / 88.0F, 0.0F, 1.0F);
            double crownY = MathHelper.lerp(crownFrac, anchor.y + 20.5D, anchor.y + 8.8D);
            float crownScale = t < 275.0F ? 1.85F : 1.85F * (1.0F - MathHelper.clamp((t - 275.0F) / 10.0F, 0.0F, 1.0F));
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
        if (t < 340.0F) {
            return;
        }
        float alphaScale;
        if (t < 375.0F) {
            alphaScale = MathHelper.clamp((t - 340.0F) / 35.0F, 0.0F, 1.0F);
        } else if (t <= 610.0F) {
            alphaScale = 1.0F;
        } else {
            alphaScale = 1.0F - MathHelper.clamp((t - 610.0F) / 70.0F, 0.0F, 1.0F);
        }

        int beamAlpha = Math.round(135.0F * alphaScale);
        if (beamAlpha > 4) {
            renderVerticalPillar(matrices, consumers, cam, anchor.x, anchor.y, anchor.z,
                    1.35F, 52.0F, 120, 245, 255, beamAlpha, t);
            renderVerticalPillar(matrices, consumers, cam, anchor.x, anchor.y, anchor.z,
                    0.58F, 52.0F, 255, 232, 130, Math.round(beamAlpha * 0.9F), -t * 1.25F);
        }

        if (t < 610.0F) {
            float prog = MathHelper.clamp((t - 340.0F) / 270.0F, 0.0F, 1.0F);
            double spread = prog < 0.70F
                    ? MathHelper.lerp(prog / 0.70F, 0.4D, 3.6D)
                    : MathHelper.lerp((prog - 0.70F) / 0.30F, 3.6D, 1.35D);
            double ringY = prog < 0.70F
                    ? MathHelper.lerp(prog / 0.70F, anchor.y + 3.2D, anchor.y + 4.6D)
                    : MathHelper.lerp((prog - 0.70F) / 0.30F, anchor.y + 4.6D, anchor.y + 0.85D);

            for (int i = 0; i < sixSpecialStacks.length; i++) {
                double ang = (i * (Math.PI * 2.0D / 6.0D)) + t * 0.09D;
                drawFloatingItem(matrices, consumers, itemRenderer, world, cam, sixSpecialStacks[i],
                        anchor.x + Math.cos(ang) * spread,
                        ringY + Math.sin(t * 0.14F + i) * 0.2D,
                        anchor.z + Math.sin(ang) * spread,
                        0.82F, t * 5.0F + i * 60.0F);
            }

            double topY = prog < 0.70F
                    ? MathHelper.lerp(prog / 0.70F, anchor.y + 4.8D, anchor.y + 6.8D)
                    : MathHelper.lerp((prog - 0.70F) / 0.30F, anchor.y + 6.8D, anchor.y + 1.25D);
            drawFloatingItem(matrices, consumers, itemRenderer, world, cam, stackTop1,
                    anchor.x, topY, anchor.z, 1.35F, t * 4.5F);
        }
    }

    private static void renderXSlashEffect(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            Vec3d cam,
            double x,
            double y,
            double z,
            float progress
    ) {
        float fade = progress < 0.15F ? (progress / 0.15F) : (1.0F - MathHelper.clamp((progress - 0.15F) / 0.85F, 0.0F, 1.0F));
        int alpha = Math.round(235.0F * fade);
        if (alpha <= 4) {
            return;
        }
        float len = 2.6F + progress * 1.4F;
        float thick = 0.22F * (1.0F - progress * 0.45F);
        RenderLayer layer = RenderLayer.getEntityTranslucentEmissive(WHITE_TEXTURE, false);
        VertexConsumer vc = consumers.getBuffer(layer);

        for (int arm = 0; arm < 2; arm++) {
            float angleDeg = arm == 0 ? 42.0F : -42.0F;
            matrices.push();
            matrices.translate(x - cam.x, y - cam.y, z - cam.z);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angleDeg));
            MatrixStack.Entry entry = matrices.peek();
            Matrix4f mat = entry.getPositionMatrix();
            emitVerticalQuad(vc, mat, entry, -len, -thick, 0.0F, len, thick, 0.0F, 255, 45, 90, alpha);
            emitVerticalQuad(vc, mat, entry, -len * 0.85F, -thick * 0.45F, 0.02F, len * 0.85F, thick * 0.45F, 0.02F, 235, 195, 255, alpha);
            matrices.pop();
        }
        if (consumers instanceof VertexConsumerProvider.Immediate imm) {
            imm.draw(layer);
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
