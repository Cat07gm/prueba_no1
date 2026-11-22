package pruebano1.modid.mixin;

import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.equipment.EquipmentModel;
import net.minecraft.client.render.entity.equipment.EquipmentRenderer;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.equipment.EquipmentAsset;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.ModArmorMaterials;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.client.JoseTorresCosmeticArmorModel;
import pruebano1.modid.client.RefinedScarletArmorModel;

@Mixin(ArmorFeatureRenderer.class)
public abstract class RefinedScarletArmorRendererMixin<S extends BipedEntityRenderState, M extends BipedEntityModel<S>, A extends BipedEntityModel<S>> {

    @Unique
    private static final Identifier JOTWILS_HUMANOID_GLOW = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/equipment/humanoid/jotwils_scarlet_glow.png"
    );

    @Unique
    private static final Identifier JOTWILS_LEGGINGS_GLOW = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/equipment/humanoid_leggings/jotwils_scarlet_glow.png"
    );

    @Shadow
    @Final
    private EquipmentRenderer equipmentRenderer;

    @Unique
    private RefinedScarletArmorModel<S> refinedOuterModel;

    @Unique
    private RefinedScarletArmorModel<S> refinedInnerModel;

    @Unique
    private RefinedScarletArmorModel<S> refinedBabyOuterModel;

    @Unique
    private RefinedScarletArmorModel<S> refinedBabyInnerModel;

    @Unique
    private JoseTorresCosmeticArmorModel<S> cowboyHatModel;

    @Unique
    private JoseTorresCosmeticArmorModel<S> cowboyHatBabyModel;

    @Unique
    private JoseTorresCosmeticArmorModel<S> headphonesModel;

    @Unique
    private JoseTorresCosmeticArmorModel<S> headphonesBabyModel;

    @Unique
    private JoseTorresCosmeticArmorModel<S> jerseyShirtModel;

    @Unique
    private JoseTorresCosmeticArmorModel<S> jerseyShirtBabyModel;

    @Unique
    private boolean currentRenderBaby;

    @Inject(
            method = "<init>(Lnet/minecraft/client/render/entity/feature/FeatureRendererContext;Lnet/minecraft/client/render/entity/model/BipedEntityModel;Lnet/minecraft/client/render/entity/model/BipedEntityModel;Lnet/minecraft/client/render/entity/model/BipedEntityModel;Lnet/minecraft/client/render/entity/model/BipedEntityModel;Lnet/minecraft/client/render/entity/equipment/EquipmentRenderer;)V",
            at = @At("RETURN")
    )
    private void initRefinedScarletArmorModels(
            FeatureRendererContext<S, M> context,
            A innerModel,
            A outerModel,
            A babyInnerModel,
            A babyOuterModel,
            EquipmentRenderer equipmentRenderer,
            CallbackInfo ci
    ) {
        this.refinedOuterModel = RefinedScarletArmorModel.createOuterModel(false);
        this.refinedInnerModel = RefinedScarletArmorModel.createInnerModel(false);
        this.refinedBabyOuterModel = RefinedScarletArmorModel.createOuterModel(true);
        this.refinedBabyInnerModel = RefinedScarletArmorModel.createInnerModel(true);
        this.cowboyHatModel = JoseTorresCosmeticArmorModel.createCowboyHatModel(false);
        this.cowboyHatBabyModel = JoseTorresCosmeticArmorModel.createCowboyHatModel(true);
        this.headphonesModel = JoseTorresCosmeticArmorModel.createHeadphonesModel(false);
        this.headphonesBabyModel = JoseTorresCosmeticArmorModel.createHeadphonesModel(true);
        this.jerseyShirtModel = JoseTorresCosmeticArmorModel.createJerseyShirtModel(false);
        this.jerseyShirtBabyModel = JoseTorresCosmeticArmorModel.createJerseyShirtModel(true);
    }

    @Inject(
            method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/state/BipedEntityRenderState;FF)V",
            at = @At("HEAD")
    )
    private void captureBabyRenderState(
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            S state,
            float limbAngle,
            float limbDistance,
            CallbackInfo ci
    ) {
        this.currentRenderBaby = state.baby;
    }

    @SuppressWarnings("unchecked")
    @Inject(
            method = "renderArmor(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/EquipmentSlot;ILnet/minecraft/client/render/entity/model/BipedEntityModel;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void renderRefinedScarletArmor(
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            ItemStack stack,
            EquipmentSlot slot,
            int light,
            A ignoredDefaultModel,
            CallbackInfo ci
    ) {
        EquippableComponent equippable = stack.get(DataComponentTypes.EQUIPPABLE);
        if (equippable == null || equippable.slot() != slot) {
            return;
        }
        RegistryKey<EquipmentAsset> assetKey = equippable.assetId().orElse(null);
        if (ModArmorMaterials.REFINED_SCARLET_ASSET_KEY.equals(assetKey)) {
            boolean isLegs = slot == EquipmentSlot.LEGS;
            RefinedScarletArmorModel<S> customModel = isLegs
                    ? (this.currentRenderBaby ? this.refinedBabyInnerModel : this.refinedInnerModel)
                    : (this.currentRenderBaby ? this.refinedBabyOuterModel : this.refinedOuterModel);

            renderCustomModel(matrices, vertexConsumers, stack, slot, light, customModel,
                    isLegs ? EquipmentModel.LayerType.HUMANOID_LEGGINGS : EquipmentModel.LayerType.HUMANOID,
                    ModArmorMaterials.REFINED_SCARLET_ASSET_KEY);
            ci.cancel();
            return;
        }

        JoseTorresCosmeticArmorModel<S> cosmeticModel = resolveCosmeticModel(assetKey, slot);
        if (cosmeticModel != null) {
            renderCustomModel(matrices, vertexConsumers, stack, slot, light, cosmeticModel,
                    EquipmentModel.LayerType.HUMANOID, assetKey);
            ci.cancel();
        }
    }

    @Unique
    private JoseTorresCosmeticArmorModel<S> resolveCosmeticModel(RegistryKey<EquipmentAsset> assetKey, EquipmentSlot slot) {
        if (assetKey == null) {
            return null;
        }
        if (slot == EquipmentSlot.HEAD && ModArmorMaterials.GRUPO_FIRME_HAT_ASSET_KEY.equals(assetKey)) {
            return this.currentRenderBaby ? this.cowboyHatBabyModel : this.cowboyHatModel;
        }
        if (slot == EquipmentSlot.HEAD && ModArmorMaterials.PODCAST_HEADPHONES_ASSET_KEY.equals(assetKey)) {
            return this.currentRenderBaby ? this.headphonesBabyModel : this.headphonesModel;
        }
        if (slot == EquipmentSlot.CHEST && (ModArmorMaterials.MEXICO_GREEN_SHIRT_ASSET_KEY.equals(assetKey)
                || ModArmorMaterials.MEXICO_WHITE_SHIRT_ASSET_KEY.equals(assetKey))) {
            return this.currentRenderBaby ? this.jerseyShirtBabyModel : this.jerseyShirtModel;
        }
        return null;
    }

    @Unique
    @SuppressWarnings("unchecked")
    private void renderCustomModel(
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            ItemStack stack,
            EquipmentSlot slot,
            int light,
            BipedEntityModel<S> customModel,
            EquipmentModel.LayerType layerType,
            RegistryKey<EquipmentAsset> assetKey
    ) {
        ArmorFeatureRenderer<S, M, A> self = (ArmorFeatureRenderer<S, M, A>) (Object) this;
        self.getContextModel().copyTransforms(customModel);
        configurePartVisibility(customModel, slot);
        this.equipmentRenderer.render(
                layerType,
                assetKey,
                customModel,
                stack,
                matrices,
                vertexConsumers,
                light
        );
    }

    @Inject(
            method = "renderArmor(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/EquipmentSlot;ILnet/minecraft/client/render/entity/model/BipedEntityModel;)V",
            at = @At("RETURN")
    )
    private void renderJotwilsArmorHeatGlow(
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            ItemStack stack,
            EquipmentSlot slot,
            int light,
            A defaultModel,
            CallbackInfo ci
    ) {
        EquippableComponent equippable = stack.get(DataComponentTypes.EQUIPPABLE);
        if (equippable == null || equippable.slot() != slot) {
            return;
        }
        RegistryKey<EquipmentAsset> assetKey = equippable.assetId().orElse(null);
        if (!ModArmorMaterials.JOTWILS_SCARLET_ASSET_KEY.equals(assetKey)) {
            return;
        }

        boolean isLegs = slot == EquipmentSlot.LEGS;
        float pulse = 0.86F + 0.14F * MathHelper.sin((System.currentTimeMillis() % 3200L) / 3200.0F * MathHelper.TAU);
        int alpha = MathHelper.clamp(Math.round(pulse * 255.0F), 200, 255);
        int argb = (alpha << 24) | 0xFFFFFF;

        defaultModel.render(
                matrices,
                vertexConsumers.getBuffer(RenderLayer.createArmorTranslucent(
                        isLegs ? JOTWILS_LEGGINGS_GLOW : JOTWILS_HUMANOID_GLOW
                )),
                LightmapTextureManager.MAX_LIGHT_COORDINATE,
                OverlayTexture.DEFAULT_UV,
                argb
        );
    }

    @Unique
    private static void configurePartVisibility(BipedEntityModel<?> model, EquipmentSlot slot) {
        model.setVisible(false);
        switch (slot) {
            case HEAD -> {
                model.head.visible = true;
                model.hat.visible = true;
            }
            case CHEST -> {
                model.body.visible = true;
                model.rightArm.visible = true;
                model.leftArm.visible = true;
            }
            case LEGS -> {
                model.body.visible = true;
                model.rightLeg.visible = true;
                model.leftLeg.visible = true;
            }
            case FEET -> {
                model.rightLeg.visible = true;
                model.leftLeg.visible = true;
            }
            default -> {
            }
        }
    }
}
