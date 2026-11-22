package pruebano1.modid.world;

import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;

import java.util.Optional;

/**
 * Regla global de selección de biomas terrestres para las dungeons del Overworld
 * (a excepción de Isla Penstein, que se genera en océano profundo):
 * - Exige biomas templados de pasto verde y precipitación normal.
 * - Excluye explícitamente sabanas, desiertos, badlands, biomas helados/nevados,
 *   pantanos, campos de setas, pale garden y biomas costeros/oceánicos.
 */
public final class GreenGrassBiomeHelper {

    private GreenGrassBiomeHelper() {
    }

    public static boolean isGreenGrassBiomeExcludingSavanna(RegistryEntry<Biome> biomeEntry, BlockPos pos) {
        if (biomeEntry.isIn(BiomeTags.IS_OCEAN)
                || biomeEntry.isIn(BiomeTags.IS_DEEP_OCEAN)
                || biomeEntry.isIn(BiomeTags.IS_RIVER)
                || biomeEntry.isIn(BiomeTags.IS_BEACH)
                || biomeEntry.isIn(BiomeTags.IS_SAVANNA)
                || biomeEntry.isIn(BiomeTags.IS_BADLANDS)) {
            return false;
        }

        Optional<RegistryKey<Biome>> keyOpt = biomeEntry.getKey();
        if (keyOpt.isPresent()) {
            RegistryKey<Biome> key = keyOpt.get();
            if (key == BiomeKeys.SAVANNA
                    || key == BiomeKeys.SAVANNA_PLATEAU
                    || key == BiomeKeys.WINDSWEPT_SAVANNA
                    || key == BiomeKeys.DESERT
                    || key == BiomeKeys.ERODED_BADLANDS
                    || key == BiomeKeys.WOODED_BADLANDS
                    || key == BiomeKeys.BADLANDS
                    || key == BiomeKeys.MUSHROOM_FIELDS
                    || key == BiomeKeys.PALE_GARDEN
                    || key == BiomeKeys.SWAMP
                    || key == BiomeKeys.MANGROVE_SWAMP
                    || key == BiomeKeys.STONY_SHORE
                    || key == BiomeKeys.STONY_PEAKS
                    || key == BiomeKeys.WINDSWEPT_GRAVELLY_HILLS
                    || key == BiomeKeys.SNOWY_PLAINS
                    || key == BiomeKeys.SNOWY_TAIGA
                    || key == BiomeKeys.ICE_SPIKES
                    || key == BiomeKeys.GROVE
                    || key == BiomeKeys.SNOWY_SLOPES
                    || key == BiomeKeys.FROZEN_PEAKS
                    || key == BiomeKeys.JAGGED_PEAKS
                    || key == BiomeKeys.SNOWY_BEACH) {
                return false;
            }
        }

        Biome biome = biomeEntry.value();
        if (!biome.hasPrecipitation()) {
            return false;
        }
        return !biome.isCold(pos, 64);
    }

    /**
     * Variante específica para bosques verdes templados (ideal para "La Cisterna"):
     * cumple toda la regla de pasto verde sin sabana y pertenece a un bioma de bosque verde.
     */
    public static boolean isGreenForestBiome(RegistryEntry<Biome> biomeEntry, BlockPos pos) {
        if (!isGreenGrassBiomeExcludingSavanna(biomeEntry, pos)) {
            return false;
        }
        Optional<RegistryKey<Biome>> keyOpt = biomeEntry.getKey();
        if (keyOpt.isPresent()) {
            RegistryKey<Biome> key = keyOpt.get();
            if (key == BiomeKeys.PALE_GARDEN || key == BiomeKeys.WINDSWEPT_FOREST) {
                return false;
            }
            if (key == BiomeKeys.FOREST
                    || key == BiomeKeys.FLOWER_FOREST
                    || key == BiomeKeys.BIRCH_FOREST
                    || key == BiomeKeys.OLD_GROWTH_BIRCH_FOREST
                    || key == BiomeKeys.DARK_FOREST) {
                return true;
            }
        }
        return biomeEntry.isIn(BiomeTags.IS_FOREST);
    }
}
