package pruebano1.modid.mixin;

import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.item.MarijuanaFoodHelper;

/** Mixin de integración con el motor base. */
@Mixin(ItemStack.class)
public abstract class ItemStackInfusedFoodMixin {

    @Inject(method = "hasGlint", at = @At("RETURN"), cancellable = true)
    private void pruebaNo1$infusedFoodGlint(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && MarijuanaFoodHelper.isMarijuanaInfused((ItemStack) (Object) this)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getName", at = @At("RETURN"), cancellable = true)
    private void pruebaNo1$infusedFoodName(CallbackInfoReturnable<Text> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (MarijuanaFoodHelper.isMarijuanaInfused(self)) {
            Text base = cir.getReturnValue();
            cir.setReturnValue(
                    base.copy().append(
                            Text.translatable("tooltip.prueba_no1.marijuana_infused_suffix").formatted(Formatting.GREEN)
                    )
            );
        }
    }
}
