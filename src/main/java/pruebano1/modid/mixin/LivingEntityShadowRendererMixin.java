package pruebano1.modid.mixin;

import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.client.ArmandoElOrdenClient;
import pruebano1.modid.client.LivingEntityShadowRenderStateAccess;

/** Mixin de integración con el motor base. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityShadowRendererMixin {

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
            access.pruebaNo1$setArmandoShadow(ArmandoElOrdenClient.isShadowEntity(entity.getId()));
        }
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
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("TAIL")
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
        if (state.deathTime > 0.0F || state.invisible) {
            return;
        }

        matrices.push();
        float eyeY = Math.max(0.25F, state.standingEyeHeight * state.baseScale);
        float zOff = Math.max(0.22F, state.width * 0.44F + 0.04F);
        matrices.translate(0.0F, eyeY, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - (state.bodyYaw + state.yawDegrees)));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-state.pitch));
        matrices.translate(0.0F, 0.0F, zOff);

        MatrixStack.Entry entry = matrices.peek();
        Matrix4f mat = entry.getPositionMatrix();
        VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEyes(ARMANDO_SHADOW_EYES_TEX));

        drawEyeQuad(vc, entry, mat, -0.15F, -0.05F, -0.025F, 0.040F);
        drawEyeQuad(vc, entry, mat, 0.05F, 0.15F, -0.025F, 0.040F);
        matrices.pop();
    }

    @Unique
    private static void drawEyeQuad(VertexConsumer vc, MatrixStack.Entry entry, Matrix4f mat,
                                    float x0, float x1, float y0, float y1) {
        int fullLight = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        int overlay = OverlayTexture.DEFAULT_UV;
        vc.vertex(mat, x0, y0, 0.0F).color(255, 255, 255, 255).texture(0.0F, 1.0F).overlay(overlay).light(fullLight).normal(entry, 0.0F, 0.0F, 1.0F);
        vc.vertex(mat, x1, y0, 0.0F).color(255, 255, 255, 255).texture(1.0F, 1.0F).overlay(overlay).light(fullLight).normal(entry, 0.0F, 0.0F, 1.0F);
        vc.vertex(mat, x1, y1, 0.0F).color(255, 255, 255, 255).texture(1.0F, 0.0F).overlay(overlay).light(fullLight).normal(entry, 0.0F, 0.0F, 1.0F);
        vc.vertex(mat, x0, y1, 0.0F).color(255, 255, 255, 255).texture(0.0F, 0.0F).overlay(overlay).light(fullLight).normal(entry, 0.0F, 0.0F, 1.0F);
        // Cara trasera por si el modelo apunta en el eje opuesto
        vc.vertex(mat, x0, y1, 0.0F).color(255, 255, 255, 255).texture(0.0F, 0.0F).overlay(overlay).light(fullLight).normal(entry, 0.0F, 0.0F, -1.0F);
        vc.vertex(mat, x1, y1, 0.0F).color(255, 255, 255, 255).texture(1.0F, 0.0F).overlay(overlay).light(fullLight).normal(entry, 0.0F, 0.0F, -1.0F);
        vc.vertex(mat, x1, y0, 0.0F).color(255, 255, 255, 255).texture(1.0F, 1.0F).overlay(overlay).light(fullLight).normal(entry, 0.0F, 0.0F, -1.0F);
        vc.vertex(mat, x0, y0, 0.0F).color(255, 255, 255, 255).texture(0.0F, 1.0F).overlay(overlay).light(fullLight).normal(entry, 0.0F, 0.0F, -1.0F);
    }
}
