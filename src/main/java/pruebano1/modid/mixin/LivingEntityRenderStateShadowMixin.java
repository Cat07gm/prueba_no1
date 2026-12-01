package pruebano1.modid.mixin;

import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import pruebano1.modid.client.LivingEntityShadowRenderStateAccess;

@Mixin(LivingEntityRenderState.class)
public abstract class LivingEntityRenderStateShadowMixin implements LivingEntityShadowRenderStateAccess {

    @Unique
    private boolean pruebaNo1$armandoShadow = false;

    @Override
    public boolean pruebaNo1$isArmandoShadow() {
        return this.pruebaNo1$armandoShadow;
    }

    @Override
    public void pruebaNo1$setArmandoShadow(boolean shadow) {
        this.pruebaNo1$armandoShadow = shadow;
    }
}
