package pruebano1.modid.client;

import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.CharlieKirkAllyEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CharlieKirkAllyRenderer extends GeoEntityRenderer<CharlieKirkAllyEntity> {
    public CharlieKirkAllyRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, "charlie_kirk")));
        this.shadowRadius = 0.5F;
    }

    @Override
    public boolean shouldRender(CharlieKirkAllyEntity entity, Frustum frustum, double x, double y, double z) {
        return GeoRenderCullHelper.isWithinDistance(entity, x, y, z, 44.0D, 34.0D, 26.0D)
                && super.shouldRender(entity, frustum, x, y, z);
    }
}
