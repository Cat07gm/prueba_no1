package pruebano1.modid.client;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.ArmorEntityModel;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;

/**
 * Modelo personalizado de la armadura de Escarlata Refinada.
 * Extiende ArmorEntityModel conservando el mapeo estándar en y=0..31
 * y añadiendo placas de Netherita y picos ahusados de Escarlata y Netherita sin fundir (y=32..47).
 */
public class RefinedScarletArmorModel<S extends BipedEntityRenderState> extends ArmorEntityModel<S> {

    public RefinedScarletArmorModel(ModelPart root) {
        super(root);
    }

    public static <S extends BipedEntityRenderState> RefinedScarletArmorModel<S> createOuterModel(boolean baby) {
        return new RefinedScarletArmorModel<>(getOuterTexturedModelData(baby).createModel());
    }

    public static <S extends BipedEntityRenderState> RefinedScarletArmorModel<S> createInnerModel(boolean baby) {
        return new RefinedScarletArmorModel<>(getInnerTexturedModelData(baby).createModel());
    }

    public static TexturedModelData getOuterTexturedModelData(boolean baby) {
        ModelData modelData = ArmorEntityModel.getModelData(new Dilation(1.0F));
        ModelPartData root = modelData.getRoot();

        // ---------------------------------------------------------------------
        // CASCO: Visera en V, cuernos de Escarlata barridos y esquirlas de Netherita
        // ---------------------------------------------------------------------
        ModelPartData head = root.getChild("head");
        head.addChild("brow_crest",
                ModelPartBuilder.create()
                        .uv(24, 32).cuboid(-2.0F, -1.5F, -1.0F, 4.0F, 3.0F, 2.0F,
                                new Dilation(0.65F, -0.55F, -0.35F)),
                ModelTransform.of(0.0F, -6.7F, -4.9F, 0.22F, 0.0F, 0.0F));

        addScarletHorn(head, "left_temple_horn",
                4.5F, -6.2F, -0.8F, -0.52F, 0.14F, 0.56F, 1.05F);
        addScarletHorn(head, "right_temple_horn",
                -4.5F, -6.4F, -0.5F, -0.48F, -0.14F, -0.52F, 0.96F);

        addNetheriteShard(head, "right_crown_shard",
                -3.8F, -7.8F, 1.9F, -0.78F, -0.22F, -0.36F, 0.92F);
        addNetheriteShard(head, "left_cheek_shard",
                4.7F, -2.6F, -2.4F, 0.24F, -0.28F, 0.88F, 0.78F);
        addScarletHorn(head, "dorsal_crest_horn",
                0.0F, -8.5F, 2.2F, -0.85F, 0.0F, 0.06F, 0.90F);

        // ---------------------------------------------------------------------
        // PECHERA: Pectorales en V, núcleo de esternón y picos dorsales en cascada
        // ---------------------------------------------------------------------
        ModelPartData body = root.getChild("body");
        body.addChild("pectoral_left",
                ModelPartBuilder.create()
                        .uv(24, 32).cuboid(-2.0F, -1.5F, -1.0F, 4.0F, 3.0F, 2.0F,
                                new Dilation(-0.20F, -0.30F, -0.45F)),
                ModelTransform.of(1.85F, 3.0F, -2.9F, 0.06F, -0.10F, -0.24F));
        body.addChild("pectoral_right",
                ModelPartBuilder.create()
                        .uv(24, 32).cuboid(-2.0F, -1.5F, -1.0F, 4.0F, 3.0F, 2.0F,
                                new Dilation(-0.20F, -0.30F, -0.45F)),
                ModelTransform.of(-1.85F, 3.0F, -2.9F, 0.06F, 0.10F, 0.24F));
        body.addChild("sternum_core",
                ModelPartBuilder.create()
                        .uv(32, 42).cuboid(-1.0F, -1.5F, -0.5F, 2.0F, 3.0F, 1.0F,
                                new Dilation(-0.15F, -0.35F, 0.05F)),
                ModelTransform.of(0.0F, 3.4F, -3.35F, 0.08F, 0.0F, 0.0F));

        addNetheriteShard(body, "rib_shard_left",
                4.4F, 5.4F, -1.5F, 0.25F, -0.12F, 0.88F, 0.82F);
        addScarletHorn(body, "rib_horn_right",
                -4.4F, 6.2F, -1.3F, 0.22F, 0.12F, -0.84F, 0.78F);

        addScarletHorn(body, "scapula_horn_left",
                2.5F, 2.5F, 2.75F, -0.98F, 0.26F, 0.34F, 0.96F);
        addNetheriteShard(body, "scapula_shard_right",
                -2.6F, 3.1F, 2.75F, -0.92F, -0.28F, -0.36F, 0.92F);
        addScarletHorn(body, "spine_upper_horn",
                0.0F, 6.0F, 2.80F, -1.16F, 0.04F, 0.0F, 0.84F);
        addNetheriteShard(body, "spine_lower_shard",
                -0.2F, 9.2F, 2.70F, -1.24F, -0.06F, 0.0F, 0.76F);

        // ---------------------------------------------------------------------
        // HOMBRERAS Y BRAZOS: Hombreras biseladas + picos dobles + cuchillas en antebrazo
        // ---------------------------------------------------------------------
        ModelPartData rightArm = root.getChild("right_arm");
        rightArm.addChild("pauldron",
                ModelPartBuilder.create()
                        .uv(0, 32).cuboid(-2.5F, -1.5F, -3.0F, 5.0F, 3.0F, 6.0F,
                                new Dilation(-0.20F, -0.55F, -0.35F)),
                ModelTransform.of(-1.45F, -1.65F, 0.0F, 0.0F, 0.0F, -0.14F));
        addScarletHorn(rightArm, "right_shoulder_horn",
                -2.75F, -2.55F, -0.4F, -0.20F, -0.12F, -0.72F, 0.98F);
        addNetheriteShard(rightArm, "right_shoulder_shard_back",
                -2.15F, -2.05F, 1.8F, -0.66F, -0.18F, -0.44F, 0.84F);
        addNetheriteShard(rightArm, "right_forearm_blade",
                -3.55F, 5.8F, 0.45F, -0.38F, 0.0F, -0.96F, 0.74F);

        ModelPartData leftArm = root.getChild("left_arm");
        leftArm.addChild("pauldron",
                ModelPartBuilder.create()
                        .uv(0, 32).cuboid(-2.5F, -1.5F, -3.0F, 5.0F, 3.0F, 6.0F,
                                new Dilation(-0.20F, -0.55F, -0.35F)),
                ModelTransform.of(1.45F, -1.65F, 0.0F, 0.0F, 0.0F, 0.14F));
        addScarletHorn(leftArm, "left_shoulder_horn",
                2.75F, -2.55F, 0.2F, -0.26F, 0.12F, 0.68F, 1.00F);
        addNetheriteShard(leftArm, "left_shoulder_shard_front",
                2.20F, -1.95F, -1.7F, 0.54F, 0.18F, 0.48F, 0.82F);
        addScarletHorn(leftArm, "left_forearm_blade",
                3.55F, 5.5F, 0.40F, -0.40F, 0.0F, 0.94F, 0.72F);

        // ---------------------------------------------------------------------
        // BOTAS: Espinillera delantera, aleta exterior de tobillo y espuela trasera
        // ---------------------------------------------------------------------
        addBootDetails(root.getChild("right_leg"), -1.0F);
        addBootDetails(root.getChild("left_leg"), 1.0F);

        TexturedModelData texturedModelData = TexturedModelData.of(modelData, 64, 64);
        return baby ? texturedModelData.transform(BipedEntityModel.BABY_TRANSFORMER) : texturedModelData;
    }

    public static TexturedModelData getInnerTexturedModelData(boolean baby) {
        ModelData modelData = ArmorEntityModel.getModelData(new Dilation(0.5F));
        ModelPartData root = modelData.getRoot();

        // ---------------------------------------------------------------------
        // GREBAS (CINTURA): Hebilla frontal con núcleo y placas de cadera
        // ---------------------------------------------------------------------
        ModelPartData body = root.getChild("body");
        body.addChild("belt_buckle",
                ModelPartBuilder.create()
                        .uv(24, 32).cuboid(-2.0F, -1.5F, -1.0F, 4.0F, 3.0F, 2.0F,
                                new Dilation(-0.15F, -0.45F, -0.45F)),
                ModelTransform.of(0.0F, 10.3F, -2.45F, 0.08F, 0.0F, 0.0F));
        body.addChild("belt_core",
                ModelPartBuilder.create()
                        .uv(32, 42).cuboid(-1.0F, -1.5F, -0.5F, 2.0F, 3.0F, 1.0F,
                                new Dilation(-0.30F, -0.75F, -0.10F)),
                ModelTransform.of(0.0F, 10.3F, -2.95F, 0.08F, 0.0F, 0.0F));

        addNetheriteShard(body, "hip_shard_left",
                4.25F, 10.1F, -0.1F, -0.24F, 0.0F, 0.80F, 0.78F);
        addScarletHorn(body, "hip_horn_right",
                -4.25F, 10.4F, 0.25F, -0.28F, 0.0F, -0.78F, 0.76F);

        // ---------------------------------------------------------------------
        // GREBAS (PIERNAS): Esquirla/cuerno de muslo y rodillera inclinada con púa
        // ---------------------------------------------------------------------
        addLeggingDetails(root.getChild("right_leg"), -1.0F);
        addLeggingDetails(root.getChild("left_leg"), 1.0F);

        TexturedModelData texturedModelData = TexturedModelData.of(modelData, 64, 64);
        return baby ? texturedModelData.transform(BipedEntityModel.BABY_TRANSFORMER) : texturedModelData;
    }

    private static void addBootDetails(ModelPartData leg, float sideSign) {
        leg.addChild("boot_shin_plate",
                ModelPartBuilder.create()
                        .uv(24, 32).cuboid(-2.0F, -1.5F, -1.0F, 4.0F, 3.0F, 2.0F,
                                new Dilation(-0.45F, -0.25F, -0.45F)),
                ModelTransform.of(0.0F, 9.8F, -2.6F, -0.12F, 0.0F, sideSign * -0.04F));

        addScarletHorn(leg, "boot_ankle_wing",
                sideSign * 2.55F, 8.7F, 0.25F, -0.48F, 0.0F, sideSign * 0.84F, 0.78F);

        addNetheriteShard(leg, "boot_heel_spur",
                0.0F, 10.5F, 2.55F, -1.16F, 0.0F, 0.0F, 0.72F);
    }

    private static void addLeggingDetails(ModelPartData leg, float sideSign) {
        if (sideSign < 0.0F) {
            addNetheriteShard(leg, "thigh_spike",
                    sideSign * 2.3F, 3.1F, 0.0F, -0.35F, 0.0F, sideSign * 0.78F, 0.80F);
        } else {
            addScarletHorn(leg, "thigh_spike",
                    sideSign * 2.3F, 2.9F, 0.2F, -0.36F, 0.0F, sideSign * 0.78F, 0.78F);
        }

        leg.addChild("knee_plate",
                ModelPartBuilder.create()
                        .uv(24, 32).cuboid(-2.0F, -1.5F, -1.0F, 4.0F, 3.0F, 2.0F,
                                new Dilation(-0.45F, -0.40F, -0.45F)),
                ModelTransform.of(0.0F, 5.3F, -2.25F, 0.14F, 0.0F, 0.0F));

        addScarletHorn(leg, "knee_spike",
                0.0F, 5.25F, -2.65F, 0.64F, 0.0F, 0.0F, 0.68F);
    }

    private static void addScarletHorn(
            ModelPartData parent,
            String name,
            float px, float py, float pz,
            float pitch, float yaw, float roll,
            float scale
    ) {
        float ds = scale - 1.0F;
        parent.addChild(
                name,
                ModelPartBuilder.create()
                        .uv(38, 32).cuboid(-1.0F, -1.6F, -1.0F, 2.0F, 2.0F, 2.0F,
                                new Dilation(-0.15F + ds * 0.25F, -0.30F, -0.15F + ds * 0.25F))
                        .uv(0, 42).cuboid(-1.0F, -4.6F, -1.0F, 2.0F, 4.0F, 2.0F,
                                new Dilation(-0.38F + ds * 0.18F, -0.55F + ds * 0.35F, -0.38F + ds * 0.18F))
                        .uv(10, 42).cuboid(-0.5F, -7.1F, -0.5F, 1.0F, 4.0F, 1.0F,
                                new Dilation(-0.16F + ds * 0.10F, -0.65F + ds * 0.35F, -0.16F + ds * 0.10F)),
                ModelTransform.of(px, py, pz, pitch, yaw, roll)
        );
    }

    private static void addNetheriteShard(
            ModelPartData parent,
            String name,
            float px, float py, float pz,
            float pitch, float yaw, float roll,
            float scale
    ) {
        float ds = scale - 1.0F;
        parent.addChild(
                name,
                ModelPartBuilder.create()
                        .uv(38, 32).cuboid(-1.0F, -1.5F, -1.0F, 2.0F, 2.0F, 2.0F,
                                new Dilation(-0.20F + ds * 0.20F, -0.35F, -0.20F + ds * 0.20F))
                        .uv(16, 42).cuboid(-1.0F, -3.6F, -1.0F, 2.0F, 3.0F, 2.0F,
                                new Dilation(-0.36F + ds * 0.16F, -0.35F + ds * 0.25F, -0.44F + ds * 0.16F))
                        .uv(26, 42).cuboid(-0.5F, -5.5F, -0.5F, 1.0F, 3.0F, 1.0F,
                                new Dilation(-0.14F + ds * 0.08F, -0.45F + ds * 0.25F, -0.20F + ds * 0.08F)),
                ModelTransform.of(px, py, pz, pitch, yaw, roll)
        );
    }
}
