package pruebano1.modid.item;

import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/** Acceso auxiliar para configurar flechas disparadas por arcos de dungeon. */
public interface DungeonBowArrowAccess {
    void prueba_no1$configureDungeonBowArrow(double baseDamage, int bonusPierceLevel);

    @Nullable
    Vec3d prueba_no1$getLaunchPos();
}
