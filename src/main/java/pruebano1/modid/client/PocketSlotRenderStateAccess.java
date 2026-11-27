package pruebano1.modid.client;

import net.minecraft.item.ItemStack;

/**
 * Extiende {@link net.minecraft.client.render.entity.state.PlayerEntityRenderState}
 * con el ítem almacenado en el Slot de Bolsillo para renderizarlo en la pierna izquierda.
 */
public interface PocketSlotRenderStateAccess {

    ItemStack pruebaNo1$getPocketRenderStack();

    void pruebaNo1$setPocketRenderStack(ItemStack stack);
}
