package pruebano1.modid.mixin;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.ModelWithArms;
import net.minecraft.client.render.entity.state.ArmedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.client.PlayerPoseAnimator;

/**
 * Orienta el alimento o bebida en tercera persona justo antes de renderizarse en mano
 * para que acompañe la animación de comer o el vertido gradual al beber.
 */
@Mixin(HeldItemFeatureRenderer.class)
public abstract class PlayerConsumeHeldItemMixin<S extends ArmedEntityRenderState, M extends EntityModel<S> & ModelWithArms> {

    @Inject(
            method = "renderItem(Lnet/minecraft/client/render/entity/state/ArmedEntityRenderState;Lnet/minecraft/client/render/item/ItemRenderState;Lnet/minecraft/util/Arm;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/item/ItemRenderState;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;II)V"
            )
    )
    private void pruebaNo1$adjustThirdPersonConsumedItem(
            S state,
            ItemRenderState itemState,
            Arm arm,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            CallbackInfo ci
    ) {
        if (state instanceof PlayerEntityRenderState playerState) {
            PlayerPoseAnimator.applyThirdPersonHeldConsumeTransform(playerState, arm, matrices);
        }
    }
}
