package pruebano1.modid.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.item.BowItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Mixin cliente para renderizado en primera persona de arcos personalizados. */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererBowMixin {

    @WrapOperation(
            method = {"getHandRenderType", "getUsingItemHandRenderType"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;isOf(Lnet/minecraft/item/Item;)Z")
    )
    private static boolean prueba_no1$treatCustomBowsAsVanillaBow(
            ItemStack instance,
            Item item,
            Operation<Boolean> original
    ) {
        if (original.call(instance, item)) {
            return true;
        }
        return item == Items.BOW && instance.getItem() instanceof BowItem;
    }
}
