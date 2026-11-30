package pruebano1.modid.mixin;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.HeadFeatureRenderer;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.ModItem;

/**
 * Evita que el ítem plano del Título TOP 1 se renderice dentro de la cabeza del jugador,
 * dejando visible únicamente el estandarte flotante encima de la cabeza.
 */
@Mixin(HeadFeatureRenderer.class)
public abstract class Top1HeadRenderSuppressMixin<S extends LivingEntityRenderState> {

    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/state/LivingEntityRenderState;FF)V",
            at = @At("HEAD"), cancellable = true)
    private void pruebaNo1$skipHeadItemForTop1Title(
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            S state,
            float limbAngle,
            float limbDistance,
            CallbackInfo ci
    ) {
        if (state instanceof BipedEntityRenderState biped && biped.equippedHeadStack.isOf(ModItem.TITULO_TOP1_REYNOSA)) {
            ci.cancel();
        }
    }
}
