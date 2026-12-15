package pruebano1.modid.item;

import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/** Acceso auxiliar para configurar flechas disparadas por arcos de dungeon. */
public interface DungeonBowArrowAccess {
    void prueba_no1$configureDungeonBowArrow(
            DungeonBowItem.Kind kind,
            double baseDamage,
            int bonusPierceLevel,
            int rolledAbilityMask
    );

    @Nullable
    Vec3d prueba_no1$getLaunchPos();

    @Nullable
    DungeonBowItem.Kind prueba_no1$getBowKind();

    int prueba_no1$getRolledAbilityMask();

    void prueba_no1$applyClientSync(DungeonBowItem.Kind kind, int rolledAbilityMask);
}
