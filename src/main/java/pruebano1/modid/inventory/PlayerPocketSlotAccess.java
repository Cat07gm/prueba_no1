package pruebano1.modid.inventory;

import net.minecraft.item.ItemStack;

/**
 * Acceso interno en {@link net.minecraft.entity.player.PlayerEntity} para leer,
 * modificar y persistir la ranura adicional de bolsillo (encima del escudo).
 */
public interface PlayerPocketSlotAccess {

    PocketSlotInventory pruebaNo1$getPocketInventory();

    ItemStack pruebaNo1$getPocketStack();

    void pruebaNo1$setPocketStack(ItemStack stack);
}
