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
 * Modelos 3D decorativos equipables de La Casa de José Torres (sin protección ni efectos extra):
 * - Sombrero norteño de Grupo Firme
 * - Audífonos de Podcast
 * - Playeras de México (corte ceñido al torso y brazos)
 */
public class JoseTorresCosmeticArmorModel<S extends BipedEntityRenderState> extends ArmorEntityModel<S> {

    public JoseTorresCosmeticArmorModel(ModelPart root) {
        super(root);
    }

    public static <S extends BipedEntityRenderState> JoseTorresCosmeticArmorModel<S> createCowboyHatModel(boolean baby) {
        return new JoseTorresCosmeticArmorModel<>(getCowboyHatTexturedModelData(baby).createModel());
    }

    public static <S extends BipedEntityRenderState> JoseTorresCosmeticArmorModel<S> createHeadphonesModel(boolean baby) {
        return new JoseTorresCosmeticArmorModel<>(getHeadphonesTexturedModelData(baby).createModel());
    }

    public static <S extends BipedEntityRenderState> JoseTorresCosmeticArmorModel<S> createJerseyShirtModel(boolean baby) {
        return new JoseTorresCosmeticArmorModel<>(getJerseyShirtTexturedModelData(baby).createModel());
    }

    public static <S extends BipedEntityRenderState> JoseTorresCosmeticArmorModel<S> createLonTerryMaskModel(boolean baby) {
        return new JoseTorresCosmeticArmorModel<>(getLonTerryMaskTexturedModelData(baby).createModel());
    }

    public static TexturedModelData getCowboyHatTexturedModelData(boolean baby) {
        ModelData modelData = ArmorEntityModel.getModelData(new Dilation(0.2F));
        ModelPartData root = modelData.getRoot();
        ModelPartData head = root.getChild("head");

        // Copa norteña [0..31, 32..44] y ala ancha [0..51, 45..58] sobre la cabeza sin tapar la cara
        head.addChild("hat_crown",
                ModelPartBuilder.create()
                        .uv(0, 32).cuboid(-4.0F, -12.2F, -4.0F, 8.0F, 5.0F, 8.0F, new Dilation(0.25F)),
                ModelTransform.NONE);
        head.addChild("hat_brim",
                ModelPartBuilder.create()
                        .uv(0, 45).cuboid(-6.5F, -7.4F, -6.5F, 13.0F, 1.0F, 13.0F, Dilation.NONE),
                ModelTransform.NONE);
        head.addChild("hat_brim_curl_right",
                ModelPartBuilder.create()
                        .uv(32, 32).cuboid(-1.0F, -0.5F, -6.0F, 2.0F, 1.0F, 12.0F, Dilation.NONE),
                ModelTransform.of(-6.6F, -7.3F, 0.0F, 0.0F, 0.0F, -0.38F));
        head.addChild("hat_brim_curl_left",
                ModelPartBuilder.create()
                        .uv(32, 32).cuboid(-1.0F, -0.5F, -6.0F, 2.0F, 1.0F, 12.0F, Dilation.NONE),
                ModelTransform.of(6.6F, -7.3F, 0.0F, 0.0F, 0.0F, 0.38F));

        TexturedModelData textured = TexturedModelData.of(modelData, 64, 64);
        return baby ? textured.transform(BipedEntityModel.BABY_TRANSFORMER) : textured;
    }

    public static TexturedModelData getHeadphonesTexturedModelData(boolean baby) {
        ModelData modelData = ArmorEntityModel.getModelData(new Dilation(0.2F));
        ModelPartData root = modelData.getRoot();
        ModelPartData head = root.getChild("head");

        // Diadema superior [0..23, 32..35], arcos laterales [0..5, 38..43] y orejeras acolchadas [0..11, 46..53]
        head.addChild("headband_top",
                ModelPartBuilder.create()
                        .uv(0, 32).cuboid(-5.0F, -9.3F, -1.0F, 10.0F, 2.0F, 2.0F, Dilation.NONE),
                ModelTransform.NONE);
        head.addChild("headband_right",
                ModelPartBuilder.create()
                        .uv(0, 38).cuboid(-5.25F, -8.5F, -1.0F, 1.0F, 4.0F, 2.0F, Dilation.NONE),
                ModelTransform.NONE);
        head.addChild("headband_left",
                ModelPartBuilder.create()
                        .uv(0, 38).cuboid(4.25F, -8.5F, -1.0F, 1.0F, 4.0F, 2.0F, Dilation.NONE),
                ModelTransform.NONE);
        head.addChild("earcup_right",
                ModelPartBuilder.create()
                        .uv(0, 46).cuboid(-6.1F, -6.0F, -2.0F, 2.0F, 4.0F, 4.0F, Dilation.NONE),
                ModelTransform.NONE);
        head.addChild("earcup_left",
                ModelPartBuilder.create()
                        .uv(0, 46).cuboid(4.1F, -6.0F, -2.0F, 2.0F, 4.0F, 4.0F, Dilation.NONE),
                ModelTransform.NONE);

        TexturedModelData textured = TexturedModelData.of(modelData, 64, 64);
        return baby ? textured.transform(BipedEntityModel.BABY_TRANSFORMER) : textured;
    }

    public static TexturedModelData getJerseyShirtTexturedModelData(boolean baby) {
        ModelData modelData = ArmorEntityModel.getModelData(new Dilation(0.30F));
        ModelPartData root = modelData.getRoot();
        // Manga izquierda independiente [0, 32] para distinguir colores tricolores izquierdo y derecho
        root.addChild("left_arm",
                ModelPartBuilder.create()
                        .uv(0, 32).cuboid(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new Dilation(0.30F)),
                ModelTransform.pivot(5.0F, 2.0F, 0.0F));
        TexturedModelData textured = TexturedModelData.of(modelData, 64, 64);
        return baby ? textured.transform(BipedEntityModel.BABY_TRANSFORMER) : textured;
    }

    public static TexturedModelData getLonTerryMaskTexturedModelData(boolean baby) {
        ModelData modelData = ArmorEntityModel.getModelData(new Dilation(0.2F));
        ModelPartData root = modelData.getRoot();
        ModelPartData head = root.getChild("head");

        // Capa base interior de la máscara (fiel al Head Base 8x8 de la skin de Lon Terry) y capa 3D exterior + listón negro (Hat Layer)
        head.addChild("mask_base",
                ModelPartBuilder.create()
                        .uv(0, 32).cuboid(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new Dilation(0.12F)),
                ModelTransform.NONE);
        head.addChild("mask_overlay",
                ModelPartBuilder.create()
                        .uv(32, 32).cuboid(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new Dilation(0.42F)),
                ModelTransform.NONE);

        TexturedModelData textured = TexturedModelData.of(modelData, 64, 64);
        return baby ? textured.transform(BipedEntityModel.BABY_TRANSFORMER) : textured;
    }
}
