package pruebano1.modid.item;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import pruebano1.modid.ModItem;

/**
 * Helper de lectura única de casco para comprobar inmunidad al congelamiento
 * (sets completos de Escarlata Jotwils o Astralita Crómica).
 */
public final class FreezeImmunityHelper {

    private FreezeImmunityHelper() {
    }

    public static boolean hasFreezeImmuneSet(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        Item headItem = entity.getEquippedStack(EquipmentSlot.HEAD).getItem();
        if (headItem == ModItem.JOTWILS_SCARLET_HELMET) {
            return entity.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItem.JOTWILS_SCARLET_CHESTPLATE)
                    && entity.getEquippedStack(EquipmentSlot.LEGS).isOf(ModItem.JOTWILS_SCARLET_LEGGINGS)
                    && entity.getEquippedStack(EquipmentSlot.FEET).isOf(ModItem.JOTWILS_SCARLET_BOOTS);
        }
        if (headItem == ModItem.ASTRALITA_CROMICA_HELMET) {
            return entity.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItem.ASTRALITA_CROMICA_CHESTPLATE)
                    && entity.getEquippedStack(EquipmentSlot.LEGS).isOf(ModItem.ASTRALITA_CROMICA_LEGGINGS)
                    && entity.getEquippedStack(EquipmentSlot.FEET).isOf(ModItem.ASTRALITA_CROMICA_BOOTS);
        }
        return false;
    }
}
