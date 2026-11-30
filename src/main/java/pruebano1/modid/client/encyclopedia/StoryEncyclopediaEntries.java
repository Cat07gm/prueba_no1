package pruebano1.modid.client.encyclopedia;

import net.minecraft.item.Item;
import pruebano1.modid.ModItem;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.EffectInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.EntityPreviewConfig;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.ObtainingMethod;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.SlotRef;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.StatInfo;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.List;

import static pruebano1.modid.client.encyclopedia.EncyclopediaRegistry.buildEntityStats;
import static pruebano1.modid.client.encyclopedia.EncyclopediaRegistry.buildGearStats;

/**
 * Entradas de enciclopedia para los NPCs nuevos de historia, los 6 Objetos Especiales TOP 1
 * y el Título TOP 1 de Reynosa Tamaulipas.
 */
final class StoryEncyclopediaEntries {

    private StoryEncyclopediaEntries() {
    }

    static void registerAll(List<EncyclopediaEntry> list) {
        registerStoryNpcs(list);
        registerTop1ObjectsAndTitle(list);
    }

    private static void registerStoryNpcs(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("entity_roque", "Roque")
                .type("Compañero de la Uni · Lobby")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(null)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.ROQUE_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.ROQUE,
                        72.0F, 18.0F, 0.85F, 0.0F, 6.0F, false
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
                .type("Perro Único · Casino Draftea")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(null)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.CHURRUMAIS_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.CHURRUMAIS,
                        86.0F, 22.0F, 0.55F, 0.0F, 6.0F, false
                ))
                .description("El chihuahua café de Guardia Tony que se perdió y apareció en la primera aldea israelita que encuentran Los MoMos. No flota ni corre recio: anda pegado al suelo arrastrando las dos patas de atrás mientras se empuja con las puras de enfrente. Si lo llevan de regreso con Tony en Draftea suelta paro de recompensa, aunque Tony diga que mejor lo hubieran dejado allá.")
                .mystery(
                        "El perro extraviado de Guardia Tony anda en alguna aldea israelita.",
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
                .keywords("churrumais perro chihuahua cafe tony draftea aldea israelita lento")
                .build());

        list.add(EncyclopediaEntry.builder("entity_ziox", "Ziox")
                .type("Hermano Mayor de Lon Terry · Aliado")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(null)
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
}
