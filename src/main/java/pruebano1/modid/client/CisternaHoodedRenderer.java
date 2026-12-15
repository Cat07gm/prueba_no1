package pruebano1.modid.client;

import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.CisternaHoodedEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CisternaHoodedRenderer extends GeoEntityRenderer<CisternaHoodedEntity> {

    private CisternaHoodedRenderer(EntityRendererFactory.Context renderManager, String modelName, float shadowRadius) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, modelName)));
        this.shadowRadius = shadowRadius;
    }

    @Override
    public boolean shouldRender(CisternaHoodedEntity entity, Frustum frustum, double x, double y, double z) {
        return GeoRenderCullHelper.isWithinDistance(entity, x, y, z, 56.0D, 42.0D, 28.0D)
                && super.shouldRender(entity, frustum, x, y, z);
    }

    public static CisternaHoodedRenderer molotov(EntityRendererFactory.Context context) {
        return new CisternaHoodedRenderer(context, "cisterna_hooded_molotov", 0.5F);
    }

    public static CisternaHoodedRenderer sign(EntityRendererFactory.Context context) {
        return new CisternaHoodedRenderer(context, "cisterna_hooded_sign", 0.5F);
    }

    public static CisternaHoodedRenderer gas(EntityRendererFactory.Context context) {
        return new CisternaHoodedRenderer(context, "cisterna_hooded_gas", 0.5F);
    }

    public static CisternaHoodedRenderer bloated(EntityRendererFactory.Context context) {
        return new CisternaHoodedRenderer(context, "cisterna_hooded_bloated", 0.72F);
    }

    public static CisternaHoodedRenderer feminista(EntityRendererFactory.Context context) {
        return new CisternaHoodedRenderer(context, "feminista", 0.5F);
    }
}
