package pruebano1.modid.client;

import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.entity.mob.IllagerEntity;

public class MaziRenderState extends BipedEntityRenderState {
    public IllagerEntity.State illagerState = IllagerEntity.State.NEUTRAL;
    public int skinVariant;
}
