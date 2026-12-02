package pruebano1.modid.client;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.math.MathHelper;

/**
 * Modelo articulado de la Ballena del End (textura ligera 128x128, escala de isla en EndWhaleRenderer).
 */
public class EndWhaleModel extends Model {

    private final ModelPart bodyFront;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart bodyMid;
    private final ModelPart tail1;
    private final ModelPart tail2;
    private final ModelPart tailFluke;
    private final ModelPart finLeft;
    private final ModelPart finLeftTip;
    private final ModelPart finRight;
    private final ModelPart finRightTip;

    public EndWhaleModel(ModelPart root) {
        super(root, RenderLayer::getEntityCutoutNoCull);
        this.bodyFront = root.getChild("body_front");
        this.head = this.bodyFront.getChild("head");
        this.jaw = this.head.getChild("jaw");
        this.bodyMid = this.bodyFront.getChild("body_mid");
        this.tail1 = this.bodyMid.getChild("tail_1");
        this.tail2 = this.tail1.getChild("tail_2");
        this.tailFluke = this.tail2.getChild("tail_fluke");
        this.finLeft = this.bodyFront.getChild("fin_left");
        this.finLeftTip = this.finLeft.getChild("fin_left_tip");
        this.finRight = this.bodyFront.getChild("fin_right");
        this.finRightTip = this.finRight.getChild("fin_right_tip");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData root = modelData.getRoot();

        // Torso principal (+Z hacia cola, -Z hacia cabeza)
        ModelPartData bodyFront = root.addChild(
                "body_front",
                ModelPartBuilder.create()
                        .uv(0, 0)
                        .cuboid(-5.5F, -4.0F, -6.5F, 11.0F, 8.0F, 13.0F, Dilation.NONE),
                ModelTransform.pivot(0.0F, 4.0F, 0.0F)
        );

        bodyFront.addChild(
                "dorsal_crest_1",
                ModelPartBuilder.create()
                        .uv(52, 54)
                        .cuboid(-1.0F, -3.0F, -3.5F, 2.0F, 3.0F, 7.0F, Dilation.NONE),
                ModelTransform.pivot(0.0F, -4.0F, 1.0F)
        );

        ModelPartData head = bodyFront.addChild(
                "head",
                ModelPartBuilder.create()
                        .uv(0, 40)
                        .cuboid(-4.5F, -3.0F, -10.0F, 9.0F, 6.0F, 10.0F, Dilation.NONE),
                ModelTransform.pivot(0.0F, -0.5F, -6.5F)
        );

        head.addChild(
                "jaw",
                ModelPartBuilder.create()
                        .uv(0, 58)
                        .cuboid(-4.0F, 0.0F, -9.0F, 8.0F, 2.0F, 9.0F, Dilation.NONE),
                ModelTransform.pivot(0.0F, 2.0F, 0.0F)
        );

        ModelPartData finLeft = bodyFront.addChild(
                "fin_left",
                ModelPartBuilder.create()
                        .uv(52, 38)
                        .cuboid(0.0F, -0.5F, -2.5F, 12.0F, 1.0F, 5.0F, Dilation.NONE),
                ModelTransform.of(5.25F, 1.5F, -1.5F, 0.0F, -0.18F, -0.10F)
        );
        finLeft.addChild(
                "fin_left_tip",
                ModelPartBuilder.create()
                        .uv(52, 46)
                        .cuboid(0.0F, -0.5F, -2.0F, 8.0F, 1.0F, 4.0F, Dilation.NONE),
                ModelTransform.of(11.75F, 0.0F, 0.25F, 0.0F, -0.22F, 0.0F)
        );

        ModelPartData finRight = bodyFront.addChild(
                "fin_right",
                ModelPartBuilder.create()
                        .uv(52, 38).mirrored()
                        .cuboid(-12.0F, -0.5F, -2.5F, 12.0F, 1.0F, 5.0F, Dilation.NONE),
                ModelTransform.of(-5.25F, 1.5F, -1.5F, 0.0F, 0.18F, 0.10F)
        );
        finRight.addChild(
                "fin_right_tip",
                ModelPartBuilder.create()
                        .uv(52, 46).mirrored()
                        .cuboid(-8.0F, -0.5F, -2.0F, 8.0F, 1.0F, 4.0F, Dilation.NONE),
                ModelTransform.of(-11.75F, 0.0F, 0.25F, 0.0F, 0.22F, 0.0F)
        );

        ModelPartData bodyMid = bodyFront.addChild(
                "body_mid",
                ModelPartBuilder.create()
                        .uv(0, 22)
                        .cuboid(-4.0F, -3.0F, 0.0F, 8.0F, 6.0F, 11.0F, Dilation.NONE),
                ModelTransform.pivot(0.0F, 0.25F, 6.25F)
        );

        bodyMid.addChild(
                "dorsal_crest_2",
                ModelPartBuilder.create()
                        .uv(52, 66)
                        .cuboid(-1.0F, -2.0F, -2.5F, 2.0F, 2.0F, 5.0F, Dilation.NONE),
                ModelTransform.pivot(0.0F, -3.0F, 4.5F)
        );

        ModelPartData tail1 = bodyMid.addChild(
                "tail_1",
                ModelPartBuilder.create()
                        .uv(52, 0)
                        .cuboid(-3.0F, -2.5F, 0.0F, 6.0F, 5.0F, 9.0F, Dilation.NONE),
                ModelTransform.pivot(0.0F, 0.25F, 10.75F)
        );

        ModelPartData tail2 = tail1.addChild(
                "tail_2",
                ModelPartBuilder.create()
                        .uv(52, 16)
                        .cuboid(-2.0F, -1.5F, 0.0F, 4.0F, 3.0F, 8.0F, Dilation.NONE),
                ModelTransform.pivot(0.0F, 0.25F, 8.5F)
        );

        ModelPartData tailFluke = tail2.addChild(
                "tail_fluke",
                ModelPartBuilder.create()
                        .uv(52, 28)
                        .cuboid(-7.5F, -0.5F, 0.0F, 15.0F, 1.0F, 6.0F, Dilation.NONE),
                ModelTransform.pivot(0.0F, 0.0F, 7.5F)
        );
        tailFluke.addChild(
                "tail_fluke_tip_left",
                ModelPartBuilder.create()
                        .uv(52, 46)
                        .cuboid(0.0F, -0.5F, -2.0F, 8.0F, 1.0F, 4.0F, Dilation.NONE),
                ModelTransform.of(7.25F, 0.0F, 3.0F, 0.0F, -0.35F, 0.0F)
        );
        tailFluke.addChild(
                "tail_fluke_tip_right",
                ModelPartBuilder.create()
                        .uv(52, 46).mirrored()
                        .cuboid(-8.0F, -0.5F, -2.0F, 8.0F, 1.0F, 4.0F, Dilation.NONE),
                ModelTransform.of(-7.25F, 0.0F, 3.0F, 0.0F, 0.35F, 0.0F)
        );

        return TexturedModelData.of(modelData, 128, 128);
    }

    public void setAngles(
            float animTime,
            float turnFlex,
            float headYawOffset,
            float bodyPitch,
            float pitchLead,
            float segPitch1,
            float segPitch2,
            float segPitch3,
            float segPitch4,
            float swimEffort
    ) {
        // Onda viajera orgánica de cetáceo desde el torso hasta la aleta caudal
        float t = animTime * 0.040F;
        float amp = MathHelper.clamp(swimEffort, 0.9F, 1.75F);

        // Cabeza y parte frontal lideran primero los ascensos y descensos
        this.bodyFront.pitch = MathHelper.sin(t) * 0.055F * amp;
        this.head.pitch = MathHelper.clamp(
                MathHelper.sin(t + 0.65F) * 0.065F * amp - pitchLead * 0.90F,
                -0.45F,
                0.45F
        );
        this.head.yaw = headYawOffset;
        this.jaw.pitch = 0.055F + MathHelper.sin(t * 0.55F) * 0.055F + Math.max(0.0F, pitchLead) * 0.10F;

        // Propagación escalonada de la inclinación vertical hacia atrás (cabeza -> torso -> cola -> aleta)
        float dMid = MathHelper.clamp((segPitch1 - bodyPitch) * 1.15F, -0.35F, 0.35F);
        float dTail1 = MathHelper.clamp((segPitch2 - segPitch1) * 1.25F, -0.38F, 0.38F);
        float dTail2 = MathHelper.clamp((segPitch3 - segPitch2) * 1.35F, -0.42F, 0.42F);
        float dFluke = MathHelper.clamp((segPitch4 - segPitch3) * 1.50F, -0.48F, 0.48F);

        this.bodyMid.pitch = MathHelper.sin(t - 0.70F) * 0.115F * amp + dMid;
        this.tail1.pitch = MathHelper.sin(t - 1.40F) * 0.185F * amp + dTail1;
        this.tail2.pitch = MathHelper.sin(t - 2.10F) * 0.255F * amp + dTail2;
        this.tailFluke.pitch = MathHelper.sin(t - 2.80F) * 0.35F * amp + dFluke;

        // Curvatura lateral realista de la columna al girar suavemente en el vacío
        this.bodyMid.yaw = turnFlex * 0.28F;
        this.tail1.yaw = turnFlex * 0.36F;
        this.tail2.yaw = turnFlex * 0.42F;
        this.tailFluke.yaw = turnFlex * 0.48F;

        // Aleteo pectoral lento con inclinación hidrodinámica y punta flexible
        float wingRollWave = MathHelper.sin(t * 0.76F);
        float wingFeatherWave = MathHelper.cos(t * 0.76F);
        float tipLagWave = MathHelper.sin(t * 0.76F - 0.85F);
        float diveSweep = MathHelper.clamp(-bodyPitch * 0.35F, -0.18F, 0.22F);

        this.finLeft.roll = -0.12F + wingRollWave * 0.28F * amp;
        this.finLeft.pitch = wingFeatherWave * 0.13F * amp - bodyPitch * 0.28F;
        this.finLeft.yaw = -0.18F - diveSweep;
        this.finLeftTip.roll = tipLagWave * 0.25F * amp;

        this.finRight.roll = 0.12F - wingRollWave * 0.28F * amp;
        this.finRight.pitch = wingFeatherWave * 0.13F * amp - bodyPitch * 0.28F;
        this.finRight.yaw = 0.18F + diveSweep;
        this.finRightTip.roll = -tipLagWave * 0.25F * amp;
    }
}
