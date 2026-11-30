package pruebano1.modid.client;

import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.ClaudiaSheinbaumEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.object.Color;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Renderizador GeckoLib de Claudia Sheinbaum y su clon Anti con glitch.
 */
public class ClaudiaSheinbaumRenderer extends GeoEntityRenderer<ClaudiaSheinbaumEntity> {

    private static final Identifier NORMAL_TEXTURE = Identifier.of(Prueba_no1.MOD_ID, "textures/entity/claudia_sheinbaum.png");
    private static final Identifier ANTI_TEXTURE = Identifier.of(Prueba_no1.MOD_ID, "textures/entity/claudia_sheinbaum_anti.png");
    private boolean renderingAntiOverlay = false;

    public ClaudiaSheinbaumRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new DefaultedEntityGeoModel<>(Identifier.of(Prueba_no1.MOD_ID, "claudia_sheinbaum")));
        this.shadowRadius = 0.6F;
    }

    @Override
    public Identifier getTextureLocation(ClaudiaSheinbaumEntity animatable) {
        if (this.renderingAntiOverlay) {
            return AntiCloneGlitchRenderHelper.GLITCH_OVERLAY_TEXTURE;
        }
        return animatable.isAntiClone() ? ANTI_TEXTURE : NORMAL_TEXTURE;
    }

    @Override
    public Color getRenderColor(ClaudiaSheinbaumEntity animatable, float partialTick, int packedLight) {
        Color base = super.getRenderColor(animatable, partialTick, packedLight);
        return animatable.isAntiClone() ? AntiCloneGlitchRenderHelper.applyAntiCloneTint(animatable, partialTick, base) : base;
    }

    @Override
    public void preRender(
            MatrixStack poseStack,
            ClaudiaSheinbaumEntity animatable,
            BakedGeoModel model,
            @Nullable VertexConsumerProvider bufferSource,
            @Nullable VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            int renderColor
    ) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, renderColor);
        boolean showGiantCarpeta = animatable.isShowingGiantCarpeta()
                && animatable.getActiveSpecial() == ClaudiaSheinbaumEntity.SPECIAL_FUTBOL_CARPETA;
        boolean showHandCarpeta = animatable.isShowingHandCarpeta()
                && animatable.getActiveSpecial() == ClaudiaSheinbaumEntity.SPECIAL_ABRIR_CARPETA;

        model.getBone("carpeta_gigante_espalda").ifPresent(bone -> bone.setHidden(!showGiantCarpeta));
        model.getBone("carpeta_manos").ifPresent(bone -> bone.setHidden(!showHandCarpeta));
        if (animatable.isAntiClone()) {
            AntiCloneGlitchRenderHelper.applyPreRenderJitter(poseStack, animatable, partialTick);
        }
    }

    @Override
    public void renderFinal(
            MatrixStack poseStack,
            ClaudiaSheinbaumEntity animatable,
            BakedGeoModel model,
            VertexConsumerProvider bufferSource,
            @Nullable VertexConsumer buffer,
            float partialTick,
            int packedLight,
            int packedOverlay,
            int renderColor
    ) {
        super.renderFinal(poseStack, animatable, model, bufferSource, buffer, partialTick, packedLight, packedOverlay, renderColor);
        if (!this.renderingAntiOverlay && animatable.isAntiClone() && animatable.isAlive() && animatable.deathTime == 0) {
            this.renderingAntiOverlay = true;
            try {
                this.reRender(
                        model, poseStack, bufferSource, animatable,
                        AntiCloneGlitchRenderHelper.OVERLAY_LAYER,
                        bufferSource.getBuffer(AntiCloneGlitchRenderHelper.OVERLAY_LAYER),
                        partialTick, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV,
                        AntiCloneGlitchRenderHelper.computeOverlayColor(animatable, partialTick)
                );
            } finally {
                this.renderingAntiOverlay = false;
            }
        }
    }
}
