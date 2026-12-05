package pruebano1.modid.client.encyclopedia;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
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
import pruebano1.modid.item.MarijuanaFoodHelper;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static pruebano1.modid.client.encyclopedia.EncyclopediaRegistry.buildEntityStats;
import static pruebano1.modid.client.encyclopedia.EncyclopediaRegistry.buildGearStats;

/** Módulo principal e implementación del sistema. */
final class StoryEncyclopediaEntries {

    private StoryEncyclopediaEntries() {
    }

    static void registerAll(List<EncyclopediaEntry> list) {
        registerStoryNpcs(list);
        registerTop1ObjectsAndTitle(list);
        registerSideQuestAndMaziContent(list);
    }

    private static void registerStoryNpcs(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("entity_roque", "Roque")
                .type("Compañero de la Uni · Lobby")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.ROQUE_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.ROQUE,
                        48.0F, 13.0F, 0.92F, 0.0F, 6.0F, false
                ))
                .description("Compa de la uni que está en la azotea del Lobby junto a Pibble y Valii Uwu. Le bajaron su moto y anda bien picado porque traía la marca de TOP 1 de Reynosa Tamaulipas, así que echa mano para ubicar de qué va esa onda entre dungeons.")
                .mystery(
                        "Un conocido de la uni aguarda en la azotea del Lobby buscando algo que le robaron.",
                        "Platica primero con Pibble y Valii Uwu en el Lobby para destrabar su diálogo."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.ROQUE, List.of(
                        new StatInfo("Actitud", "Aliado inmortal", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Ubicación", "Azotea del Lobby", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Premisa", "Busca la Moto de Roque", EncyclopediaEntry.GOLD_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Pista del TOP 1", "Explica que la marca que traía su moto es la del TOP 1 de Reynosa Tamaulipas y no cosa cualquiera.", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new EffectInfo("Reencuentro", "Cuando recuperen su moto de regreso en el Lobby vale la pena volver a cotorrear con él.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.of(ModItem.ROQUE_SPAWN_EGG),
                        "Espera en la azotea de la Torre del Lobby."
                ))
                .related("moto_de_roque", "Ver Moto de Roque")
                .keywords("roque uni amigo lobby moto top 1 reynosa tamaulipas npc")
                .build());

        list.add(EncyclopediaEntry.builder("entity_churrumais", "Churrumais")
                .type("Perro Negro Único · Casino Draftea")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.CHURRUMAIS_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.CHURRUMAIS,
                        86.0F, 22.0F, 0.55F, 0.0F, 6.0F, false
                ))
                .description("Churrumais, el perro negro de Guardia Tony que se perdió y apareció en la primera aldea israelita que encuentran Los MoMos. No flota ni corre recio: anda pegado al suelo arrastrando las dos patas de atrás mientras se empuja con las puras de enfrente. Si lo llevan de regreso con Tony en Draftea suelta paro de recompensa, aunque Tony diga que mejor lo hubieran dejado allá.")
                .mystery(
                        "Churrumais, el perro negro extraviado de Guardia Tony, anda en alguna aldea israelita.",
                        "Habla primero con Guardia Tony en el Casino Draftea Tony Diaz y luego busca la primera aldea israelita."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.CHURRUMAIS, List.of(
                        new StatInfo("Cantidad", "Único en todo el mundo", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Paso", "Lento, arrastra patas traseras", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Dueño", "Guardia Tony (Casino Draftea)", EncyclopediaEntry.GREEN_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Información de camino", "Al hablarle en la aldea te suelta info útil y se pone a seguirlos despacito rumbo al Casino Draftea.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Regreso con Tony", "Al llevarlo hasta Guardia Tony en Draftea les da recompensa grupal aunque tire comentario sarcástico.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.of(ModItem.CHURRUMAIS_SPAWN_EGG),
                        "Aparece una sola vez en la primera aldea israelita descubierta en el Overworld."
                ))
                .related("entity_tony_fase3", "Ver Guardia Tony en Draftea")
                .keywords("churrumais perro negro tony draftea aldea israelita lento")
                .build());

        list.add(EncyclopediaEntry.builder("entity_ziox", "Ziox")
                .type("Hermano Mayor de Lon Terry · Aliado")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.ZIOX_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.ZIOX,
                        56.0F, 15.0F, 0.95F, 0.0F, 6.0F, false
                ))
                .description("El hermano mayor de Lon Terry. Estuvo encerrado en Isla Penstein y no da señales hasta que tumban a Jefri Penstein. Al rescatarlo se mueve a la azotea del Lobby, donde sí sabe de verdad por qué el Efecto Terry está glitcheando todo el mundo.")
                .mystery(
                        "Alguien cercano a Lon Terry está desaparecido y no sabe nadie en qué isla acabó.",
                        "Derrota a Jefri Penstein en Isla Penstein y revisa quién quedó libre en la isla."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.ZIOX, List.of(
                        new StatInfo("Origen", "Rescatado en Isla Penstein", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Base", "Azotea del Lobby", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Especialidad", "Efecto Terry", EncyclopediaEntry.GOLD_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Conocimiento real", "A diferencia de Pibble que nomás tantea el terreno, Ziox conoce la raíz del Efecto Terry.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Apoyo al equipo", "Tras rescatarlo en Isla Penstein pasa a la Torre del Lobby para guiar al grupo.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo encontrarlo",
                        SlotRef.of(ModItem.ZIOX_SPAWN_EGG),
                        "Aparece en Isla Penstein justo después de derrotar a Jefri Penstein."
                ))
                .related("isla_penstein", "Ver Isla Penstein")
                .keywords("ziox hermano lon terry isla penstein efecto terry aliado")
                .build());

        list.add(EncyclopediaEntry.builder("entity_charlie_kirk_ally", "Charlie Kirk (Aliado)")
                .type("Aliado de Combate · Ex La Casa Blanca")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.CHARLIE_KIRK_ALLY_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.CHARLIE_KIRK_ALLY,
                        50.0F, 13.0F, 1.05F, 0.0F, 6.0F, false
                ))
                .description("Después de bajarle los humos en La Casa Blanca, ve que Los MoMos jalan con los israelitas y pelean contra los mazis, así que se cambia de bando y le entra al tiro con el grupo. Trae menú igual que Valii Uwu para seguir, pasear, quedarse o regresarse al Lobby.")
                .mystery(
                        "Un antiguo rival en La Casa Blanca podría entrar en razón si ven que comparten bando y enemigos.",
                        "Derrota primero a Charlie Kirk en La Casa Blanca y platica con él."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.CHARLIE_KIRK_ALLY, List.of(
                        new StatInfo("Rol", "Tirador aliado", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Órdenes", "Seguir / Pasear / Quieto / Lobby", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Si cae", "Reaparece en la Torre del Lobby", EncyclopediaEntry.GREEN_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Alianza contra mazis", "Apoya a distancia con rifle contra mobs hostiles pero nunca le pega a Los MoMos ni a aliados.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Menú de compañero", "Con clic derecho puedes mandarlo a seguir, pasear, quedarse quieto, volver al Lobby o platicar.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo reclutarlo",
                        SlotRef.of(ModItem.CHARLIE_KIRK_ALLY_SPAWN_EGG),
                        "Aparece como aliado en La Casa Blanca en cuanto derrotas a Charlie Kirk y se une tras hablar con él."
                ))
                .related("entity_charlie_kirk", "Ver pelea en La Casa Blanca")
                .keywords("charlie kirk aliado amigo casa blanca israelitas mazis lobby")
                .build());

        list.add(EncyclopediaEntry.builder("entity_amlo_ally", "AMLO (Aliado)")
                .type("Aliado de Apoyo · Ex Palacio Nacional")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.AMLO_ALLY_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.AMLO_ALLY,
                        50.0F, 13.0F, 1.05F, 0.0F, 6.0F, false
                ))
                .description("Resulta que sí libró el chingadazo del Zócalo. Apenas tumban a Claudia Sheinbaum sale al patio porque se entera que van por Debani a La Cisterna y como buen presidente quiere ayudar. Avienta tarjetas del Bienestar y da Regeneración y Resistencia al grupo; si cae en batalla vuelve a aparecer en el Lobby.")
                .mystery(
                        "Alguien que parecía caído en El Palacio Nacional todavía podría salir después del combate final allá adentro.",
                        "Derrota a Claudia Sheinbaum en El Palacio Nacional y habla con AMLO en el patio."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.AMLO_ALLY, List.of(
                        new StatInfo("Rol", "Soporte y tarjetas a distancia", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Auras", "Regeneración I y Resistencia I", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Órdenes", "Seguir / Pasear / Quieto / Lobby", EncyclopediaEntry.CYAN_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Apoyo del Bienestar", "Da Regeneración y Resistencia a Los MoMos cercanos mientras anda activo o peleando.", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new EffectInfo("Tarjetas en combate", "Lanza Tarjetas del Banco del Bienestar contra hostiles y tiene menú igual que Valii Uwu.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo reclutarlo",
                        SlotRef.of(ModItem.AMLO_ALLY_SPAWN_EGG),
                        "Sale en El Palacio Nacional justo después de vencer a Claudia Sheinbaum."
                ))
                .related("entity_amlo", "Ver pelea del Zócalo")
                .keywords("amlo aliado palacio nacional claudia debani cisterna bienestar lobby")
                .build());
    }

    private static void registerTop1ObjectsAndTitle(List<EncyclopediaEntry> list) {
        registerSpecialObject(
                list,
                "milofans",
                "Milofans",
                DungeonStage.ISLA_PENSTEIN,
                ModItem.MILOFANS,
                "Objeto Especial con el sello de TOP 1 de Reynosa Tamaulipas. Trae el ícono de WhatsApp y se lo traía guardado Jefri Penstein en su isla.",
                "Uno de los 6 objetos especiales marcados con el sello TOP 1.",
                "Derrota a Jefri Penstein en Isla Penstein o analízalo con la Lupa.",
                ModItem.JEFRI_PENSTEIN_SPAWN_EGG,
                "entity_jefri_penstein",
                "Jefri Penstein (Isla Penstein)",
                "Se lo tumbas a Jefri Penstein al terminarlo en Isla Penstein.",
                "milofans whatsapp objeto especial top 1 reynosa jefri penstein"
        );

        registerSpecialObject(
                list,
                "gta6_fisico",
                "GTA6 en físico",
                DungeonStage.CASA_JOSE_TORRES,
                ModItem.GTA6_FISICO,
                "La copia en físico de GTA 6 con el sello TOP 1 de Reynosa Tamaulipas. Lo tenía guardado José Torres en su mansión para él solo.",
                "Uno de los 6 objetos especiales con el marco dorado TOP 1.",
                "Derrota a José Torres / Jhoseph towers o revisa el ítem con la Lupa.",
                ModItem.JOSE_TORRES_SPAWN_EGG,
                "entity_jose_torres",
                "José Torres (Casa de José Torres)",
                "Lo suelta José Torres garantizado al caer junto a su piscina.",
                "gta6 gta 6 fisico objeto especial top 1 reynosa jose torres"
        );

        registerSpecialObject(
                list,
                "pormhub",
                "Pormhub",
                DungeonStage.CASA_BLANCA,
                ModItem.PORMHUB,
                "El emblema naranja de la PH con el sello de TOP 1 de Reynosa Tamaulipas. Lo traía Charlie Kirk en La Casa Blanca antes de pasar de este lado.",
                "Uno de los 6 objetos especiales marcados con el sello TOP 1.",
                "Derrota a Charlie Kirk en La Casa Blanca o usa la Lupa encima.",
                ModItem.CHARLIE_KIRK_SPAWN_EGG,
                "entity_charlie_kirk",
                "Charlie Kirk (La Casa Blanca)",
                "Te lo entrega la pelea de Charlie Kirk al derrotarlo en La Casa Blanca.",
                "pormhub ph objeto especial top 1 reynosa charlie kirk casa blanca"
        );

        registerSpecialObject(
                list,
                "moto_de_roque",
                "Moto de Roque",
                DungeonStage.PALACIO_NACIONAL,
                ModItem.MOTO_DE_ROQUE,
                "La moto robada que anda buscando Roque desde el Lobby. Trae pegado el sello de TOP 1 de Reynosa Tamaulipas y la tenía confiscada Claudia Sheinbaum en El Palacio Nacional.",
                "Un objeto especial con el sello TOP 1 que perdió un conocido en el Lobby.",
                "Derrota a Claudia Sheinbaum en El Palacio Nacional o revísalo con la Lupa.",
                ModItem.CLAUDIA_SHEINBAUM_SPAWN_EGG,
                "entity_claudia_sheinbaum",
                "Claudia Sheinbaum (El Palacio Nacional)",
                "Lo suelta Claudia Sheinbaum al vencerla en el Patio Central.",
                "moto de roque roque objeto especial top 1 reynosa claudia palacio nacional"
        );

        registerSpecialObject(
                list,
                "sixseven",
                "Sixseven",
                DungeonStage.CISTERNA,
                ModItem.SIXSEVEN,
                "El objeto especial Sixseven con el sello TOP 1 de Reynosa Tamaulipas. Estaba en el fondo de La Cisterna con Debani.",
                "Uno de los 6 objetos especiales necesarios para llegar al TOP 1.",
                "Derrota a Debani en La Cisterna o analízalo con la Lupa.",
                ModItem.DAMA_DEL_ABISMO_SPAWN_EGG,
                "entity_dama_del_abismo",
                "Debani (La Cisterna)",
                "Lo suelta Debani al final de La Cisterna.",
                "sixseven 67 objeto especial top 1 reynosa debani cisterna"
        );

        registerSpecialObject(
                list,
                "token_pirata",
                "Token Pirata",
                DungeonStage.ANTI_LON_TERRY,
                ModItem.TOKEN_PIRATA,
                "El sexto objeto especial con sello TOP 1 de Reynosa Tamaulipas. Anti Lon Terry ya lo traía consigo para juntarlo con los otros cinco.",
                "La pieza faltante del grupo de objetos especiales TOP 1.",
                "Enfrenta a Anti Lon Terry en Zona Anti o analízalo con la Lupa.",
                ModItem.ANTI_LON_TERRY_SPAWN_EGG,
                "entity_anti_lon_terry",
                "Anti Lon Terry (Zona Anti)",
                "Lo suelta Anti Lon Terry junto con todos los demás objetos al desintegrarse en Zona Anti.",
                "token pirata objeto especial top 1 reynosa anti lon terry zona anti"
        );

        list.add(EncyclopediaEntry.builder("titulo_top1_reynosa", "Título TOP 1 de Reynosa Tamaulipas")
                .type("Emblema Equipable · Recompensa Final")
                .category(EncyclopediaCategory.ARMOR, EncyclopediaCategory.ACCESSORIES)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.TITULO_TOP1_REYNOSA)
                .description("La fusión de los 6 Objetos Especiales TOP 1 (Milofans, GTA6 en físico, Pormhub, Moto de Roque, Sixseven y Token Pirata). Se equipa en la cabeza, planta el letrero '#1 Reynosa Tamaulipas' arriba de tu jugador, da la protección completa de una armadura de Escarlata y nunca te deja bajar el hambre.")
                .mystery(
                        "La recompensa máxima que se forma cuando los seis objetos TOP 1 se juntan al final de Zona Anti.",
                        "Vence a Anti Lon Terry en Zona Anti o revisa el título con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.TITULO_TOP1_REYNOSA, List.of(
                        new StatInfo("Protección", "Set completo de Escarlata (+20 / +10)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Hambre", "Nunca baja mientras esté equipado", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Visual", "Insignia '#1 Reynosa Tamaulipas'", EncyclopediaEntry.GOLD_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Protección Escarlata Total", "Al ponértelo en la ranura de casco da 20 de armadura y 10 de dureza sin estorbar tus otros espacios.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Hambre Infinita", "Mantiene la barra de comida llena todo el tiempo mientras lo traigas puesto.", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new EffectInfo("Marco TOP 1 de Reynosa", "Igual que los 6 objetos especiales, su caja de descripción lleva el marco pergamino dorado-café.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Botín Final de Zona Anti",
                        SlotRef.link(ModItem.ANTI_LON_TERRY_SPAWN_EGG, "entity_anti_lon_terry"),
                        "Anti Lon Terry lo deja caer al desintegrarse por completo en Zona Anti junto con los 6 objetos especiales."
                ))
                .related("entity_anti_lon_terry", "Ver Anti Lon Terry")
                .keywords("titulo top 1 reynosa tamaulipas emblema corona cabeza armadura escarlata hambre infinita final")
                .build());
    }

    private static void registerSpecialObject(
            List<EncyclopediaEntry> list,
            String id,
            String title,
            DungeonStage stage,
            Item item,
            String description,
            String mysteryHidden,
            String mysteryHint,
            Item sourceIcon,
            String sourceEntryId,
            String sourceLabel,
            String obtainingText,
            String keywords
    ) {
        list.add(EncyclopediaEntry.builder(id, title)
                .type("Objeto Especial · TOP 1 de Reynosa")
                .category(EncyclopediaCategory.MISC, EncyclopediaCategory.ACCESSORIES)
                .stage(stage)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(item)
                .description(description)
                .mystery(mysteryHidden, mysteryHint)
                .stats(
                        new StatInfo("Sello", "TOP 1 de Reynosa Tamaulipas", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Portador", sourceLabel, EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Marco", "Caja pergamino dorado-café", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Parte del Título Final", "Los 6 Objetos Especiales se reconocen por su caja de descripción en pergamino dorado-café y sirven para juntar el Título TOP 1 de Reynosa Tamaulipas.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo conseguirlo",
                        SlotRef.link(sourceIcon, sourceEntryId),
                        obtainingText
                ))
                .related(sourceEntryId, "Ver " + sourceLabel)
                .keywords(keywords)
                .build());
    }

    private static void registerSideQuestAndMaziContent(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("mercancia", "Mercancía")
                .type("Bloque de Carga · Misión Secundaria")
                .category(EncyclopediaCategory.BLOCKS, EncyclopediaCategory.MISC)
                .stage(null)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.MERCANCIA)
                .description("Paca prensada de marihuana amarrada para transportar en volumen. Los mazis la guardan en sus bases militares y El Chapito anda buscando 45 bloques para mover negocio.")
                .mystery(
                        "Bloque prensado que mueven los mazis en sus bases militares.",
                        "Craftea con 9 de Marihuana, sácalo de una Base Militar Mazi o analízalo con la Lupa."
                )
                .stats(
                        new StatInfo("Equivalencia", "9 de Marihuana por bloque", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Uso", "Entrega en equipo a El Chapito (45)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Recompensa", "+8 protección permanente y botín", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .obtaining(
                        ObtainingMethod.shaped(
                                "Mesa de Crafteo (3x3)",
                                Collections.nCopies(9, SlotRef.link(ModItem.MARIJUANA, "marijuana")),
                                SlotRef.of(ModBlocks.MERCANCIA),
                                "Se craftea con 9 unidades de Marihuana y se puede descraftear de vuelta a 9."
                        ),
                        ObtainingMethod.info(
                                "Botín de Bases Militares Mazis",
                                SlotRef.link(ModBlocks.MERCANCIA, "mazi_military_bases"),
                                "Aparece en las 4 variantes de Bases Militares Mazis por el Overworld y también lo suelta Hipler."
                        )
                )
                .related("mazi_military_bases", "Ver Bases Militares Mazis")
                .keywords("mercancia bloque marihuana mazi base militar chapito carga paca")
                .build());

        list.add(EncyclopediaEntry.builder("disco_de_platino", "Disco de Platino")
                .type("Objeto de Misión · Recompensa de Raid")
                .category(EncyclopediaCategory.MISC)
                .stage(null)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.DISCO_DE_PLATINO)
                .description("El disco original de Pi Didi antes de acabar encerrado en La Casa Blanca. Lo traía guardado Hipler, el líder mazi que baja al final de las raids.")
                .mystery(
                        "Disco de platino robado por el comandante de las raids mazis.",
                        "Completa una raid derrotando a Hipler en la última oleada o analízalo con la Lupa."
                )
                .stats(
                        new StatInfo("Origen", "Hipler (última oleada de Raid)", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Entrega", "Pi Didi Prisionero (La Casa Blanca)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Recompensa", "+3 corazones permanentes (equipo)", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Mejora de Equipo", "Al entregarlo a Pi Didi, todo el equipo de Los MoMos gana +3 corazones de vida máxima permanentes.")
                )
                .obtaining(ObtainingMethod.info(
                        "Drop garantizado de Hipler",
                        SlotRef.link(ModItem.HIPLER_SPAWN_EGG, "entity_hipler"),
                        "Hipler lo suelta sí o sí al morir en el último asalto de cualquier raid en una aldea."
                ))
                .related("entity_hipler", "Ver Hipler")
                .keywords("disco platino pi didi hipler raid mazi corazones permanentes recompensa")
                .build());

        list.add(EncyclopediaEntry.builder("entity_hipler", "Hipler")
                .type("Líder Mazi · Jefe de Raid")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.ENTITIES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.HIPLER_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.HIPLER,
                        46.0F, 12.5F, 0.98F, 22.0F, 6.0F, false
                ))
                .description("El comandante mazi de bigote corto que encabeza los asaltos cuando las cosas se ponen serias. Baja en la última oleada de las raids, aguanta bastante castigo y manda llamar refuerzos mazis en pleno pleito.")
                .mystery(
                        "Un mando mazi de rango alto dirige la oleada final de cada raid.",
                        "Provoca una raid en una aldea y llega al último asalto, o analízalo con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.HIPLER, List.of(
                        new StatInfo("Aparición", "Último asalto de cada Raid", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Habilidad", "Invoca refuerzos Mazis", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Aura", "Buff de velocidad y fuerza a Mazis", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Convocatoria Mazi", "Conjura un Mazi con ballesta y un Mazisdor con hacha para presionar al jugador.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Botín Principal", "Siempre suelta el Disco de Platino de Pi Didi junto con bloques de Mercancía.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.DISCO_DE_PLATINO, "Disco de Platino", "Drop garantizado (100%)", "disco_de_platino"),
                        DropInfo.link(ModBlocks.MERCANCIA, "Mercancía", "2 bloques garantizados", "mercancia"),
                        DropInfo.of(Items.EMERALD, "Esmeraldas", "4 a 7 unidades")
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo enfrentarlo",
                        SlotRef.of(Items.OMINOUS_BOTTLE),
                        "Entra a una aldea israelita con Mal Presagio, aguanta todas las oleadas y saldrá al final."
                ))
                .related("disco_de_platino", "Ver Disco de Platino")
                .keywords("hipler mazi lider raid oleada final bigote disco platino refuerzos")
                .build());

        list.add(EncyclopediaEntry.builder("mazi_military_bases", "Bases Militares Mazis")
                .type("Estructuras del Overworld · 4 Variantes")
                .category(EncyclopediaCategory.EXPLORATION, EncyclopediaCategory.STRUCTURES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.MERCANCIA)
                .description("Puestos militares de los mazis repartidos por el Overworld en cuatro diseños distintos. Además de su guarnición armada, todas esconden bloques de Mercancía apilados o bajo llave.")
                .mystery(
                        "Cuatro tipos de fortines mazis vigilan las afueras de las aldeas.",
                        "Explora el Overworld o escanea bloques de Mercancía con la Lupa."
                )
                .stats(
                        new StatInfo("Variantes", "4 diseños militares", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Guarnición", "Mazis, Mazisdores y Mazi Inmortal", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Botín", "Bloques de Mercancía y cofres", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .structureContents(
                        StructureFeatureInfo.of(
                                "1. Puesto Avanzado Clásico",
                                "Torre de madera oscura con carpas laterales, jaulas y 4 bloques de Mercancía en el perímetro.",
                                Items.DARK_OAK_LOG
                        ),
                        StructureFeatureInfo.link(
                                "2. Torre Vigía Blindada",
                                "Atalaya de piedra negra pulida con almenas altas de tiro, campamento de lona y depósito interior con 6 de Mercancía.",
                                Items.POLISHED_BLACKSTONE_BRICKS,
                                "mazi_watchtower_base"
                        ),
                        StructureFeatureInfo.link(
                                "3. Cuartel Blindado de Dos Alas",
                                "Edificio militar fortificado con armería, literas de tropa, puesto de mando y bóveda con 7 de Mercancía.",
                                Items.DEEPSLATE_TILES,
                                "mazi_armored_barracks"
                        ),
                        StructureFeatureInfo.link(
                                "4. Depósito y Búnker de Mercancía",
                                "Patio amurallado con camión de carga (3 de Mercancía) y búnker subterráneo custodiado por un Mazi Inmortal (6 de Mercancía).",
                                Items.BARREL,
                                "mazi_mercancia_depot"
                        )
                )
                .structureSteps(
                        StructureStepInfo.link(
                                1,
                                "Ubica los fortines en el Overworld",
                                "Usa el Radar de Estructuras en modo Base Mazi (Shift + clic derecho) para encontrar cualquiera de sus cuatro variantes.",
                                ModItem.RADAR_ESTRUCTURAS,
                                "radar_estructuras"
                        ),
                        StructureStepInfo.link(
                                2,
                                "Despeja la guarnición Mazi",
                                "Ten cuidado con los capitanes en los parapetos, Evokers y el Mazi Inmortal escondido bajo el depósito.",
                                Items.CROSSBOW,
                                "entity_mazi_pillager"
                        ),
                        StructureStepInfo.link(
                                3,
                                "Reclama la Mercancía y documentos clave",
                                "Revisa cofres y almacenes para juntar Mercancía para El Chapito, el Expediente Cifrado Mazi y la Credencial Diplomática.",
                                ModItem.EXPEDIENTE_CIFRADO_MAZI,
                                "expediente_cifrado_mazi"
                        )
                )
                .drops(
                        DropInfo.link(ModBlocks.MERCANCIA, "Mercancía", "De 4 a 10 bloques según la base", "mercancia"),
                        DropInfo.link(ModItem.EXPEDIENTE_CIFRADO_MAZI, "Expediente Cifrado Mazi", "En cofres de mando del Acto 1", "expediente_cifrado_mazi"),
                        DropInfo.link(ModItem.CREDENCIAL_DIPLOMATICA, "Credencial Diplomática", "Botín de bóvedas del Acto 2", "credencial_diplomatica"),
                        DropInfo.link(ModItem.NAZITOTEM, "Nazitotem", "En el búnker con Mazi Inmortal", "nazitotem")
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo encontrarlas",
                        SlotRef.of(ModBlocks.MERCANCIA),
                        "Generan de forma natural en biomas del Overworld igual que los antiguos puestos de saqueadores."
                ))
                .related("mercancia", "Ver Mercancía")
                .keywords("base militar mazi estructura atalaya cuartel deposito bunker mercancia variantes")
                .build());

        list.add(EncyclopediaEntry.builder("marijuana_infused_food", "Comida Potenciada con Marihuana")
                .type("Comida Potenciada · Cualquier Alimento")
                .category(EncyclopediaCategory.FOOD)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .rarity(EncyclopediaRarity.RARE)
                .cyclingIcon(StoryEncyclopediaEntries::getCurrentCyclingInfusedFoodStack)
                .description("Rodea en cruz cualquier comida del juego con 4 de Marihuana (arriba, abajo, izquierda y derecha) en la mesa de crafteo para potenciarla. Al comerla te da Regeneración I y Resistencia I por 15 segundos; si ya traes alguno de esos efectos activos, sube un nivel (+1) durante esos 15 segundos. Si comes otra antes de que se acabe, no sigue acumulando niveles, nomás reinicia los 15 segundos con esa potencia.")
                .mystery(
                        "Receta en cruz con Marihuana para reforzar cualquier comida del juego con efectos defensivos y regeneración.",
                        "Desbloquea Isla Penstein (Etapa I) o analiza una comida potenciada con la Lupa."
                )
                .stats(
                        new StatInfo("Crafteo", "4 de Marihuana en cruz + comida", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Efecto base", "Regeneración I + Resistencia I (15s)", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Acumulación", "+1 nivel si ya tenías ese efecto", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Reaplicar", "Reinicia 15s sin sumar más niveles", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Boost de Marihuana (15s)", "Aplica Regeneración I y Resistencia I. Si por ejemplo ya tenías Regeneración II, sube a Regeneración III durante 15 segundos y luego vuelve a como estaba.", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new EffectInfo("Sin abuso de niveles", "Comer otra comida potenciada mientras dura el efecto solo reinicia el contador de 15 segundos manteniendo la misma potencia.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo (en cruz)",
                        List.of(
                                SlotRef.empty(), SlotRef.link(ModItem.MARIJUANA, "marijuana"), SlotRef.empty(),
                                SlotRef.link(ModItem.MARIJUANA, "marijuana"), SlotRef.cycling(StoryEncyclopediaEntries::getCurrentCyclingBaseFoodStack, null), SlotRef.link(ModItem.MARIJUANA, "marijuana"),
                                SlotRef.empty(), SlotRef.link(ModItem.MARIJUANA, "marijuana"), SlotRef.empty()
                        ),
                        SlotRef.cycling(StoryEncyclopediaEntries::getCurrentCyclingInfusedFoodStack, null),
                        "Pon cualquier comida al centro y rodéala por sus 4 lados con 4 de Marihuana formando una cruz."
                ))
                .related("marijuana", "Ver Marihuana")
                .keywords("comida potenciada marijuana cruz 4 regeneracion resistencia boost crafteo cualquier alimento")
                .build());
    }

    private static List<Item> cachedInfusableFoods = null;

    private static List<Item> getAllInfusableFoods() {
        if (cachedInfusableFoods != null) {
            return cachedInfusableFoods;
        }
        Set<Item> ordered = new LinkedHashSet<>();
        Item[] featured = new Item[] {
                Items.APPLE,
                Items.COOKED_BEEF,
                Items.GOLDEN_APPLE,
                ModItem.HAMBURGUESA,
                ModItem.GOLDEN_HAMBURGUESA,
                ModItem.KILO_DE_TORTILLAS,
                ModItem.COCA_COLA_3L,
                ModItem.BANANA,
                ModItem.PIZZA_CROMICA,
                Items.BREAD,
                Items.COOKED_PORKCHOP,
                Items.GOLDEN_CARROT
        };
        for (Item item : featured) {
            if (item != null && MarijuanaFoodHelper.canInfuseFood(new ItemStack(item))) {
                ordered.add(item);
            }
        }
        for (Item item : Registries.ITEM) {
            if (MarijuanaFoodHelper.canInfuseFood(new ItemStack(item))) {
                ordered.add(item);
            }
        }
        if (ordered.isEmpty()) {
            ordered.add(Items.APPLE);
        }
        cachedInfusableFoods = List.copyOf(ordered);
        return cachedInfusableFoods;
    }

    private static Item getCurrentCyclingFood() {
        List<Item> foods = getAllInfusableFoods();
        int idx = (int) ((System.currentTimeMillis() / 1000L) % foods.size());
        return foods.get(Math.max(0, idx));
    }

    private static ItemStack getCurrentCyclingBaseFoodStack() {
        return new ItemStack(getCurrentCyclingFood());
    }

    private static ItemStack getCurrentCyclingInfusedFoodStack() {
        return MarijuanaFoodHelper.createInfusedCopy(new ItemStack(getCurrentCyclingFood()));
    }
}
