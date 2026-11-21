package pruebano1.modid.mixin;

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
import net.minecraft.registry.RegistryKey;
import net.minecraft.item.equipment.EquipmentAsset;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.ModArmorMaterials;
import pruebano1.modid.client.RefinedScarletArmorModel;

@Mixin(ArmorFeatureRenderer.class)
public abstract class RefinedScarletArmorRendererMixin<S extends BipedEntityRenderState, M extends BipedEntityModel<S>, A extends BipedEntityModel<S>> {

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
        if (!ModArmorMaterials.REFINED_SCARLET_ASSET_KEY.equals(assetKey)) {
            return;
        }

        boolean isLegs = slot == EquipmentSlot.LEGS;
        RefinedScarletArmorModel<S> customModel = isLegs
                ? (this.currentRenderBaby ? this.refinedBabyInnerModel : this.refinedInnerModel)
                : (this.currentRenderBaby ? this.refinedBabyOuterModel : this.refinedOuterModel);

        ArmorFeatureRenderer<S, M, A> self = (ArmorFeatureRenderer<S, M, A>) (Object) this;
        self.getContextModel().copyTransforms(customModel);
        configurePartVisibility(customModel, slot);

        EquipmentModel.LayerType layerType = isLegs
                ? EquipmentModel.LayerType.HUMANOID_LEGGINGS
                : EquipmentModel.LayerType.HUMANOID;

        this.equipmentRenderer.render(
                layerType,
                ModArmorMaterials.REFINED_SCARLET_ASSET_KEY,
                customModel,
                stack,
                matrices,
                vertexConsumers,
                light
        );

        ci.cancel();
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
