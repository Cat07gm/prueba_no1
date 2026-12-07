package pruebano1.modid.mixin;

import net.minecraft.client.render.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(RenderLayer.MultiPhase.class)
public interface RenderLayerMultiPhaseAccessor {

    @Invoker("getPhases")
    RenderLayer.MultiPhaseParameters pruebaNo1$getPhases();
}
