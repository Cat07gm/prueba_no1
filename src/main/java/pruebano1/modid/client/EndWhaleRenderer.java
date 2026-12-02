package pruebano1.modid.client;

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
import net.minecraft.util.math.RotationAxis;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.EndWhaleEntity;

/**
 * Renderizador de la Ballena del End del tamaño de una isla completa (~85-97 bloques),
 * visible desde largas distancias en el vacío y con capa bioluminiscente ligera.
 */
public class EndWhaleRenderer extends EntityRenderer<EndWhaleEntity, EndWhaleRenderer.EndWhaleRenderState> {

    private static final Identifier BASE_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/end_whale.png"
    );
    private static final Identifier GLOW_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/end_whale_glow.png"
    );

    private static final float BASE_RENDER_SCALE = 44.0F;
    private static final float WIDTH_SCALE_MULT = 1.55F;
    private static final float HEIGHT_SCALE_MULT = 1.22F;
    private static final double MAX_RENDER_DIST_SQ = 896.0D * 896.0D;

    private final EndWhaleModel model;

    public EndWhaleRenderer(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
        this.model = new EndWhaleModel(EndWhaleModel.getTexturedModelData().createModel());
    }

    @Override
    public boolean shouldRender(EndWhaleEntity entity, Frustum frustum, double x, double y, double z) {
        if (entity.squaredDistanceTo(x, y, z) > MAX_RENDER_DIST_SQ) {
            return false;
        }
        return frustum.isVisible(entity.getBoundingBox().expand(145.0D, 55.0D, 145.0D));
    }

    @Override
    public EndWhaleRenderState createRenderState() {
        return new EndWhaleRenderState();
    }

    @Override
    public void updateRenderState(EndWhaleEntity entity, EndWhaleRenderState state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.animTime = entity.age + tickDelta;
        state.bodyYaw = entity.getYaw(tickDelta);
        state.whaleScale = entity.getWhaleScale();
        state.bodyPitch = entity.getBodyPitch();
        state.bodyRoll = entity.getBodyRoll();
        state.turnFlex = entity.getTurnFlex();
        state.headYawOffset = entity.getHeadYawOffset();
        state.pitchLead = entity.getPitchLead();
        state.segPitch1 = entity.getSegPitch1(tickDelta);
        state.segPitch2 = entity.getSegPitch2(tickDelta);
        state.segPitch3 = entity.getSegPitch3(tickDelta);
        state.segPitch4 = entity.getSegPitch4(tickDelta);
        state.swimEffort = entity.getSwimEffort();
    }

    @Override
    public void render(
            EndWhaleRenderState state,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light
    ) {
        float scale = BASE_RENDER_SCALE * state.whaleScale;
        float scaleX = scale * WIDTH_SCALE_MULT;
        float scaleY = scale * HEIGHT_SCALE_MULT;
        float scaleZ = scale;

        matrices.push();
        matrices.translate(0.0F, 12.5F * state.whaleScale, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - state.bodyYaw));
        matrices.multiply(RotationAxis.POSITIVE_X.rotation(state.bodyPitch));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotation(state.bodyRoll));
        matrices.scale(-scaleX, -scaleY, scaleZ);

        this.model.setAngles(
                state.animTime,
                state.turnFlex,
                state.headYawOffset,
                state.bodyPitch,
                state.pitchLead,
                state.segPitch1,
                state.segPitch2,
                state.segPitch3,
                state.segPitch4,
                state.swimEffort
        );

        VertexConsumer baseConsumer = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(BASE_TEXTURE));
        this.model.render(matrices, baseConsumer, light, OverlayTexture.DEFAULT_UV);

        VertexConsumer glowConsumer = vertexConsumers.getBuffer(RenderLayer.getEyes(GLOW_TEXTURE));
        this.model.render(matrices, glowConsumer, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);

        matrices.pop();
        super.render(state, matrices, vertexConsumers, light);
    }

    public static class EndWhaleRenderState extends EntityRenderState {
        public float animTime;
        public float bodyYaw;
        public float whaleScale = 1.0F;
        public float bodyPitch;
        public float bodyRoll;
        public float turnFlex;
        public float headYawOffset;
        public float pitchLead;
        public float segPitch1;
        public float segPitch2;
        public float segPitch3;
        public float segPitch4;
        public float swimEffort = 1.0F;
    }
}
