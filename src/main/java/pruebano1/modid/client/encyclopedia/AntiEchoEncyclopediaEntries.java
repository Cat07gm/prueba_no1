package pruebano1.modid.client.encyclopedia;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.EffectInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.EntityPreviewConfig;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.ObtainingMethod;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.SlotRef;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.StatInfo;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.List;
import java.util.function.Supplier;

import static pruebano1.modid.client.encyclopedia.EncyclopediaRegistry.buildEntityStats;

/** Entradas de la Etapa VI para las versiones Anti (ecos glitcheados) de los jefes anteriores. */
final class AntiEchoEncyclopediaEntries {

    private AntiEchoEncyclopediaEntries() {
    }

    static void registerAll(List<EncyclopediaEntry> list) {
        add(list, "anti_jefri_penstein", "Anti Jefri Penstein", "entity_jefri_penstein", "Jefri Penstein",
                () -> ModEntities.JEFRI_PENSTEIN, 50.0F, 13.0F, 1.05F,
                "Eco corrupto de Jefri Penstein, el patrón de Isla Penstein. Regresa con colores invertidos, textura glitcheada y la misma brutalidad cuerpo a cuerpo, pero ahora al servicio de Anti Lon Terry.",
                "Ronda 1 de Clones (con Anti José Torres y Anti Debani)",
                "Aparece tras bajar la Fase 1 de Anti Lon Terry, peleando junto a Anti José Torres y Anti Debani.",
                "anti jefri penstein clon eco glitch modo diablo zona anti etapa 6");
        add(list, "anti_jose_torres", "Anti José Torres", "entity_jose_torres", "José Torres",
                () -> ModEntities.JOSE_TORRES, 50.0F, 13.0F, 1.05F,
                "Eco corrupto de José Torres que conserva sus ataques musicales, ahora con daño glitch y su acordeón distorsionado por la Zona Anti.",
                "Ronda 1 de Clones (con Anti Jefri y Anti Debani)",
                "Aparece tras bajar la Fase 1 de Anti Lon Terry, peleando junto a Anti Jefri Penstein y Anti Debani.",
                "anti jose torres jhoseph towers clon eco glitch acordeon zona anti etapa 6");
        add(list, "anti_charlie_kirk", "Anti Charlie Kirk", "entity_charlie_kirk", "Charlie Kirk",
                () -> ModEntities.CHARLIE_KIRK, 50.0F, 13.0F, 1.05F,
                "Eco corrupto del jefe de La Casa Blanca. Repite sus discursos y ataques con la imagen rota en glitches, y no viene solo: Anti Donald Trump lo acompaña.",
                "Ronda 2 de Clones (con Anti Trump y Anti Claudia)",
                "Aparece tras bajar la Fase 2 de Anti Lon Terry junto a Anti Donald Trump y Anti Claudia Sheinbaum.",
                "anti charlie kirk clon eco glitch casa blanca zona anti etapa 6");
        add(list, "anti_donald_trump", "Anti Donald Trump", "entity_donald_trump", "Donald Trump",
                () -> ModEntities.DONALD_TRUMP, 50.0F, 13.0F, 1.05F,
                "Eco corrupto de Donald Trump. Sigue siendo el respaldo de Charlie Kirk, ahora con colores invertidos y una presencia distorsionada.",
                "Ronda 2 de Clones (apoyo de Anti Charlie)",
                "Aparece acompañando a Anti Charlie Kirk en la segunda ronda de clones de Anti Lon Terry.",
                "anti donald trump clon eco glitch casa blanca zona anti etapa 6");
        add(list, "anti_claudia_sheinbaum", "Anti Claudia Sheinbaum", "entity_claudia_sheinbaum", "Claudia Sheinbaum",
                () -> ModEntities.CLAUDIA_SHEINBAUM, 50.0F, 13.0F, 1.05F,
                "Eco corrupto de la jefa del Palacio Nacional. Mantiene sus ataques y su porte presidencial, pero cubierta de estática y colores invertidos.",
                "Ronda 2 de Clones (con Anti Charlie y Anti Trump)",
                "Aparece tras bajar la Fase 2 de Anti Lon Terry junto a Anti Charlie Kirk y Anti Donald Trump.",
                "anti claudia sheinbaum clon eco glitch palacio nacional zona anti etapa 6");
        add(list, "anti_dama_del_abismo", "Anti Debani (Dama del Abismo)", "entity_dama_del_abismo", "Debani",
                () -> ModEntities.DAMA_DEL_ABISMO, 50.0F, 13.0F, 1.05F,
                "Eco corrupto de Debani, la vieja de La Cisterna. Aparece directamente con su forma brillante de segunda fase, envuelta en glitches.",
                "Ronda 1 de Clones (con Anti Jefri y Anti José Torres)",
                "Aparece tras bajar la Fase 1 de Anti Lon Terry junto a Anti Jefri Penstein y Anti José Torres.",
                "anti debani dama del abismo clon eco glitch cisterna zona anti etapa 6");
    }

    private static void add(
            List<EncyclopediaEntry> list,
            String id,
            String name,
            String originalEntryId,
            String originalName,
            Supplier<? extends EntityType<? extends LivingEntity>> type,
            float showcaseScale,
            float gridScale,
            float offsetY,
            String description,
            String appearance,
            String appearanceDetail,
            String keywords
    ) {
        list.add(EncyclopediaEntry.builder(id, name)
                .type("Eco Anti · Entidad")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.ANTI_ERROR_CORE)
                .entityPreview(EntityPreviewConfig.anti(type, showcaseScale, gridScale, offsetY, 22.0F, 8.0F))
                .description(description)
                .mystery(
                        "Un eco glitcheado de un jefe que ya derrotaste.",
                        "Llega a la Etapa VI (Zona Anti) y derrótalo durante las oleadas de clones invocadas por Anti Lon Terry."
                )
                .statsSupplier(() -> buildEntityStats(type.get(), List.of(
                        new StatInfo("Peligro", "Eco Anti", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Original", originalName, EncyclopediaEntry.CYAN_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Corrupción Anti", "Mismos ataques que " + originalName + ", con colores invertidos, temblor glitch y aura corrupta. No ataca a otros miembros del equipo Anti.", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new EffectInfo(appearance, appearanceDetail, EncyclopediaEntry.RED_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Zona Anti (El End)",
                        SlotRef.link(ModBlocks.ANTI_ERROR_CORE.asItem(), "anti_lon_terry_dungeon"),
                        appearanceDetail
                ))
                .related(originalEntryId, "Ver " + originalName + " original")
                .keywords(keywords)
                .build());
    }
}
