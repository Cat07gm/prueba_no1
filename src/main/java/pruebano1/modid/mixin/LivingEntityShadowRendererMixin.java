package pruebano1.modid.mixin;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.state.EndermanEntityRenderState;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.client.ArmandoElOrdenClient;
import pruebano1.modid.client.DesarmandoClient;
import pruebano1.modid.client.DesarmandoGhostRenderHelper;
import pruebano1.modid.client.LivingEntityShadowRenderStateAccess;
import pruebano1.modid.world.WorldDayDifficultyManager;

import java.util.WeakHashMap;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityShadowRendererMixin {

    @Unique
    private static final WeakHashMap<EntityModel<?>, Byte> MODEL_EYE_ANCHOR_CACHE = new WeakHashMap<>();

    @Unique
    private static final Identifier ARMANDO_SHADOW_EYES_TEX = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/armando_shadow_eyes.png"
    );

    @Inject(
            method = "updateRenderState(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL")
    )
    private void pruebaNo1$captureShadowFlag(LivingEntity entity, LivingEntityRenderState state, float tickDelta, CallbackInfo ci) {
        if (state instanceof LivingEntityShadowRenderStateAccess access) {
            access.pruebaNo1$setArmandoShadow(ArmandoElOrdenClient.resolveShadowForRender(entity.getId()));
            boolean desarmandoGhost = DesarmandoClient.isActive()
                    && !ArmandoElOrdenClient.isActive()
                    && entity.getWorld().getRegistryKey() == World.OVERWORLD
                    && entity.isInvisible()
                    && WorldDayDifficultyManager.isScalableCommonMob(entity);
            access.pruebaNo1$setDesarmandoGhost(desarmandoGhost);
        }
        if (state instanceof pruebano1.modid.client.AstralitaSpikeRenderStateAccess spikeAccess) {
            if (entity instanceof net.minecraft.entity.player.PlayerEntity playerEntity) {
                spikeAccess.pruebaNo1$setAstralitaSpikeRatio(
                        pruebano1.modid.world.AstralitaSpikeChargeManager.getClientChargeRatio(playerEntity, tickDelta)
                );
            } else {
                spikeAccess.pruebaNo1$setAstralitaSpikeRatio(0.0F);
            }
        }
        if (state instanceof pruebano1.modid.client.ScartyRenderStateAccess scartyAccess) {
            scartyAccess.pruebaNo1$setScartyEntityId(entity.getId());
            scartyAccess.pruebaNo1$setScartyFlyBlend(
                    pruebano1.modid.client.ScartyWingTrailRenderer.updateAndGetFlyBlend(entity)
            );
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Redirect(
            method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/entity/feature/FeatureRenderer;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/state/EntityRenderState;FF)V"
            )
    )
    private void pruebaNo1$wrapDesarmandoFeatureRender(
            FeatureRenderer feature,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            EntityRenderState state,
            float yawDegrees,
            float pitch
    ) {
        VertexConsumerProvider effective = vertexConsumers;
        if (state instanceof LivingEntityShadowRenderStateAccess access
                && !access.pruebaNo1$isArmandoShadow()
                && access.pruebaNo1$isDesarmandoGhost()
                && DesarmandoGhostRenderHelper.shouldDimFeature(feature)) {
            effective = DesarmandoGhostRenderHelper.wrap(vertexConsumers, feature);
        }
        feature.render(matrices, effective, light, state, yawDegrees, pitch);
    }

    @Inject(
            method = "getMixColor(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;)I",
            at = @At("HEAD"),
            cancellable = true
    )
    private void pruebaNo1$pitchBlackSilhouette(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
        if (state instanceof LivingEntityShadowRenderStateAccess access && access.pruebaNo1$isArmandoShadow()) {
            cir.setReturnValue(0xFF040404);
        }
    }

    @Inject(
            method = "shouldRenderFeatures(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void pruebaNo1$hideNonShadowFeatures(LivingEntityRenderState state, CallbackInfoReturnable<Boolean> cir) {
        if (state instanceof LivingEntityShadowRenderStateAccess access && access.pruebaNo1$isArmandoShadow()) {
            // Conservar EndermanEyesFeatureRenderer para que los Enderman sombríos mantengan sus ojos morados
            if (state instanceof EndermanEntityRenderState) {
                return;
            }
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;pop()V")
    )
    private void pruebaNo1$renderGlowingWhiteEyes(
            LivingEntityRenderState state,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            CallbackInfo ci
    ) {
        if (!(state instanceof LivingEntityShadowRenderStateAccess access) || !access.pruebaNo1$isArmandoShadow()) {
            return;
        }
        if (state instanceof EndermanEntityRenderState || state.deathTime > 0.0F || state.invisible) {
            return;
        }

        EntityModel<?> entityModel = ((FeatureRendererContext<?, ?>) (Object) this).getModel();
        if (entityModel != null) {
            byte cachedMode = MODEL_EYE_ANCHOR_CACHE.getOrDefault(entityModel, (byte) 0);
            if (cachedMode != 3) {
                boolean[] drawn = {false};
                if (cachedMode == 0 || cachedMode == 1) {
                    entityModel.getRootPart().forEachCuboid(matrices, (entry, path, index, cuboid) -> {
                        if (!drawn[0] && index == 0 && (path.equals("/head") || path.endsWith("/head"))) {
                            drawn[0] = true;
                            drawEyesOnCuboidFront(vertexConsumers, entry, cuboid);
                        }
                    });
                    if (drawn[0]) {
                        if (cachedMode == 0) {
                            MODEL_EYE_ANCHOR_CACHE.put(entityModel, (byte) 1);
                        }
                        return;
                    }
                }
                if (cachedMode == 0 || cachedMode == 2) {
                    entityModel.getRootPart().forEachCuboid(matrices, (entry, path, index, cuboid) -> {
                        if (!drawn[0] && index == 0 && (path.equals("/cube") || path.equals("/body") || path.endsWith("/body"))) {
                            drawn[0] = true;
                            drawEyesOnCuboidFront(vertexConsumers, entry, cuboid);
                        }
                    });
                    if (drawn[0]) {
                        if (cachedMode == 0) {
                            MODEL_EYE_ANCHOR_CACHE.put(entityModel, (byte) 2);
                        }
                        return;
                    }
                }
                MODEL_EYE_ANCHOR_CACHE.put(entityModel, (byte) 3);
            }
        }

        // Respaldo orientado hacia el frente real (-Z en espacio de modelo)
        matrices.push();
        matrices.translate(0.0F, 1.501F - Math.max(0.25F, state.standingEyeHeight), 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(state.yawDegrees));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(state.pitch));
        float zFront = -(Math.max(0.22F, state.width * 0.44F + 0.02F));
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f mat = entry.getPositionMatrix();
        VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEyes(ARMANDO_SHADOW_EYES_TEX));
        drawEyeQuad(vc, entry, mat, -0.15F, -0.05F, -0.040F, 0.025F, zFront);
        drawEyeQuad(vc, entry, mat, 0.05F, 0.15F, -0.040F, 0.025F, zFront);
        matrices.pop();
    }

    @Unique
    private static void drawEyesOnCuboidFront(
            VertexConsumerProvider vertexConsumers,
            MatrixStack.Entry entry,
            ModelPart.Cuboid cuboid
    ) {
        float w = Math.max(2.0F, cuboid.maxX - cuboid.minX);
        float h = Math.max(2.0F, cuboid.maxY - cuboid.minY);
        float midX = (cuboid.minX + cuboid.maxX) * 0.5F;
        float cy = cuboid.minY + h * 0.53F;
        float halfH = Math.max(0.55F, h * 0.085F);

        // En todos los modelos de Minecraft la cara frontal de la cabeza apunta hacia minZ (-Z)
        float zFront = (cuboid.minZ - 0.12F) / 16.0F;
        float y0 = (cy - halfH) / 16.0F;
        float y1 = (cy + halfH) / 16.0F;
        float leftX0 = (midX - w * 0.34F) / 16.0F;
        float leftX1 = (midX - w * 0.11F) / 16.0F;
        float rightX0 = (midX + w * 0.11F) / 16.0F;
        float rightX1 = (midX + w * 0.34F) / 16.0F;

        Matrix4f mat = entry.getPositionMatrix();
        VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEyes(ARMANDO_SHADOW_EYES_TEX));
        drawEyeQuad(vc, entry, mat, leftX0, leftX1, y0, y1, zFront);
        drawEyeQuad(vc, entry, mat, rightX0, rightX1, y0, y1, zFront);
    }

    @Unique
    private static void drawEyeQuad(
            VertexConsumer vc,
            MatrixStack.Entry entry,
            Matrix4f mat,
            float x0,
            float x1,
            float y0,
            float y1,
            float z
    ) {
        int fullLight = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        int overlay = OverlayTexture.DEFAULT_UV;
        vc.vertex(mat, x0, y1, z).color(255, 255, 255, 255).texture(0.0F, 1.0F).overlay(overlay).light(fullLight).normal(entry, 0.0F, 0.0F, -1.0F);
        vc.vertex(mat, x1, y1, z).color(255, 255, 255, 255).texture(1.0F, 1.0F).overlay(overlay).light(fullLight).normal(entry, 0.0F, 0.0F, -1.0F);
        vc.vertex(mat, x1, y0, z).color(255, 255, 255, 255).texture(1.0F, 0.0F).overlay(overlay).light(fullLight).normal(entry, 0.0F, 0.0F, -1.0F);
        vc.vertex(mat, x0, y0, z).color(255, 255, 255, 255).texture(0.0F, 0.0F).overlay(overlay).light(fullLight).normal(entry, 0.0F, 0.0F, -1.0F);
    }
}
