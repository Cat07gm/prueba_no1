package pruebano1.modid.datagen;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.client.data.BlockStateModelGenerator;
import net.minecraft.client.data.ItemModelGenerator;
import net.minecraft.client.data.ItemModels;
import net.minecraft.client.data.Model;
import net.minecraft.client.data.Models;
import net.minecraft.client.data.TextureKey;
import net.minecraft.client.data.TextureMap;
import net.minecraft.item.Item;
import net.minecraft.util.Identifier;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;

import java.util.Optional;

/**
 * Generador de Modelos (Blockstates, Modelos de Bloques, Modelos de Ítems y Definiciones de Ítems 1.21.4).
 * Cada registro aquí reemplaza entre 2 y 3 archivos JSON manuales en assets/prueba_no1/.
 */
public class ModModelProvider extends FabricModelProvider {

    private static final Model HANDHELD_TWO_LAYERS = new Model(
            Optional.of(Identifier.ofVanilla("item/handheld")),
            Optional.empty(),
            TextureKey.LAYER0,
            TextureKey.LAYER1
    );

    public ModModelProvider(FabricDataOutput output) {
        super(output);
    }

    @Override
    public void generateBlockStateModels(BlockStateModelGenerator blockStateModelGenerator) {
        // Bloques de cubo simple (misma textura en las 6 caras):
        // Genera automáticamente: blockstates/<bloque>.json, models/block/<bloque>.json e items/<bloque>.json
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.SCARLET_ORE);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.DEEPSLATE_SCARLET_ORE);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.SCARLET_BLOCK);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.REFINED_SCARLET_BLOCK);

        // Bloques con blockstates/modelos personalizados cuyo ítem apunta a un modelo propio en resources
        // (evita que runDatagen genere items/<id>.json apuntando a block/<id> inexistente o incorrecto).
        blockStateModelGenerator.registerParentedItemModel(ModBlocks.DRAFTEA, Identifier.of(Prueba_no1.MOD_ID, "item/draftea"));
        blockStateModelGenerator.registerParentedItemModel(ModBlocks.CASINO_SOFA, Identifier.of(Prueba_no1.MOD_ID, "block/casino_sofa_single"));
        blockStateModelGenerator.registerParentedItemModel(ModBlocks.MESA_DRAFTEA_DIAZ, Identifier.of(Prueba_no1.MOD_ID, "item/mesa_draftea_diaz"));
        blockStateModelGenerator.registerParentedItemModel(ModBlocks.DEATH_MURAL, Identifier.of(Prueba_no1.MOD_ID, "item/death_mural"));
        blockStateModelGenerator.registerParentedItemModel(ModBlocks.RULETA_TODO_O_NADA, Identifier.of(Prueba_no1.MOD_ID, "item/ruleta_todo_o_nada"));
        blockStateModelGenerator.registerParentedItemModel(ModBlocks.NEON_SIGN_CARDS, Identifier.of(Prueba_no1.MOD_ID, "item/neon_sign_cards"));
        blockStateModelGenerator.registerParentedItemModel(ModBlocks.NEON_SIGN_CHIP, Identifier.of(Prueba_no1.MOD_ID, "item/neon_sign_chip"));
        blockStateModelGenerator.registerParentedItemModel(ModBlocks.NEON_SIGN_DICE, Identifier.of(Prueba_no1.MOD_ID, "item/neon_sign_dice"));
        blockStateModelGenerator.registerParentedItemModel(ModBlocks.NEON_SIGN_777, Identifier.of(Prueba_no1.MOD_ID, "item/neon_sign_777"));
    }

    @Override
    public void generateItemModels(ItemModelGenerator itemModelGenerator) {
        // Ítems normales e ingredientes (Models.GENERATED = item/generated)
        itemModelGenerator.register(ModItem.SCARLET_INGOT, Models.GENERATED);
        itemModelGenerator.register(ModItem.REFINED_SCARLET_INGOT, Models.GENERATED);
        itemModelGenerator.register(ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE, Models.GENERATED);

        // Herramientas y armas (Models.HANDHELD = item/handheld, para que se sujeten bien en 3ra persona)
        itemModelGenerator.register(ModItem.SCARLET_SWORD, Models.HANDHELD);
        itemModelGenerator.register(ModItem.SCARLET_PICKAXE, Models.HANDHELD);
        itemModelGenerator.register(ModItem.SCARLET_AXE, Models.HANDHELD);
        itemModelGenerator.register(ModItem.SCARLET_SHOVEL, Models.HANDHELD);
        itemModelGenerator.register(ModItem.SCARLET_HOE, Models.HANDHELD);
        itemModelGenerator.register(ModItem.REFINED_SCARLET_SWORD, Models.HANDHELD);
        itemModelGenerator.register(ModItem.REFINED_SCARLET_PICKAXE, Models.HANDHELD);
        itemModelGenerator.register(ModItem.REFINED_SCARLET_AXE, Models.HANDHELD);
        itemModelGenerator.register(ModItem.REFINED_SCARLET_SHOVEL, Models.HANDHELD);
        itemModelGenerator.register(ModItem.REFINED_SCARLET_HOE, Models.HANDHELD);

        // Piezas de armadura, Scarty, Brazaletes y Tótems en el inventario, orden de arresto,
        // boss, mini boss, niños, items especiales
        itemModelGenerator.register(ModItem.SCARLET_HELMET, Models.GENERATED);
        itemModelGenerator.register(ModItem.SCARLET_CHESTPLATE, Models.GENERATED);
        itemModelGenerator.register(ModItem.SCARLET_LEGGINGS, Models.GENERATED);
        itemModelGenerator.register(ModItem.SCARLET_BOOTS, Models.GENERATED);
        itemModelGenerator.register(ModItem.REFINED_SCARLET_HELMET, Models.GENERATED);
        itemModelGenerator.register(ModItem.REFINED_SCARLET_CHESTPLATE, Models.GENERATED);
        itemModelGenerator.register(ModItem.REFINED_SCARLET_LEGGINGS, Models.GENERATED);
        itemModelGenerator.register(ModItem.REFINED_SCARLET_BOOTS, Models.GENERATED);
        itemModelGenerator.register(ModItem.SCARTY, Models.GENERATED);
        itemModelGenerator.register(ModItem.SCARLET_BRACELET, Models.GENERATED);
        itemModelGenerator.register(ModItem.GOLDEN_SCARLET_BRACELET, Models.GENERATED);
        itemModelGenerator.register(ModItem.REFINED_SCARLET_BRACELET, Models.GENERATED);
        itemModelGenerator.register(ModItem.NAZITOTEM, Models.GENERATED);
        itemModelGenerator.register(ModItem.ISRATOTEM, Models.GENERATED);
        itemModelGenerator.register(ModItem.CUACKTOTEM, Models.GENERATED);
        itemModelGenerator.register(ModItem.LONTOTEM, Models.GENERATED);
        itemModelGenerator.register(ModItem.ARREST_WARRANT, Models.GENERATED);
        itemModelGenerator.register(ModItem.PI_DIDI_SPAWN_EGG, Models.GENERATED);
        itemModelGenerator.register(ModItem.YOSTIN_BIBER_SPAWN_EGG, Models.GENERATED);
        itemModelGenerator.register(ModItem.VITOR_JUGO_SPAWN_EGG, Models.GENERATED);
        itemModelGenerator.register(ModItem.MARIJUANA, Models.GENERATED);
        itemModelGenerator.register(ModItem.FER_OVILLA_SPAWN_EGG, Models.GENERATED);
        itemModelGenerator.register(ModItem.BANANA, Models.GENERATED);
        itemModelGenerator.register(ModItem.VALENTINA_PRIETA_SPAWN_EGG, Models.GENERATED);
        itemModelGenerator.register(ModItem.JEFRI_PENSTEIN_SPAWN_EGG, Models.GENERATED);
        itemModelGenerator.register(ModItem.TOALLA_KOTEX, Models.GENERATED);

        // Escarlata Jotwils (modelos de dos capas: textura base + capa emisiva *_glow)
        registerEmissiveTwoLayer(itemModelGenerator, ModItem.FIRE_BALL, Models.GENERATED_TWO_LAYERS);
        registerEmissiveTwoLayer(itemModelGenerator, ModItem.HEAT_DIAMOND, Models.GENERATED_TWO_LAYERS);
        registerEmissiveTwoLayer(itemModelGenerator, ModItem.HEAT_BRACELET, Models.GENERATED_TWO_LAYERS);
        registerEmissiveTwoLayer(itemModelGenerator, ModItem.JOTWILS_UPGRADE_SMITHING_TEMPLATE, Models.GENERATED_TWO_LAYERS);
        registerEmissiveTwoLayer(itemModelGenerator, ModItem.JOTWILS_SCARLET_SWORD, HANDHELD_TWO_LAYERS);
        registerEmissiveTwoLayer(itemModelGenerator, ModItem.JOTWILS_SCARLET_PICKAXE, HANDHELD_TWO_LAYERS);
        registerEmissiveTwoLayer(itemModelGenerator, ModItem.JOTWILS_SCARLET_AXE, HANDHELD_TWO_LAYERS);
        registerEmissiveTwoLayer(itemModelGenerator, ModItem.JOTWILS_SCARLET_SHOVEL, HANDHELD_TWO_LAYERS);
        registerEmissiveTwoLayer(itemModelGenerator, ModItem.JOTWILS_SCARLET_HOE, HANDHELD_TWO_LAYERS);
        registerEmissiveTwoLayer(itemModelGenerator, ModItem.JOTWILS_SCARLET_HELMET, Models.GENERATED_TWO_LAYERS);
        registerEmissiveTwoLayer(itemModelGenerator, ModItem.JOTWILS_SCARLET_CHESTPLATE, Models.GENERATED_TWO_LAYERS);
        registerEmissiveTwoLayer(itemModelGenerator, ModItem.JOTWILS_SCARLET_LEGGINGS, Models.GENERATED_TWO_LAYERS);
        registerEmissiveTwoLayer(itemModelGenerator, ModItem.JOTWILS_SCARLET_BOOTS, Models.GENERATED_TWO_LAYERS);
    }

    private static void registerEmissiveTwoLayer(ItemModelGenerator generator, Item item, Model model) {
        Identifier modelId = model.upload(
                item,
                TextureMap.layered(TextureMap.getId(item), TextureMap.getSubId(item, "_glow")),
                generator.modelCollector
        );
        generator.output.accept(item, ItemModels.basic(modelId));
    }
}
