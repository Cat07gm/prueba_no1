package pruebano1.modid.mixin;

import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Módulo principal e implementación del sistema. */
@Mixin(Slot.class)
public interface SlotAccessor {

    @Mutable
    @Accessor("x")
    void pruebaNo1$setX(int x);

    @Mutable
    @Accessor("y")
    void pruebaNo1$setY(int y);
}
