package pruebano1.modid.world;

import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.world.gen.structure.Structure;
import pruebano1.modid.Prueba_no1;

public final class ModTags {

    public static final TagKey<Structure> MODERN_ESTABLISHMENTS = TagKey.of(
            RegistryKeys.STRUCTURE,
            Identifier.of(Prueba_no1.MOD_ID, "modern_establishments")
    );

    public static final TagKey<Structure> MAZI_MILITARY_BASES = TagKey.of(
            RegistryKeys.STRUCTURE,
            Identifier.of(Prueba_no1.MOD_ID, "mazi_military_bases")
    );

    private ModTags() {
    }
}
