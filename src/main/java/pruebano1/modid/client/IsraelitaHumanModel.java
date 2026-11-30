package pruebano1.modid.client;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.math.MathHelper;

/**
 * Modelo humano ligero (64x64 UVs de jugador con capa exterior incluida) para Israelitas y Netanyahu.
 * Reutiliza la geometría nativa de Biped/Player sin overhead de huesos adicionales.
 */
public class IsraelitaHumanModel extends BipedEntityModel<IsraelitaRenderState> {

    public IsraelitaHumanModel(ModelPart root) {
        super(root, RenderLayer::getEntityCutoutNoCull);
    }

    public static IsraelitaHumanModel createAdultModel() {
        ModelData data = PlayerEntityModel.getTexturedModelData(Dilation.NONE, false);
        ModelPart root = TexturedModelData.of(data, 64, 64).createModel();
        return new IsraelitaHumanModel(root);
    }

    public static IsraelitaHumanModel createBabyModel() {
        ModelData data = PlayerEntityModel.getTexturedModelData(Dilation.NONE, false);
        ModelPart root = TexturedModelData.of(data, 64, 64)
                .transform(BipedEntityModel.BABY_TRANSFORMER)
                .createModel();
        return new IsraelitaHumanModel(root);
    }

    @Override
    public void setAngles(IsraelitaRenderState state) {
        super.setAngles(state);
        if (state.headRollingTimeLeft > 0) {
            this.head.roll = 0.3F * MathHelper.sin(0.45F * state.age);
            this.head.pitch = 0.4F;
        }
    }
}
