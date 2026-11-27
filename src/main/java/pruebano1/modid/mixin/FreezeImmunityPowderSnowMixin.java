package pruebano1.modid.mixin;

import net.minecraft.block.PowderSnowBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.item.FreezeImmunityHelper;

/**
 * Permite caminar sobre la nieve polvo sin hundirse al vestir las 4 piezas de Escarlata Jotwils o Astralita Crómica.
 */
@Mixin(PowderSnowBlock.class)
public abstract class FreezeImmunityPowderSnowMixin {

    @Inject(method = "canWalkOnPowderSnow", at = @At("HEAD"), cancellable = true)
    private static void allowWalkingOnPowderSnowWithJotwils(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof LivingEntity living
                && FreezeImmunityHelper.hasFreezeImmuneSet(living)) {
            cir.setReturnValue(true);
        }
    }
}
