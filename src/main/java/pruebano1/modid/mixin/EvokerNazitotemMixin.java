package pruebano1.modid.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.EvokerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pruebano1.modid.ModItem;

/**
 * Garantiza que cualquier Mazi Inmortal (Evoker) suelte Nazitotem en lugar de Tótem de la inmortalidad.
 */
@Mixin(Entity.class)
public abstract class EvokerNazitotemMixin {

    @ModifyVariable(
            method = "dropStack(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/item/ItemStack;F)Lnet/minecraft/entity/ItemEntity;",
            at = @At("HEAD"),
            argsOnly = true
    )
    private ItemStack pruebaNo1$replaceEvokerTotemDrop(ItemStack stack) {
        if (((Object) this) instanceof EvokerEntity && stack != null && stack.isOf(Items.TOTEM_OF_UNDYING)) {
            return new ItemStack(ModItem.NAZITOTEM, stack.getCount());
        }
        return stack;
    }
}
