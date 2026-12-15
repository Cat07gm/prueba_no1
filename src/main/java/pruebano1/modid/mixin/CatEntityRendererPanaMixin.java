package pruebano1.modid.mixin;

import net.minecraft.client.render.entity.CatEntityRenderer;
import net.minecraft.client.render.entity.state.CatEntityRenderState;
import net.minecraft.entity.passive.CatEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.client.CatRenderStatePanaAccess;
import pruebano1.modid.entity.CatPanaAccess;

@Mixin(CatEntityRenderer.class)
public abstract class CatEntityRendererPanaMixin {

    @Inject(
            method = "updateRenderState(Lnet/minecraft/entity/passive/CatEntity;Lnet/minecraft/client/render/entity/state/CatEntityRenderState;F)V",
            at = @At("TAIL")
    )
    private void pruebaNo1$captureCatPanaRenderState(
            CatEntity entity,
            CatEntityRenderState state,
            float tickDelta,
            CallbackInfo ci
    ) {
        if (entity instanceof CatPanaAccess pana && state instanceof CatRenderStatePanaAccess access) {
            access.pruebaNo1$setPanaMode(pana.pruebaNo1$getPanaMode());
            access.pruebaNo1$setPanaAge(entity.age + tickDelta);
        }
    }
}
