package pruebano1.modid.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.ItemTags;
import pruebano1.modid.ModItem;
import pruebano1.modid.ModToolMaterials;

import java.util.concurrent.CompletableFuture;

/**
 * Generador de Tags de Ítems (reparación en yunque, encantamientos de herramientas y armaduras).
 * Crea los archivos JSON en data/minecraft/tags/item/ y data/prueba_no1/tags/item/.
 */
public class ModItemTagProvider extends FabricTagProvider.ItemTagProvider {

    public ModItemTagProvider(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> completableFuture) {
        super(output, completableFuture);
    }

    @Override
    protected void configure(RegistryWrapper.WrapperLookup wrapperLookup) {
        // Tag personalizado para reparar herramientas y armaduras Scarlet, Jotwils y Escarlata Refinada en el yunque
        getOrCreateTagBuilder(ModToolMaterials.SCARLET_REPAIR)
                .add(ModItem.SCARLET_INGOT);
        getOrCreateTagBuilder(ModToolMaterials.JOTWILS_SCARLET_REPAIR)
                .add(ModItem.HEAT_DIAMOND)
                .add(ModItem.SCARLET_INGOT);
        getOrCreateTagBuilder(ModToolMaterials.REFINED_SCARLET_REPAIR)
                .add(ModItem.REFINED_SCARLET_INGOT);
        getOrCreateTagBuilder(ModToolMaterials.SALARIO_IMPERIAL_REPAIR)
                .add(ModItem.SALARIO_IMPERIAL_INGOT);
        getOrCreateTagBuilder(ModToolMaterials.ANORITA_REPAIR)
                .add(ModItem.ANORITA_INGOT);
        getOrCreateTagBuilder(ModToolMaterials.ASTRALITA_CROMICA_REPAIR)
                .add(ModItem.ASTRALITA_CROMICA_INGOT);

        // Tags de herramientas (necesarios en 1.21+ para que reciban sus encantamientos correspondientes)
        getOrCreateTagBuilder(ItemTags.SWORDS)
                .add(ModItem.SCARLET_SWORD)
                .add(ModItem.JOTWILS_SCARLET_SWORD)
                .add(ModItem.REFINED_SCARLET_SWORD)
                .add(ModItem.SALARIO_IMPERIAL_SWORD)
                .add(ModItem.ANORITA_SWORD)
                .add(ModItem.ASTRALITA_CROMICA_SWORD);
        getOrCreateTagBuilder(ItemTags.PICKAXES)
                .add(ModItem.SCARLET_PICKAXE)
                .add(ModItem.JOTWILS_SCARLET_PICKAXE)
                .add(ModItem.REFINED_SCARLET_PICKAXE)
                .add(ModItem.SALARIO_IMPERIAL_PICKAXE)
                .add(ModItem.ANORITA_PICKAXE)
                .add(ModItem.ASTRALITA_CROMICA_PICKAXE);
        getOrCreateTagBuilder(ItemTags.AXES)
                .add(ModItem.SCARLET_AXE)
                .add(ModItem.JOTWILS_SCARLET_AXE)
                .add(ModItem.REFINED_SCARLET_AXE)
                .add(ModItem.SALARIO_IMPERIAL_AXE)
                .add(ModItem.ANORITA_AXE)
                .add(ModItem.ASTRALITA_CROMICA_AXE);
        getOrCreateTagBuilder(ItemTags.SHOVELS)
                .add(ModItem.SCARLET_SHOVEL)
                .add(ModItem.JOTWILS_SCARLET_SHOVEL)
                .add(ModItem.REFINED_SCARLET_SHOVEL)
                .add(ModItem.SALARIO_IMPERIAL_SHOVEL)
                .add(ModItem.ANORITA_SHOVEL)
                .add(ModItem.ASTRALITA_CROMICA_SHOVEL);
        getOrCreateTagBuilder(ItemTags.HOES)
                .add(ModItem.SCARLET_HOE)
                .add(ModItem.JOTWILS_SCARLET_HOE)
                .add(ModItem.REFINED_SCARLET_HOE)
                .add(ModItem.SALARIO_IMPERIAL_HOE)
                .add(ModItem.ANORITA_HOE)
                .add(ModItem.ASTRALITA_CROMICA_HOE);

        // Tags de armaduras (necesarios para encantamientos como Protección, Caída de Pluma, etc.)
        getOrCreateTagBuilder(ItemTags.HEAD_ARMOR)
                .add(ModItem.SCARLET_HELMET)
                .add(ModItem.JOTWILS_SCARLET_HELMET)
                .add(ModItem.REFINED_SCARLET_HELMET)
                .add(ModItem.SALARIO_IMPERIAL_HELMET)
                .add(ModItem.ANORITA_HELMET)
                .add(ModItem.ASTRALITA_CROMICA_HELMET);
        getOrCreateTagBuilder(ItemTags.CHEST_ARMOR)
                .add(ModItem.SCARLET_CHESTPLATE)
                .add(ModItem.JOTWILS_SCARLET_CHESTPLATE)
                .add(ModItem.REFINED_SCARLET_CHESTPLATE)
                .add(ModItem.SALARIO_IMPERIAL_CHESTPLATE)
                .add(ModItem.ANORITA_CHESTPLATE)
                .add(ModItem.ASTRALITA_CROMICA_CHESTPLATE)
                .add(ModItem.SCARTY);
        getOrCreateTagBuilder(ItemTags.LEG_ARMOR)
                .add(ModItem.SCARLET_LEGGINGS)
                .add(ModItem.JOTWILS_SCARLET_LEGGINGS)
                .add(ModItem.REFINED_SCARLET_LEGGINGS)
                .add(ModItem.SALARIO_IMPERIAL_LEGGINGS)
                .add(ModItem.ANORITA_LEGGINGS)
                .add(ModItem.ASTRALITA_CROMICA_LEGGINGS);
        getOrCreateTagBuilder(ItemTags.FOOT_ARMOR)
                .add(ModItem.SCARLET_BOOTS)
                .add(ModItem.JOTWILS_SCARLET_BOOTS)
                .add(ModItem.REFINED_SCARLET_BOOTS)
                .add(ModItem.SALARIO_IMPERIAL_BOOTS)
                .add(ModItem.ANORITA_BOOTS)
                .add(ModItem.ASTRALITA_CROMICA_BOOTS);
        getOrCreateTagBuilder(ItemTags.DURABILITY_ENCHANTABLE).add(ModItem.SCARTY);
        getOrCreateTagBuilder(ItemTags.EQUIPPABLE_ENCHANTABLE).add(ModItem.SCARTY);
    }
}
