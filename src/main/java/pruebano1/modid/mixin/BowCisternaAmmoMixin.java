package pruebano1.modid.mixin;

import net.minecraft.item.BowItem;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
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

    @Unique
    private static final Predicate<ItemStack> PRUEBA_NO1$CUSTOM_AMMO =
            stack -> CisternaProjectileAmmoItem.isBowAmmo(stack) || BienestarCardItem.isBowAmmo(stack);

    @Unique
    private static volatile Predicate<ItemStack> PRUEBA_NO1$CACHED_BASE;

    @Unique
    private static volatile Predicate<ItemStack> PRUEBA_NO1$CACHED_COMBINED;

    @Inject(method = "getProjectiles", at = @At("RETURN"), cancellable = true)
    private void allowCisternaBowAmmo(CallbackInfoReturnable<Predicate<ItemStack>> cir) {
        Predicate<ItemStack> base = cir.getReturnValue();
        Predicate<ItemStack> combined = PRUEBA_NO1$CACHED_COMBINED;
        if (base != PRUEBA_NO1$CACHED_BASE || combined == null) {
            combined = base.or(PRUEBA_NO1$CUSTOM_AMMO);
            PRUEBA_NO1$CACHED_BASE = base;
            PRUEBA_NO1$CACHED_COMBINED = combined;
        }
        cir.setReturnValue(combined);
    }
}
