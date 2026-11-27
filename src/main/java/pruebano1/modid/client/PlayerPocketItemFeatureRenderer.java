package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ModelTransformationMode;
import net.minecraft.util.math.RotationAxis;

/**
 * Renderiza el tótem guardado en el Slot de Bolsillo en el costado exterior de la pierna izquierda
 * del jugador (como si lo llevara en el bolsillo del pantalón), siguiendo todas las animaciones de la pierna.
 */
public class PlayerPocketItemFeatureRenderer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {

    public PlayerPocketItemFeatureRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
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
        if (state.invisible || !this.getContextModel().leftLeg.visible) {
            return;
        }
        if (!(state instanceof PocketSlotRenderStateAccess access)) {
            return;
        }
        ItemStack pocketStack = access.pruebaNo1$getPocketRenderStack();
        if (pocketStack.isEmpty() || !pocketStack.contains(DataComponentTypes.DEATH_PROTECTION)) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getItemRenderer() == null) {
            return;
        }

        matrices.push();
        if (state.baby) {
            matrices.translate(0.0F, 0.75F, 0.0F);
            matrices.scale(0.5F, 0.5F, 0.5F);
        }

        this.getContextModel().leftLeg.rotate(matrices);

        float xOffset = (!state.equippedLegsStack.isEmpty() ? 2.85F : 2.35F) / 16.0F;
        matrices.translate(xOffset, 3.0F / 16.0F, -0.25F / 16.0F);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180.0F));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-90.0F));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-10.0F));
        matrices.scale(0.38F, 0.38F, 0.38F);

        client.getItemRenderer().renderItem(
                pocketStack,
                ModelTransformationMode.FIXED,
                light,
                OverlayTexture.DEFAULT_UV,
                matrices,
                vertexConsumers,
                client.world,
                0
        );
        matrices.pop();
    }
}
