package pruebano1.modid.client;

import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.DamaDelAbismoEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.object.Color;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Renderizador 3D de GeckoLib para Debani ("Dama del Abismo"), jefe final de La Cisterna.
 */
public class DamaDelAbismoRenderer extends GeoEntityRenderer<DamaDelAbismoEntity> {

    private static final Identifier PHASE_1_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/dama_del_abismo.png"
    );
    private static final Identifier PHASE_2_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/dama_del_abismo_phase2.png"
    );

    public DamaDelAbismoRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, "dama_del_abismo")));
        this.shadowRadius = 0.65F;
    }

    private static boolean isGlowingPhase2(DamaDelAbismoEntity entity) {
        return entity.isPhase2() && !entity.isDead() && entity.getHealth() > 0.0F && entity.deathTime == 0;
    }

    @Override
    public Identifier getTextureLocation(DamaDelAbismoEntity animatable) {
        return isGlowingPhase2(animatable) ? PHASE_2_TEXTURE : PHASE_1_TEXTURE;
    }

    @Override
    protected int getBlockLight(DamaDelAbismoEntity entity, BlockPos pos) {
        if (isGlowingPhase2(entity)) {
            return 15;
        }
        return super.getBlockLight(entity, pos);
    }

    @Override
    protected int getSkyLight(DamaDelAbismoEntity entity, BlockPos pos) {
        if (isGlowingPhase2(entity)) {
            return 15;
        }
        return super.getSkyLight(entity, pos);
    }

    @Override
    public @Nullable RenderLayer getRenderType(
            DamaDelAbismoEntity animatable,
            Identifier texture,
            @Nullable VertexConsumerProvider bufferSource,
            float partialTick
    ) {
        return RenderLayer.getEntityCutoutNoCull(texture);
    }

    @Override
    public Color getRenderColor(DamaDelAbismoEntity animatable, float partialTick, int packedLight) {
        if (isGlowingPhase2(animatable)) {
            float time = animatable.age > 0
                    ? (animatable.age + partialTick)
                    : (System.currentTimeMillis() % 100000L) / 50.0F;
            float pulse = 0.82F + 0.18F * MathHelper.sin(time * 0.32F);
            int r = Math.round(135.0F * pulse);
            int g = Math.min(255, Math.round(215.0F + 35.0F * pulse));
            return Color.ofRGBA(r, g, 255, 255);
        }
        return super.getRenderColor(animatable, partialTick, packedLight);
    }

    @Override
    public void renderFinal(
            MatrixStack poseStack,
            DamaDelAbismoEntity animatable,
            BakedGeoModel model,
            VertexConsumerProvider bufferSource,
            @Nullable VertexConsumer buffer,
            float partialTick,
            int packedLight,
            int packedOverlay,
            int renderColor
    ) {
        super.renderFinal(poseStack, animatable, model, bufferSource, buffer, partialTick, packedLight, packedOverlay, renderColor);

        if (isGlowingPhase2(animatable)) {
            RenderLayer emissiveLayer = RenderLayer.getEntityTranslucentEmissive(PHASE_2_TEXTURE);
            this.reRender(
                    model,
                    poseStack,
                    bufferSource,
                    animatable,
                    emissiveLayer,
                    bufferSource.getBuffer(emissiveLayer),
                    partialTick,
                    LightmapTextureManager.MAX_LIGHT_COORDINATE,
                    OverlayTexture.DEFAULT_UV,
                    renderColor
            );
        }
    }
}
