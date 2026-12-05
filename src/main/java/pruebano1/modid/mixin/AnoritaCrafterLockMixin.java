package pruebano1.modid.mixin;

import net.minecraft.block.CrafterBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.world.AnoritaCraftLockHelper;

import java.util.Optional;

/** Evita fabricar lingotes o equipo de Anorita automáticamente con el Fabricador antes del Paso 29. */
@Mixin(CrafterBlock.class)
public abstract class AnoritaCrafterLockMixin {

    @Inject(
            method = "getCraftingRecipe",
            at = @At("RETURN"),
            cancellable = true
    )
    private static void pruebano1$blockLockedAnoritaAutoCrafter(
            ServerWorld world,
            CraftingRecipeInput input,
            CallbackInfoReturnable<Optional<RecipeEntry<CraftingRecipe>>> cir
    ) {
        if (cir.getReturnValue().isPresent() && !AnoritaCraftLockHelper.isAnoritaForgingUnlocked(world.getServer())) {
            ItemStack preview = cir.getReturnValue().get().value().craft(input, world.getRegistryManager());
            if (AnoritaCraftLockHelper.isLockedAnoritaResult(preview)) {
                cir.setReturnValue(Optional.empty());
            }
        }
    }
}
