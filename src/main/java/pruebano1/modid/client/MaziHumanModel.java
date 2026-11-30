package pruebano1.modid.client;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.CrossbowPosing;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.mob.IllagerEntity;
import net.minecraft.util.math.MathHelper;

/**
 * Modelo humano ligero (64x64 UVs de jugador) para la civilización Mazi,
 * conservando animaciones de ballesta, hacha en alto, conjuro y celebración.
 */
public class MaziHumanModel extends BipedEntityModel<MaziRenderState> {

    public MaziHumanModel(ModelPart root) {
        super(root, RenderLayer::getEntityCutoutNoCull);
    }

    public static MaziHumanModel createAdultModel() {
        ModelData data = PlayerEntityModel.getTexturedModelData(Dilation.NONE, false);
        ModelPart root = TexturedModelData.of(data, 64, 64).createModel();
        return new MaziHumanModel(root);
    }

    public static MaziHumanModel createBabyModel() {
        ModelData data = PlayerEntityModel.getTexturedModelData(Dilation.NONE, false);
        ModelPart root = TexturedModelData.of(data, 64, 64)
                .transform(BipedEntityModel.BABY_TRANSFORMER)
                .createModel();
        return new MaziHumanModel(root);
    }

    @Override
    public void setAngles(MaziRenderState state) {
        super.setAngles(state);
        IllagerEntity.State illagerState = state.illagerState;
        if (illagerState == IllagerEntity.State.ATTACKING) {
            if (state.getMainHandItemState().isEmpty()) {
                CrossbowPosing.meleeAttack(this.leftArm, this.rightArm, false, state.handSwingProgress, state.age);
            } else {
                CrossbowPosing.meleeAttack(this.rightArm, this.leftArm, state.preferredArm, state.handSwingProgress, state.age);
            }
        } else if (illagerState == IllagerEntity.State.SPELLCASTING) {
            this.rightArm.pivotZ = 0.0F;
            this.rightArm.pivotX = -5.0F;
            this.leftArm.pivotZ = 0.0F;
            this.leftArm.pivotX = 5.0F;
            this.rightArm.pitch = MathHelper.cos(state.age * 0.6662F) * 0.25F;
            this.leftArm.pitch = MathHelper.cos(state.age * 0.6662F) * 0.25F;
            this.rightArm.roll = 2.3561945F;
            this.leftArm.roll = -2.3561945F;
            this.rightArm.yaw = 0.0F;
            this.leftArm.yaw = 0.0F;
        } else if (illagerState == IllagerEntity.State.CELEBRATING) {
            this.rightArm.pivotZ = 0.0F;
            this.rightArm.pivotX = -5.0F;
            this.leftArm.pivotZ = 0.0F;
            this.leftArm.pivotX = 5.0F;
            this.rightArm.pitch = MathHelper.cos(state.age * 0.6662F) * 0.05F;
            this.leftArm.pitch = -MathHelper.cos(state.age * 0.6662F) * 0.05F;
            this.rightArm.roll = 2.3561945F;
            this.leftArm.roll = -2.3561945F;
            this.rightArm.yaw = 0.0F;
            this.leftArm.yaw = 0.0F;
        }
    }
}
