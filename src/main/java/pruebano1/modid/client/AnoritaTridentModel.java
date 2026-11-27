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

/**
 * Modelo 3D estilo Vanilla+ propio para el Tridente de Anorita (atlas 32x32):
 * conserva el agarre y proporciones vanilla al sostener o lanzar, añadiendo
 * cruceta escalonada ancha, puntas exteriores curvas con lengüetas de arpón,
 * punta central de lanza alargada, núcleo hidrostático en relieve y anillos
 * blindados en cuello, agarre y pomo cristalino.
 */
public class AnoritaTridentModel extends Model {

    public AnoritaTridentModel(ModelPart root) {
        super(root, RenderLayer::getEntityCutout);
    }

    public static AnoritaTridentModel create() {
        return new AnoritaTridentModel(getTexturedModelData().createModel());
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData root = modelData.getRoot();

        // Astil principal (24 px, igual que el eje vanilla para alinearse a las poses en mano)
        ModelPartData pole = root.addChild("pole",
                ModelPartBuilder.create().uv(0, 6).cuboid(-0.5F, 2.0F, -0.5F, 1.0F, 24.0F, 1.0F),
                ModelTransform.NONE);

        // Punta central alargada con collar ensanchado
        pole.addChild("center_prong_tip",
                ModelPartBuilder.create().uv(0, 0).cuboid(-0.5F, -5.5F, -0.5F, 1.0F, 4.0F, 1.0F),
                ModelTransform.NONE);
        pole.addChild("center_prong_base",
                ModelPartBuilder.create().uv(4, 18).cuboid(-1.0F, -1.8F, -0.5F, 2.0F, 2.0F, 1.0F,
                        new Dilation(-0.25F, 0.0F, 0.0F)),
                ModelTransform.NONE);

        // Cruceta ancha y brazos laterales escalonados
        pole.addChild("cross_core",
                ModelPartBuilder.create().uv(4, 0).cuboid(-2.0F, 0.0F, -0.5F, 4.0F, 2.0F, 1.0F),
                ModelTransform.NONE);
        pole.addChild("guard_arm_l",
                ModelPartBuilder.create().uv(4, 4).cuboid(-3.0F, -0.5F, -0.5F, 1.0F, 2.0F, 1.0F),
                ModelTransform.NONE);
        pole.addChild("guard_arm_r",
                ModelPartBuilder.create().uv(4, 4).mirrored().cuboid(2.0F, -0.5F, -0.5F, 1.0F, 2.0F, 1.0F),
                ModelTransform.NONE);

        // Puntas exteriores tipo arpón con inclinación escalonada hacia adentro y lengüetas laterales
        pole.addChild("outer_prong_lower_l",
                ModelPartBuilder.create().uv(8, 4).cuboid(-3.0F, -3.5F, -0.5F, 1.0F, 3.0F, 1.0F),
                ModelTransform.NONE);
        pole.addChild("outer_prong_lower_r",
                ModelPartBuilder.create().uv(8, 4).mirrored().cuboid(2.0F, -3.5F, -0.5F, 1.0F, 3.0F, 1.0F),
                ModelTransform.NONE);
        pole.addChild("outer_prong_tip_l",
                ModelPartBuilder.create().uv(12, 4).cuboid(-2.35F, -4.6F, -0.5F, 1.0F, 2.0F, 1.0F),
                ModelTransform.NONE);
        pole.addChild("outer_prong_tip_r",
                ModelPartBuilder.create().uv(12, 4).mirrored().cuboid(1.35F, -4.6F, -0.5F, 1.0F, 2.0F, 1.0F),
                ModelTransform.NONE);
        pole.addChild("outer_barb_l",
                ModelPartBuilder.create().uv(12, 8).cuboid(-3.70F, -2.2F, -0.5F, 1.0F, 1.0F, 1.0F,
                        new Dilation(-0.15F, 0.0F, -0.10F)),
                ModelTransform.NONE);
        pole.addChild("outer_barb_r",
                ModelPartBuilder.create().uv(12, 8).mirrored().cuboid(2.70F, -2.2F, -0.5F, 1.0F, 1.0F, 1.0F,
                        new Dilation(-0.15F, 0.0F, -0.10F)),
                ModelTransform.NONE);

        // Núcleo hidrostático 3D en cruceta + anillos de refuerzo y pomo cristalino
        pole.addChild("core_gem",
                ModelPartBuilder.create().uv(16, 0).cuboid(-1.0F, 0.10F, -1.0F, 2.0F, 2.0F, 2.0F,
                        new Dilation(-0.30F, -0.30F, -0.22F)),
                ModelTransform.NONE);
        pole.addChild("neck_ring",
                ModelPartBuilder.create().uv(16, 5).cuboid(-1.0F, 2.2F, -1.0F, 2.0F, 2.0F, 2.0F,
                        new Dilation(-0.22F, -0.20F, -0.22F)),
                ModelTransform.NONE);
        pole.addChild("grip_ring",
                ModelPartBuilder.create().uv(16, 10).cuboid(-1.0F, 14.5F, -1.0F, 2.0F, 1.0F, 2.0F,
                        new Dilation(-0.26F, 0.0F, -0.26F)),
                ModelTransform.NONE);
        pole.addChild("pommel_guard",
                ModelPartBuilder.create().uv(16, 14).cuboid(-1.0F, 25.0F, -1.0F, 2.0F, 2.0F, 2.0F,
                        new Dilation(-0.22F, -0.25F, -0.22F)),
                ModelTransform.NONE);
        pole.addChild("pommel_spike",
                ModelPartBuilder.create().uv(16, 19).cuboid(-0.5F, 26.6F, -0.5F, 1.0F, 2.0F, 1.0F,
                        new Dilation(-0.08F, -0.10F, -0.08F)),
                ModelTransform.NONE);

        return TexturedModelData.of(modelData, 32, 32);
    }
}
