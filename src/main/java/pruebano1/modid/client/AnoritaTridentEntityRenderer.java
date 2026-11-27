package pruebano1.modid.client;

import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.state.TridentEntityRenderState;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.AnoritaTridentEntity;

/**
 * Renderizador 3D para el proyectil del Tridente de Anorita con modelo propio Vanilla+
 * y cristales sónicos emisivos.
 */
public class AnoritaTridentEntityRenderer extends EntityRenderer<AnoritaTridentEntity, TridentEntityRenderState> {

    public static final Identifier TEXTURE = Identifier.of(Prueba_no1.MOD_ID, "textures/entity/anorita_trident_3d.png");
    public static final Identifier GLOW_TEXTURE = Identifier.of(Prueba_no1.MOD_ID, "textures/entity/anorita_trident_3d_glow.png");

    private final AnoritaTridentModel model;

    public AnoritaTridentEntityRenderer(EntityRendererFactory.Context context) {
        super(context);
        this.model = AnoritaTridentModel.create();
    }

    @Override
    public void render(TridentEntityRenderState state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(state.yaw - 90.0F));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(state.pitch + 90.0F));

        VertexConsumer baseConsumer = ItemRenderer.getItemGlintConsumer(
                vertexConsumers,
                this.model.getLayer(TEXTURE),
                false,
                state.enchanted
        );
        this.model.render(matrices, baseConsumer, light, OverlayTexture.DEFAULT_UV);

        VertexConsumer glowConsumer = vertexConsumers.getBuffer(RenderLayer.getEntityTranslucentEmissive(GLOW_TEXTURE));
        this.model.render(matrices, glowConsumer, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);

        matrices.pop();
        super.render(state, matrices, vertexConsumers, light);
    }

    @Override
    public TridentEntityRenderState createRenderState() {
        return new TridentEntityRenderState();
    }

    @Override
    public void updateRenderState(AnoritaTridentEntity entity, TridentEntityRenderState state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.yaw = entity.getLerpedYaw(tickDelta);
        state.pitch = entity.getLerpedPitch(tickDelta);
        state.enchanted = entity.isEnchanted();
    }
}
