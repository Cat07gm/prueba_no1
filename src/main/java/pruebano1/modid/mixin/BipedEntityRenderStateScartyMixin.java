package pruebano1.modid.mixin;

import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import pruebano1.modid.client.ScartyRenderStateAccess;

@Mixin(BipedEntityRenderState.class)
public abstract class BipedEntityRenderStateScartyMixin implements ScartyRenderStateAccess {

    @Unique
    private int pruebaNo1$scartyEntityId = -1;

    @Unique
    private float pruebaNo1$scartyFlyBlend = -1.0F;

    @Override
    public int pruebaNo1$getScartyEntityId() {
        return this.pruebaNo1$scartyEntityId;
    }

    @Override
    public void pruebaNo1$setScartyEntityId(int entityId) {
        this.pruebaNo1$scartyEntityId = entityId;
    }

    @Override
    public float pruebaNo1$getScartyFlyBlend() {
        return this.pruebaNo1$scartyFlyBlend;
    }

    @Override
    public void pruebaNo1$setScartyFlyBlend(float flyBlend) {
        this.pruebaNo1$scartyFlyBlend = flyBlend;
    }
}
