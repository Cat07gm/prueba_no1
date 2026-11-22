package pruebano1.modid;

import net.minecraft.item.Item;
import net.minecraft.item.ToolMaterial;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

public class ModToolMaterials {

    public static final TagKey<Item> SCARLET_REPAIR = TagKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_repair"));
    public static final TagKey<Item> JOTWILS_SCARLET_REPAIR = TagKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "jotwils_scarlet_repair"));
    public static final TagKey<Item> REFINED_SCARLET_REPAIR = TagKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "refined_scarlet_repair"));

    //definir el material scarlet
    public static final ToolMaterial SCARLET = new ToolMaterial(
            BlockTags.INCORRECT_FOR_DIAMOND_TOOL, // tier del diamante
            1561, // durabilidad
            8.0F, // velocidad de minería
            3.5F, // daño base
            22,   // nivel de encantado
            SCARLET_REPAIR
    );

    // Escarlata Jotwils (temática de Calor): misma durabilidad/estadísticas base que Escarlata normal
    public static final ToolMaterial JOTWILS_SCARLET = new ToolMaterial(
            BlockTags.INCORRECT_FOR_DIAMOND_TOOL,
            1561,
            8.0F,
            3.5F,
            22,
            JOTWILS_SCARLET_REPAIR
    );

    // Escarlata Refinada: superior a Escarlata y Netherita
    public static final ToolMaterial REFINED_SCARLET = new ToolMaterial(
            BlockTags.INCORRECT_FOR_NETHERITE_TOOL, // tier de netherita
            2560,  // durabilidad (superior a 2031 de Netherita)
            10.5F, // velocidad de minería (superior a 9.0F de Netherita)
            5.0F,  // daño base (+1.0 sobre Netherita, +1.5 sobre Escarlata)
            24,    // encantabilidad superior
            REFINED_SCARLET_REPAIR
    );
}