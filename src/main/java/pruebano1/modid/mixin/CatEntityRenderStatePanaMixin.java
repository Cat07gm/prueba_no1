package pruebano1.modid.mixin;

import net.minecraft.client.render.entity.state.CatEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import pruebano1.modid.client.CatRenderStatePanaAccess;
import pruebano1.modid.entity.CatPanaAccess;

@Mixin(CatEntityRenderState.class)
public abstract class CatEntityRenderStatePanaMixin implements CatRenderStatePanaAccess {

    @Unique
    private byte pruebaNo1$panaMode = CatPanaAccess.PANA_NONE;

    @Unique
    private float pruebaNo1$panaAge = 0.0F;

    @Override
    public byte pruebaNo1$getPanaMode() {
        return this.pruebaNo1$panaMode;
    }

    @Override
    public void pruebaNo1$setPanaMode(byte mode) {
        this.pruebaNo1$panaMode = mode;
    }

    @Override
    public float pruebaNo1$getPanaAge() {
        return this.pruebaNo1$panaAge;
    }

    @Override
    public void pruebaNo1$setPanaAge(float age) {
        this.pruebaNo1$panaAge = age;
    }
}
