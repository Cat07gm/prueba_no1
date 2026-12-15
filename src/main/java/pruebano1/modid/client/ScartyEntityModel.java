package pruebano1.modid.client;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.ElytraEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import org.joml.Vector3f;

public class ScartyEntityModel extends ElytraEntityModel {

    private final ModelPart harness;
    private final ModelPart leftWingPart;
    private final ModelPart rightWingPart;

    private final ModelPart leftInnerHorn;
    private final ModelPart leftUpperGrid;
    private final ModelPart leftMiddleBlade;
    private final ModelPart leftLowerMid;
    private final ModelPart leftBottomTail;

    private final ModelPart rightInnerHorn;
    private final ModelPart rightUpperGrid;
    private final ModelPart rightMiddleBlade;
    private final ModelPart rightLowerMid;
    private final ModelPart rightBottomTail;

    public ScartyEntityModel(boolean baby) {
        super(getTexturedModelData(baby).createModel());
        ModelPart root = this.getRootPart();
        this.harness = root.getChild("harness");
        this.leftWingPart = root.getChild("left_wing");
        this.rightWingPart = root.getChild("right_wing");

        this.leftInnerHorn = this.leftWingPart.getChild("inner_horn");
        this.leftUpperGrid = this.leftWingPart.getChild("upper_grid_wing");
        this.leftMiddleBlade = this.leftWingPart.getChild("middle_long_blade");
        this.leftLowerMid = this.leftWingPart.getChild("lower_mid_blade");
        this.leftBottomTail = this.leftWingPart.getChild("bottom_tail_blade");

        this.rightInnerHorn = this.rightWingPart.getChild("inner_horn");
        this.rightUpperGrid = this.rightWingPart.getChild("upper_grid_wing");
        this.rightMiddleBlade = this.rightWingPart.getChild("middle_long_blade");
        this.rightLowerMid = this.rightWingPart.getChild("lower_mid_blade");
        this.rightBottomTail = this.rightWingPart.getChild("bottom_tail_blade");
    }

    public static TexturedModelData getTexturedModelData(boolean baby) {
        ModelData modelData = new ModelData();
        ModelPartData root = modelData.getRoot();

        // ARNÉS CENTRAL EN FORMA DE "H" (Fijo en el centro de la espalda)

        ModelPartBuilder harnessBuilder = ModelPartBuilder.create()
                .uv(16, 12).cuboid(1.5F, 1.5F, 0.4F, 2.0F, 8.5F, 2.0F)
                .uv(16, 12).cuboid(-3.5F, 1.5F, 0.4F, 2.0F, 8.5F, 2.0F)
                // Barra horizontal superior (Núcleo de Diamante en relieve 3D)
                .uv(0, 0).cuboid(-1.5F, 2.5F, 0.7F, 3.0F, 1.8F, 2.2F)
                .uv(16, 14).cuboid(-1.5F, 4.6F, 0.5F, 3.0F, 1.5F, 2.0F)
                // Barra horizontal inferior (Diamante oscuro en relieve 3D)
                .uv(0, 6).cuboid(-1.5F, 6.4F, 0.7F, 3.0F, 1.6F, 2.2F);

        root.addChild("harness", harnessBuilder, ModelTransform.pivot(0.0F, 0.0F, 0.0F));

        addWingSide(root, "left_wing", 1.0F);
        addWingSide(root, "right_wing", -1.0F);

        TexturedModelData texturedModelData = TexturedModelData.of(modelData, 64, 32);
        if (baby) {
            return texturedModelData.transform(ElytraEntityModel.BABY_TRANSFORMER);
        }
        return texturedModelData;
    }

    private static void addWingSide(ModelPartData root, String name, float sign) {
        // Nodo raíz del ala (pivote junto al pilar de la "H" en la espalda)
        ModelPartData wing = root.addChild(
                name,
                ModelPartBuilder.create(),
                ModelTransform.pivot(sign * 3.0F, 5.0F, 1.4F)
        );

        float hornX = sign > 0 ? -0.5F : -1.5F;
        float hornTipX = sign > 0 ? 0.0F : -1.5F;
        wing.addChild(
                "inner_horn",
                ModelPartBuilder.create()
                        .uv(18, 14).cuboid(hornX, -6.5F, -0.5F, 2.0F, 5.0F, 1.5F)
                        .uv(20, 14).cuboid(hornTipX, -8.0F, -0.4F, 1.5F, 2.0F, 1.3F),
                ModelTransform.of(0.0F, -1.5F, 0.0F, 0.0F, 0.0F, sign * -0.15F)
        );

        float upperX = sign > 0 ? 0.0F : -3.0F;
        float upperTipX = sign > 0 ? 0.5F : -2.5F;
        wing.addChild(
                "upper_grid_wing",
                ModelPartBuilder.create()
                        // Cuerpo principal cuadriculado (usa la región UV de rejilla en x=32, y=0)
                        .uv(32, 0).cuboid(upperX, -9.5F, -0.6F, 3.0F, 9.5F, 1.5F)
                        // Punta escalonada superior
                        .uv(36, 2).cuboid(upperTipX, -11.5F, -0.5F, 2.0F, 2.0F, 1.3F),
                // Inclinada en diagonal hacia arriba y afuera (~45 grados)
                ModelTransform.of(sign * 1.0F, -1.5F, 0.0F, 0.0F, 0.0F, sign * 0.78F)
        );

        // PUNTA 3: Cuchilla central larga (sale horizontalmente hacia afuera)
        float midMainX = sign > 0 ? 0.0F : -10.5F;
        float midTipX = sign > 0 ? 10.5F : -12.5F;
        float midStepX = sign > 0 ? 0.0F : -6.5F;
        wing.addChild(
                "middle_long_blade",
                ModelPartBuilder.create()
                        // Cuchilla larga principal
                        .uv(16, 16).cuboid(midMainX, -1.5F, -0.8F, 10.5F, 2.5F, 1.8F)
                        // Punta exterior escalonada
                        .uv(16, 20).cuboid(midTipX, -1.0F, -0.6F, 2.0F, 1.8F, 1.4F)
                        // Escalón inferior de la cuchilla central
                        .uv(20, 22).cuboid(midStepX, 1.0F, -0.6F, 6.5F, 1.2F, 1.5F),
                ModelTransform.of(sign * 0.5F, -0.5F, 0.1F, 0.0F, 0.0F, sign * 0.04F)
        );

        // PUNTA 4: Cuchilla media-baja (sale debajo de la central hacia afuera)
        float lowMidX = sign > 0 ? 0.0F : -7.5F;
        float lowMidTipX = sign > 0 ? 7.5F : -9.0F;
        wing.addChild(
                "lower_mid_blade",
                ModelPartBuilder.create()
                        .uv(34, 4).cuboid(lowMidX, -1.0F, -0.6F, 7.5F, 2.4F, 1.5F)
                        .uv(18, 18).cuboid(lowMidTipX, -0.5F, -0.5F, 1.5F, 1.8F, 1.3F),
                // Inclinada hacia afuera y un poco hacia abajo (~20 grados)
                ModelTransform.of(sign * 0.5F, 1.8F, 0.0F, 0.0F, 0.0F, sign * -0.32F)
        );

        // PUNTA 5: Aleta inferior en zigzag (baja en diagonal con 3 escalones 3D)
        float tail1X = sign > 0 ? -0.5F : -2.0F;
        float tail2X = sign > 0 ? 0.3F : -2.8F;
        float tail3X = sign > 0 ? 1.1F : -3.1F;
        wing.addChild(
                "bottom_tail_blade",
                ModelPartBuilder.create()
                        // Escalón 1 (superior)
                        .uv(16, 14).cuboid(tail1X, 0.0F, -0.5F, 2.5F, 3.2F, 1.5F)
                        // Escalón 2 (medio, con detalle de membrana)
                        .uv(36, 4).cuboid(tail2X, 2.8F, -0.5F, 2.5F, 3.2F, 1.4F)
                        // Escalón 3 (punta inferior del zigzag)
                        .uv(18, 20).cuboid(tail3X, 5.6F, -0.4F, 2.0F, 2.6F, 1.3F),
                // Inclinada hacia abajo y afuera
                ModelTransform.of(sign * 0.2F, 3.2F, 0.0F, 0.0F, 0.0F, sign * -0.35F)
        );
    }

    @Override
    public void setAngles(BipedEntityRenderState state) {
        super.setAngles(state);

        float sneakProgress = (state instanceof PlayerPoseRenderStateAccess access)
                ? access.pruebaNo1$getEffectiveSneak()
                : (state.isInSneakingPose ? 1.0F : 0.0F);
        float jumpProgress = (state instanceof PlayerPoseRenderStateAccess access)
                ? access.pruebaNo1$getJumpBlend()
                : 0.0F;
        float freefallProgress = (state instanceof PlayerPoseRenderStateAccess access)
                ? access.pruebaNo1$getFreefallBlend()
                : 0.0F;
        float landingProgress = (state instanceof PlayerPoseRenderStateAccess access)
                ? access.pruebaNo1$getLandingBlend()
                : 0.0F;

        float crouchProgress = Math.min(1.0F, sneakProgress + landingProgress);
        float effectiveFreefall = freefallProgress * (1.0F - landingProgress);
        float effectiveJump = jumpProgress * (1.0F - freefallProgress) * (1.0F - landingProgress);

        float sneakOffset = 3.2F * crouchProgress + 0.65F * effectiveFreefall;
        this.harness.pivotY = sneakOffset;
        this.harness.pivotZ = -0.40F * landingProgress;
        this.harness.pitch = 0.50F * crouchProgress + 0.08F * effectiveJump + 0.34F * effectiveFreefall;

        float openFactor = MathHelper.clamp((Math.abs(state.leftWingRoll) - 0.2618F) / (1.5708F - 0.2618F), 0.0F, 1.0F);

        float flyRaw = (state instanceof ScartyRenderStateAccess sa && sa.pruebaNo1$getScartyFlyBlend() >= 0.0F)
                ? sa.pruebaNo1$getScartyFlyBlend()
                : (state.isGliding ? 1.0F : 0.0F);
        float fly = flyRaw * flyRaw * (3.0F - 2.0F * flyRaw);
        float restDropY = MathHelper.lerp(fly, 0.55F, 0.0F);

        // Posición del pivote de cada ala para que encaje con el arnés central "H"
        this.leftWingPart.pivotX = 3.0F;
        this.leftWingPart.pivotY = 5.0F + restDropY + sneakOffset;
        this.leftWingPart.pivotZ = 1.4F + this.harness.pivotZ;

        this.rightWingPart.pivotX = -3.0F;
        this.rightWingPart.pivotY = 5.0F + restDropY + sneakOffset;
        this.rightWingPart.pivotZ = 1.4F + this.harness.pivotZ;

        float flyPitch = (crouchProgress > 0.01F)
                ? MathHelper.lerp(crouchProgress, openFactor * 0.25F, 0.48F)
                : openFactor * 0.25F + 0.10F * effectiveJump + 0.32F * effectiveFreefall;
        float flyRoll = openFactor * 0.32F + 0.18F * effectiveFreefall;
        float flyYaw = 0.18F - (openFactor * 0.14F) + 0.10F * effectiveFreefall;

        float foldedPitch = (crouchProgress > 0.01F)
                ? MathHelper.lerp(crouchProgress, 0.14F, 0.48F)
                : (0.14F + 0.08F * effectiveJump + 0.18F * effectiveFreefall);
        float foldedRoll = -1.15F;
        float foldedYaw = 0.22F;

        float wingPitch = MathHelper.lerp(fly, foldedPitch, flyPitch);
        float wingRoll = MathHelper.lerp(fly, foldedRoll, flyRoll);
        float wingYaw = MathHelper.lerp(fly, foldedYaw, flyYaw);

        this.leftWingPart.pitch = wingPitch;
        this.leftWingPart.roll = -wingRoll;
        this.leftWingPart.yaw = wingYaw;

        this.rightWingPart.pitch = wingPitch;
        this.rightWingPart.roll = wingRoll;
        this.rightWingPart.yaw = -wingYaw;

        applyChildFold(1.0F, fly,
                this.leftInnerHorn, this.leftUpperGrid, this.leftMiddleBlade, this.leftLowerMid, this.leftBottomTail);
        applyChildFold(-1.0F, fly,
                this.rightInnerHorn, this.rightUpperGrid, this.rightMiddleBlade, this.rightLowerMid, this.rightBottomTail);
    }

    private static void applyChildFold(
            float sign,
            float fly,
            ModelPart innerHorn,
            ModelPart upperGrid,
            ModelPart middleBlade,
            ModelPart lowerMid,
            ModelPart bottomTail
    ) {
        innerHorn.roll = sign * MathHelper.lerp(fly, 1.25F, -0.15F);
        innerHorn.pivotZ = MathHelper.lerp(fly, -0.08F, 0.0F);

        upperGrid.roll = sign * MathHelper.lerp(fly, 1.42F, 0.78F);
        upperGrid.pivotZ = MathHelper.lerp(fly, -0.03F, 0.0F);

        middleBlade.roll = sign * MathHelper.lerp(fly, 0.14F, 0.04F);
        middleBlade.pivotZ = MathHelper.lerp(fly, 0.10F, 0.10F);

        lowerMid.roll = sign * MathHelper.lerp(fly, 0.10F, -0.32F);
        lowerMid.pivotZ = MathHelper.lerp(fly, 0.16F, 0.0F);

        bottomTail.roll = sign * MathHelper.lerp(fly, -1.12F, -0.35F);
        bottomTail.pivotZ = MathHelper.lerp(fly, 0.22F, 0.0F);
    }

    /** Calcula en el MatrixStack actual el extremo lateral exterior de la cuchilla central Scarty. */
    public void computeOuterWingTip(MatrixStack baseMatrices, boolean left, boolean baby, Vector3f out) {
        baseMatrices.push();
        ModelPart wing = left ? this.leftWingPart : this.rightWingPart;
        ModelPart blade = left ? this.leftMiddleBlade : this.rightMiddleBlade;
        float sign = left ? 1.0F : -1.0F;
        float scale = baby ? 0.5F : 1.0F;
        wing.rotate(baseMatrices);
        blade.rotate(baseMatrices);
        baseMatrices.translate(sign * (12.5F * scale / 16.0F), (-0.1F * scale / 16.0F), (0.1F * scale / 16.0F));
        baseMatrices.peek().getPositionMatrix().transformPosition(0.0F, 0.0F, 0.0F, out);
        baseMatrices.pop();
    }
}
