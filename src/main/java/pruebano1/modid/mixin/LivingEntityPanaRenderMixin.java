package pruebano1.modid.mixin;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.client.CatPanaBillboardRenderer;
import pruebano1.modid.client.CatRenderStatePanaAccess;
import pruebano1.modid.entity.CatPanaAccess;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityPanaRenderMixin {

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void pruebaNo1$replaceCatWithPanaImage(
            LivingEntityRenderState state,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            CallbackInfo ci
    ) {
        if (state instanceof CatRenderStatePanaAccess access && access.pruebaNo1$getPanaMode() != CatPanaAccess.PANA_NONE) {
            CatPanaBillboardRenderer.render(
                    access.pruebaNo1$getPanaMode(),
                    access.pruebaNo1$getPanaAge(),
                    matrices,
                    vertexConsumers
            );
            ci.cancel();
        }
    }

    @Inject(
            method = "getShadowRadius(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;)F",
            at = @At("HEAD"),
            cancellable = true
    )
    private void pruebaNo1$hideCatShadowDuringPana(
            LivingEntityRenderState state,
            CallbackInfoReturnable<Float> cir
    ) {
        if (state instanceof CatRenderStatePanaAccess access && access.pruebaNo1$getPanaMode() != CatPanaAccess.PANA_NONE) {
            cir.setReturnValue(0.0F);
        }
    }
}
