package pruebano1.modid;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.component.type.DeathProtectionComponent;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.component.type.ConsumableComponents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.*;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.item.consume.ApplyEffectsConsumeEffect;
import net.minecraft.item.consume.ClearAllEffectsConsumeEffect;
import net.minecraft.item.equipment.EquipmentType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.Unit;
import net.minecraft.text.Text;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.item.AnexadorItem;
import net.minecraft.item.TridentItem;
import pruebano1.modid.item.AnoritaArmorItem;
import pruebano1.modid.item.AnoritaSwordItem;
import pruebano1.modid.item.AnoritaTridentItem;
import pruebano1.modid.item.AstralitaCromicaArmorItem;
import pruebano1.modid.item.AstralitaCromicaAxeItem;
import pruebano1.modid.item.AstralitaCromicaHoeItem;
import pruebano1.modid.item.AstralitaCromicaPickaxeItem;
import pruebano1.modid.item.AstralitaCromicaShovelItem;
import pruebano1.modid.item.AstralitaCromicaSwordItem;
import pruebano1.modid.item.BienestarCardItem;
import pruebano1.modid.item.BotiquinTacticoItem;
import pruebano1.modid.item.BraceletHelper;
import pruebano1.modid.item.CajaMisteriosaDrafteaItem;
import pruebano1.modid.item.CapsulaRetornoItem;
import pruebano1.modid.item.CisternaProjectileAmmoItem;
import pruebano1.modid.item.CorazonDePiedraItem;
import pruebano1.modid.item.CosmeticWearableItem;
import pruebano1.modid.item.DungeonBowItem;
import pruebano1.modid.item.GanchoImpulsoItem;
import pruebano1.modid.item.HeatBraceletItem;
import pruebano1.modid.item.JotwilsScarletArmorItem;
import pruebano1.modid.item.JotwilsScarletSwordItem;
import pruebano1.modid.item.LonTotemItem;
import pruebano1.modid.item.MegafonoItem;
import pruebano1.modid.item.MionlirItem;
import pruebano1.modid.item.RadarEstructurasItem;
import pruebano1.modid.item.AnoritaBraceletItem;
import pruebano1.modid.item.AstralitaCromicaBraceletItem;
import pruebano1.modid.item.RefinedBraceletItem;
import pruebano1.modid.item.SalarioImperialBraceletItem;
import pruebano1.modid.item.RefinedScarletArmorItem;
import pruebano1.modid.item.SalarioImperialArmorItem;
import pruebano1.modid.item.ShotDeYakultItem;
import pruebano1.modid.item.TeclatotemItem;
import pruebano1.modid.item.TerryBackpackItem;
import pruebano1.modid.item.TerryBackpackTier;
import pruebano1.modid.item.TokenFornaitItem;
import pruebano1.modid.item.Top1SpecialItemHelper;
import pruebano1.modid.item.Top1SpecialObjectItem;
import pruebano1.modid.item.Top1TitleItem;

import java.util.List;

public class ModItem {

    public static final RegistryKey<Item> RAW_SCARLET_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "raw_scarlet"));
    public static final Item RAW_SCARLET = new Item(new Item.Settings().registryKey(RAW_SCARLET_KEY));

    public static final RegistryKey<Item> SCARLET_INGOT_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_ingot"));
    public static final Item SCARLET_INGOT = new Item(new Item.Settings().registryKey(SCARLET_INGOT_KEY));

    public static final RegistryKey<Item> SCARLET_SWORD_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_sword"));
    public static final RegistryKey<Item> SCARLET_PICKAXE_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_pickaxe"));
    public static final RegistryKey<Item> SCARLET_AXE_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_axe"));
    public static final RegistryKey<Item> SCARLET_SHOVEL_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_shovel"));
    public static final RegistryKey<Item> SCARLET_HOE_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_hoe"));

    // Creación de las Herramientas
    public static final Item SCARLET_SWORD = new SwordItem(ModToolMaterials.SCARLET, 3, -2.4F, new Item.Settings().registryKey(SCARLET_SWORD_KEY));
    public static final Item SCARLET_PICKAXE = new PickaxeItem(ModToolMaterials.SCARLET, 1, -2.8F, new Item.Settings().registryKey(SCARLET_PICKAXE_KEY));
    public static final Item SCARLET_AXE = new AxeItem(ModToolMaterials.SCARLET, 5.0F, -3.0F, new Item.Settings().registryKey(SCARLET_AXE_KEY));
    public static final Item SCARLET_SHOVEL = new ShovelItem(ModToolMaterials.SCARLET, 1.5F, -3.0F, new Item.Settings().registryKey(SCARLET_SHOVEL_KEY));
    public static final Item SCARLET_HOE = new HoeItem(ModToolMaterials.SCARLET, -3.0F, 0.0F, new Item.Settings().registryKey(SCARLET_HOE_KEY));

    public static final RegistryKey<Item> SCARLET_HELMET_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_helmet"));
    public static final RegistryKey<Item> SCARLET_CHESTPLATE_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_chestplate"));
    public static final RegistryKey<Item> SCARLET_LEGGINGS_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_leggings"));
    public static final RegistryKey<Item> SCARLET_BOOTS_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_boots"));

    public static final Item SCARLET_HELMET = new ArmorItem(
            ModArmorMaterials.SCARLET,
            EquipmentType.HELMET,
            new Item.Settings().registryKey(SCARLET_HELMET_KEY)
    );
    public static final Item SCARLET_CHESTPLATE = new ArmorItem(
            ModArmorMaterials.SCARLET,
            EquipmentType.CHESTPLATE,
            new Item.Settings().registryKey(SCARLET_CHESTPLATE_KEY)
    );
    public static final Item SCARLET_LEGGINGS = new ArmorItem(
            ModArmorMaterials.SCARLET,
            EquipmentType.LEGGINGS,
            new Item.Settings().registryKey(SCARLET_LEGGINGS_KEY)
    );
    public static final Item SCARLET_BOOTS = new ArmorItem(
            ModArmorMaterials.SCARLET,
            EquipmentType.BOOTS,
            new Item.Settings().registryKey(SCARLET_BOOTS_KEY)
    );

    public static final RegistryKey<Item> FIRE_BALL_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "fire_ball")
    );
    public static final Item FIRE_BALL = new FireBallItem(
            new Item.Settings()
                    .registryKey(FIRE_BALL_KEY)
                    .maxCount(64)
                    .rarity(Rarity.UNCOMMON)
                    .fireproof()
    );

    public static final RegistryKey<Item> HEAT_DIAMOND_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "heat_diamond")
    );
    public static final Item HEAT_DIAMOND = new Item(
            new Item.Settings()
                    .registryKey(HEAT_DIAMOND_KEY)
                    .rarity(Rarity.RARE)
                    .fireproof()
    );

    public static final RegistryKey<Item> JOTWILS_UPGRADE_SMITHING_TEMPLATE_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "jotwils_upgrade_smithing_template")
    );
    public static final Item JOTWILS_UPGRADE_SMITHING_TEMPLATE = new SmithingTemplateItem(
            Text.translatable("item.prueba_no1.smithing_template.jotwils_upgrade.applies_to").formatted(Formatting.BLUE),
            Text.translatable("item.prueba_no1.smithing_template.jotwils_upgrade.ingredients").formatted(Formatting.BLUE),
            Text.translatable("item.prueba_no1.smithing_template.jotwils_upgrade.base_slot_description"),
            Text.translatable("item.prueba_no1.smithing_template.jotwils_upgrade.additions_slot_description"),
            List.of(
                    Identifier.ofVanilla("container/slot/helmet"),
                    Identifier.ofVanilla("container/slot/sword"),
                    Identifier.ofVanilla("container/slot/chestplate"),
                    Identifier.ofVanilla("container/slot/pickaxe"),
                    Identifier.ofVanilla("container/slot/leggings"),
                    Identifier.ofVanilla("container/slot/axe"),
                    Identifier.ofVanilla("container/slot/boots"),
                    Identifier.ofVanilla("container/slot/hoe"),
                    Identifier.ofVanilla("container/slot/shovel")
            ),
            List.of(Identifier.ofVanilla("container/slot/diamond")),
            new Item.Settings()
                    .registryKey(JOTWILS_UPGRADE_SMITHING_TEMPLATE_KEY)
                    .rarity(Rarity.EPIC)
                    .fireproof()
    );

    public static final RegistryKey<Item> JOTWILS_SCARLET_SWORD_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "jotwils_scarlet_sword"));
    public static final RegistryKey<Item> JOTWILS_SCARLET_PICKAXE_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "jotwils_scarlet_pickaxe"));
    public static final RegistryKey<Item> JOTWILS_SCARLET_AXE_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "jotwils_scarlet_axe"));
    public static final RegistryKey<Item> JOTWILS_SCARLET_SHOVEL_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "jotwils_scarlet_shovel"));
    public static final RegistryKey<Item> JOTWILS_SCARLET_HOE_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "jotwils_scarlet_hoe"));

    public static final Item JOTWILS_SCARLET_SWORD = new JotwilsScarletSwordItem(
            ModToolMaterials.JOTWILS_SCARLET, 3, -2.4F,
            new Item.Settings().registryKey(JOTWILS_SCARLET_SWORD_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item JOTWILS_SCARLET_PICKAXE = new PickaxeItem(
            ModToolMaterials.JOTWILS_SCARLET, 1, -2.8F,
            new Item.Settings().registryKey(JOTWILS_SCARLET_PICKAXE_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item JOTWILS_SCARLET_AXE = new AxeItem(
            ModToolMaterials.JOTWILS_SCARLET, 5.0F, -3.0F,
            new Item.Settings().registryKey(JOTWILS_SCARLET_AXE_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item JOTWILS_SCARLET_SHOVEL = new ShovelItem(
            ModToolMaterials.JOTWILS_SCARLET, 1.5F, -3.0F,
            new Item.Settings().registryKey(JOTWILS_SCARLET_SHOVEL_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item JOTWILS_SCARLET_HOE = new HoeItem(
            ModToolMaterials.JOTWILS_SCARLET, -3.0F, 0.0F,
            new Item.Settings().registryKey(JOTWILS_SCARLET_HOE_KEY).rarity(Rarity.RARE).fireproof()
    );

    public static final RegistryKey<Item> JOTWILS_SCARLET_HELMET_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "jotwils_scarlet_helmet"));
    public static final RegistryKey<Item> JOTWILS_SCARLET_CHESTPLATE_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "jotwils_scarlet_chestplate"));
    public static final RegistryKey<Item> JOTWILS_SCARLET_LEGGINGS_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "jotwils_scarlet_leggings"));
    public static final RegistryKey<Item> JOTWILS_SCARLET_BOOTS_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "jotwils_scarlet_boots"));

    public static final Item JOTWILS_SCARLET_HELMET = new JotwilsScarletArmorItem(
            ModArmorMaterials.JOTWILS_SCARLET,
            EquipmentType.HELMET,
            new Item.Settings().registryKey(JOTWILS_SCARLET_HELMET_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item JOTWILS_SCARLET_CHESTPLATE = new JotwilsScarletArmorItem(
            ModArmorMaterials.JOTWILS_SCARLET,
            EquipmentType.CHESTPLATE,
            new Item.Settings().registryKey(JOTWILS_SCARLET_CHESTPLATE_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item JOTWILS_SCARLET_LEGGINGS = new JotwilsScarletArmorItem(
            ModArmorMaterials.JOTWILS_SCARLET,
            EquipmentType.LEGGINGS,
            new Item.Settings().registryKey(JOTWILS_SCARLET_LEGGINGS_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item JOTWILS_SCARLET_BOOTS = new JotwilsScarletArmorItem(
            ModArmorMaterials.JOTWILS_SCARLET,
            EquipmentType.BOOTS,
            new Item.Settings().registryKey(JOTWILS_SCARLET_BOOTS_KEY).rarity(Rarity.RARE).fireproof()
    );

    public static final RegistryKey<Item> REFINED_SCARLET_INGOT_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "refined_scarlet_ingot")
    );
    public static final Item REFINED_SCARLET_INGOT = new Item(
            new Item.Settings()
                    .registryKey(REFINED_SCARLET_INGOT_KEY)
                    .rarity(Rarity.RARE)
                    .fireproof()
    );

    public static final RegistryKey<Item> REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "refined_scarlet_upgrade_smithing_template")
    );
    public static final Item REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE = new SmithingTemplateItem(
            Text.translatable("item.prueba_no1.smithing_template.refined_scarlet_upgrade.applies_to").formatted(Formatting.BLUE),
            Text.translatable("item.prueba_no1.smithing_template.refined_scarlet_upgrade.ingredients").formatted(Formatting.BLUE),
            Text.translatable("item.prueba_no1.smithing_template.refined_scarlet_upgrade.base_slot_description"),
            Text.translatable("item.prueba_no1.smithing_template.refined_scarlet_upgrade.additions_slot_description"),
            List.of(
                    Identifier.ofVanilla("container/slot/helmet"),
                    Identifier.ofVanilla("container/slot/sword"),
                    Identifier.ofVanilla("container/slot/chestplate"),
                    Identifier.ofVanilla("container/slot/pickaxe"),
                    Identifier.ofVanilla("container/slot/leggings"),
                    Identifier.ofVanilla("container/slot/axe"),
                    Identifier.ofVanilla("container/slot/boots"),
                    Identifier.ofVanilla("container/slot/hoe"),
                    Identifier.ofVanilla("container/slot/shovel")
            ),
            List.of(Identifier.ofVanilla("container/slot/ingot")),
            new Item.Settings()
                    .registryKey(REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE_KEY)
                    .rarity(Rarity.EPIC)
                    .fireproof()
    );

    public static final RegistryKey<Item> REFINED_SCARLET_SWORD_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "refined_scarlet_sword"));
    public static final RegistryKey<Item> REFINED_SCARLET_PICKAXE_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "refined_scarlet_pickaxe"));
    public static final RegistryKey<Item> REFINED_SCARLET_AXE_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "refined_scarlet_axe"));
    public static final RegistryKey<Item> REFINED_SCARLET_SHOVEL_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "refined_scarlet_shovel"));
    public static final RegistryKey<Item> REFINED_SCARLET_HOE_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "refined_scarlet_hoe"));

    public static final Item REFINED_SCARLET_SWORD = new SwordItem(
            ModToolMaterials.REFINED_SCARLET, 3, -2.4F,
            new Item.Settings().registryKey(REFINED_SCARLET_SWORD_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item REFINED_SCARLET_PICKAXE = new PickaxeItem(
            ModToolMaterials.REFINED_SCARLET, 1, -2.8F,
            new Item.Settings().registryKey(REFINED_SCARLET_PICKAXE_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item REFINED_SCARLET_AXE = new AxeItem(
            ModToolMaterials.REFINED_SCARLET, 5.0F, -3.0F,
            new Item.Settings().registryKey(REFINED_SCARLET_AXE_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item REFINED_SCARLET_SHOVEL = new ShovelItem(
            ModToolMaterials.REFINED_SCARLET, 1.5F, -3.0F,
            new Item.Settings().registryKey(REFINED_SCARLET_SHOVEL_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item REFINED_SCARLET_HOE = new HoeItem(
            ModToolMaterials.REFINED_SCARLET, -5.0F, 0.0F,
            new Item.Settings().registryKey(REFINED_SCARLET_HOE_KEY).rarity(Rarity.RARE).fireproof()
    );

    public static final RegistryKey<Item> REFINED_SCARLET_HELMET_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "refined_scarlet_helmet"));
    public static final RegistryKey<Item> REFINED_SCARLET_CHESTPLATE_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "refined_scarlet_chestplate"));
    public static final RegistryKey<Item> REFINED_SCARLET_LEGGINGS_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "refined_scarlet_leggings"));
    public static final RegistryKey<Item> REFINED_SCARLET_BOOTS_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "refined_scarlet_boots"));

    public static final Item REFINED_SCARLET_HELMET = new RefinedScarletArmorItem(
            ModArmorMaterials.REFINED_SCARLET,
            EquipmentType.HELMET,
            new Item.Settings().registryKey(REFINED_SCARLET_HELMET_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item REFINED_SCARLET_CHESTPLATE = new RefinedScarletArmorItem(
            ModArmorMaterials.REFINED_SCARLET,
            EquipmentType.CHESTPLATE,
            new Item.Settings().registryKey(REFINED_SCARLET_CHESTPLATE_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item REFINED_SCARLET_LEGGINGS = new RefinedScarletArmorItem(
            ModArmorMaterials.REFINED_SCARLET,
            EquipmentType.LEGGINGS,
            new Item.Settings().registryKey(REFINED_SCARLET_LEGGINGS_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item REFINED_SCARLET_BOOTS = new RefinedScarletArmorItem(
            ModArmorMaterials.REFINED_SCARLET,
            EquipmentType.BOOTS,
            new Item.Settings().registryKey(REFINED_SCARLET_BOOTS_KEY).rarity(Rarity.RARE).fireproof()
    );

    public static final RegistryKey<Item> SCARTY_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarty"));

    public static final Item SCARTY = new Item(
            new Item.Settings()
                    .registryKey(SCARTY_KEY)
                    .maxDamage(532)
                    .rarity(Rarity.RARE)
                    .repairable(ModToolMaterials.SCARLET_REPAIR)
                    // Permite planear exactamente como una Elytra convencional y usar cohetes
                    .component(DataComponentTypes.GLIDER, Unit.INSTANCE)
                    .component(
                            DataComponentTypes.EQUIPPABLE,
                            EquippableComponent.builder(EquipmentSlot.CHEST)
                                    .equipSound(SoundEvents.ITEM_ARMOR_EQUIP_ELYTRA)
                                    .model(ModArmorMaterials.SCARTY_ASSET_KEY)
                                    .damageOnHurt(true)
                                    .build()
                    )
                    // Atributos especiales al llevarla equipada en el pecho
                    .attributeModifiers(
                            AttributeModifiersComponent.builder()
                                    // Protección de una pechera de hierro (+6 de Armadura)
                                    .add(
                                            EntityAttributes.ARMOR,
                                            new EntityAttributeModifier(
                                                    Identifier.of(Prueba_no1.MOD_ID, "scarty_armor"),
                                                    6.0,
                                                    EntityAttributeModifier.Operation.ADD_VALUE
                                            ),
                                            AttributeModifierSlot.CHEST
                                    )
                                    // +10% más de daño a los ataques
                                    .add(
                                            EntityAttributes.ATTACK_DAMAGE,
                                            new EntityAttributeModifier(
                                                    Identifier.of(Prueba_no1.MOD_ID, "scarty_attack_bonus"),
                                                    0.10,
                                                    EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE
                                            ),
                                            AttributeModifierSlot.CHEST
                                    )
                                    // Resistencia al daño por caída (-75% de daño recibido al caer)
                                    .add(
                                            EntityAttributes.FALL_DAMAGE_MULTIPLIER,
                                            new EntityAttributeModifier(
                                                    Identifier.of(Prueba_no1.MOD_ID, "scarty_fall_resistance"),
                                                    -0.75,
                                                    EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE
                                            ),
                                            AttributeModifierSlot.CHEST
                                    )
                                    // +4 bloques extra de caída segura sin recibir nada de daño
                                    .add(
                                            EntityAttributes.SAFE_FALL_DISTANCE,
                                            new EntityAttributeModifier(
                                                    Identifier.of(Prueba_no1.MOD_ID, "scarty_safe_fall"),
                                                    4.0,
                                                    EntityAttributeModifier.Operation.ADD_VALUE
                                            ),
                                            AttributeModifierSlot.CHEST
                                    )
                                    .build()
                    )
    );

    public static final RegistryKey<Item> SCARLET_BRACELET_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "scarlet_bracelet")
    );
    public static final RegistryKey<Item> GOLDEN_SCARLET_BRACELET_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "golden_scarlet_bracelet")
    );
    public static final RegistryKey<Item> HEAT_BRACELET_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "heat_bracelet")
    );
    public static final RegistryKey<Item> REFINED_SCARLET_BRACELET_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "refined_scarlet_bracelet")
    );

    public static final Item SCARLET_BRACELET = new ScarletBraceletItem(
            8.0F,
            BraceletHelper.SHARED_COOLDOWN_SECONDS,
            false,
            new Item.Settings()
                    .registryKey(SCARLET_BRACELET_KEY)
                    .maxDamage(BraceletHelper.SHARED_MAX_DAMAGE)
                    .repairable(ModToolMaterials.SCARLET_REPAIR)
    );

    public static final Item GOLDEN_SCARLET_BRACELET = new ScarletBraceletItem(
            12.0F,
            BraceletHelper.SHARED_COOLDOWN_SECONDS,
            true,
            new Item.Settings()
                    .registryKey(GOLDEN_SCARLET_BRACELET_KEY)
                    .maxDamage(BraceletHelper.SHARED_MAX_DAMAGE)
                    .rarity(Rarity.RARE)
                    .repairable(ModToolMaterials.SCARLET_REPAIR)
    );

    // Fase 2
    public static final Item HEAT_BRACELET = new HeatBraceletItem(
            new Item.Settings()
                    .registryKey(HEAT_BRACELET_KEY)
                    .maxDamage(BraceletHelper.SHARED_MAX_DAMAGE)
                    .rarity(Rarity.RARE)
                    .fireproof()
                    .repairable(ModToolMaterials.JOTWILS_SCARLET_REPAIR)
    );

    // Fase 3
    public static final Item REFINED_SCARLET_BRACELET = new RefinedBraceletItem(
            new Item.Settings()
                    .registryKey(REFINED_SCARLET_BRACELET_KEY)
                    .maxDamage(BraceletHelper.SHARED_MAX_DAMAGE)
                    .rarity(Rarity.EPIC)
                    .fireproof()
                    .repairable(ModToolMaterials.REFINED_SCARLET_REPAIR)
    );

    // Fase 4 (Palacio Nacional)
    public static final RegistryKey<Item> SALARIO_IMPERIAL_BRACELET_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "salario_imperial_bracelet")
    );
    public static final Item SALARIO_IMPERIAL_BRACELET = new SalarioImperialBraceletItem(
            new Item.Settings()
                    .registryKey(SALARIO_IMPERIAL_BRACELET_KEY)
                    .maxDamage(SalarioImperialBraceletItem.MAX_DAMAGE)
                    .rarity(Rarity.EPIC)
                    .fireproof()
                    .repairable(ModToolMaterials.SALARIO_IMPERIAL_REPAIR)
    );

    // Fase 5 (La Cisterna)
    public static final RegistryKey<Item> ANORITA_BRACELET_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "anorita_bracelet")
    );
    public static final Item ANORITA_BRACELET = new AnoritaBraceletItem(
            new Item.Settings()
                    .registryKey(ANORITA_BRACELET_KEY)
                    .maxDamage(AnoritaBraceletItem.MAX_DAMAGE)
                    .rarity(Rarity.EPIC)
                    .fireproof()
                    .repairable(ModToolMaterials.ANORITA_REPAIR)
    );

    // Fase 6 (Zona Anti)
    public static final RegistryKey<Item> ASTRALITA_CROMICA_BRACELET_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "astralita_cromica_bracelet")
    );
    public static final Item ASTRALITA_CROMICA_BRACELET = new AstralitaCromicaBraceletItem(
            new Item.Settings()
                    .registryKey(ASTRALITA_CROMICA_BRACELET_KEY)
                    .maxDamage(AstralitaCromicaBraceletItem.MAX_DAMAGE)
                    .rarity(Rarity.EPIC)
                    .fireproof()
                    .repairable(ModToolMaterials.ASTRALITA_CROMICA_REPAIR)
    );

    public static final RegistryKey<Item> TERRY_BACKPACK_WHITE_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "terry_backpack_white"));
    public static final RegistryKey<Item> TERRY_BACKPACK_CYAN_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "terry_backpack_cyan"));
    public static final RegistryKey<Item> TERRY_BACKPACK_PURPLE_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "terry_backpack_purple"));
    public static final RegistryKey<Item> TERRY_BACKPACK_GOLD_KEY = RegistryKey.of(
            RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "terry_backpack_gold"));

    public static final Item TERRY_BACKPACK_WHITE = new TerryBackpackItem(
            TerryBackpackTier.WHITE,
            new Item.Settings()
                    .registryKey(TERRY_BACKPACK_WHITE_KEY)
                    .maxCount(1)
                    .rarity(TerryBackpackTier.WHITE.getRarity())
                    .component(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT)
    );
    public static final Item TERRY_BACKPACK_CYAN = new TerryBackpackItem(
            TerryBackpackTier.CYAN,
            new Item.Settings()
                    .registryKey(TERRY_BACKPACK_CYAN_KEY)
                    .maxCount(1)
                    .rarity(TerryBackpackTier.CYAN.getRarity())
                    .component(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT)
    );
    public static final Item TERRY_BACKPACK_PURPLE = new TerryBackpackItem(
            TerryBackpackTier.PURPLE,
            new Item.Settings()
                    .registryKey(TERRY_BACKPACK_PURPLE_KEY)
                    .maxCount(1)
                    .rarity(TerryBackpackTier.PURPLE.getRarity())
                    .component(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT)
    );
    public static final Item TERRY_BACKPACK_GOLD = new TerryBackpackItem(
            TerryBackpackTier.GOLD,
            new Item.Settings()
                    .registryKey(TERRY_BACKPACK_GOLD_KEY)
                    .maxCount(1)
                    .rarity(TerryBackpackTier.GOLD.getRarity())
                    .fireproof()
                    .component(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT)
    );

    // TÓTEMS PERSONALIZADOS Solo en Creativo
    public static final RegistryKey<Item> NAZITOTEM_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "nazitotem"));
    public static final RegistryKey<Item> ISRATOTEM_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "isratotem"));
    public static final RegistryKey<Item> CUACKTOTEM_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "cuacktotem"));
    public static final RegistryKey<Item> SIXTOTEM_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "sixtotem"));
    public static final RegistryKey<Item> TECLATOTEM_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "teclatotem"));
    public static final RegistryKey<Item> LONTOTEM_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "lontotem"));
    public static final RegistryKey<Item> CORAZON_DE_PIEDRA_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "corazon_de_piedra"));

    public static final Item CORAZON_DE_PIEDRA = new CorazonDePiedraItem(
            new Item.Settings()
                    .registryKey(CORAZON_DE_PIEDRA_KEY)
                    .maxCount(1)
                    .rarity(Rarity.UNCOMMON)
    );

    // Tier 1: Nazitotem
    public static final Item NAZITOTEM = new Item(
            new Item.Settings()
                    .registryKey(NAZITOTEM_KEY)
                    .maxCount(1)
                    .rarity(Rarity.UNCOMMON)
                    .component(
                            DataComponentTypes.DEATH_PROTECTION,
                            new DeathProtectionComponent(List.of(
                                    ClearAllEffectsConsumeEffect.INSTANCE,
                                    new ApplyEffectsConsumeEffect(List.of(
                                            new StatusEffectInstance(StatusEffects.REGENERATION, 20 * 20, 1),
                                            new StatusEffectInstance(StatusEffects.RESISTANCE, 12 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.STRENGTH, 25 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 20 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.SLOW_FALLING, 8 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.ABSORPTION, 15 * 20, 1)
                                    ))
                            ))
                    )
    );

    // Tier 2: Isratotem
    public static final Item ISRATOTEM = new Item(
            new Item.Settings()
                    .registryKey(ISRATOTEM_KEY)
                    .maxCount(1)
                    .rarity(Rarity.RARE)
                    .component(
                            DataComponentTypes.DEATH_PROTECTION,
                            new DeathProtectionComponent(List.of(
                                    ClearAllEffectsConsumeEffect.INSTANCE,
                                    new ApplyEffectsConsumeEffect(List.of(
                                            new StatusEffectInstance(StatusEffects.REGENERATION, 35 * 20, 1),
                                            new StatusEffectInstance(StatusEffects.RESISTANCE, 15 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 40 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.ABSORPTION, 25 * 20, 2),
                                            new StatusEffectInstance(StatusEffects.SLOW_FALLING, 10 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.LEVITATION, 3 * 20, 0)
                                    ))
                            ))
                    )
    );

    // Tier 3: Cuacktotem
    public static final Item CUACKTOTEM = new Item(
            new Item.Settings()
                    .registryKey(CUACKTOTEM_KEY)
                    .maxCount(1)
                    .rarity(Rarity.RARE)
                    .component(
                            DataComponentTypes.DEATH_PROTECTION,
                            new DeathProtectionComponent(List.of(
                                    ClearAllEffectsConsumeEffect.INSTANCE,
                                    new ApplyEffectsConsumeEffect(List.of(
                                            new StatusEffectInstance(StatusEffects.REGENERATION, 45 * 20, 1),
                                            new StatusEffectInstance(StatusEffects.RESISTANCE, 20 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.SPEED, 25 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 60 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.ABSORPTION, 30 * 20, 3),
                                            new StatusEffectInstance(StatusEffects.SLOW_FALLING, 12 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.DOLPHINS_GRACE, 25 * 20, 0)
                                    ))
                            ))
                    )
    );

    // Tier 5: Sixtotem
    public static final Item SIXTOTEM = new Item(
            new Item.Settings()
                    .registryKey(SIXTOTEM_KEY)
                    .maxCount(1)
                    .rarity(Rarity.EPIC)
                    .fireproof()
                    .component(
                            DataComponentTypes.DEATH_PROTECTION,
                            new DeathProtectionComponent(List.of(
                                    ClearAllEffectsConsumeEffect.INSTANCE,
                                    new ApplyEffectsConsumeEffect(List.of(
                                            new StatusEffectInstance(StatusEffects.REGENERATION, 70 * 20, 1),
                                            new StatusEffectInstance(StatusEffects.RESISTANCE, 25 * 20, 1),
                                            new StatusEffectInstance(StatusEffects.STRENGTH, 30 * 20, 1),
                                            new StatusEffectInstance(StatusEffects.SPEED, 30 * 20, 1),
                                            new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 120 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.ABSORPTION, 50 * 20, 5),
                                            new StatusEffectInstance(StatusEffects.WATER_BREATHING, 90 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.DOLPHINS_GRACE, 40 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.NIGHT_VISION, 90 * 20, 0)
                                    ))
                            ))
                    )
    );

    // Tier 4: Teclatotem
    public static final Item TECLATOTEM = new TeclatotemItem(
            new Item.Settings()
                    .registryKey(TECLATOTEM_KEY)
                    .maxCount(1)
                    .rarity(Rarity.EPIC)
                    .fireproof()
                    .component(
                            DataComponentTypes.DEATH_PROTECTION,
                            new DeathProtectionComponent(List.of(
                                    ClearAllEffectsConsumeEffect.INSTANCE,
                                    new ApplyEffectsConsumeEffect(List.of(
                                            new StatusEffectInstance(StatusEffects.REGENERATION, 55 * 20, 1),
                                            new StatusEffectInstance(StatusEffects.RESISTANCE, 18 * 20, 1),
                                            new StatusEffectInstance(StatusEffects.STRENGTH, 30 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.SPEED, 30 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 90 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.ABSORPTION, 40 * 20, 4),
                                            new StatusEffectInstance(StatusEffects.NIGHT_VISION, 60 * 20, 0)
                                    ))
                            ))
                    )
    );

    // Tier 6: LONTOTEM (el mas fuerte)
    public static final Item LONTOTEM = new LonTotemItem(
            new Item.Settings()
                    .registryKey(LONTOTEM_KEY)
                    .maxCount(1)
                    .rarity(Rarity.EPIC)
                    .fireproof()
                    .component(
                            DataComponentTypes.DEATH_PROTECTION,
                            new DeathProtectionComponent(List.of(
                                    ClearAllEffectsConsumeEffect.INSTANCE,
                                    new ApplyEffectsConsumeEffect(List.of(
                                            new StatusEffectInstance(StatusEffects.REGENERATION, 120 * 20, 2),
                                            new StatusEffectInstance(StatusEffects.RESISTANCE, 30 * 20, 2),
                                            new StatusEffectInstance(StatusEffects.STRENGTH, 60 * 20, 2),
                                            new StatusEffectInstance(StatusEffects.SPEED, 60 * 20, 1),
                                            new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 240 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.ABSORPTION, 75 * 20, 7),
                                            new StatusEffectInstance(StatusEffects.SLOW_FALLING, 15 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.WATER_BREATHING, 120 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.NIGHT_VISION, 120 * 20, 0)
                                    ))
                            ))
                    )
    );

    public static final RegistryKey<Item> ARREST_WARRANT_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "arrest_warrant")
    );
    public static final Item ARREST_WARRANT = new Item(
            new Item.Settings()
                    .registryKey(ARREST_WARRANT_KEY)
                    .maxCount(1)
                    .rarity(Rarity.RARE)
    );

    public static final RegistryKey<Item> GUN_PERMIT_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "gun_permit")
    );
    public static final Item GUN_PERMIT = new Item(
            new Item.Settings()
                    .registryKey(GUN_PERMIT_KEY)
                    .maxCount(1)
                    .rarity(Rarity.RARE)
    );

    // Configuración de botín
    public static final RegistryKey<Item> JOSE_TORRES_ACCORDION_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "jose_torres_accordion")
    );
    public static final Item JOSE_TORRES_ACCORDION = new Item(
            new Item.Settings()
                    .registryKey(JOSE_TORRES_ACCORDION_KEY)
                    .maxCount(1)
                    .rarity(Rarity.EPIC)
    );

    public static final RegistryKey<Item> TONY_COIN_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "tony_coin")
    );
    public static final Item TONY_COIN = new Item(
            new Item.Settings()
                    .registryKey(TONY_COIN_KEY)
                    .maxCount(64)
                    .rarity(Rarity.UNCOMMON)
                    .component(DataComponentTypes.TOOLTIP_STYLE, pruebano1.modid.item.Top1SpecialItemHelper.TONY_COIN_TOOLTIP_STYLE_ID)
    ) {
        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            super.appendTooltip(stack, context, tooltip, type);
            tooltip.add(Text.translatable("tooltip.prueba_no1.tony_coin.badge").formatted(Formatting.GOLD));
            tooltip.add(Text.translatable("tooltip.prueba_no1.tony_coin.lore").formatted(Formatting.GRAY));
        }
    };

    // HUEVO GENERADOR DE PI DIDI (Para invocarlo desde Creativo)
    public static final RegistryKey<Item> PI_DIDI_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "pi_didi_spawn_egg")
    );
    public static final Item PI_DIDI_SPAWN_EGG = new SpawnEggItem(
            ModEntities.PI_DIDI,
            new Item.Settings().registryKey(PI_DIDI_SPAWN_EGG_KEY)
    );

    // HUEVO GENERADOR DE YOSTIN BIBER (Secuaz de la Dungeon Isla Epstein)
    public static final RegistryKey<Item> YOSTIN_BIBER_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "yostin_biber_spawn_egg")
    );
    public static final Item YOSTIN_BIBER_SPAWN_EGG = new SpawnEggItem(
            ModEntities.YOSTIN_BIBER,
            new Item.Settings().registryKey(YOSTIN_BIBER_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> VITOR_JUGO_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "vitor_jugo_spawn_egg")
    );
    public static final Item VITOR_JUGO_SPAWN_EGG = new SpawnEggItem(
            ModEntities.VITOR_JUGO,
            new Item.Settings().registryKey(VITOR_JUGO_SPAWN_EGG_KEY)
    );

    // Configuración de botín
    public static final RegistryKey<Item> MARIJUANA_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "marijuana")
    );
    public static final Item MARIJUANA = new net.minecraft.item.BlockItem(
            ModBlocks.MARIJUANA_CROP,
            new Item.Settings().registryKey(MARIJUANA_KEY).useItemPrefixedTranslationKey()
    );

    public static final RegistryKey<Item> FER_OVILLA_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "fer_ovilla_spawn_egg")
    );
    public static final Item FER_OVILLA_SPAWN_EGG = new SpawnEggItem(
            ModEntities.FER_OVILLA,
            new Item.Settings().registryKey(FER_OVILLA_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> BANANA_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "banana")
    );
    public static final Item BANANA = new Item(
            new Item.Settings()
                    .registryKey(BANANA_KEY)
                    .food(new FoodComponent.Builder().nutrition(3).saturationModifier(0.4F).build())
    );

    // HUEVO GENERADOR DE VALENTINA PRIETA (Secuaz de la Dungeon Isla Epstein)
    public static final RegistryKey<Item> VALENTINA_PRIETA_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "valentina_prieta_spawn_egg")
    );
    public static final Item VALENTINA_PRIETA_SPAWN_EGG = new SpawnEggItem(
            ModEntities.VALENTINA_PRIETA,
            new Item.Settings().registryKey(VALENTINA_PRIETA_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> JEFRI_PENSTEIN_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "jefri_penstein_spawn_egg")
    );
    public static final Item JEFRI_PENSTEIN_SPAWN_EGG = new SpawnEggItem(
            ModEntities.JEFRI_PENSTEIN,
            new Item.Settings().registryKey(JEFRI_PENSTEIN_SPAWN_EGG_KEY)
    );

    // Fase 2
    public static final RegistryKey<Item> JOSE_TORRES_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "jose_torres_spawn_egg")
    );
    public static final Item JOSE_TORRES_SPAWN_EGG = new SpawnEggItem(
            ModEntities.JOSE_TORRES,
            new Item.Settings().registryKey(JOSE_TORRES_SPAWN_EGG_KEY)
    );

    // Fase 1
    public static final RegistryKey<Item> TONY_FASE1_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "tony_fase1_spawn_egg")
    );
    public static final Item TONY_FASE1_SPAWN_EGG = new SpawnEggItem(
            ModEntities.TONY_FASE1,
            new Item.Settings().registryKey(TONY_FASE1_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> TONY_FASE2_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "tony_fase2_spawn_egg")
    );
    public static final Item TONY_FASE2_SPAWN_EGG = new SpawnEggItem(
            ModEntities.TONY_FASE2,
            new Item.Settings().registryKey(TONY_FASE2_SPAWN_EGG_KEY)
    );

    // Fase 3
    public static final RegistryKey<Item> TONY_FASE3_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "tony_fase3_spawn_egg")
    );
    public static final Item TONY_FASE3_SPAWN_EGG = new SpawnEggItem(
            ModEntities.TONY_FASE3,
            new Item.Settings().registryKey(TONY_FASE3_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> CHARLIE_KIRK_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "charlie_kirk_spawn_egg")
    );
    public static final Item CHARLIE_KIRK_SPAWN_EGG = new SpawnEggItem(
            ModEntities.CHARLIE_KIRK,
            new Item.Settings().registryKey(CHARLIE_KIRK_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> GUARD_BULLET_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "guard_bullet")
    );
    public static final Item GUARD_BULLET = new Item(
            new Item.Settings().registryKey(GUARD_BULLET_KEY)
    );

    public static final RegistryKey<Item> GUARD_ROCKET_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "guard_rocket")
    );
    public static final Item GUARD_ROCKET = new Item(
            new Item.Settings().registryKey(GUARD_ROCKET_KEY)
    );

    public static final RegistryKey<Item> WHITE_HOUSE_GUARD_PISTOL_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "white_house_guard_pistol_spawn_egg")
    );
    public static final Item WHITE_HOUSE_GUARD_PISTOL_SPAWN_EGG = new SpawnEggItem(
            ModEntities.WHITE_HOUSE_GUARD_PISTOL,
            new Item.Settings().registryKey(WHITE_HOUSE_GUARD_PISTOL_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> WHITE_HOUSE_GUARD_RIFLE_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "white_house_guard_rifle_spawn_egg")
    );
    public static final Item WHITE_HOUSE_GUARD_RIFLE_SPAWN_EGG = new SpawnEggItem(
            ModEntities.WHITE_HOUSE_GUARD_RIFLE,
            new Item.Settings().registryKey(WHITE_HOUSE_GUARD_RIFLE_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> WHITE_HOUSE_GUARD_BAZOOKA_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "white_house_guard_bazooka_spawn_egg")
    );
    public static final Item WHITE_HOUSE_GUARD_BAZOOKA_SPAWN_EGG = new SpawnEggItem(
            ModEntities.WHITE_HOUSE_GUARD_BAZOOKA,
            new Item.Settings().registryKey(WHITE_HOUSE_GUARD_BAZOOKA_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> TOALLA_KOTEX_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "toalla_kotex")
    );
    public static final Item TOALLA_KOTEX = new ToallaKotexItem(
            new Item.Settings().registryKey(TOALLA_KOTEX_KEY)
    );

    public static final RegistryKey<Item> PIBBLE_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "pibble_spawn_egg")
    );
    public static final Item PIBBLE_SPAWN_EGG = new SpawnEggItem(
            ModEntities.PIBBLE,
            new Item.Settings().registryKey(PIBBLE_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> VALII_UWU_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "valii_uwu_spawn_egg")
    );
    public static final Item VALII_UWU_SPAWN_EGG = new SpawnEggItem(
            ModEntities.VALII_UWU,
            new Item.Settings().registryKey(VALII_UWU_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> ROQUE_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "roque_spawn_egg")
    );
    public static final Item ROQUE_SPAWN_EGG = new SpawnEggItem(
            ModEntities.ROQUE,
            new Item.Settings().registryKey(ROQUE_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> ZIOX_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "ziox_spawn_egg")
    );
    public static final Item ZIOX_SPAWN_EGG = new SpawnEggItem(
            ModEntities.ZIOX,
            new Item.Settings().registryKey(ZIOX_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> CHURRUMAIS_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "churrumais_spawn_egg")
    );
    public static final Item CHURRUMAIS_SPAWN_EGG = new SpawnEggItem(
            ModEntities.CHURRUMAIS,
            new Item.Settings().registryKey(CHURRUMAIS_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> CHARLIE_KIRK_ALLY_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "charlie_kirk_ally_spawn_egg")
    );
    public static final Item CHARLIE_KIRK_ALLY_SPAWN_EGG = new SpawnEggItem(
            ModEntities.CHARLIE_KIRK_ALLY,
            new Item.Settings().registryKey(CHARLIE_KIRK_ALLY_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> AMLO_ALLY_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "amlo_ally_spawn_egg")
    );
    public static final Item AMLO_ALLY_SPAWN_EGG = new SpawnEggItem(
            ModEntities.AMLO_ALLY,
            new Item.Settings().registryKey(AMLO_ALLY_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> DONALD_TRUMP_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "donald_trump_spawn_egg")
    );
    public static final Item DONALD_TRUMP_SPAWN_EGG = new SpawnEggItem(
            ModEntities.DONALD_TRUMP,
            new Item.Settings().registryKey(DONALD_TRUMP_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> HIPLER_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "hipler_spawn_egg")
    );
    public static final Item HIPLER_SPAWN_EGG = new SpawnEggItem(
            ModEntities.HIPLER,
            new Item.Settings().registryKey(HIPLER_SPAWN_EGG_KEY)
    );

    // Configuración de botín
    public static final RegistryKey<Item> DISCO_DE_PLATINO_KEY = itemKey("disco_de_platino");
    public static final Item DISCO_DE_PLATINO = new Item(
            new Item.Settings()
                    .registryKey(DISCO_DE_PLATINO_KEY)
                    .maxCount(1)
                    .rarity(Rarity.EPIC)
                    .fireproof()
    );

    public static final RegistryKey<Item> LUPA_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "lupa")
    );
    public static final Item LUPA = new LupaItem(
            new Item.Settings().registryKey(LUPA_KEY).maxCount(1).rarity(Rarity.UNCOMMON)
    );

    public static final RegistryKey<Item> ICE_BALL_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "ice_ball")
    );
    public static final Item ICE_BALL = new IceBallItem(
            new Item.Settings()
                    .registryKey(ICE_BALL_KEY)
                    .maxCount(16)
                    .rarity(Rarity.UNCOMMON)
    );

    public static final RegistryKey<Item> SHOT_DE_YAKULT_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "shot_de_yakult")
    );
    public static final Item SHOT_DE_YAKULT = new ShotDeYakultItem(
            new Item.Settings().registryKey(SHOT_DE_YAKULT_KEY).maxCount(16).rarity(Rarity.UNCOMMON)
    );

    public static final RegistryKey<Item> ANEXADOR_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "anexador")
    );
    public static final Item ANEXADOR = new AnexadorItem(
            new Item.Settings().registryKey(ANEXADOR_KEY).maxCount(8).rarity(Rarity.RARE)
    );

    public static final RegistryKey<Item> TOKEN_FORNAIT_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "token_fornait")
    );
    public static final Item TOKEN_FORNAIT = new TokenFornaitItem(
            new Item.Settings().registryKey(TOKEN_FORNAIT_KEY).maxCount(16).rarity(Rarity.UNCOMMON)
    );

    public static final RegistryKey<Item> MEGAFONO_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "megafono")
    );
    public static final Item MEGAFONO = new MegafonoItem(
            new Item.Settings().registryKey(MEGAFONO_KEY).maxCount(1).maxDamage(3).rarity(Rarity.UNCOMMON)
    );

    public static final RegistryKey<Item> ABYSS_SCROLL_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "abyss_scroll")
    );
    public static final Item ABYSS_SCROLL = new Item(
            new Item.Settings().registryKey(ABYSS_SCROLL_KEY).maxCount(16).rarity(Rarity.RARE).fireproof()
    );

    public static final RegistryKey<Item> SOCCER_BALL_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "soccer_ball")
    );
    public static final Item SOCCER_BALL = new BlockItem(
            ModBlocks.SOCCER_BALL_BLOCK,
            new Item.Settings().registryKey(SOCCER_BALL_KEY).maxCount(16).rarity(Rarity.UNCOMMON)
    ) {
        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            super.appendTooltip(stack, context, tooltip, type);
            tooltip.add(Text.translatable("tooltip.prueba_no1.soccer_ball.desc").formatted(Formatting.GRAY));
        }
    };

    public static final RegistryKey<Item> MOLOTOV_COCKTAIL_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "molotov_cocktail")
    );
    public static final Item MOLOTOV_COCKTAIL = new CisternaProjectileAmmoItem(
            CisternaProjectileAmmoItem.Kind.MOLOTOV,
            new Item.Settings().registryKey(MOLOTOV_COCKTAIL_KEY).maxCount(32).rarity(Rarity.UNCOMMON)
    );

    public static final RegistryKey<Item> ABYSSAL_WATER_BOLT_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "abyssal_water_bolt")
    );
    public static final Item ABYSSAL_WATER_BOLT = new CisternaProjectileAmmoItem(
            CisternaProjectileAmmoItem.Kind.ABYSSAL_BOLT,
            new Item.Settings().registryKey(ABYSSAL_WATER_BOLT_KEY).maxCount(32).rarity(Rarity.RARE)
    );

    public static final RegistryKey<Item> DAMA_DEL_ABISMO_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "dama_del_abismo_spawn_egg")
    );
    public static final Item DAMA_DEL_ABISMO_SPAWN_EGG = new SpawnEggItem(
            ModEntities.DAMA_DEL_ABISMO,
            new Item.Settings().registryKey(DAMA_DEL_ABISMO_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> NINA_FUBOLITA_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "nina_fubolita_spawn_egg")
    );
    public static final Item NINA_FUBOLITA_SPAWN_EGG = new SpawnEggItem(
            ModEntities.NINA_FUBOLITA,
            new Item.Settings().registryKey(NINA_FUBOLITA_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> NINA_FUTBOLISTA_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "nina_futbolista_spawn_egg")
    );
    public static final Item NINA_FUTBOLISTA_SPAWN_EGG = new SpawnEggItem(
            ModEntities.NINA_FUTBOLISTA,
            new Item.Settings().registryKey(NINA_FUTBOLISTA_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> CISTERNA_HOODED_MOLOTOV_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "cisterna_hooded_molotov_spawn_egg")
    );
    public static final Item CISTERNA_HOODED_MOLOTOV_SPAWN_EGG = new SpawnEggItem(
            ModEntities.CISTERNA_HOODED_MOLOTOV,
            new Item.Settings().registryKey(CISTERNA_HOODED_MOLOTOV_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> CISTERNA_HOODED_SIGN_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "cisterna_hooded_sign_spawn_egg")
    );
    public static final Item CISTERNA_HOODED_SIGN_SPAWN_EGG = new SpawnEggItem(
            ModEntities.CISTERNA_HOODED_SIGN,
            new Item.Settings().registryKey(CISTERNA_HOODED_SIGN_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> CISTERNA_HOODED_GAS_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "cisterna_hooded_gas_spawn_egg")
    );
    public static final Item CISTERNA_HOODED_GAS_SPAWN_EGG = new SpawnEggItem(
            ModEntities.CISTERNA_HOODED_GAS,
            new Item.Settings().registryKey(CISTERNA_HOODED_GAS_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> CISTERNA_HOODED_BLOATED_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "cisterna_hooded_bloated_spawn_egg")
    );
    public static final Item CISTERNA_HOODED_BLOATED_SPAWN_EGG = new SpawnEggItem(
            ModEntities.CISTERNA_HOODED_BLOATED,
            new Item.Settings().registryKey(CISTERNA_HOODED_BLOATED_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> FEMINISTA_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "feminista_spawn_egg")
    );
    public static final Item FEMINISTA_SPAWN_EGG = new SpawnEggItem(
            ModEntities.FEMINISTA,
            new Item.Settings().registryKey(FEMINISTA_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> BETITO_VOMIT_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "betito_vomit")
    );
    public static final Item BETITO_VOMIT = new CisternaProjectileAmmoItem(
            CisternaProjectileAmmoItem.Kind.BETITO_VOMIT,
            new Item.Settings().registryKey(BETITO_VOMIT_KEY).maxCount(32).rarity(Rarity.UNCOMMON)
    );

    public static final RegistryKey<Item> BETITO_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "betito_spawn_egg")
    );
    public static final Item BETITO_SPAWN_EGG = new SpawnEggItem(
            ModEntities.BETITO,
            new Item.Settings().registryKey(BETITO_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> MANGO_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "mango")
    );
    public static final Item MANGO = new Item(
            new Item.Settings()
                    .registryKey(MANGO_KEY)
                    .food(new FoodComponent.Builder().nutrition(4).saturationModifier(0.45F).build())
    );

    public static final RegistryKey<Item> GRUPO_FIRME_HAT_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "grupo_firme_hat")
    );
    public static final Item GRUPO_FIRME_HAT = new CosmeticWearableItem(
            new Item.Settings()
                    .registryKey(GRUPO_FIRME_HAT_KEY)
                    .maxCount(1)
                    .rarity(Rarity.RARE)
                    .component(
                            DataComponentTypes.EQUIPPABLE,
                            EquippableComponent.builder(EquipmentSlot.HEAD)
                                    .equipSound(SoundEvents.ITEM_ARMOR_EQUIP_LEATHER)
                                    .model(ModArmorMaterials.GRUPO_FIRME_HAT_ASSET_KEY)
                                    .damageOnHurt(false)
                                    .build()
                    )
    );

    public static final RegistryKey<Item> PODCAST_HEADPHONES_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "podcast_headphones")
    );
    public static final Item PODCAST_HEADPHONES = new CosmeticWearableItem(
            new Item.Settings()
                    .registryKey(PODCAST_HEADPHONES_KEY)
                    .maxCount(1)
                    .rarity(Rarity.RARE)
                    .component(
                            DataComponentTypes.EQUIPPABLE,
                            EquippableComponent.builder(EquipmentSlot.HEAD)
                                    .equipSound(SoundEvents.ITEM_ARMOR_EQUIP_GENERIC)
                                    .model(ModArmorMaterials.PODCAST_HEADPHONES_ASSET_KEY)
                                    .damageOnHurt(false)
                                    .build()
                    )
    );

    public static final RegistryKey<Item> MEXICO_GREEN_SHIRT_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "mexico_green_shirt")
    );
    public static final Item MEXICO_GREEN_SHIRT = new CosmeticWearableItem(
            new Item.Settings()
                    .registryKey(MEXICO_GREEN_SHIRT_KEY)
                    .maxCount(1)
                    .rarity(Rarity.RARE)
                    .component(
                            DataComponentTypes.EQUIPPABLE,
                            EquippableComponent.builder(EquipmentSlot.CHEST)
                                    .equipSound(SoundEvents.ITEM_ARMOR_EQUIP_LEATHER)
                                    .model(ModArmorMaterials.MEXICO_GREEN_SHIRT_ASSET_KEY)
                                    .damageOnHurt(false)
                                    .build()
                    )
    );

    public static final RegistryKey<Item> MEXICO_WHITE_SHIRT_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "mexico_white_shirt")
    );
    public static final Item MEXICO_WHITE_SHIRT = new CosmeticWearableItem(
            new Item.Settings()
                    .registryKey(MEXICO_WHITE_SHIRT_KEY)
                    .maxCount(1)
                    .rarity(Rarity.RARE)
                    .component(
                            DataComponentTypes.EQUIPPABLE,
                            EquippableComponent.builder(EquipmentSlot.CHEST)
                                    .equipSound(SoundEvents.ITEM_ARMOR_EQUIP_LEATHER)
                                    .model(ModArmorMaterials.MEXICO_WHITE_SHIRT_ASSET_KEY)
                                    .damageOnHurt(false)
                                    .build()
                    )
    );

    public static final RegistryKey<Item> GUSGRI_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "gusgri_spawn_egg")
    );
    public static final Item GUSGRI_SPAWN_EGG = new SpawnEggItem(
            ModEntities.GUSGRI,
            new Item.Settings().registryKey(GUSGRI_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> TIA_KARI_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "tia_kari_spawn_egg")
    );
    public static final Item TIA_KARI_SPAWN_EGG = new SpawnEggItem(
            ModEntities.TIA_KARI,
            new Item.Settings().registryKey(TIA_KARI_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> CARLITA_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "carlita_spawn_egg")
    );
    public static final Item CARLITA_SPAWN_EGG = new SpawnEggItem(
            ModEntities.CARLITA,
            new Item.Settings().registryKey(CARLITA_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> GRUPO_FIRME_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "grupo_firme_spawn_egg")
    );
    public static final Item GRUPO_FIRME_SPAWN_EGG = new SpawnEggItem(
            ModEntities.GRUPO_FIRME,
            new Item.Settings().registryKey(GRUPO_FIRME_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> CABECITA_DE_ALGODON_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "cabecita_de_algodon")
    );
    public static final Item CABECITA_DE_ALGODON = new Item(
            new Item.Settings()
                    .registryKey(CABECITA_DE_ALGODON_KEY)
                    .maxCount(1)
                    .rarity(Rarity.EPIC)
                    .fireproof()
    );

    public static final RegistryKey<Item> INE_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "ine")
    );
    public static final Item INE = new Item(
            new Item.Settings()
                    .registryKey(INE_KEY)
                    .maxCount(1)
                    .rarity(Rarity.EPIC)
                    .fireproof()
    );

    public static final RegistryKey<Item> BIENESTAR_CARD_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "bienestar_card")
    );
    public static final Item BIENESTAR_CARD = new BienestarCardItem(
            new Item.Settings()
                    .registryKey(BIENESTAR_CARD_KEY)
                    .maxCount(64)
                    .rarity(Rarity.RARE)
    );

    public static final RegistryKey<Item> CHOCOLATE_DEL_BIENESTAR_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "chocolate_del_bienestar")
    );
    public static final Item CHOCOLATE_DEL_BIENESTAR = new Item(
            new Item.Settings()
                    .registryKey(CHOCOLATE_DEL_BIENESTAR_KEY)
                    .rarity(Rarity.UNCOMMON)
                    .food(
                            new FoodComponent.Builder()
                                    .nutrition(8)
                                    .saturationModifier(0.85F)
                                    .alwaysEdible()
                                    .build(),
                            ConsumableComponents.food()
                                    .consumeEffect(new ApplyEffectsConsumeEffect(List.of(
                                            new StatusEffectInstance(StatusEffects.SPEED, 10 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.REGENERATION, 5 * 20, 0)
                                    )))
                                    .build()
                    )
    );

    public static final RegistryKey<Item> AMLO_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "amlo_spawn_egg")
    );
    public static final Item AMLO_SPAWN_EGG = new SpawnEggItem(
            ModEntities.AMLO,
            new Item.Settings().registryKey(AMLO_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> CLAUDIA_SHEINBAUM_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "claudia_sheinbaum_spawn_egg")
    );
    public static final Item CLAUDIA_SHEINBAUM_SPAWN_EGG = new SpawnEggItem(
            ModEntities.CLAUDIA_SHEINBAUM,
            new Item.Settings().registryKey(CLAUDIA_SHEINBAUM_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> PALACIO_ABANDERADO_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "palacio_abanderado_spawn_egg")
    );
    public static final Item PALACIO_ABANDERADO_SPAWN_EGG = new SpawnEggItem(
            ModEntities.PALACIO_ABANDERADO,
            new Item.Settings().registryKey(PALACIO_ABANDERADO_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> PALACIO_SERVIDOR_NACION_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "palacio_servidor_nacion_spawn_egg")
    );
    public static final Item PALACIO_SERVIDOR_NACION_SPAWN_EGG = new SpawnEggItem(
            ModEntities.PALACIO_SERVIDOR_NACION,
            new Item.Settings().registryKey(PALACIO_SERVIDOR_NACION_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> PALACIO_VOCERO_MANANERA_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "palacio_vocero_mananera_spawn_egg")
    );
    public static final Item PALACIO_VOCERO_MANANERA_SPAWN_EGG = new SpawnEggItem(
            ModEntities.PALACIO_VOCERO_MANANERA,
            new Item.Settings().registryKey(PALACIO_VOCERO_MANANERA_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> PALACIO_GRANADERO_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "palacio_granadero_spawn_egg")
    );
    public static final Item PALACIO_GRANADERO_SPAWN_EGG = new SpawnEggItem(
            ModEntities.PALACIO_GRANADERO,
            new Item.Settings().registryKey(PALACIO_GRANADERO_SPAWN_EGG_KEY)
    );

    private static RegistryKey<Item> itemKey(String name) {
        return RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, name));
    }

    private static Item createUpgradeTemplate(RegistryKey<Item> key, String prefix) {
        return new SmithingTemplateItem(
                Text.translatable("item.prueba_no1.smithing_template." + prefix + ".applies_to").formatted(Formatting.BLUE),
                Text.translatable("item.prueba_no1.smithing_template." + prefix + ".ingredients").formatted(Formatting.BLUE),
                Text.translatable("item.prueba_no1.smithing_template." + prefix + ".base_slot_description"),
                Text.translatable("item.prueba_no1.smithing_template." + prefix + ".additions_slot_description"),
                List.of(
                        Identifier.ofVanilla("container/slot/helmet"),
                        Identifier.ofVanilla("container/slot/sword"),
                        Identifier.ofVanilla("container/slot/chestplate"),
                        Identifier.ofVanilla("container/slot/pickaxe"),
                        Identifier.ofVanilla("container/slot/leggings"),
                        Identifier.ofVanilla("container/slot/axe"),
                        Identifier.ofVanilla("container/slot/boots"),
                        Identifier.ofVanilla("container/slot/hoe"),
                        Identifier.ofVanilla("container/slot/shovel")
                ),
                List.of(Identifier.ofVanilla("container/slot/ingot")),
                new Item.Settings()
                        .registryKey(key)
                        .rarity(Rarity.EPIC)
                        .fireproof()
        );
    }

    public static final RegistryKey<Item> DOLAR_ESTADOUNIDENSE_KEY = itemKey("dolar_estadounidense");
    public static final Item DOLAR_ESTADOUNIDENSE = new Item(
            new Item.Settings().registryKey(DOLAR_ESTADOUNIDENSE_KEY).maxCount(64).rarity(Rarity.UNCOMMON)
    );

    public static final RegistryKey<Item> BOLIVAR_VENEZOLANO_KEY = itemKey("bolivar_venezolano");
    public static final Item BOLIVAR_VENEZOLANO = new Item(
            new Item.Settings().registryKey(BOLIVAR_VENEZOLANO_KEY).maxCount(64).rarity(Rarity.UNCOMMON)
    );

    public static final RegistryKey<Item> SALARIADO_MINIMO_KEY = itemKey("salariado_minimo");
    public static final Item SALARIADO_MINIMO = new Item(
            new Item.Settings().registryKey(SALARIADO_MINIMO_KEY).maxCount(64).rarity(Rarity.RARE)
    );

    public static final RegistryKey<Item> JADE_VOLCANICO_KEY = itemKey("jade_volcanico");
    public static final Item JADE_VOLCANICO = new Item(
            new Item.Settings().registryKey(JADE_VOLCANICO_KEY).rarity(Rarity.UNCOMMON).fireproof()
    );

    public static final RegistryKey<Item> SALARIO_IMPERIAL_INGOT_KEY = itemKey("salario_imperial_ingot");
    public static final Item SALARIO_IMPERIAL_INGOT = new Item(
            new Item.Settings().registryKey(SALARIO_IMPERIAL_INGOT_KEY).rarity(Rarity.RARE).fireproof()
    );

    public static final RegistryKey<Item> SALARIO_IMPERIAL_UPGRADE_SMITHING_TEMPLATE_KEY = itemKey("salario_imperial_upgrade_smithing_template");
    public static final Item SALARIO_IMPERIAL_UPGRADE_SMITHING_TEMPLATE = createUpgradeTemplate(
            SALARIO_IMPERIAL_UPGRADE_SMITHING_TEMPLATE_KEY, "salario_imperial_upgrade"
    );

    public static final RegistryKey<Item> SALARIO_IMPERIAL_SWORD_KEY = itemKey("salario_imperial_sword");
    public static final RegistryKey<Item> SALARIO_IMPERIAL_PICKAXE_KEY = itemKey("salario_imperial_pickaxe");
    public static final RegistryKey<Item> SALARIO_IMPERIAL_AXE_KEY = itemKey("salario_imperial_axe");
    public static final RegistryKey<Item> SALARIO_IMPERIAL_SHOVEL_KEY = itemKey("salario_imperial_shovel");
    public static final RegistryKey<Item> SALARIO_IMPERIAL_HOE_KEY = itemKey("salario_imperial_hoe");
    public static final Item SALARIO_IMPERIAL_SWORD = new SwordItem(
            ModToolMaterials.SALARIO_IMPERIAL, 3, -2.4F,
            new Item.Settings().registryKey(SALARIO_IMPERIAL_SWORD_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item SALARIO_IMPERIAL_PICKAXE = new PickaxeItem(
            ModToolMaterials.SALARIO_IMPERIAL, 1, -2.8F,
            new Item.Settings().registryKey(SALARIO_IMPERIAL_PICKAXE_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item SALARIO_IMPERIAL_AXE = new AxeItem(
            ModToolMaterials.SALARIO_IMPERIAL, 5.0F, -3.0F,
            new Item.Settings().registryKey(SALARIO_IMPERIAL_AXE_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item SALARIO_IMPERIAL_SHOVEL = new ShovelItem(
            ModToolMaterials.SALARIO_IMPERIAL, 1.5F, -3.0F,
            new Item.Settings().registryKey(SALARIO_IMPERIAL_SHOVEL_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item SALARIO_IMPERIAL_HOE = new HoeItem(
            ModToolMaterials.SALARIO_IMPERIAL, -5.5F, 0.0F,
            new Item.Settings().registryKey(SALARIO_IMPERIAL_HOE_KEY).rarity(Rarity.RARE).fireproof()
    );

    public static final RegistryKey<Item> SALARIO_IMPERIAL_HELMET_KEY = itemKey("salario_imperial_helmet");
    public static final RegistryKey<Item> SALARIO_IMPERIAL_CHESTPLATE_KEY = itemKey("salario_imperial_chestplate");
    public static final RegistryKey<Item> SALARIO_IMPERIAL_LEGGINGS_KEY = itemKey("salario_imperial_leggings");
    public static final RegistryKey<Item> SALARIO_IMPERIAL_BOOTS_KEY = itemKey("salario_imperial_boots");
    public static final Item SALARIO_IMPERIAL_HELMET = new SalarioImperialArmorItem(
            ModArmorMaterials.SALARIO_IMPERIAL, EquipmentType.HELMET,
            new Item.Settings().registryKey(SALARIO_IMPERIAL_HELMET_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item SALARIO_IMPERIAL_CHESTPLATE = new SalarioImperialArmorItem(
            ModArmorMaterials.SALARIO_IMPERIAL, EquipmentType.CHESTPLATE,
            new Item.Settings().registryKey(SALARIO_IMPERIAL_CHESTPLATE_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item SALARIO_IMPERIAL_LEGGINGS = new SalarioImperialArmorItem(
            ModArmorMaterials.SALARIO_IMPERIAL, EquipmentType.LEGGINGS,
            new Item.Settings().registryKey(SALARIO_IMPERIAL_LEGGINGS_KEY).rarity(Rarity.RARE).fireproof()
    );
    public static final Item SALARIO_IMPERIAL_BOOTS = new SalarioImperialArmorItem(
            ModArmorMaterials.SALARIO_IMPERIAL, EquipmentType.BOOTS,
            new Item.Settings().registryKey(SALARIO_IMPERIAL_BOOTS_KEY).rarity(Rarity.RARE).fireproof()
    );

    public static final RegistryKey<Item> RAW_ANORITA_KEY = itemKey("raw_anorita");
    public static final Item RAW_ANORITA = new Item(
            new Item.Settings().registryKey(RAW_ANORITA_KEY).rarity(Rarity.RARE).fireproof()
    );

    public static final RegistryKey<Item> ANORITA_INGOT_KEY = itemKey("anorita_ingot");
    public static final Item ANORITA_INGOT = new Item(
            new Item.Settings().registryKey(ANORITA_INGOT_KEY).rarity(Rarity.EPIC).fireproof()
    );

    public static final RegistryKey<Item> ANORITA_UPGRADE_SMITHING_TEMPLATE_KEY = itemKey("anorita_upgrade_smithing_template");
    public static final Item ANORITA_UPGRADE_SMITHING_TEMPLATE = createUpgradeTemplate(
            ANORITA_UPGRADE_SMITHING_TEMPLATE_KEY, "anorita_upgrade"
    );

    public static final RegistryKey<Item> RESIDUO_BETITO_KEY = itemKey("residuo_betito");
    public static final Item RESIDUO_BETITO = new Item(
            new Item.Settings().registryKey(RESIDUO_BETITO_KEY).rarity(Rarity.RARE).fireproof()
    );

    public static final RegistryKey<Item> ESENCIA_BUSCADORA_KEY = itemKey("esencia_buscadora");
    public static final Item ESENCIA_BUSCADORA = new Item(
            new Item.Settings().registryKey(ESENCIA_BUSCADORA_KEY).rarity(Rarity.RARE).fireproof()
    );

    public static final RegistryKey<Item> NUCLEO_HIDROSTATICO_KEY = itemKey("nucleo_hidrostatico");
    public static final Item NUCLEO_HIDROSTATICO = new Item(
            new Item.Settings().registryKey(NUCLEO_HIDROSTATICO_KEY).rarity(Rarity.EPIC).fireproof()
    );

    public static final RegistryKey<Item> ANORITA_SWORD_KEY = itemKey("anorita_sword");
    public static final RegistryKey<Item> ANORITA_TRIDENT_KEY = itemKey("anorita_trident");
    public static final RegistryKey<Item> ANORITA_PICKAXE_KEY = itemKey("anorita_pickaxe");
    public static final RegistryKey<Item> ANORITA_AXE_KEY = itemKey("anorita_axe");
    public static final RegistryKey<Item> ANORITA_SHOVEL_KEY = itemKey("anorita_shovel");
    public static final RegistryKey<Item> ANORITA_HOE_KEY = itemKey("anorita_hoe");
    public static final Item ANORITA_SWORD = new AnoritaSwordItem(
            ModToolMaterials.ANORITA, 3, -2.4F,
            new Item.Settings().registryKey(ANORITA_SWORD_KEY).rarity(Rarity.EPIC).fireproof()
    );
    public static final Item ANORITA_TRIDENT = new AnoritaTridentItem(
            new Item.Settings()
                    .registryKey(ANORITA_TRIDENT_KEY)
                    .maxDamage(2850)
                    .rarity(Rarity.EPIC)
                    .fireproof()
                    .attributeModifiers(AnoritaTridentItem.createAnoritaAttributeModifiers())
                    .component(DataComponentTypes.TOOL, TridentItem.createToolComponent())
                    .enchantable(1)
    );
    public static final Item ANORITA_PICKAXE = new PickaxeItem(
            ModToolMaterials.ANORITA, 1, -2.8F,
            new Item.Settings().registryKey(ANORITA_PICKAXE_KEY).rarity(Rarity.EPIC).fireproof()
    );
    public static final Item ANORITA_AXE = new AxeItem(
            ModToolMaterials.ANORITA, 5.0F, -3.0F,
            new Item.Settings().registryKey(ANORITA_AXE_KEY).rarity(Rarity.EPIC).fireproof()
    );
    public static final Item ANORITA_SHOVEL = new ShovelItem(
            ModToolMaterials.ANORITA, 1.5F, -3.0F,
            new Item.Settings().registryKey(ANORITA_SHOVEL_KEY).rarity(Rarity.EPIC).fireproof()
    );
    public static final Item ANORITA_HOE = new HoeItem(
            ModToolMaterials.ANORITA, -6.0F, 0.0F,
            new Item.Settings().registryKey(ANORITA_HOE_KEY).rarity(Rarity.EPIC).fireproof()
    );

    public static final RegistryKey<Item> ANORITA_HELMET_KEY = itemKey("anorita_helmet");
    public static final RegistryKey<Item> ANORITA_CHESTPLATE_KEY = itemKey("anorita_chestplate");
    public static final RegistryKey<Item> ANORITA_LEGGINGS_KEY = itemKey("anorita_leggings");
    public static final RegistryKey<Item> ANORITA_BOOTS_KEY = itemKey("anorita_boots");
    public static final Item ANORITA_HELMET = new AnoritaArmorItem(
            ModArmorMaterials.ANORITA, EquipmentType.HELMET,
            new Item.Settings().registryKey(ANORITA_HELMET_KEY).rarity(Rarity.EPIC).fireproof()
    );
    public static final Item ANORITA_CHESTPLATE = new AnoritaArmorItem(
            ModArmorMaterials.ANORITA, EquipmentType.CHESTPLATE,
            new Item.Settings().registryKey(ANORITA_CHESTPLATE_KEY).rarity(Rarity.EPIC).fireproof()
    );
    public static final Item ANORITA_LEGGINGS = new AnoritaArmorItem(
            ModArmorMaterials.ANORITA, EquipmentType.LEGGINGS,
            new Item.Settings().registryKey(ANORITA_LEGGINGS_KEY).rarity(Rarity.EPIC).fireproof()
    );
    public static final Item ANORITA_BOOTS = new AnoritaArmorItem(
            ModArmorMaterials.ANORITA, EquipmentType.BOOTS,
            new Item.Settings().registryKey(ANORITA_BOOTS_KEY).rarity(Rarity.EPIC).fireproof()
    );

    public static final RegistryKey<Item> FULGURITA_ELECTRICA_KEY = itemKey("fulgurita_electrica");
    public static final Item FULGURITA_ELECTRICA = new Item(
            new Item.Settings().registryKey(FULGURITA_ELECTRICA_KEY).rarity(Rarity.RARE).fireproof()
    );

    public static final RegistryKey<Item> RAW_ASTRALITA_KEY = itemKey("raw_astralita");
    public static final Item RAW_ASTRALITA = new Item(
            new Item.Settings().registryKey(RAW_ASTRALITA_KEY).rarity(Rarity.EPIC).fireproof()
    );

    public static final RegistryKey<Item> ASTRALITA_CROMICA_INGOT_KEY = itemKey("astralita_cromica_ingot");
    public static final Item ASTRALITA_CROMICA_INGOT = new Item(
            new Item.Settings().registryKey(ASTRALITA_CROMICA_INGOT_KEY).rarity(Rarity.EPIC).fireproof()
    );

    public static final RegistryKey<Item> ASTRALITA_CROMICA_UPGRADE_SMITHING_TEMPLATE_KEY = itemKey("astralita_cromica_upgrade_smithing_template");
    public static final Item ASTRALITA_CROMICA_UPGRADE_SMITHING_TEMPLATE = createUpgradeTemplate(
            ASTRALITA_CROMICA_UPGRADE_SMITHING_TEMPLATE_KEY, "astralita_cromica_upgrade"
    );

    public static final RegistryKey<Item> ASTRALITA_CROMICA_SWORD_KEY = itemKey("astralita_cromica_sword");
    public static final RegistryKey<Item> ASTRALITA_CROMICA_PICKAXE_KEY = itemKey("astralita_cromica_pickaxe");
    public static final RegistryKey<Item> ASTRALITA_CROMICA_AXE_KEY = itemKey("astralita_cromica_axe");
    public static final RegistryKey<Item> ASTRALITA_CROMICA_SHOVEL_KEY = itemKey("astralita_cromica_shovel");
    public static final RegistryKey<Item> ASTRALITA_CROMICA_HOE_KEY = itemKey("astralita_cromica_hoe");
    public static final Item ASTRALITA_CROMICA_SWORD = new AstralitaCromicaSwordItem(
            ModToolMaterials.ASTRALITA_CROMICA, 3, -2.4F,
            new Item.Settings().registryKey(ASTRALITA_CROMICA_SWORD_KEY).rarity(Rarity.EPIC).fireproof()
    );
    public static final Item ASTRALITA_CROMICA_PICKAXE = new AstralitaCromicaPickaxeItem(
            ModToolMaterials.ASTRALITA_CROMICA, 1, -2.8F,
            new Item.Settings().registryKey(ASTRALITA_CROMICA_PICKAXE_KEY).rarity(Rarity.EPIC).fireproof()
    );
    public static final Item ASTRALITA_CROMICA_AXE = new AstralitaCromicaAxeItem(
            ModToolMaterials.ASTRALITA_CROMICA, 5.0F, -3.0F,
            new Item.Settings().registryKey(ASTRALITA_CROMICA_AXE_KEY).rarity(Rarity.EPIC).fireproof()
    );
    public static final Item ASTRALITA_CROMICA_SHOVEL = new AstralitaCromicaShovelItem(
            ModToolMaterials.ASTRALITA_CROMICA, 1.5F, -3.0F,
            new Item.Settings().registryKey(ASTRALITA_CROMICA_SHOVEL_KEY).rarity(Rarity.EPIC).fireproof()
    );
    public static final Item ASTRALITA_CROMICA_HOE = new AstralitaCromicaHoeItem(
            ModToolMaterials.ASTRALITA_CROMICA, -7.0F, 0.0F,
            new Item.Settings().registryKey(ASTRALITA_CROMICA_HOE_KEY).rarity(Rarity.EPIC).fireproof()
    );

    public static final RegistryKey<Item> ASTRALITA_CROMICA_HELMET_KEY = itemKey("astralita_cromica_helmet");
    public static final RegistryKey<Item> ASTRALITA_CROMICA_CHESTPLATE_KEY = itemKey("astralita_cromica_chestplate");
    public static final RegistryKey<Item> ASTRALITA_CROMICA_LEGGINGS_KEY = itemKey("astralita_cromica_leggings");
    public static final RegistryKey<Item> ASTRALITA_CROMICA_BOOTS_KEY = itemKey("astralita_cromica_boots");
    public static final Item ASTRALITA_CROMICA_HELMET = new AstralitaCromicaArmorItem(
            ModArmorMaterials.ASTRALITA_CROMICA, EquipmentType.HELMET,
            new Item.Settings().registryKey(ASTRALITA_CROMICA_HELMET_KEY).rarity(Rarity.EPIC).fireproof()
    );
    public static final Item ASTRALITA_CROMICA_CHESTPLATE = new AstralitaCromicaArmorItem(
            ModArmorMaterials.ASTRALITA_CROMICA, EquipmentType.CHESTPLATE,
            new Item.Settings().registryKey(ASTRALITA_CROMICA_CHESTPLATE_KEY).rarity(Rarity.EPIC).fireproof()
    );
    public static final Item ASTRALITA_CROMICA_LEGGINGS = new AstralitaCromicaArmorItem(
            ModArmorMaterials.ASTRALITA_CROMICA, EquipmentType.LEGGINGS,
            new Item.Settings().registryKey(ASTRALITA_CROMICA_LEGGINGS_KEY).rarity(Rarity.EPIC).fireproof()
    );
    public static final Item ASTRALITA_CROMICA_BOOTS = new AstralitaCromicaArmorItem(
            ModArmorMaterials.ASTRALITA_CROMICA, EquipmentType.BOOTS,
            new Item.Settings().registryKey(ASTRALITA_CROMICA_BOOTS_KEY).rarity(Rarity.EPIC).fireproof()
    );

    public static final RegistryKey<Item> BANANA_JADE_VOLCANICA_KEY = itemKey("banana_jade_volcanica");
    public static final Item BANANA_JADE_VOLCANICA = new Item(
            new Item.Settings().registryKey(BANANA_JADE_VOLCANICA_KEY).rarity(Rarity.EPIC).fireproof().food(
                    new FoodComponent.Builder().nutrition(10).saturationModifier(1.25F).alwaysEdible().build(),
                    ConsumableComponents.food().consumeEffect(new ApplyEffectsConsumeEffect(List.of(
                            new StatusEffectInstance(StatusEffects.REGENERATION, 8 * 20, 1),
                            new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 180 * 20, 0),
                            new StatusEffectInstance(StatusEffects.RESISTANCE, 45 * 20, 0),
                            new StatusEffectInstance(StatusEffects.ABSORPTION, 120 * 20, 1)
                    ))).build()
            )
    );

    public static final RegistryKey<Item> GOLDEN_MANGO_KEY = itemKey("golden_mango");
    public static final Item GOLDEN_MANGO = new Item(
            new Item.Settings().registryKey(GOLDEN_MANGO_KEY).rarity(Rarity.RARE).food(
                    new FoodComponent.Builder().nutrition(9).saturationModifier(1.2F).alwaysEdible().build(),
                    ConsumableComponents.food().consumeEffect(new ApplyEffectsConsumeEffect(List.of(
                            new StatusEffectInstance(StatusEffects.REGENERATION, 6 * 20, 1),
                            new StatusEffectInstance(StatusEffects.SPEED, 45 * 20, 1),
                            new StatusEffectInstance(StatusEffects.ABSORPTION, 120 * 20, 1)
                    ))).build()
            )
    );

    public static final RegistryKey<Item> HAMBURGUESA_KEY = itemKey("hamburguesa");
    public static final Item HAMBURGUESA = new Item(
            new Item.Settings().registryKey(HAMBURGUESA_KEY).rarity(Rarity.UNCOMMON).food(
                    new FoodComponent.Builder().nutrition(9).saturationModifier(0.9F).build(),
                    ConsumableComponents.food().consumeEffect(new ApplyEffectsConsumeEffect(
                            new StatusEffectInstance(StatusEffects.STRENGTH, 25 * 20, 0)
                    )).build()
            )
    );

    public static final RegistryKey<Item> GOLDEN_HAMBURGUESA_KEY = itemKey("golden_hamburguesa");
    public static final Item GOLDEN_HAMBURGUESA = new Item(
            new Item.Settings().registryKey(GOLDEN_HAMBURGUESA_KEY).rarity(Rarity.EPIC).food(
                    new FoodComponent.Builder().nutrition(12).saturationModifier(1.3F).alwaysEdible().build(),
                    ConsumableComponents.food().consumeEffect(new ApplyEffectsConsumeEffect(List.of(
                            new StatusEffectInstance(StatusEffects.REGENERATION, 8 * 20, 1),
                            new StatusEffectInstance(StatusEffects.STRENGTH, 90 * 20, 0),
                            new StatusEffectInstance(StatusEffects.ABSORPTION, 150 * 20, 1)
                    ))).build()
            )
    );

    public static final RegistryKey<Item> GOLDEN_CHOCOLATE_DEL_BIENESTAR_KEY = itemKey("golden_chocolate_del_bienestar");
    public static final Item GOLDEN_CHOCOLATE_DEL_BIENESTAR = new Item(
            new Item.Settings().registryKey(GOLDEN_CHOCOLATE_DEL_BIENESTAR_KEY).rarity(Rarity.EPIC).food(
                    new FoodComponent.Builder().nutrition(12).saturationModifier(1.3F).alwaysEdible().build(),
                    ConsumableComponents.food().consumeEffect(new ApplyEffectsConsumeEffect(List.of(
                            new StatusEffectInstance(StatusEffects.SPEED, 30 * 20, 1),
                            new StatusEffectInstance(StatusEffects.STRENGTH, 30 * 20, 1),
                            new StatusEffectInstance(StatusEffects.REGENERATION, 10 * 20, 1),
                            new StatusEffectInstance(StatusEffects.ABSORPTION, 150 * 20, 2)
                    ))).build()
            )
    );

    public static final RegistryKey<Item> KILO_DE_TORTILLAS_KEY = itemKey("kilo_de_tortillas");
    public static final Item KILO_DE_TORTILLAS = new Item(
            new Item.Settings().registryKey(KILO_DE_TORTILLAS_KEY).rarity(Rarity.RARE).food(
                    new FoodComponent.Builder().nutrition(10).saturationModifier(0.95F).build(),
                    ConsumableComponents.food().consumeEffect(new ApplyEffectsConsumeEffect(List.of(
                            new StatusEffectInstance(StatusEffects.RESISTANCE, 30 * 20, 0),
                            new StatusEffectInstance(StatusEffects.REGENERATION, 6 * 20, 0)
                    ))).build()
            )
    );

    public static final RegistryKey<Item> GOLDEN_KILO_DE_TORTILLAS_KEY = itemKey("golden_kilo_de_tortillas");
    public static final Item GOLDEN_KILO_DE_TORTILLAS = new Item(
            new Item.Settings().registryKey(GOLDEN_KILO_DE_TORTILLAS_KEY).rarity(Rarity.EPIC).food(
                    new FoodComponent.Builder().nutrition(14).saturationModifier(1.4F).alwaysEdible().build(),
                    ConsumableComponents.food().consumeEffect(new ApplyEffectsConsumeEffect(List.of(
                            new StatusEffectInstance(StatusEffects.RESISTANCE, 60 * 20, 1),
                            new StatusEffectInstance(StatusEffects.REGENERATION, 12 * 20, 1),
                            new StatusEffectInstance(StatusEffects.ABSORPTION, 180 * 20, 2)
                    ))).build()
            )
    );

    public static final RegistryKey<Item> COCA_COLA_3L_KEY = itemKey("coca_cola_3l");
    public static final Item COCA_COLA_3L = new Item(
            new Item.Settings().registryKey(COCA_COLA_3L_KEY).maxCount(16).rarity(Rarity.RARE).food(
                    new FoodComponent.Builder().nutrition(8).saturationModifier(0.9F).alwaysEdible().build(),
                    ConsumableComponents.drink().consumeSeconds(2.0F).consumeEffect(new ApplyEffectsConsumeEffect(List.of(
                            new StatusEffectInstance(StatusEffects.SPEED, 45 * 20, 1),
                            new StatusEffectInstance(StatusEffects.HASTE, 45 * 20, 0),
                            new StatusEffectInstance(StatusEffects.STRENGTH, 45 * 20, 0)
                    ))).build()
            )
    );

    public static final RegistryKey<Item> GOLDEN_COCA_COLA_3L_KEY = itemKey("golden_coca_cola_3l");
    public static final Item GOLDEN_COCA_COLA_3L = new Item(
            new Item.Settings().registryKey(GOLDEN_COCA_COLA_3L_KEY).maxCount(16).rarity(Rarity.EPIC).food(
                    new FoodComponent.Builder().nutrition(14).saturationModifier(1.5F).alwaysEdible().build(),
                    ConsumableComponents.drink().consumeSeconds(2.0F).consumeEffect(new ApplyEffectsConsumeEffect(List.of(
                            new StatusEffectInstance(StatusEffects.SPEED, 120 * 20, 1),
                            new StatusEffectInstance(StatusEffects.HASTE, 120 * 20, 1),
                            new StatusEffectInstance(StatusEffects.STRENGTH, 120 * 20, 1),
                            new StatusEffectInstance(StatusEffects.REGENERATION, 12 * 20, 2),
                            new StatusEffectInstance(StatusEffects.ABSORPTION, 180 * 20, 3),
                            new StatusEffectInstance(StatusEffects.RESISTANCE, 90 * 20, 0)
                    ))).build()
            )
    );

    public static final RegistryKey<Item> PIZZA_CROMICA_KEY = itemKey("pizza_cromica");
    public static final Item PIZZA_CROMICA = new Item(
            new Item.Settings().registryKey(PIZZA_CROMICA_KEY).rarity(Rarity.EPIC).fireproof().food(
                    new FoodComponent.Builder().nutrition(10).saturationModifier(1.15F).alwaysEdible().build(),
                    ConsumableComponents.food().consumeEffect(new ApplyEffectsConsumeEffect(
                            new StatusEffectInstance(ModEffects.CHROMATIC_SHIELD, 20 * 60, 0),
                            1.0F
                    )).build()
            )
    );

    public static final RegistryKey<Item> AGUA_DE_COCO_KEY = itemKey("agua_de_coco");
    public static final Item AGUA_DE_COCO = new Item(
            new Item.Settings().registryKey(AGUA_DE_COCO_KEY).maxCount(16).food(
                    new FoodComponent.Builder().nutrition(3).saturationModifier(0.35F).alwaysEdible().build(),
                    ConsumableComponents.drink().consumeSeconds(1.5F).consumeEffect(new ApplyEffectsConsumeEffect(
                            new StatusEffectInstance(StatusEffects.REGENERATION, 5 * 20, 0)
                    )).build()
            )
    );

    public static final RegistryKey<Item> AGUACATE_KEY = itemKey("aguacate");
    public static final Item AGUACATE = new Item(
            new Item.Settings().registryKey(AGUACATE_KEY).food(
                    new FoodComponent.Builder().nutrition(4).saturationModifier(0.5F).build(),
                    ConsumableComponents.food().build()
            )
    );

    public static final RegistryKey<Item> LIMON_KEY = itemKey("limon");
    public static final Item LIMON = new Item(
            new Item.Settings().registryKey(LIMON_KEY).food(
                    new FoodComponent.Builder().nutrition(2).saturationModifier(0.25F).build(),
                    ConsumableComponents.food().consumeEffect(new ApplyEffectsConsumeEffect(
                            new StatusEffectInstance(StatusEffects.SPEED, 8 * 20, 0)
                    )).build()
            )
    );

    public static final RegistryKey<Item> HOTDOG_VIKINGO_KEY = itemKey("hotdog_vikingo");
    public static final Item HOTDOG_VIKINGO = new Item(
            new Item.Settings().registryKey(HOTDOG_VIKINGO_KEY).food(
                    new FoodComponent.Builder().nutrition(8).saturationModifier(0.85F).build(),
                    ConsumableComponents.food().build()
            )
    );

    public static final RegistryKey<Item> PAPAS_FRITAS_KEY = itemKey("papas_fritas");
    public static final Item PAPAS_FRITAS = new Item(
            new Item.Settings().registryKey(PAPAS_FRITAS_KEY).food(
                    new FoodComponent.Builder().nutrition(6).saturationModifier(0.7F).build(),
                    ConsumableComponents.food().build()
            )
    );

    public static final RegistryKey<Item> REBANADA_PIZZA_KEY = itemKey("rebanada_pizza");
    public static final Item REBANADA_PIZZA = new Item(
            new Item.Settings().registryKey(REBANADA_PIZZA_KEY).food(
                    new FoodComponent.Builder().nutrition(7).saturationModifier(0.8F).build(),
                    ConsumableComponents.food().build()
            )
    );

    public static final RegistryKey<Item> GALLETA_RELLENA_KEY = itemKey("galleta_rellena");
    public static final Item GALLETA_RELLENA = new Item(
            new Item.Settings().registryKey(GALLETA_RELLENA_KEY).food(
                    new FoodComponent.Builder().nutrition(5).saturationModifier(0.65F).build(),
                    ConsumableComponents.food().build()
            )
    );

    public static final RegistryKey<Item> DONA_GLASEADA_KEY = itemKey("dona_glaseada");
    public static final Item DONA_GLASEADA = new Item(
            new Item.Settings().registryKey(DONA_GLASEADA_KEY).food(
                    new FoodComponent.Builder().nutrition(6).saturationModifier(0.7F).build(),
                    ConsumableComponents.food().consumeEffect(new ApplyEffectsConsumeEffect(
                            new StatusEffectInstance(StatusEffects.HASTE, 15 * 20, 0)
                    )).build()
            )
    );

    public static final RegistryKey<Item> SOPA_MARUCHAN_KEY = itemKey("sopa_maruchan");
    public static final Item SOPA_MARUCHAN = new Item(
            new Item.Settings().registryKey(SOPA_MARUCHAN_KEY).maxCount(16).food(
                    new FoodComponent.Builder().nutrition(8).saturationModifier(0.8F).build(),
                    ConsumableComponents.food().consumeEffect(new ApplyEffectsConsumeEffect(
                            new StatusEffectInstance(StatusEffects.REGENERATION, 4 * 20, 0)
                    )).build()
            )
    );

    public static final RegistryKey<Item> CAFE_ANDATTI_KEY = itemKey("cafe_andatti");
    public static final Item CAFE_ANDATTI = new Item(
            new Item.Settings().registryKey(CAFE_ANDATTI_KEY).maxCount(16).rarity(Rarity.UNCOMMON).food(
                    new FoodComponent.Builder().nutrition(4).saturationModifier(0.5F).alwaysEdible().build(),
                    ConsumableComponents.drink().consumeSeconds(1.5F).consumeEffect(new ApplyEffectsConsumeEffect(List.of(
                            new StatusEffectInstance(StatusEffects.HASTE, 30 * 20, 1),
                            new StatusEffectInstance(StatusEffects.SPEED, 30 * 20, 0),
                            new StatusEffectInstance(StatusEffects.NIGHT_VISION, 30 * 20, 0)
                    ))).build()
            )
    );

    public static final RegistryKey<Item> REFRESCO_LATA_KEY = itemKey("refresco_lata");
    public static final Item REFRESCO_LATA = new Item(
            new Item.Settings().registryKey(REFRESCO_LATA_KEY).maxCount(16).food(
                    new FoodComponent.Builder().nutrition(5).saturationModifier(0.6F).alwaysEdible().build(),
                    ConsumableComponents.drink().consumeSeconds(1.4F).consumeEffect(new ApplyEffectsConsumeEffect(
                            new StatusEffectInstance(StatusEffects.SPEED, 25 * 20, 0)
                    )).build()
            )
    );

    public static final RegistryKey<Item> BROCHETA_ASADA_KEY = itemKey("brocheta_asada");
    public static final Item BROCHETA_ASADA = new Item(
            new Item.Settings().registryKey(BROCHETA_ASADA_KEY).food(
                    new FoodComponent.Builder().nutrition(9).saturationModifier(0.9F).build(),
                    ConsumableComponents.food().build()
            )
    );

    public static final RegistryKey<Item> TACO_CARNE_ASADA_KEY = itemKey("taco_carne_asada");
    public static final Item TACO_CARNE_ASADA = new Item(
            new Item.Settings().registryKey(TACO_CARNE_ASADA_KEY).rarity(Rarity.UNCOMMON).food(
                    new FoodComponent.Builder().nutrition(10).saturationModifier(1.0F).build(),
                    ConsumableComponents.food().consumeEffect(new ApplyEffectsConsumeEffect(
                            new StatusEffectInstance(StatusEffects.STRENGTH, 20 * 20, 0)
                    )).build()
            )
    );

    public static final RegistryKey<Item> TACO_AL_PASTOR_KEY = itemKey("taco_al_pastor");
    public static final Item TACO_AL_PASTOR = new Item(
            new Item.Settings().registryKey(TACO_AL_PASTOR_KEY).rarity(Rarity.UNCOMMON).food(
                    new FoodComponent.Builder().nutrition(10).saturationModifier(1.0F).build(),
                    ConsumableComponents.food().consumeEffect(new ApplyEffectsConsumeEffect(List.of(
                            new StatusEffectInstance(StatusEffects.SPEED, 20 * 25, 0),
                            new StatusEffectInstance(StatusEffects.HASTE, 20 * 25, 0)
                    ))).build()
            )
    );

    public static final RegistryKey<Item> TACO_DE_BIRRIA_KEY = itemKey("taco_de_birria");
    public static final Item TACO_DE_BIRRIA = new Item(
            new Item.Settings().registryKey(TACO_DE_BIRRIA_KEY).rarity(Rarity.UNCOMMON).food(
                    new FoodComponent.Builder().nutrition(11).saturationModifier(1.1F).build(),
                    ConsumableComponents.food().consumeEffect(new ApplyEffectsConsumeEffect(List.of(
                            new StatusEffectInstance(StatusEffects.REGENERATION, 20 * 12, 0),
                            new StatusEffectInstance(StatusEffects.RESISTANCE, 20 * 20, 0)
                    ))).build()
            )
    );

    public static final RegistryKey<Item> TACO_DE_SUADERO_KEY = itemKey("taco_de_suadero");
    public static final Item TACO_DE_SUADERO = new Item(
            new Item.Settings().registryKey(TACO_DE_SUADERO_KEY).rarity(Rarity.UNCOMMON).food(
                    new FoodComponent.Builder().nutrition(10).saturationModifier(1.05F).build(),
                    ConsumableComponents.food().consumeEffect(new ApplyEffectsConsumeEffect(List.of(
                            new StatusEffectInstance(StatusEffects.ABSORPTION, 20 * 30, 0),
                            new StatusEffectInstance(StatusEffects.STRENGTH, 20 * 15, 0)
                    ))).build()
            )
    );

    public static final RegistryKey<Item> MANZANA_ESMERALDA_KEY = itemKey("manzana_esmeralda");
    public static final Item MANZANA_ESMERALDA = new Item(
            new Item.Settings().registryKey(MANZANA_ESMERALDA_KEY).rarity(Rarity.RARE).food(
                    new FoodComponent.Builder().nutrition(8).saturationModifier(1.2F).alwaysEdible().build(),
                    ConsumableComponents.food().consumeEffect(new ApplyEffectsConsumeEffect(List.of(
                            new StatusEffectInstance(StatusEffects.REGENERATION, 8 * 20, 1),
                            new StatusEffectInstance(StatusEffects.ABSORPTION, 120 * 20, 1),
                            new StatusEffectInstance(StatusEffects.LUCK, 180 * 20, 0)
                    ))).build()
            )
    );

    public static final RegistryKey<Item> BOTIQUIN_TACTICO_KEY = itemKey("botiquin_tactico");
    public static final Item BOTIQUIN_TACTICO = new BotiquinTacticoItem(
            new Item.Settings()
                    .registryKey(BOTIQUIN_TACTICO_KEY)
                    .maxCount(8)
                    .rarity(Rarity.UNCOMMON)
                    .component(
                            DataComponentTypes.CONSUMABLE,
                            ConsumableComponents.food().consumeSeconds(1.4F).build()
                    )
    );

    public static final RegistryKey<Item> CAPSULA_RETORNO_KEY = itemKey("capsula_retorno");
    public static final Item CAPSULA_RETORNO = new CapsulaRetornoItem(
            new Item.Settings().registryKey(CAPSULA_RETORNO_KEY).maxCount(8).rarity(Rarity.RARE)
    );

    public static final RegistryKey<Item> GANCHO_IMPULSO_KEY = itemKey("gancho_impulso");
    public static final Item GANCHO_IMPULSO = new GanchoImpulsoItem(
            new Item.Settings().registryKey(GANCHO_IMPULSO_KEY).maxDamage(64).rarity(Rarity.RARE)
    );

    public static final RegistryKey<Item> RADAR_ESTRUCTURAS_KEY = itemKey("radar_estructuras");
    public static final Item RADAR_ESTRUCTURAS = new RadarEstructurasItem(
            new Item.Settings().registryKey(RADAR_ESTRUCTURAS_KEY).maxCount(1).maxDamage(3).rarity(Rarity.RARE)
    );

    public static final RegistryKey<Item> CAJA_MISTERIOSA_DRAFTEA_KEY = itemKey("caja_misteriosa_draftea");
    public static final Item CAJA_MISTERIOSA_DRAFTEA = new CajaMisteriosaDrafteaItem(
            new Item.Settings().registryKey(CAJA_MISTERIOSA_DRAFTEA_KEY).maxCount(16).rarity(Rarity.EPIC)
    );

    public static final RegistryKey<Item> EXPEDIENTE_CIFRADO_MAZI_KEY = itemKey("expediente_cifrado_mazi");
    public static final Item EXPEDIENTE_CIFRADO_MAZI = new Item(
            new Item.Settings().registryKey(EXPEDIENTE_CIFRADO_MAZI_KEY).maxCount(16).rarity(Rarity.UNCOMMON)
    );

    public static final RegistryKey<Item> CREDENCIAL_DIPLOMATICA_KEY = itemKey("credencial_diplomatica");
    public static final Item CREDENCIAL_DIPLOMATICA = new Item(
            new Item.Settings().registryKey(CREDENCIAL_DIPLOMATICA_KEY).maxCount(16).rarity(Rarity.RARE)
    );

    public static final RegistryKey<Item> KIT_TUNEO_MOTO_KEY = itemKey("kit_tuneo_moto");
    public static final Item KIT_TUNEO_MOTO = new Item(
            new Item.Settings().registryKey(KIT_TUNEO_MOTO_KEY).maxCount(16).rarity(Rarity.RARE)
    );

    public static final RegistryKey<Item> CAJERO_OXXO_SPAWN_EGG_KEY = itemKey("cajero_oxxo_spawn_egg");
    public static final Item CAJERO_OXXO_SPAWN_EGG = new SpawnEggItem(
            ModEntities.CAJERO_OXXO, new Item.Settings().registryKey(CAJERO_OXXO_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> EL_TAQUERO_SPAWN_EGG_KEY = itemKey("el_taquero_spawn_egg");
    public static final Item EL_TAQUERO_SPAWN_EGG = new SpawnEggItem(
            ModEntities.EL_TAQUERO, new Item.Settings().registryKey(EL_TAQUERO_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> CHAPITO_SPAWN_EGG_KEY = itemKey("chapito_spawn_egg");
    public static final Item CHAPITO_SPAWN_EGG = new SpawnEggItem(
            ModEntities.CHAPITO, new Item.Settings().registryKey(CHAPITO_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> MADURO_SPAWN_EGG_KEY = itemKey("maduro_spawn_egg");
    public static final Item MADURO_SPAWN_EGG = new SpawnEggItem(
            ModEntities.MADURO, new Item.Settings().registryKey(MADURO_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> PI_DIDI_PRISIONERO_SPAWN_EGG_KEY = itemKey("pi_didi_prisionero_spawn_egg");
    public static final Item PI_DIDI_PRISIONERO_SPAWN_EGG = new SpawnEggItem(
            ModEntities.PI_DIDI_PRISIONERO, new Item.Settings().registryKey(PI_DIDI_PRISIONERO_SPAWN_EGG_KEY)
    );

    public static final RegistryKey<Item> ANTI_LON_TERRY_SPAWN_EGG_KEY = itemKey("anti_lon_terry_spawn_egg");
    public static final Item ANTI_LON_TERRY_SPAWN_EGG = new SpawnEggItem(
            ModEntities.ANTI_LON_TERRY,
            new Item.Settings().registryKey(ANTI_LON_TERRY_SPAWN_EGG_KEY).rarity(Rarity.EPIC).fireproof()
    );

    public static final RegistryKey<Item> END_WHALE_SPAWN_EGG_KEY = itemKey("end_whale_spawn_egg");
    public static final Item END_WHALE_SPAWN_EGG = new SpawnEggItem(
            ModEntities.END_WHALE,
            new Item.Settings().registryKey(END_WHALE_SPAWN_EGG_KEY).rarity(Rarity.EPIC)
    );

    public static final RegistryKey<Item> LON_TERRY_MASK_KEY = itemKey("lon_terry_mask");
    public static final Item LON_TERRY_MASK = new CosmeticWearableItem(
            new Item.Settings()
                    .registryKey(LON_TERRY_MASK_KEY)
                    .maxCount(1)
                    .rarity(Rarity.EPIC)
                    .fireproof()
                    .component(
                            DataComponentTypes.EQUIPPABLE,
                            EquippableComponent.builder(EquipmentSlot.HEAD)
                                    .equipSound(SoundEvents.ITEM_ARMOR_EQUIP_GENERIC)
                                    .model(ModArmorMaterials.LON_TERRY_MASK_ASSET_KEY)
                                    .damageOnHurt(false)
                                    .build()
                    )
    ) {
        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            tooltip.add(Text.translatable("tooltip.prueba_no1.lon_terry_mask.lore").formatted(Formatting.AQUA));
            super.appendTooltip(stack, context, tooltip, type);
        }
    };

    private static Item.Settings top1ObjectSettings(RegistryKey<Item> key) {
        return new Item.Settings()
                .registryKey(key)
                .maxCount(1)
                .rarity(Rarity.EPIC)
                .fireproof()
                .component(DataComponentTypes.TOOLTIP_STYLE, Top1SpecialItemHelper.TOOLTIP_STYLE_ID);
    }

    public static final RegistryKey<Item> MILOFANS_KEY = itemKey("milofans");
    public static final Item MILOFANS = new Top1SpecialObjectItem(
            "tooltip.prueba_no1.milofans.lore",
            top1ObjectSettings(MILOFANS_KEY)
    );

    public static final RegistryKey<Item> GTA6_FISICO_KEY = itemKey("gta6_fisico");
    public static final Item GTA6_FISICO = new Top1SpecialObjectItem(
            "tooltip.prueba_no1.gta6_fisico.lore",
            top1ObjectSettings(GTA6_FISICO_KEY)
    );

    public static final RegistryKey<Item> PORMHUB_KEY = itemKey("pormhub");
    public static final Item PORMHUB = new Top1SpecialObjectItem(
            "tooltip.prueba_no1.pormhub.lore",
            top1ObjectSettings(PORMHUB_KEY)
    );

    public static final RegistryKey<Item> MOTO_DE_ROQUE_KEY = itemKey("moto_de_roque");
    public static final Item MOTO_DE_ROQUE = new Top1SpecialObjectItem(
            "tooltip.prueba_no1.moto_de_roque.lore",
            top1ObjectSettings(MOTO_DE_ROQUE_KEY)
    );

    public static final RegistryKey<Item> SIXSEVEN_KEY = itemKey("sixseven");
    public static final Item SIXSEVEN = new Top1SpecialObjectItem(
            "tooltip.prueba_no1.sixseven.lore",
            top1ObjectSettings(SIXSEVEN_KEY)
    );

    public static final RegistryKey<Item> TOKEN_PIRATA_KEY = itemKey("token_pirata");
    public static final Item TOKEN_PIRATA = new Top1SpecialObjectItem(
            "tooltip.prueba_no1.token_pirata.lore",
            top1ObjectSettings(TOKEN_PIRATA_KEY)
    );

    public static final RegistryKey<Item> TITULO_TOP1_REYNOSA_KEY = itemKey("titulo_top1_reynosa");
    public static final Item TITULO_TOP1_REYNOSA = new Top1TitleItem(
            new Item.Settings()
                    .registryKey(TITULO_TOP1_REYNOSA_KEY)
                    .maxCount(1)
                    .rarity(Rarity.EPIC)
                    .fireproof()
                    .component(DataComponentTypes.TOOLTIP_STYLE, Top1SpecialItemHelper.TOOLTIP_STYLE_ID)
                    .component(
                            DataComponentTypes.EQUIPPABLE,
                            EquippableComponent.builder(EquipmentSlot.HEAD)
                                    .equipSound(SoundEvents.ITEM_ARMOR_EQUIP_GOLD)
                                    .damageOnHurt(false)
                                    .build()
                    )
                    .attributeModifiers(
                            AttributeModifiersComponent.builder()
                                    .add(
                                            EntityAttributes.ARMOR,
                                            new EntityAttributeModifier(
                                                    Identifier.of(Prueba_no1.MOD_ID, "top1_reynosa_armor"),
                                                    20.0,
                                                    EntityAttributeModifier.Operation.ADD_VALUE
                                            ),
                                            AttributeModifierSlot.HEAD
                                    )
                                    .add(
                                            EntityAttributes.ARMOR_TOUGHNESS,
                                            new EntityAttributeModifier(
                                                    Identifier.of(Prueba_no1.MOD_ID, "top1_reynosa_toughness"),
                                                    10.0,
                                                    EntityAttributeModifier.Operation.ADD_VALUE
                                            ),
                                            AttributeModifierSlot.HEAD
                                    )
                                    .build()
                    )
    );

    // Martillo de soporte de Etapa II ("Mionlir")
    public static final RegistryKey<Item> MIONLIR_KEY = itemKey("mionlir");
    public static final Item MIONLIR = new MionlirItem(
            new Item.Settings()
                    .registryKey(MIONLIR_KEY)
                    .maxDamage(2048)
                    .rarity(Rarity.RARE)
                    .enchantable(22)
                    .repairable(net.minecraft.registry.tag.ItemTags.IRON_TOOL_MATERIALS)
                    .attributeModifiers(MionlirItem.createAttributeModifiers())
    );

    // Arcos personalizados por Dungeon (Etapas I - VI)
    public static final RegistryKey<Item> SCARLET_BOW_KEY = itemKey("scarlet_bow");
    public static final Item SCARLET_BOW = new DungeonBowItem(
            DungeonBowItem.Kind.SCARLET,
            new Item.Settings()
                    .registryKey(SCARLET_BOW_KEY)
                    .maxDamage(1100)
                    .rarity(Rarity.UNCOMMON)
                    .enchantable(18)
                    .repairable(ModToolMaterials.SCARLET_REPAIR)
    );

    public static final RegistryKey<Item> JOTWILS_ACOUSTIC_BOW_KEY = itemKey("jotwils_acoustic_bow");
    public static final Item JOTWILS_ACOUSTIC_BOW = new DungeonBowItem(
            DungeonBowItem.Kind.JOTWILS_ACOUSTIC,
            new Item.Settings()
                    .registryKey(JOTWILS_ACOUSTIC_BOW_KEY)
                    .maxDamage(1561)
                    .rarity(Rarity.RARE)
                    .fireproof()
                    .enchantable(20)
                    .repairable(ModToolMaterials.JOTWILS_SCARLET_REPAIR)
    );

    public static final RegistryKey<Item> PRESIDENTIAL_SNIPER_BOW_KEY = itemKey("presidential_sniper_bow");
    public static final Item PRESIDENTIAL_SNIPER_BOW = new DungeonBowItem(
            DungeonBowItem.Kind.PRESIDENTIAL_SNIPER,
            new Item.Settings()
                    .registryKey(PRESIDENTIAL_SNIPER_BOW_KEY)
                    .maxDamage(2200)
                    .rarity(Rarity.RARE)
                    .fireproof()
                    .enchantable(22)
                    .repairable(ModToolMaterials.REFINED_SCARLET_REPAIR)
    );

    public static final RegistryKey<Item> SALARIO_IMPERIAL_BOW_KEY = itemKey("salario_imperial_bow");
    public static final Item SALARIO_IMPERIAL_BOW = new DungeonBowItem(
            DungeonBowItem.Kind.SALARIO_IMPERIAL,
            new Item.Settings()
                    .registryKey(SALARIO_IMPERIAL_BOW_KEY)
                    .maxDamage(2900)
                    .rarity(Rarity.RARE)
                    .fireproof()
                    .enchantable(24)
                    .repairable(ModToolMaterials.SALARIO_IMPERIAL_REPAIR)
    );

    public static final RegistryKey<Item> ANORITA_SONIC_BOW_KEY = itemKey("anorita_sonic_bow");
    public static final Item ANORITA_SONIC_BOW = new DungeonBowItem(
            DungeonBowItem.Kind.ANORITA_SONIC,
            new Item.Settings()
                    .registryKey(ANORITA_SONIC_BOW_KEY)
                    .maxDamage(3600)
                    .rarity(Rarity.EPIC)
                    .fireproof()
                    .enchantable(26)
                    .repairable(ModToolMaterials.ANORITA_REPAIR)
    );

    public static final RegistryKey<Item> ASTRALITA_ANTI_BOW_KEY = itemKey("astralita_anti_bow");
    public static final Item ASTRALITA_ANTI_BOW = new DungeonBowItem(
            DungeonBowItem.Kind.ASTRALITA_ANTI,
            new Item.Settings()
                    .registryKey(ASTRALITA_ANTI_BOW_KEY)
                    .maxDamage(4600)
                    .rarity(Rarity.EPIC)
                    .fireproof()
                    .enchantable(28)
                    .repairable(ModToolMaterials.ASTRALITA_CROMICA_REPAIR)
    );

    // Método ayudante de registro
    private static Item registerItem(RegistryKey<Item> key, Item item) {
        return Registry.register(Registries.ITEM, key, item);
    }

    public static void registerModItems() {
        Prueba_no1.LOGGER.info("Registrando ítems para " + Prueba_no1.MOD_ID);

        // Registrar mineral en bruto, lingote y herramientas
        registerItem(RAW_SCARLET_KEY, RAW_SCARLET);
        registerItem(SCARLET_INGOT_KEY, SCARLET_INGOT);
        registerItem(SCARLET_SWORD_KEY, SCARLET_SWORD);
        registerItem(SCARLET_PICKAXE_KEY, SCARLET_PICKAXE);
        registerItem(SCARLET_AXE_KEY, SCARLET_AXE);
        registerItem(SCARLET_SHOVEL_KEY, SCARLET_SHOVEL);
        registerItem(SCARLET_HOE_KEY, SCARLET_HOE);

        registerItem(SCARLET_HELMET_KEY, SCARLET_HELMET);
        registerItem(SCARLET_CHESTPLATE_KEY, SCARLET_CHESTPLATE);
        registerItem(SCARLET_LEGGINGS_KEY, SCARLET_LEGGINGS);
        registerItem(SCARLET_BOOTS_KEY, SCARLET_BOOTS);

        registerItem(FIRE_BALL_KEY, FIRE_BALL);
        registerItem(HEAT_DIAMOND_KEY, HEAT_DIAMOND);
        registerItem(JOTWILS_UPGRADE_SMITHING_TEMPLATE_KEY, JOTWILS_UPGRADE_SMITHING_TEMPLATE);
        registerItem(JOTWILS_SCARLET_SWORD_KEY, JOTWILS_SCARLET_SWORD);
        registerItem(JOTWILS_SCARLET_PICKAXE_KEY, JOTWILS_SCARLET_PICKAXE);
        registerItem(JOTWILS_SCARLET_AXE_KEY, JOTWILS_SCARLET_AXE);
        registerItem(JOTWILS_SCARLET_SHOVEL_KEY, JOTWILS_SCARLET_SHOVEL);
        registerItem(JOTWILS_SCARLET_HOE_KEY, JOTWILS_SCARLET_HOE);
        registerItem(JOTWILS_SCARLET_HELMET_KEY, JOTWILS_SCARLET_HELMET);
        registerItem(JOTWILS_SCARLET_CHESTPLATE_KEY, JOTWILS_SCARLET_CHESTPLATE);
        registerItem(JOTWILS_SCARLET_LEGGINGS_KEY, JOTWILS_SCARLET_LEGGINGS);
        registerItem(JOTWILS_SCARLET_BOOTS_KEY, JOTWILS_SCARLET_BOOTS);

        registerItem(REFINED_SCARLET_INGOT_KEY, REFINED_SCARLET_INGOT);
        registerItem(REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE_KEY, REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE);
        registerItem(REFINED_SCARLET_SWORD_KEY, REFINED_SCARLET_SWORD);
        registerItem(REFINED_SCARLET_PICKAXE_KEY, REFINED_SCARLET_PICKAXE);
        registerItem(REFINED_SCARLET_AXE_KEY, REFINED_SCARLET_AXE);
        registerItem(REFINED_SCARLET_SHOVEL_KEY, REFINED_SCARLET_SHOVEL);
        registerItem(REFINED_SCARLET_HOE_KEY, REFINED_SCARLET_HOE);
        registerItem(REFINED_SCARLET_HELMET_KEY, REFINED_SCARLET_HELMET);
        registerItem(REFINED_SCARLET_CHESTPLATE_KEY, REFINED_SCARLET_CHESTPLATE);
        registerItem(REFINED_SCARLET_LEGGINGS_KEY, REFINED_SCARLET_LEGGINGS);
        registerItem(REFINED_SCARLET_BOOTS_KEY, REFINED_SCARLET_BOOTS);

        registerItem(SCARTY_KEY, SCARTY);

        registerItem(SCARLET_BRACELET_KEY, SCARLET_BRACELET);
        registerItem(GOLDEN_SCARLET_BRACELET_KEY, GOLDEN_SCARLET_BRACELET);
        registerItem(HEAT_BRACELET_KEY, HEAT_BRACELET);
        registerItem(REFINED_SCARLET_BRACELET_KEY, REFINED_SCARLET_BRACELET);
        registerItem(SALARIO_IMPERIAL_BRACELET_KEY, SALARIO_IMPERIAL_BRACELET);
        registerItem(ANORITA_BRACELET_KEY, ANORITA_BRACELET);
        registerItem(ASTRALITA_CROMICA_BRACELET_KEY, ASTRALITA_CROMICA_BRACELET);

        // Registrar Mochilas Terry
        registerItem(TERRY_BACKPACK_WHITE_KEY, TERRY_BACKPACK_WHITE);
        registerItem(TERRY_BACKPACK_CYAN_KEY, TERRY_BACKPACK_CYAN);
        registerItem(TERRY_BACKPACK_PURPLE_KEY, TERRY_BACKPACK_PURPLE);
        registerItem(TERRY_BACKPACK_GOLD_KEY, TERRY_BACKPACK_GOLD);

        // Registrar Tótems personalizados
        registerItem(NAZITOTEM_KEY, NAZITOTEM);
        registerItem(ISRATOTEM_KEY, ISRATOTEM);
        registerItem(CUACKTOTEM_KEY, CUACKTOTEM);
        registerItem(SIXTOTEM_KEY, SIXTOTEM);
        registerItem(TECLATOTEM_KEY, TECLATOTEM);
        registerItem(LONTOTEM_KEY, LONTOTEM);

        // Registrar Orden de Arresto y Huevos Generadores
        registerItem(ARREST_WARRANT_KEY, ARREST_WARRANT);
        registerItem(GUN_PERMIT_KEY, GUN_PERMIT);
        registerItem(JOSE_TORRES_ACCORDION_KEY, JOSE_TORRES_ACCORDION);
        registerItem(TONY_COIN_KEY, TONY_COIN);
        registerItem(PI_DIDI_SPAWN_EGG_KEY, PI_DIDI_SPAWN_EGG);
        registerItem(YOSTIN_BIBER_SPAWN_EGG_KEY, YOSTIN_BIBER_SPAWN_EGG);
        registerItem(VITOR_JUGO_SPAWN_EGG_KEY, VITOR_JUGO_SPAWN_EGG);
        registerItem(MARIJUANA_KEY, MARIJUANA);
        registerItem(FER_OVILLA_SPAWN_EGG_KEY, FER_OVILLA_SPAWN_EGG);
        registerItem(BANANA_KEY, BANANA);
        registerItem(VALENTINA_PRIETA_SPAWN_EGG_KEY, VALENTINA_PRIETA_SPAWN_EGG);
        registerItem(JEFRI_PENSTEIN_SPAWN_EGG_KEY, JEFRI_PENSTEIN_SPAWN_EGG);
        registerItem(JOSE_TORRES_SPAWN_EGG_KEY, JOSE_TORRES_SPAWN_EGG);
        registerItem(TONY_FASE1_SPAWN_EGG_KEY, TONY_FASE1_SPAWN_EGG);
        registerItem(TONY_FASE2_SPAWN_EGG_KEY, TONY_FASE2_SPAWN_EGG);
        registerItem(TONY_FASE3_SPAWN_EGG_KEY, TONY_FASE3_SPAWN_EGG);
        registerItem(CHARLIE_KIRK_SPAWN_EGG_KEY, CHARLIE_KIRK_SPAWN_EGG);
        registerItem(DONALD_TRUMP_SPAWN_EGG_KEY, DONALD_TRUMP_SPAWN_EGG);
        registerItem(GUARD_BULLET_KEY, GUARD_BULLET);
        registerItem(GUARD_ROCKET_KEY, GUARD_ROCKET);
        registerItem(WHITE_HOUSE_GUARD_PISTOL_SPAWN_EGG_KEY, WHITE_HOUSE_GUARD_PISTOL_SPAWN_EGG);
        registerItem(WHITE_HOUSE_GUARD_RIFLE_SPAWN_EGG_KEY, WHITE_HOUSE_GUARD_RIFLE_SPAWN_EGG);
        registerItem(WHITE_HOUSE_GUARD_BAZOOKA_SPAWN_EGG_KEY, WHITE_HOUSE_GUARD_BAZOOKA_SPAWN_EGG);
        registerItem(TOALLA_KOTEX_KEY, TOALLA_KOTEX);
        registerItem(ICE_BALL_KEY, ICE_BALL);
        registerItem(LUPA_KEY, LUPA);
        registerItem(PIBBLE_SPAWN_EGG_KEY, PIBBLE_SPAWN_EGG);
        registerItem(VALII_UWU_SPAWN_EGG_KEY, VALII_UWU_SPAWN_EGG);
        registerItem(ROQUE_SPAWN_EGG_KEY, ROQUE_SPAWN_EGG);
        registerItem(ZIOX_SPAWN_EGG_KEY, ZIOX_SPAWN_EGG);
        registerItem(CHURRUMAIS_SPAWN_EGG_KEY, CHURRUMAIS_SPAWN_EGG);
        registerItem(CHARLIE_KIRK_ALLY_SPAWN_EGG_KEY, CHARLIE_KIRK_ALLY_SPAWN_EGG);
        registerItem(AMLO_ALLY_SPAWN_EGG_KEY, AMLO_ALLY_SPAWN_EGG);
        registerItem(SHOT_DE_YAKULT_KEY, SHOT_DE_YAKULT);
        registerItem(ANEXADOR_KEY, ANEXADOR);
        registerItem(TOKEN_FORNAIT_KEY, TOKEN_FORNAIT);
        registerItem(MEGAFONO_KEY, MEGAFONO);
        registerItem(ABYSS_SCROLL_KEY, ABYSS_SCROLL);
        registerItem(SOCCER_BALL_KEY, SOCCER_BALL);
        if (SOCCER_BALL instanceof BlockItem soccerBallBlockItem) {
            soccerBallBlockItem.appendBlocks(Item.BLOCK_ITEMS, soccerBallBlockItem);
        }
        registerItem(MOLOTOV_COCKTAIL_KEY, MOLOTOV_COCKTAIL);
        registerItem(ABYSSAL_WATER_BOLT_KEY, ABYSSAL_WATER_BOLT);
        registerItem(DAMA_DEL_ABISMO_SPAWN_EGG_KEY, DAMA_DEL_ABISMO_SPAWN_EGG);
        registerItem(NINA_FUBOLITA_SPAWN_EGG_KEY, NINA_FUBOLITA_SPAWN_EGG);
        registerItem(NINA_FUTBOLISTA_SPAWN_EGG_KEY, NINA_FUTBOLISTA_SPAWN_EGG);
        registerItem(CISTERNA_HOODED_MOLOTOV_SPAWN_EGG_KEY, CISTERNA_HOODED_MOLOTOV_SPAWN_EGG);
        registerItem(CISTERNA_HOODED_SIGN_SPAWN_EGG_KEY, CISTERNA_HOODED_SIGN_SPAWN_EGG);
        registerItem(CISTERNA_HOODED_GAS_SPAWN_EGG_KEY, CISTERNA_HOODED_GAS_SPAWN_EGG);
        registerItem(CISTERNA_HOODED_BLOATED_SPAWN_EGG_KEY, CISTERNA_HOODED_BLOATED_SPAWN_EGG);
        registerItem(FEMINISTA_SPAWN_EGG_KEY, FEMINISTA_SPAWN_EGG);
        registerItem(BETITO_VOMIT_KEY, BETITO_VOMIT);
        registerItem(BETITO_SPAWN_EGG_KEY, BETITO_SPAWN_EGG);
        registerItem(MANGO_KEY, MANGO);
        registerItem(GRUPO_FIRME_HAT_KEY, GRUPO_FIRME_HAT);
        registerItem(PODCAST_HEADPHONES_KEY, PODCAST_HEADPHONES);
        registerItem(MEXICO_GREEN_SHIRT_KEY, MEXICO_GREEN_SHIRT);
        registerItem(MEXICO_WHITE_SHIRT_KEY, MEXICO_WHITE_SHIRT);
        registerItem(GUSGRI_SPAWN_EGG_KEY, GUSGRI_SPAWN_EGG);
        registerItem(TIA_KARI_SPAWN_EGG_KEY, TIA_KARI_SPAWN_EGG);
        registerItem(CARLITA_SPAWN_EGG_KEY, CARLITA_SPAWN_EGG);
        registerItem(GRUPO_FIRME_SPAWN_EGG_KEY, GRUPO_FIRME_SPAWN_EGG);
        registerItem(CABECITA_DE_ALGODON_KEY, CABECITA_DE_ALGODON);
        registerItem(INE_KEY, INE);
        registerItem(BIENESTAR_CARD_KEY, BIENESTAR_CARD);
        registerItem(CHOCOLATE_DEL_BIENESTAR_KEY, CHOCOLATE_DEL_BIENESTAR);
        registerItem(AMLO_SPAWN_EGG_KEY, AMLO_SPAWN_EGG);
        registerItem(CLAUDIA_SHEINBAUM_SPAWN_EGG_KEY, CLAUDIA_SHEINBAUM_SPAWN_EGG);
        registerItem(PALACIO_ABANDERADO_SPAWN_EGG_KEY, PALACIO_ABANDERADO_SPAWN_EGG);
        registerItem(PALACIO_SERVIDOR_NACION_SPAWN_EGG_KEY, PALACIO_SERVIDOR_NACION_SPAWN_EGG);
        registerItem(PALACIO_VOCERO_MANANERA_SPAWN_EGG_KEY, PALACIO_VOCERO_MANANERA_SPAWN_EGG);
        registerItem(PALACIO_GRANADERO_SPAWN_EGG_KEY, PALACIO_GRANADERO_SPAWN_EGG);

        // Registrar progresión Etapas IV - VI, comidas y prisioneros
        registerItem(DOLAR_ESTADOUNIDENSE_KEY, DOLAR_ESTADOUNIDENSE);
        registerItem(BOLIVAR_VENEZOLANO_KEY, BOLIVAR_VENEZOLANO);
        registerItem(SALARIADO_MINIMO_KEY, SALARIADO_MINIMO);
        registerItem(JADE_VOLCANICO_KEY, JADE_VOLCANICO);
        registerItem(SALARIO_IMPERIAL_INGOT_KEY, SALARIO_IMPERIAL_INGOT);
        registerItem(SALARIO_IMPERIAL_UPGRADE_SMITHING_TEMPLATE_KEY, SALARIO_IMPERIAL_UPGRADE_SMITHING_TEMPLATE);
        registerItem(SALARIO_IMPERIAL_SWORD_KEY, SALARIO_IMPERIAL_SWORD);
        registerItem(SALARIO_IMPERIAL_PICKAXE_KEY, SALARIO_IMPERIAL_PICKAXE);
        registerItem(SALARIO_IMPERIAL_AXE_KEY, SALARIO_IMPERIAL_AXE);
        registerItem(SALARIO_IMPERIAL_SHOVEL_KEY, SALARIO_IMPERIAL_SHOVEL);
        registerItem(SALARIO_IMPERIAL_HOE_KEY, SALARIO_IMPERIAL_HOE);
        registerItem(SALARIO_IMPERIAL_HELMET_KEY, SALARIO_IMPERIAL_HELMET);
        registerItem(SALARIO_IMPERIAL_CHESTPLATE_KEY, SALARIO_IMPERIAL_CHESTPLATE);
        registerItem(SALARIO_IMPERIAL_LEGGINGS_KEY, SALARIO_IMPERIAL_LEGGINGS);
        registerItem(SALARIO_IMPERIAL_BOOTS_KEY, SALARIO_IMPERIAL_BOOTS);

        registerItem(RAW_ANORITA_KEY, RAW_ANORITA);
        registerItem(ANORITA_INGOT_KEY, ANORITA_INGOT);
        registerItem(ANORITA_UPGRADE_SMITHING_TEMPLATE_KEY, ANORITA_UPGRADE_SMITHING_TEMPLATE);
        registerItem(RESIDUO_BETITO_KEY, RESIDUO_BETITO);
        registerItem(ESENCIA_BUSCADORA_KEY, ESENCIA_BUSCADORA);
        registerItem(NUCLEO_HIDROSTATICO_KEY, NUCLEO_HIDROSTATICO);
        registerItem(ANORITA_SWORD_KEY, ANORITA_SWORD);
        registerItem(ANORITA_TRIDENT_KEY, ANORITA_TRIDENT);
        registerItem(ANORITA_PICKAXE_KEY, ANORITA_PICKAXE);
        registerItem(ANORITA_AXE_KEY, ANORITA_AXE);
        registerItem(ANORITA_SHOVEL_KEY, ANORITA_SHOVEL);
        registerItem(ANORITA_HOE_KEY, ANORITA_HOE);
        registerItem(ANORITA_HELMET_KEY, ANORITA_HELMET);
        registerItem(ANORITA_CHESTPLATE_KEY, ANORITA_CHESTPLATE);
        registerItem(ANORITA_LEGGINGS_KEY, ANORITA_LEGGINGS);
        registerItem(ANORITA_BOOTS_KEY, ANORITA_BOOTS);

        registerItem(FULGURITA_ELECTRICA_KEY, FULGURITA_ELECTRICA);
        registerItem(RAW_ASTRALITA_KEY, RAW_ASTRALITA);
        registerItem(ASTRALITA_CROMICA_INGOT_KEY, ASTRALITA_CROMICA_INGOT);
        registerItem(ASTRALITA_CROMICA_UPGRADE_SMITHING_TEMPLATE_KEY, ASTRALITA_CROMICA_UPGRADE_SMITHING_TEMPLATE);
        registerItem(ASTRALITA_CROMICA_SWORD_KEY, ASTRALITA_CROMICA_SWORD);
        registerItem(ASTRALITA_CROMICA_PICKAXE_KEY, ASTRALITA_CROMICA_PICKAXE);
        registerItem(ASTRALITA_CROMICA_AXE_KEY, ASTRALITA_CROMICA_AXE);
        registerItem(ASTRALITA_CROMICA_SHOVEL_KEY, ASTRALITA_CROMICA_SHOVEL);
        registerItem(ASTRALITA_CROMICA_HOE_KEY, ASTRALITA_CROMICA_HOE);
        registerItem(ASTRALITA_CROMICA_HELMET_KEY, ASTRALITA_CROMICA_HELMET);
        registerItem(ASTRALITA_CROMICA_CHESTPLATE_KEY, ASTRALITA_CROMICA_CHESTPLATE);
        registerItem(ASTRALITA_CROMICA_LEGGINGS_KEY, ASTRALITA_CROMICA_LEGGINGS);
        registerItem(ASTRALITA_CROMICA_BOOTS_KEY, ASTRALITA_CROMICA_BOOTS);

        registerItem(BANANA_JADE_VOLCANICA_KEY, BANANA_JADE_VOLCANICA);
        registerItem(GOLDEN_MANGO_KEY, GOLDEN_MANGO);
        registerItem(HAMBURGUESA_KEY, HAMBURGUESA);
        registerItem(GOLDEN_HAMBURGUESA_KEY, GOLDEN_HAMBURGUESA);
        registerItem(GOLDEN_CHOCOLATE_DEL_BIENESTAR_KEY, GOLDEN_CHOCOLATE_DEL_BIENESTAR);
        registerItem(KILO_DE_TORTILLAS_KEY, KILO_DE_TORTILLAS);
        registerItem(GOLDEN_KILO_DE_TORTILLAS_KEY, GOLDEN_KILO_DE_TORTILLAS);
        registerItem(COCA_COLA_3L_KEY, COCA_COLA_3L);
        registerItem(GOLDEN_COCA_COLA_3L_KEY, GOLDEN_COCA_COLA_3L);
        registerItem(PIZZA_CROMICA_KEY, PIZZA_CROMICA);
        registerItem(AGUA_DE_COCO_KEY, AGUA_DE_COCO);
        registerItem(AGUACATE_KEY, AGUACATE);
        registerItem(LIMON_KEY, LIMON);
        registerItem(HOTDOG_VIKINGO_KEY, HOTDOG_VIKINGO);
        registerItem(PAPAS_FRITAS_KEY, PAPAS_FRITAS);
        registerItem(REBANADA_PIZZA_KEY, REBANADA_PIZZA);
        registerItem(GALLETA_RELLENA_KEY, GALLETA_RELLENA);
        registerItem(DONA_GLASEADA_KEY, DONA_GLASEADA);
        registerItem(SOPA_MARUCHAN_KEY, SOPA_MARUCHAN);
        registerItem(CAFE_ANDATTI_KEY, CAFE_ANDATTI);
        registerItem(REFRESCO_LATA_KEY, REFRESCO_LATA);
        registerItem(BROCHETA_ASADA_KEY, BROCHETA_ASADA);
        registerItem(TACO_CARNE_ASADA_KEY, TACO_CARNE_ASADA);
        registerItem(TACO_AL_PASTOR_KEY, TACO_AL_PASTOR);
        registerItem(TACO_DE_BIRRIA_KEY, TACO_DE_BIRRIA);
        registerItem(TACO_DE_SUADERO_KEY, TACO_DE_SUADERO);
        registerItem(MANZANA_ESMERALDA_KEY, MANZANA_ESMERALDA);
        registerItem(BOTIQUIN_TACTICO_KEY, BOTIQUIN_TACTICO);
        registerItem(CAPSULA_RETORNO_KEY, CAPSULA_RETORNO);
        registerItem(CORAZON_DE_PIEDRA_KEY, CORAZON_DE_PIEDRA);
        registerItem(GANCHO_IMPULSO_KEY, GANCHO_IMPULSO);
        registerItem(RADAR_ESTRUCTURAS_KEY, RADAR_ESTRUCTURAS);
        registerItem(CAJA_MISTERIOSA_DRAFTEA_KEY, CAJA_MISTERIOSA_DRAFTEA);
        registerItem(EXPEDIENTE_CIFRADO_MAZI_KEY, EXPEDIENTE_CIFRADO_MAZI);
        registerItem(CREDENCIAL_DIPLOMATICA_KEY, CREDENCIAL_DIPLOMATICA);
        registerItem(KIT_TUNEO_MOTO_KEY, KIT_TUNEO_MOTO);

        registerItem(CHAPITO_SPAWN_EGG_KEY, CHAPITO_SPAWN_EGG);
        registerItem(MADURO_SPAWN_EGG_KEY, MADURO_SPAWN_EGG);
        registerItem(PI_DIDI_PRISIONERO_SPAWN_EGG_KEY, PI_DIDI_PRISIONERO_SPAWN_EGG);
        registerItem(ANTI_LON_TERRY_SPAWN_EGG_KEY, ANTI_LON_TERRY_SPAWN_EGG);
        registerItem(END_WHALE_SPAWN_EGG_KEY, END_WHALE_SPAWN_EGG);
        registerItem(LON_TERRY_MASK_KEY, LON_TERRY_MASK);
        registerItem(MILOFANS_KEY, MILOFANS);
        registerItem(GTA6_FISICO_KEY, GTA6_FISICO);
        registerItem(PORMHUB_KEY, PORMHUB);
        registerItem(MOTO_DE_ROQUE_KEY, MOTO_DE_ROQUE);
        registerItem(SIXSEVEN_KEY, SIXSEVEN);
        registerItem(TOKEN_PIRATA_KEY, TOKEN_PIRATA);
        registerItem(TITULO_TOP1_REYNOSA_KEY, TITULO_TOP1_REYNOSA);
        registerItem(DISCO_DE_PLATINO_KEY, DISCO_DE_PLATINO);
        registerItem(HIPLER_SPAWN_EGG_KEY, HIPLER_SPAWN_EGG);
        registerItem(CAJERO_OXXO_SPAWN_EGG_KEY, CAJERO_OXXO_SPAWN_EGG);
        registerItem(EL_TAQUERO_SPAWN_EGG_KEY, EL_TAQUERO_SPAWN_EGG);

        registerItem(MIONLIR_KEY, MIONLIR);
        registerItem(SCARLET_BOW_KEY, SCARLET_BOW);
        registerItem(JOTWILS_ACOUSTIC_BOW_KEY, JOTWILS_ACOUSTIC_BOW);
        registerItem(PRESIDENTIAL_SNIPER_BOW_KEY, PRESIDENTIAL_SNIPER_BOW);
        registerItem(SALARIO_IMPERIAL_BOW_KEY, SALARIO_IMPERIAL_BOW);
        registerItem(ANORITA_SONIC_BOW_KEY, ANORITA_SONIC_BOW);
        registerItem(ASTRALITA_ANTI_BOW_KEY, ASTRALITA_ANTI_BOW);

        // PestaÃ±a Ingredientes
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(entries -> {
            entries.add(RAW_SCARLET);
            entries.add(SCARLET_INGOT);
            entries.add(FIRE_BALL);
            entries.add(HEAT_DIAMOND);
            entries.add(JOTWILS_UPGRADE_SMITHING_TEMPLATE);
            entries.add(REFINED_SCARLET_INGOT);
            entries.add(REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE);
            entries.add(DOLAR_ESTADOUNIDENSE);
            entries.add(BOLIVAR_VENEZOLANO);
            entries.add(SALARIADO_MINIMO);
            entries.add(JADE_VOLCANICO);
            entries.add(SALARIO_IMPERIAL_INGOT);
            entries.add(SALARIO_IMPERIAL_UPGRADE_SMITHING_TEMPLATE);
            entries.add(RAW_ANORITA);
            entries.add(ANORITA_INGOT);
            entries.add(ANORITA_UPGRADE_SMITHING_TEMPLATE);
            entries.add(RESIDUO_BETITO);
            entries.add(ESENCIA_BUSCADORA);
            entries.add(NUCLEO_HIDROSTATICO);
            entries.add(FULGURITA_ELECTRICA);
            entries.add(RAW_ASTRALITA);
            entries.add(ASTRALITA_CROMICA_INGOT);
            entries.add(ASTRALITA_CROMICA_UPGRADE_SMITHING_TEMPLATE);
            entries.add(ARREST_WARRANT);
            entries.add(GUN_PERMIT);
            entries.add(CABECITA_DE_ALGODON);
            entries.add(INE);
            entries.add(JOSE_TORRES_ACCORDION);
            entries.add(TONY_COIN);
            entries.add(MARIJUANA);
            entries.add(ABYSS_SCROLL);
        });

        // PestaÃ±a Comida y Bebida
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FOOD_AND_DRINK).register(entries -> {
            entries.add(BANANA);
            entries.add(BANANA_JADE_VOLCANICA);
            entries.add(MANGO);
            entries.add(GOLDEN_MANGO);
            entries.add(HAMBURGUESA);
            entries.add(GOLDEN_HAMBURGUESA);
            entries.add(CHOCOLATE_DEL_BIENESTAR);
            entries.add(GOLDEN_CHOCOLATE_DEL_BIENESTAR);
            entries.add(KILO_DE_TORTILLAS);
            entries.add(GOLDEN_KILO_DE_TORTILLAS);
            entries.add(COCA_COLA_3L);
            entries.add(GOLDEN_COCA_COLA_3L);
            entries.add(PIZZA_CROMICA);
            entries.add(SHOT_DE_YAKULT);
            entries.add(AGUA_DE_COCO);
            entries.add(AGUACATE);
            entries.add(LIMON);
            entries.add(HOTDOG_VIKINGO);
            entries.add(PAPAS_FRITAS);
            entries.add(REBANADA_PIZZA);
            entries.add(GALLETA_RELLENA);
            entries.add(DONA_GLASEADA);
            entries.add(SOPA_MARUCHAN);
            entries.add(CAFE_ANDATTI);
            entries.add(REFRESCO_LATA);
            entries.add(BROCHETA_ASADA);
            entries.add(TACO_CARNE_ASADA);
            entries.add(TACO_AL_PASTOR);
            entries.add(TACO_DE_BIRRIA);
            entries.add(TACO_DE_SUADERO);
            entries.add(MANZANA_ESMERALDA);
        });

        // PestaÃ±a Huevos Generadores (Spawn Eggs) ordenados por etapa
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(entries -> {
            entries.add(PIBBLE_SPAWN_EGG);
            entries.add(VALII_UWU_SPAWN_EGG);
            entries.add(ROQUE_SPAWN_EGG);
            entries.add(ZIOX_SPAWN_EGG);
            entries.add(CHURRUMAIS_SPAWN_EGG);
            entries.add(CHARLIE_KIRK_ALLY_SPAWN_EGG);
            entries.add(AMLO_ALLY_SPAWN_EGG);
            entries.add(JEFRI_PENSTEIN_SPAWN_EGG);
            entries.add(PI_DIDI_SPAWN_EGG);
            entries.add(YOSTIN_BIBER_SPAWN_EGG);
            entries.add(VITOR_JUGO_SPAWN_EGG);
            entries.add(FER_OVILLA_SPAWN_EGG);
            entries.add(VALENTINA_PRIETA_SPAWN_EGG);
            entries.add(JOSE_TORRES_SPAWN_EGG);
            entries.add(GUSGRI_SPAWN_EGG);
            entries.add(TIA_KARI_SPAWN_EGG);
            entries.add(CARLITA_SPAWN_EGG);
            entries.add(GRUPO_FIRME_SPAWN_EGG);
            entries.add(CHARLIE_KIRK_SPAWN_EGG);
            entries.add(DONALD_TRUMP_SPAWN_EGG);
            entries.add(WHITE_HOUSE_GUARD_PISTOL_SPAWN_EGG);
            entries.add(WHITE_HOUSE_GUARD_RIFLE_SPAWN_EGG);
            entries.add(WHITE_HOUSE_GUARD_BAZOOKA_SPAWN_EGG);
            entries.add(MADURO_SPAWN_EGG);
            entries.add(CHAPITO_SPAWN_EGG);
            entries.add(PI_DIDI_PRISIONERO_SPAWN_EGG);
            entries.add(AMLO_SPAWN_EGG);
            entries.add(CLAUDIA_SHEINBAUM_SPAWN_EGG);
            entries.add(PALACIO_ABANDERADO_SPAWN_EGG);
            entries.add(PALACIO_SERVIDOR_NACION_SPAWN_EGG);
            entries.add(PALACIO_VOCERO_MANANERA_SPAWN_EGG);
            entries.add(PALACIO_GRANADERO_SPAWN_EGG);
            entries.add(DAMA_DEL_ABISMO_SPAWN_EGG);
            entries.add(NINA_FUBOLITA_SPAWN_EGG);
            entries.add(NINA_FUTBOLISTA_SPAWN_EGG);
            entries.add(BETITO_SPAWN_EGG);
            entries.add(CISTERNA_HOODED_MOLOTOV_SPAWN_EGG);
            entries.add(CISTERNA_HOODED_SIGN_SPAWN_EGG);
            entries.add(CISTERNA_HOODED_GAS_SPAWN_EGG);
            entries.add(CISTERNA_HOODED_BLOATED_SPAWN_EGG);
            entries.add(FEMINISTA_SPAWN_EGG);
            entries.add(TONY_FASE1_SPAWN_EGG);
            entries.add(HIPLER_SPAWN_EGG);
            entries.add(CAJERO_OXXO_SPAWN_EGG);
            entries.add(EL_TAQUERO_SPAWN_EGG);
            entries.add(TONY_FASE2_SPAWN_EGG);
            entries.add(TONY_FASE3_SPAWN_EGG);
            entries.add(ANTI_LON_TERRY_SPAWN_EGG);
            entries.add(END_WHALE_SPAWN_EGG);
        });

        // PestaÃ±a Combate
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> {
            entries.add(SCARLET_SWORD);
            entries.add(SCARLET_BOW);
            entries.add(JOTWILS_SCARLET_SWORD);
            entries.add(JOTWILS_ACOUSTIC_BOW);
            entries.add(MIONLIR);
            entries.add(REFINED_SCARLET_SWORD);
            entries.add(PRESIDENTIAL_SNIPER_BOW);
            entries.add(SALARIO_IMPERIAL_SWORD);
            entries.add(SALARIO_IMPERIAL_BOW);
            entries.add(ANORITA_SWORD);
            entries.add(ANORITA_TRIDENT);
            entries.add(ANORITA_SONIC_BOW);
            entries.add(ASTRALITA_CROMICA_SWORD);
            entries.add(ASTRALITA_ANTI_BOW);
            entries.add(SCARLET_HELMET);
            entries.add(SCARLET_CHESTPLATE);
            entries.add(SCARLET_LEGGINGS);
            entries.add(SCARLET_BOOTS);
            entries.add(JOTWILS_SCARLET_HELMET);
            entries.add(JOTWILS_SCARLET_CHESTPLATE);
            entries.add(JOTWILS_SCARLET_LEGGINGS);
            entries.add(JOTWILS_SCARLET_BOOTS);
            entries.add(REFINED_SCARLET_HELMET);
            entries.add(REFINED_SCARLET_CHESTPLATE);
            entries.add(REFINED_SCARLET_LEGGINGS);
            entries.add(REFINED_SCARLET_BOOTS);
            entries.add(SALARIO_IMPERIAL_HELMET);
            entries.add(SALARIO_IMPERIAL_CHESTPLATE);
            entries.add(SALARIO_IMPERIAL_LEGGINGS);
            entries.add(SALARIO_IMPERIAL_BOOTS);
            entries.add(ANORITA_HELMET);
            entries.add(ANORITA_CHESTPLATE);
            entries.add(ANORITA_LEGGINGS);
            entries.add(ANORITA_BOOTS);
            entries.add(ASTRALITA_CROMICA_HELMET);
            entries.add(ASTRALITA_CROMICA_CHESTPLATE);
            entries.add(ASTRALITA_CROMICA_LEGGINGS);
            entries.add(ASTRALITA_CROMICA_BOOTS);
            entries.add(SCARTY);
            entries.add(GRUPO_FIRME_HAT);
            entries.add(PODCAST_HEADPHONES);
            entries.add(MEXICO_GREEN_SHIRT);
            entries.add(MEXICO_WHITE_SHIRT);
            entries.add(LON_TERRY_MASK);
            entries.add(NAZITOTEM);
            entries.add(ISRATOTEM);
            entries.add(CUACKTOTEM);
            entries.add(SIXTOTEM);
            entries.add(TECLATOTEM);
            entries.add(LONTOTEM);
            entries.add(TOALLA_KOTEX);
            entries.add(ICE_BALL);
            entries.add(BIENESTAR_CARD);
            entries.add(FIRE_BALL);
            entries.add(MOLOTOV_COCKTAIL);
            entries.add(ABYSSAL_WATER_BOLT);
            entries.add(BETITO_VOMIT);
            entries.add(SOCCER_BALL);
        });

        // PestaÃ±a Herramientas
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> {
            entries.add(SCARLET_PICKAXE);
            entries.add(SCARLET_AXE);
            entries.add(SCARLET_SHOVEL);
            entries.add(SCARLET_HOE);
            entries.add(JOTWILS_SCARLET_PICKAXE);
            entries.add(JOTWILS_SCARLET_AXE);
            entries.add(JOTWILS_SCARLET_SHOVEL);
            entries.add(JOTWILS_SCARLET_HOE);
            entries.add(REFINED_SCARLET_PICKAXE);
            entries.add(REFINED_SCARLET_AXE);
            entries.add(REFINED_SCARLET_SHOVEL);
            entries.add(REFINED_SCARLET_HOE);
            entries.add(SALARIO_IMPERIAL_PICKAXE);
            entries.add(SALARIO_IMPERIAL_AXE);
            entries.add(SALARIO_IMPERIAL_SHOVEL);
            entries.add(SALARIO_IMPERIAL_HOE);
            entries.add(ANORITA_PICKAXE);
            entries.add(ANORITA_AXE);
            entries.add(ANORITA_SHOVEL);
            entries.add(ANORITA_HOE);
            entries.add(ASTRALITA_CROMICA_PICKAXE);
            entries.add(ASTRALITA_CROMICA_AXE);
            entries.add(ASTRALITA_CROMICA_SHOVEL);
            entries.add(ASTRALITA_CROMICA_HOE);
            entries.add(LUPA);
            entries.add(MIONLIR);
            entries.add(MEGAFONO);
            entries.add(ANEXADOR);
            entries.add(TOKEN_FORNAIT);
            entries.add(SCARTY);
            entries.add(SCARLET_BRACELET);
            entries.add(GOLDEN_SCARLET_BRACELET);
            entries.add(HEAT_BRACELET);
            entries.add(REFINED_SCARLET_BRACELET);
            entries.add(TERRY_BACKPACK_WHITE);
            entries.add(TERRY_BACKPACK_CYAN);
            entries.add(TERRY_BACKPACK_PURPLE);
            entries.add(TERRY_BACKPACK_GOLD);
            entries.add(BOTIQUIN_TACTICO);
            entries.add(CAPSULA_RETORNO);
            entries.add(CORAZON_DE_PIEDRA);
            entries.add(GANCHO_IMPULSO);
            entries.add(RADAR_ESTRUCTURAS);
            entries.add(CAJA_MISTERIOSA_DRAFTEA);
            entries.add(EXPEDIENTE_CIFRADO_MAZI);
            entries.add(CREDENCIAL_DIPLOMATICA);
            entries.add(KIT_TUNEO_MOTO);
        });
    }
}
