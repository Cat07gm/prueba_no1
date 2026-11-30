package pruebano1.modid.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.LonTerryMaskShrineEntity;

/**
 * Renderiza la Máscara 3D de Lon Terry flotando afuera de la entrada de la Torre ADN del Lobby.
 */
public class LonTerryMaskShrineRenderer extends EntityRenderer<LonTerryMaskShrineEntity, LonTerryMaskShrineRenderer.MaskShrineRenderState> {

    private static final Identifier MASK_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/equipment/humanoid/lon_terry_mask.png"
    );

    private static final double MAX_RENDER_DIST_SQ = 42.0D * 42.0D;

    private final ModelPart maskHead;

    public LonTerryMaskShrineRenderer(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 0.25F;
        this.maskHead = JoseTorresCosmeticArmorModel.getLonTerryMaskTexturedModelData(false)
                .createModel()
                .getChild("head");
    }

    @Override
    public boolean shouldRender(LonTerryMaskShrineEntity entity, Frustum frustum, double x, double y, double z) {
        if (entity.squaredDistanceTo(x, y, z) > MAX_RENDER_DIST_SQ) {
            return false;
        }
        return super.shouldRender(entity, frustum, x, y, z);
    }

    @Override
    public MaskShrineRenderState createRenderState() {
        return new MaskShrineRenderState();
    }

    @Override
    public void updateRenderState(LonTerryMaskShrineEntity entity, MaskShrineRenderState state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.animTime = entity.age + tickDelta;
        state.baseYaw = entity.getYaw(tickDelta);
        state.readyToClaim = ClientDailyMissionState.isReadyToClaim();
    }

    @Override
    public void render(MaskShrineRenderState state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        float bob = MathHelper.sin(state.animTime * 0.065F) * 0.11F;
        float sway = MathHelper.sin(state.animTime * 0.035F) * 10.0F;

        matrices.push();
        matrices.translate(0.0F, 0.16F + bob, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - state.baseYaw + sway));
        // En los modelos bípedos la parte superior de head tiene Y negativo (-8.0..0.0),
        // así que invertir Y y Z posiciona la máscara erguida a la altura de la hitbox.
        matrices.scale(-1.45F, -1.45F, 1.45F);

        VertexConsumer consumer = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(MASK_TEXTURE));
        int renderLight = state.readyToClaim ? LightmapTextureManager.MAX_LIGHT_COORDINATE : light;
        this.maskHead.render(matrices, consumer, renderLight, OverlayTexture.DEFAULT_UV);
        matrices.pop();

        super.render(state, matrices, vertexConsumers, light);
    }

    public static class MaskShrineRenderState extends EntityRenderState {
        public float animTime;
        public float baseYaw;
        public boolean readyToClaim;
    }
}
