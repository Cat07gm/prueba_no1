package pruebano1.modid.mixin;

import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import pruebano1.modid.client.AstralitaSpikeRenderStateAccess;

@Mixin(BipedEntityRenderState.class)
public abstract class BipedEntityRenderStateSpikeMixin implements AstralitaSpikeRenderStateAccess {

    @Unique
    private float pruebaNo1$astralitaSpikeRatio;

    @Unique
    private boolean pruebaNo1$hasAstralitaSpikeRatio;

    @Override
    public float pruebaNo1$getAstralitaSpikeRatio() {
        return this.pruebaNo1$astralitaSpikeRatio;
    }

    @Override
    public void pruebaNo1$setAstralitaSpikeRatio(float ratio) {
        this.pruebaNo1$astralitaSpikeRatio = ratio;
        this.pruebaNo1$hasAstralitaSpikeRatio = true;
    }

    @Override
    public boolean pruebaNo1$hasAstralitaSpikeRatio() {
        return this.pruebaNo1$hasAstralitaSpikeRatio;
    }
}
