package pruebano1.modid.mixin;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potions;
import net.minecraft.recipe.ShapedRecipe;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.text.Text;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.ModItem;
import pruebano1.modid.item.TerryBackpackItem;

@Mixin(ShapedRecipe.class)
public abstract class ShapedRecipeBackpackUpgradeMixin {

    @Shadow
    @Final
    ItemStack result;

    @Inject(
            method = "matches(Lnet/minecraft/recipe/input/CraftingRecipeInput;Lnet/minecraft/world/World;)Z",
            at = @At("RETURN"),
            cancellable = true
    )
    private void enforceCorazonDePiedraHealingPotion(
            CraftingRecipeInput input,
            World world,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!cir.getReturnValue() || this.result == null || !this.result.isOf(ModItem.CORAZON_DE_PIEDRA)) {
            return;
        }
        ItemStack center = input.getStackInSlot(1, 1);
        PotionContentsComponent contents = center.get(DataComponentTypes.POTION_CONTENTS);
        if (contents == null) {
            cir.setReturnValue(false);
            return;
        }
        boolean isInstantHealing = contents.matches(Potions.HEALING) || contents.matches(Potions.STRONG_HEALING);
        if (!isInstantHealing) {
            for (StatusEffectInstance effect : contents.getEffects()) {
                if (effect.getEffectType().equals(StatusEffects.INSTANT_HEALTH)) {
                    isInstantHealing = true;
                    break;
                }
            }
        }
        if (!isInstantHealing) {
            cir.setReturnValue(false);
        }
    }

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
