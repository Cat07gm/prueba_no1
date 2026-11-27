package pruebano1.modid;

import net.minecraft.item.equipment.ArmorMaterial;
import net.minecraft.item.equipment.EquipmentAsset;
import net.minecraft.item.equipment.EquipmentAssetKeys;
import net.minecraft.item.equipment.EquipmentType;
import net.minecraft.registry.RegistryKey;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.EnumMap;

public class ModArmorMaterials {

    // 1. Llave Visual (En Yarn 1.21.4 se usa EquipmentAssetKeys.REGISTRY_KEY)
    public static final RegistryKey<EquipmentAsset> SCARLET_ASSET_KEY = RegistryKey.of(
            EquipmentAssetKeys.REGISTRY_KEY,
            Identifier.of(Prueba_no1.MOD_ID, "scarlet")
    );

    // Llave Visual para las alas 3D de Scarty (Elytra Scarlet)
    public static final RegistryKey<EquipmentAsset> SCARTY_ASSET_KEY = RegistryKey.of(
            EquipmentAssetKeys.REGISTRY_KEY,
            Identifier.of(Prueba_no1.MOD_ID, "scarty")
    );

    // Llave Visual para la armadura de Escarlata Refinada
    public static final RegistryKey<EquipmentAsset> REFINED_SCARLET_ASSET_KEY = RegistryKey.of(
            EquipmentAssetKeys.REGISTRY_KEY,
            Identifier.of(Prueba_no1.MOD_ID, "refined_scarlet")
    );

    // Llave Visual para la armadura de Escarlata Jotwils (temática de Calor)
    public static final RegistryKey<EquipmentAsset> JOTWILS_SCARLET_ASSET_KEY = RegistryKey.of(
            EquipmentAssetKeys.REGISTRY_KEY,
            Identifier.of(Prueba_no1.MOD_ID, "jotwils_scarlet")
    );

    // Llaves Visuales para Etapas IV, V y VI (Salario Imperial, Anorita y Astralita Crómica)
    public static final RegistryKey<EquipmentAsset> SALARIO_IMPERIAL_ASSET_KEY = RegistryKey.of(
            EquipmentAssetKeys.REGISTRY_KEY,
            Identifier.of(Prueba_no1.MOD_ID, "salario_imperial")
    );
    public static final RegistryKey<EquipmentAsset> ANORITA_ASSET_KEY = RegistryKey.of(
            EquipmentAssetKeys.REGISTRY_KEY,
            Identifier.of(Prueba_no1.MOD_ID, "anorita")
    );
    public static final RegistryKey<EquipmentAsset> ASTRALITA_CROMICA_ASSET_KEY = RegistryKey.of(
            EquipmentAssetKeys.REGISTRY_KEY,
            Identifier.of(Prueba_no1.MOD_ID, "astralita_cromica")
    );

    // Llaves Visuales de Prendas Decorativas de La Casa de José Torres (sin armadura ni efectos)
    public static final RegistryKey<EquipmentAsset> GRUPO_FIRME_HAT_ASSET_KEY = RegistryKey.of(
            EquipmentAssetKeys.REGISTRY_KEY,
            Identifier.of(Prueba_no1.MOD_ID, "grupo_firme_hat")
    );
    public static final RegistryKey<EquipmentAsset> PODCAST_HEADPHONES_ASSET_KEY = RegistryKey.of(
            EquipmentAssetKeys.REGISTRY_KEY,
            Identifier.of(Prueba_no1.MOD_ID, "podcast_headphones")
    );
    public static final RegistryKey<EquipmentAsset> MEXICO_GREEN_SHIRT_ASSET_KEY = RegistryKey.of(
            EquipmentAssetKeys.REGISTRY_KEY,
            Identifier.of(Prueba_no1.MOD_ID, "mexico_green_shirt")
    );
    public static final RegistryKey<EquipmentAsset> MEXICO_WHITE_SHIRT_ASSET_KEY = RegistryKey.of(
            EquipmentAssetKeys.REGISTRY_KEY,
            Identifier.of(Prueba_no1.MOD_ID, "mexico_white_shirt")
    );
    public static final RegistryKey<EquipmentAsset> LON_TERRY_MASK_ASSET_KEY = RegistryKey.of(
            EquipmentAssetKeys.REGISTRY_KEY,
            Identifier.of(Prueba_no1.MOD_ID, "lon_terry_mask")
    );

    // 2. El Material Cerrado (Record)
    public static final ArmorMaterial SCARLET = new ArmorMaterial(
            33, // Multiplicador de durabilidad base
            Util.make(new EnumMap<>(EquipmentType.class), map -> {
                map.put(EquipmentType.BOOTS, 3);
                map.put(EquipmentType.LEGGINGS, 6);
                map.put(EquipmentType.CHESTPLATE, 8);
                map.put(EquipmentType.HELMET, 3);
            }), // Puntos de defensa exactos por pieza
            22, // Encantabilidad (Nivel Oro)
            SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND, // Sonido al equipar
            2.5F, // Dureza (Toughness) - Nivel Diamante 2.0F
            0.0F, // Resistencia al empuje
            ModToolMaterials.SCARLET_REPAIR, // Reutilizamos la etiqueta de reparación
            SCARLET_ASSET_KEY // Inyectamos la conexión visual
    );

    // Material Escarlata Jotwils: misma durabilidad y resistencia base que Escarlata normal,
    // con inmunidad total al frío/congelamiento al llevar el set completo.
    public static final ArmorMaterial JOTWILS_SCARLET = new ArmorMaterial(
            33,
            Util.make(new EnumMap<>(EquipmentType.class), map -> {
                map.put(EquipmentType.BOOTS, 3);
                map.put(EquipmentType.LEGGINGS, 6);
                map.put(EquipmentType.CHESTPLATE, 8);
                map.put(EquipmentType.HELMET, 3);
            }),
            22,
            SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND,
            2.5F,
            0.0F,
            ModToolMaterials.JOTWILS_SCARLET_REPAIR,
            JOTWILS_SCARLET_ASSET_KEY
    );

    // Material Escarlata Refinada: superior a Escarlata y Netherita (28 puntos totales = 4 iconos cian)
    public static final ArmorMaterial REFINED_SCARLET = new ArmorMaterial(
            42, // Multiplicador de durabilidad base (Netherita = 37)
            Util.make(new EnumMap<>(EquipmentType.class), map -> {
                map.put(EquipmentType.BOOTS, 5);
                map.put(EquipmentType.LEGGINGS, 8);
                map.put(EquipmentType.CHESTPLATE, 10);
                map.put(EquipmentType.HELMET, 5);
            }), // 28 puntos de defensa totales
            24, // Encantabilidad
            SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE,
            3.5F, // Dureza (Toughness) - Netherita = 3.0F
            0.12F, // Resistencia al empuje por pieza (48% total)
            ModToolMaterials.REFINED_SCARLET_REPAIR,
            REFINED_SCARLET_ASSET_KEY
    );

    // Material Salario Imperial (Etapa IV): 38 puntos de defensa totales (9 iconos cian)
    public static final ArmorMaterial SALARIO_IMPERIAL = new ArmorMaterial(
            48,
            Util.make(new EnumMap<>(EquipmentType.class), map -> {
                map.put(EquipmentType.BOOTS, 7);
                map.put(EquipmentType.LEGGINGS, 11);
                map.put(EquipmentType.CHESTPLATE, 13);
                map.put(EquipmentType.HELMET, 7);
            }),
            25,
            SoundEvents.ITEM_ARMOR_EQUIP_GOLD,
            4.5F,
            0.15F,
            ModToolMaterials.SALARIO_IMPERIAL_REPAIR,
            SALARIO_IMPERIAL_ASSET_KEY
    );

    // Material Anorita (Etapa V): 48 puntos de defensa totales (4 iconos morados)
    public static final ArmorMaterial ANORITA = new ArmorMaterial(
            55,
            Util.make(new EnumMap<>(EquipmentType.class), map -> {
                map.put(EquipmentType.BOOTS, 9);
                map.put(EquipmentType.LEGGINGS, 14);
                map.put(EquipmentType.CHESTPLATE, 16);
                map.put(EquipmentType.HELMET, 9);
            }),
            26,
            SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND,
            5.5F,
            0.18F,
            ModToolMaterials.ANORITA_REPAIR,
            ANORITA_ASSET_KEY
    );

    // Material Astralita Crómica (Etapa VI): 60 puntos de defensa totales (llena por completo la barra morada)
    public static final ArmorMaterial ASTRALITA_CROMICA = new ArmorMaterial(
            65,
            Util.make(new EnumMap<>(EquipmentType.class), map -> {
                map.put(EquipmentType.BOOTS, 11);
                map.put(EquipmentType.LEGGINGS, 18);
                map.put(EquipmentType.CHESTPLATE, 20);
                map.put(EquipmentType.HELMET, 11);
            }),
            28,
            SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE,
            7.0F,
            0.22F,
            ModToolMaterials.ASTRALITA_CROMICA_REPAIR,
            ASTRALITA_CROMICA_ASSET_KEY
    );
}
