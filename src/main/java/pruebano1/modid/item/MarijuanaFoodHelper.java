package pruebano1.modid.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import pruebano1.modid.ModItem;

/** Gestión de estado y lógica del sistema. */
public final class MarijuanaFoodHelper {

    public static final String NBT_KEY = "prueba_no1_marijuana_infused";

    private MarijuanaFoodHelper() {
    }

    public static boolean isMarijuanaInfused(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        NbtComponent custom = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (custom == null) {
            return false;
        }
        NbtCompound nbt = custom.copyNbt();
        return nbt.getBoolean(NBT_KEY);
    }

    public static boolean canInfuseFood(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (stack.isOf(ModItem.MARIJUANA) || isMarijuanaInfused(stack)) {
            return false;
        }
        return stack.contains(DataComponentTypes.FOOD);
    }

    public static ItemStack createInfusedCopy(ItemStack foodStack) {
        if (foodStack == null || foodStack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack out = foodStack.copyWithCount(1);
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, out, nbt -> nbt.putBoolean(NBT_KEY, true));
        return out;
    }
}
