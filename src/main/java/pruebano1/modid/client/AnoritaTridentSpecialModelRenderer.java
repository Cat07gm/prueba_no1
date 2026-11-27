package pruebano1.modid.client;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.LoadedEntityModels;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.item.model.special.SimpleSpecialModelRenderer;
import net.minecraft.client.render.item.model.special.SpecialModelRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ModelTransformationMode;

/**
 * Renderizador especial de ítem en mano para el Tridente de Anorita usando
 * su modelo 3D propio Vanilla+ con las poses vanilla de agarre y lanzamiento,
 * además de sus cristales sónicos emisivos.
 */
public class AnoritaTridentSpecialModelRenderer implements SimpleSpecialModelRenderer {

    private final AnoritaTridentModel model;

    public AnoritaTridentSpecialModelRenderer(AnoritaTridentModel model) {
        this.model = model;
    }

    @Override
    public void render(
            ModelTransformationMode modelTransformationMode,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            int overlay,
            boolean glint
    ) {
        matrices.push();
        matrices.scale(1.0F, -1.0F, -1.0F);
        VertexConsumer baseConsumer = ItemRenderer.getItemGlintConsumer(
                vertexConsumers,
                this.model.getLayer(AnoritaTridentEntityRenderer.TEXTURE),
                false,
                glint
        );
        this.model.render(matrices, baseConsumer, light, overlay);

        VertexConsumer glowConsumer = vertexConsumers.getBuffer(
                RenderLayer.getEntityTranslucentEmissive(AnoritaTridentEntityRenderer.GLOW_TEXTURE)
        );
        this.model.render(matrices, glowConsumer, LightmapTextureManager.MAX_LIGHT_COORDINATE, overlay);
        matrices.pop();
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked {

        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

        @Override
        public MapCodec<Unbaked> getCodec() {
            return CODEC;
        }

        @Override
        public SpecialModelRenderer<?> bake(LoadedEntityModels entityModels) {
            return new AnoritaTridentSpecialModelRenderer(AnoritaTridentModel.create());
        }
    }
}
