package pruebano1.modid.village;

import com.google.common.collect.ImmutableSet;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PointOfInterestHelper;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.village.VillagerProfession;
import net.minecraft.world.poi.PointOfInterestType;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.Prueba_no1;

/**
 * Registra el punto de interés y la profesión "Primer Ministro" para los Israelitas.
 */
public final class ModVillagers {

    public static final Identifier PRIME_MINISTER_POI_ID = Identifier.of(Prueba_no1.MOD_ID, "prime_minister_poi");
    public static final RegistryKey<PointOfInterestType> PRIME_MINISTER_POI_KEY = RegistryKey.of(
            RegistryKeys.POINT_OF_INTEREST_TYPE,
            PRIME_MINISTER_POI_ID
    );

    public static final PointOfInterestType PRIME_MINISTER_POI = PointOfInterestHelper.register(
            PRIME_MINISTER_POI_ID,
            1,
            1,
            ModBlocks.PRIME_MINISTER_CARTOGRAPHY_TABLE
    );

    public static final VillagerProfession PRIMER_MINISTRO = Registry.register(
            Registries.VILLAGER_PROFESSION,
            Identifier.of(Prueba_no1.MOD_ID, "primer_ministro"),
            new VillagerProfession(
                    "primer_ministro",
                    entry -> entry.matchesKey(PRIME_MINISTER_POI_KEY),
                    entry -> entry.matchesKey(PRIME_MINISTER_POI_KEY),
                    ImmutableSet.of(),
                    ImmutableSet.of(),
                    SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT
            )
    );

    private ModVillagers() {
    }

    public static void registerModVillagers() {
        Prueba_no1.LOGGER.info("Registrando POI y profesión Primer Ministro (Netanyahu) para " + Prueba_no1.MOD_ID);
    }
}
