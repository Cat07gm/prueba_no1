package pruebano1.modid.world;

import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * Acceso limpio al identificador de plantilla interno de SinglePoolElement sin depender de toString().
 */
public interface SinglePoolElementIdAccess {
    @Nullable
    Identifier pruebaNo1$getLocationId();
}
