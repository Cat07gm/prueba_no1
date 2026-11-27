package pruebano1.modid.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootTableProvider;
import net.minecraft.registry.RegistryWrapper;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;

import java.util.concurrent.CompletableFuture;

/**
 * Generador de Tablas de Botín (Loot Tables) para bloques.
 * Crea automáticamente los JSON en data/prueba_no1/loot_table/blocks/.
 */
public class ModLootTableProvider extends FabricBlockLootTableProvider {

    public ModLootTableProvider(FabricDataOutput dataOutput, CompletableFuture<RegistryWrapper.WrapperLookup> registryLookup) {
        super(dataOutput, registryLookup);
    }

    @Override
    public void generate() {
        addDrop(ModBlocks.SCARLET_ORE, oreDrops(ModBlocks.SCARLET_ORE, ModItem.RAW_SCARLET));
        addDrop(ModBlocks.DEEPSLATE_SCARLET_ORE, oreDrops(ModBlocks.DEEPSLATE_SCARLET_ORE, ModItem.RAW_SCARLET));
        addDrop(ModBlocks.SCARLET_BLOCK);
        addDrop(ModBlocks.REFINED_SCARLET_BLOCK);
        addDrop(ModBlocks.ANTI_GLITCH_BLOCK);
        addDrop(ModBlocks.ANTI_ERROR_CORE);
        addDrop(ModBlocks.ANTI_CORRUPTED_VOID);

        // NOTA: Si en el futuro creas un mineral en bruto (ej. RAW_SCARLET) que funcione con Fortuna y Toque Sedoso,
        // simplemente usarías:
        // addDrop(ModBlocks.SCARLET_ORE, oreDrops(ModBlocks.SCARLET_ORE, ModItem.RAW_SCARLET));
    }
}
