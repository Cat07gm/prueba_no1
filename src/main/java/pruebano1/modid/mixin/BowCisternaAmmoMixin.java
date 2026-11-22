package pruebano1.modid.mixin;

import net.minecraft.item.BowItem;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.item.BienestarCardItem;
import pruebano1.modid.item.CisternaProjectileAmmoItem;

import java.util.function.Predicate;

/**
 * Hace que los arcos reconozcan los proyectiles arrojables de La Cisterna y la Tarjeta del Bienestar como munición válida.
 */
@Mixin(BowItem.class)
public abstract class BowCisternaAmmoMixin {

    @Inject(method = "getProjectiles", at = @At("RETURN"), cancellable = true)
    private void allowCisternaBowAmmo(CallbackInfoReturnable<Predicate<ItemStack>> cir) {
        cir.setReturnValue(cir.getReturnValue()
                .or(CisternaProjectileAmmoItem::isBowAmmo)
                .or(BienestarCardItem::isBowAmmo));
    }
}
