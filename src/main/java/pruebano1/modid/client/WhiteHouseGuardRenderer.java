package pruebano1.modid.client;

import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.WhiteHouseGuardEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class WhiteHouseGuardRenderer extends GeoEntityRenderer<WhiteHouseGuardEntity> {

    private WhiteHouseGuardRenderer(EntityRendererFactory.Context renderManager, String modelName) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, modelName)));
        this.shadowRadius = 0.5F;
    }

    @Override
    public boolean shouldRender(WhiteHouseGuardEntity entity, Frustum frustum, double x, double y, double z) {
        return GeoRenderCullHelper.isWithinDistance(entity, x, y, z, 56.0D, 42.0D, 28.0D)
                && super.shouldRender(entity, frustum, x, y, z);
    }

    public static WhiteHouseGuardRenderer pistol(EntityRendererFactory.Context context) {
        return new WhiteHouseGuardRenderer(context, "white_house_guard_pistol");
    }

    public static WhiteHouseGuardRenderer rifle(EntityRendererFactory.Context context) {
        return new WhiteHouseGuardRenderer(context, "white_house_guard_rifle");
    }

    public static WhiteHouseGuardRenderer bazooka(EntityRendererFactory.Context context) {
        return new WhiteHouseGuardRenderer(context, "white_house_guard_bazooka");
    }
}
