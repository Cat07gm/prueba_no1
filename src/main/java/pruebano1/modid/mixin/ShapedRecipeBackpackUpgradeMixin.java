package pruebano1.modid.mixin;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.ShapedRecipe;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.item.TerryBackpackItem;

/**
 * Conserva el contenido almacenado (CONTAINER) y el nombre personalizado cuando
 * una Mochila Terry se mejora a una variante superior en la mesa de crafteo.
 */
@Mixin(ShapedRecipe.class)
public abstract class ShapedRecipeBackpackUpgradeMixin {

    @Inject(
            method = "craft(Lnet/minecraft/recipe/input/CraftingRecipeInput;Lnet/minecraft/registry/RegistryWrapper$WrapperLookup;)Lnet/minecraft/item/ItemStack;",
            at = @At("RETURN")
    )
    private void preserveTerryBackpackContents(
            CraftingRecipeInput input,
            RegistryWrapper.WrapperLookup registries,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        ItemStack result = cir.getReturnValue();
        if (result == null || result.isEmpty() || !(result.getItem() instanceof TerryBackpackItem)) {
            return;
        }
        for (ItemStack ingredientStack : input.getStacks()) {
            if (!ingredientStack.isEmpty() && ingredientStack.getItem() instanceof TerryBackpackItem) {
                ContainerComponent container = ingredientStack.get(DataComponentTypes.CONTAINER);
                if (container != null) {
                    result.set(DataComponentTypes.CONTAINER, container);
                }
                Text customName = ingredientStack.get(DataComponentTypes.CUSTOM_NAME);
                if (customName != null) {
                    result.set(DataComponentTypes.CUSTOM_NAME, customName);
                }
                break;
            }
        }
    }
}
