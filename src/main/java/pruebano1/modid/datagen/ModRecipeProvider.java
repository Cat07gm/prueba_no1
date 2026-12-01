package pruebano1.modid.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.block.Blocks;
import net.minecraft.data.recipe.RecipeExporter;
import net.minecraft.data.recipe.RecipeGenerator;
import net.minecraft.data.recipe.SmithingTransformRecipeJsonBuilder;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.Items;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.book.RecipeCategory;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Módulo principal e implementación del sistema. */
public class ModRecipeProvider extends FabricRecipeProvider {

    public ModRecipeProvider(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registriesFuture) {
        super(output, registriesFuture);
    }

    @Override
    protected RecipeGenerator getRecipeGenerator(RegistryWrapper.WrapperLookup registryLookup, RecipeExporter exporter) {
        return new RecipeGenerator(registryLookup, exporter) {
            @Override
            public void generate() {
                // Fundición en Horno y Alto Horno
                List<ItemConvertible> scarletOres = List.of(ModBlocks.SCARLET_ORE, ModBlocks.DEEPSLATE_SCARLET_ORE);
                offerSmelting(scarletOres, RecipeCategory.MISC, ModItem.SCARLET_INGOT, 1.0f, 200, "scarlet_ingot");
                offerBlasting(scarletOres, RecipeCategory.MISC, ModItem.SCARLET_INGOT, 1.0f, 100, "scarlet_ingot");

                // Lógica de combate y habilidades
                offerReversibleCompactingRecipes(
                        RecipeCategory.MISC,
                        ModItem.SCARLET_INGOT,
                        RecipeCategory.BUILDING_BLOCKS,
                        ModBlocks.SCARLET_BLOCK
                );

                // Sección auxiliar
                createShaped(RecipeCategory.COMBAT, ModItem.SCARLET_SWORD)
                        .pattern("#")
                        .pattern("#")
                        .pattern("x")
                        .input('#', ModItem.SCARLET_INGOT)
                        .input('x', Blocks.COBBLED_DEEPSLATE)
                        .criterion(hasItem(ModItem.SCARLET_INGOT), conditionsFromItem(ModItem.SCARLET_INGOT))
                        .offerTo(exporter);

                createShaped(RecipeCategory.TOOLS, ModItem.SCARLET_PICKAXE)
                        .pattern("###")
                        .pattern(" x ")
                        .pattern(" x ")
                        .input('#', ModItem.SCARLET_INGOT)
                        .input('x', Blocks.COBBLED_DEEPSLATE)
                        .criterion(hasItem(ModItem.SCARLET_INGOT), conditionsFromItem(ModItem.SCARLET_INGOT))
                        .offerTo(exporter);

                createShaped(RecipeCategory.TOOLS, ModItem.SCARLET_AXE)
                        .pattern("##")
                        .pattern("#x")
                        .pattern(" x")
                        .input('#', ModItem.SCARLET_INGOT)
                        .input('x', Blocks.COBBLED_DEEPSLATE)
                        .criterion(hasItem(ModItem.SCARLET_INGOT), conditionsFromItem(ModItem.SCARLET_INGOT))
                        .offerTo(exporter);

                createShaped(RecipeCategory.TOOLS, ModItem.SCARLET_SHOVEL)
                        .pattern("#")
                        .pattern("x")
                        .pattern("x")
                        .input('#', ModItem.SCARLET_INGOT)
                        .input('x', Blocks.COBBLED_DEEPSLATE)
                        .criterion(hasItem(ModItem.SCARLET_INGOT), conditionsFromItem(ModItem.SCARLET_INGOT))
                        .offerTo(exporter);

                createShaped(RecipeCategory.TOOLS, ModItem.SCARLET_HOE)
                        .pattern("##")
                        .pattern(" x")
                        .pattern(" x")
                        .input('#', ModItem.SCARLET_INGOT)
                        .input('x', Blocks.COBBLED_DEEPSLATE)
                        .criterion(hasItem(ModItem.SCARLET_INGOT), conditionsFromItem(ModItem.SCARLET_INGOT))
                        .offerTo(exporter);

                // Definición de objetos
                createShaped(RecipeCategory.COMBAT, ModItem.SCARLET_HELMET)
                        .pattern("###")
                        .pattern("# #")
                        .input('#', ModItem.SCARLET_INGOT)
                        .criterion(hasItem(ModItem.SCARLET_INGOT), conditionsFromItem(ModItem.SCARLET_INGOT))
                        .offerTo(exporter);

                createShaped(RecipeCategory.COMBAT, ModItem.SCARLET_CHESTPLATE)
                        .pattern("# #")
                        .pattern("###")
                        .pattern("###")
                        .input('#', ModItem.SCARLET_INGOT)
                        .criterion(hasItem(ModItem.SCARLET_INGOT), conditionsFromItem(ModItem.SCARLET_INGOT))
                        .offerTo(exporter);

                createShaped(RecipeCategory.COMBAT, ModItem.SCARLET_LEGGINGS)
                        .pattern("###")
                        .pattern("# #")
                        .pattern("# #")
                        .input('#', ModItem.SCARLET_INGOT)
                        .criterion(hasItem(ModItem.SCARLET_INGOT), conditionsFromItem(ModItem.SCARLET_INGOT))
                        .offerTo(exporter);

                createShaped(RecipeCategory.COMBAT, ModItem.SCARLET_BOOTS)
                        .pattern("# #")
                        .pattern("# #")
                        .input('#', ModItem.SCARLET_INGOT)
                        .criterion(hasItem(ModItem.SCARLET_INGOT), conditionsFromItem(ModItem.SCARLET_INGOT))
                        .offerTo(exporter);

                // Sección auxiliar
                createShaped(RecipeCategory.COMBAT, ModItem.SCARTY)
                        .pattern("#D#")
                        .pattern("#E#")
                        .pattern("M M")
                        .input('M', Items.PHANTOM_MEMBRANE)
                        .input('#', ModItem.SCARLET_INGOT)
                        .input('D', Items.DIAMOND)
                        .input('E', Items.ELYTRA)
                        .criterion(hasItem(ModItem.SCARLET_INGOT), conditionsFromItem(ModItem.SCARLET_INGOT))
                        .offerTo(exporter);

                createShaped(RecipeCategory.TOOLS, ModItem.SCARLET_BRACELET)
                        .pattern("###")
                        .pattern("# #")
                        .pattern("#D#")
                        .input('#', ModItem.SCARLET_INGOT)
                        .input('D', Items.DIAMOND)
                        .criterion(hasItem(ModItem.SCARLET_INGOT), conditionsFromItem(ModItem.SCARLET_INGOT))
                        .offerTo(exporter);

                createShaped(RecipeCategory.TOOLS, ModItem.GOLDEN_SCARLET_BRACELET)
                        .pattern("GGG")
                        .pattern("GBG")
                        .pattern("GGG")
                        .input('G', Items.GOLD_INGOT)
                        .input('B', ModItem.SCARLET_BRACELET)
                        .criterion(hasItem(ModItem.SCARLET_BRACELET), conditionsFromItem(ModItem.SCARLET_BRACELET))
                        .offerTo(exporter);

                // Fase 2
                createShaped(RecipeCategory.TOOLS, ModItem.HEAT_BRACELET)
                        .pattern("FFF")
                        .pattern("F F")
                        .pattern("FDF")
                        .input('F', ModItem.FIRE_BALL)
                        .input('D', ModItem.HEAT_DIAMOND)
                        .criterion(hasItem(ModItem.HEAT_DIAMOND), conditionsFromItem(ModItem.HEAT_DIAMOND))
                        .offerTo(exporter, RegistryKey.of(RegistryKeys.RECIPE, Identifier.of(Prueba_no1.MOD_ID, "heat_bracelet")));

                // Fase 3
                offerRefinedScarletUpgrade(exporter, ModItem.SCARLET_BRACELET, RecipeCategory.TOOLS, ModItem.REFINED_SCARLET_BRACELET, "refined_scarlet_bracelet_smithing");

                // Sección auxiliar
                createShapeless(RecipeCategory.MISC, ModItem.REFINED_SCARLET_INGOT)
                        .input(Items.NETHERITE_INGOT)
                        .input(ModItem.SCARLET_INGOT, 4)
                        .criterion(hasItem(Items.NETHERITE_INGOT), conditionsFromItem(Items.NETHERITE_INGOT))
                        .criterion(hasItem(ModItem.SCARLET_INGOT), conditionsFromItem(ModItem.SCARLET_INGOT))
                        .offerTo(exporter, RegistryKey.of(RegistryKeys.RECIPE, Identifier.of(Prueba_no1.MOD_ID, "refined_scarlet_ingot")));

                // Reglas de protección
                createShaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.REFINED_SCARLET_BLOCK)
                        .pattern("###")
                        .pattern("###")
                        .pattern("###")
                        .input('#', ModItem.REFINED_SCARLET_INGOT)
                        .criterion(hasItem(ModItem.REFINED_SCARLET_INGOT), conditionsFromItem(ModItem.REFINED_SCARLET_INGOT))
                        .offerTo(exporter, RegistryKey.of(RegistryKeys.RECIPE, Identifier.of(Prueba_no1.MOD_ID, "refined_scarlet_block")));

                createShapeless(RecipeCategory.MISC, ModItem.REFINED_SCARLET_INGOT, 9)
                        .input(ModBlocks.REFINED_SCARLET_BLOCK)
                        .criterion(hasItem(ModBlocks.REFINED_SCARLET_BLOCK), conditionsFromItem(ModBlocks.REFINED_SCARLET_BLOCK))
                        .offerTo(exporter, RegistryKey.of(RegistryKeys.RECIPE, Identifier.of(Prueba_no1.MOD_ID, "refined_scarlet_ingot_from_refined_scarlet_block")));

                createShaped(RecipeCategory.MISC, ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE, 2)
                        .pattern("#T#")
                        .pattern("#N#")
                        .pattern("###")
                        .input('#', ModItem.SCARLET_INGOT)
                        .input('T', ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE)
                        .input('N', Blocks.NETHERRACK)
                        .criterion(hasItem(ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE),
                                conditionsFromItem(ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE))
                        .offerTo(exporter, RegistryKey.of(RegistryKeys.RECIPE, Identifier.of(Prueba_no1.MOD_ID, "refined_scarlet_upgrade_smithing_template")));

                // Sección auxiliar
                offerRefinedScarletUpgrade(exporter, ModItem.SCARLET_SWORD, RecipeCategory.COMBAT, ModItem.REFINED_SCARLET_SWORD, "refined_scarlet_sword_smithing");
                offerRefinedScarletUpgrade(exporter, ModItem.SCARLET_PICKAXE, RecipeCategory.TOOLS, ModItem.REFINED_SCARLET_PICKAXE, "refined_scarlet_pickaxe_smithing");
                offerRefinedScarletUpgrade(exporter, ModItem.SCARLET_AXE, RecipeCategory.TOOLS, ModItem.REFINED_SCARLET_AXE, "refined_scarlet_axe_smithing");
                offerRefinedScarletUpgrade(exporter, ModItem.SCARLET_SHOVEL, RecipeCategory.TOOLS, ModItem.REFINED_SCARLET_SHOVEL, "refined_scarlet_shovel_smithing");
                offerRefinedScarletUpgrade(exporter, ModItem.SCARLET_HOE, RecipeCategory.TOOLS, ModItem.REFINED_SCARLET_HOE, "refined_scarlet_hoe_smithing");

                offerRefinedScarletUpgrade(exporter, ModItem.SCARLET_HELMET, RecipeCategory.COMBAT, ModItem.REFINED_SCARLET_HELMET, "refined_scarlet_helmet_smithing");
                offerRefinedScarletUpgrade(exporter, ModItem.SCARLET_CHESTPLATE, RecipeCategory.COMBAT, ModItem.REFINED_SCARLET_CHESTPLATE, "refined_scarlet_chestplate_smithing");
                offerRefinedScarletUpgrade(exporter, ModItem.SCARLET_LEGGINGS, RecipeCategory.COMBAT, ModItem.REFINED_SCARLET_LEGGINGS, "refined_scarlet_leggings_smithing");
                offerRefinedScarletUpgrade(exporter, ModItem.SCARLET_BOOTS, RecipeCategory.COMBAT, ModItem.REFINED_SCARLET_BOOTS, "refined_scarlet_boots_smithing");

                // Diamante de calor: 1 Diamante + 4 FireBall -> 1 Diamante de calor
                createShapeless(RecipeCategory.MISC, ModItem.HEAT_DIAMOND)
                        .input(Items.DIAMOND)
                        .input(ModItem.FIRE_BALL, 4)
                        .criterion(hasItem(Items.DIAMOND), conditionsFromItem(Items.DIAMOND))
                        .criterion(hasItem(ModItem.FIRE_BALL), conditionsFromItem(ModItem.FIRE_BALL))
                        .offerTo(exporter, RegistryKey.of(RegistryKeys.RECIPE, Identifier.of(Prueba_no1.MOD_ID, "heat_diamond")));

                createShaped(RecipeCategory.MISC, ModItem.JOTWILS_UPGRADE_SMITHING_TEMPLATE, 2)
                        .pattern("#T#")
                        .pattern("#N#")
                        .pattern("###")
                        .input('#', ModItem.SCARLET_INGOT)
                        .input('T', ModItem.JOTWILS_UPGRADE_SMITHING_TEMPLATE)
                        .input('N', Ingredient.ofItems(Blocks.NETHERRACK, Blocks.MAGMA_BLOCK))
                        .criterion(hasItem(ModItem.JOTWILS_UPGRADE_SMITHING_TEMPLATE),
                                conditionsFromItem(ModItem.JOTWILS_UPGRADE_SMITHING_TEMPLATE))
                        .offerTo(exporter, RegistryKey.of(RegistryKeys.RECIPE, Identifier.of(Prueba_no1.MOD_ID, "jotwils_upgrade_smithing_template")));

                // Sección auxiliar
                offerJotwilsScarletUpgrade(exporter, ModItem.SCARLET_SWORD, RecipeCategory.COMBAT, ModItem.JOTWILS_SCARLET_SWORD, "jotwils_scarlet_sword_smithing");
                offerJotwilsScarletUpgrade(exporter, ModItem.SCARLET_PICKAXE, RecipeCategory.TOOLS, ModItem.JOTWILS_SCARLET_PICKAXE, "jotwils_scarlet_pickaxe_smithing");
                offerJotwilsScarletUpgrade(exporter, ModItem.SCARLET_AXE, RecipeCategory.TOOLS, ModItem.JOTWILS_SCARLET_AXE, "jotwils_scarlet_axe_smithing");
                offerJotwilsScarletUpgrade(exporter, ModItem.SCARLET_SHOVEL, RecipeCategory.TOOLS, ModItem.JOTWILS_SCARLET_SHOVEL, "jotwils_scarlet_shovel_smithing");
                offerJotwilsScarletUpgrade(exporter, ModItem.SCARLET_HOE, RecipeCategory.TOOLS, ModItem.JOTWILS_SCARLET_HOE, "jotwils_scarlet_hoe_smithing");

                offerJotwilsScarletUpgrade(exporter, ModItem.SCARLET_HELMET, RecipeCategory.COMBAT, ModItem.JOTWILS_SCARLET_HELMET, "jotwils_scarlet_helmet_smithing");
                offerJotwilsScarletUpgrade(exporter, ModItem.SCARLET_CHESTPLATE, RecipeCategory.COMBAT, ModItem.JOTWILS_SCARLET_CHESTPLATE, "jotwils_scarlet_chestplate_smithing");
                offerJotwilsScarletUpgrade(exporter, ModItem.SCARLET_LEGGINGS, RecipeCategory.COMBAT, ModItem.JOTWILS_SCARLET_LEGGINGS, "jotwils_scarlet_leggings_smithing");
                offerJotwilsScarletUpgrade(exporter, ModItem.SCARLET_BOOTS, RecipeCategory.COMBAT, ModItem.JOTWILS_SCARLET_BOOTS, "jotwils_scarlet_boots_smithing");

                offerRefinedScarletUpgrade(exporter, ModItem.JOTWILS_SCARLET_SWORD, RecipeCategory.COMBAT, ModItem.REFINED_SCARLET_SWORD, "refined_scarlet_sword_from_jotwils_smithing");
                offerRefinedScarletUpgrade(exporter, ModItem.JOTWILS_SCARLET_PICKAXE, RecipeCategory.TOOLS, ModItem.REFINED_SCARLET_PICKAXE, "refined_scarlet_pickaxe_from_jotwils_smithing");
                offerRefinedScarletUpgrade(exporter, ModItem.JOTWILS_SCARLET_AXE, RecipeCategory.TOOLS, ModItem.REFINED_SCARLET_AXE, "refined_scarlet_axe_from_jotwils_smithing");
                offerRefinedScarletUpgrade(exporter, ModItem.JOTWILS_SCARLET_SHOVEL, RecipeCategory.TOOLS, ModItem.REFINED_SCARLET_SHOVEL, "refined_scarlet_shovel_from_jotwils_smithing");
                offerRefinedScarletUpgrade(exporter, ModItem.JOTWILS_SCARLET_HOE, RecipeCategory.TOOLS, ModItem.REFINED_SCARLET_HOE, "refined_scarlet_hoe_from_jotwils_smithing");

                offerRefinedScarletUpgrade(exporter, ModItem.JOTWILS_SCARLET_HELMET, RecipeCategory.COMBAT, ModItem.REFINED_SCARLET_HELMET, "refined_scarlet_helmet_from_jotwils_smithing");
                offerRefinedScarletUpgrade(exporter, ModItem.JOTWILS_SCARLET_CHESTPLATE, RecipeCategory.COMBAT, ModItem.REFINED_SCARLET_CHESTPLATE, "refined_scarlet_chestplate_from_jotwils_smithing");
                offerRefinedScarletUpgrade(exporter, ModItem.JOTWILS_SCARLET_LEGGINGS, RecipeCategory.COMBAT, ModItem.REFINED_SCARLET_LEGGINGS, "refined_scarlet_leggings_from_jotwils_smithing");
                offerRefinedScarletUpgrade(exporter, ModItem.JOTWILS_SCARLET_BOOTS, RecipeCategory.COMBAT, ModItem.REFINED_SCARLET_BOOTS, "refined_scarlet_boots_from_jotwils_smithing");
            }

            private void offerJotwilsScarletUpgrade(
                    RecipeExporter exporter,
                    Item baseItem,
                    RecipeCategory category,
                    Item resultItem,
                    String recipeId
            ) {
                SmithingTransformRecipeJsonBuilder.create(
                                Ingredient.ofItem(ModItem.JOTWILS_UPGRADE_SMITHING_TEMPLATE),
                                Ingredient.ofItem(baseItem),
                                Ingredient.ofItem(ModItem.HEAT_DIAMOND),
                                category,
                                resultItem
                        )
                        .criterion(hasItem(ModItem.JOTWILS_UPGRADE_SMITHING_TEMPLATE),
                                conditionsFromItem(ModItem.JOTWILS_UPGRADE_SMITHING_TEMPLATE))
                        .criterion(hasItem(ModItem.HEAT_DIAMOND),
                                conditionsFromItem(ModItem.HEAT_DIAMOND))
                        .offerTo(exporter, RegistryKey.of(RegistryKeys.RECIPE, Identifier.of(Prueba_no1.MOD_ID, recipeId)));
            }

            private void offerRefinedScarletUpgrade(
                    RecipeExporter exporter,
                    Item baseItem,
                    RecipeCategory category,
                    Item resultItem,
                    String recipeId
            ) {
                SmithingTransformRecipeJsonBuilder.create(
                                Ingredient.ofItem(ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE),
                                Ingredient.ofItem(baseItem),
                                Ingredient.ofItem(ModItem.REFINED_SCARLET_INGOT),
                                category,
                                resultItem
                        )
                        .criterion(hasItem(ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE),
                                conditionsFromItem(ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE))
                        .criterion(hasItem(ModItem.REFINED_SCARLET_INGOT),
                                conditionsFromItem(ModItem.REFINED_SCARLET_INGOT))
                        .offerTo(exporter, RegistryKey.of(RegistryKeys.RECIPE, Identifier.of(Prueba_no1.MOD_ID, recipeId)));
            }
        };
    }

    @Override
    public String getName() {
        return "Prueba_no1 Recipes";
    }
}
