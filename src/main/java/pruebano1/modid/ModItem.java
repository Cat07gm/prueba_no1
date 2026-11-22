package pruebano1.modid;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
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
import pruebano1.modid.item.BienestarCardItem;
import pruebano1.modid.item.CisternaProjectileAmmoItem;
import pruebano1.modid.item.CosmeticWearableItem;
import pruebano1.modid.item.JotwilsScarletArmorItem;
import pruebano1.modid.item.JotwilsScarletSwordItem;
import pruebano1.modid.item.MegafonoItem;
import pruebano1.modid.item.RefinedScarletArmorItem;
import pruebano1.modid.item.ShotDeYakultItem;
import pruebano1.modid.item.TokenFornaitItem;

import java.util.List;

public class ModItem {

    //Llave y creación del Lingote
    public static final RegistryKey<Item> SCARLET_INGOT_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_ingot"));
    public static final Item SCARLET_INGOT = new Item(new Item.Settings().registryKey(SCARLET_INGOT_KEY));

    //Llaves para las Herramientas y Armas
    public static final RegistryKey<Item> SCARLET_SWORD_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_sword"));
    public static final RegistryKey<Item> SCARLET_PICKAXE_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_pickaxe"));
    public static final RegistryKey<Item> SCARLET_AXE_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_axe"));
    public static final RegistryKey<Item> SCARLET_SHOVEL_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_shovel"));
    public static final RegistryKey<Item> SCARLET_HOE_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_hoe"));

    //Creación de las Herramientas
    public static final Item SCARLET_SWORD = new SwordItem(ModToolMaterials.SCARLET, 3, -2.4F, new Item.Settings().registryKey(SCARLET_SWORD_KEY));
    public static final Item SCARLET_PICKAXE = new PickaxeItem(ModToolMaterials.SCARLET, 1, -2.8F, new Item.Settings().registryKey(SCARLET_PICKAXE_KEY));
    public static final Item SCARLET_AXE = new AxeItem(ModToolMaterials.SCARLET, 5.0F, -3.0F, new Item.Settings().registryKey(SCARLET_AXE_KEY));
    public static final Item SCARLET_SHOVEL = new ShovelItem(ModToolMaterials.SCARLET, 1.5F, -3.0F, new Item.Settings().registryKey(SCARLET_SHOVEL_KEY));
    public static final Item SCARLET_HOE = new HoeItem(ModToolMaterials.SCARLET, -3.0F, 0.0F, new Item.Settings().registryKey(SCARLET_HOE_KEY));

    //ARMADURA SCARLET Llaves de Registro
    public static final RegistryKey<Item> SCARLET_HELMET_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_helmet"));
    public static final RegistryKey<Item> SCARLET_CHESTPLATE_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_chestplate"));
    public static final RegistryKey<Item> SCARLET_LEGGINGS_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_leggings"));
    public static final RegistryKey<Item> SCARLET_BOOTS_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_boots"));

    //ARMADURA SCARLET Creación de las 4 piezas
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

    // =========================================================================
    // ESCARLATA JOTWILS (Temática de Calor — Counter de José Torres / Jhoseph towers)
    // =========================================================================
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

    // =========================================================================
    // ESCARLATA REFINADA (Siguiente nivel tras Escarlata y Netherita)
    // =========================================================================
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

    //SCARTY (Scarlet + Elytra): Llave y Creación
    public static final RegistryKey<Item> SCARTY_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarty"));

    public static final Item SCARTY = new Item(
            new Item.Settings()
                    .registryKey(SCARTY_KEY)
                    .maxDamage(532)
                    .rarity(Rarity.RARE)
                    .repairable(ModToolMaterials.SCARLET_REPAIR) // Se repara con Lingote de Escarlata
                    //Permite planear exactamente como una Elytra convencional y usar cohetes
                    .component(DataComponentTypes.GLIDER, Unit.INSTANCE)
                    //Se equipa en el pecho y muestra las alas 3D scarty
                    .component(
                            DataComponentTypes.EQUIPPABLE,
                            EquippableComponent.builder(EquipmentSlot.CHEST)
                                    .equipSound(SoundEvents.ITEM_ARMOR_EQUIP_ELYTRA)
                                    .model(ModArmorMaterials.SCARTY_ASSET_KEY)
                                    .damageOnHurt(true)
                                    .build()
                    )
                    //Atributos especiales al llevarla equipada en el pecho
                    .attributeModifiers(
                            AttributeModifiersComponent.builder()
                                    //Protección de una pechera de hierro (+6 de Armadura)
                                    .add(
                                            EntityAttributes.ARMOR,
                                            new EntityAttributeModifier(
                                                    Identifier.of(Prueba_no1.MOD_ID, "scarty_armor"),
                                                    6.0,
                                                    EntityAttributeModifier.Operation.ADD_VALUE
                                            ),
                                            AttributeModifierSlot.CHEST
                                    )
                                    //+10% más de daño a los ataques
                                    .add(
                                            EntityAttributes.ATTACK_DAMAGE,
                                            new EntityAttributeModifier(
                                                    Identifier.of(Prueba_no1.MOD_ID, "scarty_attack_bonus"),
                                                    0.10,
                                                    EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE
                                            ),
                                            AttributeModifierSlot.CHEST
                                    )
                                    //Resistencia al daño por caída (-75% de daño recibido al caer)
                                    .add(
                                            EntityAttributes.FALL_DAMAGE_MULTIPLIER,
                                            new EntityAttributeModifier(
                                                    Identifier.of(Prueba_no1.MOD_ID, "scarty_fall_resistance"),
                                                    -0.75,
                                                    EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE
                                            ),
                                            AttributeModifierSlot.CHEST
                                    )
                                    //+4 bloques extra de caída segura sin recibir nada de daño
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

    //BRAZALETES DE ESCARLATA Versión 1 y Versión 2 Dorada
    public static final RegistryKey<Item> SCARLET_BRACELET_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "scarlet_bracelet")
    );
    public static final RegistryKey<Item> GOLDEN_SCARLET_BRACELET_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "golden_scarlet_bracelet")
    );

    //Versión 1 Cura 4 corazones (8.0F), Cooldown 25s, 100 usos, reparable con lingote Scarlet y sin encantar
    public static final Item SCARLET_BRACELET = new ScarletBraceletItem(
            8.0F,
            25,
            false,
            new Item.Settings()
                    .registryKey(SCARLET_BRACELET_KEY)
                    .maxDamage(100)
                    .repairable(ModToolMaterials.SCARLET_REPAIR)
    );

    //Versión 2 Dorada Cura 6 corazones (12.0F), Prisa Minera I (10s), Cooldown 22s, 80 usos, reparable y sin encantar
    public static final Item GOLDEN_SCARLET_BRACELET = new ScarletBraceletItem(
            12.0F,
            22,
            true,
            new Item.Settings()
                    .registryKey(GOLDEN_SCARLET_BRACELET_KEY)
                    .maxDamage(80)
                    .rarity(Rarity.RARE)
                    .repairable(ModToolMaterials.SCARLET_REPAIR)
    );

    //TÓTEMS PERSONALIZADOS Solo en Creativo
    public static final RegistryKey<Item> NAZITOTEM_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "nazitotem"));
    public static final RegistryKey<Item> ISRATOTEM_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "isratotem"));
    public static final RegistryKey<Item> LONTOTEM_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "lontotem"));

    //                                                   NAZITOTEM
    //1 segundo = 20 ticks, se multiplica en status effects - 0 amplifier es 1(ej. regeneracion 1).
    //Regeneración II (5s = 100 ticks), Resistencia I (10s), Resistencia al Fuego (10s),
    //Caída Lenta (10s) y Fuerza II (35s)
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
                                            new StatusEffectInstance(StatusEffects.REGENERATION, 5 * 20, 1),
                                            new StatusEffectInstance(StatusEffects.RESISTANCE, 10 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 10 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.SLOW_FALLING, 10 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.STRENGTH, 35 * 20, 1)
                                    ))
                            ))
                    )
    );

    //                                      ISRATOTEM
    //Efectos del tótem tradicional (Regeneración II 45s, Resistencia al Fuego 40s) +
    //Absorción de 5 corazones (10.0F (2.0F = 1 corazón)) + Caida lenta por 8 segundos (160) Levitación I por 5 segundos (100 ticks).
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
                                            new StatusEffectInstance(StatusEffects.REGENERATION, 45 * 20, 1),
                                            new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 40 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.ABSORPTION, 5 * 20, 2),
                                            new StatusEffectInstance(StatusEffects.SLOW_FALLING, 8 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.LEVITATION, 5 * 20, 0)
                                    ))
                            ))
                    )
    );

    //                                                    LONTOTEM (el mas god)
    //El doble que el totem tradicional (Regeneración II 90s, Resistencia al Fuego 80s, Absorción de 8 corazones por 15 segundos)  +
    //Velocidad I por 25 segundos + Visión Nocturna por 1 minuto + luminiscencia por 15 segundos tambien.
    public static final Item LONTOTEM = new Item(
            new Item.Settings()
                    .registryKey(LONTOTEM_KEY)
                    .maxCount(1)
                    .rarity(Rarity.EPIC)
                    .component(
                            DataComponentTypes.DEATH_PROTECTION,
                            new DeathProtectionComponent(List.of(
                                    ClearAllEffectsConsumeEffect.INSTANCE,
                                    new ApplyEffectsConsumeEffect(List.of(
                                            new StatusEffectInstance(StatusEffects.REGENERATION, 90 * 20, 1),
                                            new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 80 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.ABSORPTION, 15 * 20, 3),
                                            new StatusEffectInstance(StatusEffects.SPEED, 25 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.NIGHT_VISION, 60 * 20, 0),
                                            new StatusEffectInstance(StatusEffects.GLOWING, 15 * 20, 0)
                                    ))
                            ))
                    )
    );

    //ORDEN DE ARRESTO (Trofeo del Mini Jefe Pi Didi para invocar al jefe final de la dungeon)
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

    //PERMISO PARA PORTAR ARMAS (Sello azul para invocar a Charlie Kirk en el Buzón de la Casa Blanca)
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

    //ACORDEON DE JOSÉ TORRES (Drop de Jefri penstein al ser derrotado; sólo ítem, sirve para invocar a José Torres en el Cassete de Podcast)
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

    //TONY COIN (Moneda para jugar en la máquina Draftea)
    public static final RegistryKey<Item> TONY_COIN_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "tony_coin")
    );
    public static final Item TONY_COIN = new Item(
            new Item.Settings()
                    .registryKey(TONY_COIN_KEY)
                    .maxCount(64)
                    .rarity(Rarity.UNCOMMON)
    );

    //HUEVO GENERADOR DE PI DIDI (Para invocarlo desde Creativo)
    public static final RegistryKey<Item> PI_DIDI_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "pi_didi_spawn_egg")
    );
    public static final Item PI_DIDI_SPAWN_EGG = new SpawnEggItem(
            ModEntities.PI_DIDI,
            new Item.Settings().registryKey(PI_DIDI_SPAWN_EGG_KEY)
    );

    //HUEVO GENERADOR DE YOSTIN BIBER (Secuaz de la Dungeon Isla Epstein)
    public static final RegistryKey<Item> YOSTIN_BIBER_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "yostin_biber_spawn_egg")
    );
    public static final Item YOSTIN_BIBER_SPAWN_EGG = new SpawnEggItem(
            ModEntities.YOSTIN_BIBER,
            new Item.Settings().registryKey(YOSTIN_BIBER_SPAWN_EGG_KEY)
    );

    //HUEVO GENERADOR DE VITOR JUGO (Secuaz flotante de la Dungeon Isla Epstein)
    public static final RegistryKey<Item> VITOR_JUGO_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "vitor_jugo_spawn_egg")
    );
    public static final Item VITOR_JUGO_SPAWN_EGG = new SpawnEggItem(
            ModEntities.VITOR_JUGO,
            new Item.Settings().registryKey(VITOR_JUGO_SPAWN_EGG_KEY)
    );

    //MARIJUANA (Drop de Vitor Jugo, por ahora sin utilidad)
    public static final RegistryKey<Item> MARIJUANA_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "marijuana")
    );
    public static final Item MARIJUANA = new Item(
            new Item.Settings().registryKey(MARIJUANA_KEY)
    );

    //HUEVO GENERADOR DE FER OVILLA (Francotiradora de la Dungeon Isla Epstein)
    public static final RegistryKey<Item> FER_OVILLA_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "fer_ovilla_spawn_egg")
    );
    public static final Item FER_OVILLA_SPAWN_EGG = new SpawnEggItem(
            ModEntities.FER_OVILLA,
            new Item.Settings().registryKey(FER_OVILLA_SPAWN_EGG_KEY)
    );

    //PLÁTANO (Drop comestible de Fer Ovilla: restaura 2 muslitos y medio de hambre)
    public static final RegistryKey<Item> BANANA_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "banana")
    );
    public static final Item BANANA = new Item(
            new Item.Settings()
                    .registryKey(BANANA_KEY)
                    .food(new FoodComponent.Builder().nutrition(5).saturationModifier(0.6F).build())
    );

    //HUEVO GENERADOR DE VALENTINA PRIETA (Secuaz de la Dungeon Isla Epstein)
    public static final RegistryKey<Item> VALENTINA_PRIETA_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "valentina_prieta_spawn_egg")
    );
    public static final Item VALENTINA_PRIETA_SPAWN_EGG = new SpawnEggItem(
            ModEntities.VALENTINA_PRIETA,
            new Item.Settings().registryKey(VALENTINA_PRIETA_SPAWN_EGG_KEY)
    );

    //HUEVO GENERADOR DE JEFRI PENSTEIN (Jefe Final de la Dungeon Isla Penstein)
    public static final RegistryKey<Item> JEFRI_PENSTEIN_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "jefri_penstein_spawn_egg")
    );
    public static final Item JEFRI_PENSTEIN_SPAWN_EGG = new SpawnEggItem(
            ModEntities.JEFRI_PENSTEIN,
            new Item.Settings().registryKey(JEFRI_PENSTEIN_SPAWN_EGG_KEY)
    );

    //HUEVO GENERADOR DE JOSÉ TORRES (Boss José Torres / Fase 2 Jhoseph towers)
    public static final RegistryKey<Item> JOSE_TORRES_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "jose_torres_spawn_egg")
    );
    public static final Item JOSE_TORRES_SPAWN_EGG = new SpawnEggItem(
            ModEntities.JOSE_TORRES,
            new Item.Settings().registryKey(JOSE_TORRES_SPAWN_EGG_KEY)
    );

    // HUEVO GENERADOR DE TONY FASE 1 (Bartender fijo de sudadera verde del Casino Draftea Tony Diaz)
    public static final RegistryKey<Item> TONY_FASE1_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "tony_fase1_spawn_egg")
    );
    public static final Item TONY_FASE1_SPAWN_EGG = new SpawnEggItem(
            ModEntities.TONY_FASE1,
            new Item.Settings().registryKey(TONY_FASE1_SPAWN_EGG_KEY)
    );

    // HUEVO GENERADOR DE TONY FASE 2 (Cliente de sudadera blanca del Casino Draftea Tony Diaz)
    public static final RegistryKey<Item> TONY_FASE2_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "tony_fase2_spawn_egg")
    );
    public static final Item TONY_FASE2_SPAWN_EGG = new SpawnEggItem(
            ModEntities.TONY_FASE2,
            new Item.Settings().registryKey(TONY_FASE2_SPAWN_EGG_KEY)
    );

    // HUEVO GENERADOR DE TONY FASE 3 (Guardia de sudadera negra del Casino Draftea Tony Diaz)
    public static final RegistryKey<Item> TONY_FASE3_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "tony_fase3_spawn_egg")
    );
    public static final Item TONY_FASE3_SPAWN_EGG = new SpawnEggItem(
            ModEntities.TONY_FASE3,
            new Item.Settings().registryKey(TONY_FASE3_SPAWN_EGG_KEY)
    );

    // HUEVO GENERADOR DE CHARLIE KIRK (Jefe de la Dungeon La Casa Blanca)
    public static final RegistryKey<Item> CHARLIE_KIRK_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "charlie_kirk_spawn_egg")
    );
    public static final Item CHARLIE_KIRK_SPAWN_EGG = new SpawnEggItem(
            ModEntities.CHARLIE_KIRK,
            new Item.Settings().registryKey(CHARLIE_KIRK_SPAWN_EGG_KEY)
    );

    // PROYECTILES Y HUEVOS GENERADORES DE LA SEGURIDAD DE LA CASA BLANCA (SERVICIO SECRETO)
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

    //TOALLA KOTEX (Proyectil tipo flecha de Jefri penstein y usable con Arco/Ballesta o lanzándola con la mano)
    public static final RegistryKey<Item> TOALLA_KOTEX_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "toalla_kotex")
    );
    public static final Item TOALLA_KOTEX = new ToallaKotexItem(
            new Item.Settings().registryKey(TOALLA_KOTEX_KEY)
    );

    // HUEVO GENERADOR DE PIBBLE (Primer Aliado / Guía en el Lobby)
    public static final RegistryKey<Item> PIBBLE_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "pibble_spawn_egg")
    );
    public static final Item PIBBLE_SPAWN_EGG = new SpawnEggItem(
            ModEntities.PIBBLE,
            new Item.Settings().registryKey(PIBBLE_SPAWN_EGG_KEY)
    );

    // HUEVO GENERADOR DE DONALD TRUMP (Subjefe de La Casa Blanca)
    public static final RegistryKey<Item> DONALD_TRUMP_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "donald_trump_spawn_egg")
    );
    public static final Item DONALD_TRUMP_SPAWN_EGG = new SpawnEggItem(
            ModEntities.DONALD_TRUMP,
            new Item.Settings().registryKey(DONALD_TRUMP_SPAWN_EGG_KEY)
    );

    // LUPA DE INVESTIGACIÓN PARA DESCUBRIMIENTO ANTICIPADO EN ENCICLOPEDIA
    public static final RegistryKey<Item> LUPA_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "lupa")
    );
    public static final Item LUPA = new LupaItem(
            new Item.Settings().registryKey(LUPA_KEY).maxCount(1).rarity(Rarity.UNCOMMON)
    );

    //BOLA DE HIELO (Proyectil de José Torres / Jhoseph towers en "La Bola de Hielo Ráfaga" y arrojadizo por el jugador)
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

    // OBJETOS DE TROLEO LIGERO DEL CASINO DRAFTEA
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

    // ==================== ÍTEMS DE LA CISTERNA (ETAPA V) ====================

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

    public static final RegistryKey<Item> CISTERNA_HOODED_PURPLE_SPAWN_EGG_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "cisterna_hooded_purple_spawn_egg")
    );
    public static final Item CISTERNA_HOODED_PURPLE_SPAWN_EGG = new SpawnEggItem(
            ModEntities.CISTERNA_HOODED_PURPLE,
            new Item.Settings().registryKey(CISTERNA_HOODED_PURPLE_SPAWN_EGG_KEY)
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

    // ==================== LA CASA DE JOSÉ TORRES (ETAPA II) ====================

    public static final RegistryKey<Item> MANGO_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "mango")
    );
    public static final Item MANGO = new Item(
            new Item.Settings()
                    .registryKey(MANGO_KEY)
                    .food(new FoodComponent.Builder().nutrition(6).saturationModifier(0.7F).build())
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

    // =========================================================================
    // PALACIO NACIONAL (ETAPA IV)
    // =========================================================================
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

    //Método ayudante de registro
    private static Item registerItem(RegistryKey<Item> key, Item item) {
        return Registry.register(Registries.ITEM, key, item);
    }

    public static void registerModItems() {
        Prueba_no1.LOGGER.info("Registrando ítems para " + Prueba_no1.MOD_ID);

        // Registrar lingote y herramientas
        registerItem(SCARLET_INGOT_KEY, SCARLET_INGOT);
        registerItem(SCARLET_SWORD_KEY, SCARLET_SWORD);
        registerItem(SCARLET_PICKAXE_KEY, SCARLET_PICKAXE);
        registerItem(SCARLET_AXE_KEY, SCARLET_AXE);
        registerItem(SCARLET_SHOVEL_KEY, SCARLET_SHOVEL);
        registerItem(SCARLET_HOE_KEY, SCARLET_HOE);

        //ARMADURA SCARLET 3. Registrar en la base de datos
        registerItem(SCARLET_HELMET_KEY, SCARLET_HELMET);
        registerItem(SCARLET_CHESTPLATE_KEY, SCARLET_CHESTPLATE);
        registerItem(SCARLET_LEGGINGS_KEY, SCARLET_LEGGINGS);
        registerItem(SCARLET_BOOTS_KEY, SCARLET_BOOTS);

        // Escarlata Jotwils (FireBall, Diamante de calor, Plantilla Jotwils, Herramientas y Armadura)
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

        // Escarlata Refinada (Lingote, Plantilla, Herramientas y Armadura)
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

        //Registrar Scarty (Elytra Scarlet)
        registerItem(SCARTY_KEY, SCARTY);

        //Registrar Brazaletes de Escarlata (Versión 1 y 2)
        registerItem(SCARLET_BRACELET_KEY, SCARLET_BRACELET);
        registerItem(GOLDEN_SCARLET_BRACELET_KEY, GOLDEN_SCARLET_BRACELET);

        //Registrar los 3 Tótems personalizados
        registerItem(NAZITOTEM_KEY, NAZITOTEM);
        registerItem(ISRATOTEM_KEY, ISRATOTEM);
        registerItem(LONTOTEM_KEY, LONTOTEM);

        //Registrar Orden de Arresto y Huevos Generadores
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
        registerItem(CISTERNA_HOODED_PURPLE_SPAWN_EGG_KEY, CISTERNA_HOODED_PURPLE_SPAWN_EGG);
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

        //Pestaña Ingredientes
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(entries -> {
            entries.add(SCARLET_INGOT);
            entries.add(FIRE_BALL);
            entries.add(HEAT_DIAMOND);
            entries.add(JOTWILS_UPGRADE_SMITHING_TEMPLATE);
            entries.add(REFINED_SCARLET_INGOT);
            entries.add(REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE);
            entries.add(ARREST_WARRANT);
            entries.add(GUN_PERMIT);
            entries.add(CABECITA_DE_ALGODON);
            entries.add(INE);
            entries.add(JOSE_TORRES_ACCORDION);
            entries.add(TONY_COIN);
            entries.add(MARIJUANA);
            entries.add(ABYSS_SCROLL);
        });

        //Pestaña Comida y Bebida
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FOOD_AND_DRINK).register(entries -> {
            entries.add(BANANA);
            entries.add(MANGO);
            entries.add(CHOCOLATE_DEL_BIENESTAR);
            entries.add(SHOT_DE_YAKULT);
        });

        //Pestaña Huevos Generadores (Spawn Eggs)
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(entries -> {
            entries.add(PIBBLE_SPAWN_EGG);
            entries.add(JEFRI_PENSTEIN_SPAWN_EGG);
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
            entries.add(PI_DIDI_SPAWN_EGG);
            entries.add(YOSTIN_BIBER_SPAWN_EGG);
            entries.add(VITOR_JUGO_SPAWN_EGG);
            entries.add(FER_OVILLA_SPAWN_EGG);
            entries.add(VALENTINA_PRIETA_SPAWN_EGG);
            entries.add(TONY_FASE1_SPAWN_EGG);
            entries.add(TONY_FASE2_SPAWN_EGG);
            entries.add(TONY_FASE3_SPAWN_EGG);
            entries.add(DAMA_DEL_ABISMO_SPAWN_EGG);
            entries.add(NINA_FUBOLITA_SPAWN_EGG);
            entries.add(NINA_FUTBOLISTA_SPAWN_EGG);
            entries.add(CISTERNA_HOODED_MOLOTOV_SPAWN_EGG);
            entries.add(CISTERNA_HOODED_SIGN_SPAWN_EGG);
            entries.add(CISTERNA_HOODED_GAS_SPAWN_EGG);
            entries.add(CISTERNA_HOODED_BLOATED_SPAWN_EGG);
            entries.add(CISTERNA_HOODED_PURPLE_SPAWN_EGG);
            entries.add(BETITO_SPAWN_EGG);
            entries.add(AMLO_SPAWN_EGG);
            entries.add(CLAUDIA_SHEINBAUM_SPAWN_EGG);
        });

        //Pestaña Combate
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> {
            entries.add(SCARLET_SWORD);
            entries.add(JOTWILS_SCARLET_SWORD);
            entries.add(REFINED_SCARLET_SWORD);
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
            entries.add(SCARTY);
            entries.add(GRUPO_FIRME_HAT);
            entries.add(PODCAST_HEADPHONES);
            entries.add(MEXICO_GREEN_SHIRT);
            entries.add(MEXICO_WHITE_SHIRT);
            entries.add(NAZITOTEM);
            entries.add(ISRATOTEM);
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

        //Pestaña Herramientas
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
            entries.add(LUPA);
            entries.add(MEGAFONO);
            entries.add(ANEXADOR);
            entries.add(TOKEN_FORNAIT);
            entries.add(SCARTY);
            entries.add(SCARLET_BRACELET);
            entries.add(GOLDEN_SCARLET_BRACELET);
        });
    }
}
