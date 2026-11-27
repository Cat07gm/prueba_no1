package pruebano1.modid;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModParticles {

    public static final SimpleParticleType HELLO_KITTY = Registry.register(
            Registries.PARTICLE_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "hello_kitty"),
            FabricParticleTypes.simple(true)
    );

    public static final SimpleParticleType WEED_LEAF = Registry.register(
            Registries.PARTICLE_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "weed_leaf"),
            FabricParticleTypes.simple(true)
    );

    public static final SimpleParticleType ENCAPSULATED_VIRUS = Registry.register(
            Registries.PARTICLE_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "encapsulated_virus"),
            FabricParticleTypes.simple(true)
    );

    public static final SimpleParticleType CHARLIE_WEAPON = Registry.register(
            Registries.PARTICLE_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "charlie_weapon"),
            FabricParticleTypes.simple(true)
    );

    public static final SimpleParticleType VALII_PINK_PETAL = Registry.register(
            Registries.PARTICLE_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "valii_pink_petal"),
            FabricParticleTypes.simple(true)
    );

    public static final SimpleParticleType VALII_WHITE_FLOWER = Registry.register(
            Registries.PARTICLE_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "valii_white_flower"),
            FabricParticleTypes.simple(true)
    );

    public static final SimpleParticleType ASTRALITA_STAR = Registry.register(
            Registries.PARTICLE_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "astralita_star"),
            FabricParticleTypes.simple(true)
    );

    public static void registerModParticles() {
        Prueba_no1.LOGGER.info("Registrando partículas personalizadas para " + Prueba_no1.MOD_ID);
    }
}
