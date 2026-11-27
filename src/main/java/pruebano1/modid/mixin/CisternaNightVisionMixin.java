package pruebano1.modid.mixin;

import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.client.CisternaClientState;

/**
 * Anula el efecto visual de Visión Nocturna (sin importar su origen: armadura, poción o faro)
 * mientras el jugador está bajo el apagón de la Fase 2 de Debani en La Cisterna.
 */
@Mixin(GameRenderer.class)
public abstract class CisternaNightVisionMixin {

    @Inject(method = "getNightVisionStrength", at = @At("HEAD"), cancellable = true)
    private static void suppressNightVisionInDebaniPhase2(
            LivingEntity entity,
            float tickDelta,
            CallbackInfoReturnable<Float> cir
    ) {
        if (CisternaClientState.isPhase2BlackoutAffecting(entity)) {
            cir.setReturnValue(0.0F);
        }
    }
}
