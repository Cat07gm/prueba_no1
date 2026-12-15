package pruebano1.modid.client.encyclopedia;

import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.EffectInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.EntityPreviewConfig;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.ObtainingMethod;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.SlotRef;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.StatInfo;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.Collections;
import java.util.List;

import static pruebano1.modid.client.encyclopedia.EncyclopediaRegistry.buildConsumableEffects;
import static pruebano1.modid.client.encyclopedia.EncyclopediaRegistry.buildConsumableStats;
import static pruebano1.modid.client.encyclopedia.EncyclopediaRegistry.buildEntityStats;
import static pruebano1.modid.client.encyclopedia.EncyclopediaRegistry.buildGearStats;
import static pruebano1.modid.client.encyclopedia.EncyclopediaRegistry.patternGrid;

final class ProgressionEncyclopediaEntries {

    private ProgressionEncyclopediaEntries() {
    }

    static void registerAll(List<EncyclopediaEntry> list) {
        registerEconomyAndResources(list);
        registerBlocks(list);
        registerTemplates(list);
        registerTierGearSets(list);
        registerSupportAndDungeonBows(list);
        registerFoodsAndDrinks(list);
        registerPrisonEntities(list);
    }

    private static void registerEconomyAndResources(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("dolar_estadounidense", "Dólar Estadounidense")
                .type("Moneda de La Casa Blanca")
                .category(EncyclopediaCategory.RESOURCES, EncyclopediaCategory.MISC)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.DOLAR_ESTADOUNIDENSE)
                .description("Billete verde que circula en La Casa Blanca. Entrégalo a Maduro en la celda este tras derrotar a Charlie Kirk para recibir Bolívares Venezolanos.")
                .mystery(
                        "Billete extranjero resguardado por los escoltas y cofres de La Casa Blanca.",
                        "Alcanza la etapa de La Casa Blanca o usa la Lupa sobre un billete."
                )
                .obtaining(ObtainingMethod.info(
                        "Botín de La Casa Blanca",
                        SlotRef.link(ModItem.CHARLIE_KIRK_SPAWN_EGG, "entity_charlie_kirk"),
                        "Lo sueltan los agentes de seguridad, Donald Trump, Charlie Kirk y los cofres interiores del edificio."
                ))
                .related("entity_maduro", "Ver trueques de Maduro")
                .keywords("dolar estadounidense billete verde casa blanca maduro moneda")
                .build());

        list.add(EncyclopediaEntry.builder("bolivar_venezolano", "Bolívar Venezolano")
                .type("Billete naranja de intercambio")
                .category(EncyclopediaCategory.RESOURCES, EncyclopediaCategory.MISC)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.BOLIVAR_VENEZOLANO)
                .description("Billete naranja de cincuenta mil Bolívares. Reúne dieciséis billetes y cámbialos con Maduro en su celda para obtener un Salariado Mínimo.")
                .mystery(
                        "Moneda naranja indispensable para conseguir el papel moneda necesario en la cuarta etapa.",
                        "Desbloquea La Casa Blanca o examina el billete con la Lupa."
                )
                .obtaining(ObtainingMethod.info(
                        "Casa Blanca y trueque con Maduro",
                        SlotRef.link(ModItem.MADURO_SPAWN_EGG, "entity_maduro"),
                        "Aparece en cofres y enemigos de La Casa Blanca, o al cambiar un Dólar Estadounidense con Maduro."
                ))
                .related("salariado_minimo", "Ver Salariado Mínimo")
                .keywords("bolivar venezolano billete naranja moneda maduro")
                .build());

        list.add(EncyclopediaEntry.builder("salariado_minimo", "Salariado Mínimo")
                .type("Billete de veinte pesos mexicanos")
                .category(EncyclopediaCategory.RESOURCES, EncyclopediaCategory.MISC)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.SALARIADO_MINIMO)
                .description("Billete azul de veinte pesos mexicanos obtenido en los intercambios con Maduro. Al reunir varios billetes junto con Jade Volcánico se forja el Lingote de Salario Imperial.")
                .mystery(
                        "Divisa clave para preparar el equipamiento necesario rumbo al Palacio Nacional.",
                        "Derrota a Charlie Kirk y comercia con Maduro en la celda este."
                )
                .obtaining(ObtainingMethod.info(
                        "Intercambio con Maduro",
                        SlotRef.link(ModItem.MADURO_SPAWN_EGG, "entity_maduro"),
                        "Entrega dieciséis Bolívares Venezolanos a Maduro en su celda de La Casa Blanca."
                ))
                .related("salario_imperial_ingot", "Ver Lingote de Salario Imperial")
                .keywords("salariado minimo billete veinte pesos benito juarez maduro salario imperial")
                .build());

        list.add(EncyclopediaEntry.builder("jade_volcanico", "Jade Volcánico")
                .type("Cristal profundo ignífugo")
                .category(EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.JADE_VOLCANICO)
                .description("Gema verde esmeralda con incrustaciones azules brillantes nacida bajo enorme calor y presión en las profundidades subterráneas. No se quema en lava y sirve como ingrediente esencial del Salario Imperial.")
                .mystery(
                        "Mineral esmeralda oculto entre piedra profunda y pizarra oscura.",
                        "Pica menas de Jade Volcánico bajo tierra o analízalo con la Lupa."
                )
                .stats(
                        new StatInfo("Altura bajo tierra", "Capas menos 64 a menos 12", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Resistencia", "No arde en fuego ni lava", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Minería profunda",
                        SlotRef.link(ModBlocks.DEEPSLATE_JADE_VOLCANICO_ORE, "deepslate_jade_volcanico_ore"),
                        "Extraído únicamente con Pico de Escarlata Refinada o superior. El encantamiento Fortuna aumenta la cantidad obtenida y Toque de Seda conserva la mena intacta."
                ))
                .related("salario_imperial_ingot", "Ver Lingote de Salario Imperial")
                .keywords("jade volcanico gema esmeralda verde mineria pizarra")
                .build());

        list.add(EncyclopediaEntry.builder("salario_imperial_ingot", "Lingote de Salario Imperial")
                .type("Aleación de cuarta etapa")
                .category(EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.SALARIO_IMPERIAL_INGOT)
                .description("Lingote verde imperial incrustado con fragmentos azules luminosos y Jade Volcánico. Permite mejorar tu armadura y herramientas de Escarlata Refinada a Salario Imperial en la Mesa de Herrería.")
                .mystery(
                        "Aleación presidencial forjada combinando cuatro billetes de Salariado Mínimo y cuatro gemas de Jade Volcánico.",
                        "Desbloquea El Palacio Nacional tras vencer a Charlie Kirk o examina el lingote con la Lupa."
                )
                .obtaining(
                        ObtainingMethod.shapeless(
                                "Forja en Mesa de Crafteo",
                                List.of(
                                        SlotRef.link(ModItem.SALARIADO_MINIMO, "salariado_minimo"),
                                        SlotRef.link(ModItem.SALARIADO_MINIMO, "salariado_minimo"),
                                        SlotRef.link(ModItem.SALARIADO_MINIMO, "salariado_minimo"),
                                        SlotRef.link(ModItem.SALARIADO_MINIMO, "salariado_minimo"),
                                        SlotRef.link(ModItem.JADE_VOLCANICO, "jade_volcanico"),
                                        SlotRef.link(ModItem.JADE_VOLCANICO, "jade_volcanico"),
                                        SlotRef.link(ModItem.JADE_VOLCANICO, "jade_volcanico"),
                                        SlotRef.link(ModItem.JADE_VOLCANICO, "jade_volcanico")
                                ),
                                SlotRef.of(ModItem.SALARIO_IMPERIAL_INGOT),
                                "Combina cuatro billetes de Salariado Mínimo y cuatro gemas de Jade Volcánico en cualquier orden."
                        ),
                        ObtainingMethod.shapeless(
                                "Deshacer bloque compacto",
                                List.of(SlotRef.link(ModBlocks.SALARIO_IMPERIAL_BLOCK, "salario_imperial_block")),
                                SlotRef.of(ModItem.SALARIO_IMPERIAL_INGOT, 9),
                                "Recupera nueve lingotes al deshacer un Bloque de Salario Imperial."
                        )
                )
                .related("salario_imperial_upgrade_smithing_template", "Ver Plantilla de Salario Imperial")
                .keywords("salario imperial lingote jade volcanico salariado minimo palacio nacional")
                .build());

        list.add(EncyclopediaEntry.builder("raw_anorita", "Anorita en Bruto")
                .type("Mineral de geodas sombrías")
                .category(EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.RAW_ANORITA)
                .description("Cúmulo metálico negro plateado con puntas cristalinas rosa y violeta. Se encuentra en las paredes de geodas de amatista y en las cuevas más bajas antes de llegar a la bedrock.")
                .mystery(
                        "Mineral sombrío que resuena cerca de cristales de amatista y oscuridad profunda.",
                        "Pica Mena de Anorita con Pico de Salario Imperial o superior."
                )
                .stats(
                        new StatInfo("Ubicación", "Geodas y capas menos 64 a menos 36", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Herramienta mínima", "Pico de etapa previa", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Geodas y cuevas bajas",
                        SlotRef.link(ModBlocks.ANORITA_ORE, "anorita_ore"),
                        "Cae al minar Mena de Anorita. Fortuna multiplica los fragmentos y Toque de Seda recoge el bloque completo."
                ))
                .related("anorita_ingot", "Ver Lingote de Anorita")
                .keywords("anorita bruta geoda amatista mineral oscuro")
                .build());

        list.add(EncyclopediaEntry.builder("anorita_ingot", "Lingote de Anorita")
                .type("Aleación sónica profunda")
                .category(EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.ANORITA_INGOT)
                .description("Plata negra fundida con Fragmento de Eco y Lágrima de Ghast. Evoluciona el equipo de Salario Imperial a Anorita para sumergirte y luchar con ventaja dentro de La Cisterna.")
                .mystery(
                        "Metal acústico diseñado para combatir bajo el agua y resistir la oscuridad de La Cisterna.",
                        "Derrota a Claudia Sheinbaum para abrir La Cisterna o analiza el lingote con la Lupa."
                )
                .obtaining(
                        ObtainingMethod.shapeless(
                                "Fusión sónica",
                                List.of(
                                        SlotRef.link(ModItem.RAW_ANORITA, "raw_anorita"),
                                        SlotRef.link(ModItem.RAW_ANORITA, "raw_anorita"),
                                        SlotRef.of(Items.ECHO_SHARD),
                                        SlotRef.of(Items.GHAST_TEAR)
                                ),
                                SlotRef.of(ModItem.ANORITA_INGOT),
                                "Combina dos unidades de Anorita en Bruto, un Fragmento de Eco y una Lágrima de Ghast."
                        ),
                        ObtainingMethod.shapeless(
                                "Deshacer bloque compacto",
                                List.of(SlotRef.link(ModBlocks.ANORITA_BLOCK, "anorita_block")),
                                SlotRef.of(ModItem.ANORITA_INGOT, 9),
                                "Recupera nueve lingotes desde un Bloque de Anorita."
                        )
                )
                .related("anorita_upgrade_smithing_template", "Ver Plantilla de Anorita")
                .keywords("anorita lingote plata negra eco ghast cisterna")
                .build());

        list.add(EncyclopediaEntry.builder("residuo_betito", "Residuo de Betito")
                .type("Botín de quinta etapa")
                .category(EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.RESIDUO_BETITO)
                .description("Compuesto orgánico concentrado que deja Betito al caer en combate. Se ensambla junto con Esencia Buscadora para construir un Núcleo Hidrostático.")
                .mystery(
                        "Resto corrosivo del coloso hundido de La Cisterna.",
                        "Derrota a Betito en los niveles profundos de La Cisterna."
                )
                .obtaining(ObtainingMethod.info(
                        "Nivel cinco de La Cisterna",
                        SlotRef.link(ModItem.BETITO_SPAWN_EGG, "entity_betito"),
                        "Suelta una o dos unidades garantizadas al vencer a Betito."
                ))
                .related("nucleo_hidrostatico", "Ver Núcleo Hidrostático")
                .keywords("residuo betito cisterna nucleo hidrostatico")
                .build());

        list.add(EncyclopediaEntry.builder("esencia_buscadora", "Esencia Buscadora")
                .type("Botín de quinta etapa")
                .category(EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.ESENCIA_BUSCADORA)
                .description("Esencia morada destilada de las Buscadoras más profundas de La Cisterna. Junto con el Residuo de Betito permite fabricar el Núcleo Hidrostático.")
                .mystery(
                        "Energía oscura desprendida por las oleadas finales bajo el agua.",
                        "Derrota Buscadoras desde el quinto nivel de la espiral de La Cisterna."
                )
                .obtaining(ObtainingMethod.info(
                        "Buscadoras profundas",
                        SlotRef.link(ModItem.FEMINISTA_SPAWN_EGG, "entity_feminista"),
                        "Lo sueltan las Buscadoras que aparecen en el quinto nivel de La Cisterna."
                ))
                .related("nucleo_hidrostatico", "Ver Núcleo Hidrostático")
                .keywords("esencia buscadora cisterna nucleo hidrostatico")
                .build());

        list.add(EncyclopediaEntry.builder("nucleo_hidrostatico", "Núcleo Hidrostático")
                .type("Catalizador único de La Cisterna")
                .category(EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.NUCLEO_HIDROSTATICO)
                .description("Reactor hidrostático ensamblado con dos Residuos de Betito y cuatro Esencias Buscadoras, aunque Debani también puede soltarlo al caer. Estabiliza la forja de la Astralita Crómica.")
                .mystery(
                        "Reliquia de ingeniería hidráulica que une los botines finales de La Cisterna.",
                        "Combina los restos de Betito y las Buscadoras o derrota a Debani."
                )
                .obtaining(ObtainingMethod.shaped(
                        "Ensamblaje de La Cisterna",
                        patternGrid(" E ", "BEB", " E ",
                                'B', SlotRef.link(ModItem.RESIDUO_BETITO, "residuo_betito"),
                                'E', SlotRef.link(ModItem.ESENCIA_BUSCADORA, "esencia_buscadora")),
                        SlotRef.of(ModItem.NUCLEO_HIDROSTATICO),
                        "Coloca cuatro Esencias Buscadoras en cruz y dos Residuos de Betito a los lados. También cae al derrotar a Debani."
                ))
                .related("astralita_cromica_ingot", "Ver Lingote de Astralita Crómica")
                .keywords("nucleo hidrostatico betito buscadora cisterna astralita cromica")
                .build());

        list.add(EncyclopediaEntry.builder("fulgurita_electrica", "Fulgurita Eléctrica")
                .type("Cristal forjado por rayo")
                .category(EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.FULGURITA_ELECTRICA)
                .description("Rama cristalina azul obtenida cuando un relámpago impacta un Pararrayos rodeado de Arena o Arena Roja durante una tormenta eléctrica, o al canalizar descargas con Perlas de Ender tras superar La Cisterna.")
                .mystery(
                        "Vidrio fulgurante nacido al fundirse la arena bajo un rayo.",
                        "Coloca arena junto a un Pararrayos a cielo abierto en tormenta o usa una Perla de Ender sobre él en Etapa VI."
                )
                .obtaining(ObtainingMethod.info(
                        "Tormenta o Pararrayos con Perla",
                        SlotRef.of(Blocks.LIGHTNING_ROD),
                        "Al caer un rayo natural o canalizar una descarga sobre el Pararrayos con una Perla de Ender (desde Acto 5), la arena cercana cristaliza en Bloque de Fulgurita e invoca una oleada reforzada de Anomalías Eléctricas cuyos ataques aplican Electrificación (paraliza brevemente y desgasta armadura y herramienta en mano)."
                ))
                .related("fulgurite_block", "Ver Bloque de Fulgurita")
                .keywords("fulgurita electrica pararrayos tormenta rayo arena astralita")
                .build());

        list.add(EncyclopediaEntry.builder("raw_astralita", "Astralita en Bruto")
                .type("Cristal estelar del End")
                .category(EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.RAW_ASTRALITA)
                .description("Drusa plateada con vetas moradas y cian extraída de las Menas de Astralita dispersas por todas las islas del End.")
                .mystery(
                        "Mineral cósmico enterrado en la piedra de las islas del End.",
                        "Viaja al End y mina Mena de Astralita con Pico de Anorita o superior."
                )
                .stats(
                        new StatInfo("Ubicación", "Islas del End entre capas 12 y 76", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Herramienta mínima", "Pico de etapa previa", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Minería en el End",
                        SlotRef.link(ModBlocks.ASTRALITA_ORE, "astralita_ore"),
                        "Extraída de la Mena de Astralita en el End. Fortuna aumenta los fragmentos obtenidos."
                ))
                .related("astralita_cromica_ingot", "Ver Lingote de Astralita Crómica")
                .keywords("raw astralita end mineral estelar cromica")
                .build());

        list.add(EncyclopediaEntry.builder("astralita_cromica_ingot", "Lingote de Astralita Crómica")
                .type("Aleación previa a Anti Lon Terry")
                .category(EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.ASTRALITA_CROMICA_INGOT)
                .description("La aleación más resistente del mod antes de enfrentar a Anti Lon Terry. Une mineral estelar del End, cristal de rayo y el reactor profundo de La Cisterna.")
                .mystery(
                        "Lingote cromado de altísima dureza necesario para sobrevivir al combate final.",
                        "Vence a Debani en La Cisterna para revelar esta receta o analiza el lingote con la Lupa."
                )
                .obtaining(
                        ObtainingMethod.shapeless(
                                "Forja estelar",
                                List.of(
                                        SlotRef.link(ModItem.RAW_ASTRALITA, "raw_astralita"),
                                        SlotRef.link(ModItem.RAW_ASTRALITA, "raw_astralita"),
                                        SlotRef.link(ModItem.FULGURITA_ELECTRICA, "fulgurita_electrica"),
                                        SlotRef.link(ModItem.NUCLEO_HIDROSTATICO, "nucleo_hidrostatico")
                                ),
                                SlotRef.of(ModItem.ASTRALITA_CROMICA_INGOT),
                                "Combina dos de Astralita en Bruto, una Fulgurita Eléctrica y un Núcleo Hidrostático."
                        ),
                        ObtainingMethod.shapeless(
                                "Deshacer bloque compacto",
                                List.of(SlotRef.link(ModBlocks.ASTRALITA_CROMICA_BLOCK, "astralita_cromica_block")),
                                SlotRef.of(ModItem.ASTRALITA_CROMICA_INGOT, 9),
                                "Recupera nueve lingotes al deshacer un Bloque de Astralita Crómica."
                        )
                )
                .related("astralita_cromica_upgrade_smithing_template", "Ver Plantilla de Astralita Crómica")
                .keywords("astralita cromica lingote fulgurita nucleo hidrostatico end anti lon terry")
                .build());
    }

    private static void registerBlocks(List<EncyclopediaEntry> list) {
        addOreEntry(list, "jade_volcanico_ore", "Mena de Jade Volcánico", DungeonStage.PALACIO_NACIONAL,
                ModBlocks.JADE_VOLCANICO_ORE,
                "Veta verde esmeralda con fragmentos azules luminosos en piedra entre las capas menos 64 y menos 12 del Overworld.",
                "Requiere Pico de Escarlata Refinada o superior y suelta Jade Volcánico al picarla. Toque de Seda recoge el bloque.",
                "Capas menos 64 a menos 12", "Pico de Escarlata Refinada");
        addOreEntry(list, "deepslate_jade_volcanico_ore", "Mena de Jade Volcánico de Pizarra", DungeonStage.PALACIO_NACIONAL,
                ModBlocks.DEEPSLATE_JADE_VOLCANICO_ORE,
                "Variante verde esmeralda con destellos azules en pizarra profunda entre las capas menos 64 y menos 12 del Overworld.",
                "Requiere Pico de Escarlata Refinada o superior y suelta Jade Volcánico escalado con Fortuna.",
                "Capas menos 64 a menos 12", "Pico de Escarlata Refinada");
        addOreEntry(list, "anorita_ore", "Mena de Anorita", DungeonStage.CISTERNA,
                ModBlocks.ANORITA_ORE,
                "Cristales oscuros formados dentro de geodas de amatista y cuevas entre menos 64 y menos 36.",
                "Necesita Pico de Salario Imperial o superior para soltar Anorita en Bruto sin perderse.",
                "Geodas y menos 64 a menos 36", "Pico de Salario Imperial");
        addOreEntry(list, "astralita_ore", "Mena de Astralita", DungeonStage.ANTI_LON_TERRY,
                ModBlocks.ASTRALITA_ORE,
                "Mena plateada muy escasa (rareza similar al diamante) generada en la piedra del End entre las alturas 16 y 72, con pocas menas por isla.",
                "Se extrae únicamente con Pico de Anorita o superior y entrega Astralita en Bruto.",
                "Islas del End 16 a 72", "Pico de Anorita");

        list.add(EncyclopediaEntry.builder("fulgurite_block", "Bloque de Fulgurita")
                .type("Arena cristalizada por rayo")
                .category(EncyclopediaCategory.BLOCKS)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.FULGURITE_BLOCK)
                .description("Arena vitrificada tras recibir el impacto de un rayo junto a un Pararrayos. Al romperse entrega Fulgurita Eléctrica y emite luz azulada.")
                .mystery(
                        "Bloque translúcido que nace al atraer relámpagos sobre arena común.",
                        "Coloca bloques de Arena junto a un Pararrayos durante una tormenta."
                )
                .stats(
                        new StatInfo("Brillo propio", "Iluminación nivel diez", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Botín", "Fulgurita Eléctrica", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Impacto de rayo en tormenta",
                        SlotRef.of(Blocks.SAND),
                        "Cuando un rayo golpea un Pararrayos durante una tormenta, la arena adyacente se transforma en este bloque."
                ))
                .related("fulgurita_electrica", "Ver Fulgurita Eléctrica")
                .keywords("bloque fulgurita arena pararrayos tormenta rayo")
                .build());

        addCompactBlockEntry(list, "salario_imperial_block", "Bloque de Salario Imperial", DungeonStage.PALACIO_NACIONAL,
                ModBlocks.SALARIO_IMPERIAL_BLOCK, ModItem.SALARIO_IMPERIAL_INGOT, "salario_imperial_ingot",
                "Bloque verde acorazado con fragmentos azules intermitentes y resistencia extrema a explosiones. Sirve para almacenar riqueza imperial o duplicar la Plantilla de Salario Imperial.");
        addCompactBlockEntry(list, "anorita_block", "Bloque de Anorita", DungeonStage.CISTERNA,
                ModBlocks.ANORITA_BLOCK, ModItem.ANORITA_INGOT, "anorita_ingot",
                "Cubo metálico sombrío con destellos morados tenues. Compacta nueve lingotes y permite duplicar la Plantilla de Anorita.");
        addCompactBlockEntry(list, "astralita_cromica_block", "Bloque de Astralita Crómica", DungeonStage.ANTI_LON_TERRY,
                ModBlocks.ASTRALITA_CROMICA_BLOCK, ModItem.ASTRALITA_CROMICA_INGOT, "astralita_cromica_ingot",
                "Bloque cromado luminoso casi irrompible por explosiones. Almacena nueve lingotes de Astralita Crómica y duplica su plantilla de herrería.");

        list.add(EncyclopediaEntry.builder("tallo_coralino_astral", "Tallo Coralino Astral")
                .type("Estructura vegetal del End")
                .category(EncyclopediaCategory.BLOCKS)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.TALLO_CORALINO_ASTRAL)
                .description("Columna coralina índigo con esporas bioluminiscentes que forma el tronco de las plantas grandes en las islas exteriores del End. Sostiene los bulbos luminosos de la copa.")
                .mystery(
                        "Tallo vegetal del End que crece en colonias altas lejos de la isla central.",
                        "Explora las islas exteriores del End o cultiva un Brote Coralino Astral sobre Piedra del End."
                )
                .stats(
                        new StatInfo("Iluminación", "Brillo nivel seis", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Suelo válido", "Piedra del End", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Islas exteriores del End",
                        SlotRef.link(ModBlocks.BROTE_CORALINO_ASTRAL.asItem(), "brote_coralino_astral"),
                        "Se genera de forma natural sobre Piedra del End en las islas exteriores o al crecer un brote."
                ))
                .related("bulbo_cromico", "Ver Bulbo Crómico")
                .related("brote_coralino_astral", "Ver Brote Coralino Astral")
                .keywords("tallo coralino astral planta end piedra coral")
                .build());

        list.add(EncyclopediaEntry.builder("bulbo_cromico", "Bulbo Crómico")
                .type("Fruto bioluminiscente del End")
                .category(EncyclopediaCategory.BLOCKS)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.BULBO_CROMICO)
                .description("Copa luminosa azul y magenta que cuelga o corona las ramas del coral astral en las islas exteriores del End. Al romperse entrega Pizza Crómica lista para comer y puede soltar un brote replantable.")
                .mystery(
                        "Fruto radiante que crece en lo alto de los corales grandes del End.",
                        "Rompe el bulbo para obtener Pizza Crómica o usa Toque de Seda para conservar el bloque."
                )
                .stats(
                        new StatInfo("Iluminación", "Brillo nivel catorce", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Cosecha", "Una porción de Pizza Crómica", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Rebrote", "Veinticinco por ciento de soltar brote", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Cosecha en coral del End",
                        SlotRef.link(ModBlocks.TALLO_CORALINO_ASTRAL.asItem(), "tallo_coralino_astral"),
                        "Aparece en los extremos superiores de las plantas coralinas en las islas exteriores del End."
                ))
                .related("pizza_cromica", "Ver Pizza Crómica")
                .related("brote_coralino_astral", "Ver Brote Coralino Astral")
                .keywords("bulbo cromico fruto end pizza luminoso cosecha")
                .build());

        list.add(EncyclopediaEntry.builder("brote_coralino_astral", "Brote Coralino Astral")
                .type("Retoño replantable del End")
                .category(EncyclopediaCategory.BLOCKS)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.BROTE_CORALINO_ASTRAL)
                .description("Pequeño brote luminoso que puede plantarse sobre Piedra del End y acelerarse con Polvo de Hueso para cultivar nuevas plantas coralinas altas con bulbos de Pizza Crómica.")
                .mystery(
                        "Retoño violeta que cae ocasionalmente al cosechar bulbos o tallos.",
                        "Plántalo sobre Piedra del End y aplica Polvo de Hueso para hacerlo crecer."
                )
                .stats(
                        new StatInfo("Iluminación", "Brillo nivel nueve", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Crecimiento", "Compatible con Polvo de Hueso", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Botín al cosechar coral",
                        SlotRef.link(ModBlocks.BULBO_CROMICO.asItem(), "bulbo_cromico"),
                        "Suele caer al romper un Bulbo Crómico o un Tallo Coralino Astral en el End."
                ))
                .related("bulbo_cromico", "Ver Bulbo Crómico")
                .related("pizza_cromica", "Ver Pizza Crómica")
                .keywords("brote coralino astral semilla cultivo end piedra")
                .build());
    }

    private static void addOreEntry(List<EncyclopediaEntry> list, String id, String title, DungeonStage stage,
                                    net.minecraft.block.Block block, String depthDesc, String obtainDesc,
                                    String heightStat, String pickStat) {
        list.add(EncyclopediaEntry.builder(id, title)
                .type("Mena subterránea")
                .category(EncyclopediaCategory.BLOCKS)
                .stage(stage)
                .rarity(EncyclopediaRarity.RARE)
                .icon(block)
                .description(depthDesc + " " + obtainDesc)
                .mystery(
                        "Veta mineral asociada al equipo que necesitarás más adelante.",
                        "Explora bajo tierra o usa la Lupa sobre la mena."
                )
                .stats(
                        new StatInfo("Altura", heightStat, EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Pico mínimo", pickStat, EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info("Minería natural", SlotRef.of(block), obtainDesc))
                .keywords(id.replace('_', ' ') + " mena ore mineral")
                .build());
    }

    private static void addCompactBlockEntry(List<EncyclopediaEntry> list, String id, String title, DungeonStage stage,
                                             net.minecraft.block.Block block, Item ingot, String ingotId, String desc) {
        list.add(EncyclopediaEntry.builder(id, title)
                .type("Bloque compacto de metal")
                .category(EncyclopediaCategory.BLOCKS)
                .stage(stage)
                .rarity(EncyclopediaRarity.RARE)
                .icon(block)
                .description(desc)
                .mystery(
                        "Bloque sólido de nueve lingotes necesario para copiar plantillas de herrería.",
                        "Compacta nueve lingotes en la Mesa de Crafteo."
                )
                .obtaining(ObtainingMethod.shaped(
                        "Compactar nueve lingotes",
                        patternGrid("III", "III", "III", 'I', SlotRef.link(ingot, ingotId)),
                        SlotRef.of(block),
                        "Llena las nueve ranuras con el lingote correspondiente."
                ))
                .related(ingotId, "Ver lingote correspondiente")
                .keywords(id.replace('_', ' ') + " bloque compacto")
                .build());
    }

    private static void registerTemplates(List<EncyclopediaEntry> list) {
        addTemplateEntry(list, "salario_imperial_upgrade_smithing_template", "Plantilla de Salario Imperial",
                DungeonStage.PALACIO_NACIONAL, ModItem.SALARIO_IMPERIAL_UPGRADE_SMITHING_TEMPLATE,
                ModItem.CHARLIE_KIRK_SPAWN_EGG, "entity_charlie_kirk", "Charlie Kirk",
                ModBlocks.SALARIO_IMPERIAL_BLOCK, "salario_imperial_block", "Bloque de Salario Imperial", "salario_imperial_ingot");

        addTemplateEntry(list, "anorita_upgrade_smithing_template", "Plantilla de Anorita",
                DungeonStage.CISTERNA, ModItem.ANORITA_UPGRADE_SMITHING_TEMPLATE,
                ModItem.CLAUDIA_SHEINBAUM_SPAWN_EGG, "entity_claudia_sheinbaum", "Claudia Sheinbaum",
                ModBlocks.ANORITA_BLOCK, "anorita_block", "Bloque de Anorita", "anorita_ingot");

        addTemplateEntry(list, "astralita_cromica_upgrade_smithing_template", "Plantilla de Astralita Crómica",
                DungeonStage.ANTI_LON_TERRY, ModItem.ASTRALITA_CROMICA_UPGRADE_SMITHING_TEMPLATE,
                ModItem.DAMA_DEL_ABISMO_SPAWN_EGG, "entity_dama_del_abismo", "Debani",
                ModBlocks.ASTRALITA_CROMICA_BLOCK, "astralita_cromica_block", "Bloque de Astralita Crómica", "astralita_cromica_ingot");
    }

    private static void addTemplateEntry(List<EncyclopediaEntry> list, String id, String title, DungeonStage stage,
                                         Item template, Item bossEgg, String bossId, String bossName,
                                         net.minecraft.block.Block stageBlock, String blockId, String blockName, String ingotId) {
        list.add(EncyclopediaEntry.builder(id, title)
                .type("Plantilla de Herrería")
                .category(EncyclopediaCategory.MISC, EncyclopediaCategory.RESOURCES)
                .stage(stage)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(template)
                .description("Molde soltado por " + bossName + " para evolucionar todo tu equipo en la Mesa de Herrería conservando encantamientos. Puedes duplicarlo en Mesa de Crafteo usando siete diamantes y un " + blockName + ".")
                .mystery(
                        "Tablilla de mejora necesaria para dar el siguiente salto de armadura y armas.",
                        "Derrota a " + bossName + " o examínala con la Lupa."
                )
                .obtaining(
                        ObtainingMethod.info(
                                "Botín de jefe",
                                SlotRef.link(bossEgg, bossId),
                                "Cae de forma garantizada al vencer a " + bossName + ", entregando copias adicionales si hay más jugadores en la pelea."
                        ),
                        ObtainingMethod.shaped(
                                "Duplicar plantilla",
                                patternGrid("DTD", "DBD", "DDD",
                                        'D', SlotRef.of(Items.DIAMOND),
                                        'T', SlotRef.of(template),
                                        'B', SlotRef.link(stageBlock, blockId)),
                                SlotRef.of(template, 2),
                                "Rodea el bloque compacto y la plantilla original con siete diamantes para obtener dos copias."
                        )
                )
                .related(ingotId, "Ver lingote de mejora")
                .keywords(id.replace('_', ' ') + " plantilla herreria smithing template")
                .build());
    }

    private static void registerTierGearSets(List<EncyclopediaEntry> list) {
        registerTierGearEntries(
                list,
                "salario_imperial",
                "Salario Imperial",
                DungeonStage.PALACIO_NACIONAL,
                EncyclopediaRarity.RARE,
                ModItem.SALARIO_IMPERIAL_UPGRADE_SMITHING_TEMPLATE,
                "salario_imperial_upgrade_smithing_template",
                ModItem.SALARIO_IMPERIAL_INGOT,
                "salario_imperial_ingot",
                "refined_scarlet",
                "5.0 por pieza",
                "15 por ciento por pieza",
                new Item[]{ModItem.SALARIO_IMPERIAL_SWORD, ModItem.SALARIO_IMPERIAL_PICKAXE, ModItem.SALARIO_IMPERIAL_AXE, ModItem.SALARIO_IMPERIAL_SHOVEL, ModItem.SALARIO_IMPERIAL_HOE},
                new Item[]{ModItem.REFINED_SCARLET_SWORD, ModItem.REFINED_SCARLET_PICKAXE, ModItem.REFINED_SCARLET_AXE, ModItem.REFINED_SCARLET_SHOVEL, ModItem.REFINED_SCARLET_HOE},
                new Item[]{ModItem.SALARIO_IMPERIAL_HELMET, ModItem.SALARIO_IMPERIAL_CHESTPLATE, ModItem.SALARIO_IMPERIAL_LEGGINGS, ModItem.SALARIO_IMPERIAL_BOOTS},
                new Item[]{ModItem.REFINED_SCARLET_HELMET, ModItem.REFINED_SCARLET_CHESTPLATE, ModItem.REFINED_SCARLET_LEGGINGS, ModItem.REFINED_SCARLET_BOOTS},
                new String[]{
                        "Hoja ceremonial de jade verde con fragmentos azules vibrantes y empuñadura de basalto. Sobresale frente a los escoltas del Zócalo y aguanta combates largos gracias a sus tres mil cien usos.",
                        "Pico verde esmeralda de minería veloz con chispas azules que rompe obsidiana y pizarra profunda sin esfuerzo mientras buscas más Jade Volcánico.",
                        "Hacha de batalla equilibrada para talar madera y romper escudos enemigos en los patios del Palacio Nacional.",
                        "Pala reforzada con jade verde y fragmentos azules para excavar tierra, grava y arena al instante durante tus expediciones.",
                        "Azada imperial de altísima durabilidad para preparar cultivos extensos sin preocuparte por repararla."
                },
                new String[]{
                        "Casco ceremonial verde esmeralda con cuernos barridos, penacho de jade y cristales azules intermitentes. Protege la cabeza con ocho puntos de defensa y resiste el empuje enemigo.",
                        "Coraza principal de Salario Imperial en verde esmeralda con hombreras blindadas, placas dorsales y fragmentos azules palpitantes. Aporta catorce puntos de defensa para soportar explosiones y magia del Palacio.",
                        "Grebas de basalto y jade verde con escarcelas laterales y fragmentos azules luminosos. Brindan doce puntos de armadura y estabilidad firme contra golpes pesados.",
                        "Botas blindadas verdes con espinilleras esmeralda y fragmentos azules que cierran el conjunto con ocho puntos de defensa y activan los efectos completos del set."
                },
                List.of(
                        new EffectInfo("Set completo, Inmunidad ígnea", "Concede resistencia total al fuego y permite pisar lava sin quemarte.", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new EffectInfo("Set completo, Resguardo presidencial", "Reduce un 35 por ciento el daño de explosiones y hechizos enemigos.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Set completo, Aguinaldo de emergencia", "Si tu salud baja de 35 por ciento libera un pulso verde y azul que empuja enemigos y te da Absorción II con Resistencia cada veinticinco segundos.", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
        );

        registerTierGearEntries(
                list,
                "anorita",
                "Anorita",
                DungeonStage.CISTERNA,
                EncyclopediaRarity.EPIC,
                ModItem.ANORITA_UPGRADE_SMITHING_TEMPLATE,
                "anorita_upgrade_smithing_template",
                ModItem.ANORITA_INGOT,
                "anorita_ingot",
                "salario_imperial",
                "6.0 por pieza",
                "18 por ciento por pieza",
                new Item[]{ModItem.ANORITA_SWORD, ModItem.ANORITA_PICKAXE, ModItem.ANORITA_AXE, ModItem.ANORITA_SHOVEL, ModItem.ANORITA_HOE},
                new Item[]{ModItem.SALARIO_IMPERIAL_SWORD, ModItem.SALARIO_IMPERIAL_PICKAXE, ModItem.SALARIO_IMPERIAL_AXE, ModItem.SALARIO_IMPERIAL_SHOVEL, ModItem.SALARIO_IMPERIAL_HOE},
                new Item[]{ModItem.ANORITA_HELMET, ModItem.ANORITA_CHESTPLATE, ModItem.ANORITA_LEGGINGS, ModItem.ANORITA_BOOTS},
                new Item[]{ModItem.SALARIO_IMPERIAL_HELMET, ModItem.SALARIO_IMPERIAL_CHESTPLATE, ModItem.SALARIO_IMPERIAL_LEGGINGS, ModItem.SALARIO_IMPERIAL_BOOTS},
                new String[]{
                        "Espada de pizarra oscura y filo plateado cuyo núcleo magenta detona esquirlas sónicas alrededor del objetivo en cada golpe, ideal contra hordas en espacios cerrados.",
                        "Pico de pizarra oscura y cristal sónico que atraviesa piedra profunda y amatista con enorme rapidez y tres mil ochocientos usos.",
                        "Hacha de filo rosa y violeta diseñada para derribar objetivos blindados y neutralizar escudos con un golpe limpio.",
                        "Pala sombría equilibrada para limpiar sedimentos y excavar túneles rápidos incluso en zonas inundadas.",
                        "Azada sombría casi inagotable pensada para cosechas masivas gracias a su resistencia superior."
                },
                new String[]{
                        "Yelmo oscuro de acero y plata con dos antenas tentaculares curvas que perciben el entorno marino. Con el set completo despeja la oscuridad y te deja respirar bajo el agua.",
                        "Coraza acorazada de diecisiete puntos de defensa con tentáculos que permanecen enroscados y respirando sobre torso y brazos en reposo, y se despliegan con fuerza al nadar. Aguanta los embates de Betito y Debani.",
                        "Grebas sónicas con quince puntos de protección, cinturón magenta y tentáculos enroscados en los muslos que mantienen firme tu postura en combate submarino.",
                        "Botas pesadas de diez puntos de defensa con tentáculos enroscados alrededor de las pantorrillas que se despliegan al nadar dentro de La Cisterna."
                },
                List.of(
                        new EffectInfo("Set completo, Visión clara", "Otorga Visión Nocturna, Respiración Acuática e inmunidad a Ceguera, Oscuridad, Náusea y Veneno. El apagón de luces en fase dos de Debani anula temporalmente cualquier Visión Nocturna.", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new EffectInfo("Set completo, Nado ágil", "Concede Gracia del Delfín dentro del agua junto con inmunidad total al fuego.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Espada y set, Esquirlas sónicas", "Cada ataque con la espada o con el conjunto completo detona cristales que dañan a enemigos cercanos.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
        );

        list.add(EncyclopediaEntry.builder("anorita_trident", "Tridente de Anorita")
                .type("Arma arrojadiza y propulsión acuática")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.ANORITA_TRIDENT)
                .description("Tridente forjado con Anorita y Núcleo Hidrostático sin necesitar un Tridente tradicional. Supera ampliamente la resistencia del original, regresa solo al lanzarse y te impulsa suavemente en agua o lluvia sin requerir Propulsión Acuática.")
                .mystery(
                        "Arma marina forjada con ingredientes de La Cisterna y fragmentos de eco.",
                        "Combina Lingotes de Anorita, un Núcleo Hidrostático y Fragmentos de Eco en la Mesa de Crafteo."
                )
                .statsSupplier(() -> buildGearStats(ModItem.ANORITA_TRIDENT, List.of(
                        new StatInfo("Daño lanzado", "Diez punto cinco de daño base", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Propulsión", "Impulso suave natural en agua", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Retorno", "Lealtad automática natural", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Propulsión sin encantamiento", "Al soltarlo en agua o lluvia te impulsa de forma controlada y más corta que un tridente con Propulsión Acuática.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Lanzamiento y esquirlas", "Al usarlo en tierra firme o agachado bajo el agua se arroja, detona esquirlas sónicas al impactar y vuelve a tu mano.", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.shaped(
                        "Forja hidrostática de Anorita",
                        patternGrid("EAE", " N ", " A ",
                                'A', SlotRef.link(ModItem.ANORITA_INGOT, "anorita_ingot"),
                                'N', SlotRef.link(ModItem.NUCLEO_HIDROSTATICO, "nucleo_hidrostatico"),
                                'E', SlotRef.of(Items.ECHO_SHARD)),
                        SlotRef.of(ModItem.ANORITA_TRIDENT),
                        "Forja tres Fragmentos de Eco y Lingotes de Anorita alrededor de un Núcleo Hidrostático sin necesidad de Tridente tradicional."
                ))
                .related("anorita_sword", "Ver Espada de Anorita")
                .related("nucleo_hidrostatico", "Ver Núcleo Hidrostático")
                .keywords("tridente anorita nucleo hidrostatico eco propulsion retorno")
                .build());

        registerTierGearEntries(
                list,
                "astralita_cromica",
                "Astralita Crómica",
                DungeonStage.ANTI_LON_TERRY,
                EncyclopediaRarity.EPIC,
                ModItem.ASTRALITA_CROMICA_UPGRADE_SMITHING_TEMPLATE,
                "astralita_cromica_upgrade_smithing_template",
                ModItem.ASTRALITA_CROMICA_INGOT,
                "astralita_cromica_ingot",
                "anorita",
                "7.0 por pieza",
                "22 por ciento por pieza",
                new Item[]{ModItem.ASTRALITA_CROMICA_SWORD, ModItem.ASTRALITA_CROMICA_PICKAXE, ModItem.ASTRALITA_CROMICA_AXE, ModItem.ASTRALITA_CROMICA_SHOVEL, ModItem.ASTRALITA_CROMICA_HOE},
                new Item[]{ModItem.ANORITA_SWORD, ModItem.ANORITA_PICKAXE, ModItem.ANORITA_AXE, ModItem.ANORITA_SHOVEL, ModItem.ANORITA_HOE},
                new Item[]{ModItem.ASTRALITA_CROMICA_HELMET, ModItem.ASTRALITA_CROMICA_CHESTPLATE, ModItem.ASTRALITA_CROMICA_LEGGINGS, ModItem.ASTRALITA_CROMICA_BOOTS},
                new Item[]{ModItem.ANORITA_HELMET, ModItem.ANORITA_CHESTPLATE, ModItem.ANORITA_LEGGINGS, ModItem.ANORITA_BOOTS},
                new String[]{
                        "Espada estelar alada con hoja animada y corte penetrante que ignora el treinta por ciento de la armadura enemiga mientras desata un tajo de estrellas crómicas al impactar.",
                        "El pico definitivo con cuatro mil ochocientos usos: excava planos 3x3 o vetas completas de mineral, auto-funde metales conservando Fortuna, acelera obsidiana y piedra del End, y envía todo el botín y la experiencia directo a tu inventario.",
                        "Hacha crómica integral que derriba troncos conectados de un golpe limpiando hojas cercanas, envía los recursos directo al inventario y en combate desactiva escudos ignorando veinticinco por ciento de armadura.",
                        "Pala cromada de excavación planar 3x3 y trazado de senderos 3x3 con magnetismo directo al inventario y probabilidad de desenterrar tesoros al cribar arena o grava.",
                        "Azada estelar con arado hidratado 3x3, cosecha y resiembra automática 3x3 de cultivos maduros directo al inventario, además de segadora 3x3x3 de hojas, esponjas y paja."
                },
                new String[]{
                        "Yelmo platino con visor cian y once puntos de defensa. Encabeza la armadura máxima capaz de llenar por completo la barra morada de protección.",
                        "Pechera cromada con veinte puntos de armadura, hombreras aladas y 4 cuernos dorsales curvos que crecen con cada golpe acertado hasta llegar al mentón y los hombros, sumando +0.5 de daño por golpe hasta alcanzar el tope de 12 (+6.0 puntos de daño extra y +3.6 de espinas dorsales) y manteniéndose diez segundos tras dejar de golpear antes de reducirse poco a poco.",
                        "Grebas estelares de dieciocho puntos de defensa con resistencia al empuje superior para mantenerte firme frente a Anti Lon Terry.",
                        "Botas aladas con once puntos de armadura que completan los sesenta puntos de protección y reducen drásticamente el daño al caer."
                },
                List.of(
                        new EffectInfo("Set completo, Resistencia cósmica", "Reduce a la mitad la duración de efectos negativos y disminuye 67 por ciento el daño por caída.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Espada y set, Corte penetrante", "Tus golpes ignoran el treinta por ciento de la mitigación por armadura del rival.", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new EffectInfo("Set completo, Fuego y hielo", "Protección absoluta contra quemaduras, lava y congelamiento en cualquier bioma.", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new EffectInfo("Set completo, Salvavidas estelar", "Si recibes un golpe mortal sin tótems en mano, hay 20 por ciento de probabilidad de sacrificar una pieza como un Lontotem adicional.", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )
        );

        registerStageBracelets(list);
    }

    private static void registerStageBracelets(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("salario_imperial_bracelet", "Brazalete de Salario Imperial")
                .type("Accesorio táctico grupal · Etapa IV")
                .category(EncyclopediaCategory.ACCESSORIES)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.SALARIO_IMPERIAL_BRACELET)
                .description("Evolución del Brazalete Refinado forjada con Salario Imperial tras caer La Casa Blanca. Despliega un Decreto de Bienestar Grupal que restaura cuatro corazones y concede Absorción II y Resistencia a todo el escuadrón cercano, mientras inflige dieciséis de daño mágico y Debilidad a los enemigos.")
                .mystery(
                        "Reliquia cooperativa de jade y fragmentos azules diseñada para sostener al escuadrón en El Palacio Nacional.",
                        "Derrota a Charlie Kirk para desbloquear la cuarta etapa o analízalo con la Lupa."
                )
                .stats(
                        new StatInfo("Apoyo grupal", "4 corazones + Absorción II y Resistencia", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Daño a enemigos", "16 mágico + Debilidad", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Recarga", "Veinticinco segundos compartida", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Usos", "Ciento veinte cargas e ignífugo", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Decreto de Bienestar", "Cura y blinda simultáneamente al portador, compañeros jugadores y aliados cercanos.", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new EffectInfo("Pulso Imperial", "Golpea y debilita a los enemigos cercanos sin dañar aliados.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        SlotRef.link(ModItem.SALARIO_IMPERIAL_UPGRADE_SMITHING_TEMPLATE, "salario_imperial_upgrade_smithing_template"),
                        SlotRef.link(ModItem.REFINED_SCARLET_BRACELET, "refined_scarlet_bracelet"),
                        SlotRef.link(ModItem.SALARIO_IMPERIAL_INGOT, "salario_imperial_ingot"),
                        SlotRef.of(ModItem.SALARIO_IMPERIAL_BRACELET),
                        "Mejora un Brazalete Refinado con la Plantilla de Salario Imperial y un Lingote de Salario Imperial."
                ))
                .related("refined_scarlet_bracelet", "Ver Brazalete Refinado")
                .related("anorita_bracelet", "Ver Brazalete Sónico de Anorita")
                .keywords("brazalete salario imperial apoyo escuadron curacion absorcion palacio nacional")
                .build());

        list.add(EncyclopediaEntry.builder("anorita_bracelet", "Brazalete Sónico de Anorita")
                .type("Accesorio de control abisal · Etapa V")
                .category(EncyclopediaCategory.ACCESSORIES)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.ANORITA_BRACELET)
                .description("Reliquia acústica de quinta etapa forjada tras vencer a Claudia Sheinbaum. Abre un Vórtice Hidrostático frente a ti que atrae a los enemigos al centro con veinte de daño sónico y Lentitud II, desintegra proyectiles hostiles cercanos y recarga tu oxígeno con Gracia del Delfín.")
                .mystery(
                        "Brazalete sónico abisal que agrupa hordas y destruye proyectiles en vuelo.",
                        "Desbloquea La Cisterna o examínalo con la Lupa."
                )
                .stats(
                        new StatInfo("Vórtice sónico", "20 de daño + atracción y Lentitud II", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Defensa activa", "Desintegra proyectiles enemigos", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Recarga", "Veinticinco segundos compartida", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Usos", "Ciento cuarenta cargas e ignífugo", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Implosión Hidrostática", "Agrupa enemigos frente al portador para rematarlos en área y anula proyectiles hostiles.", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new EffectInfo("Impulso Abisal", "Restaura el aire al máximo y otorga Respiración Acuática y Gracia del Delfín.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        SlotRef.link(ModItem.ANORITA_UPGRADE_SMITHING_TEMPLATE, "anorita_upgrade_smithing_template"),
                        SlotRef.link(ModItem.SALARIO_IMPERIAL_BRACELET, "salario_imperial_bracelet"),
                        SlotRef.link(ModItem.ANORITA_INGOT, "anorita_ingot"),
                        SlotRef.of(ModItem.ANORITA_BRACELET),
                        "Evoluciona el Brazalete de Salario Imperial usando la Plantilla y el Lingote de Anorita."
                ))
                .related("salario_imperial_bracelet", "Ver Brazalete de Salario Imperial")
                .related("astralita_cromica_bracelet", "Ver Brazalete Crómico Astral")
                .keywords("brazalete anorita sonico vortice proyectiles oxigeno cisterna")
                .build());

        list.add(EncyclopediaEntry.builder("astralita_cromica_bracelet", "Brazalete Crómico Astral")
                .type("Accesorio de desfase estelar · Etapa VI")
                .category(EncyclopediaCategory.ACCESSORIES)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.ASTRALITA_CROMICA_BRACELET)
                .description("La cúspide de los brazaletes para la batalla final en Zona Anti. Ejecuta un Desfase Crómico de corto alcance respetando muros y barreras, detona una nova estelar de veinticuatro de daño al salir y al llegar, limpia efectos negativos, cura cuatro corazones y activa Escudo Crómico.")
                .mystery(
                        "Brazalete alado de platino crómico capaz de desfasar al portador entre estrellas.",
                        "Derrota a Debani para abrir Zona Anti o analízalo con la Lupa."
                )
                .stats(
                        new StatInfo("Desfase", "Hasta 6.5 bloques + 24 de daño estelar", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Protección", "4 corazones + Escudo Crómico (12s)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Recarga", "Veinticinco segundos compartida", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Usos", "Ciento ochenta cargas e ignífugo", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Desfase Estelar", "Avanza instantáneamente dejando una estela crómica y dañando enemigos sin romper barreras.", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new EffectInfo("Égida Crómica", "Purga veneno, wither y ceguera mientras otorga Escudo Crómico y curación rápida.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        SlotRef.link(ModItem.ASTRALITA_CROMICA_UPGRADE_SMITHING_TEMPLATE, "astralita_cromica_upgrade_smithing_template"),
                        SlotRef.link(ModItem.ANORITA_BRACELET, "anorita_bracelet"),
                        SlotRef.link(ModItem.ASTRALITA_CROMICA_INGOT, "astralita_cromica_ingot"),
                        SlotRef.of(ModItem.ASTRALITA_CROMICA_BRACELET),
                        "Culmina la línea de brazaletes en la Mesa de Herrería con la Plantilla y el Lingote de Astralita Crómica."
                ))
                .related("anorita_bracelet", "Ver Brazalete Sónico de Anorita")
                .keywords("brazalete astralita cromica desfase blink escudo cromico zona anti")
                .build());
    }

    private static void registerSupportAndDungeonBows(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("mionlir", "Mionlir")
                .type("Martillo de soporte · Etapa II")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.MIONLIR)
                .description("Martillo pesado de soporte que repara poco a poco con cada clic las cuatro piezas de la armadura completa de un compañero consumiendo un poco de experiencia por cada clic. Ya sé que no se escribe así, pero es mi mod y yo le pongo como yo quiera.")
                .mystery(
                        "Martillo pesado con núcleo de esmeralda diseñado para reparar armaduras aliadas en pleno combate.",
                        "Desbloquea Etapa II rumbo a La Casa de José Torres o analízalo con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.MIONLIR, List.of(
                        new StatInfo("Costo por clic", "5 puntos de XP", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Reparación aliada", "6.5% (mín. 26 dur.) en las 4 piezas", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Reparación en yunque", "Lingote de Hierro")
                )))
                .effects(
                        new EffectInfo("Forja de Escuadrón", "Haz clic derecho o izquierdo sobre un compañero para reparar poco a poco casco, peto, grebas y botas al mismo tiempo usando un poco de tu XP sin hacerle daño.", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new EffectInfo("Sello del Autor", "Ya sé que no se escribe así, pero es mi mod y yo le pongo como yo quiera.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("IEI", "ICI", " C ",
                                'I', SlotRef.of(Items.IRON_BLOCK),
                                'E', SlotRef.of(Items.EMERALD_BLOCK),
                                'C', SlotRef.of(Items.COBBLED_DEEPSLATE)),
                        SlotRef.of(ModItem.MIONLIR),
                        "Combina cuatro Bloques de Hierro, un Bloque de Esmeralda al centro y dos de Pizarra Profunda Rocosa como mango."
                ))
                .related("jotwils_scarlet_chestplate", "Ver Armadura Jotwils")
                .keywords("mionlir mjolnir martillo reparar armadura companero xp experiencia etapa 2")
                .build());

        list.add(EncyclopediaEntry.builder("scarlet_bow", "Arco Corto Escarlata")
                .type("Arma a distancia · Etapa I")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.SCARLET_BOW)
                .description("Arco recurvo forjado con Lingotes de Escarlata para abrirse paso en Isla Penstein. Su tensado ultracorto permite soltar flechas sangrantes casi al instante y marcar objetivos en la mansión.")
                .mystery(
                        "Arco ligero carmesí diseñado para escaramuzas rápidas en Isla Penstein.",
                        "Pide la misión de Etapa I a Pibble o examínalo con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.SCARLET_BOW, List.of(
                        new StatInfo("Tiempo de tensado", "0.75 s (15 ticks)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Velocidad / Daño base", "3.15x · 2.5 base", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Reparación", "Lingote de Escarlata")
                )))
                .effects(
                        new EffectInfo("Contra Isla Penstein", "Inflige +15% de daño contra Jefri Penstein y los enemigos de su isla.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Punta Escarlata", "Los tiros críticos aplican Luminiscencia (4 s) e infligen 2 puntos de daño mágico sangrante extra.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.shaped(
                        "Forja en Mesa de Crafteo",
                        patternGrid(" IS", "I S", " IS",
                                'I', SlotRef.link(ModItem.SCARLET_INGOT, "scarlet_ingot"),
                                'S', SlotRef.of(Items.STRING)),
                        SlotRef.of(ModItem.SCARLET_BOW),
                        "Combina tres Lingotes de Escarlata y tres Cuerdas en la Mesa de Crafteo."
                ))
                .related("jotwils_acoustic_bow", "Siguiente etapa: Arco Acústico del Podcast")
                .keywords("arco corto escarlata scarlet bow isla penstein rapido luminiscencia")
                .build());

        list.add(EncyclopediaEntry.builder("jotwils_acoustic_bow", "Arco Acústico del Podcast")
                .type("Arma a distancia · Etapa II")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.JOTWILS_ACOUSTIC_BOW)
                .description("Arco acústico afinado sobre el Micrófono del Estudio mezclando hielo y fuego. Sus flechas térmicas desequilibran a José Torres y cada tercer disparo cargado resuena con un acorde doble gratuito.")
                .mystery(
                        "Arco híbrido de hielo y fuego resonado en un estudio de grabación.",
                        "Desbloquea La Casa de José Torres o examínalo con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.JOTWILS_ACOUSTIC_BOW, List.of(
                        new StatInfo("Tiempo de tensado", "0.85 s (17 ticks)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Velocidad / Daño base", "3.35x · 2.9 base", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Reparación", "Diamante de Calor")
                )))
                .effects(
                        new EffectInfo("Choque Térmico y Contragolpe", "+15% de daño contra José Torres y su séquito; los críticos incendian (4 s) y congelan con Lentitud II (3 s).", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new EffectInfo("Bis de Podcast", "Cada tercer disparo con carga completa suelta una flecha armónica adicional sin consumir munición.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Afinación en Micrófono de Podcast",
                        SlotRef.link(ModBlocks.PODCAST_MICROPHONE.asItem(), "podcast_microphone"),
                        "Haz clic derecho sobre un Micrófono de Podcast sosteniendo un Arco Corto Escarlata (o Arco normal) con 4 Bolas de Hielo y 2 Bolas de Fuego. Conserva tus encantamientos."
                ))
                .related("scarlet_bow", "Base previa: Arco Corto Escarlata")
                .related("podcast_microphone", "Ver Micrófono de Podcast")
                .keywords("arco acustico podcast jotwils microfono jose torres hielo fuego")
                .build());

        list.add(EncyclopediaEntry.builder("presidential_sniper_bow", "Arco Táctico Presidencial")
                .type("Arma a distancia · Etapa III")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.PRESIDENTIAL_SNIPER_BOW)
                .description("Arco compuesto de francotirador contrabandeado desde las celdas de La Casa Blanca o ensamblado mediante una prueba de calibración balística antes de entrar. Sacrifica cadencia por mira telescópica profunda, trayectoria casi recta y perforación natural de objetivos.")
                .mystery(
                        "Arco táctico de largo alcance calibrado a distancia sobre una Diana o contrabandeado por un prisionero de La Casa Blanca.",
                        "Completa la Etapa II y examínalo con la Lupa o derrota a Charlie Kirk para abrir las celdas."
                )
                .statsSupplier(() -> buildGearStats(ModItem.PRESIDENTIAL_SNIPER_BOW, List.of(
                        new StatInfo("Tiempo de tensado", "1.15 s (23 ticks)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Velocidad / Daño base", "4.30x · 3.1 base · Perforación +1", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Reparación", "Lingote de Escarlata Refinada")
                )))
                .effects(
                        new EffectInfo("Mira Telescópica y Baja Gravedad", "Aumenta el zoom al apuntar y dispara proyectiles casi rectos capaces de perforar un objetivo adicional.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Tiro de Francotirador", "Inflige +12% contra guardias, Trump y Charlie Kirk, más +25% de daño adicional a 14 bloques o más de distancia.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(
                        ObtainingMethod.info(
                                "Prueba de Calibración Balística (Pre-Casa Blanca)",
                                SlotRef.of(Blocks.TARGET),
                                "Tras vencer a José Torres, acierta 3 tiros cargados al centro (precisión 8+/15) de una Diana desde 22+ bloques con Arco Corto Escarlata o Arco Acústico llevando 4 Lingotes de Escarlata Refinada, 1 Catalejo, 1 Ballesta y 1 Credencial Diplomática Mazi. Conserva encantamientos."
                        ),
                        ObtainingMethod.info(
                                "Contrabando con Maduro",
                                SlotRef.link(ModItem.MADURO_SPAWN_EGG, "entity_maduro"),
                                "Derrota a Charlie Kirk en La Casa Blanca y entrégale a Maduro en la celda este 12 Dólares Estadounidenses y 4 Lingotes de Escarlata Refinada."
                        )
                )
                .related("salario_imperial_bow", "Siguiente mejora: Arco de Salario Imperial")
                .related("entity_maduro", "Ver trueques de Maduro")
                .keywords("arco tactico presidencial sniper casa blanca maduro francotirador diana calibracion")
                .build());

        list.add(EncyclopediaEntry.builder("salario_imperial_bow", "Arco de Salario Imperial")
                .type("Arma a distancia · Etapa IV")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.SALARIO_IMPERIAL_BOW)
                .description("Evolución imperial reforzada con Jade Volcánico y aleación presidencial para los patios del Palacio Nacional. Canaliza Tarjetas del Bienestar y detona ondas de jade que fortalecen al portador.")
                .mystery(
                        "Arco ceremonial esmeralda forjado en herrería a partir del Arco Táctico Presidencial.",
                        "Desbloquea El Palacio Nacional o examínalo con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.SALARIO_IMPERIAL_BOW, List.of(
                        new StatInfo("Tiempo de tensado", "0.90 s (18 ticks)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Velocidad / Daño base", "3.60x · 3.4 base", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Reparación", "Lingote de Salario Imperial")
                )))
                .effects(
                        new EffectInfo("Sinergia del Bienestar", "Dispara Tarjetas del Banco del Bienestar desde tu inventario con +35% de daño e impacto paralizante.", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new EffectInfo("Onda de Jade Volcánico", "Los críticos detonan fuego y daño mágico en 2.6 bloques y te otorgan Absorción I (6 s) con recarga de 5 s.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        SlotRef.link(ModItem.SALARIO_IMPERIAL_UPGRADE_SMITHING_TEMPLATE, "salario_imperial_upgrade_smithing_template"),
                        SlotRef.link(ModItem.PRESIDENTIAL_SNIPER_BOW, "presidential_sniper_bow"),
                        SlotRef.link(ModItem.SALARIO_IMPERIAL_INGOT, "salario_imperial_ingot"),
                        SlotRef.of(ModItem.SALARIO_IMPERIAL_BOW),
                        "Mejora un Arco Táctico Presidencial en la Mesa de Herrería usando Plantilla y Lingote de Salario Imperial, conservando todos tus encantamientos."
                ))
                .related("bienestar_card", "Ver Tarjeta del Bienestar")
                .related("presidential_sniper_bow", "Base previa: Arco Táctico Presidencial")
                .keywords("arco salario imperial jade volcanico bienestar palacio nacional herreria")
                .build());

        list.add(EncyclopediaEntry.builder("anorita_sonic_bow", "Arco Abisal de Anorita")
                .type("Arma a distancia · Etapa V")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.ANORITA_SONIC_BOW)
                .description("Arco cristalino rescatado de los abismos inundados de La Cisterna o templado antes de bajar mediante inmersión sónica en un Canalizador submarino. Ignora por completo la fricción del agua, potencia munición abisal y libera pulsos sónicos de Anorita con cada impacto crítico.")
                .mystery(
                        "Reliquia sónica capaz de disparar con precisión letal bajo el agua y resonar con un Canalizador sumergido.",
                        "Desbloquea la forja de Anorita (Paso 29), llega a La Cisterna o examínalo con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.ANORITA_SONIC_BOW, List.of(
                        new StatInfo("Tiempo de tensado", "0.80 s (16 ticks)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Velocidad / Daño base", "3.85x · 3.8 base · Perforación +1", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Reparación", "Lingote de Anorita")
                )))
                .effects(
                        new EffectInfo("Balística Submarina", "Mantiene su trayectoria bajo el agua sin frenado hidrodinámico y potencia en +30% las esferas de Cisterna, cócteles y vómito de Betito.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Pulso Sónico de Anorita", "Los disparos críticos aplican Debilidad I (4 s) y detonan cristales resonantes que infligen 4.0 de daño en área.", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )
                .obtaining(
                        ObtainingMethod.info(
                                "Inmersión Sónica en Canalizador (Pre-Cisterna)",
                                SlotRef.of(Blocks.CONDUIT),
                                "Tras desbloquear la forja de Anorita (Paso 29), sumerge un Canalizador rodeado de agua sobre una base 3x3 (1 Bloque de Anorita al centro, 4 bloques de Prismarina en cruz y 4 Bloques de Amatista en las esquinas). Sumérgete y haz clic derecho con el Arco de Salario Imperial llevando 3 Lingotes de Anorita, 4 Fragmentos de Eco, 8 Esferas de Presión Abisal y 10 niveles de XP. Conserva encantamientos."
                        ),
                        ObtainingMethod.info(
                                "Trofeo de La Cisterna",
                                SlotRef.link(ModItem.DAMA_DEL_ABISMO_SPAWN_EGG, "entity_dama_del_abismo"),
                                "Botín garantizado al derrotar a Debani y 35% de probabilidad al vencer a Betito en las profundidades de La Cisterna."
                        )
                )
                .related("astralita_anti_bow", "Siguiente ritual: Arco Crómico Rompebarreras")
                .related("entity_betito", "Ver Betito")
                .keywords("arco abisal anorita sonico cisterna submarino agua debani betito canalizador inmersion")
                .build());

        list.add(EncyclopediaEntry.builder("astralita_anti_bow", "Arco Crómico Rompebarreras")
                .type("Arma a distancia · Etapa VI (Final)")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.ASTRALITA_ANTI_BOW)
                .description("El arco definitivo del mod, transmutado mediante un rayo crómico con Astralita Crómica y Fulgurita Eléctrica sobre un Pararrayos a cielo abierto. Materializa flechas crómicas sin gastar munición, ignora el agua y atraviesa el Campo de Fuerza de Zona Anti.")
                .mystery(
                        "Arco estelar capaz de atravesar barreras dimensionales en la batalla final contra Anti Lon Terry.",
                        "Completa La Cisterna y analiza un Pararrayos o este arco con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.ASTRALITA_ANTI_BOW, List.of(
                        new StatInfo("Tiempo de tensado", "0.65 s (13 ticks)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Velocidad / Daño base", "4.55x · 4.3 base · Perforación +2", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Reparación", "Lingote de Astralita Crómica")
                )))
                .effects(
                        new EffectInfo("Autosustento y Rompebarreras", "Si no llevas flechas ni munición especial, materializa flechas crómicas propias (e impulsa también munición de Cisterna y Tarjetas del Bienestar).", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Perforación Crómica y Caos de Arcos", "Atraviesa el Campo de Fuerza de Fase 3, inflige +25% a entidades Anti e ignora 30% de armadura; además, en cada disparo puede activar y combinar al azar habilidades de todos los arcos previos (salva triple, potencia submarina y pulso sónico, choque térmico y bis acústico, tiro francotirador, punta sangrante y onda de jade).", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Forja por Rayo en Pararrayos",
                        SlotRef.of(Blocks.LIGHTNING_ROD),
                        "Tras completar La Cisterna, haz clic derecho con un Arco Abisal de Anorita sobre un Pararrayos a cielo abierto teniendo 2 Lingotes de Astralita Crómica y 1 Fulgurita Eléctrica. Conserva tus encantamientos."
                ))
                .related("anorita_sonic_bow", "Base previa: Arco Abisal de Anorita")
                .related("fulgurita_electrica", "Ver Fulgurita Eléctrica")
                .related("anti_lon_terry_dungeon", "Ver Zona Anti")
                .keywords("arco cromico astralita anti lon terry rompebarreras pararrayos fulgurita final")
                .build());
    }

    private static void registerTierGearEntries(
            List<EncyclopediaEntry> list,
            String prefix,
            String tierTitle,
            DungeonStage stage,
            EncyclopediaRarity rarity,
            Item template,
            String templateId,
            Item ingot,
            String ingotId,
            String basePrefix,
            String toughnessText,
            String kbResText,
            Item[] tools,
            Item[] baseTools,
            Item[] armor,
            Item[] baseArmor,
            String[] toolDescs,
            String[] armorDescs,
            List<EffectInfo> armorEffects
    ) {
        SlotRef tmplRef = SlotRef.link(template, templateId);
        SlotRef ingRef = SlotRef.link(ingot, ingotId);

        String[] toolSuffixes = {"sword", "pickaxe", "axe", "shovel", "hoe"};
        String[] toolLabels = {"Espada", "Pico", "Hacha", "Pala", "Azada"};
        String[] toolTypes = {"Arma cuerpo a cuerpo", "Herramienta minera", "Herramienta de tala y combate", "Herramienta de excavación", "Herramienta agrícola"};

        for (int i = 0; i < tools.length; i++) {
            Item t = tools[i];
            String id = prefix + "_" + toolSuffixes[i];
            list.add(EncyclopediaEntry.builder(id, toolLabels[i] + " de " + tierTitle)
                    .type(toolTypes[i])
                    .category(EncyclopediaCategory.TOOLS)
                    .stage(stage)
                    .rarity(rarity)
                    .icon(t)
                    .description(toolDescs[i])
                    .mystery(
                            toolLabels[i] + " avanzada necesaria para afrontar los retos de " + stage.getDungeonDisplayName() + ".",
                            "Desbloquea la etapa o examínala con la Lupa."
                    )
                    .statsSupplier(() -> buildGearStats(t, List.of(
                            new StatInfo("Reparación", "Lingote de " + tierTitle, EncyclopediaEntry.CYAN_STAT_COLOR)
                    )))
                    .obtaining(ObtainingMethod.smithing(
                            "Mesa de Herrería",
                            tmplRef,
                            SlotRef.link(baseTools[i], basePrefix + "_" + toolSuffixes[i]),
                            ingRef,
                            SlotRef.of(t),
                            "Mejora en Mesa de Herrería usando la plantilla y un lingote de " + tierTitle + "."
                    ))
                    .keywords(id.replace('_', ' ') + " herramienta " + tierTitle.toLowerCase())
                    .build());
        }

        String[] armSuffixes = {"helmet", "chestplate", "leggings", "boots"};
        String[] armLabels = {"Casco", "Pechera", "Grebas", "Botas"};
        String[] armTypes = {"Armadura de cabeza", "Armadura de pecho", "Armadura de piernas", "Armadura de pies"};

        for (int i = 0; i < armor.length; i++) {
            Item a = armor[i];
            String id = prefix + "_" + armSuffixes[i];
            list.add(EncyclopediaEntry.builder(id, armLabels[i] + " de " + tierTitle)
                    .type(armTypes[i])
                    .category(EncyclopediaCategory.ARMOR)
                    .stage(stage)
                    .rarity(rarity)
                    .icon(a)
                    .description(armorDescs[i])
                    .mystery(
                            "Pieza de armadura forjada para sobrevivir dentro de " + stage.getDungeonDisplayName() + ".",
                            "Avanza hasta esta etapa o usa la Lupa."
                    )
                    .statsSupplier(() -> buildGearStats(a, List.of(
                            new StatInfo("Dureza", toughnessText, EncyclopediaEntry.GOLD_STAT_COLOR),
                            new StatInfo("Resistencia empuje", kbResText, EncyclopediaEntry.PURPLE_STAT_COLOR),
                            new StatInfo("Reparación", "Lingote de " + tierTitle, EncyclopediaEntry.CYAN_STAT_COLOR)
                    )))
                    .effects(armorEffects.toArray(EffectInfo[]::new))
                    .obtaining(ObtainingMethod.smithing(
                            "Mesa de Herrería",
                            tmplRef,
                            SlotRef.link(baseArmor[i], basePrefix + "_" + armSuffixes[i]),
                            ingRef,
                            SlotRef.of(a),
                            "Mejora en Mesa de Herrería conservando todos tus encantamientos anteriores."
                    ))
                    .keywords(id.replace('_', ' ') + " armadura conjunto " + tierTitle.toLowerCase())
                    .build());
        }
    }

    private static void registerFoodsAndDrinks(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("banana_jade_volcanica", "Banana de Jade Volcánica")
                .type("Alimento especial de El Palacio Nacional")
                .category(EncyclopediaCategory.FOOD)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.BANANA_JADE_VOLCANICA)
                .description("Banana cristalizada con Jade Volcánico para los enfrentamientos en El Palacio Nacional. Resiste el fuego y la lava, se puede comer con el hambre llena y otorga Regeneración II, Resistencia al Fuego, Resistencia I y Absorción II.")
                .mystery(
                        "Versión mineralizada de la banana tradicional imbuida con gemas de Jade Volcánico.",
                        "Rodea una Banana con ocho gemas de Jade Volcánico en la Mesa de Crafteo."
                )
                .statsSupplier(() -> buildConsumableStats(ModItem.BANANA_JADE_VOLCANICA, Collections.emptyList()))
                .effectsSupplier(() -> buildConsumableEffects(ModItem.BANANA_JADE_VOLCANICA, Collections.emptyList()))
                .obtaining(ObtainingMethod.shaped(
                        "Cristalización con Jade",
                        patternGrid("JJJ", "JBJ", "JJJ",
                                'J', SlotRef.link(ModItem.JADE_VOLCANICO, "jade_volcanico"),
                                'B', SlotRef.link(ModItem.BANANA, "banana")),
                        SlotRef.of(ModItem.BANANA_JADE_VOLCANICA),
                        "Rodea una Banana con ocho gemas de Jade Volcánico en la Mesa de Crafteo."
                ))
                .related("banana", "Ver Banana original")
                .keywords("banana jade volcanica comida alimento fuego palacio nacional")
                .build());
        addGoldenFoodEntry(list, "golden_mango", "Mango Dorado", DungeonStage.CASA_JOSE_TORRES,
                ModItem.GOLDEN_MANGO, ModItem.MANGO, "mango",
                "Mango dorado preparado para enfrentar a José Torres. Te da Velocidad II, Regeneración II y cuatro corazones extra de Absorción.");

        list.add(EncyclopediaEntry.builder("pizza_cromica", "Pizza Crómica")
                .type("Alimento especial de las islas del End")
                .category(EncyclopediaCategory.FOOD)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.PIZZA_CROMICA)
                .description("Porción cristalina cosechada directamente de los bulbos de coral que crecen en las islas exteriores del End. Resiste el fuego, puede comerse aun sin hambre y otorga cinco puntos directos de armadura durante un minuto.")
                .mystery(
                        "Manjar crómico que brota dentro de los corales bioluminiscentes del End.",
                        "Cosecha un Bulbo Crómico en las islas exteriores del End."
                )
                .statsSupplier(() -> buildConsumableStats(ModItem.PIZZA_CROMICA, List.of(
                        new StatInfo("Escudo directo", "Cinco puntos de armadura por sesenta segundos", EncyclopediaEntry.CYAN_STAT_COLOR)
                )))
                .effectsSupplier(() -> buildConsumableEffects(ModItem.PIZZA_CROMICA, List.of(
                        new EffectInfo("Escudo Crómico", "Añade cinco puntos directos de armadura durante un minuto completo.", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Recolección en el End",
                        SlotRef.link(ModBlocks.BULBO_CROMICO.asItem(), "bulbo_cromico"),
                        "Rompe los Bulbós Crómicos de las plantas coralinas en las islas exteriores del End para recoger Pizza Crómica."
                ))
                .related("bulbo_cromico", "Ver Bulbo Crómico")
                .related("brote_coralino_astral", "Ver Brote Coralino Astral")
                .keywords("pizza cromica comida end escudo armadura proteccion bulbo")
                .build());

        list.add(EncyclopediaEntry.builder("hamburguesa", "Hamburguesa")
                .type("Comida de La Casa Blanca")
                .category(EncyclopediaCategory.FOOD)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.HAMBURGUESA)
                .description("Comida caliente encontrada entre las raciones de los guardias presidenciales. Restaura nueve puntos de hambre y te da Fuerza I al comerla.")
                .mystery(
                        "Alimento servido en las estancias de La Casa Blanca.",
                        "Encuéntrala en cofres o al derrotar escoltas y jefes dentro de La Casa Blanca."
                )
                .statsSupplier(() -> buildConsumableStats(ModItem.HAMBURGUESA, Collections.emptyList()))
                .effectsSupplier(() -> buildConsumableEffects(ModItem.HAMBURGUESA, Collections.emptyList()))
                .obtaining(ObtainingMethod.info(
                        "Botín de La Casa Blanca",
                        SlotRef.link(ModItem.WHITE_HOUSE_GUARD_PISTOL_SPAWN_EGG, "entity_white_house_guard_pistol"),
                        "La sueltan los agentes de seguridad, Donald Trump, Charlie Kirk y los cofres de la mansión."
                ))
                .related("golden_hamburguesa", "Ver Hamburguesa Dorada")
                .keywords("hamburguesa burger comida casa blanca trump fuerza")
                .build());

        addGoldenFoodEntry(list, "golden_hamburguesa", "Hamburguesa Dorada", DungeonStage.CASA_BLANCA,
                ModItem.GOLDEN_HAMBURGUESA, ModItem.HAMBURGUESA, "hamburguesa",
                "Versión dorada que recupera seis muslos de comida y otorga Fuerza I por minuto y medio junto con Regeneración II y Absorción II.");
        addGoldenFoodEntry(list, "golden_chocolate_del_bienestar", "Chocolate del Bienestar Dorado", DungeonStage.PALACIO_NACIONAL,
                ModItem.GOLDEN_CHOCOLATE_DEL_BIENESTAR, ModItem.CHOCOLATE_DEL_BIENESTAR, "chocolate_del_bienestar",
                "Tableta ceremonial bañada en oro para el Palacio Nacional. Otorga Velocidad II, Fuerza II, Regeneración II y seis corazones de Absorción.");

        list.add(EncyclopediaEntry.builder("kilo_de_tortillas", "Kilo de Tortillas")
                .type("Comida de La Cisterna")
                .category(EncyclopediaCategory.FOOD)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.KILO_DE_TORTILLAS)
                .description("Kilo recién envuelto en papel blanco que recupera cinco muslos completos de hambre y brinda Resistencia I con Regeneración en medio del combate.")
                .mystery(
                        "Provisión nutritiva cargada por los enemigos de La Cisterna.",
                        "Derrota Buscadoras, Betito o Debani dentro de La Cisterna."
                )
                .statsSupplier(() -> buildConsumableStats(ModItem.KILO_DE_TORTILLAS, Collections.emptyList()))
                .effectsSupplier(() -> buildConsumableEffects(ModItem.KILO_DE_TORTILLAS, Collections.emptyList()))
                .obtaining(ObtainingMethod.info(
                        "Botín de La Cisterna",
                        SlotRef.link(ModItem.DAMA_DEL_ABISMO_SPAWN_EGG, "entity_dama_del_abismo"),
                        "Lo sueltan las Buscadoras, Betito y Debani en las profundidades de La Cisterna."
                ))
                .related("golden_kilo_de_tortillas", "Ver Kilo de Tortillas Dorado")
                .keywords("kilo tortillas comida cisterna resistencia")
                .build());

        addGoldenFoodEntry(list, "golden_kilo_de_tortillas", "Kilo de Tortillas Dorado", DungeonStage.CISTERNA,
                ModItem.GOLDEN_KILO_DE_TORTILLAS, ModItem.KILO_DE_TORTILLAS, "kilo_de_tortillas",
                "Alimento dorado de enorme saturación con Resistencia II durante un minuto, Regeneración II y seis corazones extra de Absorción.");

        list.add(EncyclopediaEntry.builder("coca_cola_3l", "Coca Cola de 3 Litros")
                .type("Bebida energética final")
                .category(EncyclopediaCategory.FOOD)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.COCA_COLA_3L)
                .description("Botella familiar de tres litros para aguantar batallas largas. Se bebe en dos segundos y concede Velocidad II, Prisa Minera I y Fuerza I por cuarenta y cinco segundos.")
                .mystery(
                        "Bebida energizante preparada con Fruta Chorus para la etapa final.",
                        "Prepárala en Mesa de Crafteo o consíguela venciendo a Debani."
                )
                .statsSupplier(() -> buildConsumableStats(ModItem.COCA_COLA_3L, Collections.emptyList()))
                .effectsSupplier(() -> buildConsumableEffects(ModItem.COCA_COLA_3L, Collections.emptyList()))
                .obtaining(ObtainingMethod.shapeless(
                        "Preparación en Mesa de Crafteo",
                        List.of(
                                SlotRef.of(Items.CHORUS_FRUIT),
                                SlotRef.of(Items.SUGAR),
                                SlotRef.of(Items.SUGAR),
                                SlotRef.of(Items.REDSTONE),
                                SlotRef.of(Items.GLASS_BOTTLE)
                        ),
                        SlotRef.of(ModItem.COCA_COLA_3L),
                        "Combina una Fruta Chorus, dos de Azúcar, uno de Redstone y un Frasco de Cristal."
                ))
                .related("golden_coca_cola_3l", "Ver Coca Cola de 3 Litros Dorada")
                .keywords("coca cola tres litros bebida anti lon terry")
                .build());

        addGoldenFoodEntry(list, "golden_coca_cola_3l", "Coca Cola de 3 Litros Dorada", DungeonStage.ANTI_LON_TERRY,
                ModItem.GOLDEN_COCA_COLA_3L, ModItem.COCA_COLA_3L, "coca_cola_3l",
                "La bebida definitiva del mod. Otorga dos minutos de Velocidad II, Prisa Minera II y Fuerza II además de Regeneración III, Resistencia y ocho corazones de Absorción.");

        list.add(EncyclopediaEntry.builder("lon_terry_mask", "Máscara de Lon Terry")
                .type("Reliquia cosmética de cabeza")
                .category(EncyclopediaCategory.ARMOR, EncyclopediaCategory.MISC)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.LON_TERRY_MASK)
                .description("Máscara blanca con cuernos idéntica al emblema clásico de Lon Terry. Es puramente decorativa para equipar en la cabeza sin otorgar protección ni desgaste, y aparece flotando afuera de la Torre ADN del Lobby para entregar recompensas de misiones diarias.")
                .mystery(
                        "Reliquia blanca de colección asociada al guardián de las misiones diarias.",
                        "Puede soltarse en cualquier etapa al reclamar misiones diarias (máximo una vez por jugador) o hallarse en cofres de End City."
                )
                .stats(
                        new StatInfo("Uso", "Cosmético equipable en cabeza", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Propiedad", "No sufre desgaste al recibir golpes", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Misiones Diarias y End City",
                        SlotRef.of(Items.SHULKER_BOX),
                        "La máscara flotante del Lobby puede soltarla con baja probabilidad en cualquier etapa, una sola vez por jugador. También aparece con poca probabilidad en cofres de End City."
                ))
                .keywords("mascara lon terry cosmetico sombrero cabeza end city mision diaria")
                .build());
    }

    private static void addGoldenFoodEntry(List<EncyclopediaEntry> list, String id, String title, DungeonStage stage,
                                           Item goldenItem, Item baseItem, String baseId, String desc) {
        list.add(EncyclopediaEntry.builder(id, title)
                .type("Alimento dorado de " + stage.getDungeonDisplayName())
                .category(EncyclopediaCategory.FOOD)
                .stage(stage)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(goldenItem)
                .description(desc)
                .mystery(
                        "Versión dorada mejorada del alimento de " + stage.getDungeonDisplayName() + ".",
                        "Rodéalo con ocho lingotes de oro en la Mesa de Crafteo."
                )
                .statsSupplier(() -> buildConsumableStats(goldenItem, Collections.emptyList()))
                .effectsSupplier(() -> buildConsumableEffects(goldenItem, Collections.emptyList()))
                .obtaining(ObtainingMethod.shaped(
                        "Baño en oro",
                        patternGrid("GGG", "GFG", "GGG",
                                'G', SlotRef.of(Items.GOLD_INGOT),
                                'F', SlotRef.link(baseItem, baseId)),
                        SlotRef.of(goldenItem),
                        "Rodea la comida original con ocho Lingotes de Oro."
                ))
                .related(baseId, "Ver versión normal")
                .keywords(id.replace('_', ' ') + " dorado oro comida")
                .build());
    }

    private static void registerPrisonEntities(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("entity_chapito", "El Chapito")
                .type("Prisionero de La Casa Blanca")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CASA_BLANCA)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.CHAPITO_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(() -> ModEntities.CHAPITO, 48.0F, 12.0F, 1.0F, 20.0F, 5.0F, false))
                .description("Recluido tras las rejas de la celda oeste en el Salón de Conferencias cuando cae Charlie Kirk. Permanece tranquilo esperando a que regreses con nuevos encargos más adelante.")
                .mystery(
                        "Prisionero encerrado en la celda oeste del Salón de Conferencias.",
                        "Derrota a Charlie Kirk en La Casa Blanca para que aparezcan las celdas."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.CHAPITO, List.of(
                        new StatInfo("Actitud", "Pacífico tras las rejas", EncyclopediaEntry.GREEN_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Celda oeste de La Casa Blanca",
                        SlotRef.link(ModItem.CHARLIE_KIRK_SPAWN_EGG, "entity_charlie_kirk"),
                        "Aparece automáticamente en la esquina noroeste de la sala al vencer a Charlie Kirk."
                ))
                .related("entity_maduro", "Ver trueques de Maduro")
                .keywords("chapito prisionero carcel casa blanca")
                .build());

        list.add(EncyclopediaEntry.builder("entity_maduro", "Maduro")
                .type("Mercader prisionero de La Casa Blanca")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CASA_BLANCA)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.MADURO_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(() -> ModEntities.MADURO, 48.0F, 12.0F, 1.0F, -18.0F, 5.0F, false))
                .description("Encerrado en la celda este junto a Pi Didi Prisionero cuando derrotas a Charlie Kirk. Intercambia tus Dólares Estadounidenses por Bolívares Venezolanos y entrega billetes de Salariado Mínimo a cambio de dieciséis Bolívares.")
                .mystery(
                        "Personaje clave detrás de los barrotes de la celda este cuyos trueques permiten conseguir el Salariado Mínimo.",
                        "Derrota a Charlie Kirk para abrir las dos celdas ocultas."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.MADURO, List.of(
                        new StatInfo("Primer trueque", "Un Dólar por un Bolívar", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Segundo trueque", "Dieciséis Bolívares por Salariado Mínimo", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Tercer trueque", "12 Dólares y 4 Escarlata Refinada por Arco Presidencial", EncyclopediaEntry.GREEN_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Celda este de La Casa Blanca",
                        SlotRef.link(ModItem.CHARLIE_KIRK_SPAWN_EGG, "entity_charlie_kirk"),
                        "Aparece encerrado junto a Pi Didi Prisionero en la esquina noreste de la sala al vencer a Charlie Kirk."
                ))
                .related("salariado_minimo", "Ver Salariado Mínimo")
                .related("presidential_sniper_bow", "Ver Arco Táctico Presidencial")
                .keywords("maduro prisionero mercader trueque bolivar salariado minimo carcel casa blanca pi didi")
                .build());

        list.add(EncyclopediaEntry.builder("entity_pi_didi_prisionero", "Pi Didi Prisionero")
                .type("Prisionero de La Casa Blanca")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CASA_BLANCA)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.PI_DIDI_PRISIONERO_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(() -> ModEntities.PI_DIDI_PRISIONERO, 45.0F, 12.0F, 0.9F, 15.0F, 5.0F, false))
                .description("Comparte celda con Maduro en el ala este tras la derrota de Charlie Kirk. A diferencia de Isla Penstein, aquí permanece tras las rejas sin atacar ni molestar a los jugadores.")
                .mystery(
                        "Viejo conocido encerrado junto a Maduro al conquistar La Casa Blanca.",
                        "Derrota a Charlie Kirk y acércate a la celda este del Salón de Conferencias."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.PI_DIDI_PRISIONERO, List.of(
                        new StatInfo("Actitud", "Inofensivo tras las rejas", EncyclopediaEntry.GREEN_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Celda este de La Casa Blanca",
                        SlotRef.link(ModItem.CHARLIE_KIRK_SPAWN_EGG, "entity_charlie_kirk"),
                        "Aparece junto a Maduro al concluir el combate contra Charlie Kirk."
                ))
                .related("entity_maduro", "Ver trueques de Maduro")
                .keywords("pi didi prisionero maduro carcel casa blanca")
                .build());
    }
}
