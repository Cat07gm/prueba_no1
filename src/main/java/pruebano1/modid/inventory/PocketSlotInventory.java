package pruebano1.modid.inventory;

import net.minecraft.inventory.SimpleInventory;

/**
 * Inventario dedicado de 1 ranura para el "Slot de Bolsillo" del jugador.
 * Permite identificar de forma inequívoca la ranura en contenedores e inventario creativo.
 */
public class PocketSlotInventory extends SimpleInventory {

    public PocketSlotInventory() {
        super(1);
    }
}
