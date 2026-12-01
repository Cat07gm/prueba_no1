package pruebano1.modid.mixin;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Módulo principal e implementación del sistema. */
@Mixin(HandledScreen.class)
public interface HandledScreenAccessor {

    @Accessor("x")
    int pruebaNo1$getX();

    @Accessor("y")
    int pruebaNo1$getY();

    @Accessor("backgroundWidth")
    int pruebaNo1$getBackgroundWidth();

    @Accessor("backgroundHeight")
    int pruebaNo1$getBackgroundHeight();
}
