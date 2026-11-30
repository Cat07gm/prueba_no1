package pruebano1.modid;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.util.Identifier;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.PlacedFeature;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.world.ModStructures;

public class ModWorldGeneration {

    // Mena de piedra: capas positivas donde también sale el diamante (Y=0 a Y=16)
    public static final RegistryKey<PlacedFeature> SCARLET_ORE_PLACED_KEY = RegistryKey.of(
            RegistryKeys.PLACED_FEATURE,
            Identifier.of(Prueba_no1.MOD_ID, "scarlet_ore_placed")
    );

    // Mena de pizarra profunda: únicamente en capas negativas (Y=-64 a Y=-1)
    public static final RegistryKey<PlacedFeature> DEEPSLATE_SCARLET_ORE_PLACED_KEY = RegistryKey.of(
            RegistryKeys.PLACED_FEATURE,
            Identifier.of(Prueba_no1.MOD_ID, "deepslate_scarlet_ore_placed")
    );

    // Etapa IV (Salario Imperial): Jade Volcánico profundo (Y=-64 a Y=-12)
    public static final RegistryKey<PlacedFeature> JADE_VOLCANICO_ORE_PLACED_KEY = RegistryKey.of(
            RegistryKeys.PLACED_FEATURE,
            Identifier.of(Prueba_no1.MOD_ID, "deepslate_jade_volcanico_ore_placed")
    );

    // Etapa V (Anorita): Geoda Sombría (incrustada en geodas) + veta profunda (Y=-64 a Y=-36)
    public static final RegistryKey<PlacedFeature> ANORITA_GEODE_ORE_PLACED_KEY = RegistryKey.of(
            RegistryKeys.PLACED_FEATURE,
            Identifier.of(Prueba_no1.MOD_ID, "anorita_geode_ore_placed")
    );
    public static final RegistryKey<PlacedFeature> ANORITA_DEEP_ORE_PLACED_KEY = RegistryKey.of(
            RegistryKeys.PLACED_FEATURE,
            Identifier.of(Prueba_no1.MOD_ID, "anorita_deep_ore_placed")
    );

    // Etapa VI (Astralita Crómica): En el End (islas entre Y=12 y Y=76)
    public static final RegistryKey<PlacedFeature> ASTRALITA_ORE_PLACED_KEY = RegistryKey.of(
            RegistryKeys.PLACED_FEATURE,
            Identifier.of(Prueba_no1.MOD_ID, "astralita_ore_placed")
    );

    public static void generateModWorldGen() {
        Prueba_no1.LOGGER.info("Registrando generación de menas y estructuras en el mundo para " + Prueba_no1.MOD_ID);

        BiomeModifications.addFeature(
                BiomeSelectors.foundInOverworld(),
                GenerationStep.Feature.UNDERGROUND_ORES,
                SCARLET_ORE_PLACED_KEY
        );

        BiomeModifications.addFeature(
                BiomeSelectors.foundInOverworld(),
                GenerationStep.Feature.UNDERGROUND_ORES,
                DEEPSLATE_SCARLET_ORE_PLACED_KEY
        );

        BiomeModifications.addFeature(
                BiomeSelectors.foundInOverworld(),
                GenerationStep.Feature.UNDERGROUND_ORES,
                JADE_VOLCANICO_ORE_PLACED_KEY
        );

        BiomeModifications.addFeature(
                BiomeSelectors.foundInOverworld(),
                GenerationStep.Feature.UNDERGROUND_ORES,
                ANORITA_GEODE_ORE_PLACED_KEY
        );

        BiomeModifications.addFeature(
                BiomeSelectors.foundInOverworld(),
                GenerationStep.Feature.UNDERGROUND_ORES,
                ANORITA_DEEP_ORE_PLACED_KEY
        );

        BiomeModifications.addFeature(
                BiomeSelectors.foundInTheEnd(),
                GenerationStep.Feature.UNDERGROUND_ORES,
                ASTRALITA_ORE_PLACED_KEY
        );

        BiomeModifications.addFeature(
                BiomeSelectors.foundInTheEnd(),
                GenerationStep.Feature.VEGETAL_DECORATION,
                ModStructures.ASTRAL_CORAL_PLANT_PLACED_KEY
        );

        // Sexta Gran Dungeon única en El End: "Zona Anti · Anti Lon Terry"
        BiomeModifications.addFeature(
                BiomeSelectors.foundInTheEnd(),
                GenerationStep.Feature.SURFACE_STRUCTURES,
                ModStructures.ANTI_LON_TERRY_DUNGEON_PLACED_KEY
        );

        // Generador completo de los 520x520 bloques de la Isla Penstein
        BiomeModifications.addFeature(
                BiomeSelectors.foundInOverworld(),
                GenerationStep.Feature.SURFACE_STRUCTURES,
                ModStructures.ISLA_PENSTEIN_PLACED_KEY
        );

        // Generador único del casino "Draftea Tony Diaz" cerca del spawn inicial
        BiomeModifications.addFeature(
                BiomeSelectors.foundInOverworld(),
                GenerationStep.Feature.SURFACE_STRUCTURES,
                ModStructures.DRAFTEA_CASINO_PLACED_KEY
        );

        // Torre única del Lobby principal en el punto de aparición del mundo
        BiomeModifications.addFeature(
                BiomeSelectors.foundInOverworld(),
                GenerationStep.Feature.SURFACE_STRUCTURES,
                ModStructures.LOBBY_TOWER_PLACED_KEY
        );

        // Segunda Gran Dungeon única en biomas de nieve: "La Casa de José Torres" (420x420 bloques)
        BiomeModifications.addFeature(
                BiomeSelectors.foundInOverworld(),
                GenerationStep.Feature.SURFACE_STRUCTURES,
                ModStructures.CASA_JOSE_TORRES_PLACED_KEY
        );

        // Tercera Gran Dungeon única: "La Casa Blanca" (448x448 bloques)
        BiomeModifications.addFeature(
                BiomeSelectors.foundInOverworld(),
                GenerationStep.Feature.SURFACE_STRUCTURES,
                ModStructures.CASA_BLANCA_PLACED_KEY
        );

        // Cuarta Gran Dungeon única: "El Palacio Nacional de México" (480x480 bloques)
        BiomeModifications.addFeature(
                BiomeSelectors.foundInOverworld(),
                GenerationStep.Feature.SURFACE_STRUCTURES,
                ModStructures.PALACIO_NACIONAL_PLACED_KEY
        );

        // Quinta Gran Dungeon única: "La Cisterna" (240x240 bloques en bosque neblinoso + cisterna profunda)
        BiomeModifications.addFeature(
                BiomeSelectors.foundInOverworld(),
                GenerationStep.Feature.SURFACE_STRUCTURES,
                ModStructures.CISTERNA_PLACED_KEY
        );

        // Limpieza posterior a la vegetación del bioma para La Casa Blanca (evitar lianas flotantes y árboles en caminos/vistas)
        BiomeModifications.addFeature(
                BiomeSelectors.foundInOverworld(),
                GenerationStep.Feature.TOP_LAYER_MODIFICATION,
                ModStructures.CASA_BLANCA_CLEANUP_PLACED_KEY
        );

        // Mejora visual de aldeas Israelitas (bordillos de calles, mesa del Primer Ministro y postes con cables)
        BiomeModifications.addFeature(
                BiomeSelectors.foundInOverworld(),
                GenerationStep.Feature.TOP_LAYER_MODIFICATION,
                ModStructures.VILLAGE_ENHANCEMENT_PLACED_KEY
        );

        // Permitir que los 4 niños spawneen en toda el área de 520x520 de la Isla Penstein
        // (ModEntities.canIslandChildSpawn filtra para que SOLO aparezcan dentro de la Isla Penstein)
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_OCEAN), SpawnGroup.MONSTER, ModEntities.YOSTIN_BIBER, 30, 2, 3);
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_OCEAN), SpawnGroup.MONSTER, ModEntities.VITOR_JUGO, 20, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_OCEAN), SpawnGroup.MONSTER, ModEntities.FER_OVILLA, 25, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_OCEAN), SpawnGroup.MONSTER, ModEntities.VALENTINA_PRIETA, 25, 1, 2);

        // Agentes de Seguridad de La Casa Blanca (peso total 110 = +10% sobre el 100 de Isla Penstein; filtrado a La Casa Blanca)
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), SpawnGroup.MONSTER, ModEntities.WHITE_HOUSE_GUARD_PISTOL, 48, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), SpawnGroup.MONSTER, ModEntities.WHITE_HOUSE_GUARD_RIFLE, 44, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), SpawnGroup.MONSTER, ModEntities.WHITE_HOUSE_GUARD_BAZOOKA, 18, 1, 2);

        // Integrantes de La Casa de José Torres (peso total 105; filtrado exclusivamente dentro de La Casa de José Torres)
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), SpawnGroup.MONSTER, ModEntities.GUSGRI, 28, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), SpawnGroup.MONSTER, ModEntities.TIA_KARI, 26, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), SpawnGroup.MONSTER, ModEntities.CARLITA, 26, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), SpawnGroup.MONSTER, ModEntities.GRUPO_FIRME, 25, 1, 2);

        // Evento único (Día 80+): Creepers en todas las dimensiones (filtrados antes del Día 80 en DimensionalCreeperSpawnMixin)
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(BiomeKeys.WARPED_FOREST, BiomeKeys.CRIMSON_FOREST),
                SpawnGroup.MONSTER, EntityType.CREEPER, 4, 1, 2
        );
        BiomeModifications.addSpawn(
                BiomeSelectors.foundInTheNether().and(BiomeSelectors.excludeByKey(BiomeKeys.WARPED_FOREST, BiomeKeys.CRIMSON_FOREST)),
                SpawnGroup.MONSTER, EntityType.CREEPER, 28, 1, 2
        );
        BiomeModifications.addSpawn(
                BiomeSelectors.foundInTheEnd(),
                SpawnGroup.MONSTER, EntityType.CREEPER, 3, 1, 2
        );
        BiomeModifications.addSpawn(
                ctx -> !BiomeSelectors.foundInOverworld().test(ctx)
                        && !BiomeSelectors.foundInTheNether().test(ctx)
                        && !BiomeSelectors.foundInTheEnd().test(ctx),
                SpawnGroup.MONSTER, EntityType.CREEPER, 20, 1, 2
        );
    }
}
