package pruebano1.modid.inventory;

import net.minecraft.item.ItemStack;

/** Módulo principal e implementación del sistema. */
public interface PlayerPocketSlotAccess {

    PocketSlotInventory pruebaNo1$getPocketInventory();

    ItemStack pruebaNo1$getPocketStack();

    void pruebaNo1$setPocketStack(ItemStack stack);
}
