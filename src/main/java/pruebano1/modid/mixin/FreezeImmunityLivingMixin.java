package pruebano1.modid.mixin;

import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.item.JotwilsScarletArmorItem;

/**
 * Otorga inmunidad total a la congelación vanilla (nieve polvo, etc.) al vestir las 4 piezas de Escarlata Jotwils.
 */
@Mixin(LivingEntity.class)
public abstract class FreezeImmunityLivingMixin {

    @Inject(method = "canFreeze", at = @At("HEAD"), cancellable = true)
    private void disableFreezingWithFullJotwils(CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (JotwilsScarletArmorItem.hasFullSet(self)) {
            cir.setReturnValue(false);
        }
    }
}
