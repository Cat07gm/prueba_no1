package pruebano1.modid;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class ModItemGroups {

    public static final RegistryKey<ItemGroup> SCARLET_GROUP_KEY = RegistryKey.of(
            RegistryKeys.ITEM_GROUP,
            Identifier.of(Prueba_no1.MOD_ID, "scarlet_group")
    );

    public static final ItemGroup SCARLET_GROUP = FabricItemGroup.builder()
            .icon(() -> new ItemStack(ModItem.SCARLET_INGOT))
            .displayName(Text.translatable("itemgroup.prueba_no1.scarlet_group"))
            .entries((displayContext, entries) -> {
                // 1. Bloques y Minerales
                entries.add(ModBlocks.SCARLET_ORE);
                entries.add(ModBlocks.DEEPSLATE_SCARLET_ORE);
                entries.add(ModBlocks.SCARLET_BLOCK);
                entries.add(ModBlocks.REFINED_SCARLET_BLOCK);

                // 2. Materiales
                entries.add(ModItem.SCARLET_INGOT);
                entries.add(ModItem.FIRE_BALL);
                entries.add(ModItem.HEAT_DIAMOND);
                entries.add(ModItem.JOTWILS_UPGRADE_SMITHING_TEMPLATE);
                entries.add(ModItem.REFINED_SCARLET_INGOT);
                entries.add(ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE);

                // 3. Armas y Herramientas
                entries.add(ModItem.SCARLET_SWORD);
                entries.add(ModItem.SCARLET_PICKAXE);
                entries.add(ModItem.SCARLET_AXE);
                entries.add(ModItem.SCARLET_SHOVEL);
                entries.add(ModItem.SCARLET_HOE);
                entries.add(ModItem.JOTWILS_SCARLET_SWORD);
                entries.add(ModItem.JOTWILS_SCARLET_PICKAXE);
                entries.add(ModItem.JOTWILS_SCARLET_AXE);
                entries.add(ModItem.JOTWILS_SCARLET_SHOVEL);
                entries.add(ModItem.JOTWILS_SCARLET_HOE);
                entries.add(ModItem.REFINED_SCARLET_SWORD);
                entries.add(ModItem.REFINED_SCARLET_PICKAXE);
                entries.add(ModItem.REFINED_SCARLET_AXE);
                entries.add(ModItem.REFINED_SCARLET_SHOVEL);
                entries.add(ModItem.REFINED_SCARLET_HOE);
                entries.add(ModItem.LUPA);

                // 4. Armadura y Alas (Scarty)
                entries.add(ModItem.SCARLET_HELMET);
                entries.add(ModItem.SCARLET_CHESTPLATE);
                entries.add(ModItem.SCARLET_LEGGINGS);
                entries.add(ModItem.SCARLET_BOOTS);
                entries.add(ModItem.JOTWILS_SCARLET_HELMET);
                entries.add(ModItem.JOTWILS_SCARLET_CHESTPLATE);
                entries.add(ModItem.JOTWILS_SCARLET_LEGGINGS);
                entries.add(ModItem.JOTWILS_SCARLET_BOOTS);
                entries.add(ModItem.REFINED_SCARLET_HELMET);
                entries.add(ModItem.REFINED_SCARLET_CHESTPLATE);
                entries.add(ModItem.REFINED_SCARLET_LEGGINGS);
                entries.add(ModItem.REFINED_SCARLET_BOOTS);
                entries.add(ModItem.SCARTY);

                // 5. Brazaletes y Tótems Especiales
                entries.add(ModItem.SCARLET_BRACELET);
                entries.add(ModItem.GOLDEN_SCARLET_BRACELET);
                entries.add(ModItem.NAZITOTEM);
                entries.add(ModItem.ISRATOTEM);
                entries.add(ModItem.LONTOTEM);

                // 6. Ítems, Bloques y Drops de la Dungeon (Isla Penstein) y Bosses
                entries.add(ModBlocks.JEFRI_MAILBOX);
                entries.add(ModBlocks.PODCAST_CASSETTE);
                entries.add(ModBlocks.WHITE_HOUSE_MAILBOX);
                entries.add(ModBlocks.AMLO_STATUE);
                entries.add(ModBlocks.CASILLA_ELECTORAL);
                entries.add(ModItem.ARREST_WARRANT);
                entries.add(ModItem.GUN_PERMIT);
                entries.add(ModItem.CABECITA_DE_ALGODON);
                entries.add(ModItem.INE);
                entries.add(ModItem.JOSE_TORRES_ACCORDION);
                entries.add(ModItem.TOALLA_KOTEX);
                entries.add(ModItem.ICE_BALL);
                entries.add(ModItem.BIENESTAR_CARD);
                entries.add(ModItem.CHOCOLATE_DEL_BIENESTAR);
                entries.add(ModItem.BANANA);
                entries.add(ModItem.MANGO);
                entries.add(ModItem.MARIJUANA);
                entries.add(ModItem.GRUPO_FIRME_HAT);
                entries.add(ModItem.PODCAST_HEADPHONES);
                entries.add(ModBlocks.PODCAST_MICROPHONE);
                entries.add(ModItem.MEXICO_GREEN_SHIRT);
                entries.add(ModItem.MEXICO_WHITE_SHIRT);

                // 7. Casino Draftea
                entries.add(ModBlocks.DRAFTEA);
                entries.add(ModBlocks.CASINO_LIGHT);
                entries.add(ModBlocks.DRAFTEA_LIGHT);
                entries.add(ModBlocks.CASINO_CHAIR);
                entries.add(ModBlocks.DJ_TURNTABLE);
                entries.add(ModBlocks.DJ_MIXER);
                entries.add(ModBlocks.DJ_CONTROLLER);
                entries.add(ModBlocks.MESA_DRAFTEA_DIAZ);
                entries.add(ModBlocks.RULETA_TODO_O_NADA);
                entries.add(ModBlocks.DEATH_MURAL);
                for (net.minecraft.block.Block decor : ModBlocks.CASINO_DECOR) {
                    entries.add(decor);
                }
                entries.add(ModItem.TONY_COIN);
                entries.add(ModItem.SHOT_DE_YAKULT);
                entries.add(ModItem.ANEXADOR);
                entries.add(ModItem.TOKEN_FORNAIT);
                entries.add(ModItem.MEGAFONO);

                // 7b. La Cisterna
                entries.add(ModBlocks.CISTERNA_HATCH);
                entries.add(ModBlocks.FOREST_WALL_NOTICE);
                entries.add(ModBlocks.FOREST_GROUND_NOTICE);
                entries.add(ModItem.ABYSS_SCROLL);
                entries.add(ModItem.SOCCER_BALL);
                entries.add(ModItem.MOLOTOV_COCKTAIL);
                entries.add(ModItem.ABYSSAL_WATER_BOLT);
                entries.add(ModItem.BETITO_VOMIT);

                // 8. Huevos Generadores (Jefes y Familia de Niños)
                entries.add(ModItem.PIBBLE_SPAWN_EGG);
                entries.add(ModItem.JEFRI_PENSTEIN_SPAWN_EGG);
                entries.add(ModItem.JOSE_TORRES_SPAWN_EGG);
                entries.add(ModItem.GUSGRI_SPAWN_EGG);
                entries.add(ModItem.TIA_KARI_SPAWN_EGG);
                entries.add(ModItem.CARLITA_SPAWN_EGG);
                entries.add(ModItem.GRUPO_FIRME_SPAWN_EGG);
                entries.add(ModItem.CHARLIE_KIRK_SPAWN_EGG);
                entries.add(ModItem.DONALD_TRUMP_SPAWN_EGG);
                entries.add(ModItem.WHITE_HOUSE_GUARD_PISTOL_SPAWN_EGG);
                entries.add(ModItem.WHITE_HOUSE_GUARD_RIFLE_SPAWN_EGG);
                entries.add(ModItem.WHITE_HOUSE_GUARD_BAZOOKA_SPAWN_EGG);
                entries.add(ModItem.PI_DIDI_SPAWN_EGG);
                entries.add(ModItem.YOSTIN_BIBER_SPAWN_EGG);
                entries.add(ModItem.VITOR_JUGO_SPAWN_EGG);
                entries.add(ModItem.FER_OVILLA_SPAWN_EGG);
                entries.add(ModItem.VALENTINA_PRIETA_SPAWN_EGG);
                entries.add(ModItem.TONY_FASE1_SPAWN_EGG);
                entries.add(ModItem.TONY_FASE2_SPAWN_EGG);
                entries.add(ModItem.TONY_FASE3_SPAWN_EGG);
                entries.add(ModItem.DAMA_DEL_ABISMO_SPAWN_EGG);
                entries.add(ModItem.NINA_FUBOLITA_SPAWN_EGG);
                entries.add(ModItem.NINA_FUTBOLISTA_SPAWN_EGG);
                entries.add(ModItem.CISTERNA_HOODED_MOLOTOV_SPAWN_EGG);
                entries.add(ModItem.CISTERNA_HOODED_SIGN_SPAWN_EGG);
                entries.add(ModItem.CISTERNA_HOODED_GAS_SPAWN_EGG);
                entries.add(ModItem.CISTERNA_HOODED_BLOATED_SPAWN_EGG);
                entries.add(ModItem.CISTERNA_HOODED_PURPLE_SPAWN_EGG);
                entries.add(ModItem.BETITO_SPAWN_EGG);
                entries.add(ModItem.AMLO_SPAWN_EGG);
                entries.add(ModItem.CLAUDIA_SHEINBAUM_SPAWN_EGG);
            })
            .build();

    public static void registerItemGroups() {
        Prueba_no1.LOGGER.info("Registrando pestaña creativa para " + Prueba_no1.MOD_ID);
        Registry.register(Registries.ITEM_GROUP, SCARLET_GROUP_KEY, SCARLET_GROUP);
    }
}
