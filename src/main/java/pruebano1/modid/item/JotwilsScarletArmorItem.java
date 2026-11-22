package pruebano1.modid.item;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.equipment.ArmorMaterial;
import net.minecraft.item.equipment.EquipmentType;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pruebano1.modid.ModItem;

import java.util.List;

/**
 * Pieza de armadura de Escarlata Jotwils (temática de Calor).
 * Al llevar las 4 piezas equipadas otorga inmunidad total al congelamiento y al frío
 * de José Torres / Jhoseph towers.
 */
public class JotwilsScarletArmorItem extends ArmorItem {

    public JotwilsScarletArmorItem(ArmorMaterial material, EquipmentType type, Settings settings) {
        super(material, type, settings);
    }

    public static boolean hasFullSet(LivingEntity entity) {
        return entity != null
                && entity.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItem.JOTWILS_SCARLET_HELMET)
                && entity.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItem.JOTWILS_SCARLET_CHESTPLATE)
                && entity.getEquippedStack(EquipmentSlot.LEGS).isOf(ModItem.JOTWILS_SCARLET_LEGGINGS)
                && entity.getEquippedStack(EquipmentSlot.FEET).isOf(ModItem.JOTWILS_SCARLET_BOOTS);
    }

    public static int countNormalScarletPieces(LivingEntity entity) {
        if (entity == null) {
            return 0;
        }
        int count = 0;
        if (entity.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItem.SCARLET_HELMET)) {
            count++;
        }
        if (entity.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItem.SCARLET_CHESTPLATE)) {
            count++;
        }
        if (entity.getEquippedStack(EquipmentSlot.LEGS).isOf(ModItem.SCARLET_LEGGINGS)) {
            count++;
        }
        if (entity.getEquippedStack(EquipmentSlot.FEET).isOf(ModItem.SCARLET_BOOTS)) {
            count++;
        }
        return count;
    }

    public static boolean hasFullNormalScarlet(LivingEntity entity) {
        return countNormalScarletPieces(entity) == 4;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.empty());
        tooltip.add(Text.translatable("tooltip.prueba_no1.jotwils_scarlet.set_bonus_title")
                .formatted(Formatting.GOLD));
        tooltip.add(Text.literal(" - ").formatted(Formatting.GOLD)
                .append(Text.translatable("tooltip.prueba_no1.jotwils_scarlet.set_bonus_freeze")
                        .formatted(Formatting.AQUA)));
    }
}
