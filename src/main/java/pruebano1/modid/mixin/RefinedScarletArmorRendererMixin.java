package pruebano1.modid.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderPhase;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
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
import net.minecraft.util.TriState;
import net.minecraft.util.Util;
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
import pruebano1.modid.client.Tier3DArmorModel;
import pruebano1.modid.world.AstralitaSpikeChargeManager;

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

    @Unique
    private static final Identifier SALARIO_HUMANOID_GLOW = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/equipment/humanoid/salario_imperial_glow.png"
    );

    @Unique
    private static final Identifier SALARIO_LEGGINGS_GLOW = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/equipment/humanoid_leggings/salario_imperial_glow.png"
    );

    @Unique
    private static final Identifier ANORITA_HUMANOID_GLOW = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/equipment/humanoid/anorita_glow.png"
    );

    @Unique
    private static final Identifier ANORITA_LEGGINGS_GLOW = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/equipment/humanoid_leggings/anorita_glow.png"
    );

    @Unique
    private static final Identifier ASTRALITA_HUMANOID_GLOW = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/equipment/humanoid/astralita_cromica_glow.png"
    );

    @Unique
    private static final Identifier ASTRALITA_LEGGINGS_GLOW = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/equipment/humanoid_leggings/astralita_cromica_glow.png"
    );

    @Unique
    private static final Identifier ASTRALITA_HUMANOID_GLOW_PULSE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/equipment/humanoid/astralita_cromica_glow_pulse.png"
    );

    @Unique
    private static final Identifier ASTRALITA_LEGGINGS_GLOW_PULSE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/equipment/humanoid_leggings/astralita_cromica_glow_pulse.png"
    );

    @Unique
    private static final Identifier ASTRALITA_HUMANOID_GLOW_CREST = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/equipment/humanoid/astralita_cromica_glow_crest.png"
    );

    @Unique
    private static final Identifier ASTRALITA_LEGGINGS_GLOW_CREST = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/equipment/humanoid_leggings/astralita_cromica_glow_crest.png"
    );

    @Unique
    private static final RenderLayer JOTWILS_HUMANOID_GLOW_LAYER = RenderLayer.createArmorTranslucent(JOTWILS_HUMANOID_GLOW);

    @Unique
    private static final RenderLayer JOTWILS_LEGGINGS_GLOW_LAYER = RenderLayer.createArmorTranslucent(JOTWILS_LEGGINGS_GLOW);

    @Unique
    private static final RenderLayer SALARIO_HUMANOID_GLOW_LAYER = RenderLayer.createArmorTranslucent(SALARIO_HUMANOID_GLOW);

    @Unique
    private static final RenderLayer SALARIO_LEGGINGS_GLOW_LAYER = RenderLayer.createArmorTranslucent(SALARIO_LEGGINGS_GLOW);

    @Unique
    private static final RenderLayer ANORITA_HUMANOID_GLOW_LAYER = RenderLayer.createArmorTranslucent(ANORITA_HUMANOID_GLOW);

    @Unique
    private static final RenderLayer ANORITA_LEGGINGS_GLOW_LAYER = RenderLayer.createArmorTranslucent(ANORITA_LEGGINGS_GLOW);

    @Unique
    private static final RenderLayer ASTRALITA_HUMANOID_GLOW_LAYER = createArmorEmissive("astralita_armor_emissive", ASTRALITA_HUMANOID_GLOW);

    @Unique
    private static final RenderLayer ASTRALITA_LEGGINGS_GLOW_LAYER = createArmorEmissive("astralita_armor_emissive", ASTRALITA_LEGGINGS_GLOW);

    @Unique
    private static final RenderLayer ASTRALITA_HUMANOID_GLOW_PULSE_LAYER = createArmorEmissive("astralita_armor_emissive", ASTRALITA_HUMANOID_GLOW_PULSE);

    @Unique
    private static final RenderLayer ASTRALITA_LEGGINGS_GLOW_PULSE_LAYER = createArmorEmissive("astralita_armor_emissive", ASTRALITA_LEGGINGS_GLOW_PULSE);

    @Unique
    private static final RenderLayer ASTRALITA_HUMANOID_GLOW_CREST_LAYER = createArmorEmissive("astralita_armor_emissive", ASTRALITA_HUMANOID_GLOW_CREST);

    @Unique
    private static final RenderLayer ASTRALITA_LEGGINGS_GLOW_CREST_LAYER = createArmorEmissive("astralita_armor_emissive", ASTRALITA_LEGGINGS_GLOW_CREST);

    @Unique
    private static RenderLayer createArmorEmissive(String name, Identifier texture) {
        return RenderLayer.of(
                name,
                VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL,
                VertexFormat.DrawMode.QUADS,
                1536,
                true,
                true,
                RenderLayer.MultiPhaseParameters.builder()
                        .program(RenderPhase.ENTITY_TRANSLUCENT_EMISSIVE_PROGRAM)
                        .texture(new RenderPhase.Texture(texture, TriState.FALSE, false))
                        .transparency(RenderPhase.TRANSLUCENT_TRANSPARENCY)
                        .cull(RenderPhase.DISABLE_CULLING)
                        .writeMaskState(RenderPhase.COLOR_MASK)
                        .overlay(RenderPhase.ENABLE_OVERLAY_COLOR)
                        .layering(RenderPhase.VIEW_OFFSET_Z_LAYERING)
                        .build(true)
        );
    }

    @Shadow
    @Final
    private EquipmentRenderer equipmentRenderer;

    @Unique
    private static RefinedScarletArmorModel<?> sharedRefinedOuterModel;

    @Unique
    private static RefinedScarletArmorModel<?> sharedRefinedInnerModel;

    @Unique
    private static RefinedScarletArmorModel<?> sharedRefinedBabyOuterModel;

    @Unique
    private static RefinedScarletArmorModel<?> sharedRefinedBabyInnerModel;

    @Unique
    private static Tier3DArmorModel<?> sharedSalarioOuterModel;

    @Unique
    private static Tier3DArmorModel<?> sharedSalarioInnerModel;

    @Unique
    private static Tier3DArmorModel<?> sharedSalarioBabyOuterModel;

    @Unique
    private static Tier3DArmorModel<?> sharedSalarioBabyInnerModel;

    @Unique
    private static Tier3DArmorModel<?> sharedAnoritaOuterModel;

    @Unique
    private static Tier3DArmorModel<?> sharedAnoritaInnerModel;

    @Unique
    private static Tier3DArmorModel<?> sharedAnoritaBabyOuterModel;

    @Unique
    private static Tier3DArmorModel<?> sharedAnoritaBabyInnerModel;

    @Unique
    private static Tier3DArmorModel<?> sharedAstralitaOuterModel;

    @Unique
    private static Tier3DArmorModel<?> sharedAstralitaInnerModel;

    @Unique
    private static Tier3DArmorModel<?> sharedAstralitaBabyOuterModel;

    @Unique
    private static Tier3DArmorModel<?> sharedAstralitaBabyInnerModel;

    @Unique
    private static JoseTorresCosmeticArmorModel<?> sharedCowboyHatModel;

    @Unique
    private static JoseTorresCosmeticArmorModel<?> sharedCowboyHatBabyModel;

    @Unique
    private static JoseTorresCosmeticArmorModel<?> sharedHeadphonesModel;

    @Unique
    private static JoseTorresCosmeticArmorModel<?> sharedHeadphonesBabyModel;

    @Unique
    private static JoseTorresCosmeticArmorModel<?> sharedJerseyShirtModel;

    @Unique
    private static JoseTorresCosmeticArmorModel<?> sharedJerseyShirtBabyModel;

    @Unique
    private static JoseTorresCosmeticArmorModel<?> sharedLonTerryMaskModel;

    @Unique
    private static JoseTorresCosmeticArmorModel<?> sharedLonTerryMaskBabyModel;

    @Unique
    private boolean currentRenderBaby;

    @Unique
    private S currentRenderState;

    @Unique
    private boolean currentRenderTimeValid;

    @Unique
    private long currentRenderTimeMs;

    @Unique
    private long getCurrentRenderTimeMs() {
        if (!this.currentRenderTimeValid) {
            this.currentRenderTimeMs = Util.getMeasuringTimeMs();
            this.currentRenderTimeValid = true;
        }
        return this.currentRenderTimeMs;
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
        this.currentRenderState = state;
        this.currentRenderTimeValid = false;
    }

    @Inject(
            method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/state/BipedEntityRenderState;FF)V",
            at = @At("RETURN")
    )
    private void clearCapturedRenderState(
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            S state,
            float limbAngle,
            float limbDistance,
            CallbackInfo ci
    ) {
        this.currentRenderState = null;
        this.currentRenderTimeValid = false;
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
        if (stack.isEmpty()) {
            return;
        }
        EquippableComponent equippable = stack.get(DataComponentTypes.EQUIPPABLE);
        if (equippable == null || equippable.slot() != slot) {
            return;
        }
        RegistryKey<EquipmentAsset> assetKey = equippable.assetId().orElse(null);
        if (ModArmorMaterials.REFINED_SCARLET_ASSET_KEY.equals(assetKey)) {
            boolean isLegs = slot == EquipmentSlot.LEGS;
            RefinedScarletArmorModel<S> customModel = getOrCreateRefinedModel(isLegs, this.currentRenderBaby);

            renderCustomModel(matrices, vertexConsumers, stack, slot, light, customModel,
                    isLegs ? EquipmentModel.LayerType.HUMANOID_LEGGINGS : EquipmentModel.LayerType.HUMANOID,
                    ModArmorMaterials.REFINED_SCARLET_ASSET_KEY);
            ci.cancel();
            return;
        }

        Tier3DArmorModel.Tier tier = resolveTierForAsset(assetKey);
        if (tier != null) {
            boolean isLegs = slot == EquipmentSlot.LEGS;
            Tier3DArmorModel<S> customModel = getOrCreateTierModel(tier, isLegs, this.currentRenderBaby);
            renderCustomModel(matrices, vertexConsumers, stack, slot, light, customModel,
                    isLegs ? EquipmentModel.LayerType.HUMANOID_LEGGINGS : EquipmentModel.LayerType.HUMANOID,
                    assetKey);
            RenderLayer glowLayer = resolveTierGlowLayer(tier, isLegs);
            if (glowLayer != null) {
                long nowMs = getCurrentRenderTimeMs();
                if (tier == Tier3DArmorModel.Tier.ASTRALITA_CROMICA) {
                    float baseCycle = (nowMs % 2200L) / 2200.0F;
                    float slotOffset = switch (slot) {
                        case FEET -> 0.00F;
                        case LEGS -> 0.16F;
                        case CHEST -> 0.32F;
                        case HEAD -> 0.48F;
                        default -> 0.00F;
                    };
                    customModel.render(
                            matrices,
                            vertexConsumers.getBuffer(glowLayer),
                            LightmapTextureManager.MAX_LIGHT_COORDINATE,
                            OverlayTexture.DEFAULT_UV,
                            evalAstralitaChromaticArgb(baseCycle + slotOffset)
                    );
                    RenderLayer pulseLayer = isLegs ? ASTRALITA_LEGGINGS_GLOW_PULSE_LAYER : ASTRALITA_HUMANOID_GLOW_PULSE_LAYER;
                    customModel.render(
                            matrices,
                            vertexConsumers.getBuffer(pulseLayer),
                            LightmapTextureManager.MAX_LIGHT_COORDINATE,
                            OverlayTexture.DEFAULT_UV,
                            evalAstralitaChromaticArgb(baseCycle + slotOffset + 0.33F)
                    );
                    RenderLayer crestLayer = isLegs ? ASTRALITA_LEGGINGS_GLOW_CREST_LAYER : ASTRALITA_HUMANOID_GLOW_CREST_LAYER;
                    customModel.render(
                            matrices,
                            vertexConsumers.getBuffer(crestLayer),
                            LightmapTextureManager.MAX_LIGHT_COORDINATE,
                            OverlayTexture.DEFAULT_UV,
                            evalAstralitaChromaticArgb(baseCycle + slotOffset + 0.66F)
                    );
                } else if (tier == Tier3DArmorModel.Tier.ANORITA) {
                    float pulse = 0.36F + 0.40F * (0.5F + 0.5F * MathHelper.sin((nowMs % 3000L) / 3000.0F * MathHelper.TAU));
                    int alpha = MathHelper.clamp(Math.round(pulse * 255.0F), 92, 194);
                    customModel.render(
                            matrices,
                            vertexConsumers.getBuffer(glowLayer),
                            LightmapTextureManager.MAX_LIGHT_COORDINATE,
                            OverlayTexture.DEFAULT_UV,
                            (alpha << 24) | 0xFFFFFF
                    );
                } else {
                    float wave = 0.5F - 0.5F * MathHelper.cos((nowMs % 2600L) / 2600.0F * MathHelper.TAU);
                    float onOff = wave * wave;
                    int alpha = MathHelper.clamp(Math.round(onOff * 252.0F), 0, 252);
                    if (alpha > 8) {
                        customModel.render(
                                matrices,
                                vertexConsumers.getBuffer(glowLayer),
                                LightmapTextureManager.MAX_LIGHT_COORDINATE,
                                OverlayTexture.DEFAULT_UV,
                                (alpha << 24) | 0xFFFFFF
                        );
                    }
                }
            }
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
    @SuppressWarnings("unchecked")
    private RefinedScarletArmorModel<S> getOrCreateRefinedModel(boolean isLegs, boolean baby) {
        if (isLegs) {
            if (baby) {
                if (sharedRefinedBabyInnerModel == null) {
                    sharedRefinedBabyInnerModel = RefinedScarletArmorModel.createInnerModel(true);
                }
                return (RefinedScarletArmorModel<S>) sharedRefinedBabyInnerModel;
            }
            if (sharedRefinedInnerModel == null) {
                sharedRefinedInnerModel = RefinedScarletArmorModel.createInnerModel(false);
            }
            return (RefinedScarletArmorModel<S>) sharedRefinedInnerModel;
        }
        if (baby) {
            if (sharedRefinedBabyOuterModel == null) {
                sharedRefinedBabyOuterModel = RefinedScarletArmorModel.createOuterModel(true);
            }
            return (RefinedScarletArmorModel<S>) sharedRefinedBabyOuterModel;
        }
        if (sharedRefinedOuterModel == null) {
            sharedRefinedOuterModel = RefinedScarletArmorModel.createOuterModel(false);
        }
        return (RefinedScarletArmorModel<S>) sharedRefinedOuterModel;
    }

    @Unique
    @SuppressWarnings("unchecked")
    private JoseTorresCosmeticArmorModel<S> resolveCosmeticModel(RegistryKey<EquipmentAsset> assetKey, EquipmentSlot slot) {
        if (assetKey == null) {
            return null;
        }
        if (slot == EquipmentSlot.HEAD && ModArmorMaterials.GRUPO_FIRME_HAT_ASSET_KEY.equals(assetKey)) {
            if (this.currentRenderBaby) {
                if (sharedCowboyHatBabyModel == null) {
                    sharedCowboyHatBabyModel = JoseTorresCosmeticArmorModel.createCowboyHatModel(true);
                }
                return (JoseTorresCosmeticArmorModel<S>) sharedCowboyHatBabyModel;
            }
            if (sharedCowboyHatModel == null) {
                sharedCowboyHatModel = JoseTorresCosmeticArmorModel.createCowboyHatModel(false);
            }
            return (JoseTorresCosmeticArmorModel<S>) sharedCowboyHatModel;
        }
        if (slot == EquipmentSlot.HEAD && ModArmorMaterials.PODCAST_HEADPHONES_ASSET_KEY.equals(assetKey)) {
            if (this.currentRenderBaby) {
                if (sharedHeadphonesBabyModel == null) {
                    sharedHeadphonesBabyModel = JoseTorresCosmeticArmorModel.createHeadphonesModel(true);
                }
                return (JoseTorresCosmeticArmorModel<S>) sharedHeadphonesBabyModel;
            }
            if (sharedHeadphonesModel == null) {
                sharedHeadphonesModel = JoseTorresCosmeticArmorModel.createHeadphonesModel(false);
            }
            return (JoseTorresCosmeticArmorModel<S>) sharedHeadphonesModel;
        }
        if (slot == EquipmentSlot.CHEST && (ModArmorMaterials.MEXICO_GREEN_SHIRT_ASSET_KEY.equals(assetKey)
                || ModArmorMaterials.MEXICO_WHITE_SHIRT_ASSET_KEY.equals(assetKey))) {
            if (this.currentRenderBaby) {
                if (sharedJerseyShirtBabyModel == null) {
                    sharedJerseyShirtBabyModel = JoseTorresCosmeticArmorModel.createJerseyShirtModel(true);
                }
                return (JoseTorresCosmeticArmorModel<S>) sharedJerseyShirtBabyModel;
            }
            if (sharedJerseyShirtModel == null) {
                sharedJerseyShirtModel = JoseTorresCosmeticArmorModel.createJerseyShirtModel(false);
            }
            return (JoseTorresCosmeticArmorModel<S>) sharedJerseyShirtModel;
        }
        if (slot == EquipmentSlot.HEAD && ModArmorMaterials.LON_TERRY_MASK_ASSET_KEY.equals(assetKey)) {
            if (this.currentRenderBaby) {
                if (sharedLonTerryMaskBabyModel == null) {
                    sharedLonTerryMaskBabyModel = JoseTorresCosmeticArmorModel.createLonTerryMaskModel(true);
                }
                return (JoseTorresCosmeticArmorModel<S>) sharedLonTerryMaskBabyModel;
            }
            if (sharedLonTerryMaskModel == null) {
                sharedLonTerryMaskModel = JoseTorresCosmeticArmorModel.createLonTerryMaskModel(false);
            }
            return (JoseTorresCosmeticArmorModel<S>) sharedLonTerryMaskModel;
        }
        return null;
    }

    @Unique
    private static Tier3DArmorModel.Tier resolveTierForAsset(@org.jetbrains.annotations.Nullable RegistryKey<EquipmentAsset> assetKey) {
        if (assetKey == null) {
            return null;
        }
        if (ModArmorMaterials.SALARIO_IMPERIAL_ASSET_KEY.equals(assetKey)) {
            return Tier3DArmorModel.Tier.SALARIO_IMPERIAL;
        }
        if (ModArmorMaterials.ANORITA_ASSET_KEY.equals(assetKey)) {
            return Tier3DArmorModel.Tier.ANORITA;
        }
        if (ModArmorMaterials.ASTRALITA_CROMICA_ASSET_KEY.equals(assetKey)) {
            return Tier3DArmorModel.Tier.ASTRALITA_CROMICA;
        }
        return null;
    }

    @Unique
    private static RenderLayer resolveTierGlowLayer(Tier3DArmorModel.Tier tier, boolean isLegs) {
        return switch (tier) {
            case SALARIO_IMPERIAL -> isLegs ? SALARIO_LEGGINGS_GLOW_LAYER : SALARIO_HUMANOID_GLOW_LAYER;
            case ANORITA -> isLegs ? ANORITA_LEGGINGS_GLOW_LAYER : ANORITA_HUMANOID_GLOW_LAYER;
            case ASTRALITA_CROMICA -> isLegs ? ASTRALITA_LEGGINGS_GLOW_LAYER : ASTRALITA_HUMANOID_GLOW_LAYER;
        };
    }

    @Unique
    private static int evalAstralitaChromaticArgb(float phase) {
        float p = phase - MathHelper.floor(phase);
        int r0, g0, b0, a0;
        int r1, g1, b1, a1;
        float t;
        if (p < 0.25F) {
            t = p / 0.25F;
            r0 = 0xFF; g0 = 0xFF; b0 = 0xFF; a0 = 255;
            r1 = 0x2C; g1 = 0xE6; b1 = 0xFF; a1 = 252;
        } else if (p < 0.55F) {
            t = (p - 0.25F) / 0.30F;
            r0 = 0x2C; g0 = 0xE6; b0 = 0xFF; a0 = 252;
            r1 = 0xC8; g1 = 0x55; b1 = 0xFF; a1 = 246;
        } else if (p < 0.80F) {
            t = (p - 0.55F) / 0.25F;
            r0 = 0xC8; g0 = 0x55; b0 = 0xFF; a0 = 246;
            r1 = 0x4E; g1 = 0x8B; b1 = 0xFF; a1 = 250;
        } else {
            t = (p - 0.80F) / 0.20F;
            r0 = 0x4E; g0 = 0x8B; b0 = 0xFF; a0 = 250;
            r1 = 0xFF; g1 = 0xFF; b1 = 0xFF; a1 = 255;
        }
        int a = MathHelper.clamp(Math.round(MathHelper.lerp(t, a0, a1)), 0, 255);
        int r = MathHelper.clamp(Math.round(MathHelper.lerp(t, r0, r1)), 0, 255);
        int g = MathHelper.clamp(Math.round(MathHelper.lerp(t, g0, g1)), 0, 255);
        int b = MathHelper.clamp(Math.round(MathHelper.lerp(t, b0, b1)), 0, 255);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    @Unique
    @SuppressWarnings("unchecked")
    private Tier3DArmorModel<S> getOrCreateTierModel(Tier3DArmorModel.Tier tier, boolean isLegs, boolean baby) {
        return switch (tier) {
            case SALARIO_IMPERIAL -> {
                if (isLegs) {
                    if (baby) {
                        if (sharedSalarioBabyInnerModel == null) {
                            sharedSalarioBabyInnerModel = Tier3DArmorModel.createInnerModel(tier, true);
                        }
                        yield (Tier3DArmorModel<S>) sharedSalarioBabyInnerModel;
                    }
                    if (sharedSalarioInnerModel == null) {
                        sharedSalarioInnerModel = Tier3DArmorModel.createInnerModel(tier, false);
                    }
                    yield (Tier3DArmorModel<S>) sharedSalarioInnerModel;
                }
                if (baby) {
                    if (sharedSalarioBabyOuterModel == null) {
                        sharedSalarioBabyOuterModel = Tier3DArmorModel.createOuterModel(tier, true);
                    }
                    yield (Tier3DArmorModel<S>) sharedSalarioBabyOuterModel;
                }
                if (sharedSalarioOuterModel == null) {
                    sharedSalarioOuterModel = Tier3DArmorModel.createOuterModel(tier, false);
                }
                yield (Tier3DArmorModel<S>) sharedSalarioOuterModel;
            }
            case ANORITA -> {
                if (isLegs) {
                    if (baby) {
                        if (sharedAnoritaBabyInnerModel == null) {
                            sharedAnoritaBabyInnerModel = Tier3DArmorModel.createInnerModel(tier, true);
                        }
                        yield (Tier3DArmorModel<S>) sharedAnoritaBabyInnerModel;
                    }
                    if (sharedAnoritaInnerModel == null) {
                        sharedAnoritaInnerModel = Tier3DArmorModel.createInnerModel(tier, false);
                    }
                    yield (Tier3DArmorModel<S>) sharedAnoritaInnerModel;
                }
                if (baby) {
                    if (sharedAnoritaBabyOuterModel == null) {
                        sharedAnoritaBabyOuterModel = Tier3DArmorModel.createOuterModel(tier, true);
                    }
                    yield (Tier3DArmorModel<S>) sharedAnoritaBabyOuterModel;
                }
                if (sharedAnoritaOuterModel == null) {
                    sharedAnoritaOuterModel = Tier3DArmorModel.createOuterModel(tier, false);
                }
                yield (Tier3DArmorModel<S>) sharedAnoritaOuterModel;
            }
            case ASTRALITA_CROMICA -> {
                if (isLegs) {
                    if (baby) {
                        if (sharedAstralitaBabyInnerModel == null) {
                            sharedAstralitaBabyInnerModel = Tier3DArmorModel.createInnerModel(tier, true);
                        }
                        yield (Tier3DArmorModel<S>) sharedAstralitaBabyInnerModel;
                    }
                    if (sharedAstralitaInnerModel == null) {
                        sharedAstralitaInnerModel = Tier3DArmorModel.createInnerModel(tier, false);
                    }
                    yield (Tier3DArmorModel<S>) sharedAstralitaInnerModel;
                }
                if (baby) {
                    if (sharedAstralitaBabyOuterModel == null) {
                        sharedAstralitaBabyOuterModel = Tier3DArmorModel.createOuterModel(tier, true);
                    }
                    yield (Tier3DArmorModel<S>) sharedAstralitaBabyOuterModel;
                }
                if (sharedAstralitaOuterModel == null) {
                    sharedAstralitaOuterModel = Tier3DArmorModel.createOuterModel(tier, false);
                }
                yield (Tier3DArmorModel<S>) sharedAstralitaOuterModel;
            }
        };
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
        if (customModel instanceof Tier3DArmorModel<?> tierModel) {
            if (this.currentRenderState != null) {
                ((Tier3DArmorModel<S>) tierModel).animateExtraParts(this.currentRenderState, slot);
            } else {
                float fallbackCharge = tierModel == sharedAstralitaOuterModel
                        ? AstralitaSpikeChargeManager.getClientChargeRatio(MinecraftClient.getInstance().player)
                        : 0.0F;
                tierModel.animateAnoritaRestByTime(getCurrentRenderTimeMs(), slot, fallbackCharge);
            }
        }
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
        if (stack.isEmpty()) {
            return;
        }
        EquippableComponent equippable = stack.get(DataComponentTypes.EQUIPPABLE);
        if (equippable == null || equippable.slot() != slot) {
            return;
        }
        RegistryKey<EquipmentAsset> assetKey = equippable.assetId().orElse(null);
        if (!ModArmorMaterials.JOTWILS_SCARLET_ASSET_KEY.equals(assetKey)) {
            return;
        }

        boolean isLegs = slot == EquipmentSlot.LEGS;
        float pulse = 0.86F + 0.14F * MathHelper.sin((getCurrentRenderTimeMs() % 3200L) / 3200.0F * MathHelper.TAU);
        int alpha = MathHelper.clamp(Math.round(pulse * 255.0F), 200, 255);
        int argb = (alpha << 24) | 0xFFFFFF;

        defaultModel.render(
                matrices,
                vertexConsumers.getBuffer(isLegs ? JOTWILS_LEGGINGS_GLOW_LAYER : JOTWILS_HUMANOID_GLOW_LAYER),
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
