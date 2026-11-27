package pruebano1.modid.mixin;

import net.minecraft.item.CrossbowItem;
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
 * Permite que las ballestas también carguen y disparen los proyectiles arrojables de La Cisterna y la Tarjeta del Bienestar.
 */
@Mixin(CrossbowItem.class)
public abstract class CrossbowCisternaAmmoMixin {

    @Unique
    private static final Predicate<ItemStack> PRUEBA_NO1$CUSTOM_AMMO =
            stack -> CisternaProjectileAmmoItem.isBowAmmo(stack) || BienestarCardItem.isBowAmmo(stack);

    @Unique
    private static volatile Predicate<ItemStack> PRUEBA_NO1$CACHED_PROJ_BASE;

    @Unique
    private static volatile Predicate<ItemStack> PRUEBA_NO1$CACHED_PROJ_COMBINED;

    @Unique
    private static volatile Predicate<ItemStack> PRUEBA_NO1$CACHED_HELD_BASE;

    @Unique
    private static volatile Predicate<ItemStack> PRUEBA_NO1$CACHED_HELD_COMBINED;

    @Inject(method = "getProjectiles", at = @At("RETURN"), cancellable = true)
    private void allowCisternaCrossbowAmmo(CallbackInfoReturnable<Predicate<ItemStack>> cir) {
        Predicate<ItemStack> base = cir.getReturnValue();
        Predicate<ItemStack> combined = PRUEBA_NO1$CACHED_PROJ_COMBINED;
        if (base != PRUEBA_NO1$CACHED_PROJ_BASE || combined == null) {
            combined = base.or(PRUEBA_NO1$CUSTOM_AMMO);
            PRUEBA_NO1$CACHED_PROJ_BASE = base;
            PRUEBA_NO1$CACHED_PROJ_COMBINED = combined;
        }
        cir.setReturnValue(combined);
    }

    @Inject(method = "getHeldProjectiles", at = @At("RETURN"), cancellable = true)
    private void allowCisternaCrossbowHeldAmmo(CallbackInfoReturnable<Predicate<ItemStack>> cir) {
        Predicate<ItemStack> base = cir.getReturnValue();
        Predicate<ItemStack> combined = PRUEBA_NO1$CACHED_HELD_COMBINED;
        if (base != PRUEBA_NO1$CACHED_HELD_BASE || combined == null) {
            combined = base.or(PRUEBA_NO1$CUSTOM_AMMO);
            PRUEBA_NO1$CACHED_HELD_BASE = base;
            PRUEBA_NO1$CACHED_HELD_COMBINED = combined;
        }
        cir.setReturnValue(combined);
    }
}
