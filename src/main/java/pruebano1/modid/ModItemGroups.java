package pruebano1.modid;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.block.Block;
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
            .icon(() -> new ItemStack(ModItem.LON_TERRY_MASK))
            .displayName(Text.translatable("itemgroup.prueba_no1.scarlet_group"))
            .entries((displayContext, entries) -> {
                // Menas y Bloques Minerales (Etapas I - VI)
                entries.add(ModBlocks.SCARLET_ORE);
                entries.add(ModBlocks.DEEPSLATE_SCARLET_ORE);
                entries.add(ModBlocks.SCARLET_BLOCK);
                entries.add(ModBlocks.REFINED_SCARLET_BLOCK);
                entries.add(ModBlocks.JADE_VOLCANICO_ORE);
                entries.add(ModBlocks.DEEPSLATE_JADE_VOLCANICO_ORE);
                entries.add(ModBlocks.SALARIO_IMPERIAL_BLOCK);
                entries.add(ModBlocks.ANORITA_ORE);
                entries.add(ModBlocks.ANORITA_BLOCK);
                entries.add(ModBlocks.FULGURITE_BLOCK);
                entries.add(ModBlocks.TALLO_CORALINO_ASTRAL);
                entries.add(ModBlocks.BULBO_CROMICO);
                entries.add(ModBlocks.BROTE_CORALINO_ASTRAL);
                entries.add(ModBlocks.ASTRALITA_ORE);
                entries.add(ModBlocks.ASTRALITA_CROMICA_BLOCK);

                // Minerales en Bruto, Lingotes, Plantillas y Materiales (Etapas I - VI)
                entries.add(ModItem.RAW_SCARLET);
                entries.add(ModItem.SCARLET_INGOT);
                entries.add(ModItem.FIRE_BALL);
                entries.add(ModItem.HEAT_DIAMOND);
                entries.add(ModItem.JOTWILS_UPGRADE_SMITHING_TEMPLATE);
                entries.add(ModItem.REFINED_SCARLET_INGOT);
                entries.add(ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE);
                entries.add(ModItem.DOLAR_ESTADOUNIDENSE);
                entries.add(ModItem.BOLIVAR_VENEZOLANO);
                entries.add(ModItem.SALARIADO_MINIMO);
                entries.add(ModItem.JADE_VOLCANICO);
                entries.add(ModItem.SALARIO_IMPERIAL_INGOT);
                entries.add(ModItem.SALARIO_IMPERIAL_UPGRADE_SMITHING_TEMPLATE);
                entries.add(ModItem.RAW_ANORITA);
                entries.add(ModItem.ANORITA_INGOT);
                entries.add(ModItem.ANORITA_UPGRADE_SMITHING_TEMPLATE);
                entries.add(ModItem.RESIDUO_BETITO);
                entries.add(ModItem.ESENCIA_BUSCADORA);
                entries.add(ModItem.NUCLEO_HIDROSTATICO);
                entries.add(ModItem.FULGURITA_ELECTRICA);
                entries.add(ModItem.RAW_ASTRALITA);
                entries.add(ModItem.ASTRALITA_CROMICA_INGOT);
                entries.add(ModItem.ASTRALITA_CROMICA_UPGRADE_SMITHING_TEMPLATE);

                // Armas y Herramientas (Etapas I - VI)
                entries.add(ModItem.SCARLET_SWORD);
                entries.add(ModItem.SCARLET_BOW);
                entries.add(ModItem.SCARLET_PICKAXE);
                entries.add(ModItem.SCARLET_AXE);
                entries.add(ModItem.SCARLET_SHOVEL);
                entries.add(ModItem.SCARLET_HOE);

                entries.add(ModItem.JOTWILS_SCARLET_SWORD);
                entries.add(ModItem.JOTWILS_ACOUSTIC_BOW);
                entries.add(ModItem.MIONLIR);
                entries.add(ModItem.JOTWILS_SCARLET_PICKAXE);
                entries.add(ModItem.JOTWILS_SCARLET_AXE);
                entries.add(ModItem.JOTWILS_SCARLET_SHOVEL);
                entries.add(ModItem.JOTWILS_SCARLET_HOE);

                entries.add(ModItem.REFINED_SCARLET_SWORD);
                entries.add(ModItem.PRESIDENTIAL_SNIPER_BOW);
                entries.add(ModItem.REFINED_SCARLET_PICKAXE);
                entries.add(ModItem.REFINED_SCARLET_AXE);
                entries.add(ModItem.REFINED_SCARLET_SHOVEL);
                entries.add(ModItem.REFINED_SCARLET_HOE);

                entries.add(ModItem.SALARIO_IMPERIAL_SWORD);
                entries.add(ModItem.SALARIO_IMPERIAL_BOW);
                entries.add(ModItem.SALARIO_IMPERIAL_PICKAXE);
                entries.add(ModItem.SALARIO_IMPERIAL_AXE);
                entries.add(ModItem.SALARIO_IMPERIAL_SHOVEL);
                entries.add(ModItem.SALARIO_IMPERIAL_HOE);

                entries.add(ModItem.ANORITA_SWORD);
                entries.add(ModItem.ANORITA_TRIDENT);
                entries.add(ModItem.ANORITA_SONIC_BOW);
                entries.add(ModItem.ANORITA_PICKAXE);
                entries.add(ModItem.ANORITA_AXE);
                entries.add(ModItem.ANORITA_SHOVEL);
                entries.add(ModItem.ANORITA_HOE);

                entries.add(ModItem.ASTRALITA_CROMICA_SWORD);
                entries.add(ModItem.ASTRALITA_ANTI_BOW);
                entries.add(ModItem.ASTRALITA_CROMICA_PICKAXE);
                entries.add(ModItem.ASTRALITA_CROMICA_AXE);
                entries.add(ModItem.ASTRALITA_CROMICA_SHOVEL);
                entries.add(ModItem.ASTRALITA_CROMICA_HOE);

                // Armaduras, Alas y Cosméticos (Etapas I - VI)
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

                entries.add(ModItem.SALARIO_IMPERIAL_HELMET);
                entries.add(ModItem.SALARIO_IMPERIAL_CHESTPLATE);
                entries.add(ModItem.SALARIO_IMPERIAL_LEGGINGS);
                entries.add(ModItem.SALARIO_IMPERIAL_BOOTS);

                entries.add(ModItem.ANORITA_HELMET);
                entries.add(ModItem.ANORITA_CHESTPLATE);
                entries.add(ModItem.ANORITA_LEGGINGS);
                entries.add(ModItem.ANORITA_BOOTS);

                entries.add(ModItem.ASTRALITA_CROMICA_HELMET);
                entries.add(ModItem.ASTRALITA_CROMICA_CHESTPLATE);
                entries.add(ModItem.ASTRALITA_CROMICA_LEGGINGS);
                entries.add(ModItem.ASTRALITA_CROMICA_BOOTS);

                entries.add(ModItem.SCARTY);
                entries.add(ModItem.GRUPO_FIRME_HAT);
                entries.add(ModItem.PODCAST_HEADPHONES);
                entries.add(ModItem.MEXICO_GREEN_SHIRT);
                entries.add(ModItem.MEXICO_WHITE_SHIRT);
                entries.add(ModItem.LON_TERRY_MASK);
                entries.add(ModItem.TITULO_TOP1_REYNOSA);
                entries.add(ModItem.MILOFANS);
                entries.add(ModItem.GTA6_FISICO);
                entries.add(ModItem.PORMHUB);
                entries.add(ModItem.MOTO_DE_ROQUE);
                entries.add(ModItem.SIXSEVEN);
                entries.add(ModItem.TOKEN_PIRATA);

                // Utilidades, Brazaletes, Mochilas y Tótems
                entries.add(ModItem.LUPA);
                entries.add(ModItem.MEGAFONO);
                entries.add(ModItem.ANEXADOR);
                entries.add(ModItem.TOKEN_FORNAIT);
                entries.add(ModItem.SCARLET_BRACELET);
                entries.add(ModItem.GOLDEN_SCARLET_BRACELET);
                entries.add(ModItem.HEAT_BRACELET);
                entries.add(ModItem.REFINED_SCARLET_BRACELET);
                entries.add(ModItem.SALARIO_IMPERIAL_BRACELET);
                entries.add(ModItem.ANORITA_BRACELET);
                entries.add(ModItem.ASTRALITA_CROMICA_BRACELET);
                entries.add(ModItem.TERRY_BACKPACK_WHITE);
                entries.add(ModItem.TERRY_BACKPACK_CYAN);
                entries.add(ModItem.TERRY_BACKPACK_PURPLE);
                entries.add(ModItem.TERRY_BACKPACK_GOLD);
                entries.add(ModItem.NAZITOTEM);
                entries.add(ModItem.ISRATOTEM);
                entries.add(ModItem.CUACKTOTEM);
                entries.add(ModItem.SIXTOTEM);
                entries.add(ModItem.TECLATOTEM);
                entries.add(ModItem.LONTOTEM);
                entries.add(ModItem.CORAZON_DE_PIEDRA);
                entries.add(ModItem.BOTIQUIN_TACTICO);
                entries.add(ModItem.CAPSULA_RETORNO);
                entries.add(ModItem.GANCHO_IMPULSO);
                entries.add(ModItem.RADAR_ESTRUCTURAS);
                entries.add(ModItem.CAJA_MISTERIOSA_DRAFTEA);
                entries.add(ModItem.EXPEDIENTE_CIFRADO_MAZI);
                entries.add(ModItem.CREDENCIAL_DIPLOMATICA);
                entries.add(ModItem.KIT_TUNEO_MOTO);

                entries.add(ModItem.BANANA);
                entries.add(ModItem.BANANA_JADE_VOLCANICA);
                entries.add(ModItem.MARIJUANA);
                entries.add(ModBlocks.MERCANCIA);
                entries.add(ModItem.MANGO);
                entries.add(ModItem.GOLDEN_MANGO);
                entries.add(ModItem.HAMBURGUESA);
                entries.add(ModItem.GOLDEN_HAMBURGUESA);
                entries.add(ModItem.CHOCOLATE_DEL_BIENESTAR);
                entries.add(ModItem.GOLDEN_CHOCOLATE_DEL_BIENESTAR);
                entries.add(ModItem.KILO_DE_TORTILLAS);
                entries.add(ModItem.GOLDEN_KILO_DE_TORTILLAS);
                entries.add(ModItem.COCA_COLA_3L);
                entries.add(ModItem.GOLDEN_COCA_COLA_3L);
                entries.add(ModItem.SHOT_DE_YAKULT);
                entries.add(ModItem.PIZZA_CROMICA);
                entries.add(ModItem.AGUA_DE_COCO);
                entries.add(ModItem.AGUACATE);
                entries.add(ModItem.LIMON);
                entries.add(ModItem.HOTDOG_VIKINGO);
                entries.add(ModItem.PAPAS_FRITAS);
                entries.add(ModItem.REBANADA_PIZZA);
                entries.add(ModItem.GALLETA_RELLENA);
                entries.add(ModItem.DONA_GLASEADA);
                entries.add(ModItem.SOPA_MARUCHAN);
                entries.add(ModItem.CAFE_ANDATTI);
                entries.add(ModItem.REFRESCO_LATA);
                entries.add(ModItem.BROCHETA_ASADA);
                entries.add(ModItem.TACO_CARNE_ASADA);
                entries.add(ModItem.TACO_AL_PASTOR);
                entries.add(ModItem.TACO_DE_BIRRIA);
                entries.add(ModItem.TACO_DE_SUADERO);
                entries.add(ModItem.MANZANA_ESMERALDA);

                // Objetos, Llaves y Bloques de Dungeons, Aldeas, Exploración y Actos
                entries.add(ModBlocks.PALM_LOG);
                entries.add(ModBlocks.PALM_WOOD);
                entries.add(ModBlocks.STRIPPED_PALM_LOG);
                entries.add(ModBlocks.STRIPPED_PALM_WOOD);
                entries.add(ModBlocks.PALM_PLANKS);
                entries.add(ModBlocks.PALM_STAIRS);
                entries.add(ModBlocks.PALM_SLAB);
                entries.add(ModBlocks.PALM_FENCE);
                entries.add(ModBlocks.PALM_FENCE_GATE);
                entries.add(ModBlocks.PALM_DOOR);
                entries.add(ModBlocks.PALM_TRAPDOOR);
                entries.add(ModBlocks.PALM_PRESSURE_PLATE);
                entries.add(ModBlocks.PALM_BUTTON);
                entries.add(ModBlocks.PALM_LEAVES);
                entries.add(ModBlocks.PALM_SAPLING);
                entries.add(ModBlocks.COCONUT_BLOCK);

                entries.add(ModBlocks.MANGO_LOG);
                entries.add(ModBlocks.MANGO_WOOD);
                entries.add(ModBlocks.STRIPPED_MANGO_LOG);
                entries.add(ModBlocks.STRIPPED_MANGO_WOOD);
                entries.add(ModBlocks.MANGO_PLANKS);
                entries.add(ModBlocks.MANGO_STAIRS);
                entries.add(ModBlocks.MANGO_SLAB);
                entries.add(ModBlocks.MANGO_FENCE);
                entries.add(ModBlocks.MANGO_FENCE_GATE);
                entries.add(ModBlocks.MANGO_DOOR);
                entries.add(ModBlocks.MANGO_TRAPDOOR);
                entries.add(ModBlocks.MANGO_PRESSURE_PLATE);
                entries.add(ModBlocks.MANGO_BUTTON);
                entries.add(ModBlocks.MANGO_LEAVES);
                entries.add(ModBlocks.MANGO_SAPLING);

                entries.add(ModBlocks.BANANA_LOG);
                entries.add(ModBlocks.BANANA_WOOD);
                entries.add(ModBlocks.STRIPPED_BANANA_LOG);
                entries.add(ModBlocks.STRIPPED_BANANA_WOOD);
                entries.add(ModBlocks.BANANA_PLANKS);
                entries.add(ModBlocks.BANANA_STAIRS);
                entries.add(ModBlocks.BANANA_SLAB);
                entries.add(ModBlocks.BANANA_FENCE);
                entries.add(ModBlocks.BANANA_FENCE_GATE);
                entries.add(ModBlocks.BANANA_DOOR);
                entries.add(ModBlocks.BANANA_TRAPDOOR);
                entries.add(ModBlocks.BANANA_PRESSURE_PLATE);
                entries.add(ModBlocks.BANANA_BUTTON);
                entries.add(ModBlocks.BANANA_LEAVES);
                entries.add(ModBlocks.BANANA_SAPLING);

                entries.add(ModBlocks.AGUACATE_LOG);
                entries.add(ModBlocks.AGUACATE_WOOD);
                entries.add(ModBlocks.STRIPPED_AGUACATE_LOG);
                entries.add(ModBlocks.STRIPPED_AGUACATE_WOOD);
                entries.add(ModBlocks.AGUACATE_PLANKS);
                entries.add(ModBlocks.AGUACATE_STAIRS);
                entries.add(ModBlocks.AGUACATE_SLAB);
                entries.add(ModBlocks.AGUACATE_FENCE);
                entries.add(ModBlocks.AGUACATE_FENCE_GATE);
                entries.add(ModBlocks.AGUACATE_DOOR);
                entries.add(ModBlocks.AGUACATE_TRAPDOOR);
                entries.add(ModBlocks.AGUACATE_PRESSURE_PLATE);
                entries.add(ModBlocks.AGUACATE_BUTTON);
                entries.add(ModBlocks.AGUACATE_LEAVES);
                entries.add(ModBlocks.AGUACATE_SAPLING);
                entries.add(ModBlocks.BALIZA_TERRY);
                entries.add(ModBlocks.BRECHA_GLITCH);
                entries.add(ModBlocks.PRIME_MINISTER_CARTOGRAPHY_TABLE);
                entries.add(ModBlocks.VILLAGE_LIGHT_POLE);
                entries.add(ModBlocks.VILLAGE_LIGHT_POLE_TOP);
                entries.add(ModBlocks.JEFRI_MAILBOX);
                entries.add(ModItem.ARREST_WARRANT);
                entries.add(ModBlocks.PODCAST_CASSETTE);
                entries.add(ModBlocks.PODCAST_MICROPHONE);
                entries.add(ModItem.JOSE_TORRES_ACCORDION);
                entries.add(ModItem.TOALLA_KOTEX);
                entries.add(ModItem.ICE_BALL);
                entries.add(ModBlocks.WHITE_HOUSE_MAILBOX);
                entries.add(ModItem.GUN_PERMIT);
                entries.add(ModBlocks.AMLO_STATUE);
                entries.add(ModBlocks.CASILLA_ELECTORAL);
                entries.add(ModItem.CABECITA_DE_ALGODON);
                entries.add(ModItem.INE);
                entries.add(ModItem.BIENESTAR_CARD);
                entries.add(ModBlocks.CISTERNA_HATCH);
                entries.add(ModBlocks.FOREST_WALL_NOTICE);
                entries.add(ModBlocks.FOREST_GROUND_NOTICE);
                entries.add(ModItem.SOCCER_BALL);
                entries.add(ModItem.ABYSS_SCROLL);
                entries.add(ModItem.MOLOTOV_COCKTAIL);
                entries.add(ModItem.ABYSSAL_WATER_BOLT);
                entries.add(ModItem.BETITO_VOMIT);
                entries.add(ModBlocks.ANTI_GLITCH_BLOCK);
                entries.add(ModBlocks.ANTI_ERROR_CORE);
                entries.add(ModBlocks.ANTI_CORRUPTED_VOID);
                entries.add(ModBlocks.ANTI_FORCE_FIELD);
                entries.add(ModItem.DISCO_DE_PLATINO);
                entries.add(ModBlocks.DRAFTEA);
                entries.add(ModBlocks.RULETA_TODO_O_NADA);
                entries.add(ModBlocks.MESA_DRAFTEA_DIAZ);
                entries.add(ModBlocks.DEATH_MURAL);
                entries.add(ModItem.TONY_COIN);
                entries.add(ModBlocks.CASINO_LIGHT);
                entries.add(ModBlocks.DRAFTEA_LIGHT);
                entries.add(ModBlocks.CASINO_CHAIR);
                entries.add(ModBlocks.DJ_TURNTABLE);
                entries.add(ModBlocks.DJ_MIXER);
                entries.add(ModBlocks.DJ_CONTROLLER);
                entries.add(ModBlocks.OXXO_FOOD_SHELF);
                entries.add(ModBlocks.OXXO_COOLER);
                for (Block decor : ModBlocks.CASINO_DECOR) {
                    entries.add(decor);
                }

                // Huevos Generadores (Ordenados por Etapa)
                entries.add(ModItem.PIBBLE_SPAWN_EGG);
                entries.add(ModItem.VALII_UWU_SPAWN_EGG);
                entries.add(ModItem.ROQUE_SPAWN_EGG);
                entries.add(ModItem.CHURRUMAIS_SPAWN_EGG);
                entries.add(ModItem.ZIOX_SPAWN_EGG);
                entries.add(ModItem.CHARLIE_KIRK_ALLY_SPAWN_EGG);
                entries.add(ModItem.AMLO_ALLY_SPAWN_EGG);

                entries.add(ModItem.JEFRI_PENSTEIN_SPAWN_EGG);
                entries.add(ModItem.PI_DIDI_SPAWN_EGG);
                entries.add(ModItem.YOSTIN_BIBER_SPAWN_EGG);
                entries.add(ModItem.VITOR_JUGO_SPAWN_EGG);
                entries.add(ModItem.FER_OVILLA_SPAWN_EGG);
                entries.add(ModItem.VALENTINA_PRIETA_SPAWN_EGG);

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
                entries.add(ModItem.MADURO_SPAWN_EGG);
                entries.add(ModItem.CHAPITO_SPAWN_EGG);
                entries.add(ModItem.PI_DIDI_PRISIONERO_SPAWN_EGG);

                entries.add(ModItem.AMLO_SPAWN_EGG);
                entries.add(ModItem.CLAUDIA_SHEINBAUM_SPAWN_EGG);
                entries.add(ModItem.PALACIO_ABANDERADO_SPAWN_EGG);
                entries.add(ModItem.PALACIO_SERVIDOR_NACION_SPAWN_EGG);
                entries.add(ModItem.PALACIO_VOCERO_MANANERA_SPAWN_EGG);
                entries.add(ModItem.PALACIO_GRANADERO_SPAWN_EGG);

                entries.add(ModItem.DAMA_DEL_ABISMO_SPAWN_EGG);
                entries.add(ModItem.NINA_FUBOLITA_SPAWN_EGG);
                entries.add(ModItem.NINA_FUTBOLISTA_SPAWN_EGG);
                entries.add(ModItem.BETITO_SPAWN_EGG);
                entries.add(ModItem.CISTERNA_HOODED_MOLOTOV_SPAWN_EGG);
                entries.add(ModItem.CISTERNA_HOODED_SIGN_SPAWN_EGG);
                entries.add(ModItem.CISTERNA_HOODED_GAS_SPAWN_EGG);
                entries.add(ModItem.CISTERNA_HOODED_BLOATED_SPAWN_EGG);
                entries.add(ModItem.FEMINISTA_SPAWN_EGG);

                entries.add(ModItem.TONY_FASE1_SPAWN_EGG);
                entries.add(ModItem.TONY_FASE2_SPAWN_EGG);
                entries.add(ModItem.TONY_FASE3_SPAWN_EGG);
                entries.add(ModItem.HIPLER_SPAWN_EGG);
                entries.add(ModItem.CAJERO_OXXO_SPAWN_EGG);
                entries.add(ModItem.EL_TAQUERO_SPAWN_EGG);
                entries.add(ModItem.ANTI_LON_TERRY_SPAWN_EGG);
                entries.add(ModItem.END_WHALE_SPAWN_EGG);
            })
            .build();

    public static void registerItemGroups() {
        Prueba_no1.LOGGER.info("Registrando pestaña creativa para " + Prueba_no1.MOD_ID);
        Registry.register(Registries.ITEM_GROUP, SCARLET_GROUP_KEY, SCARLET_GROUP);
    }
}
