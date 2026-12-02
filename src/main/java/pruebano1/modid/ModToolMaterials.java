package pruebano1.modid;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ToolMaterial;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

public class ModToolMaterials {

    public static final TagKey<Item> SCARLET_REPAIR = TagKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_repair"));
    public static final TagKey<Item> JOTWILS_SCARLET_REPAIR = TagKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "jotwils_scarlet_repair"));
    public static final TagKey<Item> REFINED_SCARLET_REPAIR = TagKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "refined_scarlet_repair"));
    public static final TagKey<Item> SALARIO_IMPERIAL_REPAIR = TagKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "salario_imperial_repair"));
    public static final TagKey<Item> ANORITA_REPAIR = TagKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "anorita_repair"));
    public static final TagKey<Item> ASTRALITA_CROMICA_REPAIR = TagKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "astralita_cromica_repair"));

    // Etiquetas progresivas de nivel de pico por etapa
    public static final TagKey<Block> NEEDS_ABOVE_NETHERITE_TOOL = TagKey.of(RegistryKeys.BLOCK, Identifier.of(Prueba_no1.MOD_ID, "needs_above_netherite_tool"));
    public static final TagKey<Block> NEEDS_JOTWILS_SCARLET_TOOL = TagKey.of(RegistryKeys.BLOCK, Identifier.of(Prueba_no1.MOD_ID, "needs_jotwils_scarlet_tool"));
    public static final TagKey<Block> NEEDS_REFINED_SCARLET_TOOL = TagKey.of(RegistryKeys.BLOCK, Identifier.of(Prueba_no1.MOD_ID, "needs_refined_scarlet_tool"));
    public static final TagKey<Block> NEEDS_SALARIO_IMPERIAL_TOOL = TagKey.of(RegistryKeys.BLOCK, Identifier.of(Prueba_no1.MOD_ID, "needs_salario_imperial_tool"));
    public static final TagKey<Block> NEEDS_ANORITA_TOOL = TagKey.of(RegistryKeys.BLOCK, Identifier.of(Prueba_no1.MOD_ID, "needs_anorita_tool"));
    public static final TagKey<Block> NEEDS_ASTRALITA_CROMICA_TOOL = TagKey.of(RegistryKeys.BLOCK, Identifier.of(Prueba_no1.MOD_ID, "needs_astralita_cromica_tool"));

    public static final TagKey<Block> INCORRECT_FOR_SCARLET_TOOL = TagKey.of(RegistryKeys.BLOCK, Identifier.of(Prueba_no1.MOD_ID, "incorrect_for_scarlet_tool"));
    public static final TagKey<Block> INCORRECT_FOR_JOTWILS_SCARLET_TOOL = TagKey.of(RegistryKeys.BLOCK, Identifier.of(Prueba_no1.MOD_ID, "incorrect_for_jotwils_scarlet_tool"));
    public static final TagKey<Block> INCORRECT_FOR_REFINED_SCARLET_TOOL = TagKey.of(RegistryKeys.BLOCK, Identifier.of(Prueba_no1.MOD_ID, "incorrect_for_refined_scarlet_tool"));
    public static final TagKey<Block> INCORRECT_FOR_SALARIO_IMPERIAL_TOOL = TagKey.of(RegistryKeys.BLOCK, Identifier.of(Prueba_no1.MOD_ID, "incorrect_for_salario_imperial_tool"));
    public static final TagKey<Block> INCORRECT_FOR_ANORITA_TOOL = TagKey.of(RegistryKeys.BLOCK, Identifier.of(Prueba_no1.MOD_ID, "incorrect_for_anorita_tool"));
    public static final TagKey<Block> INCORRECT_FOR_ASTRALITA_CROMICA_TOOL = TagKey.of(RegistryKeys.BLOCK, Identifier.of(Prueba_no1.MOD_ID, "incorrect_for_astralita_cromica_tool"));

    public static final ToolMaterial SCARLET = new ToolMaterial(
            INCORRECT_FOR_SCARLET_TOOL,
            1561,
            8.0F,
            3.5F,
            22,
            SCARLET_REPAIR
    );

    public static final ToolMaterial JOTWILS_SCARLET = new ToolMaterial(
            INCORRECT_FOR_JOTWILS_SCARLET_TOOL,
            1561,
            8.0F,
            3.5F,
            22,
            JOTWILS_SCARLET_REPAIR
    );

    public static final ToolMaterial REFINED_SCARLET = new ToolMaterial(
            INCORRECT_FOR_REFINED_SCARLET_TOOL,
            2560,
            10.5F,
            5.0F,
            24,
            REFINED_SCARLET_REPAIR
    );

    public static final ToolMaterial SALARIO_IMPERIAL = new ToolMaterial(
            INCORRECT_FOR_SALARIO_IMPERIAL_TOOL,
            3100,
            12.0F,
            6.5F,
            25,
            SALARIO_IMPERIAL_REPAIR
    );

    public static final ToolMaterial ANORITA = new ToolMaterial(
            INCORRECT_FOR_ANORITA_TOOL,
            3800,
            14.0F,
            8.0F,
            26,
            ANORITA_REPAIR
    );

    public static final ToolMaterial ASTRALITA_CROMICA = new ToolMaterial(
            INCORRECT_FOR_ASTRALITA_CROMICA_TOOL,
            4800,
            16.5F,
            10.0F,
            28,
            ASTRALITA_CROMICA_REPAIR
    );
}
