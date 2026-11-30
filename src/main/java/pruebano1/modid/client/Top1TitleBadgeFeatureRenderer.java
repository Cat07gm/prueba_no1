package pruebano1.modid.client;

import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;

/**
 * Dibuja el estandarte flotante "#1 Reynosa Tamaulipas" encima de la cabeza de cualquier jugador
 * que tenga equipado el Título TOP 1 de Reynosa Tamaulipas.
 */
public class Top1TitleBadgeFeatureRenderer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {

    private static final Identifier REYNOSA_BADGE_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/gui/reynosa_title_badge.png"
    );

    public Top1TitleBadgeFeatureRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    @Override
    public void render(
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            PlayerEntityRenderState state,
            float limbAngle,
            float limbDistance
    ) {
        if (state.invisible || !state.equippedHeadStack.isOf(ModItem.TITULO_TOP1_REYNOSA)) {
            return;
        }

        float bob = (float) Math.sin(state.age * 0.08F) * 0.035F;
        float halfW = 0.72F;
        float halfH = 0.18F;
        int fullLight = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getText(REYNOSA_BADGE_TEXTURE));

        matrices.push();
        if (state.baby) {
            matrices.translate(0.0F, 0.75F, 0.0F);
            matrices.scale(0.5F, 0.5F, 0.5F);
        }

        this.getContextModel().head.rotate(matrices);
        // En EntityModel +Y apunta hacia abajo, así que -0.82F queda flotando sobre la cabeza.
        matrices.translate(0.0F, -0.82F + bob, 0.0F);

        // Cara trasera y frontal para que se lea nítidamente desde ambos lados
        matrices.push();
        matrices.scale(-1.0F, 1.0F, 1.0F);
        drawBadgeQuad(vc, matrices.peek().getPositionMatrix(), halfW, halfH, fullLight);
        matrices.pop();

        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F));
        matrices.scale(-1.0F, 1.0F, 1.0F);
        drawBadgeQuad(vc, matrices.peek().getPositionMatrix(), halfW, halfH, fullLight);
        matrices.pop();

        matrices.pop();
    }

    private static void drawBadgeQuad(
            VertexConsumer vc,
            Matrix4f matrix,
            float halfW,
            float halfH,
            int fullLight
    ) {
        vc.vertex(matrix, -halfW, -halfH, 0.0F).color(255, 255, 255, 255).texture(0.0F, 0.0F).light(fullLight);
        vc.vertex(matrix, -halfW,  halfH, 0.0F).color(255, 255, 255, 255).texture(0.0F, 1.0F).light(fullLight);
        vc.vertex(matrix,  halfW,  halfH, 0.0F).color(255, 255, 255, 255).texture(1.0F, 1.0F).light(fullLight);
        vc.vertex(matrix,  halfW, -halfH, 0.0F).color(255, 255, 255, 255).texture(1.0F, 0.0F).light(fullLight);
    }
}
