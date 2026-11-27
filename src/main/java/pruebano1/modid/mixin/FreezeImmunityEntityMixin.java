package pruebano1.modid.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.item.FreezeImmunityHelper;

/**
 * Impide que cualquier entidad con el set completo de Escarlata Jotwils o Astralita Crómica acumule ticks de congelamiento.
 */
@Mixin(Entity.class)
public abstract class FreezeImmunityEntityMixin {

    @Inject(method = "setFrozenTicks", at = @At("HEAD"), cancellable = true)
    private void preventFreezeWithFullJotwils(int frozenTicks, CallbackInfo ci) {
        if (frozenTicks > 0
                && (Object) this instanceof LivingEntity living
                && FreezeImmunityHelper.hasFreezeImmuneSet(living)) {
            Entity self = (Entity) (Object) this;
            if (self.getFrozenTicks() > 0) {
                self.setFrozenTicks(0);
            }
            ci.cancel();
        }
    }
}
