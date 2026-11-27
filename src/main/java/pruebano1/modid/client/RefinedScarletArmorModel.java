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

        // Pechera estilizada más ceñida al torso y brazos (sin aspecto de caja/gordo)
        ModelPartData body = root.addChild("body",
                ModelPartBuilder.create().uv(16, 16).cuboid(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F,
                        new Dilation(0.58F)),
                ModelTransform.pivot(0.0F, 0.0F, 0.0F));
        ModelPartData rightArm = root.addChild("right_arm",
                ModelPartBuilder.create().uv(40, 16).cuboid(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F,
                        new Dilation(0.60F)),
                ModelTransform.pivot(-5.0F, 2.0F, 0.0F));
        ModelPartData leftArm = root.addChild("left_arm",
                ModelPartBuilder.create().uv(40, 16).mirrored().cuboid(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F,
                        new Dilation(0.60F)),
                ModelTransform.pivot(5.0F, 2.0F, 0.0F));

        // ---------------------------------------------------------------------
        // CASCO: Visera en V, cuernos de Escarlata barridos y esquirlas de Netherita
        // ---------------------------------------------------------------------
        ModelPartData head = root.getChild("head");
        head.addChild("brow_crest",
                ModelPartBuilder.create()
                        .uv(24, 32).cuboid(-2.0F, -1.5F, -1.0F, 4.0F, 3.0F, 2.0F,
                                new Dilation(0.65F, -0.55F, -0.35F)),
                ModelTransform.of(0.0F, -6.7F, -4.60F, 0.22F, 0.0F, 0.0F));
        head.addChild("brow_gem",
                ModelPartBuilder.create()
                        .uv(32, 42).cuboid(-1.0F, -1.5F, -0.5F, 2.0F, 3.0F, 1.0F,
                                new Dilation(-0.35F, -0.75F, -0.10F)),
                ModelTransform.of(0.0F, -6.55F, -5.05F, 0.22F, 0.0F, 0.0F));

        addScarletHorn(head, "left_temple_horn",
                4.05F, -6.10F, -0.80F, -0.52F, 0.14F, 0.56F, 1.05F);
        addScarletHorn(head, "right_temple_horn",
                -4.05F, -6.25F, -0.50F, -0.48F, -0.14F, -0.52F, 0.96F);

        addNetheriteShard(head, "right_crown_shard",
                -3.65F, -7.65F, 1.90F, -0.78F, -0.22F, -0.36F, 0.92F);
        addNetheriteShard(head, "left_crown_shard",
                3.65F, -7.55F, 1.95F, -0.76F, 0.22F, 0.36F, 0.88F);
        addScarletHorn(head, "dorsal_crest_horn",
                0.0F, -8.05F, 2.20F, -0.85F, 0.0F, 0.06F, 0.90F);

        // ---------------------------------------------------------------------
        // PECHERA: Núcleo de esternón al ras y espolones dorsales discretos
        // ---------------------------------------------------------------------
        body.addChild("sternum_core",
                ModelPartBuilder.create()
                        .uv(32, 42).cuboid(-1.0F, -1.5F, -0.5F, 2.0F, 3.0F, 1.0F,
                                new Dilation(-0.15F, -0.35F, 0.05F)),
                ModelTransform.of(0.0F, 3.4F, -2.53F, 0.08F, 0.0F, 0.0F));

        addScarletHorn(body, "scapula_horn_left",
                2.40F, 2.60F, 1.72F, -0.98F, 0.26F, 0.34F, 0.76F);
        addNetheriteShard(body, "scapula_shard_right",
                -2.50F, 3.10F, 1.72F, -0.92F, -0.28F, -0.36F, 0.76F);

        // ---------------------------------------------------------------------
        // HOMBRERAS: Placas biseladas y un cuerno discreto por hombro
        // ---------------------------------------------------------------------
        rightArm.addChild("pauldron",
                ModelPartBuilder.create()
                        .uv(0, 32).cuboid(-2.5F, -1.5F, -3.0F, 5.0F, 3.0F, 6.0F,
                                new Dilation(0.05F, -0.45F, -0.25F)),
                ModelTransform.of(-1.25F, -1.42F, 0.0F, 0.0F, 0.0F, -0.14F));
        addScarletHorn(rightArm, "right_shoulder_horn",
                -2.10F, -1.78F, -0.35F, -0.20F, -0.12F, -0.72F, 0.78F);

        leftArm.addChild("pauldron",
                ModelPartBuilder.create()
                        .uv(0, 32).cuboid(-2.5F, -1.5F, -3.0F, 5.0F, 3.0F, 6.0F,
                                new Dilation(0.05F, -0.45F, -0.25F)),
                ModelTransform.of(1.25F, -1.42F, 0.0F, 0.0F, 0.0F, 0.14F));
        addScarletHorn(leftArm, "left_shoulder_horn",
                2.10F, -1.78F, 0.20F, -0.26F, 0.12F, 0.68F, 0.78F);

        // ---------------------------------------------------------------------
        // BOTAS: Aleta exterior de tobillo compacta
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
        // GREBAS (CINTURA): Hebilla frontal al ras con núcleo
        // ---------------------------------------------------------------------
        ModelPartData body = root.getChild("body");
        body.addChild("belt_buckle",
                ModelPartBuilder.create()
                        .uv(24, 32).cuboid(-2.0F, -1.5F, -1.0F, 4.0F, 3.0F, 2.0F,
                                new Dilation(-0.25F, -0.55F, -0.55F)),
                ModelTransform.of(0.0F, 10.3F, -2.25F, 0.08F, 0.0F, 0.0F));
        body.addChild("belt_core",
                ModelPartBuilder.create()
                        .uv(32, 42).cuboid(-1.0F, -1.5F, -0.5F, 2.0F, 3.0F, 1.0F,
                                new Dilation(-0.30F, -0.75F, -0.10F)),
                ModelTransform.of(0.0F, 10.3F, -2.55F, 0.08F, 0.0F, 0.0F));

        // ---------------------------------------------------------------------
        // GREBAS (PIERNAS): Rodillera baja de perfil limpio
        // ---------------------------------------------------------------------
        addLeggingDetails(root.getChild("right_leg"), -1.0F);
        addLeggingDetails(root.getChild("left_leg"), 1.0F);

        TexturedModelData texturedModelData = TexturedModelData.of(modelData, 64, 64);
        return baby ? texturedModelData.transform(BipedEntityModel.BABY_TRANSFORMER) : texturedModelData;
    }

    private static void addBootDetails(ModelPartData leg, float sideSign) {
        addScarletHorn(leg, "boot_ankle_wing",
                sideSign * 1.95F, 9.10F, 0.25F, -0.48F, 0.0F, sideSign * 0.84F, 0.65F);
    }

    private static void addLeggingDetails(ModelPartData leg, float sideSign) {
        leg.addChild("knee_plate",
                ModelPartBuilder.create()
                        .uv(24, 32).cuboid(-2.0F, -1.5F, -1.0F, 4.0F, 3.0F, 2.0F,
                                new Dilation(-0.55F, -0.50F, -0.55F)),
                ModelTransform.of(0.0F, 5.3F, -2.05F, 0.14F, 0.0F, 0.0F));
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
                                new Dilation(-0.15F + ds * 0.25F, -0.05F, -0.15F + ds * 0.25F))
                        .uv(0, 42).cuboid(-1.0F, -4.5F, -1.0F, 2.0F, 4.0F, 2.0F,
                                new Dilation(-0.38F + ds * 0.18F, -0.45F + ds * 0.30F, -0.38F + ds * 0.18F))
                        .uv(10, 42).cuboid(-0.5F, -6.9F, -0.5F, 1.0F, 4.0F, 1.0F,
                                new Dilation(-0.16F + ds * 0.10F, -0.55F + ds * 0.30F, -0.16F + ds * 0.10F)),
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
                                new Dilation(-0.20F + ds * 0.20F, -0.10F, -0.20F + ds * 0.20F))
                        .uv(16, 42).cuboid(-1.0F, -3.5F, -1.0F, 2.0F, 3.0F, 2.0F,
                                new Dilation(-0.36F + ds * 0.16F, -0.30F + ds * 0.22F, -0.44F + ds * 0.16F))
                        .uv(26, 42).cuboid(-0.5F, -5.3F, -0.5F, 1.0F, 3.0F, 1.0F,
                                new Dilation(-0.14F + ds * 0.08F, -0.40F + ds * 0.22F, -0.20F + ds * 0.08F)),
                ModelTransform.of(px, py, pz, pitch, yaw, roll)
        );
    }
}
