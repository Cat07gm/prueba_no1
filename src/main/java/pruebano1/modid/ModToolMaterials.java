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
    public static final TagKey<Item> SALARIO_IMPERIAL_REPAIR = TagKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "salario_imperial_repair"));
    public static final TagKey<Item> ANORITA_REPAIR = TagKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "anorita_repair"));
    public static final TagKey<Item> ASTRALITA_CROMICA_REPAIR = TagKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "astralita_cromica_repair"));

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

    // Salario Imperial (Etapa IV): supera ampliamente a Escarlata Refinada
    public static final ToolMaterial SALARIO_IMPERIAL = new ToolMaterial(
            BlockTags.INCORRECT_FOR_NETHERITE_TOOL,
            3100,
            12.0F,
            6.5F,
            25,
            SALARIO_IMPERIAL_REPAIR
    );

    // Anorita (Etapa V): cristales sónicos profundos
    public static final ToolMaterial ANORITA = new ToolMaterial(
            BlockTags.INCORRECT_FOR_NETHERITE_TOOL,
            3800,
            14.0F,
            8.0F,
            26,
            ANORITA_REPAIR
    );

    // Astralita Crómica (Etapa VI): tier definitivo previo a Anti-Lon Terry
    public static final ToolMaterial ASTRALITA_CROMICA = new ToolMaterial(
            BlockTags.INCORRECT_FOR_NETHERITE_TOOL,
            4800,
            16.5F,
            10.0F,
            28,
            ASTRALITA_CROMICA_REPAIR
    );
}