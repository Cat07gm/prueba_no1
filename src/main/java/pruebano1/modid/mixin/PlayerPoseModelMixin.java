package pruebano1.modid.mixin;

import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.client.ElectrifiedRenderStateAccess;
import pruebano1.modid.client.PlayerPoseAnimator;

@Mixin(BipedEntityModel.class)
public abstract class PlayerPoseModelMixin<T extends BipedEntityRenderState> {

    @Inject(
            method = "setAngles(Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;)V",
            at = @At("TAIL")
    )
    private void pruebaNo1$applyPlayerPoses(T state, CallbackInfo ci) {
        if (state instanceof PlayerEntityRenderState playerState) {
            BipedEntityModel<?> model = (BipedEntityModel<?>) (Object) this;
            PlayerPoseAnimator.applyPoses(model, playerState);
            if (playerState instanceof ElectrifiedRenderStateAccess acc && acc.pruebaNo1$isElectrified()) {
                float strength = acc.pruebaNo1$getElectrifiedStrength();
                float t = acc.pruebaNo1$getElectrifiedAnimTime();
                float spasm = MathHelper.sin(t * 2.6F) * 0.045F * strength;
                float spasmAlt = MathHelper.cos(t * 3.1F) * 0.045F * strength;
                model.head.yaw += spasm;
                model.head.roll += spasmAlt * 0.8F;
                model.rightArm.roll += spasmAlt;
                model.rightArm.pitch += spasm * 0.6F;
                model.leftArm.roll -= spasmAlt;
                model.leftArm.pitch -= spasm * 0.6F;
            }
        }
    }
}
