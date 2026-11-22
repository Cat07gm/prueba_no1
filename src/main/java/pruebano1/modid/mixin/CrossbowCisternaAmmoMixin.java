package pruebano1.modid.mixin;

import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.item.BienestarCardItem;
import pruebano1.modid.item.CisternaProjectileAmmoItem;

import java.util.function.Predicate;

/**
 * Permite que las ballestas también carguen y disparen los proyectiles arrojables de La Cisterna y la Tarjeta del Bienestar.
 */
@Mixin(CrossbowItem.class)
public abstract class CrossbowCisternaAmmoMixin {

    @Inject(method = "getProjectiles", at = @At("RETURN"), cancellable = true)
    private void allowCisternaCrossbowAmmo(CallbackInfoReturnable<Predicate<ItemStack>> cir) {
        cir.setReturnValue(cir.getReturnValue()
                .or(CisternaProjectileAmmoItem::isBowAmmo)
                .or(BienestarCardItem::isBowAmmo));
    }

    @Inject(method = "getHeldProjectiles", at = @At("RETURN"), cancellable = true)
    private void allowCisternaCrossbowHeldAmmo(CallbackInfoReturnable<Predicate<ItemStack>> cir) {
        cir.setReturnValue(cir.getReturnValue()
                .or(CisternaProjectileAmmoItem::isBowAmmo)
                .or(BienestarCardItem::isBowAmmo));
    }
}
