package pruebano1.modid.mixin;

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
    private RefinedScarletArmorModel<S> refinedOuterModel;

    @Unique
    private RefinedScarletArmorModel<S> refinedInnerModel;

    @Unique
    private RefinedScarletArmorModel<S> refinedBabyOuterModel;

    @Unique
    private RefinedScarletArmorModel<S> refinedBabyInnerModel;

    @Unique
    private Tier3DArmorModel<S> salarioOuterModel;

    @Unique
    private Tier3DArmorModel<S> salarioInnerModel;

    @Unique
    private Tier3DArmorModel<S> salarioBabyOuterModel;

    @Unique
    private Tier3DArmorModel<S> salarioBabyInnerModel;

    @Unique
    private Tier3DArmorModel<S> anoritaOuterModel;

    @Unique
    private Tier3DArmorModel<S> anoritaInnerModel;

    @Unique
    private Tier3DArmorModel<S> anoritaBabyOuterModel;

    @Unique
    private Tier3DArmorModel<S> anoritaBabyInnerModel;

    @Unique
    private Tier3DArmorModel<S> astralitaOuterModel;

    @Unique
    private Tier3DArmorModel<S> astralitaInnerModel;

    @Unique
    private Tier3DArmorModel<S> astralitaBabyOuterModel;

    @Unique
    private Tier3DArmorModel<S> astralitaBabyInnerModel;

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
    private JoseTorresCosmeticArmorModel<S> lonTerryMaskModel;

    @Unique
    private JoseTorresCosmeticArmorModel<S> lonTerryMaskBabyModel;

    @Unique
    private boolean currentRenderBaby;

    @Unique
    private S currentRenderState;

    @Unique
    private long currentRenderTimeMs;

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
        this.currentRenderTimeMs = Util.getMeasuringTimeMs();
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
                long nowMs = this.currentRenderTimeMs;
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
    private RefinedScarletArmorModel<S> getOrCreateRefinedModel(boolean isLegs, boolean baby) {
        if (isLegs) {
            if (baby) {
                if (this.refinedBabyInnerModel == null) {
                    this.refinedBabyInnerModel = RefinedScarletArmorModel.createInnerModel(true);
                }
                return this.refinedBabyInnerModel;
            }
            if (this.refinedInnerModel == null) {
                this.refinedInnerModel = RefinedScarletArmorModel.createInnerModel(false);
            }
            return this.refinedInnerModel;
        }
        if (baby) {
            if (this.refinedBabyOuterModel == null) {
                this.refinedBabyOuterModel = RefinedScarletArmorModel.createOuterModel(true);
            }
            return this.refinedBabyOuterModel;
        }
        if (this.refinedOuterModel == null) {
            this.refinedOuterModel = RefinedScarletArmorModel.createOuterModel(false);
        }
        return this.refinedOuterModel;
    }

    @Unique
    private JoseTorresCosmeticArmorModel<S> resolveCosmeticModel(RegistryKey<EquipmentAsset> assetKey, EquipmentSlot slot) {
        if (assetKey == null) {
            return null;
        }
        if (slot == EquipmentSlot.HEAD && ModArmorMaterials.GRUPO_FIRME_HAT_ASSET_KEY.equals(assetKey)) {
            if (this.currentRenderBaby) {
                if (this.cowboyHatBabyModel == null) {
                    this.cowboyHatBabyModel = JoseTorresCosmeticArmorModel.createCowboyHatModel(true);
                }
                return this.cowboyHatBabyModel;
            }
            if (this.cowboyHatModel == null) {
                this.cowboyHatModel = JoseTorresCosmeticArmorModel.createCowboyHatModel(false);
            }
            return this.cowboyHatModel;
        }
        if (slot == EquipmentSlot.HEAD && ModArmorMaterials.PODCAST_HEADPHONES_ASSET_KEY.equals(assetKey)) {
            if (this.currentRenderBaby) {
                if (this.headphonesBabyModel == null) {
                    this.headphonesBabyModel = JoseTorresCosmeticArmorModel.createHeadphonesModel(true);
                }
                return this.headphonesBabyModel;
            }
            if (this.headphonesModel == null) {
                this.headphonesModel = JoseTorresCosmeticArmorModel.createHeadphonesModel(false);
            }
            return this.headphonesModel;
        }
        if (slot == EquipmentSlot.CHEST && (ModArmorMaterials.MEXICO_GREEN_SHIRT_ASSET_KEY.equals(assetKey)
                || ModArmorMaterials.MEXICO_WHITE_SHIRT_ASSET_KEY.equals(assetKey))) {
            if (this.currentRenderBaby) {
                if (this.jerseyShirtBabyModel == null) {
                    this.jerseyShirtBabyModel = JoseTorresCosmeticArmorModel.createJerseyShirtModel(true);
                }
                return this.jerseyShirtBabyModel;
            }
            if (this.jerseyShirtModel == null) {
                this.jerseyShirtModel = JoseTorresCosmeticArmorModel.createJerseyShirtModel(false);
            }
            return this.jerseyShirtModel;
        }
        if (slot == EquipmentSlot.HEAD && ModArmorMaterials.LON_TERRY_MASK_ASSET_KEY.equals(assetKey)) {
            if (this.currentRenderBaby) {
                if (this.lonTerryMaskBabyModel == null) {
                    this.lonTerryMaskBabyModel = JoseTorresCosmeticArmorModel.createLonTerryMaskModel(true);
                }
                return this.lonTerryMaskBabyModel;
            }
            if (this.lonTerryMaskModel == null) {
                this.lonTerryMaskModel = JoseTorresCosmeticArmorModel.createLonTerryMaskModel(false);
            }
            return this.lonTerryMaskModel;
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
    private Tier3DArmorModel<S> getOrCreateTierModel(Tier3DArmorModel.Tier tier, boolean isLegs, boolean baby) {
        return switch (tier) {
            case SALARIO_IMPERIAL -> {
                if (isLegs) {
                    if (baby) {
                        if (this.salarioBabyInnerModel == null) {
                            this.salarioBabyInnerModel = Tier3DArmorModel.createInnerModel(tier, true);
                        }
                        yield this.salarioBabyInnerModel;
                    }
                    if (this.salarioInnerModel == null) {
                        this.salarioInnerModel = Tier3DArmorModel.createInnerModel(tier, false);
                    }
                    yield this.salarioInnerModel;
                }
                if (baby) {
                    if (this.salarioBabyOuterModel == null) {
                        this.salarioBabyOuterModel = Tier3DArmorModel.createOuterModel(tier, true);
                    }
                    yield this.salarioBabyOuterModel;
                }
                if (this.salarioOuterModel == null) {
                    this.salarioOuterModel = Tier3DArmorModel.createOuterModel(tier, false);
                }
                yield this.salarioOuterModel;
            }
            case ANORITA -> {
                if (isLegs) {
                    if (baby) {
                        if (this.anoritaBabyInnerModel == null) {
                            this.anoritaBabyInnerModel = Tier3DArmorModel.createInnerModel(tier, true);
                        }
                        yield this.anoritaBabyInnerModel;
                    }
                    if (this.anoritaInnerModel == null) {
                        this.anoritaInnerModel = Tier3DArmorModel.createInnerModel(tier, false);
                    }
                    yield this.anoritaInnerModel;
                }
                if (baby) {
                    if (this.anoritaBabyOuterModel == null) {
                        this.anoritaBabyOuterModel = Tier3DArmorModel.createOuterModel(tier, true);
                    }
                    yield this.anoritaBabyOuterModel;
                }
                if (this.anoritaOuterModel == null) {
                    this.anoritaOuterModel = Tier3DArmorModel.createOuterModel(tier, false);
                }
                yield this.anoritaOuterModel;
            }
            case ASTRALITA_CROMICA -> {
                if (isLegs) {
                    if (baby) {
                        if (this.astralitaBabyInnerModel == null) {
                            this.astralitaBabyInnerModel = Tier3DArmorModel.createInnerModel(tier, true);
                        }
                        yield this.astralitaBabyInnerModel;
                    }
                    if (this.astralitaInnerModel == null) {
                        this.astralitaInnerModel = Tier3DArmorModel.createInnerModel(tier, false);
                    }
                    yield this.astralitaInnerModel;
                }
                if (baby) {
                    if (this.astralitaBabyOuterModel == null) {
                        this.astralitaBabyOuterModel = Tier3DArmorModel.createOuterModel(tier, true);
                    }
                    yield this.astralitaBabyOuterModel;
                }
                if (this.astralitaOuterModel == null) {
                    this.astralitaOuterModel = Tier3DArmorModel.createOuterModel(tier, false);
                }
                yield this.astralitaOuterModel;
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
                tierModel.animateAnoritaRestByTime(this.currentRenderTimeMs, slot);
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
        EquippableComponent equippable = stack.get(DataComponentTypes.EQUIPPABLE);
        if (equippable == null || equippable.slot() != slot) {
            return;
        }
        RegistryKey<EquipmentAsset> assetKey = equippable.assetId().orElse(null);
        if (!ModArmorMaterials.JOTWILS_SCARLET_ASSET_KEY.equals(assetKey)) {
            return;
        }

        boolean isLegs = slot == EquipmentSlot.LEGS;
        float pulse = 0.86F + 0.14F * MathHelper.sin((this.currentRenderTimeMs % 3200L) / 3200.0F * MathHelper.TAU);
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
