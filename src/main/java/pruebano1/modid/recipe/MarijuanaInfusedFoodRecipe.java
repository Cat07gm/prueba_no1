package pruebano1.modid.recipe;

import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;
import pruebano1.modid.item.MarijuanaFoodHelper;

/** Definición de receta personalizada. */
public class MarijuanaInfusedFoodRecipe extends SpecialCraftingRecipe {

    public static final RecipeSerializer<MarijuanaInfusedFoodRecipe> SERIALIZER =
            new SpecialRecipeSerializer<>(MarijuanaInfusedFoodRecipe::new);

    public MarijuanaInfusedFoodRecipe(CraftingRecipeCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingRecipeInput input, World world) {
        if (input.getWidth() != 3 || input.getHeight() != 3) {
            return false;
        }
        if (!input.getStackInSlot(0, 0).isEmpty()
                || !input.getStackInSlot(2, 0).isEmpty()
                || !input.getStackInSlot(0, 2).isEmpty()
                || !input.getStackInSlot(2, 2).isEmpty()) {
            return false;
        }
        if (!input.getStackInSlot(1, 0).isOf(ModItem.MARIJUANA)
                || !input.getStackInSlot(0, 1).isOf(ModItem.MARIJUANA)
                || !input.getStackInSlot(2, 1).isOf(ModItem.MARIJUANA)
                || !input.getStackInSlot(1, 2).isOf(ModItem.MARIJUANA)) {
            return false;
        }
        return MarijuanaFoodHelper.canInfuseFood(input.getStackInSlot(1, 1));
    }

    @Override
    public ItemStack craft(CraftingRecipeInput input, RegistryWrapper.WrapperLookup registries) {
        if (input.getWidth() != 3 || input.getHeight() != 3) {
            return ItemStack.EMPTY;
        }
        ItemStack center = input.getStackInSlot(1, 1);
        return MarijuanaFoodHelper.canInfuseFood(center)
                ? MarijuanaFoodHelper.createInfusedCopy(center)
                : ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<MarijuanaInfusedFoodRecipe> getSerializer() {
        return SERIALIZER;
    }
}
