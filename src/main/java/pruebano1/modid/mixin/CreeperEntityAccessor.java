package pruebano1.modid.mixin;

import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.mob.CreeperEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Expone el TrackedData privado CHARGED de CreeperEntity para activar creepers cargados en eventos por día.
 */
@Mixin(CreeperEntity.class)
public interface CreeperEntityAccessor {

    @Accessor("CHARGED")
    static TrackedData<Boolean> pruebaNo1$getCharged() {
        throw new AssertionError();
    }
}
