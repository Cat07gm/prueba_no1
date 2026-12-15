package pruebano1.modid.client.encyclopedia;

import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.Items;
import net.minecraft.potion.Potions;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.DropInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.EffectInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.EntityPreviewConfig;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.ObtainingMethod;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.SlotRef;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.StatInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.StructureFeatureInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.StructureStepInfo;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

import static pruebano1.modid.client.encyclopedia.EncyclopediaRegistry.buildConsumableEffects;
import static pruebano1.modid.client.encyclopedia.EncyclopediaRegistry.buildConsumableStats;
import static pruebano1.modid.client.encyclopedia.EncyclopediaRegistry.patternGrid;

public final class ExplorationEncyclopediaEntries {

    private ExplorationEncyclopediaEntries() {
    }

    public static void registerAll(List<EncyclopediaEntry> list) {
        registerProgressionAndStoryItems(list);
        registerTreesAndFlora(list);
        registerExplorationFoods(list);
        registerAdventureGear(list);
        registerExplorationEntities(list);
        registerExplorationStructures(list);
    }

    private static void registerProgressionAndStoryItems(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("teclatotem", "Teclatotem")
                .type("Tótem Mecánico · Etapa IV")
                .category(EncyclopediaCategory.TOTEMS)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.TECLATOTEM)
                .description("Teclado gamer legendario forjado en forma de tótem. Dice la leyenda que era el teclado que le faltaba a Lon Terry... Y NO JALÓ. Al salvarte de un golpe mortal recupera el 35 por ciento de tu vida máxima (mínimo 5 corazones), otorga diez corazones dorados por 40 seg y activa Regeneración II, Resistencia II, Fuerza I y Velocidad I.")
                .mystery(
                        "Un teclado mecánico dorado extraviado en La Casa Blanca y en El Palacio Nacional... Y NO JALÓ.",
                        "Busca en los cofres de La Casa Blanca (4 asegurados) o derrota a AMLO o a Claudia Sheinbaum en El Palacio Nacional."
                )
                .stats(
                        new StatInfo("Curación al activar", "35% vida máx. (mín. 5 corazones)", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Escudo extra", "10 corazones dorados (40s)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Referencia", "El teclado de Lon Terry... Y NO JALÓ", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .effectsSupplier(() -> EncyclopediaRegistry.buildDeathProtectionEffects(ModItem.TECLATOTEM, List.of(
                        new EffectInfo("Protección Tecladazo", "Evita la muerte desde las manos o el bolsillo y aplica Regeneración II (55s), Resistencia II (18s), Fuerza I (30s) y Velocidad I (30s).", EncyclopediaEntry.GOLD_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Casa Blanca (Etapa III) y Palacio Nacional (Etapa IV)",
                        SlotRef.link(ModItem.TECLATOTEM, "casa_blanca"),
                        "Hay 4 ejemplares asegurados repartidos en los cofres de La Casa Blanca. También lo sueltan AMLO en el Zócalo y Claudia Sheinbaum al caer en el Patio Central."
                ))
                .related("palacio_nacional", "Ver El Palacio Nacional")
                .keywords("teclatotem totem teclado lon terry no jalo casa blanca cofres etapa 3 palacio nacional amlo claudia etapa 4")
                .build());

        list.add(EncyclopediaEntry.builder("expediente_cifrado_mazi", "Expediente Cifrado Mazi")
                .type("Objeto de Historia · Acto 1")
                .category(EncyclopediaCategory.MISC)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.EXPEDIENTE_CIFRADO_MAZI)
                .description("Carpeta con coordenadas encriptadas de las rutas hacia Isla Penstein. Entrégaselo a Guardia Tony en Draftea para abrir el rastro de la Etapa I.")
                .mystery(
                        "Documentos militares robados de las bases mazis.",
                        "Asalta cofres de las Bases Militares Mazis o derrota a Hipler."
                )
                .obtaining(ObtainingMethod.info(
                        "Bases Militares Mazis",
                        SlotRef.link(ModBlocks.MERCANCIA, "mazi_military_bases"),
                        "Aparece garantizado en cofres de mando/bóveda de Bases Militares Mazis y también lo suelta Hipler."
                ))
                .related("mazi_military_bases", "Ver Bases Militares Mazis")
                .keywords("expediente cifrado mazi acto 1 guardia tony isla penstein")
                .build());

        list.add(EncyclopediaEntry.builder("baliza_terry", "Baliza Rastreadora de Terry")
                .type("Bloque de Historia · Acto 2")
                .category(EncyclopediaCategory.BLOCKS, EncyclopediaCategory.MISC)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.BALIZA_TERRY)
                .description("Antena de triangulación dimensional. Debe armarse en terreno abierto a más de 80 bloques del Lobby y de Draftea, encima de una base 3x3 de Bloques de Escarlata. Al activarse despeja la interferencia del Efecto Terry, escanea rumbo y clima de la anomalía y destraba el mapa de Etapa II con Netanyahu.")
                .mystery(
                        "Antena para romper la interferencia del Efecto Terry y ubicar el segundo sello.",
                        "Craftea la Baliza al entrar al Acto 2 tras rescatar a Ziox."
                )
                .stats(
                        new StatInfo("Base requerida", "3x3 de Bloques de Escarlata", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Distancia", "+80 bloques de Lobby/Draftea", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("QCQ", "QSQ", "IRI",
                                'Q', SlotRef.of(Items.QUARTZ),
                                'C', SlotRef.of(Items.COMPASS),
                                'S', SlotRef.link(ModBlocks.SCARLET_BLOCK, "scarlet_ingot"),
                                'I', SlotRef.of(Items.COPPER_INGOT),
                                'R', SlotRef.of(Items.REDSTONE_BLOCK)),
                        SlotRef.of(ModBlocks.BALIZA_TERRY),
                        "Colócala en campo abierto lejos del Lobby sobre la base 3x3 de Bloques de Escarlata y presiona clic derecho encima."
                ))
                .keywords("baliza terry antena triangulacion interferencia acto 2 jose torres base 3x3")
                .build());

        list.add(EncyclopediaEntry.builder("credencial_diplomatica", "Credencial Diplomática Mazi")
                .type("Objeto de Historia · Acto 2")
                .category(EncyclopediaCategory.MISC)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.CREDENCIAL_DIPLOMATICA)
                .description("Pase confidencial que usaban los enlaces mazis para cruzar hacia La Casa Blanca. Llévasela a Ziox en la Torre del Lobby para habilitar la Etapa III.")
                .mystery(
                        "Identificación encriptada en manos de mandos mazis.",
                        "Derrota a Hipler o saquea la bóveda de una Base Militar Mazi."
                )
                .obtaining(ObtainingMethod.info(
                        "Hipler o Bóvedas Mazis",
                        SlotRef.link(ModItem.HIPLER_SPAWN_EGG, "entity_hipler"),
                        "Drop garantizado de Hipler y botín raro en cofres de bóveda de Bases Militares Mazis."
                ))
                .keywords("credencial diplomatica mazi ziox acto 2 casa blanca hipler")
                .build());

        list.add(EncyclopediaEntry.builder("brecha_glitch", "Brecha Glitch")
                .type("Bloque de Historia · Acto 4")
                .category(EncyclopediaCategory.BLOCKS, EncyclopediaCategory.MISC)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.BRECHA_GLITCH)
                .description("Fisura inestable provocada por Anti Lon Terry. Colócala lejos del Lobby/Draftea y actívala 4 veces para limpiar las oleadas de Anomalías Glitch antes de entrar a Zona Anti.")
                .mystery(
                        "Grieta dimensional morada que suelta oleadas corruptas.",
                        "Se consigue o craftea en el Acto 5 tras vencer a Debani en La Cisterna."
                )
                .stats(
                        new StatInfo("Objetivo", "Sellar 4 Brechas (0/4)", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Requisito", "Eliminar la oleada corrupta", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("AEA", "ECE", "AEA",
                                'A', SlotRef.of(Items.AMETHYST_SHARD),
                                'E', SlotRef.of(Items.ENDER_PEARL),
                                'C', SlotRef.of(Items.CRYING_OBSIDIAN)),
                        SlotRef.of(ModBlocks.BRECHA_GLITCH),
                        "Colócala en zona libre (+56m de hubs) y haz clic derecho para abrir la oleada."
                ))
                .keywords("brecha glitch grieta acto 4 zona anti anti lon terry")
                .build());

        list.add(EncyclopediaEntry.builder("kit_tuneo_moto", "Kit de Tuneo para Moto")
                .type("Misión Secundaria · Roque")
                .category(EncyclopediaCategory.MISC)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.KIT_TUNEO_MOTO)
                .description("Caja de refacciones cromadas, bujías y escape deportivo. Entrégale 2 kits a Roque en la Torre del Lobby (después de su misión inicial) para que tunee al equipo con un bono permanente de movilidad.")
                .mystery(
                        "Repuestos de alto rendimiento que Roque necesita para su moto.",
                        "Encuéntralos en Taquerías Urbanas o en el Lounge Bar de Tony en Draftea."
                )
                .obtaining(ObtainingMethod.info(
                        "Taquería / Draftea",
                        SlotRef.link(ModItem.KIT_TUNEO_MOTO, "taqueria_urbana"),
                        "Botín ocasional en Taquería Urbana y a la venta por Tony Coins en el Bar de Draftea."
                ))
                .keywords("kit tuneo moto roque mision secundaria taqueria draftea")
                .build());
    }

    private static void registerTreesAndFlora(List<EncyclopediaEntry> list) {
        addExploreBlock(list, "palm_log", "Tronco de Palmera", ModBlocks.PALM_LOG,
                "Tronco tropical de palmeras costeras. Se puede descortezar con hacha y usar como cualquier tronco vanilla.",
                "Se genera de forma natural en playas, costas y oasis del Overworld.",
                "palmera tronco madera exploracion");
        addExploreBlock(list, "palm_planks", "Tablones de Palmera", ModBlocks.PALM_PLANKS,
                "Tablones tropicales dorados compatibles con cualquier crafteo de madera (mesas, cofres, escaleras, vallas, puertas y más).",
                "Craftéalos con 1 Tronco o Leño de Palmera en cualquier mesa o inventario.",
                "palmera tablones madera escaleras losas puertas exploracion");
        addExploreBlock(list, "palm_leaves", "Hojas de Palmera", ModBlocks.PALM_LEAVES,
                "Follaje arqueado que forma el penacho de las palmeras tropicales.",
                "Al romperse puede soltar brotes de palmera y Agua de Coco.",
                "palmera hojas follaje exploracion");
        addExploreBlock(list, "palm_sapling", "Brote de Palmera", ModBlocks.PALM_SAPLING,
                "Plántalo sobre arena o pasto para hacer crecer tu propia palmera.",
                "Cae al romper o podar Hojas de Palmera.",
                "palmera brote sapling exploracion");
        addExploreBlock(list, "coconut_block", "Coco Colgante", ModBlocks.COCONUT_BLOCK,
                "Coco fresco que cuelga bajo las hojas de palmera. Rómpelo para beber Agua de Coco.",
                "Crece naturalmente debajo de la copa de las Palmeras.",
                "coco palmera bloque fruta exploracion");
        addExploreBlock(list, "mango_log", "Tronco de Mango", ModBlocks.MANGO_LOG,
                "Tronco cálido de corteza oscura de los árboles de mango. Admite descortezado, leños y carbón vegetal.",
                "Tala árboles frutales de Mango en selvas, sabanas o huertos cultivados.",
                "mango tronco madera exploracion");
        addExploreBlock(list, "mango_planks", "Tablones de Mango", ModBlocks.MANGO_PLANKS,
                "Madera ámbar-canela con todas las variantes constructivas vanilla y compatible con cualquier receta de madera.",
                "Craftéalos a partir de Troncos o Leños de Mango.",
                "mango tablones madera escaleras puertas exploracion");
        addExploreBlock(list, "mango_leaves", "Hojas de Árbol de Mango", ModBlocks.MANGO_LEAVES,
                "Follaje denso de árboles frutales de mango repartidos por selvas y sabanas.",
                "Suelta Mangos maduros y brotes frutales al romperse.",
                "mango arbol hojas exploracion");
        addExploreBlock(list, "mango_sapling", "Brote de Mango", ModBlocks.MANGO_SAPLING,
                "Semilla frutal para cultivar un árbol de Mango en tu base.",
                "Se obtiene de Hojas de Árbol de Mango.",
                "mango brote sapling exploracion");
        addExploreBlock(list, "banana_log", "Tronco de Platanero", ModBlocks.BANANA_LOG,
                "Pseudotallo fibroso verde oliva de los plataneros. Funciona igual que cualquier tronco vanilla.",
                "Tala Plataneros generados en zonas cálidas o cultivados con brotes.",
                "banana platanero tronco madera exploracion");
        addExploreBlock(list, "banana_planks", "Tablones de Platanero", ModBlocks.BANANA_PLANKS,
                "Tablones claros color crema-salvia compatibles con todos los crafteos de madera y variantes arquitectónicas.",
                "Craftéalos con Troncos o Leños de Platanero.",
                "banana platanero tablones madera escaleras puertas exploracion");
        addExploreBlock(list, "banana_leaves", "Hojas de Platanero", ModBlocks.BANANA_LEAVES,
                "Hojas largas y anchas de árboles de plátano en zonas cálidas.",
                "Suelta Bananas frescas y brotes de platanero.",
                "banana platanero hojas exploracion");
        addExploreBlock(list, "banana_sapling", "Brote de Platanero", ModBlocks.BANANA_SAPLING,
                "Cultiva tu propio platanero infinito cerca del huerto.",
                "Se obtiene al romper Hojas de Platanero.",
                "banana brote sapling exploracion");
        addExploreBlock(list, "aguacate_log", "Tronco de Aguacate", ModBlocks.AGUACATE_LOG,
                "Tronco robusto de corteza ceniza-oliva de los árboles de aguacate y limón.",
                "Tala árboles de Aguacate en llanuras, bosques templados o tu propio huerto.",
                "aguacate tronco madera exploracion");
        addExploreBlock(list, "aguacate_planks", "Tablones de Aguacate", ModBlocks.AGUACATE_PLANKS,
                "Madera nogal tostado estilo hacienda con todas sus variantes y compatibilidad universal de crafteo.",
                "Craftéalos con Troncos o Leños de Aguacate.",
                "aguacate tablones madera escaleras puertas exploracion");
        addExploreBlock(list, "aguacate_leaves", "Hojas de Aguacate y Limón", ModBlocks.AGUACATE_LEAVES,
                "Árbol frutal híbrido de llanuras y bosques que da tanto aguacates como limones.",
                "Suelta Aguacates, Limones y brotes para reforestar.",
                "aguacate limon hojas arbol exploracion");
        addExploreBlock(list, "aguacate_sapling", "Brote de Aguacate", ModBlocks.AGUACATE_SAPLING,
                "Brote cítrico-tropical para plantar árboles de aguacate y limón.",
                "Cae al romper Hojas de Aguacate y Limón.",
                "aguacate limon brote sapling exploracion");
        addExploreBlock(list, "oxxo_food_shelf", "Estante de Comida OXXO", ModBlocks.OXXO_FOOD_SHELF,
                "Anaquel comercial de las tiendas OXXO con 27 ranuras de almacenamiento. 1 de cada 4 estantes aparece surtido con botanas, pan y suministros.",
                "Se genera en los pasillos de las Tiendas OXXO o se rompe para recogerlo.",
                "oxxo estante comida cofre almacenamiento exploracion");
        addExploreBlock(list, "oxxo_cooler", "Enfriador del OXXO", ModBlocks.OXXO_COOLER,
                "Refrigerador iluminado de doble puerta que funciona como cofre. 1 de cada 4 enfriadores contiene bebidas frías y víveres de tienda.",
                "Se encuentra junto a las paredes laterales y traseras de las Tiendas OXXO.",
                "oxxo enfriador refrigerador bebida cofre exploracion");
    }

    private static void registerExplorationFoods(List<EncyclopediaEntry> list) {
        addExploreFood(list, "agua_de_coco", "Agua de Coco", ModItem.AGUA_DE_COCO, EncyclopediaRarity.COMMON,
                "Bebida refrescante sacada directo de los cocos de palmera. Hidrata y activa Regeneración breve.",
                "Rompe Cocos Colgantes en palmeras o búscala en Taquerías Urbanas.",
                "agua coco bebida refresco exploracion");
        addExploreFood(list, "aguacate", "Aguacate", ModItem.AGUACATE, EncyclopediaRarity.COMMON,
                "Oro verde cremoso cosechado de árboles frutales. Recupera bastante hambre y saturación.",
                "Rompe Hojas de Aguacate o saquéalo de Taquerías Urbanas.",
                "aguacate fruta guacamole exploracion");
        addExploreFood(list, "limon", "Limón", ModItem.LIMON, EncyclopediaRarity.COMMON,
                "Cítrico ácido que despeja la mente y te da un arranque breve de Velocidad I.",
                "Cosecha Hojas de Aguacate y Limón o encuéntralo en Taquerías.",
                "limon citrico velocidad fruta exploracion");
        addExploreFood(list, "hotdog_vikingo", "Hotdog Vikingo del OXXO", ModItem.HOTDOG_VIKINGO, EncyclopediaRarity.UNCOMMON,
                "El clásico vikingo de rodillos con todo. Llena muchísimo en exploraciones largas.",
                ObtainingMethod.shapeless(
                        "Mesa de Crafteo / OXXO",
                        List.of(SlotRef.of(Items.BREAD), SlotRef.of(Items.COOKED_PORKCHOP), SlotRef.link(ModItem.LIMON, "limon")),
                        SlotRef.of(ModItem.HOTDOG_VIKINGO, 2),
                        "Craftéalo con pan, chuleta cocinada y limón, o cómpralo al Cajero del OXXO y en cofres de tienda."
                ),
                "hotdog vikingo oxxo comida exploracion crafteo");
        addExploreFood(list, "papas_fritas", "Papas Fritas", ModItem.PAPAS_FRITAS, EncyclopediaRarity.COMMON,
                "Bolsa crujiente ideal para aguantar caminatas sin frenarte.",
                ObtainingMethod.shapeless(
                        "Mesa de Crafteo / OXXO",
                        List.of(SlotRef.of(Items.BAKED_POTATO), SlotRef.of(Items.BAKED_POTATO), SlotRef.of(Items.PAPER)),
                        SlotRef.of(ModItem.PAPAS_FRITAS, 2),
                        "Prepáralas en mesa con 2 papas cocidas y papel, o encuéntralas en tiendas OXXO y Taquerías Urbanas."
                ),
                "papas fritas botana oxxo exploracion crafteo");
        addExploreFood(list, "rebanada_pizza", "Rebanada de Pizza", ModItem.REBANADA_PIZZA, EncyclopediaRarity.COMMON,
                "Rebanada recalentada pero sabrosa, buena fuente rápida de energía.",
                ObtainingMethod.shaped(
                        "Mesa de Crafteo / OXXO",
                        patternGrid("RMR", "WWW", "   ",
                                'R', SlotRef.of(Items.BEETROOT),
                                'M', SlotRef.of(Items.COOKED_PORKCHOP),
                                'W', SlotRef.of(Items.WHEAT)),
                        SlotRef.of(ModItem.REBANADA_PIZZA, 3),
                        "Prepárala en mesa con trigo, remolacha y chuleta cocinada, o cómprala en tiendas OXXO."
                ),
                "pizza rebanada comida oxxo exploracion crafteo");
        addExploreFood(list, "galleta_rellena", "Galleta Rellena", ModItem.GALLETA_RELLENA, EncyclopediaRarity.COMMON,
                "Paquete de galletas dulces perfecto para apilar en la mochila.",
                ObtainingMethod.shaped(
                        "Mesa de Crafteo / OXXO",
                        patternGrid("WCW", " S ", "   ",
                                'W', SlotRef.of(Items.WHEAT),
                                'C', SlotRef.of(Items.COCOA_BEANS),
                                'S', SlotRef.of(Items.SUGAR)),
                        SlotRef.of(ModItem.GALLETA_RELLENA, 4),
                        "Hornea paquetes en mesa con trigo, cacao y azúcar, o cómpralos en el OXXO."
                ),
                "galleta dulce oxxo exploracion crafteo");
        addExploreFood(list, "dona_glaseada", "Dona Glaseada", ModItem.DONA_GLASEADA, EncyclopediaRarity.UNCOMMON,
                "Azúcar pura que otorga Prisa I durante 15 segundos para minar más rápido.",
                ObtainingMethod.shaped(
                        "Mesa de Crafteo / OXXO",
                        patternGrid(" S ", "WEW", " W ",
                                'S', SlotRef.of(Items.SUGAR),
                                'W', SlotRef.of(Items.WHEAT),
                                'E', SlotRef.of(Items.EGG)),
                        SlotRef.of(ModItem.DONA_GLASEADA, 2),
                        "Prepárala en mesa con trigo, azúcar y huevo, o consíguela con el Cajero del OXXO."
                ),
                "dona prisa dulce oxxo exploracion crafteo");
        addExploreFood(list, "sopa_maruchan", "Sopa Maruchan Preparada", ModItem.SOPA_MARUCHAN, EncyclopediaRarity.UNCOMMON,
                "Vasito caliente recién salido del microondas del OXXO. Incluye Regeneración I por 4 segundos.",
                ObtainingMethod.shapeless(
                        "Mesa de Crafteo / OXXO",
                        List.of(SlotRef.of(Items.BOWL), SlotRef.of(Items.WHEAT), SlotRef.of(Items.COOKED_CHICKEN), SlotRef.link(ModItem.LIMON, "limon")),
                        SlotRef.of(ModItem.SOPA_MARUCHAN, 1),
                        "Prepárala en mesa con cuenco, trigo, pollo cocinado y limón, o cómprala en OXXO y Lounge Bar."
                ),
                "maruchan sopa vaso oxxo comida exploracion crafteo");
        addExploreFood(list, "cafe_andatti", "Café Andatti", ModItem.CAFE_ANDATTI, EncyclopediaRarity.UNCOMMON,
                "Café cargado de gasolinera que quita el sueño al instante: Prisa II, Velocidad I y Visión Nocturna por 30 segundos.",
                ObtainingMethod.shapeless(
                        "Mesa de Crafteo / OXXO",
                        List.of(SlotRef.of(Items.GLASS_BOTTLE), SlotRef.of(Items.COCOA_BEANS), SlotRef.of(Items.COCOA_BEANS), SlotRef.of(Items.SUGAR), SlotRef.of(Items.GLOWSTONE_DUST)),
                        SlotRef.of(ModItem.CAFE_ANDATTI, 1),
                        "Prepáralo en mesa con frasco, cacao, azúcar y polvo luminoso, o cómpralo al Cajero del OXXO y en Draftea."
                ),
                "cafe andatti bebida oxxo prisa velocidad vision nocturna crafteo");
        addExploreFood(list, "refresco_lata", "Refresco en Lata", ModItem.REFRESCO_LATA, EncyclopediaRarity.COMMON,
                "Lata bien fría que mete Velocidad I durante 25 segundos.",
                ObtainingMethod.shaped(
                        "Mesa de Crafteo / OXXO",
                        patternGrid(" N ", "SLB", " N ",
                                'N', SlotRef.of(Items.IRON_NUGGET),
                                'S', SlotRef.of(Items.SUGAR),
                                'L', SlotRef.link(ModItem.LIMON, "limon"),
                                'B', SlotRef.of(Items.SWEET_BERRIES)),
                        SlotRef.of(ModItem.REFRESCO_LATA, 2),
                        "Prepáralo en mesa o encuéntralo en tiendas OXXO y Taquerías."
                ),
                "refresco soda lata bebida oxxo exploracion crafteo");
        addExploreFood(list, "brocheta_asada", "Brocheta Asada", ModItem.BROCHETA_ASADA, EncyclopediaRarity.UNCOMMON,
                "Carne y verdura al carbón directo del asador urbano. Muy nutritiva.",
                ObtainingMethod.shaped(
                        "Mesa de Crafteo / Taquería",
                        patternGrid("  A", " C ", "S  ",
                                'A', SlotRef.link(ModItem.AGUACATE, "aguacate"),
                                'C', SlotRef.of(Items.COOKED_BEEF),
                                'S', SlotRef.of(Items.STICK)),
                        SlotRef.of(ModItem.BROCHETA_ASADA, 2),
                        "Prepárala en mesa con palo, filete y aguacate, o encuéntrala en la Taquería Urbana y el Bar."
                ),
                "brocheta carne taqueria comida exploracion crafteo");
        addExploreFood(list, "taco_carne_asada", "Taco de Carne Asada", ModItem.TACO_CARNE_ASADA, EncyclopediaRarity.RARE,
                "Orden con cilantro, cebolla y limón que levanta a cualquiera: da Fuerza I durante 20 segundos.",
                ObtainingMethod.shapeless(
                        "Mesa de Crafteo / El Taquero",
                        List.of(SlotRef.of(Items.WHEAT), SlotRef.of(Items.WHEAT), SlotRef.of(Items.COOKED_BEEF), SlotRef.link(ModItem.AGUACATE, "aguacate"), SlotRef.link(ModItem.LIMON, "limon")),
                        SlotRef.of(ModItem.TACO_CARNE_ASADA, 1),
                        "Craftea 1 taco casero con trigo, filete cocido, aguacate y limón (o 4 usando un Kilo de Tortillas). También los vende El Taquero en Taquerías."
                ),
                "taco carne asada fuerza taqueria comida exploracion crafteo");
        addExploreFood(list, "taco_al_pastor", "Taco al Pastor", ModItem.TACO_AL_PASTOR, EncyclopediaRarity.RARE,
                "Taco al trompo con adobo y piña que acelera tu paso: otorga Velocidad I y Prisa Minera I durante 25 segundos.",
                ObtainingMethod.shapeless(
                        "Mesa de Crafteo / El Taquero",
                        List.of(SlotRef.of(Items.WHEAT), SlotRef.of(Items.WHEAT), SlotRef.of(Items.COOKED_PORKCHOP), SlotRef.link(ModItem.LIMON, "limon"), SlotRef.of(Items.SWEET_BERRIES)),
                        SlotRef.of(ModItem.TACO_AL_PASTOR, 1),
                        "Craftéalo con trigo (o Kilo de Tortillas para x4), chuleta cocida, limón y bayas dulces, o cómpralo a El Taquero."
                ),
                "taco pastor velocidad prisa piña trompo taqueria comida crafteo");
        addExploreFood(list, "taco_de_birria", "Taco de Birria", ModItem.TACO_DE_BIRRIA, EncyclopediaRarity.RARE,
                "Taco dorado sumergido en consomé especiado: otorga Regeneración I (12 s) y Resistencia I (20 s).",
                ObtainingMethod.shapeless(
                        "Mesa de Crafteo / El Taquero",
                        List.of(SlotRef.of(Items.WHEAT), SlotRef.of(Items.WHEAT), SlotRef.of(Items.COOKED_MUTTON), SlotRef.link(ModItem.LIMON, "limon"), SlotRef.of(Items.CARROT)),
                        SlotRef.of(ModItem.TACO_DE_BIRRIA, 1),
                        "Craftéalo con trigo (o Kilo de Tortillas para x4), cordero cocido, limón y zanahoria, o cómpralo a El Taquero."
                ),
                "taco birria regeneracion resistencia consome taqueria comida crafteo");
        addExploreFood(list, "taco_de_suadero", "Taco de Suadero", ModItem.TACO_DE_SUADERO, EncyclopediaRarity.RARE,
                "Suadero suave de comal con doble carne: otorga Absorción I (30 s) y Fuerza I (15 s).",
                ObtainingMethod.shapeless(
                        "Mesa de Crafteo / El Taquero",
                        List.of(SlotRef.of(Items.WHEAT), SlotRef.of(Items.WHEAT), SlotRef.of(Items.COOKED_BEEF), SlotRef.of(Items.COOKED_PORKCHOP), SlotRef.link(ModItem.LIMON, "limon")),
                        SlotRef.of(ModItem.TACO_DE_SUADERO, 1),
                        "Craftéalo con trigo (o Kilo de Tortillas para x4), filete cocido, chuleta cocida y limón, o cómpralo a El Taquero."
                ),
                "taco suadero absorcion fuerza taqueria comida crafteo");
        addExploreFood(list, "manzana_esmeralda", "Manzana Esmeralda", ModItem.MANZANA_ESMERALDA, EncyclopediaRarity.RARE,
                "Fruta cristalina rarísima encontrada entre reservas de lujo: otorga Regeneración II, Absorción II y Suerte I prolongada.",
                ObtainingMethod.info(
                        "Premio Muy Raro de Draftea",
                        SlotRef.link(ModBlocks.DRAFTEA, "draftea"),
                        "Premio muy raro en las Máquinas Draftea y en apuestas altas de la Mesa Draftea Diaz (retirada de comercios)."
                ),
                "manzana esmeralda fruta suerte absorcion draftea premio raro exploracion");
    }

    private static void registerAdventureGear(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("botiquin_tactico", "Botiquín del Fri Fayer")
                .type("Equipo Útil · Curación Comestible")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.TOOLS)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.BOTIQUIN_TACTICO)
                .description("Ración médica de emergencia que debe comerse para hacer efecto: al terminar de consumirla restaura 5 corazones de manera instantánea sin subir nada de comida ni saturación.")
                .mystery(
                        "Suministro médico portátil usado por Los MoMos en incursiones.",
                        "Craftéalo con lana blanca y melón reluciente, o gánalo en Máquinas Draftea y Bases Mazis."
                )
                .stats(
                        new StatInfo("Curación inmediata", "5 corazones", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Nutrición", "0 (solo cura vida)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Recarga", "6 segundos", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo / Draftea",
                        patternGrid(" W ", "WGW", " W ",
                                'W', SlotRef.of(Items.WHITE_WOOL),
                                'G', SlotRef.of(Items.GLISTERING_MELON_SLICE)),
                        SlotRef.of(ModItem.BOTIQUIN_TACTICO, 1),
                        "Craftéalo en mesa, búscalo en Bases Mazis o gánalo como premio muy raro en Máquinas Draftea."
                ))
                .related("draftea", "Ver Máquina Draftea")
                .keywords("botiquin del fri fayer fri fayer curacion vida emergencia draftea exploracion")
                .build());

        list.add(EncyclopediaEntry.builder("capsula_retorno", "Cápsula de Retorno")
                .type("Equipo Útil · Teletransporte Seguro")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.TOOLS)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.CAPSULA_RETORNO)
                .description("Dispositivo compacto de regreso rápido. Úsalo en cualquier situación para volver directo a tu cama o punto de reaparición (o al spawn del Overworld) con partículas seguras.")
                .mystery(
                        "Cápsula de extracción rápida cuando la expedición se sale de control.",
                        "Consíguela como premio muy raro en Máquinas Draftea o analízala con la Lupa."
                )
                .stats(
                        new StatInfo("Destino", "Tu cama o Spawn", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Recarga", "12 segundos")
                )
                .obtaining(ObtainingMethod.info(
                        "Máquinas Draftea (Muy Raro)",
                        SlotRef.link(ModBlocks.DRAFTEA, "draftea"),
                        "Premio muy raro en las Máquinas Draftea y Mesa Draftea Diaz (o recompensa especial de misión y Caja Misteriosa)."
                ))
                .related("draftea", "Ver Máquina Draftea")
                .keywords("capsula retorno volver cama spawn teletransporte draftea exploracion")
                .build());

        list.add(EncyclopediaEntry.builder("corazon_de_piedra", "Corazón de Piedra")
                .type("Tótem de Escape · Subterráneo")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.TOOLS)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.CORAZON_DE_PIEDRA)
                .description("Reliquia tallada en roca viva con núcleo de curación instantánea. En lugar de esperar un golpe letal, se consume al bajar a 3 corazones o menos mientras lo llevas en mano o en el bolsillo de tótem, elevándote al bloque más superior de tu posición.")
                .mystery(
                        "Tótem pensado para escapar con vida de minas y cuevas cuando te quedan pocos corazones.",
                        "Encuéntralo en cofres de estructuras subterráneas, craftéalo o analízalo con la Lupa."
                )
                .stats(
                        new StatInfo("Activación", "≤ 3 corazones de vida", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Efecto", "Teletransporta a la superficie", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Resguardo", "Resistencia II y Reg. II breves", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .obtaining(
                        ObtainingMethod.shaped(
                                "Mesa de Crafteo",
                                patternGrid("SSS", "SPS", "SSS",
                                        'S', SlotRef.of(Items.STONE),
                                        'P', new SlotRef(() -> PotionContentsComponent.createStack(Items.POTION, Potions.HEALING), null)),
                                SlotRef.of(ModItem.CORAZON_DE_PIEDRA),
                                "Rodea una Poción de Curación Instantánea (I o II) con 8 bloques de Piedra."
                        ),
                        ObtainingMethod.info(
                                "Cofres de Estructuras Subterráneas",
                                SlotRef.of(Items.CHEST),
                                "Aparece en cofres de Minas Abandonadas, Mazmorras, Fortalezas, Ciudades Antiguas, Cámaras de Prueba, Igloo, Tesoros Enterrados y La Cisterna."
                        )
                )
                .related("lontotem", "Ver Lontotem")
                .keywords("corazon de piedra totem minas cuevas superficie escape curacion instantanea")
                .build());

        list.add(EncyclopediaEntry.builder("gancho_impulso", "Gancho de Impulso")
                .type("Equipo Útil · Movilidad")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.TOOLS)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.GANCHO_IMPULSO)
                .description("Propulsor táctico de 64 usos que lanza a Los MoMos hacia donde apunten y amortigua parte del aterrizaje. Brilla muchísimo cruzando acantilados o cubos del End.")
                .mystery(
                        "Herramienta de impulso rápido que salva saltos difíciles.",
                        "Gánalo como premio muy raro en las Máquinas Draftea y escanéalo con la Lupa."
                )
                .stats(
                        new StatInfo("Durabilidad", "64 usos", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Recarga", "2.5 segundos", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Máquinas Draftea (Muy Raro)",
                        SlotRef.link(ModBlocks.DRAFTEA, "draftea"),
                        "Premio muy raro de las Máquinas Draftea y Mesa Draftea Diaz (ya no se vende en tiendas ni sale en puestos de comida)."
                ))
                .related("draftea", "Ver Máquina Draftea")
                .keywords("gancho impulso dash movilidad draftea exploracion")
                .build());

        list.add(EncyclopediaEntry.builder("radar_estructuras", "Radar de Estructuras")
                .type("Equipo Útil · Escáner de Campo")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.TOOLS)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.RADAR_ESTRUCTURAS)
                .description("Escáner de corto-mediano alcance con 3 usos (Shift + clic derecho para cambiar modo): detecta Tiendas OXXO / Taquerías, Bases Militares Mazis o Aldeas Israelitas y te marca distancia y punto cardinal en el chat.")
                .mystery(
                        "Brújula electrónica para no perder horas buscando estructuras.",
                        "Premio muy raro en las Máquinas Draftea o entregado por Pibble en la historia."
                )
                .stats(
                        new StatInfo("Durabilidad", "3 usos", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Cambiar modo", "Shift + clic derecho", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Objetivos", "OXXO/Taquería, Base Mazi o Aldeas", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Máquinas Draftea / Historia",
                        SlotRef.link(ModBlocks.DRAFTEA, "draftea"),
                        "Premio muy raro de las Máquinas Draftea y Mesa Draftea Diaz; también lo entrega Pibble en el Acto 1."
                ))
                .related("draftea", "Ver Máquina Draftea")
                .keywords("radar estructuras escaner oxxo taqueria mazi draftea exploracion")
                .build());

        list.add(EncyclopediaEntry.builder("caja_misteriosa_draftea", "Caja Misteriosa Draftea")
                .type("Suministro · Botín Sorpresa")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.MISC)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.CAJA_MISTERIOSA_DRAFTEA)
                .description("Caja sellada del casino llena de sorpresas útiles para la aventura: suelta lingotes según tu etapa, comidas y una pequeña posibilidad de equipo táctico.")
                .mystery(
                        "Caja dorada sellada con recompensas sorpresa de Draftea.",
                        "Gánala en Misiones Diarias o contratos sociales y ábrela tras usar la Lupa."
                )
                .obtaining(ObtainingMethod.info(
                        "Contratos / Misiones Diarias",
                        SlotRef.link(ModItem.TONY_COIN, "entity_tony_fase1"),
                        "Se consigue completando encargos sociales en Draftea (Shift + clic con Tony) o Misiones Diarias."
                ))
                .keywords("caja misteriosa draftea recompensa loot misiones exploracion")
                .build());
    }

    private static void registerExplorationEntities(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("entity_cajero_oxxo", "Cajero del OXXO")
                .type("Comerciante · OXXO")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.ENTITIES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.CAJERO_OXXO_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(() -> ModEntities.CAJERO_OXXO, 46.0F, 12.5F, 0.98F, 22.0F, 6.0F, false))
                .description("Empleado de turno nocturno que nunca cierra la segunda caja... bueno, a veces sí. Vende Café Andatti, Maruchan, Hotdogs Vikingo, botanas, pan y suministros básicos, además de cambiar Esmeraldas por Tony Coins.")
                .mystery(
                        "Atiende el mostrador de las tiendas OXXO repartidas por el mundo.",
                        "Acércate a una Tienda OXXO y escanea al cajero con la Lupa."
                )
                .obtaining(ObtainingMethod.info(
                        "Tiendas OXXO",
                        SlotRef.link(ModItem.CAFE_ANDATTI, "oxxo_store"),
                        "Aparece dentro de cada Tienda OXXO."
                ))
                .related("oxxo_store", "Ver Tienda OXXO")
                .keywords("cajero oxxo tienda comerciante trade cafe andatti exploracion")
                .build());

        list.add(EncyclopediaEntry.builder("entity_el_taquero", "El Taquero")
                .type("Comerciante Inmóvil · Taquería")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.ENTITIES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.EL_TAQUERO_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(() -> ModEntities.EL_TAQUERO, 46.0F, 12.5F, 0.98F, 22.0F, 6.0F, false))
                .description("Maestro parrillero plantado firme frente al trompo de la Taquería Urbana. No abandona su puesto ni ante empujones y vende las 4 variantes de tacos (Asada, Pastor, Birria y Suadero) por Esmeraldas o Tony Coins.")
                .mystery(
                        "Atiende tras la barra de las Taquerías Urbanas.",
                        "Acércate a una Taquería Urbana y escanea al taquero con la Lupa."
                )
                .obtaining(ObtainingMethod.info(
                        "Taquerías Urbanas",
                        SlotRef.link(ModItem.TACO_CARNE_ASADA, "taqueria_urbana"),
                        "Aparece fijo tras la barra de cada Taquería Urbana."
                ))
                .related("taqueria_urbana", "Ver Taquería Urbana")
                .keywords("taquero tacos pastor birria suadero asada comerciante exploracion")
                .build());

        list.add(EncyclopediaEntry.builder("entity_israelita", "Israelita")
                .type("Habitante de Aldea · Aliado")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.ENTITIES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.COMMON)
                .icon(Items.EMERALD)
                .entityPreview(new EntityPreviewConfig(() -> EntityType.VILLAGER, 46.0F, 12.5F, 0.98F, 22.0F, 6.0F, false))
                .description("Poblador de las aldeas israelitas del Overworld. Son objetivos frecuentes de las patrullas mazis, y en sus plazas suele instalarse Netanyahu.")
                .mystery(
                        "Poblador de las aldeas protegidas por Los MoMos.",
                        "Apunta la Lupa directamente a cualquier aldeano de una aldea para registrarlo."
                )
                .obtaining(ObtainingMethod.info(
                        "Aldeas Israelitas",
                        SlotRef.of(Items.EMERALD),
                        "Habita todas las aldeas del Overworld; analízalo con tu Lupa para sumarlo al % de Exploración."
                ))
                .keywords("israelita aldeano villager aldea lupa exploracion")
                .build());

        list.add(EncyclopediaEntry.builder("entity_netanyahu", "Netanyahu")
                .type("Primer Ministro · Cartógrafo")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.ENTITIES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.PRIME_MINISTER_CARTOGRAPHY_TABLE)
                .entityPreview(new EntityPreviewConfig(() -> EntityType.VILLAGER, 46.0F, 12.5F, 0.98F, 22.0F, 6.0F, false).withVariant("netanyahu"))
                .description("Líder diplomático que trabaja en la Mesa de Cartografía del Primer Ministro. Custodia en orden secuencial los mapas de las 6 dungeons principales y vende Isratotems.")
                .mystery(
                        "Cartógrafo especial en el centro de las aldeas israelitas.",
                        "Encuentra a Netanyahu en una aldea y analízalo con la Lupa."
                )
                .obtaining(ObtainingMethod.info(
                        "Plaza de Aldeas",
                        SlotRef.link(ModBlocks.PRIME_MINISTER_CARTOGRAPHY_TABLE, "prime_minister_cartography_table"),
                        "Usa su mesa especial en el centro de la aldea; escanealo con la Lupa para registrarlo."
                ))
                .related("prime_minister_cartography_table", "Ver Mesa del Primer Ministro")
                .keywords("netanyahu primer ministro cartografo mapa isratotem lupa exploracion")
                .build());

        list.add(EncyclopediaEntry.builder("entity_end_whale", "Ballena del End")
                .type("Coloso Pasivo · Fauna del End")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.ENTITIES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.END_WHALE_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(() -> ModEntities.END_WHALE, 0.80F, 0.13F, 4.10F, 32.0F, 18.0F, false))
                .description("Aunque su tamaño del tamaño de una isla completa puede dar una megalofobia intensa cuando aparece a lo lejos en el End, en realidad es una ballenita inofensiva que solo navega en paz por el vacío sin romper nada ni lastimar a nadie. Siente mucha curiosidad por los humanos —por eso a veces se acerca despacio a mirarlos— y a veces se siente muy sola al no ser comprendida.")
                .mystery(
                        "Silueta del tamaño de una isla que flota en silencio entre el vacío del End sin causar daño alguno.",
                        "Viaja por las islas del End hasta avistarla a lo lejos o cuando se acerque por curiosidad, y analízala con la Lupa."
                )
                .statsSupplier(() -> EncyclopediaRegistry.buildEntityStats(ModEntities.END_WHALE, List.of(
                        new StatInfo("Temperamento", "100% pasiva e inofensiva", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Tamaño", "Coloso del Vacío (~150-175 × 215+ bloques)", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Hábitat", "Solo vacío (bajo, junto o sobre islas)", EncyclopediaEntry.CYAN_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Cielos y Abismos del End",
                        SlotRef.of(Items.ENDER_EYE),
                        "Aparece rara vez en el vacío de The End; su canto grave resuena a cientos de bloques."
                ))
                .keywords("ballena ballenita end colosal gigante isla megalofobia pasiva curiosa sola fauna")
                .build());

        list.add(EncyclopediaEntry.builder("entity_mazi_pillager", "Soldado Mazi")
                .type("Infantería Mazi · Ballestero")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.ENTITIES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.COMMON)
                .icon(Items.CROSSBOW)
                .entityPreview(new EntityPreviewConfig(() -> EntityType.PILLAGER, 46.0F, 12.5F, 0.98F, 22.0F, 6.0F, false))
                .description("Tirador de las Bases Militares Mazis y patrullas del Overworld. Vigila perímetros de Mercancía y asalta aldeas israelitas en las raids.")
                .mystery(
                        "Soldado raso de las patrullas y fortines mazis.",
                        "Analiza con tu Lupa a cualquier Mazi de ballesta en campo abierto o en sus bases."
                )
                .obtaining(ObtainingMethod.info(
                        "Patrullas y Bases Mazis",
                        SlotRef.link(ModBlocks.MERCANCIA, "mazi_military_bases"),
                        "Patrulla Bases Militares Mazis y raids del Overworld."
                ))
                .related("mazi_military_bases", "Ver Bases Militares Mazis")
                .keywords("soldado mazi pillager ballesta base militar exploracion lupa")
                .build());

        list.add(EncyclopediaEntry.builder("entity_mazi_vindicator", "Oficial Mazi")
                .type("Choque Mazi · Hacha / Inmortal")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.ENTITIES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(Items.IRON_AXE)
                .entityPreview(new EntityPreviewConfig(() -> EntityType.VINDICATOR, 46.0F, 12.5F, 0.98F, 22.0F, 6.0F, false))
                .description("Tropa pesada de asalto armado con hacha que resguarda los cuarteles, búnkeres y cámaras blindadas junto a los Mazi Inmortales con Nazitotem.")
                .mystery(
                        "Oficial mazi de combate cuerpo a cuerpo en bases y raids.",
                        "Apúntale de cerca con la Lupa antes o durante el combate para registrarlo."
                )
                .obtaining(ObtainingMethod.info(
                        "Búnkeres y Raids",
                        SlotRef.link(ModItem.NAZITOTEM, "nazitotem"),
                        "Protege los interiores de las Bases Militares Mazis y aparece en raids."
                ))
                .related("mazi_military_bases", "Ver Bases Militares Mazis")
                .keywords("oficial mazi vindicator hacha inmortal base militar exploracion")
                .build());

        registerShadowMob(
                list,
                "entity_shadow_zombie",
                "Zombi Sombrío",
                "Sombra de Armando · No Muerto",
                EncyclopediaRarity.UNCOMMON,
                Items.ROTTEN_FLESH,
                EntityPreviewConfig.shadow(() -> EntityType.ZOMBIE, 46.0F, 12.5F, 0.98F, 22.0F, 6.0F),
                "Versión sombría del zombi común que brota bajo la luna de Armando el Orden cada 7 noches. Carga envuelto en oscuridad con ojos blancos brillantes, gana Velocidad I y Fuerza I, y al morir suelta botín especial escalado a la etapa actual antes de esfumarse al amanecer.",
                "Silueta negra con ojos blancos que persigue a pie en la noche de Armando.",
                "Espera una noche múltiplo de 7 en el Overworld y escanea a un zombi sombrío con la Lupa.",
                "Superficie del Overworld",
                "Sale con frecuencia durante cualquier noche de Armando el Orden; analízalo con la Lupa antes del amanecer.",
                "zombi sombrio armando el orden noche 7 luna ojos blancos exploracion lupa"
        );

        registerShadowMob(
                list,
                "entity_shadow_skeleton",
                "Esqueleto Sombrío",
                "Sombra de Armando · Arquero",
                EncyclopediaRarity.UNCOMMON,
                Items.BONE,
                EntityPreviewConfig.shadow(() -> EntityType.SKELETON, 45.0F, 12.2F, 1.00F, 22.0F, 6.0F),
                "Arquero esquelético consumido por la oscuridad de Armando el Orden cada 7 noches. Sus ojos blancos resaltan a distancia entre los árboles mientras dispara con Velocidad I y Fuerza I, y deja botín especial acorde a tu etapa si lo derrotas antes del amanecer.",
                "Arquero completamente negro de ojos blancos que acecha desde lejos cada 7 noches.",
                "Sal en una noche de Armando el Orden y apunta la Lupa hacia un esqueleto sombrío.",
                "Superficie del Overworld",
                "Aparece en campo abierto o bosques bajo la luna de Armando cada 7 noches.",
                "esqueleto sombrio arquero armando el orden noche 7 luna ojos blancos exploracion lupa"
        );

        registerShadowMob(
                list,
                "entity_shadow_spider",
                "Araña Sombría",
                "Sombra de Armando · Arácnido",
                EncyclopediaRarity.UNCOMMON,
                Items.SPIDER_EYE,
                EntityPreviewConfig.shadow(() -> EntityType.SPIDER, 36.0F, 9.5F, 0.45F, 28.0F, 10.0F),
                "Araña envuelta en la penumbra de Armando el Orden que escala muros a toda prisa gracias a Velocidad I y golpea con Fuerza I. Sus ojos blancos delatan su silueta oscura entre los matorrales, y al caer suelta botín nocturno según tu progreso.",
                "Arácnido completamente negro con dos ojos blancos brillantes que trepa paredes de noche.",
                "Durante una noche múltiplo de 7, acércate con la Lupa a una araña sombría en la superficie.",
                "Superficie y Terrenos Abiertos",
                "Aparece de noche cada 7 días y se desvanece sin dejar nada cuando sale el sol.",
                "arana sombria aracnido armando el orden noche 7 luna ojos blancos exploracion lupa"
        );

        registerShadowMob(
                list,
                "entity_shadow_creeper",
                "Creeper Sombrío",
                "Sombra de Armando · Explosivo",
                EncyclopediaRarity.UNCOMMON,
                Items.GUNPOWDER,
                EntityPreviewConfig.shadow(() -> EntityType.CREEPER, 48.0F, 13.0F, 0.85F, 22.0F, 6.0F),
                "Creeper cubierto de sombra absoluta con ojos blancos brillantes que aparece cada 7 noches. Avanza más rápido por Velocidad I y, si logras bajarlo antes de que estalle o amanezca, suelta materiales extras escalados a tu etapa.",
                "Silueta silenciosa y negra de ojos blancos que se acerca a explotar en la noche de Armando.",
                "Escanea con tu Lupa a un creeper sombrío durante una noche múltiplo de 7 antes de que detone.",
                "Superficie del Overworld",
                "Brota por todo el Overworld en las noches de Armando el Orden; ten cuidado al acercar la Lupa.",
                "creeper sombrio explosivo armando el orden noche 7 luna ojos blancos exploracion lupa"
        );

        registerShadowMob(
                list,
                "entity_shadow_enderman",
                "Enderman Sombrío",
                "Sombra de Armando · Dimensión",
                EncyclopediaRarity.RARE,
                Items.ENDER_PEARL,
                EntityPreviewConfig.shadow(() -> EntityType.ENDERMAN, 31.0F, 8.8F, 1.45F, 22.0F, 6.0F),
                "Enderman tomado por la noche de Armando el Orden cada 7 días. A diferencia de las demás sombras, conserva el brillo morado de sus ojos mientras su cuerpo se funde con la oscuridad y pelea con Velocidad I y Fuerza I.",
                "Figura alta y completamente negra que conserva sus ojos morados bajo la luna de Armando.",
                "Busca en terreno abierto durante una noche múltiplo de 7 y analízalo con la Lupa.",
                "Noche de Armando el Orden",
                "Se teletransporta por el Overworld cada 7 noches y deja botín especial al vencerlo antes del alba.",
                "enderman sombrio ojos morados armando el orden noche 7 luna exploracion lupa"
        );

        registerShadowMob(
                list,
                "entity_shadow_witch",
                "Bruja Sombría",
                "Sombra de Armando · Alquimia",
                EncyclopediaRarity.RARE,
                Items.GLASS_BOTTLE,
                EntityPreviewConfig.shadow(() -> EntityType.WITCH, 40.0F, 11.0F, 1.05F, 22.0F, 6.0F),
                "Bruja alcanzada por la influencia nocturna de Armando el Orden. Oculta todo su atuendo bajo un manto negro de ojos blancos, se mueve con Velocidad I entre pociones y suelta recompensas nocturnas acordes a la etapa al derrotarla.",
                "Figura oscura encapuchada de ojos blancos que arroja pociones cada 7 noches.",
                "Explora pantanos o campo abierto en una noche múltiplo de 7 y analízala con la Lupa.",
                "Noche de Armando · Pantanos y Superficie",
                "Puede generarse como refuerzo nocturno o por conversión natural bajo la luna de Armando.",
                "bruja sombria pociones armando el orden noche 7 luna ojos blancos exploracion lupa"
        );

        registerShadowMob(
                list,
                "entity_shadow_zombie_villager",
                "Aldeano Zombi Sombrío",
                "Sombra de Armando · Infectado",
                EncyclopediaRarity.RARE,
                Items.GOLDEN_APPLE,
                EntityPreviewConfig.shadow(() -> EntityType.ZOMBIE_VILLAGER, 46.0F, 12.5F, 0.98F, 22.0F, 6.0F),
                "Aldeano zombi transformado en sombra nocturna durante el evento de Armando el Orden. Conserva su silueta característica ahora teñida de negro con ojos blancos, Velocidad I, Fuerza I y botín especial antes de disiparse al amanecer.",
                "Un aldeano zombi completamente oscuro que deambula solo bajo la luna de Armando.",
                "Recorre praderas, bosques o alrededores de aldeas en una noche múltiplo de 7 con tu Lupa.",
                "Praderas, Bosques y Aldeas",
                "Aparece en proporción rara junto a las hordas nocturnas cada 7 noches.",
                "aldeano zombi sombrio infectado armando el orden noche 7 luna ojos blancos exploracion lupa"
        );

        registerShadowMob(
                list,
                "entity_shadow_drowned",
                "Ahogado Sombrío",
                "Sombra de Armando · Acuático",
                EncyclopediaRarity.UNCOMMON,
                Items.NAUTILUS_SHELL,
                EntityPreviewConfig.shadow(() -> EntityType.DROWNED, 46.0F, 12.5F, 0.98F, 22.0F, 6.0F),
                "Ahogado convertido en sombra bajo la luna de Armando el Orden. Acecha desde ríos, playas, costas y cuevas inundadas con su silueta negra y ojos blancos brillando bajo el agua, cargando botín adicional hasta el alba.",
                "Sombra marina de ojos blancos que emerge de ríos y costas cada 7 noches.",
                "Revisa la orilla de ríos, océanos o playas durante una noche múltiplo de 7 con la Lupa.",
                "Ríos, Océanos y Costas",
                "Muchos ahogados que aparecen en cuerpos de agua durante la noche de Armando se vuelven sombras.",
                "ahogado sombrio drowned agua rio oceano armando el orden noche 7 exploracion lupa"
        );

        registerShadowMob(
                list,
                "entity_shadow_husk",
                "Zombi Momificado Sombrío",
                "Sombra de Armando · Desierto",
                EncyclopediaRarity.RARE,
                Items.SAND,
                EntityPreviewConfig.shadow(() -> EntityType.HUSK, 44.0F, 12.0F, 1.02F, 22.0F, 6.0F),
                "Variante del desierto envuelta en oscuridad total durante las noches de Armando el Orden. Sus ojos blancos destacan sobre las dunas mientras ataca con Velocidad I y Fuerza I, soltando botín extra escalado a tu etapa.",
                "Sombra del desierto con ojos blancos que camina sobre la arena cada 7 noches.",
                "Viaja a un bioma de desierto en una noche múltiplo de 7 y escanéalo con la Lupa.",
                "Biomas de Desierto",
                "En noches de Armando el Orden, las oleadas del desierto reemplazan al zombi común por esta sombra.",
                "husk zombi momificado desierto sombrio armando el orden noche 7 exploracion lupa"
        );

        registerShadowMob(
                list,
                "entity_shadow_stray",
                "Esqueleto Glacial Sombrío",
                "Sombra de Armando · Biomas Fríos",
                EncyclopediaRarity.RARE,
                Items.SNOWBALL,
                EntityPreviewConfig.shadow(() -> EntityType.STRAY, 45.0F, 12.2F, 1.00F, 22.0F, 6.0F),
                "Esqueleto glacial corrompido por la luna de Armando el Orden en tierras heladas. Contrastando con la nieve, su cuerpo negro de ojos blancos dispara flechas con Fuerza I y Velocidad I antes de desaparecer cuando sale el sol.",
                "Arquero completamente negro que acecha entre la nieve y el hielo cada 7 noches.",
                "Acude a planicies nevadas, taigas frías o picos helados en noche múltiplo de 7 y usa la Lupa.",
                "Biomas Nevados y Helados",
                "Sustituye a los esqueletos sombríos en zonas nevadas durante las noches de Armando el Orden.",
                "stray esqueleto glacial nieve hielo sombrio armando el orden noche 7 exploracion lupa"
        );

        registerShadowMob(
                list,
                "entity_shadow_bogged",
                "Esqueleto Pantanoso Sombrío",
                "Sombra de Armando · Pantano",
                EncyclopediaRarity.RARE,
                Items.BROWN_MUSHROOM,
                EntityPreviewConfig.shadow(() -> EntityType.BOGGED, 45.0F, 12.2F, 1.00F, 22.0F, 6.0F),
                "Esqueleto pantanoso cubierto por la oscuridad absoluta de Armando el Orden. Entre el fango y los manglares, sus ojos blancos brillan en la niebla mientras dispara con Velocidad I y Fuerza I hasta desvanecerse al amanecer.",
                "Silueta esquelética de ojos blancos escondida entre pantanos y manglares cada 7 noches.",
                "Explora un pantano o manglar durante una noche múltiplo de 7 y escanea uno con la Lupa.",
                "Pantanos y Manglares",
                "En noches de Armando el Orden dentro de pantanos o manglares surge en lugar del esqueleto común.",
                "bogged esqueleto pantanoso manglar pantano sombrio armando el orden noche 7 exploracion lupa"
        );

        registerShadowMob(
                list,
                "entity_shadow_cave_spider",
                "Araña de Cueva Sombría",
                "Sombra de Armando · Subterráneo",
                EncyclopediaRarity.RARE,
                Items.FERMENTED_SPIDER_EYE,
                EntityPreviewConfig.shadow(() -> EntityType.CAVE_SPIDER, 44.0F, 12.5F, 0.28F, 28.0F, 10.0F),
                "Araña de cueva pequeña y venenosa convertida en sombra durante una noche de Armando el Orden. Escabulle su cuerpo negro con ojos blancos por galerías subterráneas y minas abandonadas con Velocidad I y Fuerza I.",
                "Pequeña sombra venenosa de ojos blancos escondida en minas abandonadas cada 7 noches.",
                "Baja a una mina abandonada del Overworld mientras esté activa la luna de Armando y usa la Lupa.",
                "Minas Abandonadas (Subsuelo)",
                "Se transforma desde generadores de minas abandonadas dentro del Overworld durante la noche múltiplo de 7.",
                "arana de cueva sombria mina abandonada subsuelo armando el orden noche 7 exploracion lupa"
        );
    }

    private static void registerShadowMob(
            List<EncyclopediaEntry> list,
            String id,
            String name,
            String typeLabel,
            EncyclopediaRarity rarity,
            ItemConvertible icon,
            EntityPreviewConfig preview,
            String description,
            String mysterySummary,
            String mysteryHint,
            String obtainingTitle,
            String obtainingNote,
            String keywords
    ) {
        list.add(EncyclopediaEntry.builder(id, name)
                .type(typeLabel)
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.ENTITIES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(rarity)
                .icon(icon)
                .entityPreview(preview)
                .description(description)
                .mystery(mysterySummary, mysteryHint)
                .stats(
                        new StatInfo("Aparición", "1 de cada 7 noches", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Mejora", "Velocidad I y Fuerza I", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Botín", "Escalado a su etapa actual", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Amanecer", "Desaparece sin botín", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        obtainingTitle,
                        SlotRef.of(Items.CLOCK),
                        obtainingNote
                ))
                .keywords(keywords)
                .build());
    }

    private static void registerExplorationStructures(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("oxxo_store", "Tienda OXXO")
                .type("Estructura Urbana · Overworld")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.STRUCTURES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.CAFE_ANDATTI)
                .description("Sucursal amplia con marquesina roja y amarilla iluminada y estacionamiento pavimentado conectado a las aldeas cercanas. Sus estantes de comida y enfriadores funcionan como cofres (1 de cada 4 trae botín) junto al Cajero del OXXO.")
                .mystery(
                        "Tienda de conveniencia roja y amarilla con estacionamiento generada por todo el mundo.",
                        "Encuentra una Tienda OXXO (puedes usar el Radar de Estructuras) y escanéala con la Lupa."
                )
                .stats(
                        new StatInfo("Tamaño", "23 x 15 + estacionamiento", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Vendedor", "Cajero del OXXO en mostrador", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Botín", "Estantes (1/4) y Enfriadores (1/4)", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .structureContents(
                        StructureFeatureInfo.link("Cajero del OXXO", "Comerciante de bebidas, botanas, pan y cambio de Esmeraldas por Tony Coins.", ModItem.CAJERO_OXXO_SPAWN_EGG, "entity_cajero_oxxo"),
                        StructureFeatureInfo.link("Estantes y Enfriadores", "16 Estantes de Comida y 8 Enfriadores interactivos; 1 de cada 4 está surtido.", ModBlocks.OXXO_FOOD_SHELF, "oxxo_food_shelf"),
                        StructureFeatureInfo.of("Alacena Cotidiana", "Pan, manzanas, galletas, papel, antorchas, azúcar y suministros básicos.", Items.BREAD)
                )
                .structureSteps(
                        StructureStepInfo.link(
                                1,
                                "Rastrea la tienda lejos del spawn",
                                "Usa el Radar de Estructuras en modo OXXO / Taquería para ubicarte a más de 180 bloques del inicio.",
                                ModItem.RADAR_ESTRUCTURAS,
                                "radar_estructuras"
                        ),
                        StructureStepInfo.link(
                                2,
                                "Registra al Cajero y cambia monedas",
                                "Escanea tanto la tienda como al Cajero del OXXO con la Lupa para sumar porcentaje de Exploración, comprar víveres y conseguir Tony Coins.",
                                ModItem.CAFE_ANDATTI,
                                "entity_cajero_oxxo"
                        )
                )
                .drops(
                        DropInfo.link(ModItem.HOTDOG_VIKINGO, "Comida OXXO", "Botanas, Refrescos, Donas y Café ocasional", "hotdog_vikingo"),
                        DropInfo.of(Items.BREAD, "Víveres Clásicos", "Pan, manzanas, galletas, papel y antorchas"),
                        DropInfo.link(ModItem.TONY_COIN, "Tony Coin", "Cambio ocasional en caja (1 moneda)", "tony_coin")
                )
                .obtaining(ObtainingMethod.info(
                        "Generación Natural",
                        SlotRef.link(ModItem.RADAR_ESTRUCTURAS, "radar_estructuras"),
                        "Se genera en praderas, sabanas, playas y bosques lejos del spawn. Usa el Radar para ubicar la más cercana."
                ))
                .related("entity_cajero_oxxo", "Ver Cajero del OXXO")
                .keywords("oxxo tienda estructura exploracion cajero andatti maruchan comida")
                .build());

        list.add(EncyclopediaEntry.builder("taqueria_urbana", "Taquería Urbana")
                .type("Estructura Urbana · Overworld")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.STRUCTURES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.TACO_CARNE_ASADA)
                .description("Puesto callejero \"Tacos Los MoMos\" con toldo vibrante, trompo al fuego, barras y parrillas humeantes atendido por El Taquero. Sus cofres guardan aguacates, limones, brochetas, las 4 variantes de tacos, víveres de cocina clásica y repuestos de moto.")
                .mystery(
                        "Local callejero iluminado con asador al aire libre.",
                        "Localízala explorando el mundo o con el Radar y apunta la Lupa al local."
                )
                .stats(
                        new StatInfo("Tamaño", "15 x 14 bloques", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Comerciante", "El Taquero (inmóvil en barra)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Menú", "Asada, Pastor, Birria y Suadero", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .structureContents(
                        StructureFeatureInfo.link("El Taquero", "Comerciante fijo que vende las 4 variantes de tacos por Esmeraldas o Tony Coins.", ModItem.EL_TAQUERO_SPAWN_EGG, "entity_el_taquero"),
                        StructureFeatureInfo.link("Parrilla e Ingredientes", "Aguacates, Limones frescos, Brochetas Asadas y Tacos variados.", ModItem.TACO_AL_PASTOR, "taco_al_pastor"),
                        StructureFeatureInfo.link("Repuestos de Moto", "Posibilidad de hallar Kits de Tuneo para la misión de Roque.", ModItem.KIT_TUNEO_MOTO, "kit_tuneo_moto")
                )
                .structureSteps(
                        StructureStepInfo.link(
                                1,
                                "Localiza el puesto con el Radar",
                                "Usa el Radar de Estructuras en terreno abierto más allá de 180 bloques del spawn para hallar el toldo de colores.",
                                ModItem.RADAR_ESTRUCTURAS,
                                "radar_estructuras"
                        ),
                        StructureStepInfo.link(
                                2,
                                "Recoge ingredientes y refacciones de moto",
                                "Revisa los cofres tras la barra de granito para conseguir Aguacates, Limones, comida clásica y Kits de Tuneo para Roque.",
                                ModItem.KIT_TUNEO_MOTO,
                                "kit_tuneo_moto"
                        )
                )
                .drops(
                        DropInfo.link(ModItem.AGUACATE, "Aguacates y Limones", "Ingredientes frescos de parrilla", "aguacate"),
                        DropInfo.link(ModItem.TACO_CARNE_ASADA, "Taco y Brochetas", "Comida asada poco común en la barra", "taco_carne_asada"),
                        DropInfo.of(Items.BAKED_POTATO, "Provisiones de Cocina", "Papas horneadas, trigo, carnes y cuencos"),
                        DropInfo.link(ModItem.KIT_TUNEO_MOTO, "Kit de Tuneo para Moto", "Repuestos para la misión de Roque", "kit_tuneo_moto")
                )
                .obtaining(ObtainingMethod.info(
                        "Generación Natural",
                        SlotRef.link(ModItem.RADAR_ESTRUCTURAS, "radar_estructuras"),
                        "Se genera en biomas abiertos del Overworld; analízala con la Lupa al visitarla."
                ))
                .related("taco_carne_asada", "Ver Taco de Carne Asada")
                .keywords("taqueria urbana tacos los momos estructura exploracion comida kit moto")
                .build());
    }

    private static void addExploreBlock(
            List<EncyclopediaEntry> list,
            String id,
            String name,
            ItemConvertible block,
            String desc,
            String obtainNote,
            String keywords
    ) {
        list.add(EncyclopediaEntry.builder(id, name)
                .type("Naturaleza · Exploración")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.BLOCKS)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.COMMON)
                .icon(block)
                .description(desc)
                .mystery("Recurso natural descubierto en expediciones por el mundo.", "Analiza este bloque con tu Lupa [clic derecho sostenido] para registrarlo.")
                .obtaining(ObtainingMethod.info("Exploración de Biomas", SlotRef.of(block), obtainNote))
                .keywords(keywords)
                .build());
    }

    private static void addExploreFood(
            List<EncyclopediaEntry> list,
            String id,
            String name,
            ItemConvertible item,
            EncyclopediaRarity rarity,
            String desc,
            String obtainNote,
            String keywords
    ) {
        addExploreFood(list, id, name, item, rarity, desc,
                ObtainingMethod.info("Dónde conseguirlo", SlotRef.of(item), obtainNote),
                keywords);
    }

    private static void addExploreFood(
            List<EncyclopediaEntry> list,
            String id,
            String name,
            ItemConvertible item,
            EncyclopediaRarity rarity,
            String desc,
            ObtainingMethod obtaining,
            String keywords
    ) {
        list.add(EncyclopediaEntry.builder(id, name)
                .type("Comida · Exploración")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.FOOD)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(rarity)
                .icon(item)
                .description(desc + " También puede rodearse con 4 de Marihuana en cruz para potenciarla.")
                .mystery(
                        "Alimento de exploración o tienda aún sin probar.",
                        "Sostén este alimento en tu otra mano o analiza un establecimiento y usa la Lupa."
                )
                .statsSupplier(() -> buildConsumableStats(item, List.of(
                        new StatInfo("Marihuana", "Potenciable en cruz (4x)", EncyclopediaEntry.GREEN_STAT_COLOR)
                )))
                .effectsSupplier(() -> buildConsumableEffects(item, Collections.emptyList()))
                .obtaining(obtaining)
                .related("marijuana_infused_food", "Ver Comida Potenciada")
                .keywords(keywords)
                .build());
    }
}
