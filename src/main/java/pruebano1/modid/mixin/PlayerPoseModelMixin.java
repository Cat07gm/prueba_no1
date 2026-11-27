package pruebano1.modid.mixin;

import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.client.PlayerPoseAnimator;

/**
 * Aplica las posturas personalizadas de agachado y salto al modelo bípedo del jugador
 * (y modelos acoplados como la capa) después de que vanilla calcule sus ángulos base.
 */
@Mixin(BipedEntityModel.class)
public abstract class PlayerPoseModelMixin<T extends BipedEntityRenderState> {

    @Inject(
            method = "setAngles(Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;)V",
            at = @At("TAIL")
    )
    private void pruebaNo1$applyPlayerPoses(T state, CallbackInfo ci) {
        if (state instanceof PlayerEntityRenderState playerState) {
            PlayerPoseAnimator.applyPoses((BipedEntityModel<?>) (Object) this, playerState);
        }
    }
}
