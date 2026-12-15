package pruebano1.modid.mixin;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.item.DungeonBowItem;

/** Mixin cliente para aplicar zoom de FOV acorde al tensado de cada arco de dungeon. */
@Mixin(AbstractClientPlayerEntity.class)
public abstract class AbstractClientPlayerBowFovMixin {

    @Inject(method = "getFovMultiplier", at = @At("RETURN"), cancellable = true)
    private void prueba_no1$applyDungeonBowZoom(
            boolean firstPerson,
            float fovEffectScale,
            CallbackInfoReturnable<Float> cir
    ) {
        AbstractClientPlayerEntity self = (AbstractClientPlayerEntity) (Object) this;
        if (self.isUsingItem() && self.getActiveItem().getItem() instanceof DungeonBowItem bow) {
            if (fovEffectScale > 0.0F) {
                float progress = Math.min((float) self.getItemUseTime() / (float) bow.getFullDrawTicks(), 1.0F);
                float zoomScale = 1.0F - MathHelper.square(progress) * bow.getFovZoomFactor();
                float raw = 1.0F + (cir.getReturnValueF() - 1.0F) / fovEffectScale;
                raw *= zoomScale;
                cir.setReturnValue(MathHelper.lerp(fovEffectScale, 1.0F, raw));
            }
        } else if (firstPerson && self.isUsingItem() && self.getActiveItem().isOf(pruebano1.modid.ModItem.LUPA)) {
            float effectiveScale = Math.max(0.35F, fovEffectScale);
            float t = MathHelper.clamp(self.getItemUseTime() / 10.0F, 0.0F, 1.0F);
            float inv = 1.0F - t;
            float ease = 1.0F - inv * inv * inv;
            float pulse = 0.008F * MathHelper.sin(self.getItemUseTime() * 0.45F);
            float zoomScale = 1.0F - ease * 0.28F - pulse;
            float raw = fovEffectScale > 0.001F
                    ? 1.0F + (cir.getReturnValueF() - 1.0F) / fovEffectScale
                    : cir.getReturnValueF();
            raw *= zoomScale;
            cir.setReturnValue(MathHelper.lerp(effectiveScale, 1.0F, raw));
        }
    }
}
