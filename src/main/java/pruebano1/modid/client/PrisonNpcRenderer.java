package pruebano1.modid.client;

import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.ChapitoEntity;
import pruebano1.modid.entity.MaduroEntity;
import pruebano1.modid.entity.WhiteHousePrisonerEntity;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class PrisonNpcRenderer<T extends PathAwareEntity & GeoEntity> extends GeoEntityRenderer<T> {

    private final boolean translucent;

    private PrisonNpcRenderer(EntityRendererFactory.Context context, String modelName, float shadowRadius, boolean translucent) {
        super(context, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, modelName)));
        this.shadowRadius = shadowRadius;
        this.translucent = translucent;
    }

    public static PrisonNpcRenderer<ChapitoEntity> chapito(EntityRendererFactory.Context context) {
        return new PrisonNpcRenderer<>(context, "chapito", 0.48F, false);
    }

    public static PrisonNpcRenderer<MaduroEntity> maduro(EntityRendererFactory.Context context) {
        return new PrisonNpcRenderer<>(context, "maduro", 0.50F, false);
    }

    public static PrisonNpcRenderer<WhiteHousePrisonerEntity> piDidiPrisionero(EntityRendererFactory.Context context) {
        return new PrisonNpcRenderer<>(context, "pi_didi", 0.52F, true);
    }

    @Override
    public boolean shouldRender(T entity, Frustum frustum, double x, double y, double z) {
        return GeoRenderCullHelper.isWithinDistance(entity, x, y, z, 44.0D, 34.0D, 26.0D)
                && super.shouldRender(entity, frustum, x, y, z);
    }

    @Override
    public @Nullable RenderLayer getRenderType(
            T animatable,
            Identifier texture,
            @Nullable VertexConsumerProvider bufferSource,
            float partialTick
    ) {
        return this.translucent
                ? RenderLayer.getEntityTranslucent(texture)
                : super.getRenderType(animatable, texture, bufferSource, partialTick);
    }
}
