package pruebano1.modid.client.encyclopedia;

import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.Items;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.DropInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.EffectInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.EntityPreviewConfig;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.ObtainingMethod;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.SlotRef;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.StatInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.StructureFeatureInfo;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.Collections;
import java.util.List;

import static pruebano1.modid.client.encyclopedia.EncyclopediaRegistry.buildConsumableEffects;
import static pruebano1.modid.client.encyclopedia.EncyclopediaRegistry.buildConsumableStats;
import static pruebano1.modid.client.encyclopedia.EncyclopediaRegistry.patternGrid;

/** Módulo principal e implementación del sistema. */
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
                .description("Teclado gamer legendario forjado en forma de tótem. Dice la leyenda que era el teclado que le faltaba a Lon Terry... Y NO JALÓ. Al salvarte de un golpe mortal mete Regeneración II, Resistencia II, Fuerza II, Velocidad II y un buen escudo dorado.")
                .mystery(
                        "Un teclado mecánico dorado extraviado en El Palacio Nacional... Y NO JALÓ.",
                        "Derrota a AMLO o a Claudia Sheinbaum en El Palacio Nacional, o analízalo con la Lupa."
                )
                .stats(
                        new StatInfo("Curación al activar", "5 corazones", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Escudo extra", "10 corazones dorados", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Referencia", "El teclado de Lon Terry... Y NO JALÓ", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .effectsSupplier(() -> EncyclopediaRegistry.buildConsumableEffects(ModItem.TECLATOTEM, List.of(
                        new EffectInfo("Protección Tecladazo", "Evita la muerte desde las manos o el bolsillo y activa Regeneración II (80s), Resistencia II (25s), Fuerza II (35s) y Velocidad II (35s).", EncyclopediaEntry.GOLD_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "El Palacio Nacional (Etapa IV)",
                        SlotRef.link(ModItem.TECLATOTEM, "palacio_nacional"),
                        "Lo sueltan AMLO en el Zócalo y Claudia Sheinbaum al caer en el Patio Central."
                ))
                .related("palacio_nacional", "Ver El Palacio Nacional")
                .keywords("teclatotem totem teclado lon terry no jalo palacio nacional amlo claudia etapa 4")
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
                .description("Antena de triangulación dimensional. Debe armarse en terreno abierto a más de 80 bloques del Lobby y de Draftea, encima de una base 3x3 de bloques metálicos (Hierro, Cobre, Oro, Diamante o Escarlata).")
                .mystery(
                        "Antena para rastrear el Efecto Terry fuera del espacio reducido del Lobby.",
                        "Craftea la Baliza al entrar al Acto 2 tras rescatar a Ziox."
                )
                .stats(
                        new StatInfo("Base requerida", "3x3 metálica debajo", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Distancia", "+80 bloques de Lobby/Draftea", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("GDG", "SES", "III",
                                'G', SlotRef.of(Items.GLASS),
                                'D', SlotRef.of(Items.DIAMOND),
                                'S', SlotRef.link(ModItem.SCARLET_INGOT, "scarlet_ingot"),
                                'E', SlotRef.of(Items.ENDER_EYE),
                                'I', SlotRef.of(Items.IRON_INGOT)),
                        SlotRef.of(ModBlocks.BALIZA_TERRY),
                        "Colócala en campo abierto lejos del Lobby y presiona clic derecho encima."
                ))
                .keywords("baliza terry antena triangulacion acto 2 jose torres base 3x3")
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
                .description("Fisura inestable provocada por Anti Lon Terry. Colócala lejos del Lobby/Draftea y actívala 3 veces para limpiar las oleadas de Anomalías Glitch antes de entrar a Zona Anti.")
                .mystery(
                        "Grieta dimensional morada que suelta oleadas corruptas.",
                        "Se consigue o craftea en el Acto 4 tras vencer a Debani en La Cisterna."
                )
                .stats(
                        new StatInfo("Objetivo", "Sellar 3 Brechas (0/3)", EncyclopediaEntry.PURPLE_STAT_COLOR),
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

        list.add(EncyclopediaEntry.builder("altar_ecos_anti", "Altar de Ecos Anti")
                .type("Bloque de Revancha · Acto 5")
                .category(EncyclopediaCategory.BLOCKS, EncyclopediaCategory.MISC)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.ALTAR_ECOS_ANTI)
                .description("Altar oscuro que invoca ecos corruptos de los 6 jefes anteriores (Anti Jefri, Anti José Torres, Anti Charlie, Anti Trump, Anti Claudia y Anti Debani) para entrenar o farmear en equipo fuera del Lobby.")
                .mystery(
                        "Altar experimental ligado a la Zona Anti.",
                        "Crafteable con Error Anti o Astralita Crómica tras llegar a Etapa VI."
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("GAG", "ENE", "OOO",
                                'G', SlotRef.link(ModBlocks.ANTI_GLITCH_BLOCK, "anti_glitch_block"),
                                'A', SlotRef.link(ModItem.ASTRALITA_CROMICA_INGOT, "astralita_cromica_ingot"),
                                'E', SlotRef.link(ModBlocks.ANTI_ERROR_CORE, "anti_error_core"),
                                'N', SlotRef.of(Items.NETHER_STAR),
                                'O', SlotRef.of(Items.OBSIDIAN)),
                        SlotRef.of(ModBlocks.ALTAR_ECOS_ANTI),
                        "Clic derecho en arena abierta para invocar el siguiente Eco Anti en rotación."
                ))
                .keywords("altar ecos anti revancha clones jefes anti lon terry acto 5")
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
                        "Botín frecuente en Taquería Urbana y a la venta por Tony Coins en el Bar de Draftea."
                ))
                .keywords("kit tuneo moto roque mision secundaria taqueria draftea")
                .build());
    }

    private static void registerTreesAndFlora(List<EncyclopediaEntry> list) {
        addExploreBlock(list, "palm_log", "Tronco de Palmera", ModBlocks.PALM_LOG,
                "Tronco tropical de palmeras costeras. Se transforma en madera clara ideal para bases playeras.",
                "Se genera de forma natural en playas, costas y oasis del Overworld.",
                "palmera tronco madera exploracion");
        addExploreBlock(list, "palm_planks", "Tablones de Palmera", ModBlocks.PALM_PLANKS,
                "Tablones tropicales ligeros cortados de troncos de palmera.",
                "Craftéalos con 1 Tronco de Palmera en cualquier mesa o inventario.",
                "palmera tablones madera exploracion");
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
        addExploreBlock(list, "mango_leaves", "Hojas de Árbol de Mango", ModBlocks.MANGO_LEAVES,
                "Follaje denso de árboles frutales de mango repartidos por selvas y sabanas.",
                "Suelta Mangos maduros y brotes frutales al romperse.",
                "mango arbol hojas exploracion");
        addExploreBlock(list, "mango_sapling", "Brote de Mango", ModBlocks.MANGO_SAPLING,
                "Semilla frutal para cultivar un árbol de Mango en tu base.",
                "Se obtiene de Hojas de Árbol de Mango.",
                "mango brote sapling exploracion");
        addExploreBlock(list, "banana_leaves", "Hojas de Platanero", ModBlocks.BANANA_LEAVES,
                "Hojas largas y anchas de árboles de plátano en zonas cálidas.",
                "Suelta Bananas frescas y brotes de platanero.",
                "banana platanero hojas exploracion");
        addExploreBlock(list, "banana_sapling", "Brote de Platanero", ModBlocks.BANANA_SAPLING,
                "Cultiva tu propio platanero infinito cerca del huerto.",
                "Se obtiene al romper Hojas de Platanero.",
                "banana brote sapling exploracion");
        addExploreBlock(list, "aguacate_leaves", "Hojas de Aguacate y Limón", ModBlocks.AGUACATE_LEAVES,
                "Árbol frutal híbrido de llanuras y bosques que da tanto aguacates como limones.",
                "Suelta Aguacates, Limones y brotes para reforestar.",
                "aguacate limon hojas arbol exploracion");
        addExploreBlock(list, "aguacate_sapling", "Brote de Aguacate", ModBlocks.AGUACATE_SAPLING,
                "Brote cítrico-tropical para plantar árboles de aguacate y limón.",
                "Cae al romper Hojas de Aguacate y Limón.",
                "aguacate limon brote sapling exploracion");
    }

    private static void registerExplorationFoods(List<EncyclopediaEntry> list) {
        addExploreFood(list, "agua_de_coco", "Agua de Coco", ModItem.AGUA_DE_COCO, EncyclopediaRarity.COMMON,
                "Bebida refrescante sacada directo de los cocos de palmera. Hidrata y activa Regeneración breve.",
                "Rompe Cocos Colgantes en palmeras o cómprala en el OXXO.",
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
                "A la venta con el Cajero del OXXO o en refrigeradores del OXXO.",
                "hotdog vikingo oxxo comida exploracion");
        addExploreFood(list, "papas_fritas", "Papas Fritas", ModItem.PAPAS_FRITAS, EncyclopediaRarity.COMMON,
                "Bolsa crujiente ideal para aguantar caminatas sin frenarte.",
                "Encuéntralas en tiendas OXXO o con su cajero.",
                "papas fritas botana oxxo exploracion");
        addExploreFood(list, "rebanada_pizza", "Rebanada de Pizza", ModItem.REBANADA_PIZZA, EncyclopediaRarity.COMMON,
                "Rebanada recalentada pero sabrosa, buena fuente rápida de energía.",
                "Disponible en tiendas OXXO y establecimientos modernos.",
                "pizza rebanada comida oxxo exploracion");
        addExploreFood(list, "galleta_rellena", "Galleta Rellena", ModItem.GALLETA_RELLENA, EncyclopediaRarity.COMMON,
                "Paquete de galletas dulces perfecto para apilar en la mochila.",
                "A la venta en el OXXO o como botín en mostradores.",
                "galleta dulce oxxo exploracion");
        addExploreFood(list, "dona_glaseada", "Dona Glaseada", ModItem.DONA_GLASEADA, EncyclopediaRarity.UNCOMMON,
                "Azúcar pura que otorga Prisa I durante 15 segundos para minar más rápido.",
                "Se consigue en tiendas OXXO y con el Cajero del OXXO.",
                "dona prisa dulce oxxo exploracion");
        addExploreFood(list, "sopa_maruchan", "Sopa Maruchan Preparada", ModItem.SOPA_MARUCHAN, EncyclopediaRarity.UNCOMMON,
                "Vasito caliente recién salido del microondas del OXXO. Incluye Regeneración I por 4 segundos.",
                "Cómprala al Cajero del OXXO o búscala en alacenas del OXXO y Lounge Bar.",
                "maruchan sopa vaso oxxo comida exploracion");
        addExploreFood(list, "cafe_andatti", "Café Andatti", ModItem.CAFE_ANDATTI, EncyclopediaRarity.UNCOMMON,
                "Café cargado de gasolinera que quita el sueño al instante: Prisa II, Velocidad I y Visión Nocturna por 30 segundos.",
                "Se vende con el Cajero del OXXO y también en el Lounge Bar de Draftea.",
                "cafe andatti bebida oxxo prisa velocidad vision nocturna");
        addExploreFood(list, "refresco_lata", "Refresco en Lata", ModItem.REFRESCO_LATA, EncyclopediaRarity.COMMON,
                "Lata bien fría que mete Velocidad I durante 25 segundos.",
                "En los refrigeradores del OXXO o en el Cajero.",
                "refresco soda lata bebida oxxo exploracion");
        addExploreFood(list, "brocheta_asada", "Brocheta Asada", ModItem.BROCHETA_ASADA, EncyclopediaRarity.UNCOMMON,
                "Carne y verdura al carbón directo del asador urbano. Muy nutritiva.",
                "Botín frecuente de la Taquería Urbana \"Tacos Los MoMos\".",
                "brocheta carne taqueria comida exploracion");
        addExploreFood(list, "taco_carne_asada", "Taco de Carne Asada", ModItem.TACO_CARNE_ASADA, EncyclopediaRarity.RARE,
                "Orden con cilantro, cebolla y limón que levanta a cualquiera: da Fuerza I durante 20 segundos.",
                "En parrillas de la Taquería Urbana o como platillo especial en Draftea.",
                "taco carne asada fuerza taqueria comida exploracion");
        addExploreFood(list, "manzana_esmeralda", "Manzana Esmeralda", ModItem.MANZANA_ESMERALDA, EncyclopediaRarity.RARE,
                "Fruta cristalina rarísima encontrada entre reservas de lujo: otorga Regeneración II, Absorción II y Suerte I prolongada.",
                "Botín especial de tiendas OXXO, Cajas Misteriosas Draftea o trueque del Cajero.",
                "manzana esmeralda fruta suerte absorcion oxxo exploracion");
    }

    private static void registerAdventureGear(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("botiquin_tactico", "Botiquín Táctico")
                .type("Equipo Útil · Curación Instantánea")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.TOOLS)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.BOTIQUIN_TACTICO)
                .description("Botiquín de emergencia que cierra heridas al vuelo: restaura 4 corazones instantáneos y activa Regeneración II por 6 segundos sin estorbar al correr.")
                .mystery(
                        "Suministro médico portátil guardado en establecimientos urbanos.",
                        "Analízalo con la Lupa o encuéntralo en OXXOs, Taquerías y Draftea."
                )
                .stats(
                        new StatInfo("Curación inmediata", "4 corazones", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Regeneración", "Nivel II · 6 seg", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Recarga", "8 segundos")
                )
                .obtaining(ObtainingMethod.info(
                        "OXXO / Draftea",
                        SlotRef.link(ModItem.CAJERO_OXXO_SPAWN_EGG, "entity_cajero_oxxo"),
                        "A la venta en el OXXO y el Bar de Draftea, o en cofres de establecimientos."
                ))
                .keywords("botiquin tactico curacion vida emergencia exploracion")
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
                        "Encuéntrala en OXXOs, Bar de Draftea o analízala con la Lupa."
                )
                .stats(
                        new StatInfo("Destino", "Tu cama o Spawn", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Recarga", "12 segundos")
                )
                .obtaining(ObtainingMethod.info(
                        "Draftea / OXXO",
                        SlotRef.link(ModItem.BOTIQUIN_TACTICO, "botiquin_tactico"),
                        "Se consigue en cofres del OXXO, Cajas Misteriosas y Bar de Draftea."
                ))
                .keywords("capsula retorno volver cama spawn teletransporte exploracion")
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
                        "Consíguela en Taquerías Urbanas o con el Cajero del OXXO y escaneala con la Lupa."
                )
                .stats(
                        new StatInfo("Durabilidad", "64 usos", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Recarga", "2.5 segundos", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Taquería / OXXO",
                        SlotRef.link(ModItem.GANCHO_IMPULSO, "taqueria_urbana"),
                        "Botín de Taquería Urbana, Cajero del OXXO y Cajas Misteriosas."
                ))
                .keywords("gancho impulso dash movilidad exploracion")
                .build());

        list.add(EncyclopediaEntry.builder("radar_estructuras", "Radar de Estructuras")
                .type("Equipo Útil · Escáner de Campo")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.TOOLS)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.RADAR_ESTRUCTURAS)
                .description("Escáner de corto-mediano alcance con dos modos (Shift + clic derecho para cambiar): detecta Bases Militares Mazis o Tiendas OXXO / Taquerías y te marca distancia y punto cardinal en el chat.")
                .mystery(
                        "Brújula electrónica para no perder horas buscando estructuras.",
                        "Disponible en el OXXO, Bar de Draftea y analizable con la Lupa."
                )
                .stats(
                        new StatInfo("Cambiar modo", "Shift + clic derecho", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Objetivos", "OXXO/Taquería o Base Mazi", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Draftea / OXXO",
                        SlotRef.link(ModItem.RADAR_ESTRUCTURAS, "oxxo_store"),
                        "Vendido por Tony en Draftea, Cajero del OXXO o en cofres urbanos."
                ))
                .keywords("radar estructuras escaner oxxo taqueria mazi exploracion")
                .build());

        list.add(EncyclopediaEntry.builder("caja_misteriosa_draftea", "Caja Misteriosa Draftea")
                .type("Suministro · Botín Sorpresa")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.MISC)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.CAJA_MISTERIOSA_DRAFTEA)
                .description("Caja sellada del casino llena de sorpresas útiles para la aventura: suelta combinaciones de botiquines, comidas del OXXO/taquería, Tony Coins, bloques de esmeralda o equipo útil.")
                .mystery(
                        "Caja dorada sellada con recompensas sorpresa de Draftea.",
                        "Cómprala en Draftea, gana contratos sociales o ábrela tras usar la Lupa."
                )
                .obtaining(ObtainingMethod.info(
                        "Draftea / Contratos",
                        SlotRef.link(ModItem.TONY_COIN, "entity_tony_fase1"),
                        "Se consigue completando encargos en Draftea (Shift + clic con Tony) o en el Bar."
                ))
                .keywords("caja misteriosa draftea recompensa loot exploracion")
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
                .entityPreview(new EntityPreviewConfig(() -> ModEntities.CAJERO_OXXO, 72.0F, 18.0F, 0.0F, 22.0F, 6.0F, false))
                .description("Empleado de turno nocturno que nunca cierra la segunda caja... bueno, a veces sí. Vende Café Andatti, Maruchan, Hotdogs Vikingo, Botiquines, Cápsulas de Retorno y equipo útil.")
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

        list.add(EncyclopediaEntry.builder("entity_israelita", "Israelita")
                .type("Habitante de Aldea · Aliado")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.ENTITIES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.COMMON)
                .icon(Items.EMERALD)
                .entityPreview(new EntityPreviewConfig(() -> EntityType.VILLAGER, 72.0F, 18.0F, 0.0F, 22.0F, 6.0F, false))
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
                .entityPreview(new EntityPreviewConfig(() -> EntityType.VILLAGER, 72.0F, 18.0F, 0.0F, 22.0F, 6.0F, false))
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

        list.add(EncyclopediaEntry.builder("entity_mazi_pillager", "Soldado Mazi")
                .type("Infantería Mazi · Ballestero")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.ENTITIES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.COMMON)
                .icon(Items.CROSSBOW)
                .entityPreview(new EntityPreviewConfig(() -> EntityType.PILLAGER, 72.0F, 18.0F, 0.0F, 22.0F, 6.0F, false))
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
                .entityPreview(new EntityPreviewConfig(() -> EntityType.VINDICATOR, 72.0F, 18.0F, 0.0F, 22.0F, 6.0F, false))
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

        list.add(EncyclopediaEntry.builder("entity_armando_shadow", "Sombra de Armando el Orden")
                .type("Aparición Nocturna · Cada 7 Noches")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.ENTITIES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.RARE)
                .icon(Items.BLACK_DYE)
                .entityPreview(new EntityPreviewConfig(() -> EntityType.ENDERMAN, 62.0F, 15.0F, 0.0F, 22.0F, 6.0F, false))
                .description("La mitad de los monstruos que brotan bajo la luna de \"Armando el Orden\" cada 7 noches quedan envueltos por completo en oscuridad con ojos blancos brillantes. Sueltan botín mejorado adaptado a su etapa actual, pero al salir el sol se esfuman sin dejar rastro ni XP.")
                .mystery(
                        "Siluetas completamente negras con ojos blancos que solo salen bajo la luna de Armando.",
                        "Espera una noche múltiplo de 7 en el Overworld y escanea una con tu Lupa."
                )
                .stats(
                        new StatInfo("Aparición", "1 de cada 7 noches", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Botín", "Escalado a su etapa actual", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Amanecer", "Desaparecen sin botín", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Noche de Armando el Orden",
                        SlotRef.of(Items.CLOCK),
                        "Cuando el cielo anuncie la luna de Armando cada 7 noches, usa la Lupa sobre cualquier sombra nocturna."
                ))
                .keywords("armando el orden sombra noche 7 luna ojos blancos exploracion lupa")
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
                .description("Sucursal clásica de esquina con marquesina roja y amarilla iluminada. Adentro hay refrigeradores con víveres, alacenas con suministros de viaje y un Cajero del OXXO listo para venderte desde café Andatti hasta botiquines tácticos.")
                .mystery(
                        "Tienda de conveniencia roja y amarilla generada por todo el mundo.",
                        "Encuentra una Tienda OXXO (puedes usar el Radar de Estructuras) y escanéala con la Lupa."
                )
                .structureContents(
                        StructureFeatureInfo.link("Cajero del OXXO", "Comerciante exclusivo con comidas rápidas y equipo de supervivencia.", ModItem.CAJERO_OXXO_SPAWN_EGG, "entity_cajero_oxxo"),
                        StructureFeatureInfo.link("Bebidas y Botana", "Café Andatti, Maruchan, Hotdog Vikingo y Manzana Esmeralda.", ModItem.SOPA_MARUCHAN, "sopa_maruchan"),
                        StructureFeatureInfo.link("Equipo de Auxilio", "Botiquín Táctico, Cápsula de Retorno y Radar de Estructuras.", ModItem.BOTIQUIN_TACTICO, "botiquin_tactico")
                )
                .obtaining(ObtainingMethod.info(
                        "Generación Natural",
                        SlotRef.link(ModItem.RADAR_ESTRUCTURAS, "radar_estructuras"),
                        "Se genera en praderas, sabanas, playas y bosques lejos del spawn. Usa el Radar para ubicar la más cercana."
                ))
                .related("entity_cajero_oxxo", "Ver Cajero del OXXO")
                .keywords("oxxo tienda estructura exploracion cajero andatti maruchan botiquin")
                .build());

        list.add(EncyclopediaEntry.builder("taqueria_urbana", "Taquería Urbana")
                .type("Estructura Urbana · Overworld")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.STRUCTURES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.TACO_CARNE_ASADA)
                .description("Puesto callejero \"Tacos Los MoMos\" con toldo vibrante, trompo al fuego, barras y parrillas humeantes. Sus cofres guardan tacos con fuerza, brochetas, aguacates, limones y herramental de aventura.")
                .mystery(
                        "Local callejero iluminado con asador al aire libre.",
                        "Localízala explorando el mundo o con el Radar y apunta la Lupa al local."
                )
                .structureContents(
                        StructureFeatureInfo.link("Tacos y Parrilla", "Tacos de Carne Asada, Brochetas, Aguacates y Limones frescos.", ModItem.TACO_CARNE_ASADA, "taco_carne_asada"),
                        StructureFeatureInfo.link("Herramientas y Moto", "Gancho de Impulso, Botiquines y Kits de Tuneo para Roque.", ModItem.GANCHO_IMPULSO, "gancho_impulso")
                )
                .obtaining(ObtainingMethod.info(
                        "Generación Natural",
                        SlotRef.link(ModItem.RADAR_ESTRUCTURAS, "radar_estructuras"),
                        "Se genera en biomas abiertos del Overworld; analízala con la Lupa al visitarla."
                ))
                .related("taco_carne_asada", "Ver Taco de Carne Asada")
                .keywords("taqueria urbana tacos los momos estructura exploracion gancho kit moto")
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
                .obtaining(ObtainingMethod.info("Dónde conseguirlo", SlotRef.of(item), obtainNote))
                .related("marijuana_infused_food", "Ver Comida Potenciada")
                .keywords(keywords)
                .build());
    }
}
